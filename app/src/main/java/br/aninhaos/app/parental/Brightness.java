package br.aninhaos.app.parental;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Context;
import android.provider.Settings;
import android.view.WindowManager;

/**
 * Brilho da tela do tablet inteiro (area dos pais).
 *
 * - Enquanto arrasta: muda so a janela atual (instantaneo, sem gravar nada).
 * - Ao soltar: grava o brilho do sistema (Settings.System, modo manual) e devolve a janela ao padrao,
 *   para valer em tudo, inclusive dentro dos jogos.
 * - Minimo de 10%: com 0 a tela fica preta e a crianca (ou o adulto) acha que o tablet desligou.
 */
public final class Brightness {
    public static final int MIN_PCT = BrightnessMath.MIN_PCT, MAX_PCT = BrightnessMath.MAX_PCT;

    private Brightness() { }

    public static int toLevel(int pct) { return BrightnessMath.toLevel(pct); }

    public static int toPct(int level) { return BrightnessMath.toPct(level); }

    public static int currentPct(Context c) {
        try {
            return toPct(Settings.System.getInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS));
        } catch (Settings.SettingNotFoundException e) {
            return 60;
        }
    }

    public static void preview(Activity a, int pct) {
        WindowManager.LayoutParams lp = a.getWindow().getAttributes();
        lp.screenBrightness = toLevel(pct) / 255f;
        a.getWindow().setAttributes(lp);
    }

    /** Grava o brilho do sistema. false se o Android recusar (sem permissao). */
    public static boolean apply(Activity a, int pct) {
        boolean ok;
        try {
            ContentResolver cr = a.getContentResolver();
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
            ok = Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, toLevel(pct));
        } catch (SecurityException e) {
            ok = false;
        }
        WindowManager.LayoutParams lp = a.getWindow().getAttributes();
        lp.screenBrightness = ok ? WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE : toLevel(pct) / 255f;
        a.getWindow().setAttributes(lp);
        return ok;
    }
}
