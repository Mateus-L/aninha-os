package br.aninhaos.app.library;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Binder;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import br.aninhaos.app.core.Db;
import br.aninhaos.app.lock.LockService;
import br.aninhaos.app.lock.ScreenTime;

/**
 * Porta administrativa SO para o computador dos responsaveis (adb), usada pela ponte (B3).
 * Exportada, mas toda chamada exige uid do shell do adb (2000) ou root (0): nenhum app instalado
 * no tablet (jogo por APK) consegue usar. Quem tem adb ja tem controle total do aparelho.
 *
 *   content query  --uri content://br.aninhaos.app.admin/jogos
 *   content insert --uri content://br.aninhaos.app.admin/jogos --bind pkg:s:com.exemplo.jogo
 *   content delete --uri content://br.aninhaos.app.admin/jogos --where "pkg='com.exemplo.jogo'"
 *   content query  --uri content://br.aninhaos.app.admin/tempo
 *   content update --uri content://br.aninhaos.app.admin/tempo --bind limite_min:i:30
 *   content update --uri content://br.aninhaos.app.admin/tempo --bind dormir_inicio:i:1170 --bind dormir_fim:i:390   (19:30 as 06:30; -1 desliga)
 *   content update --uri content://br.aninhaos.app.admin/tempo --bind dormir_liberar:i:1   (libera so hoje; 0 volta a valer)
 *   content update --uri content://br.aninhaos.app.admin/tempo --bind limite_s:i:660     (teste/QA)
 *   content update --uri content://br.aninhaos.app.admin/tempo --bind liberar:i:1
 *   content update --uri content://br.aninhaos.app.admin/tempo --bind blocos_fase:i:12    (QA: abre o Encaixar na fase 13; + --bind blocos_demo:i:1 monta sozinha)
 *   content update --uri content://br.aninhaos.app.admin/tempo --bind blocos_ver:i:30     (QA: mostra a figura 31 sem mexer no progresso; volta para a fase dela depois)
 *   content update --uri content://br.aninhaos.app.admin/tempo --bind letras_modo:i:1 --bind letras_item:i:0 (QA: Letras no cantinho 0 letras/1 nome/2 baloes/3 sons, item N; + letras_demo:i:1 completa sozinho)
 *   content update --uri content://br.aninhaos.app.admin/tempo --bind idioma:s:en           (idioma: pt padrao / en; igual a Area dos pais)
 *   content update --uri content://br.aninhaos.app.admin/tempo --bind carro_cena:i:3        (QA: Carrinho ja na cidade)
 *   content update --uri content://br.aninhaos.app.admin/tempo --bind dormir_musica_min:i:15 (QA: musica de dormir aos 15 min)
 *   content update --uri content://br.aninhaos.app.admin/tempo --bind limpar_agora:i:1       (QA #7: fecha ja os jogos em 2o plano)
 *   content query  --uri content://br.aninhaos.app.admin/uso    (uso dos ultimos 14 dias; dia 0 = hoje)
 *   content delete --uri content://br.aninhaos.app.admin/pin     (esqueceu o PIN: apaga SO o PIN)
 */
public class AdminProvider extends ContentProvider {
    public static final String AUTHORITY = "br.aninhaos.app.admin";
    private static final int SHELL_UID = 2000, ROOT_UID = 0;
    private static final int JOGOS = 1, TEMPO = 2, PIN = 3, USO = 4;
    private static final UriMatcher M = new UriMatcher(UriMatcher.NO_MATCH);
    private static final Pattern WHERE_PKG = Pattern.compile("^\\s*pkg\\s*=\\s*'([A-Za-z0-9_.]{1,200})'\\s*$");

    static {
        M.addURI(AUTHORITY, "jogos", JOGOS);
        M.addURI(AUTHORITY, "tempo", TEMPO);
        M.addURI(AUTHORITY, "pin", PIN);
        M.addURI(AUTHORITY, "uso", USO);
    }

    @Override
    public boolean onCreate() { return true; }

    private void enforceAdb() {
        int uid = Binder.getCallingUid();
        if (uid != SHELL_UID && uid != ROOT_UID) throw new SecurityException("so pelo adb dos responsaveis");
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        enforceAdb();
        long id = Binder.clearCallingIdentity();
        try {
            switch (M.match(uri)) {
                case JOGOS: {
                    MatrixCursor c = new MatrixCursor(new String[]{"pkg", "nome", "instalado"});
                    PackageManager pm = getContext().getPackageManager();
                    for (String pkg : Db.get(getContext()).allowedPackages()) {
                        String label = pkg;
                        int installed = 0;
                        try {
                            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                            label = String.valueOf(pm.getApplicationLabel(ai));
                            installed = 1;
                        } catch (PackageManager.NameNotFoundException ignored) { }
                        c.addRow(new Object[]{pkg, label, installed});
                    }
                    return c;
                }
                case TEMPO: {
                    MatrixCursor c = new MatrixCursor(new String[]{"limite_min", "limite_s", "restante_s", "bloqueado"});
                    long r = ScreenTime.remaining(getContext());
                    c.addRow(new Object[]{ScreenTime.limitMinutes(getContext()), ScreenTime.limitSeconds(getContext()),
                            r == Long.MAX_VALUE ? -1 : r / 1000, ScreenTime.isBlocked(getContext()) ? 1 : 0});
                    return c;
                }
                case USO: { // uso dos ultimos 14 dias (o mesmo dado do resumo semanal da Area dos pais)
                    MatrixCursor c = new MatrixCursor(new String[]{"dia", "tela", "segundos"});
                    long wall = System.currentTimeMillis();
                    long today = br.aninhaos.app.core.UsageStats.localDay(wall, java.util.TimeZone.getDefault().getOffset(wall));
                    for (br.aninhaos.app.core.UsageStats.Row r : Db.get(getContext()).usageDaily(today - 13)) {
                        c.addRow(new Object[]{r.day - today, r.key, r.secs});
                    }
                    return c;
                }
                default:
                    throw new IllegalArgumentException("uri desconhecida");
            }
        } finally {
            Binder.restoreCallingIdentity(id);
        }
    }

    @Override
    public Uri insert(Uri uri, ContentValues v) {
        enforceAdb();
        if (M.match(uri) != JOGOS) throw new IllegalArgumentException("so /jogos aceita insert");
        String pkg = v == null ? null : v.getAsString("pkg");
        long id = Binder.clearCallingIdentity();
        try {
            String why = GamePolicy.reject(getContext(), pkg);
            if (why != null) throw new IllegalArgumentException("recusado (" + pkg + "): " + why);
            Db db = Db.get(getContext());
            if (db.allowedPackages().contains(pkg)) return Uri.withAppendedPath(uri, pkg); // idempotente
            if (!db.addApp(pkg)) throw new IllegalStateException("biblioteca cheia (" + Db.MAX_GAMES + " jogos)");
            db.audit("JOGO_LIBERADO", pkg + " (adb)");
            return Uri.withAppendedPath(uri, pkg);
        } finally {
            Binder.restoreCallingIdentity(id);
        }
    }

    @Override
    public int delete(Uri uri, String selection, String[] args) {
        enforceAdb();
        if (M.match(uri) == PIN) {
            long id = Binder.clearCallingIdentity();
            try {
                new br.aninhaos.app.parental.PinStore(getContext()).clear();
                Db.get(getContext()).audit("PIN_APAGADO", "(adb)");
                return 1;
            } finally {
                Binder.restoreCallingIdentity(id);
            }
        }
        if (M.match(uri) != JOGOS) throw new IllegalArgumentException("so /jogos aceita delete");
        Matcher m = WHERE_PKG.matcher(selection == null ? "" : selection);
        if (!m.matches()) throw new IllegalArgumentException("use --where \"pkg='com.exemplo'\"");
        long id = Binder.clearCallingIdentity();
        try {
            Db db = Db.get(getContext());
            boolean had = db.allowedPackages().contains(m.group(1));
            db.removeApp(m.group(1));
            if (had) db.audit("JOGO_REMOVIDO", m.group(1) + " (adb)");
            return had ? 1 : 0;
        } finally {
            Binder.restoreCallingIdentity(id);
        }
    }

    @Override
    public int update(Uri uri, ContentValues v, String selection, String[] args) {
        enforceAdb();
        if (M.match(uri) != TEMPO || v == null) throw new IllegalArgumentException("so /tempo aceita update");
        long id = Binder.clearCallingIdentity();
        try {
            if (v.containsKey("simular_carga_s")) { // teste visual do indicador de carga
                Integer secs = v.getAsInteger("simular_carga_s");
                br.aninhaos.app.core.Widgets.Status.simulateChargingUntil =
                        android.os.SystemClock.uptimeMillis() + Math.max(0, Math.min(120, secs == null ? 0 : secs)) * 1000L;
                return 1;
            }
            if (v.containsKey("dormir_inicio") || v.containsKey("dormir_fim") || v.containsKey("dormir_liberar")) {
                Integer a = v.getAsInteger("dormir_inicio"), b = v.getAsInteger("dormir_fim"), rel = v.getAsInteger("dormir_liberar");
                if (a != null) {
                    if (a < -1 || a >= 24 * 60) throw new IllegalArgumentException("dormir_inicio entre -1 e 1439");
                    br.aninhaos.app.lock.Bedtime.setStart(getContext(), a);
                }
                if (b != null) {
                    if (b < 0 || b >= 24 * 60) throw new IllegalArgumentException("dormir_fim entre 0 e 1439");
                    br.aninhaos.app.lock.Bedtime.setEnd(getContext(), b);
                }
                if (rel != null) br.aninhaos.app.lock.Bedtime.releaseTonight(getContext(), rel != 0);
                br.aninhaos.app.core.Db.get(getContext()).audit("DORMIR_ADB", "inicio=" + a + " fim=" + b + " liberar=" + rel);
            } else if (v.containsKey("blocos_fase")) { // QA: abre o Encaixar numa fase (e libera ate ela)
                Integer f = v.getAsInteger("blocos_fase");
                int n = br.aninhaos.app.games.BlockLogic.FIGURES.length;
                if (f == null || f < 0 || f >= n) throw new IllegalArgumentException("blocos_fase entre 0 e " + (n - 1));
                android.content.SharedPreferences sp = getContext().getSharedPreferences("aninha_jogos", android.content.Context.MODE_PRIVATE);
                sp.edit().putInt("blocos_fase", f).putInt("blocos_max", Math.max(f, sp.getInt("blocos_max", 0))).commit();
                Db.get(getContext()).audit("BLOCOS_FASE_ADB", String.valueOf(f));
                Integer dm = v.getAsInteger("blocos_demo");
                br.aninhaos.app.games.BlocksActivity.demo = dm != null && dm != 0;
            } else if (v.containsKey("blocos_ver")) { // QA v0.7.9: mostra uma figura SEM mexer no progresso dela
                Integer f = v.getAsInteger("blocos_ver");
                int n = br.aninhaos.app.games.BlockLogic.FIGURES.length;
                if (f == null || f < 0 || f >= n) throw new IllegalArgumentException("blocos_ver entre 0 e " + (n - 1));
                br.aninhaos.app.games.BlocksActivity.preview = f;
                Integer dm = v.getAsInteger("blocos_demo");
                br.aninhaos.app.games.BlocksActivity.demo = dm != null && dm != 0;
            } else if (v.containsKey("idioma")) { // v0.9.0: mesmo efeito do botao na Area dos pais
                String lg = v.getAsString("idioma");
                if (!"pt".equals(lg) && !"en".equals(lg)) throw new IllegalArgumentException("idioma: pt ou en");
                br.aninhaos.app.core.Prefs.setLang(getContext(), lg);
                br.aninhaos.app.core.L.bump();
                Db.get(getContext()).audit("IDIOMA_ADB", lg);
            } else if (v.containsKey("letras_modo")) { // QA v0.8.0: abre o jogo Letras num cantinho/item
                Integer m = v.getAsInteger("letras_modo"), it = v.getAsInteger("letras_item"), dm = v.getAsInteger("letras_demo");
                if (m == null || m < 0 || m > 3) throw new IllegalArgumentException("letras_modo entre 0 e 3");
                br.aninhaos.app.games.LettersActivity.qaItem = it == null ? -1 : Math.max(-1, it);
                br.aninhaos.app.games.LettersActivity.qaDemo = dm != null && dm != 0;
                br.aninhaos.app.games.LettersActivity.qaMode = m;
            } else if (v.containsKey("dormir_musica_min")) { // QA: musica de dormir "ja tocando ha N min"
                Integer mn = v.getAsInteger("dormir_musica_min");
                if (mn == null || mn < 0 || mn > 120) throw new IllegalArgumentException("dormir_musica_min entre 0 e 120");
                br.aninhaos.app.lock.BedtimeActivity.qaMusicMinutes(mn);
            } else if (v.containsKey("limpar_agora")) { // QA #7: roda a limpeza agora, sem esperar 10 min
                return br.aninhaos.app.lock.BackgroundCleaner.run(getContext(), true);
            } else if (v.containsKey("carro_cena")) { // QA: abre o Carrinho num cenario (0..7)
                Integer sc = v.getAsInteger("carro_cena");
                if (sc == null || sc < 0 || sc >= br.aninhaos.app.games.CarLogic.SCENES) throw new IllegalArgumentException("carro_cena entre 0 e 7");
                br.aninhaos.app.games.CarActivity.qaScene = sc;
            } else if (v.containsKey("liberar")) {
                ScreenTime.release(getContext());
                br.aninhaos.app.lock.TimeUpActivity.dismiss();
            } else if (v.containsKey("limite_min")) {
                Integer m = v.getAsInteger("limite_min");
                if (m == null || m < 0 || m > 24 * 60) throw new IllegalArgumentException("limite_min entre 0 e 1440");
                ScreenTime.setLimitMinutes(getContext(), m);
            } else if (v.containsKey("limite_s")) {
                Integer s = v.getAsInteger("limite_s");
                if (s == null || s < 0 || s > 24 * 3600) throw new IllegalArgumentException("limite_s entre 0 e 86400");
                ScreenTime.setLimitMs(getContext(), s * 1000L, "adb/teste");
            } else {
                throw new IllegalArgumentException("use limite_min, limite_s, liberar ou dormir_*");
            }
            LockService.recheck(getContext());
            return 1;
        } finally {
            Binder.restoreCallingIdentity(id);
        }
    }

    @Override
    public String getType(Uri uri) { return null; }
}
