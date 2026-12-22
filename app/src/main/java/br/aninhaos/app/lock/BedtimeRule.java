package br.aninhaos.app.lock;

/**
 * Regra da hora de dormir (logica pura, testada na JVM).
 *
 * Janela de [inicio, fim) em minutos do dia; pode atravessar a meia-noite (ex.: 19:30 ate 06:30).
 * "Liberar so hoje": guarda o dia (dia epoch, no fuso local) em que a janela COMECOU; vale so para ela.
 */
public final class BedtimeRule {
    public static final int OFF = -1;
    public final int startMin, endMin; // OFF = desligada
    public final long skipDay;          // dia da janela liberada (ou -1)

    public BedtimeRule(int startMin, int endMin, long skipDay) {
        this.startMin = startMin;
        this.endMin = endMin;
        this.skipDay = skipDay;
    }

    /** Musica da Hora de dormir: cheia nos primeiros 5 min, depois baixa devagar ate o silencio aos 30 min. */
    public static final long MUSIC_FULL_MS = 5 * 60_000L, MUSIC_END_MS = 30 * 60_000L;

    /** Volume relativo (0..1) da musica depois de elapsedMs tocando. Curva suave (o ouvido percebe log). */
    public static float musicLevel(long elapsedMs) {
        if (elapsedMs <= MUSIC_FULL_MS) return 1f;
        if (elapsedMs >= MUSIC_END_MS) return 0f;
        float k = 1f - (elapsedMs - MUSIC_FULL_MS) / (float) (MUSIC_END_MS - MUSIC_FULL_MS);
        return k * (float) Math.sqrt(k); // k^1.5: cai mais no fim, sem degrau
    }

    public boolean enabled() { return startMin >= 0 && endMin >= 0 && startMin != endMin; }

    /** Dentro da janela (sem olhar a liberacao)? */
    public boolean inWindow(int minuteOfDay) {
        if (!enabled()) return false;
        if (startMin < endMin) return minuteOfDay >= startMin && minuteOfDay < endMin;
        return minuteOfDay >= startMin || minuteOfDay < endMin; // atravessa a meia-noite
    }

    /** Dia em que comecou a janela atual (para "liberar so hoje"). So faz sentido se inWindow. */
    public long windowDay(long day, int minuteOfDay) {
        return (startMin > endMin && minuteOfDay < endMin) ? day - 1 : day;
    }

    public boolean active(long day, int minuteOfDay) {
        return inWindow(minuteOfDay) && windowDay(day, minuteOfDay) != skipDay;
    }

    /** Milissegundos ate o proximo inicio (ignora a liberacao); Long.MAX_VALUE se desligada. */
    public long msUntilStart(int minuteOfDay, int secondOfMinute) {
        if (!enabled()) return Long.MAX_VALUE;
        int d = startMin - minuteOfDay;
        if (d <= 0) d += 24 * 60;
        return d * 60_000L - secondOfMinute * 1000L;
    }

    /** "19:30" */
    public static String hhmm(int min) {
        return String.format(java.util.Locale.US, "%02d:%02d", min / 60, min % 60);
    }
}
