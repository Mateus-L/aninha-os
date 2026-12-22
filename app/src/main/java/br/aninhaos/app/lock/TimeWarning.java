package br.aninhaos.app.lock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

import br.aninhaos.app.core.AppLog;
import br.aninhaos.app.core.Icons;
import br.aninhaos.app.core.Theme;

/**
 * Balao de aviso "faltam X minutinhos" (B1), por cima de qualquer app (inclusive jogos por APK).
 * Janela TYPE_SYSTEM_ALERT (SYSTEM_ALERT_WINDOW, concedida na instalacao na API 17).
 * Nao recebe toque nem foco: a brincadeira continua; some sozinho em ~6 s.
 */
final class TimeWarning {
    private static final long SHOW_MS = 6500;
    private static View current;

    private TimeWarning() {}

    static void show(final Context ctx, int minutes) {
        final WindowManager wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
        if (wm == null) return;
        hide(wm);
        final Bubble v = new Bubble(ctx, minutes);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                Theme.dp(ctx, 440), Theme.dp(ctx, 118),
                WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        lp.y = Theme.dp(ctx, 18);
        try {
            wm.addView(v, lp);
            current = v;
        } catch (RuntimeException e) {
            AppLog.w("balao de aviso (sem permissao de sobreposicao?)", e); // a voz ainda avisa
            return;
        }
        v.setAlpha(0f);
        v.setTranslationY(-Theme.dp(ctx, 60));
        v.animate().alpha(1f).translationY(0).setDuration(380)
                .setInterpolator(new android.view.animation.OvershootInterpolator(1.4f)).start();
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                if (current != v) return;
                v.animate().alpha(0f).translationY(-Theme.dp(ctx, 40)).setDuration(300).withEndAction(new Runnable() {
                    @Override
                    public void run() { hide(wm); }
                }).start();
            }
        }, SHOW_MS);
    }

    static void hide(WindowManager wm) {
        if (current == null) return;
        try { wm.removeView(current); } catch (RuntimeException ignored) { }
        current = null;
    }

    /** Balao laranja com relogio e o numero de minutos (a crianca ainda nao le: o numero e a voz bastam). */
    static final class Bubble extends View {
        private final Paint body = new Paint(Paint.ANTI_ALIAS_FLAG), shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint face = new Paint(Paint.ANTI_ALIAS_FLAG), hand = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint big = new Paint(Paint.ANTI_ALIAS_FLAG), small = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final int minutes;

        Bubble(Context c, int minutes) {
            super(c);
            this.minutes = minutes;
            body.setColor(Theme.ORANGE);
            shadow.setColor(Theme.ORANGE_DARK);
            face.setColor(Theme.WHITE);
            hand.setColor(Theme.ORANGE_DARK);
            hand.setStrokeCap(Paint.Cap.ROUND);
            hand.setStrokeWidth(Theme.dp(c, 5));
            big.setColor(Theme.WHITE);
            big.setTypeface(Theme.BOLD);
            small.setColor(Theme.WHITE);
            small.setTypeface(Theme.BOLD);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), d = h * 0.07f, rad = (h - d) / 2f;
            r.set(0, d, w, h);
            c.drawRoundRect(r, rad, rad, shadow);
            r.set(0, 0, w, h - d);
            c.drawRoundRect(r, rad, rad, body);
            // relogio
            float cx = rad, cy = rad, cr = rad * 0.72f;
            c.drawCircle(cx, cy, cr, face);
            c.drawLine(cx, cy, cx, cy - cr * 0.62f, hand);
            c.drawLine(cx, cy, cx + cr * 0.45f, cy + cr * 0.12f, hand);
            c.drawCircle(cx, cy, hand.getStrokeWidth() * 0.8f, hand);
            // numero grande + texto (para o adulto por perto)
            big.setTextSize(rad * 1.05f);
            String n = String.valueOf(minutes);
            float tx = rad * 2.1f;
            c.drawText(n, tx, cy + big.getTextSize() * 0.36f, big);
            small.setTextSize(rad * 0.42f);
            float sx = tx + big.measureText(n) + rad * 0.25f;
            c.drawText(br.aninhaos.app.core.L.t("minutinhos", "minutes"), sx, cy - rad * 0.04f, small);
            c.drawText(br.aninhaos.app.core.L.t("para descansar", "until rest time"), sx, cy + rad * 0.44f, small);
            Icons.star(c, w - rad * 0.55f, rad * 0.5f, rad * 0.22f, Theme.YELLOW);
        }
    }
}
