package br.aninhaos.app.core;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Componentes visuais desenhados em codigo. */
public final class Widgets {
    private Widgets() {}

    /** Card grande com sombra, icone e rotulo. Afunda ao toque (feedback para a crianca). */
    public static class Tile extends View {
        private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint body = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private Icons.Kind icon;
        private Drawable drawable; // icone de app (biblioteca de jogos)
        private Bitmap bitmap;     // miniatura (galeria)
        private String text;
        private int iconColor = Theme.WHITE;
        private int accent;
        private boolean pressed;
        private boolean dimmed;
        private Icons.Kind badge;
        private boolean plate; // icone de app sobre "plaquinha" branca (padrao visual dos jogos por APK)
        private final Paint plateP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint plateSh = new Paint(Paint.ANTI_ALIAS_FLAG);

        public Tile(Context c, int color, int dark, Icons.Kind icon, String text) {
            super(c);
            this.icon = icon;
            this.text = text;
            this.accent = color;
            body.setColor(color);
            shadow.setColor(dark);
            label.setColor(Theme.WHITE);
            label.setTypeface(Theme.BOLD);
            label.setTextAlign(Paint.Align.CENTER);
            setClickable(true);
        }

        private boolean tapSound = true;

        public void setTapSound(boolean on) { tapSound = on; }

        @Override
        public boolean performClick() {
            if (tapSound) Sound.get(getContext()).play(Sound.TAP);
            animate().scaleX(0.94f).scaleY(0.94f).setDuration(70).withEndAction(new Runnable() {
                @Override
                public void run() { animate().scaleX(1f).scaleY(1f).setDuration(140).setInterpolator(new android.view.animation.OvershootInterpolator(3f)).start(); }
            }).start();
            return super.performClick();
        }

        public void setDrawable(Drawable d) { this.drawable = d; invalidate(); }

        public void setBitmap(Bitmap b) { this.bitmap = b; invalidate(); }

        public void setText(String t) { this.text = t; invalidate(); }

        public void setLabelColor(int c) { label.setColor(c); invalidate(); }

        public void setDimmed(boolean d) { this.dimmed = d; invalidate(); }

        public void setBadge(Icons.Kind k) { this.badge = k; invalidate(); }

        /** Icone (drawable ou bitmap) centralizado numa plaquinha branca arredondada, sem cortar. */
        public void setPlate(boolean on) {
            plate = on;
            plateP.setColor(Theme.WHITE);
            plateSh.setColor(0x33000000);
            invalidate();
        }

        public void setColors(int color, int dark) { body.setColor(color); shadow.setColor(dark); accent = color; invalidate(); }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: pressed = true; invalidate(); break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: pressed = false; invalidate(); break;
                default: break;
            }
            return super.onTouchEvent(e);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            float depth = Math.max(4f, h * 0.035f);
            float off = pressed ? depth : 0f;
            float rad = Math.min(w, h) * 0.14f;
            r.set(0, depth, w, h);
            c.drawRoundRect(r, rad, rad, shadow);
            r.set(0, off, w, h - depth + off);
            c.drawRoundRect(r, rad, rad, body);

            boolean hasText = text != null && text.length() > 0;
            float contentH = r.height() * (hasText ? 0.78f : 1f);
            float cx = w / 2f, cy = r.top + contentH / 2f;
            float s = Math.min(w, contentH) * (hasText ? 0.72f : 0.82f);
            if (plate && (bitmap != null || drawable != null)) {
                float ps = s * 1.02f, pr = ps * 0.24f;
                RectF pl = new RectF(cx - ps / 2, cy - ps / 2, cx + ps / 2, cy + ps / 2);
                RectF plShadow = new RectF(pl);
                plShadow.offset(0, ps * 0.04f);
                c.drawRoundRect(plShadow, pr, pr, plateSh);
                c.drawRoundRect(pl, pr, pr, plateP);
                float is = ps * 0.80f;
                RectF dst = new RectF(cx - is / 2, cy - is / 2, cx + is / 2, cy + is / 2);
                if (bitmap != null) {
                    // BitmapShader + drawRoundRect: cantos arredondados sem clipPath (que a GPU so suporta na API 18+)
                    Paint bp = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
                    android.graphics.BitmapShader sh = new android.graphics.BitmapShader(bitmap,
                            android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP);
                    float sc = Math.max(dst.width() / bitmap.getWidth(), dst.height() / bitmap.getHeight());
                    android.graphics.Matrix m = new android.graphics.Matrix();
                    m.setScale(sc, sc);
                    m.postTranslate(dst.centerX() - bitmap.getWidth() * sc / 2f, dst.centerY() - bitmap.getHeight() * sc / 2f);
                    sh.setLocalMatrix(m);
                    bp.setShader(sh);
                    c.drawRoundRect(dst, pr * 0.8f, pr * 0.8f, bp);
                } else {
                    drawable.setBounds(Math.round(dst.left), Math.round(dst.top), Math.round(dst.right), Math.round(dst.bottom));
                    drawable.draw(c);
                }
            } else if (bitmap != null) {
                float pad = Math.min(w, h) * 0.06f;
                RectF dst = new RectF(pad, r.top + pad, w - pad, r.top + contentH - pad * 0.3f);
                Paint bp = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
                c.save();
                android.graphics.Path clip = new android.graphics.Path();
                clip.addRoundRect(dst, rad * 0.6f, rad * 0.6f, android.graphics.Path.Direction.CW);
                c.clipPath(clip);
                drawCenterCrop(c, bitmap, dst, bp);
                c.restore();
            } else if (drawable != null) {
                int half = Math.round(s / 2f);
                drawable.setBounds(Math.round(cx) - half, Math.round(cy) - half, Math.round(cx) + half, Math.round(cy) + half);
                drawable.draw(c);
            } else if (icon != null) {
                Icons.draw(c, icon, cx, cy, s, iconColor, accent);
            }
            if (badge != null) {
                float br = Math.min(w, h) * 0.13f;
                float bx = w - br * 1.3f, by = r.top + br * 1.3f;
                Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
                bg.setColor(0xCC41414A);
                c.drawCircle(bx, by, br, bg);
                Icons.draw(c, badge, bx + br * 0.08f, by, br * 1.4f, Theme.WHITE, Theme.WHITE);
            }
            if (hasText) {
                label.setTextSize(Math.min(r.height() * 0.13f, w * 0.12f));
                String t = ellipsize(text, label, w * 0.9f);
                c.drawText(t, cx, r.bottom - r.height() * 0.09f, label);
            }
            if (dimmed) {
                Paint d = new Paint(Paint.ANTI_ALIAS_FLAG);
                d.setColor(0x99FFFFFF);
                c.drawRoundRect(r, rad, rad, d);
            }
        }

        private static String ellipsize(String t, Paint p, float max) {
            if (p.measureText(t) <= max) return t;
            String e = "…";
            int n = t.length();
            while (n > 1 && p.measureText(t.substring(0, n) + e) > max) n--;
            return t.substring(0, n) + e;
        }
    }

    public static void drawCenterCrop(Canvas c, Bitmap b, RectF dst, Paint p) {
        float bw = b.getWidth(), bh = b.getHeight();
        float scale = Math.max(dst.width() / bw, dst.height() / bh);
        float sw = dst.width() / scale, sh = dst.height() / scale;
        float sx = (bw - sw) / 2f, sy = (bh - sh) / 2f;
        android.graphics.Rect src = new android.graphics.Rect(Math.round(sx), Math.round(sy), Math.round(sx + sw), Math.round(sy + sh));
        c.drawBitmap(b, src, dst, p);
    }

    /** Botao redondo com icone (voltar, play, setas...). */
    public static class RoundButton extends View {
        private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sh = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Icons.Kind icon;
        private boolean pressed;

        public RoundButton(Context c, int color, int dark, Icons.Kind icon) {
            super(c);
            this.icon = icon;
            bg.setColor(color);
            sh.setColor(dark);
            setClickable(true);
        }

        public void setIcon(Icons.Kind k) { icon = k; invalidate(); }

        @Override
        public boolean performClick() {
            Sound.get(getContext()).play(Sound.TAP);
            return super.performClick();
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) { pressed = true; invalidate(); }
            if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) { pressed = false; invalidate(); }
            return super.onTouchEvent(e);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            float d = Math.max(3f, h * 0.05f);
            float r = Math.min(w, h - d) / 2f;
            c.drawCircle(w / 2f, r + d, r, sh);
            float off = pressed ? d : 0;
            c.drawCircle(w / 2f, r + off, r, bg);
            Icons.draw(c, icon, w / 2f, r + off, r * 1.15f, Theme.WHITE, bg.getColor());
        }
    }

    /**
     * Fundo creme com nuvens que flutuam e estrelas que piscam.
     * Cada elemento e uma View propria animada por ObjectAnimator em camada de hardware:
     * a GPU move bitmaps prontos, a CPU quase nao trabalha (PXA988).
     */
    public static class Sky extends android.widget.FrameLayout {
        private final java.util.List<android.animation.Animator> anims = new java.util.ArrayList<>();

        public Sky(Context c) {
            super(c);
            setBackgroundColor(Theme.BG);
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            if (w == 0 || h == 0 || (w == ow && h == oh)) return;
            post(new Runnable() {
                @Override
                public void run() { build(); }
            });
        }

        private void build() {
            stop();
            removeAllViews();
            int w = getWidth(), h = getHeight();
            cloud(w * 0.03f, h * 0.10f, h * 0.20f, w * 0.06f, 21000);
            cloud(w * 0.70f, h * 0.05f, h * 0.15f, -w * 0.05f, 26000);
            cloud(w * 0.45f, h * 0.80f, h * 0.13f, w * 0.04f, 30000);
            star(w * 0.32f, h * 0.10f, h * 0.05f, Theme.YELLOW, 1900, 0);
            star(w * 0.66f, h * 0.26f, h * 0.036f, Theme.PINK, 2300, 500);
            star(w * 0.92f, h * 0.80f, h * 0.044f, Theme.YELLOW, 2100, 900);
            star(w * 0.06f, h * 0.86f, h * 0.04f, Theme.LILAC, 2600, 300);
            if (getWindowToken() != null) start();
        }

        private void cloud(float x, float y, final float size, float drift, long ms) {
            View v = new View(getContext()) {
                final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                @Override
                protected void onDraw(Canvas c) {
                    p.setColor(0xFFFFFFFF);
                    float r = getHeight() * 0.32f, cx = getWidth() / 2f, cy = getHeight() * 0.5f;
                    c.drawCircle(cx, cy, r, p);
                    c.drawCircle(cx + r * 0.9f, cy + r * 0.2f, r * 0.75f, p);
                    c.drawCircle(cx - r * 0.9f, cy + r * 0.25f, r * 0.65f, p);
                    c.drawRect(cx - r * 0.9f, cy + r * 0.2f, cx + r * 0.9f, cy + r * 0.9f, p);
                }
            };
            v.setLayerType(View.LAYER_TYPE_HARDWARE, null);
            android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(Math.round(size * 2.2f), Math.round(size));
            addView(v, lp);
            v.setX(x);
            v.setY(y);
            android.animation.ObjectAnimator a = android.animation.ObjectAnimator.ofFloat(v, "translationX", x, x + drift);
            a.setDuration(ms);
            a.setRepeatMode(android.animation.ValueAnimator.REVERSE);
            a.setRepeatCount(android.animation.ValueAnimator.INFINITE);
            a.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
            anims.add(a);
        }

        private void star(float x, float y, final float r, final int color, long ms, long delay) {
            View v = new View(getContext()) {
                @Override
                protected void onDraw(Canvas c) { Icons.star(c, getWidth() / 2f, getHeight() / 2f, getWidth() / 2f, color); }
            };
            v.setLayerType(View.LAYER_TYPE_HARDWARE, null);
            int s = Math.round(r * 2);
            addView(v, new android.widget.FrameLayout.LayoutParams(s, s));
            v.setX(x - r);
            v.setY(y - r);
            android.animation.AnimatorSet set = new android.animation.AnimatorSet();
            android.animation.ObjectAnimator sx = android.animation.ObjectAnimator.ofFloat(v, "scaleX", 0.7f, 1.15f);
            android.animation.ObjectAnimator sy = android.animation.ObjectAnimator.ofFloat(v, "scaleY", 0.7f, 1.15f);
            android.animation.ObjectAnimator al = android.animation.ObjectAnimator.ofFloat(v, "alpha", 0.55f, 1f);
            android.animation.ObjectAnimator rot = android.animation.ObjectAnimator.ofFloat(v, "rotation", -12f, 12f);
            for (android.animation.ObjectAnimator o : new android.animation.ObjectAnimator[]{sx, sy, al, rot}) {
                o.setRepeatMode(android.animation.ValueAnimator.REVERSE);
                o.setRepeatCount(android.animation.ValueAnimator.INFINITE);
                o.setDuration(ms);
            }
            set.playTogether(sx, sy, al, rot);
            set.setStartDelay(delay);
            anims.add(set);
        }

        private void start() { for (android.animation.Animator a : anims) if (!a.isStarted()) a.start(); }

        private void stop() { for (android.animation.Animator a : anims) a.cancel(); anims.clear(); }

        @Override
        protected void onAttachedToWindow() { super.onAttachedToWindow(); start(); }

        @Override
        protected void onDetachedFromWindow() { for (android.animation.Animator a : anims) a.cancel(); super.onDetachedFromWindow(); }

        @Override
        protected void onWindowVisibilityChanged(int visibility) {
            super.onWindowVisibilityChanged(visibility);
            // tela escondida (jogo/video aberto): para as animacoes e economiza bateria
            if (visibility == View.VISIBLE) start(); else for (android.animation.Animator a : anims) a.cancel();
        }
    }

    /** Entrada "pulando" de uma lista de views (cards), uma depois da outra. */
    public static void popIn(View... views) {
        long d = 0;
        for (View v : views) {
            v.setScaleX(0.6f);
            v.setScaleY(0.6f);
            v.setAlpha(0f);
            v.animate().scaleX(1f).scaleY(1f).alpha(1f).setStartDelay(d).setDuration(380)
                    .setInterpolator(new android.view.animation.OvershootInterpolator(2.2f)).start();
            d += 90;
        }
    }

    /**
     * Relogio + bateria desenhados pelo Aninha (substituem a barra de status quando a SystemUI
     * for desativada na Fase 9). Atualiza so enquanto visivel.
     */
    public static class Status extends View {
        private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final SimpleDateFormat fmt = new SimpleDateFormat(L.en() ? "h:mm" : "HH:mm", L.locale());
        private final android.graphics.Path bolt = new android.graphics.Path();
        private final Paint pct = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int level = -1;
        private boolean charging;
        /** Cabo ligado (USB do PC, carregador fraco) mesmo quando o sistema diz "descarregando". */
        private boolean plugged;
        /** So para teste pela ponte (AdminProvider, uid do adb): simula "carregando" ate este instante. */
        public static volatile long simulateChargingUntil;
        private final BroadcastReceiver battery = new BroadcastReceiver() {
            @Override
            public void onReceive(Context ctx, Intent i) {
                int l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int s = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                int st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                level = (l >= 0 && s > 0) ? (l * 100 / s) : -1;
                charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL;
                plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
                invalidate();
                if (listener != null) listener.onBattery(level, charging);
            }
        };
        private final Runnable tick = new Runnable() {
            @Override
            public void run() {
                invalidate();
                long now = System.currentTimeMillis();
                handler.postDelayed(this, 60000 - (now % 60000) + 50);
            }
        };

        public interface Listener { void onBattery(int level, boolean charging); }

        private Listener listener;

        public Status(Context c) {
            super(c);
            text.setColor(Theme.TEXT);
            text.setTypeface(Theme.BOLD);
            text.setTextAlign(Paint.Align.RIGHT);
            pct.setColor(Theme.GREEN_DARK);
            pct.setTypeface(Theme.BOLD);
            pct.setTextAlign(Paint.Align.RIGHT);
        }

        public void setListener(Listener l) { listener = l; }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            Intent sticky = getContext().registerReceiver(battery, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (sticky != null) battery.onReceive(getContext(), sticky);
            handler.post(tick);
        }

        @Override
        protected void onDetachedFromWindow() {
            handler.removeCallbacks(tick);
            try { getContext().unregisterReceiver(battery); } catch (IllegalArgumentException ignored) { }
            super.onDetachedFromWindow();
        }

        @Override
        protected void onDraw(Canvas c) {
            float h = getHeight(), w = getWidth();
            text.setTextSize(h * 0.62f);
            float bw = h * 1.1f, bh = h * 0.55f;
            float bx = w - bw - h * 0.25f, by = (h - bh) / 2f;
            // bateria
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(h * 0.08f);
            p.setColor(Theme.TEXT);
            c.drawRoundRect(new RectF(bx, by, bx + bw, by + bh), h * 0.1f, h * 0.1f, p);
            p.setStyle(Paint.Style.FILL);
            c.drawRect(bx + bw, by + bh * 0.3f, bx + bw + h * 0.12f, by + bh * 0.7f, p);
            float tx = bx - h * 0.35f;
            boolean sim = SystemClock.uptimeMillis() < simulateChargingUntil;
            boolean realCharging = charging;
            if (sim) { charging = true; postInvalidateDelayed(500); }
            if (level >= 0) {
                int col = level <= 15 ? Theme.RED_SOFT : (level <= 35 ? Theme.ORANGE : Theme.GREEN_DARK);
                float inset = h * 0.1f, full = bw - inset * 2;
                float frac = Math.max(0.05f, level / 100f);
                if (charging && level < 100) {
                    // carregando: a carga "enche" do nivel atual ate o fim, em loop (1,6 s), em verde
                    col = Theme.GREEN_DARK;
                    float t = (SystemClock.uptimeMillis() % 1600) / 1600f;
                    frac = frac + (1f - frac) * t;
                    postInvalidateDelayed(50);
                } else if (charging) {
                    col = Theme.GREEN_DARK;
                }
                p.setColor(col);
                c.drawRect(bx + inset, by + inset, bx + inset + full * frac, by + bh - inset, p);
                // cabo ligado sem carregar (ex.: USB do computador nao da conta com a tela acesa): raio laranja, parado
                boolean weak = !charging && plugged;
                if (charging || weak) {
                    // raio por cima da bateria + porcentagem ao lado: da para ver de longe que esta carregando
                    bolt.reset();
                    float cx = bx + bw / 2f, cy = by + bh / 2f, k = bh * 0.95f;
                    bolt.moveTo(cx + k * 0.10f, cy - k * 0.55f);
                    bolt.lineTo(cx - k * 0.28f, cy + k * 0.08f);
                    bolt.lineTo(cx - k * 0.02f, cy + k * 0.08f);
                    bolt.lineTo(cx - k * 0.12f, cy + k * 0.55f);
                    bolt.lineTo(cx + k * 0.28f, cy - k * 0.10f);
                    bolt.lineTo(cx + k * 0.02f, cy - k * 0.10f);
                    bolt.close();
                    p.setColor(weak ? 0xFFE58A2E : Theme.WHITE);
                    c.drawPath(bolt, p);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(h * 0.04f);
                    p.setColor(Theme.TEXT);
                    c.drawPath(bolt, p);
                    p.setStyle(Paint.Style.FILL);
                    pct.setColor(weak ? 0xFFD06F12 : Theme.GREEN_DARK);
                    pct.setTextSize(h * 0.55f);
                    String ps = level + "%";
                    c.drawText(ps, tx, h * 0.70f, pct);
                    tx -= pct.measureText(ps) + h * 0.35f;
                }
            }
            c.drawText(fmt.format(new Date()), tx, h * 0.72f, text);
            charging = realCharging;
        }
    }

    /** Toque longo de N ms (botao discreto dos responsaveis). Evita entrada acidental da crianca. */
    public static void setHoldListener(final View v, final long holdMs, final Runnable action) {
        final Handler h = new Handler(Looper.getMainLooper());
        final Runnable fire = new Runnable() {
            @Override
            public void run() {
                v.setPressed(false);
                action.run();
            }
        };
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: h.postDelayed(fire, holdMs); view.setPressed(true); return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL: h.removeCallbacks(fire); view.setPressed(false); return true;
                    default: return true;
                }
            }
        });
    }
}
