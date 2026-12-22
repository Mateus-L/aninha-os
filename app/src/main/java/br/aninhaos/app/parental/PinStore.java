package br.aninhaos.app.parental;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

import java.security.GeneralSecurityException;

import br.aninhaos.app.core.AppLog;
import br.aninhaos.app.core.Db;

/**
 * Armazena o PIN derivado (nunca o PIN) e o estado do bloqueio, em preferencias privadas.
 * O bloqueio sobrevive a reboot (persistido). Usa o relogio de parede e tambem o tempo desde o boot,
 * para que mudar a hora do sistema nao encurte o bloqueio.
 * Recuperacao documentada (sem mecanismo oculto), apaga SO o PIN, exige o adb do computador autorizado:
 *   adb shell content delete --uri content://br.aninhaos.app.admin/pin
 *   (alternativa com root: adb shell su -c "rm /data/data/br.aninhaos.app/shared_prefs/aninha_pin.xml")
 * NAO usar "pm clear": no 4.2 ele apaga tambem getExternalFilesDir() = fotos (testado 2026-11-27).
 */
public final class PinStore {
    private static final String FILE = "aninha_pin";
    private static final String K_SALT = "salt", K_HASH = "hash", K_ITER = "iter", K_LEN = "len";
    /** PIN salvo antes de existir K_LEN: so a v0.1 (6 digitos) gravou PIN sem tamanho. */
    static final int LEGACY_LENGTH = 6;
    private static final String K_FAILS = "fails", K_LOCK_WALL = "lock_wall", K_LOCK_BOOT = "lock_boot", K_LOCK_MS = "lock_ms";

    private final SharedPreferences sp;
    private final Context ctx;

    public PinStore(Context c) {
        ctx = c.getApplicationContext();
        sp = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public boolean hasPin() {
        return sp.contains(K_HASH) && sp.contains(K_SALT) && sp.getInt(K_ITER, 0) > 0;
    }

    /** Quantos digitos tem o PIN salvo (para o teclado e as bolinhas). */
    public int pinLength() {
        int n = sp.getInt(K_LEN, 0);
        if (n >= PinHasher.MIN_LENGTH && n <= PinHasher.MAX_LENGTH) return n;
        return hasPin() ? LEGACY_LENGTH : PinHasher.PIN_LENGTH;
    }

    /** Apaga SO o PIN e o bloqueio de tentativas (recuperacao pelo adb; fotos e jogos ficam). */
    public void clear() {
        sp.edit().clear().commit();
        AppLog.i("PIN apagado (recuperacao)");
    }

    /** Executar fora da thread de UI (calibracao + PBKDF2 levam ~0,5 s). */
    public void setPin(String pin) throws GeneralSecurityException {
        if (!PinHasher.isValidPin(pin)) throw new IllegalArgumentException("PIN novo deve ter " + PinHasher.PIN_LENGTH + " digitos");
        int iter = PinHasher.calibrate(400);
        byte[] salt = PinHasher.newSalt();
        byte[] hash = PinHasher.hash(pin, salt, iter);
        sp.edit().putString(K_SALT, PinHasher.hex(salt)).putString(K_HASH, PinHasher.hex(hash))
                .putInt(K_ITER, iter).putInt(K_LEN, pin.length()).putInt(K_FAILS, 0).remove(K_LOCK_WALL).remove(K_LOCK_BOOT).remove(K_LOCK_MS).commit();
        AppLog.i("PIN definido (iteracoes=" + iter + ")");
    }

    /** Milissegundos restantes de bloqueio (0 = liberado). */
    public long lockRemainingMs() {
        long lockMs = sp.getLong(K_LOCK_MS, 0);
        if (lockMs <= 0) return 0;
        long wallStart = sp.getLong(K_LOCK_WALL, 0);
        long bootStart = sp.getLong(K_LOCK_BOOT, -1);
        long wallLeft = wallStart + lockMs - System.currentTimeMillis();
        long nowBoot = SystemClock.elapsedRealtime();
        // Mesmo boot: o tempo desde o boot e confiavel. Boot novo: usa o relogio de parede.
        long bootLeft = (bootStart >= 0 && nowBoot >= bootStart) ? bootStart + lockMs - nowBoot : wallLeft;
        long left = Math.max(wallLeft, bootLeft);
        return Math.max(0, Math.min(left, lockMs));
    }

    public enum Result { OK, WRONG, LOCKED, ERROR }

    /** Executar fora da thread de UI. */
    public Result check(String pin) {
        if (lockRemainingMs() > 0) return Result.LOCKED;
        try {
            byte[] salt = PinHasher.unhex(sp.getString(K_SALT, null));
            byte[] hash = PinHasher.unhex(sp.getString(K_HASH, null));
            int iter = sp.getInt(K_ITER, 0);
            if (salt == null || hash == null || iter <= 0) return Result.ERROR;
            if (PinHasher.verify(pin, salt, iter, hash)) {
                sp.edit().putInt(K_FAILS, 0).remove(K_LOCK_MS).commit();
                Db.get(ctx).audit("PIN_OK", null);
                return Result.OK;
            }
            int fails = sp.getInt(K_FAILS, 0) + 1;
            long lockMs = PinLockout.lockMsAfter(fails);
            SharedPreferences.Editor e = sp.edit().putInt(K_FAILS, fails);
            if (lockMs > 0) {
                e.putLong(K_LOCK_MS, lockMs).putLong(K_LOCK_WALL, System.currentTimeMillis())
                        .putLong(K_LOCK_BOOT, SystemClock.elapsedRealtime());
            }
            e.commit();
            Db.get(ctx).audit("PIN_FAIL", "tentativa " + fails + (lockMs > 0 ? ", bloqueio " + (lockMs / 1000) + "s" : ""));
            return Result.WRONG;
        } catch (GeneralSecurityException | RuntimeException ex) {
            AppLog.w("falha ao verificar PIN", ex);
            return Result.ERROR;
        }
    }
}
