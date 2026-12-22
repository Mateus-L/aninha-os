package br.aninhaos.app.games;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import br.aninhaos.app.core.KidActivity;
import br.aninhaos.app.core.Prefs;
import br.aninhaos.app.core.Screens;
import br.aninhaos.app.core.Sound;
import br.aninhaos.app.core.Theme;

/**
 * "Caminho do bichinho" (B6, pensamento computacional desplugado levado para a tela).
 * A crianca monta uma fila de setas e aperta o play; a gatinha anda passo a passo ate o biscoito.
 * Sem texto, sem derrota, sem tempo: se bater na pedra ou na borda, a gatinha volta e a fila fica la
 * para a crianca corrigir (depuracao). Fases e regras em {@link PathLevels} (testadas na JVM).
 * Desenho todo em Canvas, uma View so; redesenha apenas enquanto ha animacao (leve para o PXA988).
 */
public class PathGameActivity extends KidActivity {
    static final int TEAL = 0xFF8FD3CB, TEAL_DARK = 0xFF5FB3A9;
    private static final String PREFS = "aninha_jogos", K_LEVEL = "caminho_fase", K_MAX = "caminho_max";

    private Board board;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Screens.Frame f = Screens.kidFrame(this, TEAL, TEAL_DARK);
        board = new Board(this);
        f.content.addView(board, Screens.match());
        ResetButton.addTo(f, this, TEAL, TEAL_DARK, new Runnable() { // segurar 2 s: recomeca da fase 1
            @Override
            public void run() {
                board.cancelRun();
                board.maxUnlocked = 0;
                board.setLevel(0);
                board.invalidate();
                br.aninhaos.app.core.Sound.get(PathGameActivity.this).play(br.aninhaos.app.core.Sound.FLIP);
            }
        });
        setContentView(f.root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        board.touchIdle();
    }

    @Override
    protected void onPause() {
        board.cancelRun();
        super.onPause();
    }

    SharedPreferences prefs() { return getSharedPreferences(PREFS, MODE_PRIVATE); }

    // -------------------------------------------------------------------------------------------

    static final class Confetti { float x, y, vx, vy, rot, vr; int color; }

    final class Board extends View {
        // cores das setas = cores das cartinhas impressas
        final int[] ARROW = {0xFFC25F1A, 0xFF2F6FA8, 0xFF2E7D4A, 0xFF6E4BB0};
        final int[] ARROW_DARK = {0xFF8F4310, 0xFF1F4E78, 0xFF1D5733, 0xFF4C3380};
        static final int EDIT = 0, RUN = 1, BUMP = 2, MISS = 3, WIN = 4;
        static final long STEP_MS = 520, BUMP_MS = 560, PAUSE_MS = 650, WIN_MS = 2600, HINT_MS = 15000;

        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        final Path path = new Path();
        final Faces faces = new Faces();
        final Random rnd = new Random();

        int level, maxUnlocked;
        PathLevels.Level lv;
        final List<Integer> queue = new ArrayList<>();
        int state = EDIT;
        PathLevels.Run run;
        long phaseStart, lastTouch, queueShakeUntil;
        int lastStepSounded;
        boolean cookieEaten;
        final List<Confetti> confetti = new ArrayList<>();

        // layout (px)
        float boardL, boardT, cell;
        final RectF[] arrowBtn = {new RectF(), new RectF(), new RectF(), new RectF()};
        final List<RectF> slots = new ArrayList<>();
        float playX, playY, playR, dotsY, dotsX0, dotsStep, dotR;

        Board(Context c) {
            super(c);
            SharedPreferences sp = prefs();
            int n = PathLevels.LEVELS.length;
            maxUnlocked = clamp(sp.getInt(K_MAX, 0), 0, n - 1);
            setLevel(clamp(sp.getInt(K_LEVEL, 0), 0, maxUnlocked));
        }

        int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

        void setLevel(int i) {
            level = i;
            lv = PathLevels.LEVELS[i];
            queue.clear();
            state = EDIT;
            run = null;
            cookieEaten = false;
            confetti.clear();
            prefs().edit().putInt(K_LEVEL, level).putInt(K_MAX, maxUnlocked).apply();
            if (getWidth() > 0) layoutSlots();
            touchIdle();
        }

        void touchIdle() {
            lastTouch = SystemClock.uptimeMillis();
            invalidate();
        }

        void cancelRun() {
            if (state == RUN || state == BUMP || state == MISS) backToStart();
            if (state == WIN) nextLevel();
        }

        // ------------------------------------------------------------------ layout

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            float pad = Theme.dp(getContext(), 14);
            float side = Math.min(h - 2 * pad, w * 0.50f - 2 * pad);
            boardL = (w * 0.5f - side) / 2f + pad * 0.5f;
            boardT = (h - side) / 2f;
            cell = side; // dividido por lv.size em cellSize()

            float pl = w * 0.5f + pad, pr = w - pad * 1.5f, pw = pr - pl;
            dotsY = h * 0.07f;
            int n = PathLevels.LEVELS.length;
            dotsStep = Math.min(pw / n, Theme.dp(getContext(), 34));
            dotR = dotsStep * 0.26f;
            dotsX0 = pl + (pw - dotsStep * (n - 1)) / 2f;
            layoutSlotsFor(w, h, pl, pw);

            // setas em cruz (cima em cima, baixo embaixo) + play redondo a direita
            float cTop = slotsBottom + h * 0.05f, cBot = h - pad;
            float a = Math.min((cBot - cTop) / 3.15f, pw * 0.21f);
            float g = a * 0.08f;
            float crossW = 3 * a + 2 * g;
            float total = crossW + a * 0.5f + a * 1.6f;
            float cx0 = pl + (pw - total) / 2f, cy0 = cTop + ((cBot - cTop) - (3 * a + 2 * g)) / 2f;
            float colX = cx0 + a + g, rowY = cy0 + a + g;
            arrowBtn[PathLevels.UP].set(colX, cy0, colX + a, cy0 + a);
            arrowBtn[PathLevels.DOWN].set(colX, rowY + a + g, colX + a, rowY + 2 * a + g);
            arrowBtn[PathLevels.LEFT].set(cx0, rowY, cx0 + a, rowY + a);
            arrowBtn[PathLevels.RIGHT].set(colX + a + g, rowY, colX + 2 * a + g, rowY + a);
            playR = a * 0.8f;
            playX = cx0 + crossW + a * 0.5f + playR;
            playY = rowY + a / 2f;
        }

        float slotsBottom, slotSize, slotsLeft, slotsTop;

        private void layoutSlotsFor(int w, int h, float pl, float pw) {
            slotSize = Math.min(pw / 4.7f, h * 0.13f);
            slotsLeft = pl + (pw - (4 * slotSize + 3 * slotSize * 0.18f)) / 2f;
            slotsTop = h * 0.14f;
            slotsBottom = slotsTop + 2 * slotSize + slotSize * 0.18f;
            layoutSlots();
        }

        void layoutSlots() {
            slots.clear();
            float g = slotSize * 0.18f;
            int max = lv.maxQueue();
            for (int i = 0; i < max; i++) {
                int row = i / 4, col = i % 4;
                float x = slotsLeft + col * (slotSize + g), y = slotsTop + row * (slotSize + g);
                slots.add(new RectF(x, y, x + slotSize, y + slotSize));
            }
        }

        float cellSize() { return cell / lv.size; }

        float cellX(float c) { return boardL + (c + 0.5f) * cellSize(); }

        float cellY(float rr) { return boardT + (rr + 0.5f) * cellSize(); }

        boolean allowed(int d) {
            for (int a : lv.allowed) if (a == d) return true;
            return false;
        }

        // ------------------------------------------------------------------ toque

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() != MotionEvent.ACTION_DOWN) return true;
            lastTouch = SystemClock.uptimeMillis();
            float x = e.getX(), y = e.getY();
            if (state != EDIT) return true; // enquanto anda / comemora, so assiste

            // bolinhas das fases (so as ja liberadas)
            if (Math.abs(y - dotsY) < dotsStep * 0.9f) {
                int i = Math.round((x - dotsX0) / dotsStep);
                if (i >= 0 && i <= maxUnlocked && i != level && Math.abs(x - (dotsX0 + i * dotsStep)) < dotsStep * 0.6f) {
                    sfx(Sound.TAP);
                    setLevel(i);
                    return true;
                }
            }
            for (int d = 0; d < 4; d++) {
                if (allowed(d) && grow(arrowBtn[d], 0.1f).contains(x, y)) {
                    if (queue.size() < slots.size()) {
                        queue.add(d);
                        sfx(Sound.TAP);
                    } else {
                        queueShakeUntil = lastTouch + 400; // fila cheia: balanca e nao aceita
                        sfx(Sound.FLIP);
                    }
                    invalidate();
                    return true;
                }
            }
            for (int i = 0; i < queue.size(); i++) {
                if (slots.get(i).contains(x, y)) { // tocar no passinho tira ele da fila
                    queue.remove(i);
                    sfx(Sound.TAP);
                    invalidate();
                    return true;
                }
            }
            float dx = x - playX, dy = y - playY;
            if (dx * dx + dy * dy < playR * playR * 1.3f && !queue.isEmpty()) {
                start();
                return true;
            }
            invalidate();
            return true;
        }

        RectF tmp = new RectF();

        RectF grow(RectF src, float f) {
            float gx = src.width() * f, gy = src.height() * f;
            tmp.set(src.left - gx, src.top - gy, src.right + gx, src.bottom + gy);
            return tmp;
        }

        void sfx(int which) { Sound.get(getContext()).play(which); }

        void note(int i) {
            if (Prefs.soundsOn(getContext())) Sound.get(getContext()).note(Math.min(7, i));
        }

        // ------------------------------------------------------------------ animacao

        void start() {
            run = PathLevels.run(lv, queue);
            state = RUN;
            phaseStart = SystemClock.uptimeMillis();
            lastStepSounded = -1;
            invalidate();
        }

        void backToStart() {
            state = EDIT;
            run = null;
            touchIdle();
        }

        void nextLevel() {
            int n = PathLevels.LEVELS.length;
            int next = (level + 1) % n; // depois da ultima, recomeca (todas continuam liberadas)
            maxUnlocked = Math.max(maxUnlocked, Math.min(n - 1, level + 1));
            setLevel(next);
        }

        /** Posicao atual da gatinha (linha, coluna em float) conforme a fase da animacao. */
        void catPos(long now, float[] out) {
            if (run == null || state == EDIT) { out[0] = lv.startR; out[1] = lv.startC; return; }
            int steps = run.path.size() - 1;
            if (state == RUN) {
                float t = (now - phaseStart) / (float) STEP_MS;
                int k = Math.min(steps, (int) t);
                if (k >= steps) { int[] last = run.path.get(steps); out[0] = last[0]; out[1] = last[1]; return; }
                float f = ease(t - k);
                int[] a = run.path.get(k), b = run.path.get(k + 1);
                out[0] = a[0] + (b[0] - a[0]) * f;
                out[1] = a[1] + (b[1] - a[1]) * f;
                return;
            }
            int[] last = run.path.get(steps);
            out[0] = last[0];
            out[1] = last[1];
            if (state == BUMP) { // empurra um pouquinho para o lado bloqueado e volta
                float t = Math.min(1f, (now - phaseStart) / (float) BUMP_MS);
                float push = (float) Math.sin(t * Math.PI) * 0.28f;
                int d = queue.get(run.bumpAt);
                out[0] += PathLevels.DR[d] * push;
                out[1] += PathLevels.DC[d] * push;
            }
        }

        float ease(float t) { return t * t * (3 - 2 * t); }

        void advance(long now) {
            if (state == RUN) {
                int steps = run.path.size() - 1;
                int k = (int) ((now - phaseStart) / STEP_MS);
                if (k > lastStepSounded && k >= 1 && k <= steps) { // chegou numa casinha: plim
                    lastStepSounded = k;
                    note(k - 1);
                }
                if (now - phaseStart >= steps * STEP_MS + (steps == 0 ? 0 : 80)) {
                    phaseStart = now;
                    if (run.success) {
                        state = WIN;
                        cookieEaten = true;
                        sfx(Sound.WIN);
                        burst();
                        if (level == maxUnlocked && maxUnlocked < PathLevels.LEVELS.length - 1) maxUnlocked++;
                        prefs().edit().putInt(K_MAX, maxUnlocked).apply();
                    } else if (run.bumpAt >= 0) {
                        state = BUMP;
                        sfx(Sound.FLIP);
                    } else {
                        state = MISS;
                    }
                }
            } else if (state == BUMP && now - phaseStart >= BUMP_MS + PAUSE_MS) {
                backToStart();
            } else if (state == MISS && now - phaseStart >= PAUSE_MS * 2) {
                sfx(Sound.FLIP);
                backToStart();
            } else if (state == WIN && now - phaseStart >= WIN_MS) {
                nextLevel();
            }
        }

        void burst() {
            confetti.clear();
            float cs = cellSize();
            int[] cols = {Theme.ORANGE, Theme.BLUE_DARK, Theme.LILAC_DARK, Theme.PINK, Theme.GREEN_DARK, 0xFFF8D25C};
            for (int i = 0; i < 46; i++) {
                Confetti k = new Confetti();
                k.x = cellX(lv.goalC);
                k.y = cellY(lv.goalR);
                double ang = rnd.nextDouble() * Math.PI * 2;
                float sp = cs * (2.2f + rnd.nextFloat() * 3f);
                k.vx = (float) Math.cos(ang) * sp;
                k.vy = (float) Math.sin(ang) * sp - cs * 3f;
                k.rot = rnd.nextFloat() * 360;
                k.vr = (rnd.nextFloat() - 0.5f) * 720;
                k.color = cols[rnd.nextInt(cols.length)];
                confetti.add(k);
            }
        }

        // ------------------------------------------------------------------ desenho

        final float[] pos = new float[2];
        long lastFrame;

        @Override
        protected void onDraw(Canvas c) {
            long now = SystemClock.uptimeMillis();
            float dt = lastFrame == 0 ? 0 : Math.min(0.05f, (now - lastFrame) / 1000f);
            lastFrame = now;
            advance(now);

            drawDots(c);
            drawBoard(c, now);
            drawSlots(c, now);
            boolean hintArrows = state == EDIT && queue.isEmpty() && now - lastTouch < HINT_MS;
            boolean hintPlay = state == EDIT && !queue.isEmpty() && now - lastTouch > 3000 && now - lastTouch < HINT_MS;
            float pulse = 1f + 0.06f * (float) Math.sin(now / 160.0);
            for (int d = 0; d < 4; d++) if (allowed(d)) drawArrowButton(c, d, arrowBtn[d], hintArrows ? pulse : 1f);
            drawPlay(c, hintPlay ? pulse : 1f);
            drawConfetti(c, dt);

            boolean animating = state != EDIT || !confetti.isEmpty() || now < queueShakeUntil;
            if (animating) postInvalidateOnAnimation();
            else if (hintArrows || hintPlay || (state == EDIT && !queue.isEmpty() && now - lastTouch < HINT_MS)) postInvalidateDelayed(40);
            else lastFrame = 0;
        }

        void drawDots(Canvas c) {
            for (int i = 0; i < PathLevels.LEVELS.length; i++) {
                float x = dotsX0 + i * dotsStep;
                boolean cur = i == level;
                int col = i < maxUnlocked ? Theme.GREEN_DARK : i == maxUnlocked ? TEAL : Theme.GREY; // feita / liberada / ainda nao
                if (cur) {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(Theme.WHITE);
                    c.drawCircle(x, dotsY, dotR * 1.75f, p);
                    p.setColor(TEAL_DARK);
                    c.drawCircle(x, dotsY, dotR * 1.35f, p);
                } else {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(col);
                    c.drawCircle(x, dotsY, dotR, p);
                }
            }
        }

        void drawBoard(Canvas c, long now) {
            float cs = cellSize(), side = cell, rad = cs * 0.16f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x22000000);
            r.set(boardL - cs * 0.08f, boardT - cs * 0.08f + cs * 0.06f, boardL + side + cs * 0.08f, boardT + side + cs * 0.14f);
            c.drawRoundRect(r, rad * 1.6f, rad * 1.6f, p);
            p.setColor(0xFF9FD3AE);
            r.set(boardL - cs * 0.08f, boardT - cs * 0.08f, boardL + side + cs * 0.08f, boardT + side + cs * 0.08f);
            c.drawRoundRect(r, rad * 1.6f, rad * 1.6f, p);
            float gap = cs * 0.04f;
            for (int i = 0; i < lv.size; i++) {
                for (int j = 0; j < lv.size; j++) {
                    p.setColor(((i + j) & 1) == 0 ? 0xFFE3F4E6 : 0xFFD2ECD8);
                    r.set(boardL + j * cs + gap, boardT + i * cs + gap, boardL + (j + 1) * cs - gap, boardT + (i + 1) * cs - gap);
                    c.drawRoundRect(r, rad, rad, p);
                }
            }
            // rastro do caminho ja andado
            if (run != null && state != EDIT) {
                catPos(now, pos);
                p.setColor(0x66F7A35C);
                int steps = run.path.size() - 1;
                float walked = state == RUN ? (now - phaseStart) / (float) STEP_MS : steps;
                for (int k = 0; k <= Math.min(steps, (int) walked); k++) {
                    int[] q = run.path.get(k);
                    c.drawCircle(cellX(q[1]), cellY(q[0]), cs * 0.09f, p);
                }
            }
            for (int[] k : lv.rocks) drawRock(c, cellX(k[1]), cellY(k[0]), cs);
            if (!cookieEaten) drawCookie(c, cellX(lv.goalC), cellY(lv.goalR), cs * 0.3f, now);

            catPos(now, pos);
            float cx = cellX(pos[1]), cy = cellY(pos[0]);
            float hop = 0;
            if (state == RUN) {
                float t = (now - phaseStart) / (float) STEP_MS;
                hop = (float) Math.abs(Math.sin((t - (int) t) * Math.PI)) * cs * 0.12f;
            } else if (state == WIN) {
                hop = (float) Math.abs(Math.sin((now - phaseStart) / 170.0)) * cs * 0.18f;
            }
            float R = cs * 0.34f;
            p.setColor(0x26000000);
            r.set(cx - R * 0.8f, cy + R * 0.72f, cx + R * 0.8f, cy + R * 0.98f);
            c.drawOval(r, p);
            c.save();
            if (state == BUMP) c.rotate((float) Math.sin((now - phaseStart) / 45.0) * 6f, cx, cy);
            faces.animal(c, BubbleKinds.CAT, cx, cy + cs * 0.06f - hop, R);
            c.restore();
        }

        void drawRock(Canvas c, float x, float y, float cs) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x22000000);
            r.set(x - cs * 0.36f, y + cs * 0.18f, x + cs * 0.36f, y + cs * 0.34f);
            c.drawOval(r, p);
            p.setColor(0xFF9C978F);
            r.set(x - cs * 0.36f, y - cs * 0.26f, x + cs * 0.36f, y + cs * 0.28f);
            c.drawRoundRect(r, cs * 0.24f, cs * 0.22f, p);
            p.setColor(0xFFB9B4AC);
            r.set(x - cs * 0.26f, y - cs * 0.22f, x + cs * 0.14f, y + cs * 0.02f);
            c.drawOval(r, p);
            p.setColor(0xFF85807A);
            c.drawCircle(x + cs * 0.16f, y + cs * 0.12f, cs * 0.05f, p);
        }

        void drawCookie(Canvas c, float x, float y, float rad, long now) {
            float wob = state == EDIT ? (float) Math.sin(now / 400.0) * rad * 0.04f : 0;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFB87A3D);
            c.drawCircle(x, y + rad * 0.08f, rad + wob, p);
            p.setColor(0xFFE0A763);
            c.drawCircle(x, y, rad + wob, p);
            p.setColor(0xFF6B3E1E);
            float[][] chips = {{-0.4f, -0.3f}, {0.35f, -0.4f}, {0.05f, 0.05f}, {-0.3f, 0.4f}, {0.45f, 0.3f}};
            for (float[] k : chips) c.drawCircle(x + k[0] * rad, y + k[1] * rad, rad * 0.13f, p);
        }

        void drawSlots(Canvas c, long now) {
            float shake = now < queueShakeUntil ? (float) Math.sin(now / 25.0) * slotSize * 0.06f : 0;
            int active = -1;
            if (run != null) {
                if (state == RUN) active = Math.min((int) ((now - phaseStart) / STEP_MS), run.path.size() - 2);
                else if (state == BUMP) active = run.bumpAt;
            }
            for (int i = 0; i < slots.size(); i++) {
                RectF s = slots.get(i);
                r.set(s.left + shake, s.top, s.right + shake, s.bottom);
                if (i < queue.size()) {
                    int d = queue.get(i);
                    boolean on = i == active;
                    if (on) {
                        p.setStyle(Paint.Style.FILL);
                        p.setColor(state == BUMP ? 0xFFF08A7E : 0xFFF8D25C);
                        RectF hl = new RectF(r.left - slotSize * 0.1f, r.top - slotSize * 0.1f, r.right + slotSize * 0.1f, r.bottom + slotSize * 0.1f);
                        c.drawRoundRect(hl, slotSize * 0.26f, slotSize * 0.26f, p);
                    }
                    tile(c, r, ARROW[d], ARROW_DARK[d], slotSize * 0.2f);
                    arrow(c, r.centerX(), r.centerY() - slotSize * 0.03f, slotSize * 0.62f, d);
                } else {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(slotSize * 0.05f);
                    p.setColor(0x55A9A49C);
                    RectF in = new RectF(r.left + slotSize * 0.05f, r.top + slotSize * 0.05f, r.right - slotSize * 0.05f, r.bottom - slotSize * 0.05f);
                    c.drawRoundRect(in, slotSize * 0.18f, slotSize * 0.18f, p);
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(0x55A9A49C);
                    c.drawCircle(r.centerX(), r.centerY(), slotSize * 0.06f, p);
                }
            }
        }

        void tile(Canvas c, RectF b, int color, int dark, float rad) {
            float drop = b.height() * 0.08f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(dark);
            RectF sh = new RectF(b.left, b.top + drop, b.right, b.bottom + drop);
            c.drawRoundRect(sh, rad, rad, p);
            p.setColor(color);
            c.drawRoundRect(b, rad, rad, p);
        }

        void drawArrowButton(Canvas c, int d, RectF b, float scale) {
            RectF s = new RectF(b);
            if (scale != 1f) {
                float gx = b.width() * (scale - 1) / 2f, gy = b.height() * (scale - 1) / 2f;
                s.set(b.left - gx, b.top - gy, b.right + gx, b.bottom + gy);
            }
            boolean dim = state != EDIT;
            tile(c, s, dim ? Theme.GREY : ARROW[d], dim ? Theme.GREY_DARK : ARROW_DARK[d], s.width() * 0.22f);
            arrow(c, s.centerX(), s.centerY() - s.height() * 0.02f, s.width() * 0.62f, d);
        }

        /** Seta branca grossa apontando para d (0 = cima), centrada em (x, y), tamanho sz. */
        void arrow(Canvas c, float x, float y, float sz, int d) {
            c.save();
            c.rotate(d * 90, x, y);
            path.reset();
            float h = sz / 2f;
            path.moveTo(x, y - h);
            path.lineTo(x + h * 0.85f, y - h * 0.05f);
            path.lineTo(x + h * 0.32f, y - h * 0.05f);
            path.lineTo(x + h * 0.32f, y + h);
            path.lineTo(x - h * 0.32f, y + h);
            path.lineTo(x - h * 0.32f, y - h * 0.05f);
            path.lineTo(x - h * 0.85f, y - h * 0.05f);
            path.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(Theme.WHITE);
            p.setStrokeJoin(Paint.Join.ROUND);
            c.drawPath(path, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(sz * 0.07f);
            c.drawPath(path, p);
            p.setStyle(Paint.Style.FILL);
            c.restore();
        }

        void drawPlay(Canvas c, float scale) {
            boolean ready = state == EDIT && !queue.isEmpty();
            float R = playR * scale;
            p.setStyle(Paint.Style.FILL);
            p.setColor(ready ? 0xFF2E7D4A : Theme.GREY_DARK);
            c.drawCircle(playX, playY + R * 0.1f, R, p);
            p.setColor(ready ? 0xFF4CAF6A : Theme.GREY);
            c.drawCircle(playX, playY, R, p);
            p.setColor(Theme.WHITE);
            path.reset();
            path.moveTo(playX - R * 0.3f, playY - R * 0.45f);
            path.lineTo(playX + R * 0.5f, playY);
            path.lineTo(playX - R * 0.3f, playY + R * 0.45f);
            path.close();
            p.setStrokeJoin(Paint.Join.ROUND);
            c.drawPath(path, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(R * 0.12f);
            c.drawPath(path, p);
            p.setStyle(Paint.Style.FILL);
        }

        void drawConfetti(Canvas c, float dt) {
            if (confetti.isEmpty()) return;
            float g = cellSize() * 9f, sz = cellSize() * 0.07f;
            for (int i = confetti.size() - 1; i >= 0; i--) {
                Confetti k = confetti.get(i);
                k.vy += g * dt;
                k.x += k.vx * dt;
                k.y += k.vy * dt;
                k.rot += k.vr * dt;
                if (k.y > getHeight() + sz * 4) { confetti.remove(i); continue; }
                c.save();
                c.rotate(k.rot, k.x, k.y);
                p.setColor(k.color);
                c.drawRect(k.x - sz, k.y - sz * 0.6f, k.x + sz, k.y + sz * 0.6f, p);
                c.restore();
            }
        }
    }
}
