package br.aninhaos.app.parental;

import android.app.Activity;
import br.aninhaos.app.core.L;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import br.aninhaos.app.core.Db;
import br.aninhaos.app.core.Theme;
import br.aninhaos.app.core.Widgets;

/**
 * Teclado de PIN (4 digitos).
 * Modos: VERIFY (padrao, abre a area dos responsaveis), CREATE (primeiro uso: digitar 2x),
 * CHANGE (confere o atual e cria um novo).
 */
public class PinActivity extends Activity {
    private static final String KEY_EXIT = "sair", KEY_DEL = "apagar"; // teclas especiais (texto mostrado em L.t)
    public static final String EXTRA_MODE = "mode";
    public static final int MODE_VERIFY = 0, MODE_CREATE = 1, MODE_CHANGE = 2;
    /** Tela "hora de descansar": PIN libera uma nova sessao de tempo de uso (nao abre a area). */
    public static final int MODE_RELEASE = 3;
    private boolean releaseAfter;

    private PinStore store;
    private int mode;
    private int step; // CREATE: 0=primeira, 1=confirmacao. CHANGE: 0=atual, 1=novo, 2=confirmacao
    private String first;
    private final StringBuilder typed = new StringBuilder();
    private TextView title, info;
    private Dots dots;
    private boolean busy;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        br.aninhaos.app.core.Prefs.loadLang(this);
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN | WindowManager.LayoutParams.FLAG_SECURE);
        store = new PinStore(this);
        mode = getIntent().getIntExtra(EXTRA_MODE, MODE_VERIFY);
        if (mode == MODE_RELEASE) { releaseAfter = true; mode = MODE_VERIFY; }
        if (mode == MODE_VERIFY && !store.hasPin()) mode = MODE_CREATE;

        FrameLayout root = new FrameLayout(this);
        root.addView(new Widgets.Sky(this));
        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(main, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Esquerda: titulo, bolinhas, mensagem
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setGravity(Gravity.CENTER);
        main.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        title = text(28, Theme.TEXT);
        left.addView(title);
        dots = new Dots();
        left.addView(dots, new LinearLayout.LayoutParams(Theme.dp(this, 300), Theme.dp(this, 60)));
        info = text(18, Theme.TEXT_SOFT);
        info.setPadding(Theme.dp(this, 20), Theme.dp(this, 8), Theme.dp(this, 20), 0);
        left.addView(info);

        // Direita: teclado 3x4
        LinearLayout pad = new LinearLayout(this);
        pad.setOrientation(LinearLayout.VERTICAL);
        int p = Theme.dp(this, 16);
        pad.setPadding(p, p, Theme.dp(this, 28), p);
        main.addView(pad, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        String[][] keys = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {KEY_EXIT, "0", KEY_DEL}};
        for (String[] rowKeys : keys) {
            LinearLayout row = new LinearLayout(this);
            pad.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            for (final String k : rowKeys) {
                TextView key = text(k.length() == 1 ? 30 : 18, Theme.WHITE);
                key.setText(KEY_EXIT.equals(k) ? L.t("Sair", "Exit") : KEY_DEL.equals(k) ? L.t("Apagar", "Delete") : k);
                key.setBackgroundColor(k.length() == 1 ? Theme.ORANGE : Theme.GREY_DARK);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                int m = Theme.dp(this, 5);
                lp.setMargins(m, m, m, m);
                row.addView(key, lp);
                key.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) { onKey(k); }
                });
            }
        }
        setContentView(root);
        refreshTexts();
    }

    private TextView text(int sp, int color) {
        TextView t = new TextView(this);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(Theme.BOLD);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    /** Conferindo o PIN salvo: usa o tamanho dele (PIN antigo de 6 digitos continua valendo). Criando: 4. */
    private int expectedLength() {
        boolean checking = mode == MODE_VERIFY || (mode == MODE_CHANGE && step == 0);
        return checking ? store.pinLength() : PinHasher.PIN_LENGTH;
    }

    private void refreshTexts() {
        if (mode == MODE_CREATE) {
            title.setText(step == 0 ? L.t("Crie um PIN de 4 números", "Create a 4-digit PIN") : L.t("Digite o PIN de novo", "Type the PIN again"));
        } else if (mode == MODE_CHANGE) {
            title.setText(step == 0 ? L.t("PIN atual", "Current PIN") : (step == 1 ? L.t("Novo PIN (4 números)", "New PIN (4 digits)") : L.t("Confirme o novo PIN", "Confirm the new PIN")));
        } else {
            title.setText(releaseAfter ? L.t("Liberar mais tempo", "Allow more time") : br.aninhaos.app.core.Family.get(this).parentArea(L.en()));
        }
        if (expectedLength() != PinHasher.PIN_LENGTH && info.getText().length() == 0) {
            info.setText(L.t("Digite o PIN de ", "Type the ") + expectedLength() + L.t(" números", "-digit PIN"));
        }
        long lock = store.lockRemainingMs();
        if (lock > 0 && (mode == MODE_VERIFY || (mode == MODE_CHANGE && step == 0))) {
            info.setText(L.t("Muitas tentativas. Aguarde ", "Too many attempts. Wait ") + ((lock + 999) / 1000) + " s.");
            handler.removeCallbacks(lockTicker);
            handler.postDelayed(lockTicker, 1000);
        }
        dots.invalidate();
    }

    private final Runnable lockTicker = new Runnable() {
        @Override
        public void run() {
            if (store.lockRemainingMs() > 0) refreshTexts(); else info.setText("");
        }
    };

    private void onKey(String k) {
        if (busy) return;
        if (KEY_EXIT.equals(k)) { finish(); return; }
        if (KEY_DEL.equals(k)) {
            if (typed.length() > 0) typed.setLength(typed.length() - 1);
            dots.invalidate();
            return;
        }
        if (typed.length() >= expectedLength()) return;
        typed.append(k);
        dots.invalidate();
        if (typed.length() == expectedLength()) submit(typed.toString());
    }

    private void submit(final String pin) {
        boolean needsCheck = mode == MODE_VERIFY || (mode == MODE_CHANGE && step == 0);
        if (needsCheck) {
            busy = true;
            info.setText(L.t("Verificando…", "Checking…"));
            new Thread(new Runnable() {
                @Override
                public void run() {
                    final PinStore.Result r = store.check(pin);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() { onChecked(r); }
                    });
                }
            }, "pin-check").start();
            return;
        }
        // criacao (CREATE ou CHANGE etapas 1-2)
        boolean firstEntry = (mode == MODE_CREATE && step == 0) || (mode == MODE_CHANGE && step == 1);
        if (firstEntry) {
            if (isWeak(pin)) {
                info.setText(L.t("Escolha um PIN menos óbvio (evite 1234, 0000...).", "Pick a less obvious PIN (avoid 1234, 0000...)."));
                typed.setLength(0);
                dots.invalidate();
                return;
            }
            first = pin;
            step++;
            typed.setLength(0);
            info.setText("");
            refreshTexts();
            return;
        }
        if (!pin.equals(first)) {
            info.setText(L.t("Os PINs não conferem. Comece de novo.", "The PINs do not match. Start again."));
            first = null;
            step = mode == MODE_CHANGE ? 1 : 0;
            typed.setLength(0);
            refreshTexts();
            return;
        }
        busy = true;
        info.setText(L.t("Salvando…", "Saving…"));
        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean ok;
                try { store.setPin(pin); ok = true; } catch (Exception e) { ok = false; }
                final boolean fok = ok;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        if (!fok) { info.setText(L.t("Erro ao salvar o PIN. Tente de novo.", "Error saving the PIN. Try again.")); typed.setLength(0); dots.invalidate(); return; }
                        Db.get(PinActivity.this).audit(mode == MODE_CHANGE ? "PIN_CHANGED" : "PIN_CREATED", null);
                        if (mode == MODE_CREATE) { if (releaseAfter) release(); else openParental(); }
                        finish();
                    }
                });
            }
        }, "pin-save").start();
    }

    private void onChecked(PinStore.Result r) {
        busy = false;
        typed.setLength(0);
        switch (r) {
            case OK:
                if (mode == MODE_CHANGE) { step = 1; info.setText(""); refreshTexts(); return; }
                if (releaseAfter) release(); else openParental();
                finish();
                return;
            case LOCKED:
                refreshTexts();
                return;
            case WRONG:
                info.setText(L.t("PIN incorreto.", "Wrong PIN."));
                refreshTexts();
                return;
            default:
                info.setText(L.t("Erro ao verificar. Tente de novo.", "Error checking. Try again."));
                dots.invalidate();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        br.aninhaos.app.lock.Guard.adminResumed();
    }

    @Override
    protected void onPause() {
        br.aninhaos.app.lock.Guard.adminPaused();
        super.onPause();
    }

    /** PIN certo na tela de descanso: nova sessao com o mesmo limite, fecha a tela de descanso. */
    private void release() {
        br.aninhaos.app.lock.ScreenTime.release(this);
        br.aninhaos.app.lock.TimeUpActivity.dismiss();
        br.aninhaos.app.lock.LockService.recheck(this);
    }

    private void openParental() {
        startActivity(new Intent(this, ParentalActivity.class));
    }

    /** Rejeita sequencias triviais. */
    static boolean isWeak(String pin) {
        boolean same = true, asc = true, desc = true;
        for (int i = 1; i < pin.length(); i++) {
            int d = pin.charAt(i) - pin.charAt(i - 1);
            if (d != 0) same = false;
            if (d != 1) asc = false;
            if (d != -1) desc = false;
        }
        return same || asc || desc;
    }

    /** Bolinhas do PIN. */
    private class Dots extends View {
        final Paint on = new Paint(Paint.ANTI_ALIAS_FLAG), off = new Paint(Paint.ANTI_ALIAS_FLAG);

        Dots() {
            super(PinActivity.this);
            on.setColor(Theme.ORANGE_DARK);
            off.setColor(Theme.GREY);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            int n = expectedLength();
            float step = w / n;
            float r = Math.min(step, h) * 0.25f;
            for (int i = 0; i < n; i++) {
                c.drawCircle(step * (i + 0.5f), h / 2f, r, i < typed.length() ? on : off);
            }
        }
    }
}
