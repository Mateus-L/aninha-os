package br.aninhaos.app.lock;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Calendar;

/** Hora de dormir: configuracao (Area dos pais) + consulta do relogio local. */
public final class Bedtime {
    private static final String PREFS = "aninha_dormir", K_START = "inicio", K_END = "fim", K_SKIP = "liberado_dia";
    public static final int[] START_OPTIONS = {BedtimeRule.OFF, 19 * 60, 19 * 60 + 30, 20 * 60, 20 * 60 + 30, 21 * 60};
    public static final int[] END_OPTIONS = {6 * 60, 6 * 60 + 30, 7 * 60, 7 * 60 + 30};

    private Bedtime() { }

    private static SharedPreferences sp(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    public static BedtimeRule rule(Context c) {
        SharedPreferences s = sp(c);
        return new BedtimeRule(s.getInt(K_START, BedtimeRule.OFF), s.getInt(K_END, 6 * 60 + 30), s.getLong(K_SKIP, -1));
    }

    public static void setStart(Context c, int min) { sp(c).edit().putInt(K_START, min).apply(); }

    public static void setEnd(Context c, int min) { sp(c).edit().putInt(K_END, min).apply(); }

    static long today(Calendar cal) {
        return (cal.getTimeInMillis() + cal.get(Calendar.ZONE_OFFSET) + cal.get(Calendar.DST_OFFSET)) / 86_400_000L;
    }

    static int minuteOfDay(Calendar cal) { return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE); }

    public static boolean isNow(Context c) {
        Calendar cal = Calendar.getInstance();
        return rule(c).active(today(cal), minuteOfDay(cal));
    }

    /** Dentro da janela, mas liberada pelo adulto para hoje? */
    public static boolean releasedNow(Context c) {
        Calendar cal = Calendar.getInstance();
        BedtimeRule r = rule(c);
        return r.inWindow(minuteOfDay(cal)) && !r.active(today(cal), minuteOfDay(cal));
    }

    /** Libera a janela de hoje (a que ja comecou, ou a proxima a comecar hoje). */
    public static void releaseTonight(Context c, boolean release) {
        Calendar cal = Calendar.getInstance();
        BedtimeRule r = rule(c);
        long day = today(cal);
        int m = minuteOfDay(cal);
        long w = r.inWindow(m) ? r.windowDay(day, m) : day;
        sp(c).edit().putLong(K_SKIP, release ? w : -1).apply();
    }

    public static long msUntilStart(Context c) {
        Calendar cal = Calendar.getInstance();
        return rule(c).msUntilStart(minuteOfDay(cal), cal.get(Calendar.SECOND));
    }
}
