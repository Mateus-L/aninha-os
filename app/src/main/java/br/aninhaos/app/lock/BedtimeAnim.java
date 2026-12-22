package br.aninhaos.app.lock;

/**
 * Animacoes da Hora de dormir (logica pura, testada na JVM): bocejo da gatinha e ovelhinhas pulando.
 *
 * Bocejo: a boca abre devagar, fica aberta e fecha (curva suave, sem tranco).
 * Ovelhinha: entra pela esquerda trotando, da um pulo grande por cima da gatinha (o ponto mais alto fica
 * acima do gorrinho) e sai pela direita trotando. Velocidade horizontal constante: calma, previsivel.
 */
public final class BedtimeAnim {
    private BedtimeAnim() { }

    /** Duracao do bocejo (ms). */
    public static final long YAWN_MS = 2200;

    /** Abertura da boca (0..1) no instante u (0..1) do bocejo: abre ate 35%, segura ate 65%, fecha ate 100%. */
    public static float yawnOpen(float u) {
        if (u <= 0 || u >= 1) return 0;
        if (u < 0.35f) return smooth(u / 0.35f);
        if (u < 0.65f) return 1f;
        return smooth((1f - u) / 0.35f);
    }

    static float smooth(float x) {
        x = Math.max(0f, Math.min(1f, x));
        return x * x * (3 - 2 * x);
    }

    /**
     * Caminho de uma ovelhinha: tudo em pixels da tela. half = meia-largura do desenho da ovelha.
     * groundY = altura do centro da ovelha no chao; apexY = altura do centro no ponto mais alto do pulo.
     */
    public static final class SheepPath {
        public final float x0, x1, jumpA, jumpB, groundY, apexY, half;

        public SheepPath(float screenW, float catX, float catHalfW, float groundY, float apexY, float half) {
            this.half = half;
            this.x0 = -half * 1.3f;            // nasce fora da tela, na esquerda
            this.x1 = screenW + half * 1.3f;   // some fora da tela, na direita
            float margin = half * 0.9f;
            this.jumpA = catX - catHalfW - margin; // decola antes da caminha
            this.jumpB = catX + catHalfW + margin; // aterrissa depois da caminha
            this.groundY = groundY;
            this.apexY = apexY;
        }

        public float x(float u) { return x0 + (x1 - x0) * clamp01(u); }

        /** Fração do pulo (0..1) na posicao x; fora do pulo, -1. */
        public float jumpFrac(float x) {
            if (x <= jumpA || x >= jumpB) return -1;
            return (x - jumpA) / (jumpB - jumpA);
        }

        public boolean airborne(float u) { return jumpFrac(x(u)) >= 0; }

        /** Centro vertical: parabola no pulo; no chao, pulinhos baixos do trote. */
        public float y(float u) {
            float x = x(u), v = jumpFrac(x);
            if (v >= 0) return groundY - (groundY - apexY) * 4f * v * (1f - v);
            float hop = (float) Math.abs(Math.sin(x / (half * 1.6f) * Math.PI));
            return groundY - hop * half * 0.22f;
        }

        /** Inclinacao (graus): nariz para cima subindo, para baixo descendo; no chao, reta. */
        public float angle(float u) {
            float v = jumpFrac(x(u));
            return v < 0 ? 0f : -16f * (1f - 2f * v);
        }

        /** O toque (tx, ty) acertou a ovelhinha que esta no instante u? (area um pouco maior que o desenho) */
        public boolean hit(float u, float tx, float ty) {
            float dx = tx - x(u), dy = ty - y(u), r = half * 1.35f;
            return dx * dx + dy * dy <= r * r;
        }
    }

    static float clamp01(float u) { return Math.max(0f, Math.min(1f, u)); }
}
