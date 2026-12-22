package br.aninhaos.app.games;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import br.aninhaos.app.core.Icons;

/**
 * Cenas do cantinho "Sons" do jogo Letras (v0.10.0): uma cena por som de letra (a abelha do Z, o ventilador do V,
 * o espirro do A...). Mesmas regras de {@link LetterArt}: pixels a partir do centro (cx, cy) e da metade do
 * tamanho (k), sem canvas.scale nem clipPath; `t` = relogio (ms), `act` = 0..1, quanto a cena esta "tocando"
 * (1 logo depois de ouvir o som, vai a 0 em uns 3 s). Parada, cada cena se mexe de leve.
 */
public final class SoundArt {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path path = new Path();
    private final LetterArt letters = new LetterArt();
    private final Faces faces = new Faces();
    private static final int INK = 0xFF41414A, YELLOW = 0xFFFFD45C, YELLOW_EDGE = 0xFFF2B84B, TONGUE = 0xFFF08A7E,
            BLUSH = 0x55F08A7E;

    public SoundArt() {
        s.setStyle(Paint.Style.STROKE);
        s.setStrokeCap(Paint.Cap.ROUND);
        s.setStrokeJoin(Paint.Join.ROUND);
    }

    private static float sin(double a) { return (float) Math.sin(a); }

    private static float cos(double a) { return (float) Math.cos(a); }

    private Paint fill(int color) { p.setColor(color); return p; }

    private Paint line(int color, float w) { s.setColor(color); s.setStrokeWidth(w); return s; }

    private void oval(Canvas c, float x0, float y0, float x1, float y1, int color) {
        r.set(x0, y0, x1, y1);
        c.drawOval(r, fill(color));
    }

    public void draw(Canvas c, int scene, float cx, float cy, float k, long t, float act) {
        switch (scene) {
            case LetterLogic.SC_ESPIRRO: espirro(c, cx, cy, k, t, act); break;
            case LetterLogic.SC_ECA: eca(c, cx, cy, k, t, act); break;
            case LetterLogic.SC_FREADA: freada(c, cx, cy, k, t, act); break;
            case LetterLogic.SC_SURPRESA: surpresa(c, cx, cy, k, t, act); break;
            case LetterLogic.SC_CORUJA: coruja(c, cx, cy, k, t, act); break;
            case LetterLogic.SC_COBRA: cobra(c, cx, cy, k, t, act); break;
            case LetterLogic.SC_VENTILADOR: ventilador(c, cx, cy, k, t, act); break;
            case LetterLogic.SC_ABELHA: letters.draw(c, LetterLogic.ABELHA, cx, cy, k, t, Math.max(0.35f, act)); break;
            case LetterLogic.SC_VELA: vela(c, cx, cy, k, t, act); break;
            case LetterLogic.SC_GOSTOSO: gostoso(c, cx, cy, k, t, act); break;
            case LetterLogic.SC_SILENCIO: silencio(c, cx, cy, k, t, act); break;
            case LetterLogic.SC_CANTAR: cantar(c, cx, cy, k, t, act); break;
            case LetterLogic.SC_NAO: nao(c, cx, cy, k, t, act); break;
            case LetterLogic.SC_BALAO: balao(c, cx, cy, k, t, act); break;
            case LetterLogic.SC_PIPOCA: pipoca(c, cx, cy, k, t, act); break;
            case LetterLogic.SC_TAMBOR: tambor(c, cx, cy, k, t, act); break;
            case LetterLogic.SC_RELOGIO: relogio(c, cx, cy, k, t, act); break;
            case LetterLogic.SC_GALINHA: galinha(c, cx, cy, k, t, act); break;
            case LetterLogic.SC_PEIXE: peixe(c, cx, cy, k, t, act); break;
            default: break;
        }
    }

    // ---------------------------------------------------------------- rostinho (A, E, O, M, L, N, X)

    private void head(Canvas c, float x, float y, float R) {
        c.drawCircle(x, y, R, fill(YELLOW_EDGE));
        c.drawCircle(x, y - R * 0.04f, R * 0.95f, fill(YELLOW));
    }

    private void eye(Canvas c, float x, float y, float R, long t) {
        if ((t % 3300) < 130) {
            c.drawLine(x - R * 0.1f, y, x + R * 0.1f, y, line(INK, R * 0.07f));
            return;
        }
        c.drawCircle(x, y, R * 0.11f, fill(INK));
        c.drawCircle(x + R * 0.035f, y - R * 0.04f, R * 0.035f, fill(0xFFFFFFFF));
    }

    private void happyEye(Canvas c, float x, float y, float R) {
        r.set(x - R * 0.12f, y - R * 0.08f, x + R * 0.12f, y + R * 0.12f);
        c.drawArc(r, 200, 140, false, line(INK, R * 0.07f));
    }

    /** Olho apertado: ">" ou "<". */
    private void squeeze(Canvas c, float x, float y, float R, boolean left) {
        float d = left ? 1 : -1;
        path.reset();
        path.moveTo(x - d * R * 0.11f, y - R * 0.1f);
        path.lineTo(x + d * R * 0.08f, y);
        path.lineTo(x - d * R * 0.11f, y + R * 0.1f);
        c.drawPath(path, line(INK, R * 0.07f));
    }

    private void cheeks(Canvas c, float x, float y, float R) {
        c.drawCircle(x - R * 0.58f, y + R * 0.2f, R * 0.13f, fill(BLUSH));
        c.drawCircle(x + R * 0.58f, y + R * 0.2f, R * 0.13f, fill(BLUSH));
    }

    private void espirro(Canvas c, float cx, float cy, float k, long t, float act) {
        // "Aaaa..." (cabeca vai para tras, boca abrindo) e "...tchim!" (vai para frente, gotinhas)
        float ph = act > 0 ? 1f - act : 1f;                 // 0 = comeco do espirro
        float back = act > 0 ? (ph < 0.35f ? ph / 0.35f : Math.max(0f, 1f - (ph - 0.35f) / 0.12f)) : 0f;
        float fwd = act > 0 && ph >= 0.35f ? Math.max(0f, 1f - (ph - 0.47f) / 0.4f) * Math.min(1f, (ph - 0.35f) / 0.1f) : 0f;
        float R = k * 0.62f, x = cx - fwd * k * 0.12f + back * k * 0.05f, y = cy - back * k * 0.08f + fwd * k * 0.06f;
        c.save();
        c.rotate(back * 12f - fwd * 14f, x, y + R);
        head(c, x, y, R);
        float ex = R * 0.34f, ey = y - R * 0.18f;
        if (fwd > 0.05f || back > 0.6f) {
            squeeze(c, x - ex, ey, R, true);
            squeeze(c, x + ex, ey, R, false);
        } else {
            eye(c, x - ex, ey, R, t);
            eye(c, x + ex, ey, R, t);
        }
        // nariz vermelhinho
        c.drawCircle(x, y + R * 0.06f, R * 0.11f, fill(0xFFF08A7E));
        float mo = 0.08f + back * 0.18f + fwd * 0.1f;
        oval(c, x - R * 0.17f, y + R * 0.3f, x + R * 0.17f, y + R * (0.3f + mo * 1.6f), INK);
        cheeks(c, x, y, R);
        c.restore();
        if (fwd > 0.02f) { // gotinhas para a frente
            for (int i = 0; i < 7; i++) {
                float a = (float) (Math.PI * (0.85f + i * 0.05f)), d = k * (0.55f + (1f - fwd) * 0.9f + (i % 3) * 0.07f);
                int al = (int) (200 * fwd);
                c.drawCircle(x + cos(a) * d * 1.1f, y + R * 0.4f + sin(a) * d * 0.5f, k * 0.035f, fill((al << 24) | 0x8CC8F0));
            }
        }
    }

    private void eca(Canvas c, float cx, float cy, float k, long t, float act) {
        float R = k * 0.62f, sh = act * k * 0.04f * sin(t / 40.0);
        float x = cx + sh, y = cy;
        head(c, x, y, R);
        float ex = R * 0.34f, ey = y - R * 0.18f;
        squeeze(c, x - ex, ey, R, true);
        squeeze(c, x + ex, ey, R, false);
        // boca torta + lingua para fora
        path.reset();
        path.moveTo(x - R * 0.35f, y + R * 0.35f);
        path.quadTo(x - R * 0.12f, y + R * 0.25f, x, y + R * 0.35f);
        path.quadTo(x + R * 0.12f, y + R * 0.45f, x + R * 0.35f, y + R * 0.33f);
        c.drawPath(path, line(INK, R * 0.07f));
        float tl = R * (0.18f + 0.1f * act + 0.03f * sin(t / 300.0));
        r.set(x - R * 0.13f, y + R * 0.3f, x + R * 0.13f, y + R * 0.36f + tl);
        c.drawRoundRect(r, R * 0.13f, R * 0.13f, fill(TONGUE));
        c.drawLine(x, y + R * 0.38f, x, y + R * 0.3f + tl * 0.8f, line(0xFFD9667A, R * 0.03f));
        // fumacinha verde de "cheiro ruim" subindo
        for (int i = 0; i < 3; i++) {
            float u = ((t / 1600f) + i / 3f) % 1f, bx = x + R * (1.05f + 0.15f * i), by = y + R * 0.6f - u * R * 1.6f;
            int al = (int) (170 * (1 - u) * (0.4f + 0.6f * Math.max(act, 0.3f)));
            path.reset();
            path.moveTo(bx, by);
            path.cubicTo(bx - R * 0.15f, by - R * 0.12f, bx + R * 0.15f, by - R * 0.24f, bx, by - R * 0.36f);
            c.drawPath(path, line((al << 24) | 0x7DBF77, R * 0.07f));
        }
    }

    private void surpresa(Canvas c, float cx, float cy, float k, long t, float act) {
        float R = k * 0.62f, jump = act * k * 0.1f * Math.abs(sin(t / 160.0));
        float x = cx, y = cy - jump;
        head(c, x, y, R);
        float ex = R * 0.34f, ey = y - R * 0.2f, big = 1f + act * 0.35f;
        c.drawCircle(x - ex, ey, R * 0.15f * big, fill(0xFFFFFFFF));
        c.drawCircle(x + ex, ey, R * 0.15f * big, fill(0xFFFFFFFF));
        eye(c, x - ex, ey, R, t);
        eye(c, x + ex, ey, R, t);
        // sobrancelhas la em cima
        float bh = R * (0.45f + 0.08f * act);
        r.set(x - ex - R * 0.15f, ey - bh, x - ex + R * 0.15f, ey - bh + R * 0.2f);
        c.drawArc(r, 200, 140, false, line(INK, R * 0.06f));
        r.set(x + ex - R * 0.15f, ey - bh, x + ex + R * 0.15f, ey - bh + R * 0.2f);
        c.drawArc(r, 200, 140, false, s);
        // boca "O"
        float mr = R * (0.15f + 0.08f * act);
        oval(c, x - mr * 0.85f, y + R * 0.38f - mr, x + mr * 0.85f, y + R * 0.38f + mr, INK);
        // brilhinhos
        if (act > 0.05f) {
            for (int i = 0; i < 4; i++) {
                double a = i * Math.PI / 2 + t / 900.0;
                Icons.star(c, x + cos(a) * R * 1.3f, y + sin(a) * R * 1.2f, R * 0.14f * act, 0xFFF2B33D);
            }
        }
    }

    private void gostoso(Canvas c, float cx, float cy, float k, long t, float act) {
        float R = k * 0.62f, x = cx, y = cy + act * k * 0.03f * sin(t / 120.0);
        head(c, x, y, R);
        float ex = R * 0.34f, ey = y - R * 0.18f;
        happyEye(c, x - ex, ey, R);
        happyEye(c, x + ex, ey, R);
        // boca fechada sorrindo ("mmm") + lingua lambendo o canto
        r.set(x - R * 0.3f, y + R * 0.05f, x + R * 0.3f, y + R * 0.45f);
        c.drawArc(r, 20, 140, false, line(INK, R * 0.07f));
        float lick = act > 0.05f ? 0.5f + 0.5f * sin(t / 140.0) : 0.3f;
        c.drawCircle(x + R * (0.22f + 0.06f * lick), y + R * (0.42f - 0.04f * lick), R * 0.09f, fill(TONGUE));
        cheeks(c, x, y, R);
        // maca com uma mordida, na mao (a esquerda) + coracoes quando gosta
        float ax = x - R * 1.05f, ay = y + R * 0.75f;
        c.drawCircle(ax - R * 0.13f, ay, R * 0.26f, fill(0xFFE0565B));
        c.drawCircle(ax + R * 0.13f, ay, R * 0.26f, fill(0xFFE0565B));
        c.drawCircle(ax + R * 0.36f, ay - R * 0.1f, R * 0.12f, fill(0xFFFFFBF5));
        c.drawLine(ax, ay - R * 0.24f, ax + R * 0.05f, ay - R * 0.4f, line(0xFF8A5A3C, R * 0.05f));
        if (act > 0.05f) {
            for (int i = 0; i < 3; i++) {
                float u = ((t / 1200f) + i / 3f) % 1f;
                Icons.draw(c, Icons.Kind.HEART, x + R * (0.9f + 0.2f * i), y - R * 0.4f - u * R * 0.9f, R * 0.28f,
                        (((int) (230 * (1 - u) * act)) << 24) | 0xE4566A, 0);
            }
        }
    }

    private void note(Canvas c, float x, float y, float h, int color) {
        r.set(x - h * 0.28f, y - h * 0.18f, x + h * 0.22f, y + h * 0.18f);
        c.drawOval(r, fill(color));
        c.drawLine(x + h * 0.18f, y, x + h * 0.18f, y - h, line(color, h * 0.1f));
        c.drawLine(x + h * 0.18f, y - h, x + h * 0.48f, y - h * 0.72f, s);
    }

    private void cantar(Canvas c, float cx, float cy, float k, long t, float act) {
        float R = k * 0.62f, sway = sin(t / (act > 0.05f ? 260.0 : 700.0)) * (4f + 6f * act);
        c.save();
        c.rotate(sway, cx, cy + R);
        head(c, cx, cy, R);
        float ex = R * 0.34f, ey = cy - R * 0.18f;
        happyEye(c, cx - ex, ey, R);
        happyEye(c, cx + ex, ey, R);
        float open = act > 0.05f ? 0.12f + 0.1f * Math.abs(sin(t / 180.0)) : 0.1f;
        oval(c, cx - R * 0.16f, cy + R * 0.3f, cx + R * 0.16f, cy + R * (0.3f + open * 2f), INK);
        cheeks(c, cx, cy, R);
        c.restore();
        int[] cols = {0xFF7C83C9, 0xFFF06A6A, 0xFF3FB3A8};
        for (int i = 0; i < 3; i++) {
            float u = ((t / (act > 0.05f ? 1100f : 2200f)) + i / 3f) % 1f;
            int al = (int) (255 * (1 - u));
            note(c, cx + R * (0.9f + 0.35f * sin(u * 6 + i)), cy - R * 0.1f - u * R * 1.3f, R * 0.38f, (al << 24) | (cols[i] & 0xFFFFFF));
        }
    }

    private void nao(Canvas c, float cx, float cy, float k, long t, float act) {
        // "Na-nao": a carinha balanca a cabeca de um lado para o outro, com risquinhos de movimento.
        // v0.10.3: sem mao/dedo (um dedo levantado desenhado simples podia ser lido como gesto feio).
        float R = k * 0.62f, amp = act > 0.05f ? Math.min(1f, act * 1.5f) : 0.15f;
        float sw = sin(t / (act > 0.05f ? 130.0 : 700.0));
        float shake = sw * k * 0.12f * amp, x = cx + shake;
        c.save();
        c.rotate(sw * 9f * amp, x, cy + R);
        head(c, x, cy, R);
        float ex = R * 0.34f, ey = cy - R * 0.16f, look = sw * R * 0.06f;
        eye(c, x - ex + look, ey, R, t);
        eye(c, x + ex + look, ey, R, t);
        // boca pequena reta e bochechas (sem sobrancelha: com ela parecia bravo)
        c.drawLine(x - R * 0.16f, cy + R * 0.38f, x + R * 0.16f, cy + R * 0.38f, line(INK, R * 0.07f));
        c.drawCircle(x - R * 0.58f, cy + R * 0.2f, R * 0.13f, fill(BLUSH));
        c.drawCircle(x + R * 0.58f, cy + R * 0.2f, R * 0.13f, fill(BLUSH));
        c.restore();
        // risquinhos de "balancar a cabeca" dos dois lados
        int al = (int) (220 * Math.max(0.35f, amp));
        for (int d = -1; d <= 1; d += 2) {
            float bx = cx + d * R * (1.25f + 0.08f * Math.abs(sw));
            for (int i = 0; i < 2; i++) {
                float rr = R * (0.35f + i * 0.2f);
                r.set(bx - rr, cy - rr, bx + rr, cy + rr);
                c.drawArc(r, d < 0 ? 150 : -30, 60, false, line((al << 24) | 0xF06A6A, R * 0.06f));
            }
        }
    }

    private void silencio(Canvas c, float cx, float cy, float k, long t, float act) {
        float R = k * 0.62f;
        head(c, cx, cy, R);
        float ex = R * 0.34f, ey = cy - R * 0.18f;
        // olhos fechadinhos, calma
        r.set(cx - ex - R * 0.12f, ey - R * 0.1f, cx - ex + R * 0.12f, ey + R * 0.1f);
        c.drawArc(r, 20, 140, false, line(INK, R * 0.07f));
        r.set(cx + ex - R * 0.12f, ey - R * 0.1f, cx + ex + R * 0.12f, ey + R * 0.1f);
        c.drawArc(r, 20, 140, false, s);
        // boquinha de "xiiu" e o dedo na frente
        oval(c, cx - R * 0.1f, cy + R * 0.3f, cx + R * 0.1f, cy + R * 0.46f, INK);
        float up = act * R * 0.05f;
        r.set(cx - R * 0.07f, cy + R * 0.02f - up, cx + R * 0.07f, cy + R * 0.62f - up);
        c.drawRoundRect(r, R * 0.07f, R * 0.07f, fill(0xFFF6C99A));
        r.set(cx - R * 0.16f, cy + R * 0.5f - up, cx + R * 0.16f, cy + R * 0.95f - up);
        c.drawRoundRect(r, R * 0.12f, R * 0.12f, p);
        cheeks(c, cx, cy, R);
        // ondinhas sumindo (o som vai ficando baixinho)
        for (int i = 0; i < 3; i++) {
            float u = ((t / 1500f) + i / 3f) % 1f;
            int al = (int) (150 * (1 - u) * (0.3f + 0.7f * act));
            float rad = R * (0.5f + u * 0.9f);
            r.set(cx + R * 0.2f - rad * 0.3f, cy + R * 0.38f - rad, cx + R * 0.2f + rad * 1.7f, cy + R * 0.38f + rad);
            c.drawArc(r, -35, 70, false, line((al << 24) | 0x5E9AC4, R * 0.05f));
        }
    }

    // ---------------------------------------------------------------- I: carrinho freando

    private void freada(Canvas c, float cx, float cy, float k, long t, float act) {
        // chega correndo da esquerda e para de repente ("Iiiih!"): nariz abaixa, marcas no chao
        float u = act > 0 ? Math.min(1f, (1f - act) / 0.35f) : 1f;         // 0..1 chegada
        float ease = 1f - (1f - u) * (1f - u) * (1f - u);
        float x = cx - (1f - ease) * k * 1.4f, gy = cy + k * 0.42f;
        float tilt = act > 0 && u >= 1f ? Math.max(0f, 1f - (1f - act - 0.35f) / 0.2f) * 7f : (u < 1f ? -2f : 0f);
        // chao + marcas de pneu
        c.drawLine(cx - k * 1.0f, gy + k * 0.17f, cx + k * 1.0f, gy + k * 0.17f, line(0x55000000, k * 0.03f));
        if (act > 0.05f && u > 0.6f) {
            int al = (int) (160 * Math.min(1f, act * 1.5f));
            c.drawLine(x - k * 0.95f, gy + k * 0.14f, x - k * 0.35f, gy + k * 0.14f, line((al << 24) | 0x41414A, k * 0.05f));
            c.drawLine(x - k * 0.3f, gy + k * 0.14f, x + k * 0.15f, gy + k * 0.14f, s);
        }
        if (u < 1f) { // tracinhos de velocidade
            for (int i = 0; i < 3; i++) {
                float ly = gy - k * (0.15f + i * 0.17f);
                c.drawLine(x - k * (0.75f + i * 0.08f), ly, x - k * (1.05f + i * 0.1f), ly, line(0x88FFFFFF, k * 0.04f));
            }
        }
        c.save();
        c.rotate(tilt, x + k * 0.5f, gy + k * 0.12f);
        // corpo
        r.set(x - k * 0.62f, gy - k * 0.3f, x + k * 0.62f, gy + k * 0.06f);
        c.drawRoundRect(r, k * 0.14f, k * 0.14f, fill(0xFFF06A6A));
        path.reset();
        path.moveTo(x - k * 0.36f, gy - k * 0.28f);
        path.lineTo(x - k * 0.22f, gy - k * 0.56f);
        path.lineTo(x + k * 0.22f, gy - k * 0.56f);
        path.lineTo(x + k * 0.4f, gy - k * 0.28f);
        path.close();
        c.drawPath(path, p);
        // janelas
        path.reset();
        path.moveTo(x - k * 0.28f, gy - k * 0.3f);
        path.lineTo(x - k * 0.18f, gy - k * 0.5f);
        path.lineTo(x - k * 0.02f, gy - k * 0.5f);
        path.lineTo(x - k * 0.02f, gy - k * 0.3f);
        path.close();
        c.drawPath(path, fill(0xFFCFE7F7));
        path.reset();
        path.moveTo(x + k * 0.04f, gy - k * 0.3f);
        path.lineTo(x + k * 0.04f, gy - k * 0.5f);
        path.lineTo(x + k * 0.19f, gy - k * 0.5f);
        path.lineTo(x + k * 0.31f, gy - k * 0.3f);
        path.close();
        c.drawPath(path, p);
        // farol
        c.drawCircle(x + k * 0.56f, gy - k * 0.18f, k * 0.05f, fill(0xFFFFE08A));
        // rodas (giram so andando)
        float spin = u < 1f ? t / 2f : 0f;
        for (float wx : new float[]{x - k * 0.35f, x + k * 0.35f}) {
            c.drawCircle(wx, gy + k * 0.06f, k * 0.13f, fill(INK));
            c.drawCircle(wx, gy + k * 0.06f, k * 0.06f, fill(0xFFBFC3C9));
            c.drawLine(wx, gy + k * 0.06f, wx + cos(Math.toRadians(spin)) * k * 0.06f, gy + k * 0.06f + sin(Math.toRadians(spin)) * k * 0.06f,
                    line(INK, k * 0.02f));
        }
        c.restore();
    }

    // ---------------------------------------------------------------- U: coruja

    private void coruja(Canvas c, float cx, float cy, float k, long t, float act) {
        float bob = act > 0.05f ? Math.abs(sin(t / 260.0)) * k * 0.05f : 0f;
        float x = cx, y = cy - bob;
        // galho
        r.set(cx - k * 0.9f, cy + k * 0.52f, cx + k * 0.9f, cy + k * 0.64f);
        c.drawRoundRect(r, k * 0.06f, k * 0.06f, fill(0xFF9B6B47));
        oval(c, cx + k * 0.55f, cy + k * 0.4f, cx + k * 0.85f, cy + k * 0.55f, 0xFF7DBF77);
        // corpo
        oval(c, x - k * 0.45f, y - k * 0.5f, x + k * 0.45f, y + k * 0.58f, 0xFF9B7A5A);
        oval(c, x - k * 0.3f, y - k * 0.05f, x + k * 0.3f, y + k * 0.52f, 0xFFE6D2B5);
        // orelhinhas
        path.reset();
        path.moveTo(x - k * 0.38f, y - k * 0.32f);
        path.lineTo(x - k * 0.42f, y - k * 0.62f);
        path.lineTo(x - k * 0.18f, y - k * 0.45f);
        path.close();
        path.moveTo(x + k * 0.38f, y - k * 0.32f);
        path.lineTo(x + k * 0.42f, y - k * 0.62f);
        path.lineTo(x + k * 0.18f, y - k * 0.45f);
        path.close();
        c.drawPath(path, fill(0xFF9B7A5A));
        // olhos grandes
        for (int d = -1; d <= 1; d += 2) {
            float ox = x + d * k * 0.18f, oy = y - k * 0.22f;
            c.drawCircle(ox, oy, k * 0.17f, fill(0xFFFFFFFF));
            if ((t % 4000) < 150) c.drawLine(ox - k * 0.1f, oy, ox + k * 0.1f, oy, line(INK, k * 0.03f));
            else {
                c.drawCircle(ox, oy, k * 0.09f, fill(INK));
                c.drawCircle(ox + k * 0.03f, oy - k * 0.03f, k * 0.03f, fill(0xFFFFFFFF));
            }
        }
        // bico: abre no "uuu"
        float open = act > 0.05f ? k * 0.03f * (0.5f + 0.5f * sin(t / 200.0)) : 0f;
        path.reset();
        path.moveTo(x - k * 0.06f, y - k * 0.08f);
        path.lineTo(x + k * 0.06f, y - k * 0.08f);
        path.lineTo(x, y + k * 0.04f + open);
        path.close();
        c.drawPath(path, fill(0xFFF2A65A));
        // pezinhos
        for (int d = -1; d <= 1; d += 2) c.drawCircle(x + d * k * 0.13f, cy + k * 0.53f, k * 0.05f, fill(0xFFF2A65A));
        // ondas de "uuu-uuu"
        if (act > 0.05f) {
            for (int i = 0; i < 3; i++) {
                float u = ((t / 900f) + i / 3f) % 1f;
                int al = (int) (200 * (1 - u) * act);
                float rad = k * (0.2f + u * 0.5f);
                r.set(x + k * 0.1f - rad, y - k * 0.05f - rad, x + k * 0.1f + rad, y - k * 0.05f + rad);
                c.drawArc(r, -40, 80, false, line((al << 24) | 0x9B6BC9, k * 0.035f));
            }
        }
    }

    // ---------------------------------------------------------------- S: cobra

    private void cobra(Canvas c, float cx, float cy, float k, long t, float act) {
        float speed = act > 0.05f ? 240f : 600f, amp = k * (0.14f + 0.06f * act);
        int n = 24;
        float x0 = cx + k * 0.75f, x1 = cx - k * 0.55f;
        // corpo: onda que anda (pontos de tras para frente, mais grosso no meio)
        float px = 0, py = 0;
        for (int i = 0; i <= n; i++) {
            float u = i / (float) n;
            float x = x0 + (x1 - x0) * u, y = cy + k * 0.25f + sin(u * 7.5 - t / speed) * amp * (0.4f + 0.6f * u);
            if (i > 0) {
                float w = k * (0.08f + 0.14f * sin(Math.PI * Math.min(1f, u * 1.15f)));
                c.drawLine(px, py, x, y, line(0xFF7DBF77, w));
                if (i % 3 == 0) c.drawCircle(x, y, w * 0.22f, fill(0xFFF2D35C));
            }
            px = x; py = y;
        }
        // cabeca levantada
        float hx = x1 - k * 0.1f, hy = cy - k * 0.12f + sin(t / 500.0) * k * 0.03f;
        c.drawLine(px, py, hx + k * 0.06f, hy + k * 0.06f, line(0xFF7DBF77, k * 0.18f));
        oval(c, hx - k * 0.22f, hy - k * 0.15f, hx + k * 0.16f, hy + k * 0.15f, 0xFF6BAE65);
        c.drawCircle(hx - k * 0.02f, hy - k * 0.06f, k * 0.05f, fill(0xFFFFFFFF));
        c.drawCircle(hx - k * 0.03f, hy - k * 0.06f, k * 0.028f, fill(INK));
        // lingua bifurcada (pisca rapido no "sss")
        boolean tongue = act > 0.05f ? (t / 120) % 2 == 0 : (t % 2500) < 300;
        if (tongue) {
            float tx = hx - k * 0.22f, ty = hy + k * 0.04f;
            line(0xFFE4566A, k * 0.025f);
            c.drawLine(tx, ty, tx - k * 0.14f, ty, s);
            c.drawLine(tx - k * 0.14f, ty, tx - k * 0.2f, ty - k * 0.04f, s);
            c.drawLine(tx - k * 0.14f, ty, tx - k * 0.2f, ty + k * 0.04f, s);
        }
        // "sss" no ar
        if (act > 0.05f) {
            for (int i = 0; i < 3; i++) {
                float u = ((t / 800f) + i / 3f) % 1f;
                int al = (int) (200 * (1 - u) * act);
                float sx = hx - k * (0.35f + u * 0.4f), sy = hy - k * 0.1f - u * k * 0.2f;
                path.reset();
                path.moveTo(sx + k * 0.05f, sy - k * 0.06f);
                path.cubicTo(sx - k * 0.06f, sy - k * 0.08f, sx - k * 0.06f, sy, sx, sy);
                path.cubicTo(sx + k * 0.06f, sy, sx + k * 0.06f, sy + k * 0.08f, sx - k * 0.05f, sy + k * 0.06f);
                c.drawPath(path, line((al << 24) | 0x7DBF77, k * 0.025f));
            }
        }
    }

    // ---------------------------------------------------------------- V: ventilador

    private void ventilador(Canvas c, float cx, float cy, float k, long t, float act) {
        float hx = cx, hy = cy - k * 0.15f, R = k * 0.5f;
        // pe e base
        r.set(cx - k * 0.06f, hy, cx + k * 0.06f, cy + k * 0.55f);
        c.drawRect(r, fill(0xFFBFC3C9));
        oval(c, cx - k * 0.35f, cy + k * 0.48f, cx + k * 0.35f, cy + k * 0.64f, 0xFF9AA0A8);
        // helices (rapidas no "vvv")
        float ang = (float) (t * (0.06 + 0.9 * act)) % 360f;
        int[] cols = {0xFF6FA9D8, 0xFF7DBF77, 0xFFF2A65A};
        for (int i = 0; i < 3; i++) {
            double a = Math.toRadians(ang + i * 120);
            float bx = hx + cos(a) * R * 0.55f, by = hy + sin(a) * R * 0.55f;
            c.save();
            c.rotate(ang + i * 120, bx, by);
            r.set(bx - R * 0.42f, by - R * 0.2f, bx + R * 0.42f, by + R * 0.2f);
            c.drawOval(r, fill(cols[i]));
            c.restore();
        }
        c.drawCircle(hx, hy, R * 0.16f, fill(0xFF41414A));
        // grade
        c.drawCircle(hx, hy, R * 1.05f, line(0xCC9AA0A8, k * 0.03f));
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * i / 6;
            c.drawLine(hx - cos(a) * R * 1.05f, hy - sin(a) * R * 1.05f, hx + cos(a) * R * 1.05f, hy + sin(a) * R * 1.05f,
                    line(0x449AA0A8, k * 0.015f));
        }
        // vento
        if (act > 0.05f) {
            for (int i = 0; i < 4; i++) {
                float u = ((t / 500f) + i / 4f) % 1f;
                int al = (int) (200 * (1 - u) * act);
                float wy = hy - R * 0.6f + i * R * 0.4f, wx = hx + R * 1.15f + u * k * 0.5f;
                path.reset();
                path.moveTo(wx, wy);
                path.quadTo(wx + k * 0.1f, wy - k * 0.05f, wx + k * 0.22f, wy);
                c.drawPath(path, line((al << 24) | 0x6FA9D8, k * 0.03f));
            }
        }
    }

    // ---------------------------------------------------------------- F: soprar a velinha

    private void vela(Canvas c, float cx, float cy, float k, long t, float act) {
        // bolinho com uma vela; no "fff" a chama deita, encolhe e vira fumacinha, depois acende de novo
        r.set(cx - k * 0.6f, cy + k * 0.15f, cx + k * 0.6f, cy + k * 0.6f);
        c.drawRoundRect(r, k * 0.1f, k * 0.1f, fill(0xFFF2C79A));
        r.set(cx - k * 0.6f, cy + k * 0.1f, cx + k * 0.6f, cy + k * 0.28f);
        c.drawRoundRect(r, k * 0.09f, k * 0.09f, fill(0xFFF7A8C0));
        for (int i = 0; i < 5; i++) c.drawCircle(cx - k * 0.48f + i * k * 0.24f, cy + k * 0.3f, k * 0.06f, fill(0xFFF7A8C0));
        // vela listrada
        r.set(cx - k * 0.07f, cy - k * 0.35f, cx + k * 0.07f, cy + k * 0.12f);
        c.drawRect(r, fill(0xFF6FA9D8));
        for (int i = 0; i < 3; i++) {
            float y = cy - k * 0.28f + i * k * 0.15f;
            c.drawLine(cx - k * 0.07f, y + k * 0.05f, cx + k * 0.07f, y - k * 0.03f, line(0xFFFFFFFF, k * 0.03f));
        }
        c.drawLine(cx, cy - k * 0.35f, cx, cy - k * 0.42f, line(INK, k * 0.02f));
        float blow = act > 0.5f ? (1f - act) / 0.5f : act > 0 ? 1f : 0f;   // 0 -> 1: soprando
        float out = act > 0 && act < 0.5f ? Math.min(1f, (0.5f - act) / 0.15f) : 0f; // apagou (some no fim)
        float relight = act > 0 && act < 0.15f ? 1f - act / 0.15f : 0f;
        float fl = out > 0 ? relight : 1f - blow * 0.4f;
        if (fl > 0.02f) {
            float lean = (out > 0 ? 0f : blow) * k * 0.18f, fx = cx + lean, fy = cy - k * 0.45f;
            float h = k * 0.28f * fl * (1f + 0.08f * sin(t / 90.0));
            path.reset();
            path.moveTo(cx, fy);
            path.cubicTo(cx - k * 0.1f * fl, fy - h * 0.3f, fx - k * 0.04f, fy - h * 0.8f, fx + lean * 0.3f, fy - h);
            path.cubicTo(fx + k * 0.06f, fy - h * 0.6f, cx + k * 0.1f * fl, fy - h * 0.2f, cx, fy);
            c.drawPath(path, fill(0xFFF2A65A));
            c.drawCircle(cx + lean * 0.3f, fy - h * 0.25f, k * 0.04f * fl, fill(0xFFFFE08A));
        }
        if (out > 0 && relight < 0.5f) { // fumacinha
            for (int i = 0; i < 3; i++) {
                float u = (((t / 900f) + i / 3f) % 1f);
                int al = (int) (150 * (1 - u) * out);
                c.drawCircle(cx + sin(u * 8 + i) * k * 0.06f + u * k * 0.15f, cy - k * 0.5f - u * k * 0.45f, k * (0.04f + u * 0.06f),
                        fill((al << 24) | 0xBBBBBB));
            }
        }
        // vento do sopro (vem da esquerda)
        if (act > 0.5f) {
            for (int i = 0; i < 3; i++) {
                float u = ((t / 400f) + i / 3f) % 1f;
                int al = (int) (200 * (1 - u));
                float wy = cy - k * 0.6f + i * k * 0.12f, wx = cx - k * 0.95f + u * k * 0.6f;
                c.drawLine(wx, wy, wx + k * 0.2f, wy, line((al << 24) | 0xA88AD8, k * 0.03f));
            }
        }
    }

    // ---------------------------------------------------------------- B: balao que estoura

    private void balao(Canvas c, float cx, float cy, float k, long t, float act) {
        // enche devagar; no "bum" estoura em pedacinhos e depois enche de novo
        boolean popped = act > 0.45f;
        float grow = act > 0 ? (popped ? 0f : Math.min(1f, (0.45f - act) / 0.4f)) : 1f;
        float bx = cx, by = cy - k * 0.1f + sin(t / 700.0) * k * 0.04f;
        if (popped) {
            float u = (1f - act) / 0.55f; // 0..1
            int al = (int) (255 * Math.max(0f, 1f - u * 1.2f));
            for (int i = 0; i < 10; i++) {
                double a = i * Math.PI * 2 / 10 + 0.3;
                float d = k * (0.15f + u * 0.75f);
                c.save();
                c.rotate(i * 47 + u * 200, bx + cos(a) * d, by + sin(a) * d + u * u * k * 0.3f);
                r.set(bx + cos(a) * d - k * 0.06f, by + sin(a) * d + u * u * k * 0.3f - k * 0.03f,
                        bx + cos(a) * d + k * 0.06f, by + sin(a) * d + u * u * k * 0.3f + k * 0.03f);
                c.drawRect(r, fill((al << 24) | 0xF06A6A));
                c.restore();
            }
            for (int i = 0; i < 8; i++) { // risquinhos do "bum"
                double a = i * Math.PI / 4;
                float d0 = k * (0.2f + u * 0.3f), d1 = d0 + k * 0.18f;
                c.drawLine(bx + cos(a) * d0, by + sin(a) * d0, bx + cos(a) * d1, by + sin(a) * d1,
                        line((al << 24) | 0xF2B33D, k * 0.04f));
            }
            c.drawLine(cx, by + k * 0.45f, cx + sin(t / 300.0) * k * 0.05f, cy + k * 0.62f, line(0x8841414A, k * 0.02f));
            return;
        }
        float rw = k * 0.38f * (0.35f + 0.65f * grow), rh = k * 0.46f * (0.35f + 0.65f * grow);
        float stretch = grow >= 1f ? 1f + 0.02f * sin(t / 300.0) : 1f;
        c.drawLine(bx, by + rh, cx + sin(t / 500.0) * k * 0.05f, cy + k * 0.62f, line(0x8841414A, k * 0.02f));
        path.reset();
        path.moveTo(bx - k * 0.05f, by + rh + k * 0.05f);
        path.lineTo(bx + k * 0.05f, by + rh + k * 0.05f);
        path.lineTo(bx, by + rh - k * 0.02f);
        path.close();
        c.drawPath(path, fill(0xFFD95555));
        oval(c, bx - rw * stretch, by - rh * stretch, bx + rw * stretch, by + rh, 0xFFF06A6A);
        oval(c, bx - rw * 0.55f, by - rh * 0.7f, bx - rw * 0.2f, by - rh * 0.25f, 0x66FFFFFF);
    }

    // ---------------------------------------------------------------- P: pipoca

    private void kernel(Canvas c, float x, float y, float k) {
        c.drawCircle(x - k * 0.05f, y, k * 0.065f, fill(0xFFFFF8E8));
        c.drawCircle(x + k * 0.05f, y, k * 0.065f, p);
        c.drawCircle(x, y - k * 0.05f, k * 0.065f, p);
        c.drawCircle(x, y + k * 0.01f, k * 0.03f, fill(0xFFF2D35C));
    }

    private void pipoca(Canvas c, float cx, float cy, float k, long t, float act) {
        float px = cx, py = cy + k * 0.2f;
        // pipocas pulando (cada uma no seu ritmo; muitas no "poc-poc")
        int n = act > 0.05f ? 7 : 2;
        for (int i = 0; i < n; i++) {
            float period = 900f + i * 170f, u = ((t + i * 377) % (long) period) / period;
            float h = k * (0.45f + 0.12f * (i % 3)) * 4f * u * (1f - u);
            float x = px + (i - n / 2f) * k * 0.12f + (u - 0.5f) * k * 0.2f * ((i % 2) * 2 - 1);
            kernel(c, x, py - k * 0.2f - h, k);
        }
        // panela
        r.set(px - k * 0.5f, py - k * 0.22f, px + k * 0.5f, py + k * 0.38f);
        c.drawRoundRect(r, k * 0.12f, k * 0.12f, fill(0xFF9AA0A8));
        r.set(px - k * 0.56f, py - k * 0.26f, px + k * 0.56f, py - k * 0.14f);
        c.drawRoundRect(r, k * 0.06f, k * 0.06f, fill(0xFF7E848C));
        r.set(px - k * 0.75f, py - k * 0.08f, px - k * 0.5f, py + k * 0.02f);
        c.drawRoundRect(r, k * 0.05f, k * 0.05f, fill(0xFF41414A));
        r.set(px + k * 0.5f, py - k * 0.08f, px + k * 0.75f, py + k * 0.02f);
        c.drawRoundRect(r, k * 0.05f, k * 0.05f, p);
        // pipocas paradas na boca da panela
        for (int i = 0; i < 4; i++) kernel(c, px - k * 0.3f + i * k * 0.2f, py - k * 0.27f, k);
    }

    // ---------------------------------------------------------------- D: tambor

    private void tambor(Canvas c, float cx, float cy, float k, long t, float act) {
        float top = cy - k * 0.05f, bot = cy + k * 0.5f, w = k * 0.55f, eh = k * 0.14f;
        // batida alternada das baquetas (rapida no "dum-dum")
        float per = act > 0.05f ? 260f : 1400f;
        float ph = (t % (long) (per * 2)) / per;          // 0..2
        float hitL = ph < 1f ? Math.abs(sin(ph * Math.PI)) : 0f, hitR = ph >= 1f ? Math.abs(sin((ph - 1f) * Math.PI)) : 0f;
        float bounce = act > 0.05f ? (Math.max(1f - hitL, 1f - hitR) - 0.5f) * k * 0.01f : 0f;
        // corpo
        r.set(cx - w, top + bounce, cx + w, bot);
        c.drawRect(r, fill(0xFFF06A6A));
        oval(c, cx - w, bot - eh, cx + w, bot + eh, 0xFFF06A6A);
        // ziguezague
        path.reset();
        for (int i = 0; i <= 6; i++) {
            float x = cx - w + i * w / 3f, y = (i % 2 == 0) ? top + eh * 0.8f : bot - eh * 0.2f;
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        c.drawPath(path, line(0xFFFFE08A, k * 0.04f));
        // pele (vibra na batida)
        float vib = act > 0.05f ? Math.max(hitL, hitR) : 0f;
        oval(c, cx - w, top - eh + bounce, cx + w, top + eh + bounce, 0xFFFFF6E5);
        if (vib > 0.6f) {
            line(0x66F2B33D, k * 0.02f);
            r.set(cx - w * 0.6f, top - eh * 0.6f, cx + w * 0.6f, top + eh * 0.6f);
            c.drawOval(r, s);
        }
        // baquetas
        drawStick(c, cx - w * 0.45f, top, k, -1, hitL);
        drawStick(c, cx + w * 0.45f, top, k, 1, hitR);
    }

    private void drawStick(Canvas c, float tipX, float tipY, float k, int side, float up) {
        float lift = (1f - up) * k * 0.35f;
        float hx = tipX + side * k * 0.45f, hy = tipY - k * 0.25f - lift, ty = tipY - lift * 0.8f;
        c.drawLine(tipX, ty, hx, hy, line(0xFFC98E5A, k * 0.05f));
        c.drawCircle(tipX, ty, k * 0.05f, fill(0xFFFFF6E5));
    }

    // ---------------------------------------------------------------- T: relogio

    private void relogio(Canvas c, float cx, float cy, float k, long t, float act) {
        float R = k * 0.42f, hx = cx, hy = cy - k * 0.18f;
        // pendulo (balanca sempre; mais forte no "tic-tac")
        float sw = sin(t / 500.0 * Math.PI) * (12f + 10f * act);
        c.save();
        c.rotate(sw, hx, hy);
        c.drawLine(hx, hy, hx, hy + k * 0.68f, line(0xFFC9A04A, k * 0.03f));
        c.drawCircle(hx, hy + k * 0.68f, k * 0.09f, fill(0xFFF2B33D));
        c.restore();
        // caixa redonda
        c.drawCircle(hx, hy, R * 1.12f, fill(0xFF5E9AC4));
        c.drawCircle(hx, hy, R, fill(0xFFFFFBF5));
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            c.drawCircle(hx + cos(a) * R * 0.82f, hy + sin(a) * R * 0.82f, k * (i % 3 == 0 ? 0.03f : 0.015f), fill(INK));
        }
        // ponteiros: o grande pula a cada "tic"
        long tick = t / 1000;
        double am = Math.toRadians(tick * 6 - 90), ah = Math.toRadians(tick * 0.5 + 120);
        c.drawLine(hx, hy, hx + (float) Math.cos(ah) * R * 0.45f, hy + (float) Math.sin(ah) * R * 0.45f, line(INK, k * 0.04f));
        c.drawLine(hx, hy, hx + (float) Math.cos(am) * R * 0.7f, hy + (float) Math.sin(am) * R * 0.7f, line(0xFFF06A6A, k * 0.025f));
        c.drawCircle(hx, hy, k * 0.035f, fill(INK));
        // sininhos em cima
        c.drawCircle(hx - R * 0.7f, hy - R * 1.05f, k * 0.09f, fill(0xFF5E9AC4));
        c.drawCircle(hx + R * 0.7f, hy - R * 1.05f, k * 0.09f, p);
        if (act > 0.05f) { // "tic" e "tac" saindo dos lados
            float u = (t % 1000) / 1000f;
            int al = (int) (200 * (1 - u) * act);
            int side = (int) (tick % 2) * 2 - 1;
            for (int i = 0; i < 3; i++) {
                double a = Math.toRadians(-30 + i * 30) + (side < 0 ? Math.PI : 0);
                float d0 = R * (1.25f + u * 0.2f), d1 = d0 + k * 0.12f;
                c.drawLine(hx + (float) Math.cos(a) * d0, hy + (float) Math.sin(a) * d0, hx + (float) Math.cos(a) * d1,
                        hy + (float) Math.sin(a) * d1, line((al << 24) | 0x5E9AC4, k * 0.03f));
            }
        }
    }

    // ---------------------------------------------------------------- C: galinha

    private void galinha(Canvas c, float cx, float cy, float k, long t, float act) {
        float peck = act > 0.05f ? Math.abs(sin(t / 170.0)) * k * 0.08f : Math.abs(sin(t / 900.0)) * k * 0.02f;
        // ovinho atras
        oval(c, cx + k * 0.42f, cy + k * 0.3f, cx + k * 0.66f, cy + k * 0.62f, 0xFFFFF3DD);
        // chao de grama
        r.set(cx - k * 0.9f, cy + k * 0.58f, cx + k * 0.9f, cy + k * 0.66f);
        c.drawRoundRect(r, k * 0.04f, k * 0.04f, fill(0xFF7DBF77));
        // pezinhos
        line(0xFFF2A65A, k * 0.04f);
        c.drawLine(cx - k * 0.15f, cy + k * 0.42f, cx - k * 0.15f, cy + k * 0.6f, s);
        c.drawLine(cx + k * 0.15f, cy + k * 0.42f, cx + k * 0.15f, cy + k * 0.6f, s);
        faces.animal(c, BubbleKinds.HEN, cx, cy + peck, k * 0.55f);
        // "co-co-co": bico abre (risquinhos)
        if (act > 0.05f) {
            float u = (t % 500) / 500f;
            int al = (int) (220 * (1 - u) * act);
            for (int i = -1; i <= 1; i++) {
                double a = Math.toRadians(i * 25);
                float d0 = k * (0.42f + u * 0.15f), d1 = d0 + k * 0.12f;
                c.drawLine(cx + (float) Math.cos(a) * d0, cy + k * 0.1f + peck + (float) Math.sin(a) * d0,
                        cx + (float) Math.cos(a) * d1, cy + k * 0.1f + peck + (float) Math.sin(a) * d1, line((al << 24) | 0xF2A65A, k * 0.03f));
            }
        }
    }

    // ---------------------------------------------------------------- G: peixe fazendo glub

    private void peixe(Canvas c, float cx, float cy, float k, long t, float act) {
        // aguinha atras
        oval(c, cx - k * 0.95f, cy - k * 0.7f, cx + k * 0.95f, cy + k * 0.7f, 0xFFCDE9F7);
        letters.draw(c, LetterLogic.PEIXE, cx + k * 0.15f, cy + k * 0.1f, k * 0.85f, t, act);
        // bolhas grandes do "glub-glub"
        if (act > 0.05f) {
            for (int i = 0; i < 4; i++) {
                float u = ((t / 900f) + i / 4f) % 1f;
                int al = (int) (230 * (1 - u) * Math.min(1f, act * 1.5f));
                float bx = cx - k * 0.45f + sin(u * 9 + i) * k * 0.06f, by = cy - u * k * 0.75f;
                c.drawCircle(bx, by, k * (0.07f + 0.03f * (i % 2)), line((al << 24) | 0xFFFFFF, k * 0.025f));
                c.drawCircle(bx - k * 0.02f, by - k * 0.02f, k * 0.015f, fill((al << 24) | 0xFFFFFF));
            }
        }
    }
}
