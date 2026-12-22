package br.aninhaos.app.lock;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;

import br.aninhaos.app.core.AppLog;
import br.aninhaos.app.core.Icons;
import br.aninhaos.app.core.KidActivity;
import br.aninhaos.app.core.Theme;
import br.aninhaos.app.core.Widgets;
import br.aninhaos.app.parental.PinActivity;

/**
 * "Hora de descansar" (B1): o tempo de uso acabou. Bloqueia tudo ate o PIN dos responsaveis.
 * - Tarefa propria (singleInstance), fora dos recentes, aparece por cima do bloqueio.
 * - Voltar nao sai; Home/recentes: a HomeActivity e o LockService relancam esta tela.
 * - Cadeado discreto (segurar 2 s) -> PIN -> nova sessao com o mesmo limite.
 */
public class TimeUpActivity extends KidActivity {
    private static final long HOLD_MS = 2000;
    private static WeakReference<TimeUpActivity> open = new WeakReference<>(null);
    static volatile boolean resumed;

    /** Abre (ou traz para frente) a tela de descanso. */
    public static void show(Context c) {
        try {
            Intent i = new Intent(c, TimeUpActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION
                    | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
            c.startActivity(i);
        } catch (RuntimeException e) {
            AppLog.w("abrir tela de descanso", e);
        }
    }

    /** Chamado depois do PIN: fecha a tela se estiver aberta em segundo plano. */
    public static void dismiss() {
        new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                TimeUpActivity a = open.get();
                if (a != null && !a.isFinishing()) a.finish();
            }
        });
    }

    @Override
    protected boolean respectsTimeLimit() { return false; }

    @Override
    protected boolean wantsMusic() { return false; }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        open = new WeakReference<>(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);

        FrameLayout root = new FrameLayout(this);
        root.addView(new LockActivity.Backdrop(this, true), match());
        Widgets.Sky sky = new Widgets.Sky(this);
        sky.setBackgroundColor(0x00000000);
        root.addView(sky, match());

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        View art = new Sleepy(this);
        int s = Theme.dp(this, 230);
        col.addView(art, new LinearLayout.LayoutParams(s, s));
        TextView t = new TextView(this);
        t.setText(br.aninhaos.app.core.L.t("Hora de descansar!", "Time to rest!"));
        t.setTextSize(44);
        t.setTypeface(Theme.BOLD);
        t.setTextColor(Theme.WHITE);
        t.setGravity(Gravity.CENTER);
        t.setShadowLayer(Theme.dp(this, 3), 0, Theme.dp(this, 2), 0x55000000);
        col.addView(t);
        TextView sub = new TextView(this);
        sub.setText(br.aninhaos.app.core.L.t("Chame um adulto para brincar mais tarde.", "Call a grown-up to play again later."));
        sub.setTextSize(20);
        sub.setTextColor(0xEEFFFFFF);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, Theme.dp(this, 8), 0, 0);
        col.addView(sub);
        root.addView(col, match());

        // Cadeado dos responsaveis (mesmo gesto da Home: segurar 2 s)
        View lock = new View(this) {
            final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override
            protected void onDraw(Canvas c) {
                bg.setColor(isPressed() ? 0x66FFFFFF : 0x26FFFFFF);
                float r = Math.min(getWidth(), getHeight()) / 2f;
                c.drawCircle(getWidth() / 2f, getHeight() / 2f, r, bg);
                Icons.draw(c, Icons.Kind.LOCK, getWidth() / 2f, getHeight() / 2f, r * 1.1f, 0x99FFFFFF, 0);
            }
            @Override
            public void setPressed(boolean p) { super.setPressed(p); invalidate(); }
        };
        int ls = Theme.dp(this, 44);
        FrameLayout.LayoutParams llp = new FrameLayout.LayoutParams(ls, ls, Gravity.TOP | Gravity.START);
        llp.leftMargin = Theme.dp(this, 16);
        llp.topMargin = Theme.dp(this, 14);
        root.addView(lock, llp);
        Widgets.setHoldListener(lock, HOLD_MS, new Runnable() {
            @Override
            public void run() {
                Intent i = new Intent(TimeUpActivity.this, PinActivity.class);
                i.putExtra(PinActivity.EXTRA_MODE, PinActivity.MODE_RELEASE);
                startActivity(i);
            }
        });
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!ScreenTime.isBlocked(this)) { finish(); return; } // liberado (PIN) ou limite desligado
        resumed = true;
    }

    @Override
    protected void onPause() {
        resumed = false;
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (open.get() == this) open = new WeakReference<>(null);
        super.onDestroy();
    }

    @Override
    public void onBackPressed() { }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_SEARCH) return true;
        return super.onKeyDown(keyCode, event);
    }

    private static FrameLayout.LayoutParams match() {
        return new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    /** Lua crescente sonolenta com "zzz" (desenho proprio). Recorte da lua com DST_OUT: sem "disco" sobre o degrade. */
    static final class Sleepy extends View {
        private final Paint moon = new Paint(Paint.ANTI_ALIAS_FLAG), cut = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint z = new Paint(Paint.ANTI_ALIAS_FLAG), eye = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.RectF arc = new android.graphics.RectF();
        private float t;

        Sleepy(Context c) {
            super(c);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null); // xfermode do recorte (view pequena: custo baixo)
            moon.setColor(0xFFFFF4C9);
            cut.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_OUT));
            z.setColor(Theme.WHITE);
            z.setTypeface(Theme.BOLD);
            eye.setColor(0xFFB89B5E);
            eye.setStyle(Paint.Style.STROKE);
            eye.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), s = Math.min(w, h);
            float mx = w * 0.40f, my = h * 0.56f, mr = s * 0.34f;
            int sc = c.saveLayer(0, 0, w, h, null, Canvas.ALL_SAVE_FLAG);
            c.drawCircle(mx, my, mr, moon);
            c.drawCircle(mx + mr * 0.55f, my - mr * 0.35f, mr * 0.82f, cut);
            c.restoreToCount(sc);
            // olhinho fechado na parte larga da lua
            eye.setStrokeWidth(s * 0.022f);
            arc.set(mx - mr * 0.62f, my - mr * 0.02f, mx - mr * 0.30f, my + mr * 0.22f);
            c.drawArc(arc, 20, 140, false, eye);
            t += 0.016f;
            for (int i = 0; i < 3; i++) {
                float ph = (t * 0.5f + i / 3f) % 1f;
                z.setAlpha((int) (255 * Math.sin(ph * Math.PI)));
                z.setTextSize(s * (0.11f + 0.05f * i));
                c.drawText("z", w * (0.62f + 0.10f * i), h * (0.40f - 0.13f * i) - ph * s * 0.05f, z);
            }
            postInvalidateDelayed(40);
        }
    }
}
