package br.aninhaos.app.games;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import br.aninhaos.app.core.Icons;

/** Icones desenhados a mao dos instrumentos (B4) e das 8 pecas do tambor. Formas simples, sem texto. */
final class InstrumentIcons {
    private InstrumentIcons() {}

    private static Paint fill(int c) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(c);
        return p;
    }

    private static Paint stroke(int c, float w) {
        Paint p = fill(c);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setStrokeCap(Paint.Cap.ROUND);
        return p;
    }

    /** s = tamanho do quadrado do icone. */
    static void draw(Canvas c, int inst, float cx, float cy, float s, int color, int accent) {
        Paint f = fill(color);
        switch (inst) {
            case XylophoneActivity.XILO: {
                float bw = s * 0.11f, gap = s * 0.05f, x0 = cx - (4 * bw + 3 * gap) / 2f;
                for (int i = 0; i < 4; i++) {
                    float hh = s * (0.50f - i * 0.07f);
                    RectF r = new RectF(x0 + i * (bw + gap), cy - hh / 2, x0 + i * (bw + gap) + bw, cy + hh / 2);
                    c.drawRoundRect(r, bw / 2, bw / 2, f);
                }
                Paint st = stroke(color, s * 0.05f);
                c.drawLine(cx + s * 0.05f, cy - s * 0.36f, cx + s * 0.30f, cy - s * 0.12f, st);
                c.drawCircle(cx + s * 0.03f, cy - s * 0.38f, s * 0.07f, fill(accent));
                break;
            }
            case XylophoneActivity.PIANO: {
                RectF r = new RectF(cx - s * 0.32f, cy - s * 0.22f, cx + s * 0.32f, cy + s * 0.22f);
                c.drawRoundRect(r, s * 0.05f, s * 0.05f, f);
                Paint ln = stroke(accent, s * 0.025f);
                for (int i = 1; i < 4; i++) {
                    float x = r.left + i * r.width() / 4f;
                    c.drawLine(x, r.top + s * 0.02f, x, r.bottom - s * 0.02f, ln);
                }
                Paint k = fill(accent);
                for (int i = 1; i < 4; i++) {
                    float x = r.left + i * r.width() / 4f;
                    c.drawRect(x - s * 0.04f, r.top, x + s * 0.04f, cy + s * 0.02f, k);
                }
                break;
            }
            case XylophoneActivity.FLAUTA: {
                c.save();
                c.rotate(-35, cx, cy);
                RectF r = new RectF(cx - s * 0.40f, cy - s * 0.075f, cx + s * 0.40f, cy + s * 0.075f);
                c.drawRoundRect(r, s * 0.075f, s * 0.075f, f);
                Paint h = fill(accent);
                for (int i = 0; i < 4; i++) c.drawCircle(cx - s * 0.12f + i * s * 0.12f, cy, s * 0.03f, h);
                c.drawRect(r.left, r.top, r.left + s * 0.08f, r.bottom, h);
                c.restore();
                break;
            }
            case XylophoneActivity.CAIXINHA: {
                RectF box = new RectF(cx - s * 0.28f, cy - s * 0.02f, cx + s * 0.28f, cy + s * 0.28f);
                c.drawRoundRect(box, s * 0.05f, s * 0.05f, f);
                c.drawCircle(cx, cy + s * 0.13f, s * 0.06f, fill(accent));
                Icons.draw(c, Icons.Kind.NOTE, cx + s * 0.05f, cy - s * 0.22f, s * 0.42f, color, color);
                break;
            }
            case XylophoneActivity.TAMBOR:
            default: {
                RectF body = new RectF(cx - s * 0.30f, cy - s * 0.08f, cx + s * 0.30f, cy + s * 0.26f);
                c.drawRect(body, f);
                c.drawOval(new RectF(body.left, body.bottom - s * 0.10f, body.right, body.bottom + s * 0.08f), f);
                c.drawOval(new RectF(body.left, body.top - s * 0.09f, body.right, body.top + s * 0.09f), fill(accent));
                Paint zig = stroke(accent, s * 0.025f);
                Path p = new Path();
                for (int i = 0; i <= 6; i++) {
                    float x = body.left + i * body.width() / 6f, y = (i % 2 == 0) ? body.top + s * 0.05f : body.bottom - s * 0.02f;
                    if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
                }
                c.drawPath(p, zig);
                Paint st = stroke(color, s * 0.045f);
                c.drawLine(cx - s * 0.30f, cy - s * 0.42f, cx - s * 0.05f, cy - s * 0.12f, st);
                c.drawLine(cx + s * 0.30f, cy - s * 0.42f, cx + s * 0.05f, cy - s * 0.12f, st);
                break;
            }
        }
    }
}
