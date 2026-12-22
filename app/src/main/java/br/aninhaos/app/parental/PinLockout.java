package br.aninhaos.app.parental;

/**
 * Politica de bloqueio progressivo (ADR-004). Java puro, testavel.
 * Ate 4 erros: sem bloqueio. No 5o erro: 30 s. A cada erro seguinte o tempo dobra, ate 15 min.
 */
public final class PinLockout {
    public static final int FREE_ATTEMPTS = 4;
    public static final long BASE_MS = 30_000L;
    public static final long MAX_MS = 15 * 60_000L;

    private PinLockout() {}

    /** Duracao do bloqueio aplicado depois de {@code failures} erros consecutivos. */
    public static long lockMsAfter(int failures) {
        if (failures <= FREE_ATTEMPTS) return 0L;
        int exp = Math.min(failures - FREE_ATTEMPTS - 1, 10); // limita o shift
        long ms = BASE_MS << exp;
        return Math.min(ms, MAX_MS);
    }
}
