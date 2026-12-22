package br.aninhaos.app.lock;

/**
 * Logica pura do tempo de uso (B1), sem Android: testada na JVM (tests/RunTests).
 *
 * Regras decididas pelo responsavel (2026-11-27):
 *  - o tempo e corrido: conta com a tela apagada e com o tablet desligado;
 *  - acabou o tempo: bloqueia tudo ate o PIN, que libera uma nova sessao.
 *
 * Anti-burla:
 *  - o prazo e guardado como horario absoluto (relogio de parede): desligar/reiniciar nao pausa nem zera;
 *  - mexer no relogio do sistema nao da mais tempo: vale sempre o MENOR entre
 *    (a) prazo pelo relogio de parede e (b) o que restava no ultimo checkpoint menos o tempo
 *    corrido desde o boot (elapsedRealtime, que o usuario nao altera).
 *    Se houve reboot (ou o relogio pulou), (b) congela no valor do checkpoint: nunca aumenta.
 */
public final class SessionClock {
    public static final long MIN = 60_000L;
    public static final long WARN_10 = 10 * MIN, WARN_5 = 5 * MIN;
    /** Bits de "warned". */
    public static final int W10 = 1, W5 = 2, WEND = 4;
    /** Horario do boot avancou mais que isto = houve reboot (ou o relogio foi adiantado). */
    static final long BOOT_TOLERANCE_MS = 60_000L;

    /** Estado persistido. limitMs <= 0 = tempo de uso desligado. */
    public static final class State {
        public long limitMs;
        public long deadlineWall;
        public long ckptRemaining;
        public long ckptElapsed;
        public long ckptBootWall; // nowWall - nowElapsed no checkpoint
        public int warned;

        public boolean enabled() { return limitMs > 0; }
    }

    public enum Warning { NONE, TEN, FIVE, END }

    private SessionClock() {}

    /** Comeca uma sessao nova agora (responsavel configurou o limite ou liberou com o PIN). */
    public static void start(State s, long limitMs, long nowWall, long nowElapsed) {
        s.limitMs = Math.max(0, limitMs);
        s.deadlineWall = nowWall + s.limitMs;
        s.ckptRemaining = s.limitMs;
        s.ckptElapsed = nowElapsed;
        s.ckptBootWall = nowWall - nowElapsed;
        s.warned = 0;
    }

    /** Tempo restante (ms). Long.MAX_VALUE se desligado. Nunca negativo. */
    public static long remaining(State s, long nowWall, long nowElapsed) {
        if (!s.enabled()) return Long.MAX_VALUE;
        long byWall = s.deadlineWall - nowWall;
        long bootWall = nowWall - nowElapsed;
        // Mesmo boot: elapsed nao voltou e o "horario do boot" nao andou para frente.
        // (Relogio atrasado faz o horario do boot recuar -> continua sendo o mesmo boot e o elapsed vale.
        //  Reboot ou relogio adiantado o fazem avancar -> elapsed congela; o relogio de parede ja restringe.)
        boolean sameBoot = nowElapsed >= s.ckptElapsed && bootWall - s.ckptBootWall <= BOOT_TOLERANCE_MS;
        long byElapsed = sameBoot ? s.ckptRemaining - (nowElapsed - s.ckptElapsed) : s.ckptRemaining;
        return Math.max(0L, Math.min(byWall, byElapsed));
    }

    /**
     * Grava o checkpoint (chamar a cada verificacao). Se o relogio de parede foi atrasado,
     * o prazo absoluto e puxado para nao "devolver" tempo depois.
     */
    public static void checkpoint(State s, long remaining, long nowWall, long nowElapsed) {
        if (!s.enabled()) return;
        s.ckptRemaining = remaining;
        s.ckptElapsed = nowElapsed;
        s.ckptBootWall = nowWall - nowElapsed;
        s.deadlineWall = Math.min(s.deadlineWall, nowWall + remaining);
    }

    /**
     * Qual aviso tocar agora (cada um uma unica vez por sessao). Marca no estado.
     * - 10 min: so se a sessao tem mais de 10 min e ainda falta mais de 5;
     * - 5 min: so se a sessao tem mais de 5 min. Se o 10 foi pulado (tablet desligado), toca so o 5;
     * - END: fim do tempo (fala "hora de descansar" uma vez).
     */
    public static Warning due(State s, long remaining) {
        if (!s.enabled()) return Warning.NONE;
        if (remaining <= 0) {
            if ((s.warned & WEND) != 0) return Warning.NONE;
            s.warned |= WEND | W5 | W10;
            return Warning.END;
        }
        if (remaining <= WARN_5) {
            if ((s.warned & W5) != 0 || s.limitMs <= WARN_5) return Warning.NONE;
            s.warned |= W5 | W10;
            return Warning.FIVE;
        }
        if (remaining <= WARN_10) {
            if ((s.warned & W10) != 0 || s.limitMs <= WARN_10) return Warning.NONE;
            s.warned |= W10;
            return Warning.TEN;
        }
        return Warning.NONE;
    }

    /** "12 min", "1 min", "menos de 1 min" (area dos responsaveis). */
    public static String human(long remaining) {
        if (remaining == Long.MAX_VALUE) return br.aninhaos.app.core.L.t("sem limite", "no limit");
        if (remaining <= 0) return br.aninhaos.app.core.L.t("esgotado", "used up");
        long m = remaining / MIN;
        if (m < 1) return br.aninhaos.app.core.L.t("menos de 1 min", "less than 1 min");
        if (m < 60) return m + " min";
        return (m / 60) + " h " + (m % 60) + " min";
    }
}
