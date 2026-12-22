package br.aninhaos.app.lock;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * Desenhos das coisinhas que caem na Hora de dormir. Cada uma vira um bitmap pequeno uma vez so
 * (opaco por dentro: a transparencia vem do Paint ao desenhar, sem "sobreposicao" visivel entre partes)
 * e depois e so girar/posicionar — barato no tablet antigo.
 */
final class FallArt {
    static final int STAR = 0, MOON = 1, CLOUD = 2, SHEEP = 3, Z = 4;

    private FallArt() { }

    static Bitmap[] sprites(int size) {
        size = Math.max(16, size);
        Bitmap[] out = new Bitmap[5];
        for (int k = 0; k < out.length; k++) {
            Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            c.translate(size / 2f, size / 2f);
            draw(c, k, size / 2f * 0.92f);
            out[k] = b;
        }
        return out;
    }

    /** Desenha centrado na origem, cabendo num quadrado de meia-largura r. */
    static void draw(Canvas c, int kind, float r) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        RectF o = new RectF();
        switch (kind) {
            case STAR: {
                Path s = new Path();
                for (int i = 0; i < 10; i++) {
                    double a = -Math.PI / 2 + i * Math.PI / 5;
                    float rr = (i % 2 == 0 ? 0.86f : 0.42f) * r;
                    float x = (float) Math.cos(a) * rr, y = (float) Math.sin(a) * rr + r * 0.06f;
                    if (i == 0) s.moveTo(x, y); else s.lineTo(x, y);
                }
                s.close();
                p.setColor(0xFFFFF0B8);
                p.setStyle(Paint.Style.FILL_AND_STROKE);
                p.setStrokeJoin(Paint.Join.ROUND);
                p.setStrokeWidth(r * 0.16f); // pontas arredondadas
                c.drawPath(s, p);
                break;
            }
            case MOON: {
                // lua crescente: arco externo (r) menos o circulo de corte (centro 0.35r, raio 0.879r)
                float m = r * 0.9f;
                Path s = new Path();
                o.set(-m, -m, m, m);
                s.arcTo(o, -60, -240, true);
                float cx = 0.35f * m, cr = 0.879f * m;
                o.set(cx - cr, -cr, cx + cr, cr);
                s.arcTo(o, 80.2f, 199.6f);
                s.close();
                p.setColor(0xFFFFE6A0);
                c.save();
                c.translate(r * 0.12f, 0);
                c.drawPath(s, p);
                c.restore();
                break;
            }
            case CLOUD: {
                p.setColor(0xFFE6E2FA);
                Path s = new Path();
                s.addCircle(-r * 0.42f, r * 0.08f, r * 0.36f, Path.Direction.CW);
                s.addCircle(r * 0.05f, -r * 0.12f, r * 0.48f, Path.Direction.CW);
                s.addCircle(r * 0.5f, r * 0.12f, r * 0.33f, Path.Direction.CW);
                o.set(-r * 0.78f, r * 0.0f, r * 0.83f, r * 0.45f);
                s.addRoundRect(o, r * 0.22f, r * 0.22f, Path.Direction.CW);
                c.drawPath(s, p);
                break;
            }
            case SHEEP: {
                drawSheep(c, r, LEGS_STAND);
                break;
            }
            default: { // "z"
                p.setColor(0xFFE6E2FA);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeJoin(Paint.Join.ROUND);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(r * 0.2f);
                float h = r * 0.55f;
                Path s = new Path();
                s.moveTo(-h, -h);
                s.lineTo(h, -h);
                s.lineTo(-h, h);
                s.lineTo(h, h);
                c.drawPath(s, p);
                break;
            }
        }
    }
    /** Pernas da ovelhinha: em pe, trote (2 passos) e encolhidas no pulo. */
    static final int LEGS_STAND = 0, LEGS_STEP_A = 1, LEGS_STEP_B = 2, LEGS_LEAP = 3;

    /**
     * Ovelhinhas que pulam por cima da gatinha (Hora de dormir): olhando para a DIREITA.
     * [0] passo A, [1] passo B, [2] pulo (pernas esticadas para frente e para tras).
     */
    static Bitmap[] jumpSheep(int size) {
        size = Math.max(16, size);
        int[] legs = {LEGS_STEP_A, LEGS_STEP_B, LEGS_LEAP};
        Bitmap[] out = new Bitmap[legs.length];
        for (int k = 0; k < legs.length; k++) {
            Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            c.translate(size / 2f, size / 2f);
            c.scale(-1f, 1f); // o desenho base olha para a esquerda
            drawSheep(c, size / 2f * 0.92f, legs[k]);
            out[k] = b;
        }
        return out;
    }

    /** Ovelhinha olhando para a esquerda, centrada na origem, cabendo num quadrado de meia-largura r. */
    static void drawSheep(Canvas c, float r, int legs) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        RectF o = new RectF();
        int wool = 0xFFF6F4FF, dark = 0xFF6C6391;
        // perninhas (frente = esquerda): ponta deslocada conforme o passo/pulo
        p.setColor(dark);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(r * 0.13f);
        float[] lx = {-0.42f, -0.15f, 0.15f, 0.4f};
        float[] dx;
        float endY = 0.62f;
        switch (legs) {
            case LEGS_STEP_A: dx = new float[]{-0.12f, 0.1f, -0.1f, 0.12f}; break;
            case LEGS_STEP_B: dx = new float[]{0.1f, -0.12f, 0.12f, -0.1f}; break;
            case LEGS_LEAP: dx = new float[]{-0.3f, -0.22f, 0.22f, 0.3f}; endY = 0.5f; break;
            default: dx = new float[]{0, 0, 0, 0}; break;
        }
        for (int i = 0; i < 4; i++) c.drawLine(lx[i] * r, r * 0.25f, (lx[i] + dx[i]) * r, r * endY, p);
        // corpo de la (bolinhas)
        p.setColor(wool);
        Path s = new Path();
        float[][] puffs = {{-0.45f, 0f, 0.3f}, {-0.15f, -0.18f, 0.32f}, {0.2f, -0.16f, 0.3f},
                {0.42f, 0.05f, 0.27f}, {-0.2f, 0.18f, 0.3f}, {0.15f, 0.2f, 0.3f}};
        for (float[] q : puffs) s.addCircle(q[0] * r, q[1] * r, q[2] * r, Path.Direction.CW);
        c.drawPath(s, p);
        // cabecinha com orelha e olho fechado (dormindo)
        p.setColor(dark);
        o.set(-r * 0.92f, -r * 0.3f, -r * 0.46f, r * 0.12f);
        c.drawOval(o, p);
        o.set(-r * 0.62f, -r * 0.34f, -r * 0.38f, -r * 0.2f);
        c.drawOval(o, p);
        p.setColor(wool);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(r * 0.05f);
        o.set(-r * 0.8f, -r * 0.14f, -r * 0.64f, -r * 0.02f);
        c.drawArc(o, 10, 160, false, p);
    }

}
