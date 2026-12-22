package br.aninhaos.app.games;

/**
 * Logica pura do jogo Ferramentas (sem Android: testada na JVM).
 * Spinner com inercia, mola amortecida, catraca com "dentes" e plastico-bolha.
 */
public final class ToolsLogic {
    private ToolsLogic() { }

    /** Diferenca entre dois angulos (graus) no intervalo (-180, 180]. */
    public static float angleDelta(float from, float to) {
        float d = (to - from) % 360f;
        if (d > 180f) d -= 360f;
        if (d <= -180f) d += 360f;
        return d;
    }

    /** Spinner: velocidade angular (graus/s) com atrito; para sozinho em alguns segundos. */
    public static final class Spinner {
        public static final float MAX_W = 2400f, FRICTION = 0.55f, STOP_W = 12f;
        public float angle, w;

        /** Dedo soltou girando: velocidade do dedo vira a do spinner (limitada). */
        public void fling(float wDegS) { w = Math.max(-MAX_W, Math.min(MAX_W, wDegS)); }

        public void step(float dt) {
            angle = (angle + w * dt) % 360f;
            // atrito proporcional + um pouco constante: gira bastante e desacelera devagar
            float dec = Math.abs(w) * FRICTION * dt + 20f * dt;
            w = Math.abs(w) <= dec ? 0f : w - Math.signum(w) * dec;
            if (Math.abs(w) < STOP_W) w = 0f;
        }

        /** 0..1 para volume do zumbido. */
        public float level() { return Math.min(1f, Math.abs(w) / 1500f); }
    }

    /** Mola: deslocamento (unidades de tela) com oscilacao amortecida apos soltar. */
    public static final class Spring {
        public static final float K = 120f, DAMP = 3.2f, MAX = 1f;
        public float x, v;

        public void pull(float to) { x = Math.max(-MAX, Math.min(MAX, to)); v = 0f; }

        public void step(float dt) {
            // integra em passos pequenos para nao explodir com dt grande
            int n = Math.max(1, (int) Math.ceil(dt / 0.008f));
            float h = dt / n;
            for (int i = 0; i < n; i++) {
                float a = -K * x - DAMP * v;
                v += a * h;
                x += v * h;
            }
            if (Math.abs(x) < 0.002f && Math.abs(v) < 0.02f) { x = 0f; v = 0f; }
        }

        public boolean resting() { return x == 0f && v == 0f; }
    }

    /** Catraca: conta quantos "dentes" (a cada STEP graus) foram passados ao girar. */
    public static final class Ratchet {
        public static final float STEP = 30f;
        public float angle;   // angulo acumulado
        private float lastTooth;

        /** Gira d graus; devolve quantos cliques soaram (0, 1, 2...). */
        public int turn(float d) {
            angle += d;
            int clicks = 0;
            while (angle - lastTooth >= STEP) { lastTooth += STEP; clicks++; }
            while (lastTooth - angle >= STEP) { lastTooth -= STEP; clicks++; }
            return clicks;
        }

        /** Dente atual (0..11), para acender a luzinha certa. */
        public int tooth() { return ((int) Math.floor(lastTooth / STEP) % 12 + 12) % 12; }
    }

    /** Plastico-bolha: grade cols x rows; true = estourada. */
    public static final class Wrap {
        public final int cols, rows;
        public final boolean[] popped;

        public Wrap(int cols, int rows) { this.cols = cols; this.rows = rows; popped = new boolean[cols * rows]; }

        /** Celula em (u, v) normalizados 0..1 dentro do plastico; -1 fora. */
        public int cellAt(float u, float v) {
            if (u < 0 || v < 0 || u >= 1 || v >= 1) return -1;
            return (int) (v * rows) * cols + (int) (u * cols);
        }

        /** Estoura a bolha da celula; true se estourou agora (nao estava estourada). */
        public boolean pop(int i) {
            if (i < 0 || i >= popped.length || popped[i]) return false;
            popped[i] = true;
            return true;
        }

        public boolean allPopped() {
            for (boolean b : popped) if (!b) return false;
            return true;
        }

        public void refill() { java.util.Arrays.fill(popped, false); }
    }
}
