package br.aninhaos.app.games;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import br.aninhaos.app.core.Icons;

/**
 * Figuras do jogo "Letras" (v0.8.0), desenhadas em pixels a partir do centro (cx, cy) e da metade do
 * tamanho (k). Sem canvas.scale nem clipPath (no 4.2 com GPU um fica borrado e o outro nao existe).
 * `t` = relogio (ms) e `act` = 0..1, quanto a figura esta "viva" (logo depois de tocar/ouvir a palavra).
 */
public final class LetterArt {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path path = new Path();
    private final CatArt cat = new CatArt();
    private final CatArt.Pose pose = new CatArt.Pose();
    private static final int INK = 0xFF41414A;

    public LetterArt() {
        s.setStyle(Paint.Style.STROKE);
        s.setStrokeCap(Paint.Cap.ROUND);
        s.setStrokeJoin(Paint.Join.ROUND);
    }

    private static float sin(double a) { return (float) Math.sin(a); }

    private void oval(Canvas c, float x0, float y0, float x1, float y1, int color) {
        p.setColor(color);
        r.set(x0, y0, x1, y1);
        c.drawOval(r, p);
    }

    private Paint fill(int color) { p.setColor(color); return p; }

    private void dot(Canvas c, float x, float y, float rad, int color) {
        p.setColor(color);
        c.drawCircle(x, y, rad, p);
    }

    private void eye(Canvas c, float x, float y, float k, long t) {
        boolean blink = (t % 3100) < 130;
        if (blink) {
            s.setColor(INK);
            s.setStrokeWidth(k * 0.035f);
            c.drawLine(x - k * 0.05f, y, x + k * 0.05f, y, s);
        } else {
            dot(c, x, y, k * 0.055f, INK);
            dot(c, x + k * 0.018f, y - k * 0.02f, k * 0.018f, 0xFFFFFFFF);
        }
    }

    private void smile(Canvas c, float x, float y, float w, float k) {
        s.setColor(INK);
        s.setStrokeWidth(k * 0.035f);
        r.set(x - w, y - w * 0.8f, x + w, y + w * 0.8f);
        c.drawArc(r, 25, 130, false, s);
    }

    public void draw(Canvas c, int pic, float cx, float cy, float k, long t, float act) {
        switch (pic) {
            case LetterLogic.ABELHA: abelha(c, cx, cy, k, t, act); break;
            case LetterLogic.NAVIO: navio(c, cx, cy, k, t, act); break;
            case LetterLogic.SOL: sol(c, cx, cy, k, t, act); break;
            case LetterLogic.OVO: ovo(c, cx, cy, k, t, act); break;
            case LetterLogic.FLOR: flor(c, cx, cy, k, t, act); break;
            case LetterLogic.ILHA: ilha(c, cx, cy, k, t, act); break;
            case LetterLogic.ESTRELA: estrela(c, cx, cy, k, t, act); break;
            case LetterLogic.UVA: uva(c, cx, cy, k, t, act); break;
            case LetterLogic.BOLA: bola(c, cx, cy, k, t, act); break;
            case LetterLogic.CASA: casa(c, cx, cy, k, t, act); break;
            case LetterLogic.DADO: dado(c, cx, cy, k, t, act); break;
            case LetterLogic.GATO: gato(c, cx, cy, k, t, act); break;
            case LetterLogic.LUA: lua(c, cx, cy, k, t, act); break;
            case LetterLogic.MACA: maca(c, cx, cy, k, t, act); break;
            case LetterLogic.PATO: pato(c, cx, cy, k, t, act); break;
            case LetterLogic.VACA: vaca(c, cx, cy, k, t, act); break;
            case LetterLogic.BANANA: banana(c, cx, cy, k, t, act); break;
            case LetterLogic.PEIXE: peixe(c, cx, cy, k, t, act); break;
            case LetterLogic.AVIAO: aviao(c, cx, cy, k, t, act); break;
            case LetterLogic.HIPOPOTAMO: hipopotamo(c, cx, cy, k, t, act); break;
            case LetterLogic.JACARE: jacare(c, cx, cy, k, t, act); break;
            case LetterLogic.KIWI: kiwi(c, cx, cy, k, t, act); break;
            case LetterLogic.QUEIJO: queijo(c, cx, cy, k, t, act); break;
            case LetterLogic.RATO: rato(c, cx, cy, k, t, act); break;
            case LetterLogic.TARTARUGA: tartaruga(c, cx, cy, k, t, act); break;
            case LetterLogic.WAFFLE: waffle(c, cx, cy, k, t, act); break;
            case LetterLogic.XICARA: xicara(c, cx, cy, k, t, act); break;
            case LetterLogic.YAKISOBA: yakisoba(c, cx, cy, k, t, act); break;
            case LetterLogic.ZEBRA: zebra(c, cx, cy, k, t, act); break;
            case LetterLogic.CORUJA: sounds().draw(c, LetterLogic.SC_CORUJA, cx, cy, k, t, act); break;
            case LetterLogic.GUARDACHUVA: guardachuva(c, cx, cy, k, t, act); break;
            case LetterLogic.LIMAO: limao(c, cx, cy, k, t, act); break;
            case LetterLogic.NINHO: ninho(c, cx, cy, k, t, act); break;
            case LetterLogic.VAN: van(c, cx, cy, k, t, act); break;
            case LetterLogic.AGUAVIVA: aguaviva(c, cx, cy, k, t, act); break;
            case LetterLogic.RAINHA: rainha(c, cx, cy, k, t, act); break;
            case LetterLogic.ARCOIRIS: arcoiris(c, cx, cy, k, t, act); break;
            case LetterLogic.XILOFONE: xilofone(c, cx, cy, k, t, act); break;
            case LetterLogic.IOIO: ioio(c, cx, cy, k, t, act); break;
            default: break;
        }
    }

    // ---------------------------------------------------------------- figuras

    private void abelha(Canvas c, float cx, float cy, float k, long t, float act) {
        // voa em oito quando viva; parada, flutua
        float fx = cx + act * k * 0.25f * sin(t / 300.0), fy = cy + k * 0.05f * sin(t / 420.0) + act * k * 0.12f * sin(t / 150.0);
        float flap = sin(t / (act > 0.05f ? 35.0 : 120.0));
        // asas
        p.setColor(0xCCE8F4FF);
        float wh = k * (0.32f + 0.06f * flap);
        r.set(fx - k * 0.30f, fy - k * 0.30f - wh, fx + k * 0.02f, fy - k * 0.18f);
        c.drawOval(r, p);
        r.set(fx - k * 0.02f, fy - k * 0.30f - wh * 0.9f, fx + k * 0.28f, fy - k * 0.18f);
        c.drawOval(r, p);
        s.setColor(0x6698B8D8);
        s.setStrokeWidth(k * 0.02f);
        r.set(fx - k * 0.30f, fy - k * 0.30f - wh, fx + k * 0.02f, fy - k * 0.18f);
        c.drawOval(r, s);
        // ferrao
        p.setColor(INK);
        path.reset();
        path.moveTo(fx + k * 0.50f, fy - k * 0.06f);
        path.lineTo(fx + k * 0.68f, fy + k * 0.02f);
        path.lineTo(fx + k * 0.50f, fy + k * 0.10f);
        path.close();
        c.drawPath(path, p);
        // corpo + listras (largura da listra segue a curva da elipse)
        float a = k * 0.52f, b = k * 0.34f;
        oval(c, fx - a, fy - b, fx + a, fy + b, 0xFFFFD23F);
        p.setColor(INK);
        for (float u : new float[]{0.05f, 0.42f}) {
            float x = fx + u * a, hw = k * 0.08f;
            float hh = b * (float) Math.sqrt(Math.max(0, 1 - (u * u))) * 0.96f;
            r.set(x - hw, fy - hh, x + hw, fy + hh);
            c.drawRoundRect(r, hw, hw, p);
        }
        // cabeca
        dot(c, fx - k * 0.52f, fy - k * 0.04f, k * 0.27f, INK);
        dot(c, fx - k * 0.60f, fy - k * 0.10f, k * 0.075f, 0xFFFFFFFF);
        dot(c, fx - k * 0.62f, fy - k * 0.10f, k * 0.038f, INK);
        s.setColor(0xFFFFFFFF);
        s.setStrokeWidth(k * 0.03f);
        r.set(fx - k * 0.74f, fy - k * 0.10f, fx - k * 0.52f, fy + k * 0.12f);
        c.drawArc(r, 40, 100, false, s);
        // antenas
        s.setColor(INK);
        s.setStrokeWidth(k * 0.035f);
        c.drawLine(fx - k * 0.58f, fy - k * 0.28f, fx - k * 0.72f, fy - k * 0.52f, s);
        c.drawLine(fx - k * 0.46f, fy - k * 0.29f, fx - k * 0.44f, fy - k * 0.55f, s);
        dot(c, fx - k * 0.72f, fy - k * 0.52f, k * 0.05f, INK);
        dot(c, fx - k * 0.44f, fy - k * 0.55f, k * 0.05f, INK);
        if (act > 0.05f) { // rastro pontilhado
            for (int i = 1; i <= 4; i++) {
                double tt = (t - i * 90) / 300.0;
                dot(c, cx + act * k * 0.25f * sin(tt) + k * 0.75f, cy + k * 0.05f * sin(tt * 300 / 420), k * 0.03f, 0x88FFD23F);
            }
        }
    }

    private void navio(Canvas c, float cx, float cy, float k, long t, float act) {
        float bob = k * 0.04f * sin(t / 500.0) + act * k * 0.05f * sin(t / 160.0);
        float y = cy + bob;
        // fumaca
        for (int i = 0; i < 3; i++) {
            float u = ((t / 1400f) + i / 3f) % 1f;
            int alpha = (int) (160 * (1 - u));
            dot(c, cx + k * 0.25f + u * k * 0.35f, y - k * 0.62f - u * k * 0.45f, k * (0.07f + u * 0.12f), (alpha << 24) | 0xDDDDDD);
        }
        // chamine
        p.setColor(0xFFF06A6A);
        r.set(cx + k * 0.12f, y - k * 0.62f, cx + k * 0.34f, y - k * 0.20f);
        c.drawRect(r, p);
        p.setColor(INK);
        r.set(cx + k * 0.12f, y - k * 0.64f, cx + k * 0.34f, y - k * 0.56f);
        c.drawRect(r, p);
        // cabine
        p.setColor(0xFFFFFFFF);
        r.set(cx - k * 0.45f, y - k * 0.35f, cx + k * 0.25f, y - k * 0.02f);
        c.drawRoundRect(r, k * 0.06f, k * 0.06f, p);
        for (int i = 0; i < 3; i++) dot(c, cx - k * 0.32f + i * k * 0.2f, y - k * 0.18f, k * 0.065f, 0xFF7EC3E8);
        // casco
        p.setColor(0xFF3E6FB0);
        path.reset();
        path.moveTo(cx - k * 0.85f, y - k * 0.02f);
        path.lineTo(cx + k * 0.85f, y - k * 0.02f);
        path.lineTo(cx + k * 0.62f, y + k * 0.38f);
        path.lineTo(cx - k * 0.62f, y + k * 0.38f);
        path.close();
        c.drawPath(path, p);
        p.setColor(0xFFFFFFFF);
        r.set(cx - k * 0.78f, y + k * 0.06f, cx + k * 0.78f, y + k * 0.12f);
        c.drawRect(r, p);
        // ondas
        s.setColor(0xFF6FA9D8);
        s.setStrokeWidth(k * 0.07f);
        for (int row = 0; row < 2; row++) {
            path.reset();
            float wy = cy + k * (0.42f + row * 0.16f);
            float off = ((t / 18f) + row * k * 0.3f) % (k * 0.5f);
            path.moveTo(cx - k * 0.95f, wy);
            for (float x = -k * 0.95f - off; x < k * 0.95f; x += k * 0.25f) {
                path.quadTo(cx + x + k * 0.125f, wy - k * 0.08f, cx + x + k * 0.25f, wy);
            }
            c.drawPath(path, s);
        }
    }

    private void sol(Canvas c, float cx, float cy, float k, long t, float act) {
        float R = k * 0.45f;
        dot(c, cx, cy, R * 1.6f, 0x33FFD45C);
        s.setColor(0xFFFFC94D);
        s.setStrokeWidth(R * 0.17f);
        double rot = t / (act > 0.05f ? 500.0 : 1600.0);
        for (int i = 0; i < 10; i++) {
            double a = rot + i * Math.PI / 5;
            float r0 = R * 1.22f, r1 = R * (1.6f + 0.1f * sin(t / 200.0 + i));
            c.drawLine(cx + (float) Math.cos(a) * r0, cy + (float) Math.sin(a) * r0, cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1, s);
        }
        dot(c, cx, cy, R, 0xFFFFD45C);
        eye(c, cx - R * 0.35f, cy - R * 0.12f, k, t);
        eye(c, cx + R * 0.35f, cy - R * 0.12f, k, t);
        smile(c, cx, cy + R * 0.12f, R * 0.4f, k);
        dot(c, cx - R * 0.58f, cy + R * 0.2f, R * 0.13f, 0x66F08A7E);
        dot(c, cx + R * 0.58f, cy + R * 0.2f, R * 0.13f, 0x66F08A7E);
    }

    private void ovo(Canvas c, float cx, float cy, float k, long t, float act) {
        float wob = act * 12f * sin(t / 90.0);
        c.save();
        c.rotate(wob, cx, cy + k * 0.55f);
        oval(c, cx - k * 0.42f, cy - k * 0.62f, cx + k * 0.42f, cy + k * 0.58f, 0xFFFFF3DE);
        s.setColor(0xFFE8D3B0);
        s.setStrokeWidth(k * 0.03f);
        r.set(cx - k * 0.42f, cy - k * 0.62f, cx + k * 0.42f, cy + k * 0.58f);
        c.drawOval(r, s);
        oval(c, cx - k * 0.25f, cy - k * 0.42f, cx - k * 0.08f, cy - k * 0.12f, 0xAAFFFFFF);
        if (act > 0.3f) { // rachadinha
            s.setColor(0xFFB89B70);
            path.reset();
            path.moveTo(cx - k * 0.30f, cy);
            path.lineTo(cx - k * 0.15f, cy - k * 0.08f);
            path.lineTo(cx, cy + k * 0.02f);
            path.lineTo(cx + k * 0.14f, cy - k * 0.08f);
            path.lineTo(cx + k * 0.30f, cy);
            c.drawPath(path, s);
        }
        c.restore();
        p.setColor(0x22000000);
        r.set(cx - k * 0.4f, cy + k * 0.58f, cx + k * 0.4f, cy + k * 0.68f);
        c.drawOval(r, p);
    }

    private void flor(Canvas c, float cx, float cy, float k, long t, float act) {
        float sway = sin(t / 600.0) * 3f;
        c.save();
        c.rotate(sway, cx, cy + k * 0.8f);
        s.setColor(0xFF5E9F58);
        s.setStrokeWidth(k * 0.08f);
        c.drawLine(cx, cy - k * 0.1f, cx, cy + k * 0.8f, s);
        p.setColor(0xFF7DBF77);
        path.reset();
        path.moveTo(cx, cy + k * 0.5f);
        path.quadTo(cx + k * 0.35f, cy + k * 0.25f, cx + k * 0.45f, cy + k * 0.42f);
        path.quadTo(cx + k * 0.25f, cy + k * 0.6f, cx, cy + k * 0.5f);
        c.drawPath(path, p);
        path.reset();
        path.moveTo(cx, cy + k * 0.65f);
        path.quadTo(cx - k * 0.35f, cy + k * 0.40f, cx - k * 0.45f, cy + k * 0.57f);
        path.quadTo(cx - k * 0.25f, cy + k * 0.75f, cx, cy + k * 0.65f);
        c.drawPath(path, p);
        float fy = cy - k * 0.32f;
        double spin = act * t / 300.0;
        float pr = k * (0.20f + 0.03f * act * sin(t / 100.0));
        for (int i = 0; i < 6; i++) {
            double a = spin + i * Math.PI / 3;
            dot(c, cx + (float) Math.cos(a) * k * 0.27f, fy + (float) Math.sin(a) * k * 0.27f, pr, i % 2 == 0 ? 0xFFF08A9C : 0xFFF4A7B9);
        }
        dot(c, cx, fy, k * 0.18f, 0xFFF2B33D);
        eye(c, cx - k * 0.06f, fy - k * 0.03f, k * 0.8f, t);
        eye(c, cx + k * 0.06f, fy - k * 0.03f, k * 0.8f, t);
        smile(c, cx, fy + k * 0.04f, k * 0.06f, k * 0.8f);
        c.restore();
    }

    private void ilha(Canvas c, float cx, float cy, float k, long t, float act) {
        // mar
        p.setColor(0xFF7EC3E8);
        r.set(cx - k * 0.95f, cy + k * 0.35f, cx + k * 0.95f, cy + k * 0.75f);
        c.drawRoundRect(r, k * 0.2f, k * 0.2f, p);
        // areia
        oval(c, cx - k * 0.75f, cy + k * 0.15f, cx + k * 0.75f, cy + k * 0.6f, 0xFFF5D7A1);
        // coqueiro
        float sway = sin(t / 700.0) * 4f + act * 8f * sin(t / 180.0);
        c.save();
        c.rotate(sway, cx - k * 0.05f, cy + k * 0.3f);
        s.setColor(0xFFA0703F);
        s.setStrokeWidth(k * 0.11f);
        path.reset();
        path.moveTo(cx - k * 0.05f, cy + k * 0.3f);
        path.quadTo(cx - k * 0.12f, cy - k * 0.15f, cx + k * 0.08f, cy - k * 0.48f);
        c.drawPath(path, s);
        float tx = cx + k * 0.08f, ty = cy - k * 0.5f;
        p.setColor(0xFF5FAE55);
        for (int i = 0; i < 5; i++) {
            double a = Math.PI * (1.05 + i * 0.22);
            float ex = tx + (float) Math.cos(a) * k * 0.55f, ey = ty + (float) Math.sin(a) * k * 0.30f + k * 0.12f;
            path.reset();
            path.moveTo(tx, ty);
            path.quadTo((tx + ex) / 2f, ty - k * 0.22f, ex, ey);
            path.quadTo((tx + ex) / 2f, ty - k * 0.04f, tx, ty);
            c.drawPath(path, p);
        }
        dot(c, tx - k * 0.05f, ty + k * 0.06f, k * 0.07f, 0xFF8A5A2B);
        dot(c, tx + k * 0.07f, ty + k * 0.07f, k * 0.07f, 0xFF8A5A2B);
        c.restore();
        // ondinhas
        s.setColor(0xFFFFFFFF);
        s.setStrokeWidth(k * 0.04f);
        float off = (t / 25f) % (k * 0.4f);
        for (float x = -k * 0.8f + off; x < k * 0.8f; x += k * 0.4f) {
            r.set(cx + x, cy + k * 0.58f, cx + x + k * 0.2f, cy + k * 0.70f);
            c.drawArc(r, 200, 140, false, s);
        }
    }

    private void estrela(Canvas c, float cx, float cy, float k, long t, float act) {
        float glow = 0.5f + 0.5f * sin(t / 300.0);
        dot(c, cx, cy, k * (0.7f + 0.08f * glow), 0x33FFE08A);
        c.save();
        c.rotate(act * (t / 6f % 360f) + sin(t / 700.0) * 6f, cx, cy);
        Icons.star(c, cx, cy + k * 0.03f, k * 0.66f, 0xFFE0A21F);
        Icons.star(c, cx, cy, k * 0.62f, 0xFFFFD23F);
        c.restore();
        eye(c, cx - k * 0.13f, cy - k * 0.02f, k, t);
        eye(c, cx + k * 0.13f, cy - k * 0.02f, k, t);
        smile(c, cx, cy + k * 0.07f, k * 0.09f, k);
    }

    private void uva(Canvas c, float cx, float cy, float k, long t, float act) {
        float jig = act * k * 0.03f;
        s.setColor(0xFF7A5A2E);
        s.setStrokeWidth(k * 0.07f);
        c.drawLine(cx, cy - k * 0.55f, cx + k * 0.05f, cy - k * 0.75f, s);
        p.setColor(0xFF7DBF77);
        path.reset();
        path.moveTo(cx + k * 0.03f, cy - k * 0.62f);
        path.quadTo(cx + k * 0.35f, cy - k * 0.85f, cx + k * 0.48f, cy - k * 0.6f);
        path.quadTo(cx + k * 0.25f, cy - k * 0.48f, cx + k * 0.03f, cy - k * 0.62f);
        c.drawPath(path, p);
        int[] rows = {4, 3, 2, 1};
        float gr = k * 0.15f;
        for (int row = 0; row < rows.length; row++) {
            for (int i = 0; i < rows[row]; i++) {
                float x = cx + (i - (rows[row] - 1) / 2f) * gr * 1.9f + jig * sin(t / 80.0 + row + i);
                float y = cy - k * 0.38f + row * gr * 1.65f + jig * sin(t / 95.0 + i);
                dot(c, x, y, gr, 0xFF8E5BC2);
                dot(c, x - gr * 0.35f, y - gr * 0.35f, gr * 0.3f, 0x66FFFFFF);
            }
        }
    }

    private void bola(Canvas c, float cx, float cy, float k, long t, float act) {
        float hop = act * Math.abs(sin(t / 170.0)) * k * 0.3f;
        float R = k * 0.55f, y = cy - hop + k * 0.1f;
        p.setColor(0x22000000);
        float sh = 1f - hop / (k * 0.4f) * 0.4f;
        r.set(cx - R * sh, cy + k * 0.62f, cx + R * sh, cy + k * 0.72f);
        c.drawOval(r, p);
        int[] cols = {0xFFF06A6A, 0xFFFFFFFF, 0xFF6FA9D8, 0xFFFFFFFF, 0xFFFFD23F, 0xFFFFFFFF};
        float rot = (t / 8f) * act;
        r.set(cx - R, y - R, cx + R, y + R);
        for (int i = 0; i < 6; i++) {
            p.setColor(cols[i]);
            c.drawArc(r, rot + i * 60, 61, true, p);
        }
        dot(c, cx, y, R * 0.16f, 0xFFF2B33D);
        s.setColor(0x33000000);
        s.setStrokeWidth(k * 0.025f);
        c.drawCircle(cx, y, R, s);
        dot(c, cx - R * 0.45f, y - R * 0.45f, R * 0.16f, 0x88FFFFFF);
    }

    private void casa(Canvas c, float cx, float cy, float k, long t, float act) {
        // fumaca
        for (int i = 0; i < 3; i++) {
            float u = ((t / 1600f) + i / 3f) % 1f;
            dot(c, cx + k * 0.42f + u * k * 0.2f, cy - k * 0.72f - u * k * 0.3f, k * (0.05f + u * 0.1f), ((int) (150 * (1 - u)) << 24) | 0xE6E6E6);
        }
        p.setColor(0xFFB0603A);
        r.set(cx + k * 0.32f, cy - k * 0.7f, cx + k * 0.5f, cy - k * 0.35f);
        c.drawRect(r, p);
        // parede
        p.setColor(0xFFFCE3C4);
        r.set(cx - k * 0.6f, cy - k * 0.15f, cx + k * 0.6f, cy + k * 0.68f);
        c.drawRect(r, p);
        // telhado
        p.setColor(0xFFF06A6A);
        path.reset();
        path.moveTo(cx - k * 0.78f, cy - k * 0.12f);
        path.lineTo(cx, cy - k * 0.78f);
        path.lineTo(cx + k * 0.78f, cy - k * 0.12f);
        path.close();
        c.drawPath(path, p);
        // porta
        p.setColor(0xFF8A5A2B);
        r.set(cx - k * 0.15f, cy + k * 0.22f, cx + k * 0.15f, cy + k * 0.68f);
        c.drawRoundRect(r, k * 0.12f, k * 0.12f, p);
        dot(c, cx + k * 0.08f, cy + k * 0.46f, k * 0.03f, 0xFFF2B33D);
        // janelas (acendem quando viva)
        int win = act > 0.05f && (t / 250) % 2 == 0 ? 0xFFFFE27A : 0xFF9CCBEF;
        for (int i = -1; i <= 1; i += 2) {
            p.setColor(win);
            r.set(cx + i * k * 0.38f - k * 0.13f, cy + k * 0.02f, cx + i * k * 0.38f + k * 0.13f, cy + k * 0.26f);
            c.drawRect(r, p);
            s.setColor(0xFFFFFFFF);
            s.setStrokeWidth(k * 0.03f);
            c.drawLine(cx + i * k * 0.38f, cy + k * 0.02f, cx + i * k * 0.38f, cy + k * 0.26f, s);
            c.drawLine(cx + i * k * 0.38f - k * 0.13f, cy + k * 0.14f, cx + i * k * 0.38f + k * 0.13f, cy + k * 0.14f, s);
        }
    }

    private void dado(Canvas c, float cx, float cy, float k, long t, float act) {
        float rot = act * 20f * sin(t / 70.0);
        int face = act > 0.05f ? (int) ((t / 120) % 6) + 1 : 5;
        c.save();
        c.rotate(rot, cx, cy);
        p.setColor(0x22000000);
        r.set(cx - k * 0.5f, cy - k * 0.44f, cx + k * 0.56f, cy + k * 0.62f);
        c.drawRoundRect(r, k * 0.18f, k * 0.18f, p);
        p.setColor(0xFFFFFFFF);
        r.set(cx - k * 0.52f, cy - k * 0.52f, cx + k * 0.52f, cy + k * 0.52f);
        c.drawRoundRect(r, k * 0.18f, k * 0.18f, p);
        s.setColor(0xFFD6D3CF);
        s.setStrokeWidth(k * 0.03f);
        c.drawRoundRect(r, k * 0.18f, k * 0.18f, s);
        float d = k * 0.27f, pr = k * 0.085f;
        int col = 0xFFF06A6A;
        boolean[] on = new boolean[9]; // 3x3
        switch (face) {
            case 1: on[4] = true; break;
            case 2: on[0] = on[8] = true; break;
            case 3: on[0] = on[4] = on[8] = true; break;
            case 4: on[0] = on[2] = on[6] = on[8] = true; break;
            case 5: on[0] = on[2] = on[4] = on[6] = on[8] = true; break;
            default: on[0] = on[2] = on[3] = on[5] = on[6] = on[8] = true; break;
        }
        for (int i = 0; i < 9; i++) if (on[i]) dot(c, cx + (i % 3 - 1) * d, cy + (i / 3 - 1) * d, pr, col);
        c.restore();
    }

    private void gato(Canvas c, float cx, float cy, float k, long t, float act) {
        pose.eyes = act > 0.3f ? CatArt.EYE_HAPPY : ((t % 2700) < 130 ? CatArt.EYE_BLINK : CatArt.EYE_OPEN);
        pose.mouth = act > 0.5f ? CatArt.MOUTH_OPEN : CatArt.MOUTH_SMILE;
        pose.mouthOpen = act > 0.5f ? 0.7f : 0f;
        pose.tail = sin(t / 300.0) * 0.5f;
        pose.lean = sin(t / 600.0) * 0.06f;
        pose.pawR = act > 0.1f ? 0.5f + 0.5f * sin(t / 140.0) : 0f;
        pose.blush = true;
        float R = k * 0.44f;
        cat.draw(c, cx, cy + k * 0.18f - act * k * 0.08f * Math.abs(sin(t / 160.0)), R, pose);
    }

    private void lua(Canvas c, float cx, float cy, float k, long t, float act) {
        for (int i = 0; i < 4; i++) {
            float tw = 0.5f + 0.5f * sin(t / 260.0 + i * 1.7);
            Icons.star(c, cx + k * (i % 2 == 0 ? 0.55f : -0.6f) + i * k * 0.05f, cy + k * (-0.6f + i * 0.38f), k * (0.06f + 0.04f * tw), 0xFFFFE27A);
        }
        float R = k * 0.58f, d = R * 0.9f;
        float rock = sin(t / 800.0) * 5f + act * 10f * sin(t / 200.0);
        c.save();
        c.rotate(rock, cx, cy);
        float ccx = cx - k * 0.05f;
        // crescente: arco externo pela esquerda e arco interno (circulo deslocado para a direita) de volta
        float ri = (float) Math.hypot(d, R);
        double ang = Math.toDegrees(Math.atan2(R, -d)); // ponto de baixo visto do centro interno
        path.reset();
        r.set(ccx - R, cy - R, ccx + R, cy + R);
        path.arcTo(r, 90, 180, true);
        r.set(ccx + d - ri, cy - ri, ccx + d + ri, cy + ri);
        path.arcTo(r, (float) -ang, (float) -(360 - 2 * ang), false);
        path.close();
        p.setColor(0xFFFFE27A);
        c.drawPath(path, p);
        // rostinho dormindo (na parte grossa do crescente)
        s.setColor(INK);
        s.setStrokeWidth(k * 0.035f);
        r.set(ccx - R * 0.86f, cy - R * 0.28f, ccx - R * 0.62f, cy - R * 0.06f);
        c.drawArc(r, 20, 140, false, s);
        dot(c, ccx - R * 0.6f, cy + R * 0.1f, R * 0.08f, 0x66F08A7E);
        r.set(ccx - R * 0.88f, cy + R * 0.08f, ccx - R * 0.66f, cy + R * 0.30f);
        c.drawArc(r, 20, 140, false, s);
        c.restore();
    }

    private void maca(Canvas c, float cx, float cy, float k, long t, float act) {
        float hop = act * Math.abs(sin(t / 180.0)) * k * 0.15f;
        float y = cy - hop;
        s.setColor(0xFF7A5A2E);
        s.setStrokeWidth(k * 0.07f);
        c.drawLine(cx, y - k * 0.38f, cx + k * 0.06f, y - k * 0.62f, s);
        p.setColor(0xFF7DBF77);
        path.reset();
        path.moveTo(cx + k * 0.04f, y - k * 0.52f);
        path.quadTo(cx + k * 0.32f, y - k * 0.75f, cx + k * 0.45f, y - k * 0.55f);
        path.quadTo(cx + k * 0.24f, y - k * 0.40f, cx + k * 0.04f, y - k * 0.52f);
        c.drawPath(path, p);
        dot(c, cx - k * 0.2f, y + k * 0.06f, k * 0.42f, 0xFFE0565B);
        dot(c, cx + k * 0.2f, y + k * 0.06f, k * 0.42f, 0xFFE0565B);
        oval(c, cx - k * 0.5f, y - k * 0.1f, cx + k * 0.5f, y + k * 0.55f, 0xFFE0565B);
        oval(c, cx - k * 0.42f, y - k * 0.2f, cx - k * 0.2f, y + k * 0.1f, 0x77FFFFFF);
    }

    private void pato(Canvas c, float cx, float cy, float k, long t, float act) {
        float bob = k * 0.03f * sin(t / 400.0) + act * k * 0.05f * Math.abs(sin(t / 120.0));
        float y = cy + bob;
        // agua
        p.setColor(0x887EC3E8);
        r.set(cx - k * 0.9f, cy + k * 0.42f, cx + k * 0.9f, cy + k * 0.70f);
        c.drawOval(r, p);
        // corpo
        oval(c, cx - k * 0.62f, y - k * 0.05f, cx + k * 0.45f, y + k * 0.52f, 0xFFFFD23F);
        p.setColor(0xFFFFD23F);
        path.reset(); // rabinho
        path.moveTo(cx + k * 0.35f, y + k * 0.1f);
        path.lineTo(cx + k * 0.65f, y - k * 0.08f);
        path.lineTo(cx + k * 0.45f, y + k * 0.3f);
        path.close();
        c.drawPath(path, p);
        oval(c, cx - k * 0.25f, y + k * 0.08f, cx + k * 0.22f, y + k * 0.36f, 0xFFF2B33D); // asa
        // cabeca
        float hx = cx - k * 0.38f, hy = y - k * 0.28f;
        dot(c, hx, hy, k * 0.27f, 0xFFFFD23F);
        // bico (abre quando "qua")
        float open = act > 0.3f ? Math.abs(sin(t / 90.0)) * k * 0.08f : 0f;
        p.setColor(0xFFF2994A);
        path.reset();
        path.moveTo(hx - k * 0.2f, hy - k * 0.02f);
        path.lineTo(hx - k * 0.52f, hy + k * 0.02f - open);
        path.lineTo(hx - k * 0.2f, hy + k * 0.08f);
        path.close();
        c.drawPath(path, p);
        path.reset();
        path.moveTo(hx - k * 0.2f, hy + k * 0.08f);
        path.lineTo(hx - k * 0.47f, hy + k * 0.08f + open);
        path.lineTo(hx - k * 0.2f, hy + k * 0.14f);
        path.close();
        c.drawPath(path, p);
        eye(c, hx - k * 0.06f, hy - k * 0.08f, k, t);
        dot(c, hx + k * 0.06f, hy + k * 0.06f, k * 0.05f, 0x66F08A7E);
    }

    private void vaca(Canvas c, float cx, float cy, float k, long t, float act) {
        float nod = act * 6f * sin(t / 150.0);
        // pernas
        p.setColor(0xFFFFFFFF);
        for (float lx : new float[]{-0.48f, -0.25f, 0.18f, 0.42f}) {
            r.set(cx + lx * k - k * 0.07f, cy + k * 0.15f, cx + lx * k + k * 0.07f, cy + k * 0.62f);
            c.drawRect(r, p);
            p.setColor(INK);
            r.set(cx + lx * k - k * 0.07f, cy + k * 0.55f, cx + lx * k + k * 0.07f, cy + k * 0.64f);
            c.drawRect(r, p);
            p.setColor(0xFFFFFFFF);
        }
        // corpo
        p.setColor(0xFFFFFFFF);
        r.set(cx - k * 0.62f, cy - k * 0.25f, cx + k * 0.55f, cy + k * 0.30f);
        c.drawRoundRect(r, k * 0.25f, k * 0.25f, p);
        s.setColor(0xFFD6D3CF);
        s.setStrokeWidth(k * 0.025f);
        c.drawRoundRect(r, k * 0.25f, k * 0.25f, s);
        oval(c, cx - k * 0.2f, cy - k * 0.22f, cx + k * 0.12f, cy + k * 0.06f, INK);
        oval(c, cx + k * 0.22f, cy - k * 0.05f, cx + k * 0.45f, cy + k * 0.22f, INK);
        oval(c, cx - k * 0.52f, cy + k * 0.02f, cx - k * 0.32f, cy + k * 0.22f, INK);
        // rabo
        s.setColor(INK);
        s.setStrokeWidth(k * 0.04f);
        c.drawLine(cx + k * 0.55f, cy - k * 0.15f, cx + k * 0.72f, cy + k * 0.1f + k * 0.05f * sin(t / 250.0), s);
        // cabeca
        c.save();
        c.rotate(nod, cx - k * 0.6f, cy - k * 0.15f);
        float hx = cx - k * 0.68f, hy = cy - k * 0.30f;
        p.setColor(0xFFE8D3B0); // chifres
        path.reset();
        path.moveTo(hx - k * 0.18f, hy - k * 0.18f);
        path.lineTo(hx - k * 0.28f, hy - k * 0.40f);
        path.lineTo(hx - k * 0.08f, hy - k * 0.22f);
        path.close();
        c.drawPath(path, p);
        path.reset();
        path.moveTo(hx + k * 0.18f, hy - k * 0.18f);
        path.lineTo(hx + k * 0.28f, hy - k * 0.40f);
        path.lineTo(hx + k * 0.08f, hy - k * 0.22f);
        path.close();
        c.drawPath(path, p);
        oval(c, hx - k * 0.42f, hy - k * 0.18f, hx - k * 0.14f, hy - k * 0.04f, 0xFFFFFFFF); // orelhas
        oval(c, hx + k * 0.14f, hy - k * 0.18f, hx + k * 0.42f, hy - k * 0.04f, 0xFFFFFFFF);
        oval(c, hx - k * 0.24f, hy - k * 0.26f, hx + k * 0.24f, hy + k * 0.22f, 0xFFFFFFFF);
        oval(c, hx - k * 0.22f, hy + k * 0.04f, hx + k * 0.22f, hy + k * 0.30f, 0xFFF4C9D8); // focinho
        dot(c, hx - k * 0.08f, hy + k * 0.17f, k * 0.035f, 0xFFC98A9C);
        dot(c, hx + k * 0.08f, hy + k * 0.17f, k * 0.035f, 0xFFC98A9C);
        eye(c, hx - k * 0.1f, hy - k * 0.07f, k, t);
        eye(c, hx + k * 0.1f, hy - k * 0.07f, k, t);
        c.restore();
    }

    private void banana(Canvas c, float cx, float cy, float k, long t, float act) {
        float rock = sin(t / 700.0) * 5f + act * 12f * sin(t / 140.0);
        c.save();
        c.rotate(rock, cx, cy);
        path.reset();
        path.moveTo(cx - k * 0.62f, cy - k * 0.35f);
        path.quadTo(cx - k * 0.45f, cy + k * 0.55f, cx + k * 0.62f, cy + k * 0.18f);
        path.quadTo(cx - k * 0.2f, cy + k * 0.20f, cx - k * 0.45f, cy - k * 0.42f);
        path.close();
        p.setColor(0xFFFFD84D);
        c.drawPath(path, p);
        s.setColor(0xFFE0B23A);
        s.setStrokeWidth(k * 0.03f);
        c.drawPath(path, s);
        dot(c, cx - k * 0.54f, cy - k * 0.40f, k * 0.06f, 0xFF8A5A2B);
        dot(c, cx + k * 0.60f, cy + k * 0.18f, k * 0.04f, 0xFF8A5A2B);
        eye(c, cx - k * 0.12f, cy + k * 0.18f, k * 0.9f, t);
        eye(c, cx + k * 0.08f, cy + k * 0.20f, k * 0.9f, t);
        c.restore();
    }

    private void peixe(Canvas c, float cx, float cy, float k, long t, float act) {
        float sw = k * 0.05f * sin(t / 300.0) + act * k * 0.15f * sin(t / 220.0);
        float x = cx + sw;
        // bolhas
        for (int i = 0; i < 3; i++) {
            float u = ((t / 1500f) + i / 3f) % 1f;
            s.setColor(((int) (200 * (1 - u)) << 24) | 0xFFFFFF);
            s.setStrokeWidth(k * 0.025f);
            c.drawCircle(x - k * 0.65f - u * k * 0.1f, cy - k * 0.2f - u * k * 0.6f, k * (0.04f + 0.03f * i), s);
        }
        float wag = sin(t / (act > 0.05f ? 90.0 : 250.0)) * k * 0.1f;
        p.setColor(0xFFF2994A);
        path.reset();
        path.moveTo(x + k * 0.35f, cy);
        path.lineTo(x + k * 0.78f, cy - k * 0.32f + wag);
        path.lineTo(x + k * 0.70f, cy + wag * 0.3f);
        path.lineTo(x + k * 0.78f, cy + k * 0.32f + wag);
        path.close();
        c.drawPath(path, p);
        oval(c, x - k * 0.62f, cy - k * 0.36f, x + k * 0.48f, cy + k * 0.36f, 0xFFF7A35C);
        p.setColor(0xFFF2994A);
        path.reset();
        path.moveTo(x - k * 0.15f, cy - k * 0.33f);
        path.quadTo(x + k * 0.05f, cy - k * 0.58f, x + k * 0.28f, cy - k * 0.28f);
        path.close();
        c.drawPath(path, p);
        s.setColor(0xFFFFFFFF);
        s.setStrokeWidth(k * 0.05f);
        r.set(x - k * 0.10f, cy - k * 0.30f, x + k * 0.22f, cy + k * 0.30f);
        c.drawArc(r, 120, 120, false, s);
        dot(c, x - k * 0.36f, cy - k * 0.08f, k * 0.09f, 0xFFFFFFFF);
        eye(c, x - k * 0.37f, cy - k * 0.08f, k, t);
        smile(c, x - k * 0.5f, cy + k * 0.08f, k * 0.06f, k);
    }

    private void aviao(Canvas c, float cx, float cy, float k, long t, float act) {
        // aviaozinho (v0.10.0: a abelha virou a cena do Z no cantinho Sons). Parado plana; vivo, sobe e desce.
        float fy = cy + k * 0.05f * sin(t / 600.0) + act * k * 0.18f * sin(t / 260.0);
        float tilt = act * 8f * (float) Math.cos(t / 260.0);
        c.save();
        c.rotate(-tilt, cx, fy);
        // nuvenzinhas passando atras
        for (int i = 0; i < 2; i++) {
            float u = ((t / (act > 0.05f ? 1200f : 3000f)) + i / 2f) % 1f;
            float nx = cx + k * 0.9f - u * k * 1.8f, ny = fy + k * (i == 0 ? 0.45f : -0.5f);
            int al = (int) (200 * Math.sin(u * Math.PI));
            p.setColor((al << 24) | 0xFFFFFF);
            c.drawCircle(nx, ny, k * 0.1f, p);
            c.drawCircle(nx + k * 0.1f, ny - k * 0.04f, k * 0.12f, p);
            c.drawCircle(nx + k * 0.2f, ny, k * 0.09f, p);
        }
        // asa de tras
        p.setColor(0xFF5E9AC4);
        path.reset();
        path.moveTo(cx - k * 0.05f, fy - k * 0.05f);
        path.lineTo(cx + k * 0.25f, fy - k * 0.48f);
        path.lineTo(cx + k * 0.38f, fy - k * 0.48f);
        path.lineTo(cx + k * 0.22f, fy - k * 0.05f);
        path.close();
        c.drawPath(path, p);
        // cauda
        p.setColor(0xFFF06A6A);
        path.reset();
        path.moveTo(cx - k * 0.55f, fy - k * 0.05f);
        path.lineTo(cx - k * 0.78f, fy - k * 0.42f);
        path.lineTo(cx - k * 0.6f, fy - k * 0.42f);
        path.lineTo(cx - k * 0.38f, fy - k * 0.08f);
        path.close();
        c.drawPath(path, p);
        // corpo
        oval(c, cx - k * 0.8f, fy - k * 0.17f, cx + k * 0.75f, fy + k * 0.17f, 0xFFF2F4F7);
        p.setColor(0xFFF06A6A);
        r.set(cx - k * 0.7f, fy + k * 0.02f, cx + k * 0.62f, fy + k * 0.08f);
        c.drawRect(r, p);
        // bico (nariz) e cabine
        oval(c, cx + k * 0.48f, fy - k * 0.13f, cx + k * 0.8f, fy + k * 0.13f, 0xFFF06A6A);
        p.setColor(0xFF6FA9D8);
        r.set(cx + k * 0.42f, fy - k * 0.13f, cx + k * 0.6f, fy - k * 0.02f);
        c.drawRoundRect(r, k * 0.04f, k * 0.04f, p);
        // janelinhas
        for (int i = 0; i < 4; i++) dot(c, cx - k * 0.35f + i * k * 0.17f, fy - k * 0.06f, k * 0.04f, 0xFF6FA9D8);
        // asa da frente
        p.setColor(0xFF6FA9D8);
        path.reset();
        path.moveTo(cx - k * 0.12f, fy + k * 0.02f);
        path.lineTo(cx + k * 0.18f, fy + k * 0.5f);
        path.lineTo(cx + k * 0.32f, fy + k * 0.5f);
        path.lineTo(cx + k * 0.18f, fy + k * 0.02f);
        path.close();
        c.drawPath(path, p);
        // helice
        float sp = sin(t / (act > 0.05f ? 25.0 : 70.0));
        p.setColor(0xFF41414A);
        r.set(cx + k * 0.79f, fy - k * 0.24f * Math.abs(sp) - k * 0.02f, cx + k * 0.85f, fy + k * 0.24f * Math.abs(sp) + k * 0.02f);
        c.drawRoundRect(r, k * 0.03f, k * 0.03f, p);
        dot(c, cx + k * 0.81f, fy, k * 0.04f, 0xFFF2B33D);
        c.restore();
    }

    // ---------------------------------------------------------------- v0.10.1: alfabeto completo

    private SoundArt soundArt;

    private SoundArt sounds() { if (soundArt == null) soundArt = new SoundArt(); return soundArt; }

    private void stroke(int color, float w) { s.setColor(color); s.setStrokeWidth(w); }

    private void hipopotamo(Canvas c, float cx, float cy, float k, long t, float act) {
        float bob = act * k * 0.05f * sin(t / 180.0), y = cy + bob;
        int body = 0xFFA88AD8, dark = 0xFF8E70C2;
        // pernas
        p.setColor(dark);
        for (float lx : new float[]{-0.45f, -0.15f, 0.2f, 0.5f}) { r.set(cx + lx * k - k * 0.1f, y + k * 0.15f, cx + lx * k + k * 0.1f, y + k * 0.5f); c.drawRoundRect(r, k * 0.05f, k * 0.05f, p); }
        oval(c, cx - k * 0.65f, y - k * 0.3f, cx + k * 0.7f, y + k * 0.35f, body);
        // cabeca grande a esquerda, boca abre quando vivo
        float open = act > 0.05f ? Math.abs(sin(t / 220.0)) * k * 0.12f : 0f;
        oval(c, cx - k * 0.95f, y - k * 0.2f + open * 0.3f, cx - k * 0.25f, y + k * 0.28f + open, dark);
        oval(c, cx - k * 0.85f, y - k * 0.42f, cx - k * 0.3f, y + k * 0.15f, body);
        dot(c, cx - k * 0.78f, y - k * 0.03f, k * 0.035f, INK);
        dot(c, cx - k * 0.62f, y - k * 0.03f, k * 0.035f, INK);
        dot(c, cx - k * 0.62f, y - k * 0.3f, k * 0.09f, 0xFFFFFFFF);
        eye(c, cx - k * 0.62f, y - k * 0.3f, k, t);
        dot(c, cx - k * 0.42f, y - k * 0.47f, k * 0.07f, dark);
        dot(c, cx - k * 0.75f, y - k * 0.45f, k * 0.06f, dark);
        dot(c, cx - k * 0.45f, y - k * 0.08f, k * 0.06f, 0x55F08A7E);
        // rabinho
        stroke(dark, k * 0.04f);
        c.drawLine(cx + k * 0.68f, y - k * 0.05f, cx + k * 0.8f, y + k * 0.05f, s);
    }

    private void jacare(Canvas c, float cx, float cy, float k, long t, float act) {
        float open = act > 0.05f ? Math.abs(sin(t / 160.0)) * k * 0.16f : k * 0.02f;
        int g = 0xFF5FAE55, dg = 0xFF4A9A43;
        float y = cy + k * 0.1f;
        // rabo
        p.setColor(g);
        path.reset();
        path.moveTo(cx + k * 0.3f, y - k * 0.12f);
        path.quadTo(cx + k * 0.85f, y - k * 0.1f + sin(t / 400.0) * k * 0.05f, cx + k * 0.95f, y - k * 0.3f);
        path.quadTo(cx + k * 0.8f, y + k * 0.05f, cx + k * 0.3f, y + k * 0.12f);
        path.close();
        c.drawPath(path, p);
        // pernas
        p.setColor(dg);
        for (float lx : new float[]{-0.3f, 0.2f}) { r.set(cx + lx * k - k * 0.07f, y + k * 0.05f, cx + lx * k + k * 0.07f, y + k * 0.3f); c.drawRoundRect(r, k * 0.04f, k * 0.04f, p); }
        oval(c, cx - k * 0.5f, y - k * 0.2f, cx + k * 0.45f, y + k * 0.17f, g);
        // costas com pontinhos
        for (int i = 0; i < 5; i++) dot(c, cx - k * 0.35f + i * k * 0.17f, y - k * 0.18f, k * 0.04f, dg);
        // focinho: mandibula de baixo e de cima (abre)
        r.set(cx - k * 1.0f, y - k * 0.02f, cx - k * 0.35f, y + k * 0.12f);
        c.drawRoundRect(r, k * 0.06f, k * 0.06f, fill(dg));
        p.setColor(0xFFFFFFFF);
        for (int i = 0; i < 4; i++) {
            float tx = cx - k * 0.9f + i * k * 0.13f;
            path.reset();
            path.moveTo(tx, y - k * 0.02f - open * 0.1f);
            path.lineTo(tx + k * 0.05f, y - k * 0.08f - open * 0.6f);
            path.lineTo(tx + k * 0.1f, y - k * 0.02f - open * 0.1f);
            path.close();
            c.drawPath(path, p);
        }
        r.set(cx - k * 1.0f, y - k * 0.18f - open, cx - k * 0.3f, y - k * 0.02f - open);
        c.drawRoundRect(r, k * 0.08f, k * 0.08f, fill(g));
        dot(c, cx - k * 0.92f, y - k * 0.14f - open, k * 0.025f, INK);
        // olho em cima
        dot(c, cx - k * 0.42f, y - k * 0.24f - open * 0.5f, k * 0.1f, g);
        dot(c, cx - k * 0.42f, y - k * 0.26f - open * 0.5f, k * 0.065f, 0xFFFFFFFF);
        eye(c, cx - k * 0.43f, y - k * 0.26f - open * 0.5f, k * 0.7f, t);
    }

    private void kiwi(Canvas c, float cx, float cy, float k, long t, float act) {
        float rot = act * 10f * sin(t / 200.0);
        c.save();
        c.rotate(rot, cx, cy);
        // metade cortada (frente) + uma inteira atras
        oval(c, cx + k * 0.05f, cy - k * 0.55f, cx + k * 0.85f, cy + k * 0.05f, 0xFF9B7A4A);
        for (int i = 0; i < 10; i++) dot(c, cx + k * (0.2f + (i * 0.37f) % 0.55f), cy - k * (0.45f - (i * 0.23f) % 0.4f), k * 0.012f, 0xFF7A5C34);
        c.drawCircle(cx - k * 0.15f, cy + k * 0.1f, k * 0.55f, fill(0xFF8A6A3E));
        c.drawCircle(cx - k * 0.15f, cy + k * 0.1f, k * 0.5f, fill(0xFF8BC34A));
        c.drawCircle(cx - k * 0.15f, cy + k * 0.1f, k * 0.38f, fill(0xFFA5D66A));
        c.drawCircle(cx - k * 0.15f, cy + k * 0.1f, k * 0.14f, fill(0xFFF3F0C8));
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            dot(c, cx - k * 0.15f + (float) Math.cos(a) * k * 0.25f, cy + k * 0.1f + (float) Math.sin(a) * k * 0.25f, k * 0.025f, INK);
        }
        c.restore();
    }

    private void queijo(Canvas c, float cx, float cy, float k, long t, float act) {
        float y = cy + act * k * 0.04f * sin(t / 150.0);
        // fatia triangular
        path.reset();
        path.moveTo(cx - k * 0.75f, y + k * 0.35f);
        path.lineTo(cx + k * 0.75f, y + k * 0.35f);
        path.lineTo(cx + k * 0.75f, y - k * 0.05f);
        path.lineTo(cx - k * 0.75f, y + k * 0.05f);
        path.close();
        c.drawPath(path, fill(0xFFF2B33D));
        path.reset();
        path.moveTo(cx - k * 0.75f, y + k * 0.05f);
        path.lineTo(cx + k * 0.75f, y - k * 0.05f);
        path.lineTo(cx + k * 0.35f, y - k * 0.45f);
        path.close();
        c.drawPath(path, fill(0xFFFFD45C));
        for (float[] h : new float[][]{{-0.45f, 0.2f, 0.07f}, {0.05f, 0.25f, 0.09f}, {0.5f, 0.15f, 0.06f}, {0.3f, -0.12f, 0.05f}, {0.0f, -0.1f, 0.04f}})
            dot(c, cx + h[0] * k, y + h[1] * k, h[2] * k, 0xFFE0A030);
        if (act > 0.05f) { // rato de olho? so brilhinho
            Icons.star(c, cx + k * 0.55f, y - k * 0.45f, k * 0.1f * act, 0xFFFFFFFF);
        }
    }

    private void rato(Canvas c, float cx, float cy, float k, long t, float act) {
        float hop = act > 0.05f ? Math.abs(sin(t / 180.0)) * k * 0.08f : 0f, y = cy - hop;
        int gray = 0xFFB8BEC6, pink = 0xFFF2A7B5;
        // rabo
        stroke(pink, k * 0.04f);
        path.reset();
        path.moveTo(cx + k * 0.45f, y + k * 0.2f);
        path.cubicTo(cx + k * 0.9f, y + k * 0.3f, cx + k * 0.7f, y - k * 0.2f + sin(t / 300.0) * k * 0.08f, cx + k * 0.95f, y - k * 0.25f);
        c.drawPath(path, s);
        oval(c, cx - k * 0.45f, y - k * 0.2f, cx + k * 0.55f, y + k * 0.35f, gray);
        // cabeca + orelhas
        c.drawCircle(cx - k * 0.42f, y - k * 0.42f, k * 0.17f, fill(gray));
        c.drawCircle(cx - k * 0.42f, y - k * 0.42f, k * 0.1f, fill(pink));
        c.drawCircle(cx - k * 0.1f, y - k * 0.42f, k * 0.17f, fill(gray));
        c.drawCircle(cx - k * 0.1f, y - k * 0.42f, k * 0.1f, fill(pink));
        c.drawCircle(cx - k * 0.3f, y - k * 0.12f, k * 0.28f, fill(gray));
        path.reset();
        path.moveTo(cx - k * 0.5f, y - k * 0.2f);
        path.lineTo(cx - k * 0.75f, y);
        path.lineTo(cx - k * 0.42f, y + k * 0.08f);
        path.close();
        c.drawPath(path, fill(gray));
        dot(c, cx - k * 0.75f, y, k * 0.045f, pink);
        eye(c, cx - k * 0.38f, y - k * 0.16f, k, t);
        stroke(0xFF9AA0A8, k * 0.015f);
        c.drawLine(cx - k * 0.7f, y - k * 0.02f, cx - k * 0.9f, y - k * 0.08f, s);
        c.drawLine(cx - k * 0.7f, y + k * 0.02f, cx - k * 0.9f, y + k * 0.06f, s);
        // patinhas
        dot(c, cx - k * 0.2f, y + k * 0.35f, k * 0.06f, pink);
        dot(c, cx + k * 0.3f, y + k * 0.35f, k * 0.06f, pink);
    }

    private void tartaruga(Canvas c, float cx, float cy, float k, long t, float act) {
        float walk = act > 0.05f ? sin(t / 150.0) : 0f, x = cx + act * k * 0.1f * sin(t / 600.0);
        int skin = 0xFF9ACD6B, shell = 0xFF5FAE55, dshell = 0xFF4A9A43;
        float y = cy + k * 0.1f;
        // patas
        p.setColor(skin);
        for (int i = 0; i < 2; i++) {
            float lx = x + (i == 0 ? -0.35f : 0.3f) * k, sw = (i == 0 ? walk : -walk) * k * 0.05f;
            r.set(lx - k * 0.09f + sw, y + k * 0.05f, lx + k * 0.09f + sw, y + k * 0.3f);
            c.drawRoundRect(r, k * 0.06f, k * 0.06f, p);
        }
        // cabeca
        float hx = x - k * 0.72f + walk * k * 0.02f;
        c.drawCircle(hx, y - k * 0.08f, k * 0.17f, fill(skin));
        eye(c, hx - k * 0.05f, y - k * 0.12f, k, t);
        smile(c, hx - k * 0.06f, y - k * 0.02f, k * 0.06f, k);
        c.drawCircle(x + k * 0.62f, y + k * 0.05f, k * 0.06f, fill(skin));
        // casco
        r.set(x - k * 0.58f, y - k * 0.45f, x + k * 0.62f, y + k * 0.55f);
        c.drawArc(r, 180, 180, true, fill(shell));
        r.set(x - k * 0.6f, y - k * 0.02f, x + k * 0.64f, y + k * 0.1f);
        c.drawRoundRect(r, k * 0.05f, k * 0.05f, fill(dshell));
        for (float hx2 : new float[]{-0.3f, 0.02f, 0.34f}) {
            path.reset();
            float px = x + hx2 * k, py = y - k * 0.18f;
            for (int j = 0; j < 6; j++) {
                double a = Math.PI / 3 * j;
                float qx = px + (float) Math.cos(a) * k * 0.12f, qy = py + (float) Math.sin(a) * k * 0.1f;
                if (j == 0) path.moveTo(qx, qy); else path.lineTo(qx, qy);
            }
            path.close();
            c.drawPath(path, fill(dshell));
        }
    }

    private void waffle(Canvas c, float cx, float cy, float k, long t, float act) {
        float y = cy + act * k * 0.04f * sin(t / 140.0);
        r.set(cx - k * 0.62f, y - k * 0.5f, cx + k * 0.62f, y + k * 0.5f);
        c.drawRoundRect(r, k * 0.14f, k * 0.14f, fill(0xFFE3A653));
        r.set(cx - k * 0.55f, y - k * 0.43f, cx + k * 0.55f, y + k * 0.43f);
        c.drawRoundRect(r, k * 0.1f, k * 0.1f, fill(0xFFF0BE6E));
        p.setColor(0xFFD9954A);
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {
            float qx = cx - k * 0.44f + i * k * 0.25f, qy = y - k * 0.33f + j * k * 0.22f;
            r.set(qx, qy, qx + k * 0.16f, qy + k * 0.14f);
            c.drawRoundRect(r, k * 0.03f, k * 0.03f, p);
        }
        // manteiga + mel
        r.set(cx - k * 0.12f, y - k * 0.12f, cx + k * 0.12f, y + k * 0.06f);
        c.drawRoundRect(r, k * 0.03f, k * 0.03f, fill(0xFFFFF1A8));
        float drip = k * (0.15f + 0.1f * act);
        path.reset();
        path.moveTo(cx + k * 0.2f, y - k * 0.43f);
        path.quadTo(cx + k * 0.28f, y - k * 0.43f + drip, cx + k * 0.24f, y - k * 0.43f + drip * 1.6f);
        path.quadTo(cx + k * 0.2f, y - k * 0.43f + drip, cx + k * 0.12f, y - k * 0.43f);
        path.close();
        c.drawPath(path, fill(0xCCF2A65A));
    }

    private void xicara(Canvas c, float cx, float cy, float k, long t, float act) {
        // pires, xicara e vapor
        oval(c, cx - k * 0.72f, cy + k * 0.38f, cx + k * 0.72f, cy + k * 0.56f, 0xFFDCE3EA);
        stroke(0xFF5E9AC4, k * 0.09f);
        r.set(cx + k * 0.3f, cy - k * 0.18f, cx + k * 0.72f, cy + k * 0.22f);
        c.drawArc(r, -80, 160, false, s);
        path.reset();
        path.moveTo(cx - k * 0.5f, cy - k * 0.25f);
        path.lineTo(cx + k * 0.45f, cy - k * 0.25f);
        path.quadTo(cx + k * 0.42f, cy + k * 0.45f, cx - k * 0.02f, cy + k * 0.45f);
        path.quadTo(cx - k * 0.47f, cy + k * 0.45f, cx - k * 0.5f, cy - k * 0.25f);
        path.close();
        c.drawPath(path, fill(0xFF5E9AC4));
        oval(c, cx - k * 0.5f, cy - k * 0.32f, cx + k * 0.45f, cy - k * 0.18f, 0xFF7FB2D8);
        oval(c, cx - k * 0.44f, cy - k * 0.3f, cx + k * 0.39f, cy - k * 0.2f, 0xFFB9855A);
        Icons.draw(c, Icons.Kind.HEART, cx - k * 0.02f, cy + k * 0.1f, k * 0.25f, 0xFFFFFFFF, 0);
        for (int i = 0; i < 3; i++) {
            float u = ((t / (act > 0.05f ? 900f : 1800f)) + i / 3f) % 1f;
            int al = (int) (180 * (1 - u));
            float vx = cx - k * 0.2f + i * k * 0.18f;
            path.reset();
            path.moveTo(vx, cy - k * 0.35f - u * k * 0.2f);
            path.cubicTo(vx - k * 0.08f, cy - k * 0.45f - u * k * 0.25f, vx + k * 0.08f, cy - k * 0.55f - u * k * 0.25f, vx, cy - k * 0.65f - u * k * 0.25f);
            stroke((al << 24) | 0xBBBBBB, k * 0.04f);
            c.drawPath(path, s);
        }
    }

    private void yakisoba(Canvas c, float cx, float cy, float k, long t, float act) {
        // tigela de macarrao com hashi
        float lift = act > 0.05f ? Math.abs(sin(t / 300.0)) * k * 0.15f : 0f;
        stroke(0xFFF2D07A, k * 0.05f);
        for (int i = 0; i < 6; i++) {
            float sx = cx - k * 0.42f + i * k * 0.17f;
            path.reset();
            path.moveTo(sx, cy - k * 0.05f);
            path.quadTo(sx + k * 0.08f, cy - k * 0.2f, sx + k * 0.02f, cy - k * 0.3f + (i % 2) * k * 0.05f);
            c.drawPath(path, s);
        }
        // fio levantado pelo hashi
        path.reset();
        path.moveTo(cx + k * 0.1f, cy - k * 0.1f);
        path.cubicTo(cx + k * 0.05f, cy - k * 0.35f - lift, cx + k * 0.25f, cy - k * 0.4f - lift, cx + k * 0.2f, cy - k * 0.55f - lift);
        c.drawPath(path, s);
        dot(c, cx - k * 0.25f, cy - k * 0.2f, k * 0.06f, 0xFF7DBF77);
        dot(c, cx + k * 0.3f, cy - k * 0.18f, k * 0.05f, 0xFFF06A6A);
        dot(c, cx, cy - k * 0.25f, k * 0.05f, 0xFFF2A65A);
        // hashis
        stroke(0xFFC98E5A, k * 0.05f);
        c.drawLine(cx + k * 0.15f, cy - k * 0.5f - lift, cx + k * 0.75f, cy - k * 0.85f - lift, s);
        c.drawLine(cx + k * 0.25f, cy - k * 0.55f - lift, cx + k * 0.82f, cy - k * 0.75f - lift, s);
        // tigela
        r.set(cx - k * 0.65f, cy - k * 0.45f, cx + k * 0.65f, cy + k * 0.55f);
        c.drawArc(r, 0, 180, true, fill(0xFFE0565B));
        r.set(cx - k * 0.65f, cy - k * 0.1f, cx + k * 0.65f, cy + k * 0.02f);
        c.drawRoundRect(r, k * 0.05f, k * 0.05f, fill(0xFFC94A4F));
        for (int i = 0; i < 3; i++) dot(c, cx - k * 0.3f + i * k * 0.3f, cy + k * 0.25f, k * 0.05f, 0xFFFFFFFF);
    }

    private void zebra(Canvas c, float cx, float cy, float k, long t, float act) {
        float bob = act > 0.05f ? Math.abs(sin(t / 200.0)) * k * 0.05f : 0f, y = cy - bob;
        int w = 0xFFFFFFFF, edge = 0xFF9AA0A8;
        for (float lx : new float[]{-0.35f, -0.12f, 0.2f, 0.42f}) { // pernas listradas com contorno (branco some no fundo claro)
            r.set(cx + lx * k - k * 0.07f, y + k * 0.1f, cx + lx * k + k * 0.07f, y + k * 0.55f);
            c.drawRect(r, fill(w));
            stroke(edge, k * 0.02f);
            c.drawRect(r, s);
            p.setColor(INK);
            r.set(cx + lx * k - k * 0.07f, y + k * 0.25f, cx + lx * k + k * 0.07f, y + k * 0.31f);
            c.drawRect(r, p);
            r.set(cx + lx * k - k * 0.07f, y + k * 0.47f, cx + lx * k + k * 0.07f, y + k * 0.55f);
            c.drawRect(r, p);
        }
        oval(c, cx - k * 0.5f, y - k * 0.25f, cx + k * 0.55f, y + k * 0.25f, w);
        stroke(edge, k * 0.02f);
        r.set(cx - k * 0.5f, y - k * 0.25f, cx + k * 0.55f, y + k * 0.25f);
        c.drawOval(r, s);
        // listras do corpo
        stroke(INK, k * 0.06f);
        for (int i = 0; i < 4; i++) {
            float lx = cx - k * 0.25f + i * k * 0.2f;
            c.drawLine(lx, y - k * 0.22f, lx + k * 0.06f, y + k * 0.05f, s);
        }
        // pescoco e cabeca
        path.reset();
        path.moveTo(cx - k * 0.35f, y - k * 0.1f);
        path.lineTo(cx - k * 0.55f, y - k * 0.6f);
        path.lineTo(cx - k * 0.35f, y - k * 0.65f);
        path.lineTo(cx - k * 0.15f, y - k * 0.15f);
        path.close();
        c.drawPath(path, fill(w));
        stroke(INK, k * 0.05f);
        c.drawLine(cx - k * 0.42f, y - k * 0.35f, cx - k * 0.25f, y - k * 0.4f, s);
        c.drawLine(cx - k * 0.48f, y - k * 0.5f, cx - k * 0.33f, y - k * 0.55f, s);
        oval(c, cx - k * 0.85f, y - k * 0.72f, cx - k * 0.38f, y - k * 0.5f, w);
        stroke(edge, k * 0.02f);
        r.set(cx - k * 0.85f, y - k * 0.72f, cx - k * 0.38f, y - k * 0.5f);
        c.drawOval(r, s);
        oval(c, cx - k * 0.88f, y - k * 0.66f, cx - k * 0.7f, y - k * 0.5f, 0xFF41414A);
        eye(c, cx - k * 0.52f, y - k * 0.64f, k, t);
        // crina
        for (int i = 0; i < 4; i++) dot(c, cx - k * (0.36f - i * 0.03f), y - k * (0.66f - i * 0.12f), k * 0.05f, INK);
        // rabo
        stroke(INK, k * 0.03f);
        c.drawLine(cx + k * 0.53f, y - k * 0.05f, cx + k * 0.65f + sin(t / 250.0) * k * 0.05f, y + k * 0.25f, s);
    }

    private void guardachuva(Canvas c, float cx, float cy, float k, long t, float act) {
        // chuvinha
        for (int i = 0; i < 6; i++) {
            float u = ((t / 700f) + i / 6f) % 1f, dx = cx - k * 0.8f + i * k * 0.32f;
            if (Math.abs(dx - cx) < k * 0.6f && u > 0.3f) continue; // o guarda-chuva protege
            stroke(0x886FA9D8, k * 0.03f);
            c.drawLine(dx, cy - k * 0.9f + u * k * 1.4f, dx - k * 0.03f, cy - k * 0.8f + u * k * 1.4f, s);
        }
        float tilt = act * 10f * sin(t / 250.0);
        c.save();
        c.rotate(tilt, cx, cy + k * 0.5f);
        stroke(0xFF41414A, k * 0.05f);
        c.drawLine(cx, cy - k * 0.4f, cx, cy + k * 0.45f, s);
        r.set(cx, cy + k * 0.33f, cx + k * 0.2f, cy + k * 0.55f);
        c.drawArc(r, 0, 180, false, s);
        int[] cols = {0xFFF06A6A, 0xFFF2B33D, 0xFF6FA9D8, 0xFF7DBF77};
        for (int i = 0; i < 4; i++) {
            r.set(cx - k * 0.75f, cy - k * 0.75f, cx + k * 0.75f, cy + k * 0.15f);
            c.drawArc(r, 180 + i * 45, 45, true, fill(cols[i]));
        }
        for (int i = 0; i < 4; i++) { // borda ondulada
            r.set(cx - k * 0.75f + i * k * 0.375f, cy - k * 0.37f, cx - k * 0.375f + i * k * 0.375f, cy - k * 0.23f);
            c.drawArc(r, 0, 180, true, fill(0xFFFFFBF5));
        }
        c.restore();
    }

    private void limao(Canvas c, float cx, float cy, float k, long t, float act) {
        float sq = act > 0.05f ? 1f + 0.05f * sin(t / 120.0) : 1f;
        oval(c, cx - k * 0.6f * sq, cy - k * 0.42f / sq, cx + k * 0.6f * sq, cy + k * 0.42f / sq, 0xFFF2D35C);
        dot(c, cx - k * 0.6f * sq, cy, k * 0.08f, 0xFFF2D35C);
        dot(c, cx + k * 0.6f * sq, cy, k * 0.08f, 0xFFF2D35C);
        oval(c, cx - k * 0.35f, cy - k * 0.3f, cx - k * 0.05f, cy - k * 0.12f, 0x66FFFFFF);
        // folhinha
        p.setColor(0xFF7DBF77);
        path.reset();
        path.moveTo(cx + k * 0.1f, cy - k * 0.4f);
        path.quadTo(cx + k * 0.35f, cy - k * 0.75f, cx + k * 0.55f, cy - k * 0.55f);
        path.quadTo(cx + k * 0.3f, cy - k * 0.35f, cx + k * 0.1f, cy - k * 0.4f);
        c.drawPath(path, p);
        // rostinho
        eye(c, cx - k * 0.18f, cy - k * 0.02f, k, t);
        eye(c, cx + k * 0.18f, cy - k * 0.02f, k, t);
        if (act > 0.05f) { // azedo!
            stroke(INK, k * 0.035f);
            path.reset();
            path.moveTo(cx - k * 0.12f, cy + k * 0.18f);
            path.quadTo(cx - k * 0.06f, cy + k * 0.12f, cx, cy + k * 0.18f);
            path.quadTo(cx + k * 0.06f, cy + k * 0.24f, cx + k * 0.12f, cy + k * 0.18f);
            c.drawPath(path, s);
        } else smile(c, cx, cy + k * 0.06f, k * 0.12f, k);
    }

    private void ninho(Canvas c, float cx, float cy, float k, long t, float act) {
        // tres ovinhos; um mexe e abre quando vivo
        float wob = act > 0.05f ? sin(t / 90.0) * 10f * act : sin(t / 900.0) * 2f;
        for (int i = 0; i < 3; i++) {
            float ex = cx - k * 0.32f + i * k * 0.32f, ey = cy - k * 0.05f - (i == 1 ? k * 0.06f : 0f);
            c.save();
            if (i == 1) c.rotate(wob, ex, ey + k * 0.2f);
            oval(c, ex - k * 0.17f, ey - k * 0.22f, ex + k * 0.17f, ey + k * 0.2f, i == 1 ? 0xFFBFE3F2 : 0xFFF7F1E3);
            dot(c, ex - k * 0.05f, ey - k * 0.05f, k * 0.025f, 0x55000000);
            dot(c, ex + k * 0.06f, ey + k * 0.05f, k * 0.02f, 0x55000000);
            c.restore();
        }
        // ninho (palhinhas)
        r.set(cx - k * 0.8f, cy - k * 0.05f, cx + k * 0.8f, cy + k * 0.45f);
        c.drawArc(r, 0, 180, true, fill(0xFFB98A55));
        stroke(0xFF9B6B47, k * 0.03f);
        for (int i = 0; i < 7; i++) {
            float sx = cx - k * 0.7f + i * k * 0.22f;
            c.drawLine(sx, cy + k * 0.15f, sx + k * 0.2f, cy + k * 0.28f, s);
            c.drawLine(sx + k * 0.05f, cy + k * 0.32f, sx + k * 0.22f, cy + k * 0.18f, s);
        }
        r.set(cx - k * 0.85f, cy + k * 0.08f, cx + k * 0.85f, cy + k * 0.22f);
        c.drawRoundRect(r, k * 0.07f, k * 0.07f, fill(0xFFA87A48));
    }

    private void van(Canvas c, float cx, float cy, float k, long t, float act) {
        float bounce = act > 0.05f ? Math.abs(sin(t / 120.0)) * k * 0.03f : 0f, y = cy - bounce;
        r.set(cx - k * 0.8f, y - k * 0.45f, cx + k * 0.75f, y + k * 0.25f);
        c.drawRoundRect(r, k * 0.15f, k * 0.15f, fill(0xFF3FB3A8));
        r.set(cx - k * 0.8f, y - k * 0.02f, cx + k * 0.75f, y + k * 0.06f);
        c.drawRect(r, fill(0xFFFFFFFF));
        for (int i = 0; i < 3; i++) {
            r.set(cx - k * 0.68f + i * k * 0.36f, y - k * 0.35f, cx - k * 0.4f + i * k * 0.36f, y - k * 0.1f);
            c.drawRoundRect(r, k * 0.05f, k * 0.05f, fill(0xFFCFE7F7));
        }
        r.set(cx + k * 0.42f, y - k * 0.35f, cx + k * 0.7f, y - k * 0.1f);
        c.drawRoundRect(r, k * 0.06f, k * 0.06f, fill(0xFFCFE7F7));
        dot(c, cx + k * 0.7f, y + k * 0.12f, k * 0.05f, 0xFFFFE08A);
        for (float wx : new float[]{cx - k * 0.45f, cx + k * 0.42f}) {
            c.drawCircle(wx, cy + k * 0.27f, k * 0.15f, fill(INK));
            c.drawCircle(wx, cy + k * 0.27f, k * 0.07f, fill(0xFFBFC3C9));
        }
        if (act > 0.05f) {
            for (int i = 0; i < 3; i++) {
                float u = ((t / 600f) + i / 3f) % 1f;
                dot(c, cx - k * 0.9f - u * k * 0.3f, cy + k * 0.15f - u * k * 0.1f, k * (0.04f + u * 0.05f), (((int) (150 * (1 - u))) << 24) | 0xCCCCCC);
            }
        }
    }

    private void aguaviva(Canvas c, float cx, float cy, float k, long t, float act) {
        float pulse = sin(t / (act > 0.05f ? 180.0 : 500.0)), y = cy - k * 0.1f - pulse * k * 0.05f;
        // tentaculos ondulando
        stroke(0xFFC9B3EC, k * 0.05f);
        for (int i = 0; i < 5; i++) {
            float tx = cx - k * 0.36f + i * k * 0.18f;
            path.reset();
            path.moveTo(tx, y + k * 0.05f);
            for (int j = 1; j <= 4; j++)
                path.lineTo(tx + sin(t / 250.0 + i + j) * k * 0.06f, y + k * 0.05f + j * k * 0.15f);
            c.drawPath(path, s);
        }
        // chapeu
        r.set(cx - k * 0.5f * (1f + pulse * 0.05f), y - k * 0.5f, cx + k * 0.5f * (1f + pulse * 0.05f), y + k * 0.35f);
        c.drawArc(r, 180, 180, true, fill(0xFFA88AD8));
        r.set(cx - k * 0.5f, y - k * 0.03f, cx + k * 0.5f, y + k * 0.08f);
        c.drawRoundRect(r, k * 0.05f, k * 0.05f, fill(0xFF9575CC));
        oval(c, cx - k * 0.3f, y - k * 0.4f, cx - k * 0.1f, y - k * 0.28f, 0x66FFFFFF);
        eye(c, cx - k * 0.15f, y - k * 0.15f, k, t);
        eye(c, cx + k * 0.15f, y - k * 0.15f, k, t);
        smile(c, cx, y - k * 0.08f, k * 0.08f, k);
    }

    private void rainha(Canvas c, float cx, float cy, float k, long t, float act) {
        float R = k * 0.45f, y = cy + k * 0.15f;
        // cabelo
        oval(c, cx - R * 1.2f, y - R * 1.05f, cx + R * 1.2f, y + R * 1.3f, 0xFF8A5A3C);
        c.drawCircle(cx, y, R, fill(0xFFF6C99A));
        eye(c, cx - R * 0.35f, y - R * 0.05f, k, t);
        eye(c, cx + R * 0.35f, y - R * 0.05f, k, t);
        smile(c, cx, y + R * 0.25f, R * 0.25f, k);
        dot(c, cx - R * 0.6f, y + R * 0.25f, R * 0.13f, 0x55F08A7E);
        dot(c, cx + R * 0.6f, y + R * 0.25f, R * 0.13f, 0x55F08A7E);
        // coroa (brilha quando viva)
        float cy0 = y - R * 0.85f;
        path.reset();
        path.moveTo(cx - R * 0.8f, cy0);
        path.lineTo(cx - R * 0.85f, cy0 - R * 0.6f);
        path.lineTo(cx - R * 0.42f, cy0 - R * 0.3f);
        path.lineTo(cx, cy0 - R * 0.75f);
        path.lineTo(cx + R * 0.42f, cy0 - R * 0.3f);
        path.lineTo(cx + R * 0.85f, cy0 - R * 0.6f);
        path.lineTo(cx + R * 0.8f, cy0);
        path.close();
        c.drawPath(path, fill(0xFFF2B33D));
        dot(c, cx, cy0 - R * 0.2f, R * 0.12f, 0xFFE0565B);
        dot(c, cx - R * 0.5f, cy0 - R * 0.12f, R * 0.08f, 0xFF6FA9D8);
        dot(c, cx + R * 0.5f, cy0 - R * 0.12f, R * 0.08f, 0xFF7DBF77);
        if (act > 0.05f) for (int i = 0; i < 3; i++)
            Icons.star(c, cx + (i - 1) * R * 0.9f, cy0 - R * (0.95f + 0.2f * sin(t / 200.0 + i)), R * 0.15f * act, 0xFFF2B33D);
    }

    private void arcoiris(Canvas c, float cx, float cy, float k, long t, float act) {
        int[] cols = {0xFFF06A6A, 0xFFF2A65A, 0xFFF2D35C, 0xFF7DBF77, 0xFF6FA9D8, 0xFFA88AD8};
        float grow = act > 0.05f ? 0.9f + 0.1f * Math.abs(sin(t / 300.0)) : 1f;
        for (int i = 0; i < cols.length; i++) {
            float rr = k * (0.85f - i * 0.1f) * grow;
            r.set(cx - rr, cy + k * 0.3f - rr, cx + rr, cy + k * 0.3f + rr);
            stroke(cols[i], k * 0.1f);
            c.drawArc(r, 180, 180, false, s);
        }
        for (int d = -1; d <= 1; d += 2) { // nuvens nas pontas
            float nx = cx + d * k * 0.6f, ny = cy + k * 0.32f;
            dot(c, nx - k * 0.15f, ny, k * 0.13f, 0xFFFFFFFF);
            dot(c, nx + k * 0.05f, ny - k * 0.06f, k * 0.16f, 0xFFFFFFFF);
            dot(c, nx + k * 0.22f, ny, k * 0.12f, 0xFFFFFFFF);
        }
    }

    private void xilofone(Canvas c, float cx, float cy, float k, long t, float act) {
        int[] cols = {0xFFF06A6A, 0xFFF2A65A, 0xFFF2D35C, 0xFF7DBF77, 0xFF6FA9D8, 0xFFA88AD8};
        int hit = act > 0.05f ? (int) ((t / 220) % cols.length) : -1;
        r.set(cx - k * 0.8f, cy - k * 0.2f, cx + k * 0.8f, cy - k * 0.12f);
        c.drawRoundRect(r, k * 0.03f, k * 0.03f, fill(0xFFC98E5A));
        r.set(cx - k * 0.8f, cy + k * 0.3f, cx + k * 0.8f, cy + k * 0.38f);
        c.drawRoundRect(r, k * 0.03f, k * 0.03f, fill(0xFFC98E5A));
        for (int i = 0; i < cols.length; i++) {
            float bx = cx - k * 0.65f + i * k * 0.26f, h = k * (0.55f - i * 0.05f), dy = i == hit ? k * 0.03f : 0f;
            r.set(bx - k * 0.1f, cy + k * 0.08f - h / 2f + dy, bx + k * 0.1f, cy + k * 0.08f + h / 2f + dy);
            c.drawRoundRect(r, k * 0.04f, k * 0.04f, fill(cols[i]));
            dot(c, bx, cy - k * 0.16f + (i == hit ? k * 0.03f : 0), k * 0.02f, 0xFFFFFFFF);
        }
        // baqueta
        float bx = hit >= 0 ? cx - k * 0.65f + hit * k * 0.26f : cx + k * 0.3f;
        float by = cy - k * 0.15f - (hit >= 0 ? Math.abs(sin(t / 70.0)) * k * 0.08f : k * 0.15f);
        stroke(0xFF8A5A3C, k * 0.035f);
        c.drawLine(bx, by, bx + k * 0.45f, by - k * 0.45f, s);
        dot(c, bx, by, k * 0.07f, 0xFFF06A6A);
    }

    private void ioio(Canvas c, float cx, float cy, float k, long t, float act) {
        // dedo em cima, o ioio sobe e desce
        float u = act > 0.05f ? Math.abs(sin(t / 350.0)) : 0.85f + 0.05f * sin(t / 600.0);
        float top = cy - k * 0.7f, y = top + k * (0.2f + 1.0f * u);
        stroke(0xFF8A8A94, k * 0.02f);
        c.drawLine(cx, top, cx, y, s);
        r.set(cx - k * 0.08f, top - k * 0.14f, cx + k * 0.08f, top + k * 0.02f);
        c.drawRoundRect(r, k * 0.06f, k * 0.06f, fill(0xFFF6C99A));
        float spin = (t / 3f) % 360;
        c.drawCircle(cx, y, k * 0.3f, fill(0xFFE0565B));
        c.drawCircle(cx, y, k * 0.2f, fill(0xFFF06A6A));
        stroke(0x88FFFFFF, k * 0.03f);
        r.set(cx - k * 0.24f, y - k * 0.24f, cx + k * 0.24f, y + k * 0.24f);
        c.drawArc(r, spin, 80, false, s);
        c.drawArc(r, spin + 180, 80, false, s);
        dot(c, cx, y, k * 0.05f, 0xFFFFFFFF);
    }
}
