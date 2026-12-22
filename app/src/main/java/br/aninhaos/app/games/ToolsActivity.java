package br.aninhaos.app.games;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.SparseIntArray;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import br.aninhaos.app.R;
import br.aninhaos.app.core.KidActivity;
import br.aninhaos.app.core.Prefs;
import br.aninhaos.app.core.Screens;

/**
 * "Ferramentas" (v0.6.5): painel de brinquedos de mexer, como os de verdade. Sem fases, sem texto.
 * 8 cantinhos ao mesmo tempo na tela (multitoque: da para mexer em dois juntos):
 *  1. spinner (gira com o dedo e continua girando sozinho, zumbido acompanha a velocidade)
 *  2. tres botoes de fliperama (afundam, acendem, clique de apertar e de soltar)
 *  3. interruptor + lampada (liga/desliga com o clique de verdade)
 *  4. plastico-bolha (cada bolha estoura uma vez; acabou → vem uma folha nova)
 *  5. ziper (arrastar o puxador abre e fecha, som de ziper no ritmo do dedo)
 *  6. campainha (ding-dong, o sininho balanca e saem notinhas)
 *  7. mola com bolinha (puxar e soltar: balanca e faz "boing")
 *  8. catraca (girar o botao: clique a cada dente e uma luzinha acende em volta)
 * Sons reais CC0 (docs/CREDITOS_SONS.md). Fisica simples em {@link ToolsLogic} (testada na JVM).
 */
public class ToolsActivity extends KidActivity {
    static final int S_BOTAO = 0, S_BOTAO_SOL = 1, S_LUZ_LIGA = 2, S_LUZ_DESL = 3, S_PLAST1 = 4, S_PLAST2 = 5, S_PLAST3 = 6,
            S_CAMPAINHA = 7, S_CLIQUE = 8, S_BOING = 9, S_SPINNER = 10;
    private static final int[] RAW = {R.raw.fer_botao, R.raw.fer_botao_sol, R.raw.fer_luz_liga, R.raw.fer_luz_desl,
            R.raw.fer_plastico1, R.raw.fer_plastico2, R.raw.fer_plastico3, R.raw.fer_campainha, R.raw.fer_clique,
            R.raw.emo_boing, R.raw.fer_spinner};

    private SoundPool pool;
    private final int[] ids = new int[RAW.length];
    private int spinStream;
    private Board board;
    private ScribbleSound zipSound;

    @Override
    @SuppressWarnings("deprecation") // SoundPool.Builder so existe na API 21
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        pool = new SoundPool(8, AudioManager.STREAM_MUSIC, 0);
        for (int i = 0; i < RAW.length; i++) ids[i] = br.aninhaos.app.core.SoundLog.load(pool, this, RAW[i]);
        zipSound = new ScribbleSound(this, R.raw.fer_ziper, 0.9f);
        Screens.Frame f = Screens.kidFrame(this, 0xFF9C8AD0, 0xFF7B68B3);
        board = new Board(this);
        f.content.addView(board, Screens.match());
        setContentView(f.root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        zipSound.open();
        board.running = true;
        board.invalidate();
    }

    @Override
    protected void onPause() {
        board.running = false;
        zipSound.close();
        spinLoop(0f);
        if (pool != null) br.aninhaos.app.core.SoundLog.autoPause(pool); // #11: nenhum som continua depois de sair do jogo
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (pool != null) pool.release();
        pool = null;
        super.onDestroy();
    }

    void sfx(int which, float vol, float rate) {
        if (pool == null || !Prefs.soundsOn(this)) return;
        br.aninhaos.app.core.SoundLog.play(pool, ids[which], vol, vol, 1, 0, rate);
    }

    /** Zumbido do spinner: loop com volume e velocidade pela rotacao (0 = para). */
    void spinLoop(float level) {
        if (pool == null) return;
        if (level > 0.02f && Prefs.soundsOn(this)) {
            float v = 0.12f + 0.6f * level, rate = 0.6f + 0.8f * level;
            if (spinStream == 0) spinStream = br.aninhaos.app.core.SoundLog.play(pool, ids[S_SPINNER], v, v, 1, -1, rate);
            else { pool.setVolume(spinStream, v, v); pool.setRate(spinStream, rate); }
        } else if (spinStream != 0) {
            br.aninhaos.app.core.SoundLog.stop(pool, spinStream);
            spinStream = 0;
        }
    }

    // =========================================================================================

    static final class Bit {
        float x, y, vx, vy, life, max, size;
        int color, kind; // 0 brilho, 1 notinha musical
    }

    final class Board extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), st = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        final Random rnd = new Random();
        final List<Bit> bits = new ArrayList<>();
        final Station[] st8 = new Station[8];
        final SparseIntArray owner = new SparseIntArray(); // dedo -> cantinho
        boolean running;
        long last;
        float W, H;

        Board(Context c) {
            super(c);
            st.setStyle(Paint.Style.STROKE);
            st.setStrokeCap(Paint.Cap.ROUND);
            st.setStrokeJoin(Paint.Join.ROUND);
            st8[0] = new SpinnerSt();
            st8[1] = new ButtonsSt();
            st8[2] = new SwitchSt();
            st8[3] = new WrapSt();
            st8[4] = new ZipperSt();
            st8[5] = new BellSt();
            st8[6] = new SpringSt();
            st8[7] = new DialSt();
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            W = w;
            H = h;
            float m = h * 0.025f, cw = (w - m * 5) / 4f, ch = (h - m * 3) / 2f;
            for (int i = 0; i < 8; i++) {
                float x = m + (i % 4) * (cw + m), y = m + (i / 4) * (ch + m);
                st8[i].layout(x, y, x + cw, y + ch);
            }
            zipSound.setHeight(ch * 0.6f);
        }

        // ------------------------------------------------------------------ toque (multitoque)

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            long now = SystemClock.uptimeMillis();
            if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
                int i = e.getActionIndex(), id = e.getPointerId(i);
                float x = e.getX(i), y = e.getY(i);
                for (int k = 0; k < 8; k++) {
                    if (st8[k].rect.contains(x, y)) { owner.put(id, k); st8[k].down(id, x, y, now); break; }
                }
            } else if (a == MotionEvent.ACTION_MOVE) {
                for (int i = 0; i < e.getPointerCount(); i++) {
                    int id = e.getPointerId(i), k = owner.get(id, -1);
                    if (k >= 0) st8[k].move(id, e.getX(i), e.getY(i), now);
                }
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_POINTER_UP || a == MotionEvent.ACTION_CANCEL) {
                if (a == MotionEvent.ACTION_CANCEL) {
                    for (int j = 0; j < owner.size(); j++) st8[owner.valueAt(j)].up(owner.keyAt(j), now);
                    owner.clear();
                } else {
                    int i = e.getActionIndex(), id = e.getPointerId(i), k = owner.get(id, -1);
                    if (k >= 0) st8[k].up(id, now);
                    owner.delete(id);
                }
            }
            invalidate();
            return true;
        }

        // ------------------------------------------------------------------ quadro

        @Override
        protected void onDraw(Canvas c) {
            long now = SystemClock.uptimeMillis();
            float dt = last == 0 ? 0.016f : Math.min(0.05f, (now - last) / 1000f);
            last = now;
            boolean busy = owner.size() > 0 || !bits.isEmpty();
            for (Station s : st8) {
                s.step(dt, now);
                busy |= s.busy();
                // painel do cantinho
                p.setColor(darker(s.panel, 0.93f));
                r.set(s.rect.left, s.rect.top + s.s * 0.02f, s.rect.right, s.rect.bottom + s.s * 0.02f);
                c.drawRoundRect(r, s.s * 0.08f, s.s * 0.08f, p);
                p.setColor(s.panel);
                c.drawRoundRect(s.rect, s.s * 0.08f, s.s * 0.08f, p);
                s.draw(c, now);
            }
            drawBits(c, dt);
            if (running) {
                if (busy) postInvalidateOnAnimation();
                else postInvalidateDelayed(150);
            }
        }

        void drawBits(Canvas c, float dt) {
            for (int i = bits.size() - 1; i >= 0; i--) {
                Bit b = bits.get(i);
                b.life -= dt;
                if (b.life <= 0) { bits.remove(i); continue; }
                b.x += b.vx * dt;
                b.y += b.vy * dt;
                float a = Math.min(1f, b.life / (b.max * 0.5f));
                p.setColor((b.color & 0xFFFFFF) | ((int) (a * 255) << 24));
                if (b.kind == 1) { // notinha: bolinha + haste + bandeirinha
                    float s = b.size;
                    c.drawCircle(b.x, b.y, Math.round(s), p);
                    st.setColor(p.getColor());
                    st.setStrokeWidth(s * 0.35f);
                    c.drawLine(b.x + s * 0.85f, b.y, b.x + s * 0.85f, b.y - s * 2.6f, st);
                    c.drawLine(b.x + s * 0.85f, b.y - s * 2.6f, b.x + s * 1.9f, b.y - s * 1.9f, st);
                } else {
                    c.drawCircle(b.x, b.y, Math.max(1, Math.round(b.size * (0.5f + a * 0.5f))), p);
                }
            }
        }

        void burst(float x, float y, int n, float spread, int color) {
            for (int i = 0; i < n; i++) {
                Bit b = new Bit();
                double ang = rnd.nextDouble() * Math.PI * 2;
                float sp = spread * (1.5f + rnd.nextFloat() * 2f);
                b.x = x; b.y = y;
                b.vx = (float) Math.cos(ang) * sp; b.vy = (float) Math.sin(ang) * sp;
                b.max = b.life = 0.35f + rnd.nextFloat() * 0.3f;
                b.size = spread * (0.08f + rnd.nextFloat() * 0.08f);
                b.color = color;
                bits.add(b);
            }
        }

        int darker(int c, float k) {
            return 0xFF000000 | ((int) (((c >> 16) & 255) * k) << 16) | ((int) (((c >> 8) & 255) * k) << 8) | (int) ((c & 255) * k);
        }

        // =================================================================== cantinhos

        abstract class Station {
            final RectF rect = new RectF();
            float cx, cy, s;
            int panel;

            void layout(float l, float t, float rr, float b) {
                rect.set(l, t, rr, b);
                cx = rect.centerX();
                cy = rect.centerY();
                s = Math.min(rect.width(), rect.height());
            }

            void down(int id, float x, float y, long now) { }

            void move(int id, float x, float y, long now) { }

            void up(int id, long now) { }

            void step(float dt, long now) { }

            boolean busy() { return false; }

            abstract void draw(Canvas c, long now);
        }

        // ---- 1. spinner
        final class SpinnerSt extends Station {
            final ToolsLogic.Spinner sp = new ToolsLogic.Spinner();
            int finger = -1;
            float lastA, fingerW;
            long lastT;

            SpinnerSt() { panel = 0xFFEAE3F8; }

            float ang(float x, float y) { return (float) Math.toDegrees(Math.atan2(y - cy, x - cx)); }

            @Override
            void down(int id, float x, float y, long now) {
                if (finger >= 0 || Math.hypot(x - cx, y - cy) > s * 0.5f) return;
                finger = id;
                lastA = ang(x, y);
                lastT = now;
                fingerW = 0;
                sp.w = 0;
            }

            @Override
            void move(int id, float x, float y, long now) {
                if (id != finger) return;
                float a = ang(x, y), d = ToolsLogic.angleDelta(lastA, a);
                float dt = Math.max(0.008f, (now - lastT) / 1000f);
                sp.angle += d;
                fingerW = fingerW * 0.5f + (d / dt) * 0.5f;
                lastA = a;
                lastT = now;
            }

            @Override
            void up(int id, long now) {
                if (id != finger) return;
                finger = -1;
                if (now - lastT > 120) fingerW = 0; // parou antes de soltar
                sp.fling(fingerW * 1.15f);
            }

            @Override
            void step(float dt, long now) {
                if (finger < 0) sp.step(dt);
                float lvl = finger >= 0 ? Math.min(1f, Math.abs(fingerW) / 1500f) : sp.level();
                spinLoop(lvl);
            }

            @Override
            boolean busy() { return sp.w != 0 || finger >= 0; }

            @Override
            void draw(Canvas c, long now) {
                float R = s * 0.26f, lobe = s * 0.15f;
                // rastro quando gira rapido
                float blur = Math.min(1f, Math.abs(sp.w) / 1800f);
                if (blur > 0.2f) {
                    st.setColor(((int) (blur * 90)) << 24 | 0x8E7CC3);
                    st.setStrokeWidth(lobe * 1.6f);
                    c.drawCircle(cx, cy, Math.round(R), st);
                }
                c.save();
                c.rotate(sp.angle, cx, cy);
                p.setColor(0xFF6F5DA8); // sombra
                for (int i = 0; i < 3; i++) lobe(c, i, R, lobe, s * 0.025f);
                p.setColor(0xFF8E7CC3);
                for (int i = 0; i < 3; i++) lobe(c, i, R, lobe, 0);
                c.drawCircle(cx, cy, Math.round(s * 0.17f), p);
                for (int i = 0; i < 3; i++) { // rolamentos
                    double a = Math.toRadians(i * 120);
                    float x = cx + (float) Math.cos(a) * R, y = cy + (float) Math.sin(a) * R;
                    p.setColor(0xFFDCE1E6);
                    c.drawCircle(x, y, Math.round(lobe * 0.62f), p);
                    p.setColor(0xFFB3BEC6);
                    c.drawCircle(x, y, Math.round(lobe * 0.3f), p);
                }
                p.setColor(0xFFF8D25C);
                c.drawCircle(cx, cy, Math.round(s * 0.085f), p);
                p.setColor(0xFFE0B33A);
                c.drawCircle(cx, cy, Math.round(s * 0.04f), p);
                c.restore();
            }

            void lobe(Canvas c, int i, float R, float lobe, float dy) {
                double a = Math.toRadians(i * 120);
                float x = cx + (float) Math.cos(a) * R, y = cy + (float) Math.sin(a) * R + dy;
                c.drawCircle(x, y, Math.round(lobe), p);
                st.setColor(p.getColor());
                st.setStrokeWidth(lobe * 1.1f);
                c.drawLine(cx, cy + dy, x, y, st);
            }
        }

        // ---- 2. botoes de fliperama
        final class ButtonsSt extends Station {
            final int[] col = {0xFFF06A6A, 0xFFF8D25C, 0xFF7EC3E8};
            final float[] rate = {0.92f, 1f, 1.1f};
            final float[][] pos = new float[3][2];
            final int[] finger = {-1, -1, -1};
            final float[] glow = new float[3];

            ButtonsSt() { panel = 0xFFFCE3E3; }

            @Override
            void layout(float l, float t, float rr, float b) {
                super.layout(l, t, rr, b);
                pos[0][0] = cx - s * 0.24f; pos[0][1] = cy + s * 0.14f;
                pos[1][0] = cx + s * 0.24f; pos[1][1] = cy + s * 0.14f;
                pos[2][0] = cx; pos[2][1] = cy - s * 0.2f;
            }

            @Override
            void down(int id, float x, float y, long now) {
                for (int i = 0; i < 3; i++) {
                    if (finger[i] < 0 && Math.hypot(x - pos[i][0], y - pos[i][1]) < s * 0.2f) {
                        finger[i] = id;
                        glow[i] = 1f;
                        sfx(S_BOTAO, 1f, rate[i]);
                        burst(pos[i][0], pos[i][1] - s * 0.04f, 7, s * 0.12f, col[i]);
                        return;
                    }
                }
            }

            @Override
            void up(int id, long now) {
                for (int i = 0; i < 3; i++) if (finger[i] == id) { finger[i] = -1; sfx(S_BOTAO_SOL, 0.8f, rate[i]); }
            }

            @Override
            void step(float dt, long now) {
                for (int i = 0; i < 3; i++) if (finger[i] < 0 && glow[i] > 0) glow[i] = Math.max(0, glow[i] - dt * 2.5f);
            }

            @Override
            boolean busy() { return glow[0] > 0 || glow[1] > 0 || glow[2] > 0; }

            @Override
            void draw(Canvas c, long now) {
                float rad = s * 0.15f;
                for (int i = 0; i < 3; i++) {
                    float x = pos[i][0], y = pos[i][1];
                    boolean down = finger[i] >= 0;
                    if (glow[i] > 0) { p.setColor(((int) (glow[i] * 110)) << 24 | (col[i] & 0xFFFFFF)); c.drawCircle(x, y, Math.round(rad * 1.6f), p); }
                    p.setColor(0xFF5B5868); // aro preto do botao
                    c.drawCircle(x, y + rad * 0.12f, Math.round(rad * 1.18f), p);
                    p.setColor(darker(col[i], 0.72f));
                    c.drawCircle(x, y + rad * 0.12f, Math.round(rad), p);
                    float lift = down ? rad * 0.04f : rad * 0.2f;
                    p.setColor(down ? darker(col[i], 0.9f) : col[i]);
                    c.drawCircle(x, y + rad * 0.12f - lift, Math.round(rad), p);
                    p.setColor(0x55FFFFFF);
                    c.drawCircle(x - rad * 0.3f, y - lift - rad * 0.2f, Math.round(rad * 0.28f), p);
                }
            }
        }

        // ---- 3. interruptor + lampada
        final class SwitchSt extends Station {
            boolean on;
            float lever, light; // 0..1 animados

            SwitchSt() { panel = 0xFFFFF3D3; }

            @Override
            void down(int id, float x, float y, long now) {
                on = !on;
                sfx(on ? S_LUZ_LIGA : S_LUZ_DESL, 1f, 1f);
                if (on) burst(cx, cy - s * 0.2f, 8, s * 0.14f, 0xFFFFE08A);
            }

            @Override
            void step(float dt, long now) {
                float tl = on ? 1f : 0f;
                lever += (tl - lever) * Math.min(1f, dt * 25f);
                light += (tl - light) * Math.min(1f, dt * (on ? 10f : 6f));
                if (Math.abs(lever - tl) < 0.01f) lever = tl;
                if (Math.abs(light - tl) < 0.01f) light = tl;
            }

            @Override
            boolean busy() { return lever != (on ? 1f : 0f) || light != (on ? 1f : 0f); }

            @Override
            void draw(Canvas c, long now) {
                float bx = cx, by = cy - s * 0.17f, br = s * 0.17f;
                // brilho + raios girando devagar
                if (light > 0.01f) {
                    for (int k = 3; k >= 1; k--) {
                        p.setColor(((int) (light * 40 * (4 - k) / 3f)) << 24 | 0xFFE08A);
                        c.drawCircle(bx, by, Math.round(br * (1f + k * 0.35f)), p);
                    }
                    st.setColor(((int) (light * 200)) << 24 | 0xF8C84C);
                    st.setStrokeWidth(s * 0.025f);
                    float rot = 22.5f;
                    for (int k = 0; k < 8; k++) {
                        double a = Math.toRadians(rot + k * 45);
                        c.drawLine(bx + (float) Math.cos(a) * br * 1.35f, by + (float) Math.sin(a) * br * 1.35f,
                                bx + (float) Math.cos(a) * br * 1.7f, by + (float) Math.sin(a) * br * 1.7f, st);
                    }
                }
                // lampada
                int off = 0xFFEDEBE6, onC = 0xFFFFE58A;
                p.setColor(mix(off, onC, light));
                c.drawCircle(bx, by, Math.round(br), p);
                st.setColor(0x33000000);
                st.setStrokeWidth(s * 0.012f);
                c.drawCircle(bx, by, Math.round(br), st);
                st.setColor(mix(0xFFB8B2A6, 0xFFF2A65A, light)); // filamento
                st.setStrokeWidth(s * 0.018f);
                c.drawLine(bx - br * 0.3f, by + br * 0.2f, bx - br * 0.1f, by - br * 0.15f, st);
                c.drawLine(bx - br * 0.1f, by - br * 0.15f, bx + br * 0.1f, by + br * 0.2f, st);
                c.drawLine(bx + br * 0.1f, by + br * 0.2f, bx + br * 0.3f, by - br * 0.15f, st);
                p.setColor(0xFFB3BEC6); // rosca
                r.set(bx - br * 0.45f, by + br * 0.85f, bx + br * 0.45f, by + br * 1.35f);
                c.drawRoundRect(r, br * 0.1f, br * 0.1f, p);
                // espelho do interruptor
                float pw = s * 0.26f, ph = s * 0.32f, py = cy + s * 0.25f;
                p.setColor(0xFFDAD4C8);
                r.set(cx - pw / 2f, py - ph / 2f + s * 0.015f, cx + pw / 2f, py + ph / 2f + s * 0.015f);
                c.drawRoundRect(r, s * 0.04f, s * 0.04f, p);
                p.setColor(0xFFFFFFFF);
                r.set(cx - pw / 2f, py - ph / 2f, cx + pw / 2f, py + ph / 2f);
                c.drawRoundRect(r, s * 0.04f, s * 0.04f, p);
                // tecla (em cima = ligada)
                float kw = pw * 0.42f, kh = ph * 0.62f;
                p.setColor(0xFFE6E1D7);
                r.set(cx - kw / 2f, py - kh / 2f, cx + kw / 2f, py + kh / 2f);
                c.drawRoundRect(r, kw * 0.2f, kw * 0.2f, p);
                float ky = py + kh * 0.18f - lever * kh * 0.36f;
                p.setColor(mix(0xFFB8B2A6, 0xFFF2A65A, lever));
                r.set(cx - kw * 0.38f, ky - kh * 0.3f, cx + kw * 0.38f, ky + kh * 0.3f);
                c.drawRoundRect(r, kw * 0.15f, kw * 0.15f, p);
            }
        }

        // ---- 4. plastico-bolha
        final class WrapSt extends Station {
            final ToolsLogic.Wrap wrap = new ToolsLogic.Wrap(4, 3);
            final float[] popAnim = new float[12];
            final RectF area = new RectF();
            long refillAt;
            float slide = 1f; // folha nova entrando (0..1)

            WrapSt() { panel = 0xFFDDF2F6; }

            @Override
            void layout(float l, float t, float rr, float b) {
                super.layout(l, t, rr, b);
                float w = rect.width() * 0.86f, h = rect.height() * 0.72f;
                area.set(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f);
            }

            void touch(float x, float y, long now) {
                if (slide < 1f) return;
                int i = wrap.cellAt((x - area.left) / area.width(), (y - area.top) / area.height());
                if (wrap.pop(i)) {
                    popAnim[i] = 1f;
                    sfx(S_PLAST1 + rnd.nextInt(3), 1f, 0.9f + rnd.nextFloat() * 0.3f);
                    float cw = area.width() / wrap.cols, chh = area.height() / wrap.rows;
                    burst(area.left + (i % wrap.cols + 0.5f) * cw, area.top + (i / wrap.cols + 0.5f) * chh, 4, s * 0.06f, 0xFFFFFFFF);
                    if (wrap.allPopped()) refillAt = now + 1200;
                }
            }

            @Override
            void down(int id, float x, float y, long now) { touch(x, y, now); }

            @Override
            void move(int id, float x, float y, long now) { touch(x, y, now); }

            @Override
            void step(float dt, long now) {
                for (int i = 0; i < popAnim.length; i++) if (popAnim[i] > 0) popAnim[i] = Math.max(0, popAnim[i] - dt * 6f);
                if (refillAt > 0 && now > refillAt) { refillAt = 0; wrap.refill(); slide = 0f; }
                if (slide < 1f) slide = Math.min(1f, slide + dt * 2.2f);
            }

            @Override
            boolean busy() { return slide < 1f || refillAt > 0; }

            @Override
            void draw(Canvas c, long now) {
                float off = (1f - slide) * (1f - slide) * rect.width();
                c.save();
                c.clipRect(rect);
                c.translate(off, 0);
                p.setColor(0x55FFFFFF);
                r.set(area.left - s * 0.03f, area.top - s * 0.03f, area.right + s * 0.03f, area.bottom + s * 0.03f);
                c.drawRoundRect(r, s * 0.04f, s * 0.04f, p);
                float cw = area.width() / wrap.cols, chh = area.height() / wrap.rows, br = Math.min(cw, chh) * 0.4f;
                for (int i = 0; i < wrap.popped.length; i++) {
                    float x = area.left + (i % wrap.cols + 0.5f) * cw, y = area.top + (i / wrap.cols + 0.5f) * chh;
                    if (!wrap.popped[i]) {
                        p.setColor(0xFF9FCFDC);
                        c.drawCircle(x, y + br * 0.12f, Math.round(br), p);
                        p.setColor(0xFFF4FBFD);
                        c.drawCircle(x, y, Math.round(br), p);
                        st.setColor(0xFFB5DCE6);
                        st.setStrokeWidth(br * 0.08f);
                        c.drawCircle(x, y, Math.round(br * 0.96f), st);
                        p.setColor(0xCCFFFFFF);
                        c.drawCircle(x - br * 0.35f, y - br * 0.35f, Math.round(br * 0.25f), p);
                    } else {
                        float k = popAnim[i];
                        if (k > 0) { // anelzinho do estouro
                            st.setColor(((int) (k * 200)) << 24 | 0xFFFFFF);
                            st.setStrokeWidth(br * 0.15f);
                            c.drawCircle(x, y, Math.round(br * (1.3f - k * 0.3f)), st);
                        }
                        p.setColor(0xFFC6E2E8); // bolha murcha: achatada e enrugada
                        r.set(x - br * 0.75f, y - br * 0.35f, x + br * 0.75f, y + br * 0.35f);
                        c.drawOval(r, p);
                        st.setColor(0xFF9CC7D2);
                        st.setStrokeWidth(br * 0.08f);
                        c.drawLine(x - br * 0.4f, y - br * 0.1f, x + br * 0.1f, y + br * 0.12f, st);
                        c.drawLine(x + br * 0.05f, y - br * 0.15f, x + br * 0.45f, y + br * 0.05f, st);
                    }
                }
                c.restore();
            }
        }

        // ---- 5. ziper
        final class ZipperSt extends Station {
            float pull = 0.08f; // 0 = em cima (fechado), 1 = embaixo (aberto)
            int finger = -1;
            float grabDY, y0, y1;
            final Path inner = new Path();

            ZipperSt() { panel = 0xFFE2F1E0; }

            @Override
            void layout(float l, float t, float rr, float b) {
                super.layout(l, t, rr, b);
                y0 = rect.top + rect.height() * 0.1f;
                y1 = rect.bottom - rect.height() * 0.14f;
            }

            float pullY() { return y0 + pull * (y1 - y0); }

            @Override
            void down(int id, float x, float y, long now) {
                if (finger >= 0) return;
                float py = pullY();
                if (Math.abs(x - cx) < s * 0.22f && Math.abs(y - (py + s * 0.06f)) < s * 0.16f) {
                    finger = id;
                    grabDY = py - y;
                    zipSound.fingers(1);
                }
            }

            @Override
            void move(int id, float x, float y, long now) {
                if (id != finger) return;
                float np = Math.max(0f, Math.min(1f, (y + grabDY - y0) / (y1 - y0)));
                zipSound.moved(Math.abs(np - pull) * (y1 - y0));
                pull = np;
            }

            @Override
            void up(int id, long now) {
                if (id != finger) return;
                finger = -1;
                zipSound.fingers(0);
            }

            @Override
            void draw(Canvas c, long now) {
                float w = rect.width() * 0.62f, left = cx - w / 2f, right = cx + w / 2f, py = pullY();
                float gapMax = w * 0.24f;
                // tecido (jaqueta) dos dois lados
                p.setColor(0xFF7DBF77);
                r.set(left, y0 - s * 0.04f, right, y1 + s * 0.06f);
                c.drawRoundRect(r, s * 0.05f, s * 0.05f, p);
                // abertura (forro rosa) acima do puxador
                if (py > y0 + 1) {
                    inner.reset();
                    inner.moveTo(cx - gapMax, y0);
                    inner.lineTo(cx + gapMax, y0);
                    inner.lineTo(cx, py);
                    inner.close();
                    p.setColor(0xFFF4A6BE);
                    c.drawPath(inner, p);
                }
                // dentes
                p.setColor(0xFFD7DCE0);
                float step = s * 0.05f, tw = s * 0.06f, th = step * 0.55f;
                int i = 0;
                for (float y = y0 + step * 0.5f; y < y1; y += step, i++) {
                    float gap = y < py ? (py - y) / Math.max(1f, py - y0) * gapMax : 0f;
                    boolean leftTooth = (i & 1) == 0;
                    float tx = cx + (leftTooth ? -gap - tw * 0.3f : gap + tw * 0.3f);
                    r.set(tx - tw / 2f, y - th / 2f, tx + tw / 2f, y + th / 2f);
                    c.drawRoundRect(r, th * 0.3f, th * 0.3f, p);
                }
                // cursor + puxador
                p.setColor(0xFF9AA5AD);
                r.set(cx - s * 0.06f, py - s * 0.05f, cx + s * 0.06f, py + s * 0.05f);
                c.drawRoundRect(r, s * 0.02f, s * 0.02f, p);
                p.setColor(finger >= 0 ? 0xFFF2A65A : 0xFFF8C24C);
                r.set(cx - s * 0.05f, py + s * 0.03f, cx + s * 0.05f, py + s * 0.19f);
                c.drawRoundRect(r, s * 0.03f, s * 0.03f, p);
                p.setColor(0xFFFFFFFF);
                r.set(cx - s * 0.02f, py + s * 0.09f, cx + s * 0.02f, py + s * 0.15f);
                c.drawRoundRect(r, s * 0.015f, s * 0.015f, p);
            }
        }

        // ---- 6. campainha
        final class BellSt extends Station {
            int finger = -1;
            long rangAt;
            final Path bell = new Path();

            BellSt() { panel = 0xFFFCE6D0; }

            @Override
            void down(int id, float x, float y, long now) {
                if (finger >= 0 || Math.hypot(x - cx, y - (cy + s * 0.2f)) > s * 0.2f) return;
                finger = id;
                if (now - rangAt > 1300) { // nao repete por cima: deixa o ding-dong terminar
                    rangAt = now;
                    sfx(S_CAMPAINHA, 1f, 1f);
                    for (int k = 0; k < 4; k++) {
                        Bit b = new Bit();
                        b.kind = 1;
                        b.x = cx + (rnd.nextFloat() - 0.5f) * s * 0.5f;
                        b.y = cy - s * 0.15f;
                        b.vx = (rnd.nextFloat() - 0.5f) * s * 0.3f;
                        b.vy = -s * (0.35f + rnd.nextFloat() * 0.3f);
                        b.max = b.life = 1.2f + rnd.nextFloat() * 0.5f;
                        b.size = s * 0.03f;
                        b.color = rnd.nextBoolean() ? 0xFFF06A6A : 0xFF7E6CC9;
                        bits.add(b);
                    }
                }
            }

            @Override
            void up(int id, long now) { if (id == finger) finger = -1; }

            @Override
            boolean busy() { return SystemClock.uptimeMillis() - rangAt < 2000; }

            @Override
            void draw(Canvas c, long now) {
                // sininho balancando
                float t = (now - rangAt) / 1000f, sw = t < 2f ? (float) Math.sin(t * 14) * 22f * (1f - t / 2f) : 0f;
                float bx = cx, by = cy - s * 0.2f, bs = s * 0.16f;
                c.save();
                c.rotate(sw, bx, by - bs * 0.9f);
                if (bell.isEmpty()) { // forma do sino, uma vez so (coordenadas locais)
                    bell.moveTo(-bs, bs * 0.55f);
                    bell.quadTo(-bs * 0.85f, -bs * 0.95f, 0, -bs * 0.95f);
                    bell.quadTo(bs * 0.85f, -bs * 0.95f, bs, bs * 0.55f);
                    bell.close();
                }
                p.setColor(0xFFF8C24C);
                c.save();
                c.translate(bx, by);
                c.drawPath(bell, p);
                c.restore();
                p.setColor(0xFFE0A42C);
                r.set(bx - bs * 1.05f, by + bs * 0.45f, bx + bs * 1.05f, by + bs * 0.7f);
                c.drawRoundRect(r, bs * 0.1f, bs * 0.1f, p);
                c.drawCircle(bx, by + bs * 0.85f, Math.round(bs * 0.18f), p);
                c.drawCircle(bx, by - bs * 1.0f, Math.round(bs * 0.12f), p);
                c.restore();
                // placa + botao
                float py = cy + s * 0.2f;
                p.setColor(0xFFDCCFC0);
                r.set(cx - s * 0.17f, py - s * 0.2f + s * 0.015f, cx + s * 0.17f, py + s * 0.2f + s * 0.015f);
                c.drawRoundRect(r, s * 0.06f, s * 0.06f, p);
                p.setColor(0xFFFFFFFF);
                r.set(cx - s * 0.17f, py - s * 0.2f, cx + s * 0.17f, py + s * 0.2f);
                c.drawRoundRect(r, s * 0.06f, s * 0.06f, p);
                boolean down = finger >= 0;
                p.setColor(0xFFC9C2B6);
                c.drawCircle(cx, py + s * 0.01f, Math.round(s * 0.11f), p);
                p.setColor(down ? 0xFFE0A42C : 0xFFF8C24C);
                c.drawCircle(cx, py - (down ? 0 : s * 0.015f), Math.round(s * 0.1f), p);
                p.setColor(0x66FFFFFF);
                c.drawCircle(cx - s * 0.03f, py - s * 0.045f, Math.round(s * 0.03f), p);
            }
        }

        // ---- 7. mola com bolinha
        final class SpringSt extends Station {
            final ToolsLogic.Spring sp = new ToolsLogic.Spring();
            int finger = -1;
            float restY, baseY, amp;

            SpringSt() { panel = 0xFFE2E7FA; }

            @Override
            void layout(float l, float t, float rr, float b) {
                super.layout(l, t, rr, b);
                baseY = rect.bottom - rect.height() * 0.14f;
                restY = rect.top + rect.height() * 0.4f;
                amp = rect.height() * 0.24f;
            }

            float ballY() { return restY + sp.x * amp; }

            @Override
            void down(int id, float x, float y, long now) {
                if (finger >= 0 || Math.hypot(x - cx, y - ballY()) > s * 0.2f) return;
                finger = id;
                sp.v = 0;
            }

            @Override
            void move(int id, float x, float y, long now) {
                if (id == finger) sp.pull((y - restY) / amp);
            }

            @Override
            void up(int id, long now) {
                if (id != finger) return;
                finger = -1;
                float k = Math.abs(sp.x);
                if (k > 0.12f) sfx(S_BOING, 0.4f + 0.6f * k, sp.x > 0 ? 0.85f + k * 0.3f : 1.15f + k * 0.3f);
            }

            @Override
            void step(float dt, long now) { if (finger < 0) sp.step(dt); }

            @Override
            boolean busy() { return finger >= 0 || !sp.resting(); }

            @Override
            void draw(Canvas c, long now) {
                float by = ballY(), br = s * 0.11f, top = by + br * 0.8f;
                // base
                p.setColor(0xFF7E8CC7);
                r.set(cx - s * 0.2f, baseY, cx + s * 0.2f, baseY + s * 0.06f);
                c.drawRoundRect(r, s * 0.03f, s * 0.03f, p);
                // mola em zigue-zague entre a base e a bolinha
                st.setColor(0xFF9AA5AD);
                st.setStrokeWidth(s * 0.022f);
                int n = 10;
                float w = s * 0.12f, prevX = cx, prevY = baseY;
                for (int i = 1; i <= n; i++) {
                    float y = baseY + (top - baseY) * i / n, x = i == n ? cx : cx + ((i & 1) == 0 ? -w : w);
                    c.drawLine(prevX, prevY, x, y, st);
                    prevX = x;
                    prevY = y;
                }
                // bolinha com carinha
                p.setColor(0xFFF2A65A);
                c.drawCircle(cx, by, Math.round(br), p);
                p.setColor(0x55FFFFFF);
                c.drawCircle(cx - br * 0.35f, by - br * 0.35f, Math.round(br * 0.25f), p);
                p.setColor(0xFF41414A);
                c.drawCircle(cx - br * 0.33f, by - br * 0.05f, Math.round(br * 0.12f), p);
                c.drawCircle(cx + br * 0.33f, by - br * 0.05f, Math.round(br * 0.12f), p);
                st.setColor(0xFF41414A);
                st.setStrokeWidth(br * 0.1f);
                r.set(cx - br * 0.25f, by, cx + br * 0.25f, by + br * 0.4f);
                c.drawArc(r, 20, 140, false, st);
            }
        }

        // ---- 8. catraca com luzinhas
        final class DialSt extends Station {
            final ToolsLogic.Ratchet rt = new ToolsLogic.Ratchet();
            final float[] lights = new float[12];
            final int[] rainbow = {0xFFF06A6A, 0xFFF2A65A, 0xFFF8D25C, 0xFF7DBF77, 0xFF7EC3E8, 0xFFA88AD8};
            int finger = -1;
            float lastA;

            DialSt() { panel = 0xFFFFE8F0; }

            float ang(float x, float y) { return (float) Math.toDegrees(Math.atan2(y - cy, x - cx)); }

            @Override
            void down(int id, float x, float y, long now) {
                if (finger >= 0 || Math.hypot(x - cx, y - cy) > s * 0.45f) return;
                finger = id;
                lastA = ang(x, y);
            }

            @Override
            void move(int id, float x, float y, long now) {
                if (id != finger) return;
                float a = ang(x, y);
                int clicks = rt.turn(ToolsLogic.angleDelta(lastA, a));
                lastA = a;
                if (clicks > 0) {
                    sfx(S_CLIQUE, 1f, 0.95f + rnd.nextFloat() * 0.15f);
                    lights[rt.tooth()] = 1f;
                }
            }

            @Override
            void up(int id, long now) { if (id == finger) finger = -1; }

            @Override
            void step(float dt, long now) {
                for (int i = 0; i < 12; i++) if (lights[i] > 0 && i != rt.tooth()) lights[i] = Math.max(0, lights[i] - dt * 0.8f);
            }

            @Override
            boolean busy() {
                for (int i = 0; i < 12; i++) if (lights[i] > 0 && i != rt.tooth()) return true;
                return finger >= 0;
            }

            @Override
            void draw(Canvas c, long now) {
                float lr = s * 0.37f;
                for (int i = 0; i < 12; i++) {
                    double a = Math.toRadians(i * 30 - 90);
                    float x = cx + (float) Math.cos(a) * lr, y = cy + (float) Math.sin(a) * lr;
                    int col = rainbow[i % rainbow.length];
                    float k = lights[i];
                    if (k > 0.05f) { p.setColor(((int) (k * 90)) << 24 | (col & 0xFFFFFF)); c.drawCircle(x, y, Math.round(s * 0.055f), p); }
                    p.setColor(k > 0 ? mix(0xFFE5DDE2, col, k) : 0xFFE5DDE2);
                    c.drawCircle(x, y, Math.round(s * 0.032f), p);
                }
                // botao serrilhado girando com a catraca
                c.save();
                c.rotate(rt.angle, cx, cy);
                p.setColor(0xFF8B86A0);
                for (int k = 0; k < 12; k++) {
                    double a = Math.toRadians(k * 30);
                    c.drawCircle(cx + (float) Math.cos(a) * s * 0.2f, cy + (float) Math.sin(a) * s * 0.2f, Math.round(s * 0.045f), p);
                }
                c.drawCircle(cx, cy, Math.round(s * 0.2f), p);
                p.setColor(0xFFB7B2C8);
                c.drawCircle(cx, cy, Math.round(s * 0.16f), p);
                p.setColor(0xFFF06A6A); // ponteiro
                r.set(cx - s * 0.02f, cy - s * 0.15f, cx + s * 0.02f, cy - s * 0.05f);
                c.drawRoundRect(r, s * 0.02f, s * 0.02f, p);
                c.restore();
            }
        }

        int mix(int a, int b, float t) {
            t = Math.max(0f, Math.min(1f, t));
            int ra = (a >> 16) & 255, ga = (a >> 8) & 255, ba = a & 255, rb = (b >> 16) & 255, gb = (b >> 8) & 255, bb = b & 255;
            return 0xFF000000 | ((int) (ra + (rb - ra) * t) << 16) | ((int) (ga + (gb - ga) * t) << 8) | (int) (ba + (bb - ba) * t);
        }
    }
}
