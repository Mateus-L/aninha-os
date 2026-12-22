package br.aninhaos.app.games;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.SparseIntArray;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import br.aninhaos.app.R;
import br.aninhaos.app.core.Icons;
import br.aninhaos.app.core.KidActivity;
import br.aninhaos.app.core.Screens;
import br.aninhaos.app.core.Theme;

/**
 * Xilofone (B4): 8 teclas coloridas, do grave (esquerda) ao agudo (direita), com o nome da nota
 * (Do, Re, Mi, Fa, Sol, La, Si, Do) escrito e 5 instrumentos: xilofone, piano, flauta, caixinha de musica e tambor.
 * - Multitoque e "arrastar tocando": deslizar o dedo pelas teclas toca cada tecla em que ele entra.
 * - Trocar de instrumento toca uma notinha de amostra (sem voz).
 * - SoundPool proprio da tela (baixa latencia), liberado ao sair. Sem musica de fundo aqui.
 */
public class XylophoneActivity extends KidActivity {
    static final String[] NOTE_NAMES = {"Dó", "Ré", "Mi", "Fá", "Sol", "Lá", "Si", "Dó"};
    static final String[] NOTE_NAMES_EN = {"C", "D", "E", "F", "G", "A", "B", "C"};
    static final int XILO = 0, PIANO = 1, FLAUTA = 2, CAIXINHA = 3, TAMBOR = 4;
    private static final int[] INST_COLOR = {Theme.ORANGE, Theme.BLUE, Theme.GREEN, Theme.LILAC, Theme.RED_SOFT};
    private static final int[] INST_DARK = {Theme.ORANGE_DARK, Theme.BLUE_DARK, Theme.GREEN_DARK, Theme.LILAC_DARK, 0xFFD06A5E};
    private static int lastInstrument = XILO;   // lembra entre aberturas (so na memoria)

    private SoundPool pool;
    private final int[][] sounds = new int[5][8];
    private int instrument = lastInstrument;
    private Keys keys;
    private final List<InstButton> instButtons = new ArrayList<>();

    @Override
    protected boolean wantsMusic() { return false; }

    @Override
    @SuppressWarnings("deprecation") // SoundPool.Builder so existe na API 21
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        pool = new SoundPool(8, AudioManager.STREAM_MUSIC, 0);
        int[][] raw = {
                {R.raw.inst_xilo_0, R.raw.inst_xilo_1, R.raw.inst_xilo_2, R.raw.inst_xilo_3, R.raw.inst_xilo_4, R.raw.inst_xilo_5, R.raw.inst_xilo_6, R.raw.inst_xilo_7},
                {R.raw.inst_piano_0, R.raw.inst_piano_1, R.raw.inst_piano_2, R.raw.inst_piano_3, R.raw.inst_piano_4, R.raw.inst_piano_5, R.raw.inst_piano_6, R.raw.inst_piano_7},
                {R.raw.inst_flauta_0, R.raw.inst_flauta_1, R.raw.inst_flauta_2, R.raw.inst_flauta_3, R.raw.inst_flauta_4, R.raw.inst_flauta_5, R.raw.inst_flauta_6, R.raw.inst_flauta_7},
                {R.raw.nota_0, R.raw.nota_1, R.raw.nota_2, R.raw.nota_3, R.raw.nota_4, R.raw.nota_5, R.raw.nota_6, R.raw.nota_7},
                {R.raw.inst_tambor_0, R.raw.inst_tambor_1, R.raw.inst_tambor_2, R.raw.inst_tambor_3, R.raw.inst_tambor_4, R.raw.inst_tambor_5, R.raw.inst_tambor_6, R.raw.inst_tambor_7}};
        // carrega primeiro o instrumento atual (pronto mais rapido), depois os outros
        for (int k = 0; k < 5; k++) {
            int inst = (instrument + k) % 5;
            for (int i = 0; i < 8; i++) sounds[inst][i] = br.aninhaos.app.core.SoundLog.load(pool, this, raw[inst][i]);
        }

        Screens.Frame f = Screens.kidFrame(this, Theme.ORANGE, Theme.ORANGE_DARK);
        keys = new Keys(this);
        f.content.addView(keys, Screens.match());

        // Seletor de instrumentos (centro da barra de cima) + botao "falar"
        LinearLayout sel = new LinearLayout(this);
        sel.setGravity(Gravity.CENTER);
        int bs = Theme.dp(this, 54), m = Theme.dp(this, 6);
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            InstButton ib = new InstButton(this, i);
            ib.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) { selectInstrument(idx); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(bs, bs);
            lp.setMargins(m, 0, m, 0);
            sel.addView(ib, lp);
            instButtons.add(ib);
        }
        f.topBar.addView(sel, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, bs, Gravity.CENTER));

        setContentView(f.root);
    }

    @Override
    protected void onPause() {
        if (pool != null) br.aninhaos.app.core.SoundLog.autoPause(pool); // #11: nenhum som continua depois de sair do jogo
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (pool != null) pool.release();
        pool = null;
        super.onDestroy();
    }

    private void selectInstrument(int i) {
        instrument = i;
        lastInstrument = i;
        for (InstButton b : instButtons) b.invalidate();
        keys.invalidate();
        if (pool != null) br.aninhaos.app.core.SoundLog.play(pool, sounds[i][i == TAMBOR ? 0 : 4], 1f, 1f, 1, 0, 1f); // amostra do instrumento (sem voz)
    }

    void playNote(int key, boolean fromTap) {
        if (pool == null) return; // aqui o som E o jogo: toca mesmo com "sons dos toques" desligado
        br.aninhaos.app.core.SoundLog.play(pool, sounds[instrument][key], 1f, 1f, 1, 0, 1f);
    }

    static final class Floater { float x, y, life; int color; }

    final class Keys extends View {
        private final int[] colors = {0xFFF08A7E, 0xFFE8833A, 0xFFF8D25C, 0xFF7DBF90, 0xFF6FCFC8, 0xFF6FA9D8, 0xFFA88AD8, 0xFFF4A3C6};
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG), labelShadow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final long[] hitAt = new long[8];
        private final List<Floater> floaters = new ArrayList<>();
        /** pointerId -> tecla em que o dedo esta (para tocar ao arrastar). */
        private final SparseIntArray fingerKey = new SparseIntArray();
        private final RectF tmp = new RectF();
        private long last;

        Keys(Context c) {
            super(c);
            label.setColor(Theme.WHITE);
            label.setTypeface(Theme.BOLD);
            label.setTextAlign(Paint.Align.CENTER);
            labelShadow.set(label);
            labelShadow.setColor(0x40000000); // "sombra" desenhada a mao: setShadowLayer em texto nao roda na GPU da API 17
        }

        private RectF keyRect(int i) {
            float pad = Theme.dp(getContext(), 10);
            float w = (getWidth() - pad * 9) / 8f;
            float x = pad + i * (w + pad);
            float shrink = getHeight() * 0.05f * i; // teclas mais curtas = notas mais agudas
            return new RectF(x, pad + shrink / 2, x + w, getHeight() - pad - shrink / 2);
        }

        /** Tecla na coluna do dedo (toda a altura conta; vao entre teclas vai para a mais proxima). */
        private int keyAt(float x) {
            if (getWidth() == 0) return -1;
            int k = (int) (x / (getWidth() / 8f));
            return Math.max(0, Math.min(7, k));
        }

        @Override
        protected void onDraw(Canvas c) {
            long now = SystemClock.uptimeMillis();
            float dt = last == 0 ? 0 : Math.min(0.05f, (now - last) / 1000f);
            last = now;
            boolean anim = false;
            for (int i = 0; i < 8; i++) {
                RectF r = keyRect(i);
                float t = Math.max(0, 1f - (now - hitAt[i]) / 250f); // brilho apos o toque
                if (t > 0) anim = true;
                float press = t * Theme.dp(getContext(), 6);
                float rad = r.width() * 0.25f;
                p.setColor(darker(colors[i]));
                tmp.set(r.left, r.top + 8, r.right, r.bottom + 8);
                c.drawRoundRect(tmp, rad, rad, p);
                p.setColor(colors[i]);
                RectF top = new RectF(r.left, r.top + press, r.right, r.bottom + press);
                c.drawRoundRect(top, rad, rad, p);
                int alpha = 0x55 + (int) (t * 0x60);
                p.setColor((alpha << 24) | 0x00FFFFFF);
                c.drawCircle(top.centerX(), top.top + top.width() * 0.6f, top.width() * 0.18f, p);
                if (instrument == TAMBOR) {
                    DrumIcons.draw(c, i, top.centerX(), top.bottom - top.width() * 0.75f, top.width() * 0.62f);
                } else {
                    float ts = Math.min(top.width() * 0.42f, Theme.dp(getContext(), 34));
                    label.setTextSize(ts);
                    labelShadow.setTextSize(ts);
                    float ly = top.bottom - top.width() * 0.45f;
                    c.drawText((br.aninhaos.app.core.L.en() ? NOTE_NAMES_EN : NOTE_NAMES)[i], top.centerX(), ly + ts * 0.07f, labelShadow);
                    c.drawText((br.aninhaos.app.core.L.en() ? NOTE_NAMES_EN : NOTE_NAMES)[i], top.centerX(), ly, label);
                }
            }
            Iterator<Floater> it = floaters.iterator();
            while (it.hasNext()) {
                Floater fl = it.next();
                fl.life -= dt * 0.9f;
                fl.y -= getHeight() * 0.35f * dt;
                if (fl.life <= 0) { it.remove(); continue; }
                anim = true;
                int col = (fl.color & 0x00FFFFFF) | ((int) (255 * fl.life) << 24);
                Icons.draw(c, Icons.Kind.NOTE, fl.x, fl.y, getHeight() * 0.12f, col, col);
            }
            if (anim) postInvalidateOnAnimation(); else last = 0;
        }

        private int darker(int c) {
            int r = (int) (((c >> 16) & 0xFF) * 0.78f), g = (int) (((c >> 8) & 0xFF) * 0.78f), b = (int) ((c & 0xFF) * 0.78f);
            return 0xFF000000 | (r << 16) | (g << 8) | b;
        }

        private void hit(int k, float y, boolean fromTap) {
            playNote(k, fromTap);
            hitAt[k] = SystemClock.uptimeMillis();
            if (floaters.size() < 16) {
                RectF r = keyRect(k);
                Floater fl = new Floater();
                fl.x = r.centerX();
                fl.y = Math.min(y, r.top + r.height() * 0.3f);
                fl.life = 1f;
                fl.color = darker(colors[k]);
                floaters.add(fl);
            }
            postInvalidateOnAnimation();
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            switch (a) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_POINTER_DOWN: {
                    int idx = e.getActionIndex();
                    int k = keyAt(e.getX(idx));
                    fingerKey.put(e.getPointerId(idx), k);
                    if (k >= 0) hit(k, e.getY(idx), true);
                    break;
                }
                case MotionEvent.ACTION_MOVE: {
                    // arrastar: toca cada tecla nova em que o dedo entra (glissando)
                    for (int i = 0; i < e.getPointerCount(); i++) {
                        int id = e.getPointerId(i);
                        int k = keyAt(e.getX(i));
                        int prev = fingerKey.get(id, -1);
                        if (k >= 0 && k != prev) {
                            fingerKey.put(id, k);
                            hit(k, e.getY(i), false);
                        }
                    }
                    break;
                }
                case MotionEvent.ACTION_POINTER_UP:
                    fingerKey.delete(e.getPointerId(e.getActionIndex()));
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    fingerKey.clear();
                    break;
                default:
                    break;
            }
            return true;
        }
    }

    /** Botao redondo de instrumento (selecionado = maior, com anel branco). */
    final class InstButton extends View {
        private final int idx;
        private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG), sh = new Paint(Paint.ANTI_ALIAS_FLAG), ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean pressed;

        InstButton(Context c, int idx) {
            super(c);
            this.idx = idx;
            bg.setColor(INST_COLOR[idx]);
            sh.setColor(INST_DARK[idx]);
            ring.setColor(Theme.WHITE);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(Theme.dp(c, 4));
            setClickable(true);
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
            boolean sel = instrument == idx;
            float w = getWidth(), h = getHeight(), d = Math.max(3f, h * 0.05f);
            float r = Math.min(w, h - d) / 2f * (sel ? 1f : 0.82f);
            float cx = w / 2f, cy = (h - d) / 2f + (pressed ? d : 0);
            c.drawCircle(cx, (h - d) / 2f + d, r, sh);
            c.drawCircle(cx, cy, r, bg);
            if (sel) c.drawCircle(cx, cy, r - ring.getStrokeWidth() / 2f, ring);
            InstrumentIcons.draw(c, idx, cx, cy, r * 1.25f, Theme.WHITE, INST_DARK[idx]);
        }
    }
}
