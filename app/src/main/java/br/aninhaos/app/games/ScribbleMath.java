package br.aninhaos.app.games;

/** Matematica pura (testavel sem Android). */
public final class ScribbleMath {
    private ScribbleMath() { }

    /** Nivel alvo 0..1 pela velocidade do traco: ate ~4% da altura/s e silencio; ~1,4 alturas/s = maximo. */
    public static float target(float speedPxS, float viewH) {
        float n = speedPxS / Math.max(1f, viewH);
        float v = (n - 0.04f) / 1.4f;
        return v < 0 ? 0 : v > 1 ? 1 : (float) Math.sqrt(v); // raiz: traco lento ja se ouve
    }

    /** Sobe rapido (~60 ms), desce mais devagar (~150 ms). */
    public static float smooth(float cur, float target, float dt) {
        float tau = target > cur ? 0.06f : 0.15f;
        float k = 1f - (float) Math.exp(-dt / tau);
        return cur + (target - cur) * k;
    }

    /** Traco rapido soa um pouco mais agudo/rapido (0.85..1.15). */
    public static float rate(float level) { return 0.85f + 0.3f * level; }
}
