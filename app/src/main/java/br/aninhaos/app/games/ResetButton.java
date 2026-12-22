package br.aninhaos.app.games;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Toast;

/**
 * Botao "recomecar da fase 1" dos jogos de fases (Caminho, Blocos). Discreto, na barra de cima ao lado
 * da casinha. Precisa SEGURAR 2 s (um anel vai enchendo): um toque sem querer nao apaga o progresso.
 * Soltar antes cancela. Ao completar, chama a acao (o jogo zera so o progresso dele).
 * v0.7.5 (o adulto nao conseguia usar): mesmo tamanho da casinha (54 dp desenhado, area de toque = altura da
 * barra), menos apagado, e um toque rapido mostra "Segure para recomecar" (antes nao acontecia nada e parecia
 * quebrado). O anel aparece ja no toque, para mostrar que e para segurar.
 * v0.7.9: modo instantaneo ({@link #setInstant}) pedido pela familia para os Blocos: zera ao soltar o dedo em cima
 * do botao (arrastar para fora antes de soltar cancela). O Caminho continua pedindo para segurar 2 s.
 */
public final class ResetButton extends View {
    static final long HOLD_MS = 2000;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), st = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path arrow = new Path();
    private final int color, dark;
    private Runnable action;
    private long downAt;
    private boolean holding, fired, instant;

    public ResetButton(Context c, int color, int dark) {
        super(c);
        this.color = color;
        this.dark = dark;
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setAction(Runnable a) { action = a; }

    /** true = recomeca no toque (sem segurar). */
    public void setInstant(boolean on) { instant = on; }

    /** Poe o botao na barra de cima da tela do jogo, ao lado da casinha. */
    public static ResetButton addTo(br.aninhaos.app.core.Screens.Frame f, Context c, int color, int dark, Runnable action) {
        ResetButton b = new ResetButton(c, color, dark);
        b.setAction(action);
        int s = br.aninhaos.app.core.Theme.dp(c, 64); // area de toque = altura da barra; desenho ~54 dp
        android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(s, s,
                android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
        lp.leftMargin = br.aninhaos.app.core.Theme.dp(c, 78);
        f.topBar.addView(b, lp);
        return b;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downAt = SystemClock.uptimeMillis();
                holding = true;
                fired = false;
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (e.getX() < -getWidth() * 0.5f || e.getX() > getWidth() * 1.5f || e.getY() < -getHeight() * 0.5f
                        || e.getY() > getHeight() * 1.5f) { holding = false; invalidate(); }
                return true;
            case MotionEvent.ACTION_UP:
                if (instant) {
                    if (holding && !fired) { fired = true; if (action != null) action.run(); }
                    holding = false;
                    invalidate();
                    return true;
                }
                if (holding && !fired && SystemClock.uptimeMillis() - downAt < HOLD_MS) hint();
                holding = false;
                invalidate();
                return true;
            case MotionEvent.ACTION_CANCEL:
                holding = false;
                invalidate();
                return true;
            default:
                return true;
        }
    }

    private long hintAt;

    /** Toque rapido: explica (para o adulto) que e para segurar. No maximo um aviso a cada 4 s. */
    private void hint() {
        long now = SystemClock.uptimeMillis();
        if (now - hintAt < 4000) return;
        hintAt = now;
        Toast.makeText(getContext(), br.aninhaos.app.core.L.t("Segure 2 segundos para recomeçar da fase 1", "Hold for 2 seconds to restart from level 1"), Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), cx = w / 2f, cy = h / 2f, rad = Math.min(w, h) / 2f * 0.84f;
        float k = holding ? Math.min(1f, (SystemClock.uptimeMillis() - downAt) / (float) HOLD_MS) : 0f;
        // fundo (mais apagado em repouso para chamar pouca atencao)
        p.setColor(holding ? color : (color & 0x00FFFFFF) | 0xCC000000);
        c.drawCircle(cx, cy + rad * 0.06f, rad, p);
        // seta circular
        st.setColor(0xFFFFFFFF);
        st.setStrokeWidth(rad * 0.16f);
        float ar = rad * 0.5f;
        r.set(cx - ar, cy - ar, cx + ar, cy + ar);
        c.drawArc(r, -60, 300, false, st);
        double a0 = Math.toRadians(-60);
        float tx = cx + (float) Math.cos(a0) * ar, ty = cy + (float) Math.sin(a0) * ar;
        arrow.reset();
        arrow.moveTo(tx + rad * 0.22f, ty - rad * 0.12f);
        arrow.lineTo(tx - rad * 0.02f, ty + rad * 0.2f);
        arrow.lineTo(tx - rad * 0.22f, ty - rad * 0.16f);
        arrow.close();
        p.setColor(0xFFFFFFFF);
        c.drawPath(arrow, p);
        // anel de progresso enquanto segura (no modo instantaneo o botao so "acende" no toque)
        if (holding && !instant) {
            st.setColor(dark);
            st.setStrokeWidth(rad * 0.18f);
            r.set(cx - rad * 0.95f, cy - rad * 0.95f, cx + rad * 0.95f, cy + rad * 0.95f);
            c.drawArc(r, -90, 360 * k, false, st);
            if (k >= 1f && !fired) {
                fired = true;
                holding = false;
                if (action != null) action.run();
            }
            postInvalidateOnAnimation();
        }
    }
}
