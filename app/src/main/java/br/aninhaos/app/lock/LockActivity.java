package br.aninhaos.app.lock;

import android.animation.ValueAnimator;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.BatteryManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import br.aninhaos.app.core.L;
import br.aninhaos.app.core.AppLog;
import br.aninhaos.app.core.Icons;
import br.aninhaos.app.core.KidActivity;
import br.aninhaos.app.core.Sound;
import br.aninhaos.app.core.Theme;
import br.aninhaos.app.core.Widgets;

/**
 * Tela de bloqueio no estilo Aninha OS: ceu de dia/noite conforme a hora, relogio grande,
 * saudacao e "arraste a estrela ate a casinha" para entrar. Sem senha (o PIN e so dos responsaveis).
 * Abre numa tarefa propria (singleInstance): ao desbloquear, volta exatamente para onde a crianca estava.
 */
public class LockActivity extends KidActivity {

    private TextView clock, date, greeting, battery;
    private StarSlider slider;
    private FrameLayout root;
    private boolean leaving;

    /** Chamado pelo LockService quando a tela apaga. */
    public static void show(Context c) {
        try {
            Intent i = new Intent(c, LockActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION
                    | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
            c.startActivity(i);
        } catch (RuntimeException e) {
            AppLog.w("abrir tela de bloqueio", e);
        }
    }

    private final BroadcastReceiver tick = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_BATTERY_CHANGED.equals(i.getAction())) updateBattery(i);
            else updateTime();
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        // Se o Android ainda tiver o bloqueio dele (ex.: servico recem-criado), a tela Aninha
        // aparece por cima e o dispensa - so funciona para bloqueio SEM senha.
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);

        root = new FrameLayout(this);
        boolean night = isNight();
        root.addView(new Backdrop(this, night), match());
        Widgets.Sky sky = new Widgets.Sky(this);
        sky.setBackgroundColor(0x00000000);
        root.addView(sky, match());

        // Sol ou lua no canto
        final int top = night ? Backdrop.NIGHT_TOP : Backdrop.DAY_TOP;
        final Icons.Kind astro = night ? Icons.Kind.MOON : Icons.Kind.SUN;
        View astroView = new View(this) {
            @Override
            protected void onDraw(Canvas c) {
                Icons.draw(c, astro, getWidth() / 2f, getHeight() / 2f, getWidth(), astro == Icons.Kind.SUN ? 0xFFFFD45C : 0xFFFFF4C9, top);
            }
        };
        int as = Theme.dp(this, 110);
        FrameLayout.LayoutParams alp = new FrameLayout.LayoutParams(as, as, Gravity.TOP | Gravity.START);
        alp.leftMargin = Theme.dp(this, 30);
        alp.topMargin = Theme.dp(this, 18);
        root.addView(astroView, alp);
        spin(astroView, night);

        // Relogio, data e saudacao
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setGravity(Gravity.CENTER_HORIZONTAL);
        clock = text(104, true);
        date = text(26, false);
        greeting = text(24, true);
        greeting.setPadding(0, Theme.dp(this, 6), 0, 0);
        texts.addView(clock);
        texts.addView(date);
        texts.addView(greeting);
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        tlp.topMargin = Theme.dp(this, 36);
        root.addView(texts, tlp);

        battery = text(16, true);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
        blp.topMargin = Theme.dp(this, 14);
        blp.rightMargin = Theme.dp(this, 20);
        root.addView(battery, blp);

        // Deslizador
        slider = new StarSlider(this);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(Theme.dp(this, 600), Theme.dp(this, 104), Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
        slp.bottomMargin = Theme.dp(this, 34);
        root.addView(slider, slp);
        slider.setListener(new Runnable() {
            @Override
            public void run() { unlock(); }
        });

        setContentView(root);
    }

    private static boolean isNight() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return h >= 19 || h < 6;
    }

    private void spin(View v, boolean night) {
        ValueAnimator a = night ? ValueAnimator.ofFloat(-8f, 8f) : ValueAnimator.ofFloat(0f, 360f);
        final View target = v;
        a.setDuration(night ? 4000 : 40000);
        a.setRepeatCount(ValueAnimator.INFINITE);
        a.setRepeatMode(night ? ValueAnimator.REVERSE : ValueAnimator.RESTART);
        a.setInterpolator(night ? new android.view.animation.AccelerateDecelerateInterpolator() : new android.view.animation.LinearInterpolator());
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator va) { target.setRotation((Float) va.getAnimatedValue()); }
        });
        a.start();
    }

    private TextView text(float sp, boolean bold) {
        TextView t = new TextView(this);
        t.setTextColor(Theme.WHITE);
        t.setTextSize(sp);
        t.setTypeface(bold ? Theme.BOLD : Theme.REGULAR);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setShadowLayer(Theme.dp(this, 3), 0, Theme.dp(this, 2), 0x55000000);
        return t;
    }

    private void updateTime() {
        Date now = new Date();
        clock.setText(new SimpleDateFormat(L.en() ? "h:mm" : "HH:mm", L.locale()).format(now));
        String d = new SimpleDateFormat(L.en() ? "EEEE, MMMM d" : "EEEE, d 'de' MMMM", L.locale()).format(now);
        date.setText(d.isEmpty() ? d : Character.toUpperCase(d.charAt(0)) + d.substring(1));
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        br.aninhaos.app.core.Family fam = br.aninhaos.app.core.Family.get(this);
        greeting.setText(fam.greet(h >= 5 && h < 12 ? L.t("Bom dia", "Good morning") : h >= 12 && h < 18 ? L.t("Boa tarde", "Good afternoon")
                : L.t("Boa noite", "Good night"), "!"));
    }

    private void updateBattery(Intent i) {
        int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        if (level < 0 || scale <= 0) { battery.setText(""); return; }
        int pct = level * 100 / scale;
        boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL;
        battery.setText((charging ? L.t("Carregando ", "Charging ") : L.t("Bateria ", "Battery ")) + pct + "%");
        battery.setTextColor(!charging && pct <= 15 ? Theme.RED_SOFT : Theme.WHITE);
    }

    @Override
    protected boolean wantsMusic() { return false; } // silencio ao acordar o tablet

    @Override
    protected boolean respectsTimeLimit() { return false; } // a tela de descanso vem por cima (LockService)

    @Override
    protected void onResume() {
        super.onResume();
        leaving = false;
        root.setAlpha(1f);
        slider.reset();
        updateTime();
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        f.addAction(Intent.ACTION_BATTERY_CHANGED);
        Intent sticky = registerReceiver(tick, f);
        if (sticky != null) updateBattery(sticky);
    }

    @Override
    protected void onPause() {
        try { unregisterReceiver(tick); } catch (RuntimeException ignored) { }
        slider.reset();
        super.onPause();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        slider.reset();
    }

    private void unlock() {
        if (leaving) return;
        leaving = true;
        Sound.get(this).play(Sound.WIN);
        root.animate().alpha(0f).setDuration(260).withEndAction(new Runnable() {
            @Override
            public void run() {
                finish();
                overridePendingTransition(0, 0);
            }
        }).start();
    }

    /** Voltar nao sai da tela de bloqueio. */
    @Override
    public void onBackPressed() { }

    private static FrameLayout.LayoutParams match() {
        return new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    /** Degrade do ceu: azul de dia, lilas/anil a noite, terminando em pessego. */
    static class Backdrop extends View {
        static final int DAY_TOP = 0xFF8EC5F0, DAY_BOTTOM = 0xFFFCD9B8;
        static final int NIGHT_TOP = 0xFF4E5AA6, NIGHT_BOTTOM = 0xFFC9B3EC;
        private final Paint p = new Paint();
        private final boolean night;

        Backdrop(Context c, boolean night) { super(c); this.night = night; }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            p.setShader(new LinearGradient(0, 0, 0, h, night ? NIGHT_TOP : DAY_TOP, night ? NIGHT_BOTTOM : DAY_BOTTOM, Shader.TileMode.CLAMP));
        }

        @Override
        protected void onDraw(Canvas c) { c.drawRect(0, 0, getWidth(), getHeight(), p); }
    }

    /**
     * Trilho com a estrela (puxador) e a casinha (destino).
     * Conta como desbloqueio ao chegar a 85% do caminho - pelo MOVE, nao pelo UP: no 4.2 o
     * "input swipe" manda o UP com a coordenada inicial (mesmo cuidado do ViewerActivity).
     * Toque simples na estrela: ela "da um pulinho" para a direita, mostrando o que fazer.
     */
    static class StarSlider extends View {
        private static final float UNLOCK_AT = 0.85f;
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint trackLine = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint knob = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint knobShadow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint target = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint hint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private float progress;   // 0..1
        private float pulse = 1f; // respiracao da estrela parada
        private float chevronPhase;
        private boolean dragging, done;
        private float grabOffset;
        private Runnable listener;
        private ValueAnimator back, idle;

        StarSlider(Context c) {
            super(c);
            track.setColor(0xD9FFFFFF); // quase opaco: nuvens passando atras nao apagam a dica
            trackLine.setColor(0xFFFFFFFF);
            trackLine.setStyle(Paint.Style.STROKE);
            trackLine.setStrokeWidth(Theme.dp(c, 3));
            knob.setColor(Theme.ORANGE);
            knobShadow.setColor(Theme.ORANGE_DARK);
            target.setColor(Theme.ORANGE_LIGHT);
            hint.setColor(Theme.ORANGE_DARK);
            hint.setTextSize(Theme.dp(c, 24));
            hint.setTypeface(Theme.BOLD);
            hint.setTextAlign(Paint.Align.CENTER);
        }

        void setListener(Runnable r) { listener = r; }

        void reset() {
            if (back != null) back.cancel();
            dragging = false;
            done = false;
            progress = 0f;
            invalidate();
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            idle = ValueAnimator.ofFloat(0f, 1f);
            idle.setDuration(1400);
            idle.setRepeatCount(ValueAnimator.INFINITE);
            idle.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator va) {
                    float t = (Float) va.getAnimatedValue();
                    pulse = 1f + 0.06f * (float) Math.sin(t * 2 * Math.PI);
                    chevronPhase = t;
                    if (!dragging) invalidate();
                }
            });
            idle.start();
        }

        @Override
        protected void onDetachedFromWindow() {
            if (idle != null) idle.cancel();
            if (back != null) back.cancel();
            super.onDetachedFromWindow();
        }

        private float radius() { return getHeight() / 2f - Theme.dp(getContext(), 6); }
        private float minX() { return getHeight() / 2f; }
        private float maxX() { return getWidth() - getHeight() / 2f; }
        private float knobX() { return minX() + (maxX() - minX()) * progress; }

        @Override
        protected void onDraw(Canvas c) {
            float h = getHeight(), w = getWidth(), cy = h / 2f, r = radius();
            rect.set(0, 0, w, h);
            c.drawRoundRect(rect, cy, cy, track);
            rect.inset(trackLine.getStrokeWidth() / 2f, trackLine.getStrokeWidth() / 2f);
            c.drawRoundRect(rect, cy, cy, trackLine);

            // destino: casinha
            float tx = maxX();
            c.drawCircle(tx, cy, r, target);
            Icons.draw(c, Icons.Kind.HOME, tx, cy, r * 1.15f, Theme.ORANGE_DARK, 0);

            // dica com setinhas que "andam" (some conforme a estrela avanca)
            int alpha = Math.max(0, (int) (255 * (1f - progress * 2.2f)));
            if (alpha > 0) {
                hint.setAlpha(alpha);
                c.drawText(L.t("arraste a estrela", "drag the star"), w / 2f, cy + hint.getTextSize() * 0.36f, hint);
                float baseX = w / 2f + hint.measureText(L.t("arraste a estrela", "drag the star")) / 2f + Theme.dp(getContext(), 18);
                for (int i = 0; i < 3; i++) {
                    float phase = (chevronPhase + i / 3f) % 1f;
                    int a = (int) (alpha * (0.25f + 0.75f * (float) Math.sin(phase * Math.PI)));
                    Icons.draw(c, Icons.Kind.RIGHT, baseX + i * Theme.dp(getContext(), 20), cy, r * 0.55f, (a << 24) | (Theme.ORANGE_DARK & 0x00FFFFFF), 0);
                }
            }

            // estrela
            float kx = knobX();
            float kr = r * (dragging ? 1.06f : pulse);
            c.drawCircle(kx, cy + Theme.dp(getContext(), 3), kr, knobShadow);
            c.drawCircle(kx, cy, kr, knob);
            Icons.star(c, kx, cy, kr * 0.62f, Theme.WHITE);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (done) return true;
            float x = e.getX();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: {
                    float kx = knobX();
                    // area de toque generosa: dedinho pequeno, mira imprecisa
                    if (Math.abs(x - kx) > radius() * 1.6f) return false;
                    if (back != null) back.cancel();
                    dragging = true;
                    grabOffset = x - kx;
                    Sound.get(getContext()).play(Sound.TAP);
                    getParent().requestDisallowInterceptTouchEvent(true);
                    invalidate();
                    return true;
                }
                case MotionEvent.ACTION_MOVE: {
                    if (!dragging) return false;
                    float span = maxX() - minX();
                    progress = Math.max(0f, Math.min(1f, (x - grabOffset - minX()) / span));
                    if (progress >= UNLOCK_AT) finishSlide();
                    invalidate();
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: {
                    if (!dragging) return false;
                    dragging = false;
                    if (progress < 0.05f && e.getActionMasked() == MotionEvent.ACTION_UP) nudge();
                    else springBack();
                    return true;
                }
                default:
                    return true;
            }
        }

        private void finishSlide() {
            done = true;
            dragging = false;
            animateTo(1f, 120, null, new Runnable() {
                @Override
                public void run() { if (listener != null) listener.run(); }
            });
        }

        private void springBack() {
            animateTo(0f, 420, new android.view.animation.OvershootInterpolator(1.6f), null);
        }

        /** Toque sem arrastar: a estrela vai um pouquinho e volta, ensinando o gesto. */
        private void nudge() {
            if (back != null) back.cancel();
            back = ValueAnimator.ofFloat(0f, 0.22f, 0f);
            back.setDuration(700);
            back.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator va) { progress = (Float) va.getAnimatedValue(); invalidate(); }
            });
            back.start();
        }

        private void animateTo(float to, long ms, android.animation.TimeInterpolator interp, final Runnable end) {
            if (back != null) back.cancel();
            back = ValueAnimator.ofFloat(progress, to);
            back.setDuration(ms);
            if (interp != null) back.setInterpolator(interp);
            back.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator va) { progress = (Float) va.getAnimatedValue(); invalidate(); }
            });
            if (end != null) back.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator a) { end.run(); }
            });
            back.start();
        }
    }
}
