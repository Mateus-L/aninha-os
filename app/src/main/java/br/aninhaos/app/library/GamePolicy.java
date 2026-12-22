package br.aninhaos.app.library;

import android.content.Context;
import android.content.pm.PackageManager;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Regras de quais apps podem virar "jogo" na area infantil (seletor e liberacao pela ponte). */
public final class GamePolicy {
    /** Ferramentas do sistema que nunca devem virar "jogo". */
    public static final Set<String> EXCLUDED = new HashSet<>(Arrays.asList(
            "com.android.settings", "com.topjohnwu.magisk", "com.android.vending", "com.android.browser",
            "com.android.chrome", "com.sec.android.app.myfiles", "com.android.packageinstaller",
            "com.sec.android.app.sbrowser", "com.android.email", "com.android.contacts", "com.android.mms",
            "com.android.phone", "com.sec.android.app.camera", "com.android.gallery3d", "com.sec.android.gallery3d"));

    /** Resultado da validacao de um pacote. null = pode. */
    public static String reject(Context c, String pkg) {
        if (pkg == null || !pkg.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+") || pkg.length() > 200) return "pacote invalido";
        if (pkg.equals(c.getPackageName())) return "e o proprio Aninha OS";
        if (EXCLUDED.contains(pkg)) return "ferramenta do sistema (bloqueada)";
        PackageManager pm = c.getPackageManager();
        try {
            pm.getApplicationInfo(pkg, 0);
        } catch (PackageManager.NameNotFoundException e) {
            return "nao instalado";
        }
        if (pm.getLaunchIntentForPackage(pkg) == null) return "sem tela de abertura (nao e um app para abrir)";
        return null;
    }

    private GamePolicy() {}
}
