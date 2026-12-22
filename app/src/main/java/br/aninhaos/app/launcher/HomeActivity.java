package br.aninhaos.app.launcher;

import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import br.aninhaos.app.core.Icons;
import br.aninhaos.app.core.KidActivity;
import br.aninhaos.app.core.Theme;
import br.aninhaos.app.core.Widgets;
import br.aninhaos.app.library.GamesActivity;
import br.aninhaos.app.lock.BedtimeActivity;
import br.aninhaos.app.lock.LockService;
import br.aninhaos.app.media.MediaActivity;
import br.aninhaos.app.parental.PinActivity;

/**
 * Tela inicial (HOME). 3 cards grandes, sem rolagem: Jogos, Camera, Fotos e filmes.
 * Botao dos responsaveis: discreto, exige segurar 2 s.
 * Abertura animada (v0.8.0, {@link OpeningView}): uma vez por boot, na primeira Home depois de ligar.
 */
public class HomeActivity extends KidActivity {
    private static final long HOLD_MS = 2000;
    private static boolean splashShown;
    private static final int ROOT_ID = 0x7f0a0a01;

    private TextView lowBattery;
    private View[] tiles;
    private boolean splashing;
    /** QA: adb shell am start -n br.aninhaos.app/.launcher.HomeActivity --ez boas_vindas true */
    static final String EXTRA_WELCOME = "boas_vindas";
    private View lockView;
    private boolean welcoming;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        // Ao acordar o tablet, a Home aparece por cima da tela "deslize para desbloquear" (sem senha)
        // e a dispensa: a crianca cai direto no Aninha OS. Nao afeta bloqueio com senha/PIN do Android.
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | android.view.WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);
        LockService.start(this); // tela de bloqueio Aninha (idempotente)
        FrameLayout root = new FrameLayout(this);
        root.setId(ROOT_ID);
        root.addView(new Widgets.Sky(this), match());

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, match());

        // Barra superior: cadeado (responsaveis) | relogio + bateria
        FrameLayout top = new FrameLayout(this);
        int topH = Theme.dp(this, 56);
        col.addView(top, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, topH));

        View lock = new View(this) {
            final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override
            protected void onDraw(Canvas c) {
                bg.setColor(isPressed() ? Theme.GREY_DARK : 0x33B3AFA9);
                float r = Math.min(getWidth(), getHeight()) / 2f;
                c.drawCircle(getWidth() / 2f, getHeight() / 2f, r, bg);
                Icons.draw(c, Icons.Kind.LOCK, getWidth() / 2f, getHeight() / 2f, r * 1.1f, 0x88FFFFFF, 0);
            }
            @Override
            public void setPressed(boolean p) { super.setPressed(p); invalidate(); }
        };
        int lockSize = Theme.dp(this, 40);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(lockSize, lockSize, Gravity.START | Gravity.CENTER_VERTICAL);
        lp.leftMargin = Theme.dp(this, 14);
        top.addView(lock, lp);
        lockView = lock;
        Widgets.setHoldListener(lock, HOLD_MS, new Runnable() {
            @Override
            public void run() {
                startActivity(new Intent(HomeActivity.this, PinActivity.class));
            }
        });

        Widgets.Status status = new Widgets.Status(this);
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(Theme.dp(this, 200), Theme.dp(this, 30), Gravity.END | Gravity.CENTER_VERTICAL);
        sp.rightMargin = Theme.dp(this, 16);
        top.addView(status, sp);
        status.setListener(new Widgets.Status.Listener() {
            @Override
            public void onBattery(int level, boolean charging) {
                if (lowBattery != null) lowBattery.setVisibility(level >= 0 && level <= 15 && !charging ? View.VISIBLE : View.GONE);
            }
        });

        // Cards
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        int pad = Theme.dp(this, 26);
        row.setPadding(pad, Theme.dp(this, 6), pad, Theme.dp(this, 18));
        col.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        View t1 = tile(Theme.ORANGE, Theme.ORANGE_DARK, Icons.Kind.GAMES, br.aninhaos.app.core.L.t("Jogos", "Games"), GamesActivity.class);
        // Camera desativada a pedido da familia (2026-11-28); no lugar, a Hora de dormir
        View t2 = tile(0xFF7C83C9, 0xFF5A61A8, Icons.Kind.MOON, br.aninhaos.app.core.L.t("Hora de dormir", "Bedtime"), BedtimeActivity.class);
        View t3 = tile(Theme.LILAC, Theme.LILAC_DARK, Icons.Kind.MEDIA, br.aninhaos.app.core.L.t("Fotos e filmes", "Photos & videos"), MediaActivity.class);
        row.addView(t1, weight());
        row.addView(t2, weight());
        row.addView(t3, weight());
        tiles = new View[]{t1, t2, t3};

        // Aviso de bateria fraca (a SystemUI estara desativada na Fase 9)
        lowBattery = new TextView(this);
        lowBattery.setText(br.aninhaos.app.core.L.t("Bateria fraca — chame um adulto para carregar", "Low battery — ask a grown-up to charge it"));
        lowBattery.setTextColor(Theme.WHITE);
        lowBattery.setTypeface(Theme.BOLD);
        lowBattery.setTextSize(18);
        lowBattery.setGravity(Gravity.CENTER);
        lowBattery.setBackgroundColor(Theme.RED_SOFT);
        lowBattery.setVisibility(View.GONE);
        col.addView(lowBattery, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(this, 40)));

        setContentView(root);
        maybeShowSplash(root);
        if (!splashing) maybeShowWelcome(root);
        if (!splashing) Widgets.popIn(tiles);
    }

    private View tile(int color, int dark, Icons.Kind icon, String label, final Class<?> target) {
        Widgets.Tile t = new Widgets.Tile(this, color, dark, icon, label);
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(HomeActivity.this, target));
            }
        });
        return t;
    }

    private LinearLayout.LayoutParams weight() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        int m = Theme.dp(this, 12);
        p.setMargins(m, m, m, m);
        return p;
    }

    private static FrameLayout.LayoutParams match() {
        return new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    /** QA pelo adb: am start -n br.aninhaos.app/.launcher.HomeActivity --ez abertura true */
    static final String EXTRA_OPENING = "abertura";

    /** Identidade do boot atual (muda a cada vez que o tablet liga). */
    static String bootId() {
        java.io.BufferedReader in = null;
        try {
            in = new java.io.BufferedReader(new java.io.FileReader("/proc/sys/kernel/random/boot_id"));
            String id = in.readLine();
            if (id != null && id.trim().length() > 0) return id.trim();
        } catch (java.io.IOException | RuntimeException ignored) {
        } finally {
            if (in != null) try { in.close(); } catch (java.io.IOException ignored) { }
        }
        return Opening.fallbackBootId(System.currentTimeMillis(), SystemClock.elapsedRealtime());
    }

    private void maybeShowSplash(final FrameLayout root) {
        boolean forced = getIntent() != null && getIntent().getBooleanExtra(EXTRA_OPENING, false);
        if (forced) getIntent().removeExtra(EXTRA_OPENING);
        android.content.SharedPreferences sp = getSharedPreferences("aninha_abertura", MODE_PRIVATE);
        String boot = bootId();
        if (!forced && (splashShown || !Opening.shouldShow(boot, sp.getString("boot", null)))) return;
        sp.edit().putString("boot", boot).apply();
        br.aninhaos.app.core.AppLog.i("abertura: mostrando" + (forced ? " (adb)" : "") + ", ligado ha "
                + (SystemClock.elapsedRealtime() / 1000) + " s");
        showOpening(root);
    }

    private void showOpening(final FrameLayout root) {
        splashShown = true;
        splashing = true;
        final OpeningView v = new OpeningView(this);
        root.addView(v, match());
        v.setOnDone(new OpeningView.Done() {
            @Override
            public void run() {
                v.animate().alpha(0f).setDuration(Opening.FADE_MS).withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        root.removeView(v);
                        v.release();
                        splashing = false;
                        Widgets.popIn(tiles);
                        maybeShowWelcome(root);
                    }
                });
            }
        });
    }

    /**
     * Primeira vez que o sistema liga (v0.9.0): aviso bilingue de como abrir a Area dos pais. Depois da abertura,
     * com o cadeado ja no lugar (precisa do layout pronto para saber onde ele esta).
     */
    private void maybeShowWelcome(final FrameLayout root) {
        boolean forced = getIntent() != null && getIntent().getBooleanExtra(EXTRA_WELCOME, false);
        if (forced) getIntent().removeExtra(EXTRA_WELCOME);
        if (welcoming || (!forced && br.aninhaos.app.core.Prefs.welcomeSeen(this))) return;
        welcoming = true;
        root.post(new Runnable() {
            @Override
            public void run() {
                int[] a = new int[2], b = new int[2];
                lockView.getLocationInWindow(a);
                root.getLocationInWindow(b);
                float r = lockView.getWidth() / 2f;
                final WelcomeView v = new WelcomeView(HomeActivity.this, a[0] - b[0] + r, a[1] - b[1] + r, r);
                root.addView(v, match());
                br.aninhaos.app.core.AppLog.i("boas-vindas: mostrando aviso da Area dos pais");
                v.setOnDone(new WelcomeView.Done() {
                    @Override
                    public void run() {
                        br.aninhaos.app.core.Prefs.setWelcomeSeen(HomeActivity.this);
                        v.animate().alpha(0f).setDuration(300).withEndAction(new Runnable() {
                            @Override
                            public void run() {
                                root.removeView(v);
                                welcoming = false;
                            }
                        });
                    }
                });
            }
        });
    }

    /** HOME: o botao Voltar nao faz nada aqui. */
    @Override
    public void onBackPressed() { }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent); // tecla Home com o launcher ja aberto: permanece na Home
        if (intent != null && intent.getBooleanExtra(EXTRA_OPENING, false) && !splashing) { // QA pelo adb
            splashShown = false;
            View root = findViewById(ROOT_ID);
            if (root instanceof FrameLayout) showOpening((FrameLayout) root);
        } else if (intent != null && intent.getBooleanExtra(EXTRA_WELCOME, false)) {
            setIntent(intent);
            View root = findViewById(ROOT_ID);
            if (root instanceof FrameLayout && !splashing) maybeShowWelcome((FrameLayout) root);
        }
    }
}
