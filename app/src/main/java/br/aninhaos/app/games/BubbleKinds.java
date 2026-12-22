package br.aninhaos.app.games;

/**
 * Sorteio do tipo de bolha (B5), logica pura testada na JVM.
 * Decidido em 2026-11-27: 50% comuns, 40% com emoji, 10% com bichinho.
 */
public final class BubbleKinds {
    public static final int PLAIN = 0, EMOJI = 1, ANIMAL = 2;
    public static final double P_ANIMAL = 0.10, P_EMOJI = 0.40;

    public static final int SMILE = 0, STAR_EYES = 1, KISS = 2, WINK = 3, PARTY = 4, LOVE = 5, SURPRISE = 6;
    public static final int EMOJIS = 7;
    public static final int CAT = 0, DOG = 1, GOAT = 2, COW = 3, DUCK = 4, HEN = 5, PIG = 6;
    public static final int ANIMALS = 7;

    private BubbleKinds() {}

    /** u uniforme em [0,1). */
    public static int kind(double u) {
        if (u < P_ANIMAL) return ANIMAL;
        if (u < P_ANIMAL + P_EMOJI) return EMOJI;
        return PLAIN;
    }

    /** Sorteia o desenho evitando repetir o ultimo (variedade para a crianca). */
    public static int pickVariant(int count, int last, double u) {
        int v = (int) (u * count);
        if (v >= count) v = count - 1;
        if (count > 1 && v == last) v = (v + 1) % count;
        return v;
    }
}
