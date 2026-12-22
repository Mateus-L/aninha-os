package br.aninhaos.app.games;

/**
 * Logica pura do Passeio de carrinho (sem Android: testada na JVM).
 * O carrinho anda sem parar; os cenarios vao passando em ordem, cada um por SCENE_SCREENS telas,
 * com uma troca suave (cores misturadas) no fim de cada um. Cada cenario tem os seus acontecimentos.
 */
public final class CarLogic {
    private CarLogic() { }

    public static final int FARM = 0, BEACH = 1, FOREST = 2, CITY = 3, SNOW = 4, FLOWERS = 5, LAKE = 6, NIGHT = 7, SCENES = 8;

    public static final int E_BIRDS = 0, E_COW = 1, E_PIG = 2, E_CHICKEN = 3, E_GOAT = 4, E_DOG = 5, E_CAT = 6, E_DUCK = 7,
            E_FISH = 8, E_BOAT = 9, E_PLANE = 10, E_BALLOON = 11, E_BUTTERFLY = 12, E_RABBIT = 13, E_RAINBOW = 14,
            E_STAR = 15, E_SNOWFALL = 16, EVENTS = 17;

    /** Quantas larguras de tela dura cada cenario (com velocidade ~0,14 tela/s: ~23 s). */
    public static final float SCENE_SCREENS = 3.2f, BLEND = 0.18f;

    /** Acontecimentos possiveis em cada cenario. */
    public static final int[][] SCENE_EVENTS = {
        {E_COW, E_PIG, E_CHICKEN, E_GOAT, E_BIRDS, E_DOG},          // fazenda
        {E_FISH, E_BOAT, E_BIRDS, E_DOG, E_FISH},                   // praia
        {E_RABBIT, E_BUTTERFLY, E_BIRDS, E_RABBIT},                 // floresta
        {E_CAT, E_DOG, E_PLANE, E_BALLOON, E_BIRDS},                // cidade
        {E_SNOWFALL, E_GOAT, E_BIRDS, E_RABBIT},                    // montanha com neve
        {E_BUTTERFLY, E_RAINBOW, E_BALLOON, E_RABBIT, E_BUTTERFLY}, // campo de flores
        {E_DUCK, E_FISH, E_BUTTERFLY, E_DUCK, E_BIRDS},             // lago
        {E_STAR, E_CAT, E_PLANE, E_STAR},                           // noite
    };

    /** Cenario em que o carrinho esta, pela distancia percorrida (em larguras de tela). */
    public static int scene(float screens) {
        int s = (int) Math.floor(screens / SCENE_SCREENS);
        return ((s % SCENES) + SCENES) % SCENES;
    }

    /** Mistura (0..1) com o proximo cenario: 0 quase o tempo todo, sobe ate 1 no fim do cenario. */
    public static float blend(float screens) {
        float p = screens / SCENE_SCREENS;
        p -= (float) Math.floor(p);
        float from = 1f - BLEND;
        if (p <= from) return 0f;
        float k = (p - from) / BLEND;
        return k * k * (3 - 2 * k);
    }

    /** Sorteia o proximo acontecimento do cenario, evitando repetir o ultimo. */
    public static int pickEvent(int scene, int last, int seed) {
        int[] ev = SCENE_EVENTS[scene];
        int i = Math.abs(seed) % ev.length;
        for (int k = 0; k < ev.length && ev[i] == last; k++) i = (i + 1) % ev.length;
        return ev[i];
    }

    /** Mistura de cores ARGB. */
    public static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = (a >>> 24), ra = (a >> 16) & 255, ga = (a >> 8) & 255, ba = a & 255;
        int ab = (b >>> 24), rb = (b >> 16) & 255, gb = (b >> 8) & 255, bb = b & 255;
        return ((int) (aa + (ab - aa) * t) << 24) | ((int) (ra + (rb - ra) * t) << 16) | ((int) (ga + (gb - ga) * t) << 8)
                | (int) (ba + (bb - ba) * t);
    }
}
