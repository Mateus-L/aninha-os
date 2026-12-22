package br.aninhaos.app.lock;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

import br.aninhaos.app.core.Db;

/**
 * Tempo de uso (B1): persistencia + ponte para o Android da logica de {@link SessionClock}.
 * Arquivo proprio (modo privado): nao mistura com as preferencias comuns.
 */
public final class ScreenTime {
    private static final String FILE = "aninha_tempo";
    /** Opcoes oferecidas na area dos responsaveis (minutos). 0 = sem limite. */
    public static final int[] OPTIONS_MIN = {0, 15, 20, 30, 45, 60, 90, 120};

    private ScreenTime() {}

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    static synchronized SessionClock.State load(Context c) {
        SharedPreferences p = sp(c);
        SessionClock.State s = new SessionClock.State();
        s.limitMs = p.getLong("limit_ms", 0);
        s.deadlineWall = p.getLong("deadline_wall", 0);
        s.ckptRemaining = p.getLong("ckpt_remaining", 0);
        s.ckptElapsed = p.getLong("ckpt_elapsed", 0);
        s.ckptBootWall = p.getLong("ckpt_boot_wall", 0);
        s.warned = p.getInt("warned", 0);
        return s;
    }

    static synchronized void save(Context c, SessionClock.State s) {
        // commit (sincrono): o estado precisa sobreviver a um desligamento logo em seguida
        sp(c).edit().putLong("limit_ms", s.limitMs).putLong("deadline_wall", s.deadlineWall)
                .putLong("ckpt_remaining", s.ckptRemaining).putLong("ckpt_elapsed", s.ckptElapsed)
                .putLong("ckpt_boot_wall", s.ckptBootWall).putInt("warned", s.warned).commit();
    }

    public static int limitMinutes(Context c) {
        return (int) (load(c).limitMs / SessionClock.MIN);
    }

    public static long limitSeconds(Context c) {
        return load(c).limitMs / 1000;
    }

    /** Responsavel escolheu o limite: a sessao recomeca agora (0 desliga). */
    public static void setLimitMinutes(Context c, int minutes) {
        setLimitMs(c, minutes * SessionClock.MIN, minutes == 0 ? "sem limite" : minutes + " min");
    }

    /** Limite em ms (minutos pela area dos responsaveis; segundos so pelo adb, para teste). */
    public static synchronized void setLimitMs(Context c, long ms, String detail) {
        SessionClock.State s = load(c);
        SessionClock.start(s, ms, System.currentTimeMillis(), SystemClock.elapsedRealtime());
        save(c, s);
        Db.get(c).audit("TEMPO_LIMITE", detail);
    }

    /** PIN na tela "hora de descansar": nova sessao com o mesmo limite. */
    public static synchronized void release(Context c) {
        SessionClock.State s = load(c);
        SessionClock.start(s, s.limitMs, System.currentTimeMillis(), SystemClock.elapsedRealtime());
        save(c, s);
        Db.get(c).audit("TEMPO_LIBERADO", s.limitMs / SessionClock.MIN + " min");
    }

    public static long remaining(Context c) {
        return SessionClock.remaining(load(c), System.currentTimeMillis(), SystemClock.elapsedRealtime());
    }

    public static boolean isBlocked(Context c) {
        SessionClock.State s = load(c);
        return s.enabled() && SessionClock.remaining(s, System.currentTimeMillis(), SystemClock.elapsedRealtime()) <= 0;
    }

    /** Resultado de uma verificacao periodica. */
    public static final class Check {
        public final long remaining;
        public final SessionClock.Warning warning;

        Check(long r, SessionClock.Warning w) { remaining = r; warning = w; }

        public boolean blocked() { return remaining <= 0; }
    }

    /** Calcula, grava checkpoint e devolve o aviso devido (no maximo um por chamada). */
    public static synchronized Check check(Context c) {
        SessionClock.State s = load(c);
        if (!s.enabled()) return new Check(Long.MAX_VALUE, SessionClock.Warning.NONE);
        long wall = System.currentTimeMillis(), el = SystemClock.elapsedRealtime();
        long r = SessionClock.remaining(s, wall, el);
        SessionClock.checkpoint(s, r, wall, el);
        SessionClock.Warning w = SessionClock.due(s, r);
        save(c, s);
        if (w == SessionClock.Warning.END) Db.get(c).audit("TEMPO_ESGOTADO", null);
        return new Check(r, w);
    }
}
