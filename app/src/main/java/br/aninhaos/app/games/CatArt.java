package br.aninhaos.app.games;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * Desenho da gatinha laranja de corpo inteiro, sentada de frente (mesma gatinha das Bolhas e do Caminho).
 *
 * Tudo em pixels calculados a mao (sem canvas.scale): no Android 4.2 com aceleracao por hardware,
 * formas desenhadas com escala ficam borradas (o cache de formas rasteriza antes de escalar).
 * Unidades de desenho em R (raio da cabeca), com (0,0) no centro do corpo; ver {@link PetLogic}.
 */
public final class CatArt {
    public static final int EYE_OPEN = 0, EYE_BLINK = 1, EYE_HAPPY = 2, EYE_SQUEEZE = 3, EYE_SLEEPY = 4, EYE_WIDE = 5;
    public static final int MOUTH_SMILE = 0, MOUTH_OPEN = 1, MOUTH_LICK = 2;

    static final int FUR = 0xFFF7A35C, FUR_DARK = 0xFFE8833A, FUR_WET = 0xFFE08D47, FUR_WET_DARK = 0xFFC9702A;
    static final int CREAM = 0xFFFFEAD6, PINK = 0xFFF4C9D8, NOSE = 0xFFF08A7E, DARK = 0xFF41414A, TONGUE = 0xFFF27C8C;

    /** Pose do quadro atual. O jogo muda estes campos; o desenho so le. */
    public static final class Pose {
        public int eyes = EYE_OPEN, mouth = MOUTH_SMILE;
        public float mouthOpen;          // 0..1
        public float lookX, lookY;       // -1..1 (pupilas)
        public float breath;             // -1..1 (respiracao: estica/achata o corpo)
        public float tail;               // angulo do rabo em radianos (balanca)
        public float earL, earR;         // giro das orelhas (radianos, mexidinha)
        public float earsDown;           // 0..1 (molhada ou com agua caindo)
        public float pawR, pawL;         // 0..1 (pata levantada para bater na bola / esfregar a barriga)
        public float wet;                // 0..1
        public float lean;               // inclinacao da cabeca (radianos)
        public boolean blush;
        public boolean nightcap;         // gorrinho de dormir
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private float cx, cy, R;
    /**
     * Cada forma tem o seu Path, montado uma vez por tamanho e desenhado com translate/rotate:
     * o cache de formas do Android 4.2 reaproveita a textura (montar Path novo a cada quadro
     * faz ele rasterizar de novo e enviar para a GPU toda vez).
     */
    private final java.util.HashMap<String, Path> paths = new java.util.HashMap<>();
    private float pathsR = -1;

    public CatArt() {
        s.setStyle(Paint.Style.STROKE);
        s.setStrokeCap(Paint.Cap.ROUND);
        s.setStrokeJoin(Paint.Join.ROUND);
    }

    private float X(float u) { return cx + u * R; }

    private float Y(float v) { return cy + v * R; }

    private void oval(Canvas c, float x0, float y0, float x1, float y1, int color) {
        p.setColor(color);
        r.set(X(x0), Y(y0), X(x1), Y(y1));
        c.drawOval(r, p);
    }

    private void circle(Canvas c, float x, float y, float rad, int color) {
        p.setColor(color);
        c.drawCircle(X(x), Y(y), rad * R, p);
    }

    private static int mix(int a, int b, float t) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return 0xFF000000 | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    /** Desenha a gatinha com o centro do corpo em (x, y) e cabeca de raio rad pixels. */
    public void draw(Canvas c, float x, float y, float rad, Pose q) {
        if (rad != pathsR) { paths.clear(); pathsR = rad; }
        cx = 0;
        cy = 0;
        R = rad;
        c.save();
        c.translate(x, y);
        int fur = mix(FUR, FUR_WET, q.wet), furDark = mix(FUR_DARK, FUR_WET_DARK, q.wet);
        float sy = 1f + q.breath * 0.025f; // respira: o corpo estica um tiquinho

        // sombra no chao
        p.setColor(0x22000000);
        r.set(X(-1.05f), Y(1.18f), X(1.05f), Y(1.42f));
        c.drawOval(r, p);

        // rabo (atras de tudo): curva grossa saindo do lado direito, ponta clarinha
        float ta = q.tail;
        int ti = Math.round(ta / 0.05f);
        ta = ti * 0.05f;
        float ex = 1.45f + (float) Math.sin(ta) * 0.35f, ey = -0.05f - (float) Math.cos(ta) * 0.25f;
        s.setStrokeWidth(R * 0.26f);
        s.setColor(fur);
        c.drawPath(P("t" + ti), s);
        circle(c, ex, ey, 0.135f, CREAM);
        // listrinhas no rabo
        s.setStrokeWidth(R * 0.06f);
        s.setColor(furDark);
        c.drawLine(X(1.25f), Y(1.0f), X(1.33f), Y(0.82f), s);
        c.drawLine(X(1.46f), Y(0.68f), X(1.6f), Y(0.6f), s);

        // patas de tras (coxinhas) e corpo
        oval(c, -0.95f, 0.55f, -0.25f, 1.3f, fur);
        oval(c, 0.25f, 0.55f, 0.95f, 1.3f, fur);
        float bodyTop = Math.round((PetLogic.BODY_Y - PetLogic.BODY_RY * sy) * R) / R; // tamanho inteiro: reaproveita a forma
        oval(c, -PetLogic.BODY_RX, bodyTop, PetLogic.BODY_RX, 1.28f, fur);
        // barriguinha
        oval(c, -0.48f, -0.05f, 0.48f, 1.2f, CREAM);
        // listras nas costas (laterais)
        s.setStrokeWidth(R * 0.07f);
        s.setColor(furDark);
        c.drawLine(X(-0.78f), Y(0.15f), X(-0.6f), Y(0.22f), s);
        c.drawLine(X(-0.82f), Y(0.4f), X(-0.62f), Y(0.45f), s);
        c.drawLine(X(0.78f), Y(0.15f), X(0.6f), Y(0.22f), s);
        c.drawLine(X(0.82f), Y(0.4f), X(0.62f), Y(0.45f), s);
        // pezinhos de tras
        oval(c, -1.0f, 1.08f, -0.55f, 1.32f, fur);
        oval(c, 0.55f, 1.08f, 1.0f, 1.32f, fur);

        // patas da frente (cada uma pode levantar)
        paw(c, -0.3f, q.pawL, fur, furDark);
        paw(c, 0.3f, q.pawR, fur, furDark);

        // cabeca (pode inclinar)
        c.save();
        c.rotate((float) Math.toDegrees(q.lean), X(0), Y(PetLogic.HEAD_Y + 0.5f));
        head(c, q, fur, furDark);
        c.restore();

        // gotinhas escorrendo quando molhada
        if (q.wet > 0.05f) {
            p.setColor(0xCC8FD0F5);
            long t = android.os.SystemClock.uptimeMillis();
            for (int i = 0; i < 5; i++) {
                float gx = -0.7f + i * 0.35f, ph = ((t / 900f) + i * 0.37f) % 1f;
                float gy = -0.2f + ph * 1.3f;
                if (!PetLogic.onBody(gx, gy)) continue;
                c.drawCircle(X(gx), Y(gy), Math.max(1, Math.round(0.05f * q.wet * R)), p);
            }
        }
        c.restore();
    }

    /** Path em cache (coordenadas locais). key identifica forma + parametro ja quantizado. */
    private Path P(String key) {
        Path pa = paths.get(key);
        if (pa != null) return pa;
        pa = new Path();
        float hy = PetLogic.HEAD_Y;
        char k = key.charAt(0);
        if (k == 'g') { // gorro de dormir
            pa.moveTo(X(-0.7f), Y(hy - 0.62f));
            pa.cubicTo(X(-0.55f), Y(hy - 1.45f), X(0.35f), Y(hy - 1.5f), X(1.02f), Y(hy - 0.7f));
            pa.lineTo(X(0.6f), Y(hy - 0.62f));
            pa.close();
        } else if (k == 't') { // rabo: t<indice do angulo>
            float ta = Integer.parseInt(key.substring(1)) * 0.05f;
            float ex = 1.45f + (float) Math.sin(ta) * 0.35f, ey = -0.05f - (float) Math.cos(ta) * 0.25f;
            pa.moveTo(X(0.55f), Y(1.0f));
            pa.cubicTo(X(1.35f), Y(1.15f), X(1.6f + (float) Math.sin(ta) * 0.2f), Y(0.55f), X(ex), Y(ey));
        } else if (k == 'n') { // nariz
            pa.moveTo(X(-0.1f), Y(hy + 0.1f));
            pa.lineTo(X(0.1f), Y(hy + 0.1f));
            pa.lineTo(X(0), Y(hy + 0.21f));
            pa.close();
        } else if (k == 'e' || k == 'i') { // orelha (e) e parte rosa (i); segundo caractere: L ou R
            int side = key.charAt(1) == 'L' ? -1 : 1;
            if (k == 'e') {
                pa.moveTo(X(side * 0.18f), Y(hy - 0.7f));
                pa.lineTo(X(side * 0.6f), Y(hy - 1.22f));
                pa.lineTo(X(side * 0.86f), Y(hy - 0.32f));
            } else {
                pa.moveTo(X(side * 0.32f), Y(hy - 0.72f));
                pa.lineTo(X(side * 0.58f), Y(hy - 1.05f));
                pa.lineTo(X(side * 0.72f), Y(hy - 0.5f));
            }
            pa.close();
        } else { // olhos: h (feliz), s (apertado), z (sonolento); segundo caractere L/R
            float x = key.charAt(1) == 'L' ? -0.36f : 0.36f, y = hy - 0.12f;
            if (k == 'h') {
                pa.moveTo(X(x - 0.14f), Y(y + 0.06f));
                pa.quadTo(X(x), Y(y - 0.16f), X(x + 0.14f), Y(y + 0.06f));
            } else if (k == 's') {
                float d = x < 0 ? 1 : -1;
                pa.moveTo(X(x - 0.12f * d), Y(y - 0.1f));
                pa.lineTo(X(x + 0.1f * d), Y(y));
                pa.lineTo(X(x - 0.12f * d), Y(y + 0.1f));
            } else {
                pa.moveTo(X(x - 0.14f), Y(y - 0.01f));
                pa.quadTo(X(x), Y(y + 0.12f), X(x + 0.14f), Y(y - 0.01f));
            }
        }
        paths.put(key, pa);
        return pa;
    }

    private void paw(Canvas c, float x, float up, int fur, int furDark) {
        float top = 0.55f - up * 0.75f, bottom = 1.3f - up * 0.65f;
        oval(c, x - 0.2f, top, x + 0.2f, bottom, fur);
        // dedinhos
        s.setStrokeWidth(R * 0.035f);
        s.setColor(furDark);
        c.drawLine(X(x - 0.06f), Y(bottom - 0.12f), X(x - 0.06f), Y(bottom - 0.03f), s);
        c.drawLine(X(x + 0.06f), Y(bottom - 0.12f), X(x + 0.06f), Y(bottom - 0.03f), s);
        if (up > 0.4f) { // patinha rosa aparece quando levanta
            circle(c, x, bottom - 0.12f, 0.07f, PINK);
        }
    }

    private void head(Canvas c, Pose q, int fur, int furDark) {
        float hy = PetLogic.HEAD_Y, hr = PetLogic.HEAD_R;
        // orelhas (giram na base; caidas quando molhada)
        ear(c, -1, q.earL + q.earsDown * 0.55f, fur);
        ear(c, 1, q.earR + q.earsDown * 0.55f, fur);
        circle(c, 0, hy, hr, fur);
        // bochechas fofinhas (laterais da cara)
        oval(c, -0.98f, hy - 0.05f, -0.45f, hy + 0.55f, fur);
        oval(c, 0.45f, hy - 0.05f, 0.98f, hy + 0.55f, fur);
        // focinho clarinho
        oval(c, -0.42f, hy + 0.05f, 0.42f, hy + 0.62f, CREAM);
        // listrinhas na testa
        s.setStrokeWidth(R * 0.075f);
        s.setColor(furDark);
        c.drawLine(X(0), Y(hy - 0.85f), X(0), Y(hy - 0.58f), s);
        c.drawLine(X(-0.22f), Y(hy - 0.8f), X(-0.18f), Y(hy - 0.58f), s);
        c.drawLine(X(0.22f), Y(hy - 0.8f), X(0.18f), Y(hy - 0.58f), s);

        if (q.blush) {
            circle(c, -0.55f, hy + 0.2f, 0.14f, 0x66F08A7E);
            circle(c, 0.55f, hy + 0.2f, 0.14f, 0x66F08A7E);
        }
        eye(c, -0.36f, hy - 0.12f, q);
        eye(c, 0.36f, hy - 0.12f, q);

        // nariz
        p.setColor(NOSE);
        c.drawPath(P("n"), p);

        // boca
        s.setColor(DARK);
        s.setStrokeWidth(R * 0.045f);
        float my = hy + 0.22f;
        if (q.mouth == MOUTH_OPEN && q.mouthOpen > 0.05f) {
            float h = 0.08f + q.mouthOpen * 0.22f, w = 0.12f + q.mouthOpen * 0.06f;
            oval(c, -w, my, w, my + h, 0xFF8C3A3A);
            oval(c, -w * 0.7f, my + h * 0.45f, w * 0.7f, my + h, TONGUE);
        } else {
            r.set(X(-0.17f), Y(my - 0.08f), X(0), Y(my + 0.08f));
            c.drawArc(r, 0, 180, false, s);
            r.set(X(0), Y(my - 0.08f), X(0.17f), Y(my + 0.08f));
            c.drawArc(r, 0, 180, false, s);
            if (q.mouth == MOUTH_LICK) { // lingua para fora (lambendo os beicos)
                oval(c, -0.06f, my + 0.04f, 0.1f, my + 0.2f, TONGUE);
            }
        }
        if (q.nightcap) { // gorrinho azul com pompom, caido para o lado
            p.setColor(0xFF7C9BE0);
            c.drawPath(P("g"), p);
            p.setColor(0xFFFFFFFF);
            r.set(X(-0.72f), Y(hy - 0.78f), X(0.62f), Y(hy - 0.55f));
            c.drawRoundRect(r, R * 0.12f, R * 0.12f, p);
            circle(c, 1.05f, hy - 0.62f, 0.16f, 0xFFFFFFFF);
        }
                // bigodes
        s.setStrokeWidth(R * 0.025f);
        s.setColor(0x9941414A);
        c.drawLine(X(-0.32f), Y(hy + 0.22f), X(-0.92f), Y(hy + 0.1f), s);
        c.drawLine(X(-0.32f), Y(hy + 0.3f), X(-0.9f), Y(hy + 0.36f), s);
        c.drawLine(X(0.32f), Y(hy + 0.22f), X(0.92f), Y(hy + 0.1f), s);
        c.drawLine(X(0.32f), Y(hy + 0.3f), X(0.9f), Y(hy + 0.36f), s);
    }

    private void ear(Canvas c, int side, float rot, int fur) {
        float hy = PetLogic.HEAD_Y;
        float bx = side * 0.5f, by = hy - 0.55f; // base da orelha
        c.save();
        c.rotate((float) Math.toDegrees(rot) * side, X(bx), Y(by));
        String sd = side < 0 ? "L" : "R";
        p.setColor(fur);
        c.drawPath(P("e" + sd), p);
        p.setColor(PINK);
        c.drawPath(P("i" + sd), p);
        c.restore();
    }

    private void eye(Canvas c, float x, float y, Pose q) {
        s.setColor(DARK);
        s.setStrokeWidth(R * 0.07f);
        switch (q.eyes) {
            case EYE_BLINK:
                c.drawLine(X(x - 0.13f), Y(y + 0.02f), X(x + 0.13f), Y(y + 0.02f), s);
                return;
            case EYE_HAPPY: // ^ ^
                c.drawPath(P(x < 0 ? "hL" : "hR"), s);
                return;
            case EYE_SQUEEZE: // > <
                c.drawPath(P(x < 0 ? "sL" : "sR"), s);
                return;
            case EYE_SLEEPY:
                c.drawPath(P(x < 0 ? "zL" : "zR"), s);
                return;
            default:
                float big = q.eyes == EYE_WIDE ? 1.18f : 1f;
                oval(c, x - 0.15f * big, y - 0.19f * big, x + 0.15f * big, y + 0.19f * big, DARK);
                float gx = x + q.lookX * 0.05f, gy = y + q.lookY * 0.06f;
                circle(c, gx + 0.05f, gy - 0.07f, 0.055f * big, 0xFFFFFFFF);
                circle(c, gx - 0.04f, gy + 0.06f, 0.025f * big, 0xCCFFFFFF);
        }
    }
}
