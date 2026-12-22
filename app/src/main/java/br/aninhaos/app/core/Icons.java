package br.aninhaos.app.core;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * Icones desenhados em codigo (sem PNGs): leves, nitidos em qualquer tamanho e 100% originais.
 * Cada metodo desenha dentro do quadrado (cx, cy, s) - s = lado.
 */
public final class Icons {
    private Icons() {}

    public enum Kind { GAMES, CAMERA, MEDIA, LOCK, HOME, PLAY, PAUSE, LEFT, RIGHT, STAR, PHOTO, FILM, SD, TRASH, WIFI, CHECK,
        BUBBLES, CARDS, BRUSH, NOTE, HEART, SUN, MOON, FLOWER, FISH, CLOSE, SAVE, BIG, SMALL, PATH, PET, BLOCKS, TOOLS, CAR, LETTERS }

    private static Paint fill(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        return p;
    }

    private static Paint stroke(int color, float w) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(w);
        p.setColor(color);
        return p;
    }

    public static void draw(Canvas c, Kind kind, float cx, float cy, float s, int color, int accent) {
        switch (kind) {
            case GAMES: games(c, cx, cy, s, color, accent); break;
            case CAMERA: camera(c, cx, cy, s, color, accent); break;
            case MEDIA: media(c, cx, cy, s, color, accent); break;
            case LOCK: lock(c, cx, cy, s, color); break;
            case HOME: home(c, cx, cy, s, color); break;
            case PLAY: play(c, cx, cy, s, color); break;
            case PAUSE: pause(c, cx, cy, s, color); break;
            case LEFT: arrow(c, cx, cy, s, color, true); break;
            case RIGHT: arrow(c, cx, cy, s, color, false); break;
            case STAR: star(c, cx, cy, s / 2f, color); break;
            case PHOTO: photo(c, cx, cy, s, color, accent); break;
            case FILM: film(c, cx, cy, s, color, accent); break;
            case SD: sd(c, cx, cy, s, color); break;
            case TRASH: trash(c, cx, cy, s, color); break;
            case WIFI: wifi(c, cx, cy, s, color); break;
            case CHECK: check(c, cx, cy, s, color); break;
            case BUBBLES: bubbles(c, cx, cy, s, color); break;
            case CARDS: cards(c, cx, cy, s, color, accent); break;
            case BRUSH: brush(c, cx, cy, s, color, accent); break;
            case NOTE: note(c, cx, cy, s, color); break;
            case HEART: heart(c, cx, cy, s, color); break;
            case SUN: sun(c, cx, cy, s, color); break;
            case MOON: moon(c, cx, cy, s, color, accent); break;
            case FLOWER: flower(c, cx, cy, s, color, accent); break;
            case FISH: fish(c, cx, cy, s, color, accent); break;
            case CLOSE: close(c, cx, cy, s, color); break;
            case SAVE: save(c, cx, cy, s, color); break;
            case PATH: pathIcon(c, cx, cy, s, color); break;
            case PET: petIcon(c, cx, cy, s, color); break;
            case BLOCKS: blocksIcon(c, cx, cy, s, color); break;
            case TOOLS: toolsIcon(c, cx, cy, s, color); break;
            case CAR: carIcon(c, cx, cy, s, color); break;
            case LETTERS: lettersIcon(c, cx, cy, s, color); break;
            case BIG: c.drawCircle(cx, cy, s * 0.34f, fill(color)); break;
            case SMALL: c.drawCircle(cx, cy, s * 0.14f, fill(color)); break;
            default: break;
        }
    }

    // Controle de videogame
    private static void games(Canvas c, float cx, float cy, float s, int color, int accent) {
        RectF body = new RectF(cx - s * 0.46f, cy - s * 0.24f, cx + s * 0.46f, cy + s * 0.26f);
        c.drawRoundRect(body, s * 0.22f, s * 0.22f, fill(color));
        Paint a = fill(accent);
        float t = s * 0.07f;
        float px = cx - s * 0.22f;
        c.drawRect(px - t * 2.4f, cy - t * 0.7f, px + t * 2.4f, cy + t * 0.7f, a);
        c.drawRect(px - t * 0.7f, cy - t * 2.4f, px + t * 0.7f, cy + t * 2.4f, a);
        c.drawCircle(cx + s * 0.18f, cy - s * 0.04f, s * 0.065f, a);
        c.drawCircle(cx + s * 0.30f, cy + s * 0.07f, s * 0.065f, a);
    }

    private static void camera(Canvas c, float cx, float cy, float s, int color, int accent) {
        RectF body = new RectF(cx - s * 0.46f, cy - s * 0.22f, cx + s * 0.46f, cy + s * 0.32f);
        c.drawRoundRect(body, s * 0.1f, s * 0.1f, fill(color));
        RectF top = new RectF(cx - s * 0.18f, cy - s * 0.34f, cx + s * 0.18f, cy - s * 0.16f);
        c.drawRoundRect(top, s * 0.06f, s * 0.06f, fill(color));
        c.drawCircle(cx, cy + s * 0.05f, s * 0.19f, fill(accent));
        c.drawCircle(cx, cy + s * 0.05f, s * 0.11f, fill(color));
        c.drawCircle(cx + s * 0.32f, cy - s * 0.12f, s * 0.04f, fill(accent));
    }

    /** Fotos e filmes: moldura com montanha + selo de "play". */
    private static void media(Canvas c, float cx, float cy, float s, int color, int accent) {
        RectF r = new RectF(cx - s * 0.44f, cy - s * 0.34f, cx + s * 0.36f, cy + s * 0.26f);
        c.drawRoundRect(r, s * 0.08f, s * 0.08f, fill(color));
        Path m = new Path();
        m.moveTo(r.left + s * 0.06f, r.bottom - s * 0.06f);
        m.lineTo(r.left + s * 0.26f, r.top + s * 0.26f);
        m.lineTo(r.left + s * 0.40f, r.bottom - s * 0.18f);
        m.lineTo(r.left + s * 0.50f, r.top + s * 0.34f);
        m.lineTo(r.right - s * 0.06f, r.bottom - s * 0.06f);
        m.close();
        c.drawPath(m, fill(accent));
        c.drawCircle(r.left + s * 0.58f, r.top + s * 0.15f, s * 0.07f, fill(accent));
        float pcx = cx + s * 0.30f, pcy = cy + s * 0.26f, pr = s * 0.17f;
        c.drawCircle(pcx, pcy, pr, fill(accent));
        c.drawCircle(pcx, pcy, pr * 0.86f, fill(color));
        play(c, pcx + pr * 0.08f, pcy, pr * 1.0f, accent);
    }

    private static void photo(Canvas c, float cx, float cy, float s, int color, int accent) {
        RectF r = new RectF(cx - s * 0.42f, cy - s * 0.32f, cx + s * 0.42f, cy + s * 0.32f);
        c.drawRoundRect(r, s * 0.08f, s * 0.08f, fill(color));
        Path m = new Path();
        m.moveTo(r.left + s * 0.08f, r.bottom - s * 0.08f);
        m.lineTo(r.left + s * 0.30f, r.top + s * 0.26f);
        m.lineTo(r.left + s * 0.46f, r.bottom - s * 0.22f);
        m.lineTo(r.left + s * 0.58f, r.top + s * 0.34f);
        m.lineTo(r.right - s * 0.08f, r.bottom - s * 0.08f);
        m.close();
        c.drawPath(m, fill(accent));
        c.drawCircle(r.right - s * 0.22f, r.top + s * 0.17f, s * 0.07f, fill(accent));
    }

    private static void film(Canvas c, float cx, float cy, float s, int color, int accent) {
        RectF r = new RectF(cx - s * 0.42f, cy - s * 0.30f, cx + s * 0.42f, cy + s * 0.30f);
        c.drawRoundRect(r, s * 0.06f, s * 0.06f, fill(color));
        Paint a = fill(accent);
        float hole = s * 0.07f;
        for (int i = 0; i < 5; i++) {
            float x = r.left + s * 0.08f + i * s * 0.17f;
            c.drawRect(x, r.top + s * 0.04f, x + hole, r.top + s * 0.04f + hole, a);
            c.drawRect(x, r.bottom - s * 0.04f - hole, x + hole, r.bottom - s * 0.04f, a);
        }
        play(c, cx + s * 0.03f, cy, s * 0.34f, accent);
    }

    private static void lock(Canvas c, float cx, float cy, float s, int color) {
        RectF body = new RectF(cx - s * 0.30f, cy - s * 0.05f, cx + s * 0.30f, cy + s * 0.40f);
        c.drawRoundRect(body, s * 0.08f, s * 0.08f, fill(color));
        RectF arc = new RectF(cx - s * 0.19f, cy - s * 0.38f, cx + s * 0.19f, cy + s * 0.05f);
        c.drawArc(arc, 180, 180, false, stroke(color, s * 0.09f));
        c.drawLine(cx - s * 0.19f, cy - s * 0.17f, cx - s * 0.19f, cy - s * 0.02f, stroke(color, s * 0.09f));
        c.drawLine(cx + s * 0.19f, cy - s * 0.17f, cx + s * 0.19f, cy - s * 0.02f, stroke(color, s * 0.09f));
    }

    private static void home(Canvas c, float cx, float cy, float s, int color) {
        Path roof = new Path();
        roof.moveTo(cx - s * 0.44f, cy - s * 0.02f);
        roof.lineTo(cx, cy - s * 0.42f);
        roof.lineTo(cx + s * 0.44f, cy - s * 0.02f);
        c.drawPath(roof, stroke(color, s * 0.10f));
        RectF body = new RectF(cx - s * 0.30f, cy - s * 0.06f, cx + s * 0.30f, cy + s * 0.40f);
        c.drawRoundRect(body, s * 0.05f, s * 0.05f, fill(color));
    }

    private static void play(Canvas c, float cx, float cy, float s, int color) {
        Path p = new Path();
        p.moveTo(cx - s * 0.22f, cy - s * 0.30f);
        p.lineTo(cx + s * 0.32f, cy);
        p.lineTo(cx - s * 0.22f, cy + s * 0.30f);
        p.close();
        Paint f = fill(color);
        f.setPathEffect(new android.graphics.CornerPathEffect(s * 0.06f));
        c.drawPath(p, f);
    }

    private static void pause(Canvas c, float cx, float cy, float s, int color) {
        float w = s * 0.17f, h = s * 0.30f;
        c.drawRoundRect(new RectF(cx - s * 0.24f, cy - h, cx - s * 0.24f + w, cy + h), w / 3, w / 3, fill(color));
        c.drawRoundRect(new RectF(cx + s * 0.07f, cy - h, cx + s * 0.07f + w, cy + h), w / 3, w / 3, fill(color));
    }

    private static void arrow(Canvas c, float cx, float cy, float s, int color, boolean left) {
        float d = left ? -1 : 1;
        Path p = new Path();
        p.moveTo(cx - d * s * 0.12f, cy - s * 0.28f);
        p.lineTo(cx + d * s * 0.16f, cy);
        p.lineTo(cx - d * s * 0.12f, cy + s * 0.28f);
        c.drawPath(p, stroke(color, s * 0.12f));
    }

    public static void star(Canvas c, float cx, float cy, float r, int color) {
        Path p = new Path();
        for (int i = 0; i < 10; i++) {
            double ang = Math.toRadians(-90 + i * 36);
            float rr = (i % 2 == 0) ? r : r * 0.45f;
            float x = cx + (float) (rr * Math.cos(ang));
            float y = cy + (float) (rr * Math.sin(ang));
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.close();
        Paint f = fill(color);
        f.setPathEffect(new android.graphics.CornerPathEffect(r * 0.12f));
        c.drawPath(p, f);
    }

    private static void sd(Canvas c, float cx, float cy, float s, int color) {
        Path p = new Path();
        p.moveTo(cx - s * 0.28f, cy - s * 0.40f);
        p.lineTo(cx + s * 0.14f, cy - s * 0.40f);
        p.lineTo(cx + s * 0.30f, cy - s * 0.24f);
        p.lineTo(cx + s * 0.30f, cy + s * 0.40f);
        p.lineTo(cx - s * 0.28f, cy + s * 0.40f);
        p.close();
        c.drawPath(p, fill(color));
    }

    private static void trash(Canvas c, float cx, float cy, float s, int color) {
        c.drawRoundRect(new RectF(cx - s * 0.26f, cy - s * 0.20f, cx + s * 0.26f, cy + s * 0.40f), s * 0.06f, s * 0.06f, fill(color));
        c.drawRoundRect(new RectF(cx - s * 0.36f, cy - s * 0.32f, cx + s * 0.36f, cy - s * 0.24f), s * 0.03f, s * 0.03f, fill(color));
        c.drawRoundRect(new RectF(cx - s * 0.10f, cy - s * 0.40f, cx + s * 0.10f, cy - s * 0.30f), s * 0.03f, s * 0.03f, fill(color));
    }

    private static void wifi(Canvas c, float cx, float cy, float s, int color) {
        Paint st = stroke(color, s * 0.09f);
        for (int i = 1; i <= 3; i++) {
            float r = s * 0.14f * i;
            c.drawArc(new RectF(cx - r, cy + s * 0.25f - r, cx + r, cy + s * 0.25f + r), 225, 90, false, st);
        }
        c.drawCircle(cx, cy + s * 0.25f, s * 0.06f, fill(color));
    }

    private static void check(Canvas c, float cx, float cy, float s, int color) {
        Path p = new Path();
        p.moveTo(cx - s * 0.28f, cy);
        p.lineTo(cx - s * 0.06f, cy + s * 0.22f);
        p.lineTo(cx + s * 0.30f, cy - s * 0.22f);
        c.drawPath(p, stroke(color, s * 0.12f));
    }

    /** Carrinho: carro de lado com duas rodas. */
    private static void carIcon(Canvas c, float cx, float cy, float s, int color) {
        Paint f = fill(color);
        RectF body = new RectF(cx - s * 0.44f, cy - s * 0.08f, cx + s * 0.44f, cy + s * 0.18f);
        c.drawRoundRect(body, s * 0.08f, s * 0.08f, f);
        RectF cab = new RectF(cx - s * 0.24f, cy - s * 0.3f, cx + s * 0.16f, cy);
        c.drawRoundRect(cab, s * 0.1f, s * 0.1f, f);
        Paint h = fill(0x55000000);
        c.drawRoundRect(new RectF(cx - s * 0.17f, cy - s * 0.24f, cx + s * 0.09f, cy - s * 0.06f), s * 0.05f, s * 0.05f, h);
        c.drawCircle(cx - s * 0.24f, cy + s * 0.2f, s * 0.12f, f);
        c.drawCircle(cx + s * 0.24f, cy + s * 0.2f, s * 0.12f, f);
        c.drawCircle(cx - s * 0.24f, cy + s * 0.2f, s * 0.05f, h);
        c.drawCircle(cx + s * 0.24f, cy + s * 0.2f, s * 0.05f, h);
    }

    /** Ferramentas: fidget spinner (3 rolamentos em volta do miolo). */
    private static void toolsIcon(Canvas c, float cx, float cy, float s, int color) {
        Paint f = fill(color);
        for (int i = 0; i < 3; i++) {
            double a = Math.toRadians(-90 + i * 120);
            float x = cx + (float) Math.cos(a) * s * 0.24f, y = cy + (float) Math.sin(a) * s * 0.24f;
            c.drawLine(cx, cy, x, y, stroke(color, s * 0.2f));
            c.drawCircle(x, y, s * 0.15f, f);
        }
        c.drawCircle(cx, cy, s * 0.16f, f);
        Paint h = fill(0x55000000);
        for (int i = 0; i < 3; i++) {
            double a = Math.toRadians(-90 + i * 120);
            c.drawCircle(cx + (float) Math.cos(a) * s * 0.24f, cy + (float) Math.sin(a) * s * 0.24f, s * 0.07f, h);
        }
        c.drawCircle(cx, cy, s * 0.07f, h);
    }

    /** Letras: dois cubinhos de letra (A e B) inclinados, a letra recortada na cor do fundo (transparente). */
    private static void lettersIcon(Canvas c, float cx, float cy, float s, int color) {
        Paint f = fill(color);
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
        t.setTextAlign(Paint.Align.CENTER);
        t.setColor(0xFFF08A9C);
        String[] l = {"A", "B"};
        float[][] pos = {{-0.17f, -0.08f, -8f, 0.5f}, {0.2f, 0.16f, 10f, 0.38f}};
        for (int i = 0; i < 2; i++) {
            float x = cx + pos[i][0] * s, y = cy + pos[i][1] * s, h = pos[i][3] * s / 2f;
            c.save();
            c.rotate(pos[i][2], x, y);
            c.drawRoundRect(new android.graphics.RectF(x - h, y - h, x + h, y + h), h * 0.3f, h * 0.3f, f);
            t.setTextSize(h * 1.5f);
            Paint.FontMetrics fm = t.getFontMetrics();
            t.setColor(i == 0 ? 0xFFF06A6A : 0xFF6FA9D8);
            c.drawText(l[i], x, y - (fm.ascent + fm.descent) / 2f, t);
            c.restore();
        }
    }

    /** Blocos: quadrado em cima de um retangulo, com triangulo e bolinha (formas de montar). */
    private static void blocksIcon(Canvas c, float cx, float cy, float s, int color) {
        Paint f = fill(color);
        c.drawRect(cx - s * 0.38f, cy + s * 0.12f, cx + s * 0.38f, cy + s * 0.34f, f);
        c.drawRect(cx - s * 0.3f, cy - s * 0.16f, cx - s * 0.02f, cy + s * 0.1f, f);
        android.graphics.Path t = new android.graphics.Path();
        t.moveTo(cx + s * 0.02f, cy + s * 0.1f);
        t.lineTo(cx + s * 0.34f, cy + s * 0.1f);
        t.lineTo(cx + s * 0.18f, cy - s * 0.18f);
        t.close();
        c.drawPath(t, f);
        c.drawCircle(cx - s * 0.16f, cy - s * 0.3f, s * 0.11f, f);
    }

    /** Gatinha: carinha com orelhas, olhinhos e um coracao (cuidar). */
    private static void petIcon(Canvas c, float cx, float cy, float s, int color) {
        Paint f = fill(color);
        android.graphics.Path ear = new android.graphics.Path();
        ear.moveTo(cx - s * 0.36f, cy - s * 0.12f); ear.lineTo(cx - s * 0.3f, cy - s * 0.42f); ear.lineTo(cx - s * 0.08f, cy - s * 0.24f); ear.close();
        ear.moveTo(cx + s * 0.36f, cy - s * 0.12f); ear.lineTo(cx + s * 0.3f, cy - s * 0.42f); ear.lineTo(cx + s * 0.08f, cy - s * 0.24f); ear.close();
        c.drawPath(ear, f);
        c.drawCircle(cx, cy, s * 0.34f, f);
        Paint d = fill(0xFF41414A);
        c.drawCircle(cx - s * 0.13f, cy - s * 0.04f, s * 0.045f, d);
        c.drawCircle(cx + s * 0.13f, cy - s * 0.04f, s * 0.045f, d);
        Paint n = fill(0xFFF08A7E);
        c.drawCircle(cx, cy + s * 0.07f, s * 0.035f, n);
    }

    /** Caminho do bichinho: trilha em escadinha de bolinhas, saindo de um ponto e chegando numa estrela. */
    private static void pathIcon(Canvas c, float cx, float cy, float s, int color) {
        float[][] pts = {{-0.34f, 0.30f}, {-0.34f, 0.10f}, {-0.34f, -0.08f}, {-0.14f, -0.08f}, {0.06f, -0.08f}, {0.06f, -0.26f}};
        c.drawCircle(cx + s * pts[0][0], cy + s * pts[0][1], s * 0.085f, fill(color));
        for (int i = 1; i < pts.length; i++) c.drawCircle(cx + s * pts[i][0], cy + s * pts[i][1], s * 0.05f, fill(color));
        star(c, cx + s * 0.27f, cy - s * 0.26f, s * 0.16f, color);
    }

    private static void bubbles(Canvas c, float cx, float cy, float s, int color) {
        Paint st = stroke(color, s * 0.06f);
        float[][] b = {{-0.18f, 0.12f, 0.24f}, {0.22f, -0.10f, 0.18f}, {0.12f, 0.28f, 0.11f}, {-0.20f, -0.28f, 0.10f}};
        for (float[] x : b) {
            c.drawCircle(cx + s * x[0], cy + s * x[1], s * x[2], st);
            c.drawCircle(cx + s * x[0] - s * x[2] * 0.35f, cy + s * x[1] - s * x[2] * 0.35f, s * x[2] * 0.22f, fill(color));
        }
    }

    private static void cards(Canvas c, float cx, float cy, float s, int color, int accent) {
        c.save();
        c.rotate(-12, cx, cy);
        c.drawRoundRect(new RectF(cx - s * 0.36f, cy - s * 0.32f, cx + s * 0.04f, cy + s * 0.26f), s * 0.06f, s * 0.06f, fill(color));
        c.restore();
        c.save();
        c.rotate(10, cx, cy);
        RectF r = new RectF(cx - s * 0.06f, cy - s * 0.30f, cx + s * 0.36f, cy + s * 0.30f);
        c.drawRoundRect(r, s * 0.06f, s * 0.06f, fill(color));
        heart(c, r.centerX(), r.centerY(), s * 0.30f, accent);
        c.restore();
    }

    private static void brush(Canvas c, float cx, float cy, float s, int color, int accent) {
        c.save();
        c.rotate(40, cx, cy);
        c.drawRoundRect(new RectF(cx - s * 0.06f, cy - s * 0.44f, cx + s * 0.06f, cy + s * 0.08f), s * 0.05f, s * 0.05f, fill(color));
        c.drawRect(cx - s * 0.08f, cy + s * 0.06f, cx + s * 0.08f, cy + s * 0.16f, fill(color));
        Path tip = new Path();
        tip.moveTo(cx - s * 0.09f, cy + s * 0.16f);
        tip.quadTo(cx - s * 0.10f, cy + s * 0.36f, cx, cy + s * 0.44f);
        tip.quadTo(cx + s * 0.10f, cy + s * 0.36f, cx + s * 0.09f, cy + s * 0.16f);
        tip.close();
        c.drawPath(tip, fill(color));
        c.restore();
        c.drawCircle(cx - s * 0.28f, cy + s * 0.30f, s * 0.08f, fill(color));
    }

    private static void note(Canvas c, float cx, float cy, float s, int color) {
        Paint f = fill(color);
        c.drawOval(new RectF(cx - s * 0.30f, cy + s * 0.12f, cx - s * 0.04f, cy + s * 0.34f), f);
        c.drawOval(new RectF(cx + s * 0.08f, cy + s * 0.04f, cx + s * 0.34f, cy + s * 0.26f), f);
        Paint st = stroke(color, s * 0.07f);
        st.setStrokeCap(Paint.Cap.BUTT);
        c.drawLine(cx - s * 0.06f, cy + s * 0.22f, cx - s * 0.06f, cy - s * 0.32f, st);
        c.drawLine(cx + s * 0.32f, cy + s * 0.14f, cx + s * 0.32f, cy - s * 0.40f, st);
        Paint beam = stroke(color, s * 0.11f);
        beam.setStrokeCap(Paint.Cap.BUTT);
        c.drawLine(cx - s * 0.06f, cy - s * 0.28f, cx + s * 0.32f, cy - s * 0.36f, beam);
    }

    private static void heart(Canvas c, float cx, float cy, float s, int color) {
        Path p = new Path();
        p.moveTo(cx, cy + s * 0.36f);
        p.cubicTo(cx - s * 0.62f, cy - s * 0.04f, cx - s * 0.26f, cy - s * 0.52f, cx, cy - s * 0.18f);
        p.cubicTo(cx + s * 0.26f, cy - s * 0.52f, cx + s * 0.62f, cy - s * 0.04f, cx, cy + s * 0.36f);
        p.close();
        c.drawPath(p, fill(color));
    }

    private static void sun(Canvas c, float cx, float cy, float s, int color) {
        Paint st = stroke(color, s * 0.07f);
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(i * 45);
            c.drawLine(cx + (float) Math.cos(a) * s * 0.28f, cy + (float) Math.sin(a) * s * 0.28f,
                    cx + (float) Math.cos(a) * s * 0.42f, cy + (float) Math.sin(a) * s * 0.42f, st);
        }
        c.drawCircle(cx, cy, s * 0.21f, fill(color));
    }

    private static void moon(Canvas c, float cx, float cy, float s, int color, int bg) {
        c.drawCircle(cx, cy, s * 0.34f, fill(color));
        c.drawCircle(cx + s * 0.16f, cy - s * 0.10f, s * 0.29f, fill(bg));
    }

    private static void flower(Canvas c, float cx, float cy, float s, int color, int center) {
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(i * 60);
            c.drawCircle(cx + (float) Math.cos(a) * s * 0.20f, cy + (float) Math.sin(a) * s * 0.20f, s * 0.15f, fill(color));
        }
        c.drawCircle(cx, cy, s * 0.13f, fill(center));
    }

    private static void fish(Canvas c, float cx, float cy, float s, int color, int eye) {
        c.drawOval(new RectF(cx - s * 0.36f, cy - s * 0.20f, cx + s * 0.20f, cy + s * 0.20f), fill(color));
        Path t = new Path();
        t.moveTo(cx + s * 0.14f, cy);
        t.lineTo(cx + s * 0.42f, cy - s * 0.20f);
        t.lineTo(cx + s * 0.42f, cy + s * 0.20f);
        t.close();
        c.drawPath(t, fill(color));
        c.drawCircle(cx - s * 0.20f, cy - s * 0.04f, s * 0.05f, fill(eye));
    }

    private static void close(Canvas c, float cx, float cy, float s, int color) {
        Paint st = stroke(color, s * 0.12f);
        c.drawLine(cx - s * 0.24f, cy - s * 0.24f, cx + s * 0.24f, cy + s * 0.24f, st);
        c.drawLine(cx + s * 0.24f, cy - s * 0.24f, cx - s * 0.24f, cy + s * 0.24f, st);
    }

    private static void save(Canvas c, float cx, float cy, float s, int color) {
        star(c, cx, cy - s * 0.02f, s * 0.40f, color);
    }
}
