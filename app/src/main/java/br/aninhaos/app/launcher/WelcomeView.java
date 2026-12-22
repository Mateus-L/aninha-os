package br.aninhaos.app.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.MotionEvent;
import android.view.View;

import br.aninhaos.app.core.Icons;
import br.aninhaos.app.core.Theme;

/**
 * Aviso da primeira vez (v0.9.0): mostra, nos DOIS idiomas, como chegar na Area dos pais (segurar o cadeado
 * do canto de cima, a esquerda, por 2 s), onde se escolhe o idioma, o PIN e o tempo de uso.
 * Bilingue de proposito: o idioma ainda nao foi escolhido. Um anel pulsa em volta do cadeado de verdade.
 * Some com o botao OK (e nao volta: Prefs.welcomeSeen). Quem decide quando mostrar e a HomeActivity.
 */
final class WelcomeView extends View {
    interface Done { void run(); }

    private static final String TITLE = "Aninha OS";
    private static final String PT = "Para abrir a Área dos pais, segure o cadeado no canto de cima, à esquerda, por 2 segundos. "
            + "Lá você escolhe o idioma, cria o PIN e define o tempo de uso.";
    private static final String EN = "To open the parents' area, press and hold the lock in the top-left corner for 2 seconds. "
            + "There you can choose the language, create a PIN and set screen time.";

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF card = new RectF(), ok = new RectF();
    private final float lockX, lockY, lockR;
    private final long start = System.currentTimeMillis();
    private StaticLayout ptL, enL;
    private Done done;
    private boolean closing;

    /** lockX/lockY: centro do cadeado na tela; lockR: raio dele. */
    WelcomeView(Context c, float lockX, float lockY, float lockR) {
        super(c);
        this.lockX = lockX;
        this.lockY = lockY;
        this.lockR = lockR;
        s.setStyle(Paint.Style.STROKE);
        s.setStrokeCap(Paint.Cap.ROUND);
        setClickable(true); // nada passa para a Home por baixo enquanto o aviso esta aberto
    }

    void setOnDone(Done d) { done = d; }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) { layout(w, h); }

    private int laidW, laidH;

    private void layout(int w, int h) {
        laidW = w;
        laidH = h;
        float cw = Math.min(w * 0.72f, h * 1.25f), ch = h * 0.74f;
        card.set((w - cw) / 2f, h * 0.17f, (w + cw) / 2f, h * 0.17f + ch);
        float bw = Math.min(cw * 0.3f, Theme.dp(getContext(), 180)), bh = h * 0.1f;
        ok.set(w / 2f - bw / 2f, card.bottom - bh - h * 0.04f, w / 2f + bw / 2f, card.bottom - h * 0.04f);
        int textW = (int) (cw * 0.8f);
        tp.setTypeface(Theme.REGULAR);
        tp.setTextSize(Math.min(h * 0.04f, Theme.dp(getContext(), 21)));
        ptL = new StaticLayout(PT, tp, textW, Layout.Alignment.ALIGN_NORMAL, 1.1f, 0, false);
        enL = new StaticLayout(EN, tp, textW, Layout.Alignment.ALIGN_NORMAL, 1.1f, 0, false);
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        // o Android 4.2 pode desenhar antes do onSizeChanged (view adicionada ja medida): monta aqui tambem
        if (ptL == null || w != laidW || h != laidH) layout(w, h);
        float t = (System.currentTimeMillis() - start) / 1000f;
        float in = Math.min(1f, t / 0.35f);
        p.setColor((int) (0xA0 * in) << 24 | 0x2B2440);
        c.drawRect(0, 0, w, h, p);

        // anel pulsando no cadeado de verdade + o proprio cadeado redesenhado por cima do escuro
        float pulse = (t % 1.3f) / 1.3f;
        s.setStrokeWidth(lockR * 0.18f);
        s.setColor(((int) (255 * (1f - pulse)) << 24) | 0xFFD45C);
        c.drawCircle(lockX, lockY, lockR * (1.1f + pulse * 1.3f), s);
        p.setColor(Theme.ORANGE);
        c.drawCircle(lockX, lockY, lockR, p);
        Icons.draw(c, Icons.Kind.LOCK, lockX, lockY, lockR * 1.1f, Theme.WHITE, 0);
        // setinha do cartao ate o cadeado
        s.setStrokeWidth(lockR * 0.14f);
        s.setColor(0xFFFFD45C);
        float ax = card.left + card.width() * 0.08f, ay = card.top - lockR * 0.2f;
        float bx = lockX + lockR * 1.6f, by = lockY + lockR * 1.3f;
        float wob = (float) Math.sin(t * 5) * lockR * 0.12f;
        c.drawLine(ax, ay, bx + wob, by + wob, s);
        float ang = (float) Math.atan2(by - ay, bx - ax), hl = lockR * 0.55f;
        for (int k = -1; k <= 1; k += 2) {
            double a = ang + Math.PI + k * 0.5;
            c.drawLine(bx + wob, by + wob, (float) (bx + wob + Math.cos(a) * hl), (float) (by + wob + Math.sin(a) * hl), s);
        }

        // cartao
        float rr = h * 0.04f;
        p.setColor(0x33000000);
        c.drawRoundRect(new RectF(card.left, card.top + h * 0.012f, card.right, card.bottom + h * 0.012f), rr, rr, p);
        p.setColor(Theme.BG);
        c.drawRoundRect(card, rr, rr, p);
        float x = card.left + card.width() * 0.1f, y = card.top + h * 0.05f;
        tp.setColor(Theme.ORANGE_DARK);
        tp.setTypeface(Theme.BOLD);
        float body = tp.getTextSize();
        tp.setTextSize(body * 1.5f);
        c.drawText(TITLE, x, y + tp.getTextSize() * 0.8f, tp);
        tp.setTextSize(body);
        y += body * 2.4f;
        y = block(c, "Português", ptL, x, y, body);
        y += body * 0.6f;
        block(c, "English", enL, x, y, body);

        // OK
        boolean pressed = isPressed();
        p.setColor(Theme.ORANGE_DARK);
        c.drawRoundRect(new RectF(ok.left, ok.top + h * 0.008f, ok.right, ok.bottom + h * 0.008f), ok.height() / 2f, ok.height() / 2f, p);
        p.setColor(pressed ? Theme.ORANGE_DARK : Theme.ORANGE);
        c.drawRoundRect(ok, ok.height() / 2f, ok.height() / 2f, p);
        tp.setColor(Theme.WHITE);
        tp.setTypeface(Theme.BOLD);
        tp.setTextSize(ok.height() * 0.42f);
        tp.setTextAlign(Paint.Align.CENTER);
        c.drawText("OK", ok.centerX(), ok.centerY() + tp.getTextSize() * 0.36f, tp);
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setTextSize(body);
        tp.setTypeface(Theme.REGULAR);
        if (!closing) postInvalidateOnAnimation();
    }

    private float block(Canvas c, String label, StaticLayout l, float x, float y, float body) {
        if (l == null) return y;
        tp.setColor(Theme.TEXT_SOFT);
        tp.setTypeface(Theme.BOLD);
        c.drawText(label, x, y + body * 0.8f, tp);
        tp.setTypeface(Theme.REGULAR);
        tp.setColor(Theme.TEXT);
        c.save();
        c.translate(x, y + body * 1.25f);
        l.draw(c);
        c.restore();
        return y + body * 1.25f + l.getHeight();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        boolean onOk = ok.contains(e.getX(), e.getY());
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: setPressed(onOk); break;
            case MotionEvent.ACTION_UP:
                setPressed(false);
                if (onOk && !closing && done != null) { closing = true; done.run(); }
                break;
            case MotionEvent.ACTION_CANCEL: setPressed(false); break;
            default: break;
        }
        return true;
    }
}
