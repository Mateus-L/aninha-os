package br.aninhaos.app.games;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * Desenho em cada tecla quando o instrumento e o tambor (no lugar do nome da nota):
 * 0 bumbo, 1-3 tons (grave a agudo), 4 caixa, 5 chocalho, 6 palma, 7 triangulo.
 */
final class DrumIcons {
    private DrumIcons() {}

    static void draw(Canvas c, int i, float cx, float cy, float s) {
        Paint w = new Paint(Paint.ANTI_ALIAS_FLAG);
        w.setColor(0xF2FFFFFF);
        Paint st = new Paint(w);
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeWidth(s * 0.08f);
        st.setStrokeCap(Paint.Cap.ROUND);
        st.setStrokeJoin(Paint.Join.ROUND);
        switch (i) {
            case 0: case 1: case 2: case 3: case 4: {
                float r = s * (0.48f - i * 0.05f);
                c.drawCircle(cx, cy, r, st);
                c.drawCircle(cx, cy, r * 0.35f, w);
                break;
            }
            case 5: { // chocalho
                c.drawOval(new RectF(cx - s * 0.22f, cy - s * 0.38f, cx + s * 0.22f, cy + s * 0.10f), w);
                c.drawLine(cx, cy + s * 0.10f, cx, cy + s * 0.42f, st);
                break;
            }
            case 6: { // palma: estrela de impacto
                Path p = new Path();
                for (int k = 0; k < 16; k++) {
                    double a = Math.PI * k / 8;
                    float r = (k % 2 == 0) ? s * 0.45f : s * 0.2f;
                    float x = cx + (float) Math.cos(a) * r, y = cy + (float) Math.sin(a) * r;
                    if (k == 0) p.moveTo(x, y); else p.lineTo(x, y);
                }
                p.close();
                c.drawPath(p, w);
                break;
            }
            default: { // triangulo
                Path p = new Path();
                p.moveTo(cx, cy - s * 0.40f);
                p.lineTo(cx + s * 0.40f, cy + s * 0.32f);
                p.lineTo(cx - s * 0.40f, cy + s * 0.32f);
                p.close();
                c.drawPath(p, st);
                break;
            }
        }
    }
}
