package br.aninhaos.app.games;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import br.aninhaos.app.core.Icons;

/**
 * Emojis e bichinhos desenhados a mao em Canvas (B5): sem emoji do sistema (o Android 4.2 nao tem
 * emoji colorido confiavel), sem imagens e sem personagens conhecidos. R = raio do rosto.
 */
final class Faces {
    private static final int DARK = 0xFF41414A, BLUSH = 0x55F08A7E, TONGUE = 0xFFF08A7E;
    private static final int YELLOW = 0xFFFFD45C, YELLOW_EDGE = 0xFFF2B84B;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF r = new RectF();

    Faces() {
        s.setStyle(Paint.Style.STROKE);
        s.setStrokeCap(Paint.Cap.ROUND);
        s.setStrokeJoin(Paint.Join.ROUND);
    }

    private Paint fill(int color) { p.setColor(color); return p; }

    private Paint line(int color, float w) { s.setColor(color); s.setStrokeWidth(w); return s; }

    private void eye(Canvas c, float x, float y, float R) {
        c.drawCircle(x, y, R * 0.11f, fill(DARK));
        c.drawCircle(x + R * 0.035f, y - R * 0.04f, R * 0.035f, fill(0xFFFFFFFF));
    }

    private void happyEye(Canvas c, float x, float y, float R) {
        r.set(x - R * 0.12f, y - R * 0.08f, x + R * 0.12f, y + R * 0.12f);
        c.drawArc(r, 200, 140, false, line(DARK, R * 0.07f));
    }

    private void smile(Canvas c, float cx, float cy, float R, boolean open) {
        r.set(cx - R * 0.42f, cy - R * 0.05f, cx + R * 0.42f, cy + R * 0.55f);
        if (open) {
            c.drawArc(r, 0, 180, true, fill(DARK));
            c.drawCircle(cx, cy + R * 0.42f, R * 0.13f, fill(TONGUE));
        } else {
            c.drawArc(r, 20, 140, false, line(DARK, R * 0.07f));
        }
    }

    private void cheeks(Canvas c, float cx, float cy, float R) {
        c.drawCircle(cx - R * 0.55f, cy + R * 0.18f, R * 0.14f, fill(BLUSH));
        c.drawCircle(cx + R * 0.55f, cy + R * 0.18f, R * 0.14f, fill(BLUSH));
    }

    // ---------------- Emojis ----------------

    void emoji(Canvas c, int kind, float cx, float cy, float R) {
        c.drawCircle(cx, cy, R, fill(YELLOW_EDGE));
        c.drawCircle(cx, cy - R * 0.04f, R * 0.95f, fill(YELLOW));
        float ex = R * 0.34f, ey = cy - R * 0.18f;
        switch (kind) {
            case BubbleKinds.SMILE:
                happyEye(c, cx - ex, ey, R);
                happyEye(c, cx + ex, ey, R);
                smile(c, cx, cy + R * 0.02f, R, true);
                cheeks(c, cx, cy, R);
                break;
            case BubbleKinds.STAR_EYES:
                Icons.star(c, cx - ex, ey, R * 0.2f, 0xFFE8833A);
                Icons.star(c, cx + ex, ey, R * 0.2f, 0xFFE8833A);
                smile(c, cx, cy + R * 0.02f, R, true);
                break;
            case BubbleKinds.KISS: {
                happyEye(c, cx - ex, ey, R);
                eye(c, cx + ex, ey, R);
                Paint l = line(DARK, R * 0.07f);
                r.set(cx - R * 0.06f, cy + R * 0.12f, cx + R * 0.14f, cy + R * 0.28f);
                c.drawArc(r, 270, 180, false, l);
                r.set(cx - R * 0.06f, cy + R * 0.28f, cx + R * 0.14f, cy + R * 0.44f);
                c.drawArc(r, 270, 180, false, l);
                Icons.draw(c, Icons.Kind.HEART, cx + R * 0.55f, cy + R * 0.38f, R * 0.45f, 0xFFF08A7E, 0);
                cheeks(c, cx, cy, R);
                break;
            }
            case BubbleKinds.WINK:
                eye(c, cx - ex, ey, R);
                c.drawLine(cx + ex - R * 0.12f, ey, cx + ex + R * 0.12f, ey, line(DARK, R * 0.07f));
                smile(c, cx, cy, R, false);
                cheeks(c, cx, cy, R);
                break;
            case BubbleKinds.PARTY: {
                eye(c, cx - ex, ey, R);
                eye(c, cx + ex, ey, R);
                smile(c, cx, cy + R * 0.02f, R, true);
                // chapeuzinho de festa
                path.reset();
                path.moveTo(cx - R * 0.62f, cy - R * 0.62f);
                path.lineTo(cx - R * 0.05f, cy - R * 0.92f);
                path.lineTo(cx - R * 0.62f, cy - R * 1.45f);
                path.close();
                c.drawPath(path, fill(0xFFA88AD8));
                c.drawCircle(cx - R * 0.62f, cy - R * 1.45f, R * 0.1f, fill(0xFFF08A7E));
                c.drawCircle(cx + R * 0.75f, cy - R * 0.75f, R * 0.07f, fill(0xFF6FA9D8));
                c.drawCircle(cx + R * 0.9f, cy - R * 0.35f, R * 0.06f, fill(0xFF7DBF90));
                c.drawCircle(cx + R * 0.55f, cy - R * 1.0f, R * 0.06f, fill(0xFFF08A7E));
                break;
            }
            case BubbleKinds.LOVE:
                Icons.draw(c, Icons.Kind.HEART, cx - ex, ey, R * 0.42f, 0xFFE4566A, 0);
                Icons.draw(c, Icons.Kind.HEART, cx + ex, ey, R * 0.42f, 0xFFE4566A, 0);
                smile(c, cx, cy + R * 0.02f, R, true);
                break;
            case BubbleKinds.SURPRISE:
            default:
                c.drawCircle(cx - ex, ey, R * 0.14f, fill(0xFFFFFFFF));
                c.drawCircle(cx + ex, ey, R * 0.14f, fill(0xFFFFFFFF));
                eye(c, cx - ex, ey, R);
                eye(c, cx + ex, ey, R);
                c.drawCircle(cx, cy + R * 0.35f, R * 0.17f, fill(DARK));
                break;
        }
    }

    // ---------------- Bichinhos ----------------

    void animal(Canvas c, int kind, float cx, float cy, float R) {
        float ex = R * 0.32f, ey = cy - R * 0.12f;
        switch (kind) {
            case BubbleKinds.CAT: {
                int fur = 0xFFF7A35C, inner = 0xFFF4C9D8;
                tri(c, cx - R * 0.78f, cy - R * 0.35f, cx - R * 0.55f, cy - R * 1.05f, cx - R * 0.15f, cy - R * 0.7f, fur);
                tri(c, cx + R * 0.78f, cy - R * 0.35f, cx + R * 0.55f, cy - R * 1.05f, cx + R * 0.15f, cy - R * 0.7f, fur);
                tri(c, cx - R * 0.62f, cy - R * 0.5f, cx - R * 0.53f, cy - R * 0.85f, cx - R * 0.3f, cy - R * 0.68f, inner);
                tri(c, cx + R * 0.62f, cy - R * 0.5f, cx + R * 0.53f, cy - R * 0.85f, cx + R * 0.3f, cy - R * 0.68f, inner);
                c.drawCircle(cx, cy, R * 0.85f, fill(fur));
                // listrinhas na testa
                Paint st = line(0xFFE8833A, R * 0.07f);
                c.drawLine(cx, cy - R * 0.8f, cx, cy - R * 0.55f, st);
                c.drawLine(cx - R * 0.2f, cy - R * 0.76f, cx - R * 0.17f, cy - R * 0.56f, st);
                c.drawLine(cx + R * 0.2f, cy - R * 0.76f, cx + R * 0.17f, cy - R * 0.56f, st);
                eye(c, cx - ex, ey, R);
                eye(c, cx + ex, ey, R);
                tri(c, cx - R * 0.09f, cy + R * 0.08f, cx + R * 0.09f, cy + R * 0.08f, cx, cy + R * 0.18f, 0xFFF08A7E);
                Paint m = line(DARK, R * 0.05f);
                r.set(cx - R * 0.18f, cy + R * 0.1f, cx, cy + R * 0.3f);
                c.drawArc(r, 0, 180, false, m);
                r.set(cx, cy + R * 0.1f, cx + R * 0.18f, cy + R * 0.3f);
                c.drawArc(r, 0, 180, false, m);
                Paint wsk = line(0x9941414A, R * 0.03f);
                c.drawLine(cx - R * 0.3f, cy + R * 0.15f, cx - R * 0.85f, cy + R * 0.05f, wsk);
                c.drawLine(cx - R * 0.3f, cy + R * 0.22f, cx - R * 0.85f, cy + R * 0.28f, wsk);
                c.drawLine(cx + R * 0.3f, cy + R * 0.15f, cx + R * 0.85f, cy + R * 0.05f, wsk);
                c.drawLine(cx + R * 0.3f, cy + R * 0.22f, cx + R * 0.85f, cy + R * 0.28f, wsk);
                break;
            }
            case BubbleKinds.DOG: {
                int fur = 0xFFD9A774, ear = 0xFF9C6B43;
                r.set(cx - R * 1.0f, cy - R * 0.65f, cx - R * 0.5f, cy + R * 0.35f);
                c.save(); c.rotate(15, r.centerX(), r.centerY()); c.drawOval(r, fill(ear)); c.restore();
                r.set(cx + R * 0.5f, cy - R * 0.65f, cx + R * 1.0f, cy + R * 0.35f);
                c.save(); c.rotate(-15, r.centerX(), r.centerY()); c.drawOval(r, fill(ear)); c.restore();
                c.drawCircle(cx, cy, R * 0.8f, fill(fur));
                c.drawCircle(cx + ex, ey, R * 0.2f, fill(ear)); // manchinha no olho
                r.set(cx - R * 0.42f, cy + R * 0.0f, cx + R * 0.42f, cy + R * 0.62f);
                c.drawOval(r, fill(0xFFFFF4E6));
                eye(c, cx - ex, ey, R);
                eye(c, cx + ex, ey, R);
                r.set(cx - R * 0.14f, cy + R * 0.08f, cx + R * 0.14f, cy + R * 0.26f);
                c.drawOval(r, fill(DARK));
                r.set(cx - R * 0.1f, cy + R * 0.38f, cx + R * 0.1f, cy + R * 0.6f);
                c.drawRoundRect(r, R * 0.1f, R * 0.1f, fill(TONGUE));
                break;
            }
            case BubbleKinds.GOAT: {
                int fur = 0xFFF1ECE2, horn = 0xFFB3AFA9;
                Paint h = line(horn, R * 0.16f);
                r.set(cx - R * 0.75f, cy - R * 1.2f, cx - R * 0.05f, cy - R * 0.4f);
                c.drawArc(r, 200, 110, false, h);
                r.set(cx + R * 0.05f, cy - R * 1.2f, cx + R * 0.75f, cy - R * 0.4f);
                c.drawArc(r, 230, 110, false, h);
                r.set(cx - R * 1.05f, cy - R * 0.35f, cx - R * 0.45f, cy - R * 0.05f);
                c.drawOval(r, fill(fur));
                r.set(cx + R * 0.45f, cy - R * 0.35f, cx + R * 1.05f, cy - R * 0.05f);
                c.drawOval(r, fill(fur));
                r.set(cx - R * 0.6f, cy - R * 0.75f, cx + R * 0.6f, cy + R * 0.7f);
                c.drawOval(r, fill(fur));
                tri(c, cx - R * 0.18f, cy + R * 0.6f, cx + R * 0.18f, cy + R * 0.6f, cx, cy + R * 1.0f, 0xFFD6D3CF); // barbicha
                eye(c, cx - ex * 0.85f, ey, R);
                eye(c, cx + ex * 0.85f, ey, R);
                c.drawCircle(cx - R * 0.1f, cy + R * 0.35f, R * 0.05f, fill(DARK));
                c.drawCircle(cx + R * 0.1f, cy + R * 0.35f, R * 0.05f, fill(DARK));
                break;
            }
            case BubbleKinds.COW: {
                int fur = 0xFFFFFFFF, spot = 0xFF55555E, snout = 0xFFF4C9D8;
                tri(c, cx - R * 0.5f, cy - R * 0.6f, cx - R * 0.35f, cy - R * 0.62f, cx - R * 0.55f, cy - R * 1.0f, 0xFFF8E6A8);
                tri(c, cx + R * 0.5f, cy - R * 0.6f, cx + R * 0.35f, cy - R * 0.62f, cx + R * 0.55f, cy - R * 1.0f, 0xFFF8E6A8);
                r.set(cx - R * 1.05f, cy - R * 0.45f, cx - R * 0.5f, cy - R * 0.12f);
                c.drawOval(r, fill(spot));
                r.set(cx + R * 0.5f, cy - R * 0.45f, cx + R * 1.05f, cy - R * 0.12f);
                c.drawOval(r, fill(fur));
                c.drawCircle(cx, cy - R * 0.05f, R * 0.75f, fill(fur));
                c.drawCircle(cx + R * 0.38f, cy - R * 0.45f, R * 0.22f, fill(spot));
                c.drawCircle(cx - R * 0.5f, cy + R * 0.0f, R * 0.14f, fill(spot));
                eye(c, cx - ex, ey - R * 0.08f, R);
                eye(c, cx + ex, ey - R * 0.08f, R);
                r.set(cx - R * 0.5f, cy + R * 0.12f, cx + R * 0.5f, cy + R * 0.68f);
                c.drawOval(r, fill(snout));
                c.drawCircle(cx - R * 0.18f, cy + R * 0.4f, R * 0.07f, fill(0xFFD97FA6));
                c.drawCircle(cx + R * 0.18f, cy + R * 0.4f, R * 0.07f, fill(0xFFD97FA6));
                break;
            }
            case BubbleKinds.DUCK: {
                c.drawCircle(cx, cy, R * 0.8f, fill(0xFFFFE07A));
                Paint t = line(0xFFFFE07A, R * 0.1f);
                c.drawLine(cx, cy - R * 0.78f, cx + R * 0.12f, cy - R * 1.0f, t);
                c.drawLine(cx, cy - R * 0.78f, cx - R * 0.08f, cy - R * 1.02f, t);
                eye(c, cx - ex, ey - R * 0.08f, R);
                eye(c, cx + ex, ey - R * 0.08f, R);
                r.set(cx - R * 0.42f, cy + R * 0.05f, cx + R * 0.42f, cy + R * 0.38f);
                c.drawOval(r, fill(0xFFF7A35C));
                c.drawLine(cx - R * 0.3f, cy + R * 0.22f, cx + R * 0.3f, cy + R * 0.22f, line(0xFFE8833A, R * 0.04f));
                cheeks(c, cx, cy, R);
                break;
            }
            case BubbleKinds.HEN: {
                int red = 0xFFE4566A;
                c.drawCircle(cx - R * 0.22f, cy - R * 0.72f, R * 0.17f, fill(red));
                c.drawCircle(cx, cy - R * 0.82f, R * 0.19f, fill(red));
                c.drawCircle(cx + R * 0.22f, cy - R * 0.72f, R * 0.17f, fill(red));
                c.drawCircle(cx, cy, R * 0.78f, fill(0xFFFFFFFF));
                eye(c, cx - ex, ey, R);
                eye(c, cx + ex, ey, R);
                tri(c, cx - R * 0.16f, cy + R * 0.05f, cx + R * 0.16f, cy + R * 0.05f, cx, cy + R * 0.3f, 0xFFF8D25C);
                r.set(cx - R * 0.08f, cy + R * 0.28f, cx + R * 0.08f, cy + R * 0.5f);
                c.drawOval(r, fill(red));
                cheeks(c, cx, cy, R);
                break;
            }
            case BubbleKinds.PIG:
            default: {
                int pink = 0xFFF7B5C8, dark = 0xFFE58FA8;
                tri(c, cx - R * 0.75f, cy - R * 0.4f, cx - R * 0.65f, cy - R * 0.95f, cx - R * 0.25f, cy - R * 0.68f, dark);
                tri(c, cx + R * 0.75f, cy - R * 0.4f, cx + R * 0.65f, cy - R * 0.95f, cx + R * 0.25f, cy - R * 0.68f, dark);
                c.drawCircle(cx, cy, R * 0.82f, fill(pink));
                eye(c, cx - ex, ey - R * 0.08f, R);
                eye(c, cx + ex, ey - R * 0.08f, R);
                r.set(cx - R * 0.32f, cy + R * 0.05f, cx + R * 0.32f, cy + R * 0.42f);
                c.drawOval(r, fill(dark));
                r.set(cx - R * 0.18f, cy + R * 0.15f, cx - R * 0.06f, cy + R * 0.32f);
                c.drawOval(r, fill(0xFFB86A82));
                r.set(cx + R * 0.06f, cy + R * 0.15f, cx + R * 0.18f, cy + R * 0.32f);
                c.drawOval(r, fill(0xFFB86A82));
                break;
            }
        }
    }

    private void tri(Canvas c, float x1, float y1, float x2, float y2, float x3, float y3, int color) {
        path.reset();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        path.lineTo(x3, y3);
        path.close();
        c.drawPath(path, fill(color));
    }
}
