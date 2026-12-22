package br.aninhaos.app.games;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Logica pura do jogo da gatinha (sem Android: testada na JVM em tests/RunTests.java).
 *
 * Unidades: coordenadas da gatinha em "R" (raio da cabeca). (0,0) = centro do corpo;
 * y cresce para baixo. Assim a espuma acompanha a gatinha quando ela respira, pula ou anda.
 */
public final class PetLogic {
    private PetLogic() { }

    // ------------------------------------------------------------------ necessidades

    /** Fome, limpeza e diversao em 0..1. Caem devagar com o tempo de parede (mesmo com o app fechado). */
    public static final class Needs {
        public static final int FOOD = 0, CLEAN = 1, FUN = 2;
        /** Horas para ir de cheio (1) a vazio (0). */
        static final float[] HOURS_TO_EMPTY = {3f, 6f, 2.5f};
        public static final float LOW = 0.35f;
        public final float[] v = {0.6f, 0.6f, 0.6f};
        public long lastMs;

        public Needs(long nowMs) { lastMs = nowMs; }

        /** Aplica a queda desde a ultima vez. Relogio voltando para tras nao "enche" nada. */
        public void decay(long nowMs) {
            long dt = nowMs - lastMs;
            if (dt <= 0) { lastMs = Math.max(lastMs, nowMs); return; }
            float h = Math.min(dt, 7L * 24 * 3600 * 1000) / 3600000f;
            for (int i = 0; i < 3; i++) v[i] = clamp(v[i] - h / HOURS_TO_EMPTY[i]);
            lastMs = nowMs;
        }

        public void add(int k, float amt) { v[k] = clamp(v[k] + amt); }

        public boolean low(int k) { return v[k] < LOW; }

        /** A necessidade mais baixa, ou -1 se nenhuma esta baixa (a gatinha nao pede nada). */
        public int mostNeeded() {
            int best = -1;
            for (int i = 0; i < 3; i++) if (low(i) && (best < 0 || v[i] < v[best])) best = i;
            return best;
        }

        public float mood() { return (v[0] + v[1] + v[2]) / 3f; }
    }

    static float clamp(float x) { return x < 0 ? 0 : (x > 1 ? 1 : x); }

    // ------------------------------------------------------------------ corpo (para espuma e agua)

    /** A gatinha sentada: cabeca (circulo) + corpo (elipse). Em unidades de R, relativo ao centro. */
    public static final float HEAD_Y = -1.15f, HEAD_R = 0.88f;
    public static final float BODY_Y = 0.35f, BODY_RX = 0.82f, BODY_RY = 0.95f;

    public static boolean onBody(float x, float y) {
        float hx = x, hy = y - HEAD_Y;
        if (hx * hx + hy * hy <= HEAD_R * HEAD_R) return true;
        float bx = x / BODY_RX, by = (y - BODY_Y) / BODY_RY;
        return bx * bx + by * by <= 1f;
    }

    /** Topo do corpo na coluna x (onde a agua do chuveiro bate primeiro); NaN se a coluna nao passa pela gatinha. */
    public static float topAt(float x) {
        float best = Float.NaN;
        if (Math.abs(x) <= HEAD_R) best = HEAD_Y - (float) Math.sqrt(HEAD_R * HEAD_R - x * x);
        if (Math.abs(x) <= BODY_RX) {
            float t = BODY_Y - BODY_RY * (float) Math.sqrt(1 - (x / BODY_RX) * (x / BODY_RX));
            if (Float.isNaN(best) || t < best) best = t;
        }
        return best;
    }

    // ------------------------------------------------------------------ espuma

    /** Bolhas de espuma grudadas no corpo. Cada uma: x, y, raio (em R) e fase (para tremelicar). */
    public static final class Foam {
        /** v0.7.2: 220 bolhas maiores (antes 110) para a espuma cobrir a gatinha inteira. */
        public static final int MAX = 220;
        public final List<float[]> blobs = new ArrayList<>();
        private final Random rnd;
        /** Quantas bolhas ja foram feitas neste banho (para saber se houve banho de verdade). */
        public int made;

        public Foam(Random rnd) { this.rnd = rnd; }

        /**
         * Esfregar o sabonete em (x, y): nasce um cacho de 3-5 bolhas, so em cima do corpo,
         * sem empilhar tudo no mesmo ponto. Devolve quantas nasceram.
         */
        public int rub(float x, float y) {
            if (!onBody(x, y)) return 0;
            int n = 0;
            int want = 3 + rnd.nextInt(3);
            for (int k = 0; k < want && blobs.size() < MAX; k++) {
                float bx = x + (rnd.nextFloat() - 0.5f) * 0.42f, by = y + (rnd.nextFloat() - 0.5f) * 0.42f;
                if (!onBody(bx, by)) continue;
                float br = 0.12f + rnd.nextFloat() * 0.11f;
                if (crowded(bx, by, br)) continue;
                blobs.add(new float[]{bx, by, br, rnd.nextFloat() * 6.28f});
                n++;
            }
            made += n;
            return n;
        }

        /**
         * Ja tem bolha perto demais? Centros a menos de 55% da soma dos raios ficariam empilhados: a bolha nova
         * vai para um lugar ainda sem espuma. Assim, esfregando a gatinha toda, a espuma cobre o corpo inteiro
         * (e onde ja esta coberto o sabonete so faz o barulhinho).
         */
        private boolean crowded(float x, float y, float r) {
            for (float[] b : blobs) {
                float dx = b[0] - x, dy = b[1] - y, min = 0.55f * (b[2] + r);
                if (dx * dx + dy * dy < min * min) return true;
            }
            return false;
        }

        /** Fracao do corpo (grade de pontos) coberta por espuma, 0..1. Para testes e para saber se "ensaboou tudo". */
        public float coverage() {
            int in = 0, cov = 0;
            for (float y = HEAD_Y - HEAD_R; y <= BODY_Y + BODY_RY; y += 0.08f) {
                for (float x = -BODY_RX; x <= BODY_RX; x += 0.08f) {
                    if (!onBody(x, y)) continue;
                    in++;
                    for (float[] b : blobs) {
                        float dx = b[0] - x, dy = b[1] - y;
                        if (dx * dx + dy * dy <= b[2] * b[2]) { cov++; break; }
                    }
                }
            }
            return in == 0 ? 0 : cov / (float) in;
        }

        /** Agua caindo na faixa [x0, x1] abaixo de yTop: tira a espuma ali. Devolve quantas sairam. */
        public int rinse(float x0, float x1, float yTop) {
            int removed = 0;
            for (int i = blobs.size() - 1; i >= 0; i--) {
                float[] b = blobs.get(i);
                if (b[0] >= x0 && b[0] <= x1 && b[1] >= yTop) { blobs.remove(i); removed++; }
            }
            return removed;
        }

        public boolean clean() { return blobs.isEmpty(); }

        public void reset() { blobs.clear(); made = 0; }
    }

    // ------------------------------------------------------------------ bola

    /** Bola com gravidade, quique no chao e nas paredes. Unidades: pixels e segundos. */
    public static final class Ball {
        public float x, y, vx, vy, r, spin;
        public static final float GRAVITY = 2600f, BOUNCE = 0.72f, WALL_BOUNCE = 0.8f, ROLL_FRICTION = 0.985f;

        public Ball(float x, float y, float r) { this.x = x; this.y = y; this.r = r; }

        /**
         * Avanca dt segundos dentro de [left, right] com chao em floorY.
         * Devolve a velocidade do maior impacto (0 = nao quicou), para o volume do "poc".
         */
        public float step(float dt, float left, float right, float floorY) {
            float impact = 0;
            vy += GRAVITY * dt;
            x += vx * dt;
            y += vy * dt;
            if (y + r > floorY) {
                y = floorY - r;
                if (vy > 0) {
                    impact = Math.max(impact, vy);
                    vy = -vy * BOUNCE;
                    if (Math.abs(vy) < 120f) { vy = 0; impact = impact > 200f ? impact : 0; }
                }
                vx *= ROLL_FRICTION;
                if (Math.abs(vx) < 4f) vx = 0;
            }
            if (x - r < left) { x = left + r; if (vx < 0) { impact = Math.max(impact, -vx); vx = -vx * WALL_BOUNCE; } }
            if (x + r > right) { x = right - r; if (vx > 0) { impact = Math.max(impact, vx); vx = -vx * WALL_BOUNCE; } }
            if (y - r < 0) { y = r; if (vy < 0) vy = -vy * 0.5f; }
            spin += vx * dt / r;
            return impact;
        }

        public boolean resting(float floorY) { return vx == 0 && vy == 0 && y + r >= floorY - 0.5f; }
    }
}
