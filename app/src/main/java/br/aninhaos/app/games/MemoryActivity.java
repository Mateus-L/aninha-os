package br.aninhaos.app.games;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import br.aninhaos.app.core.Icons;
import br.aninhaos.app.core.KidActivity;
import br.aninhaos.app.core.Screens;
import br.aninhaos.app.core.Sound;
import br.aninhaos.app.core.Theme;
import br.aninhaos.app.core.Widgets;

/**
 * Jogo da memoria com figuras (sem texto). Niveis: 3 pares (2x3) -> 4 pares (2x4) -> 6 pares (3x4), subindo so a
 * cada 3 partidas completas (v0.10.5; antes subia a cada partida e ficava dificil rapido demais).
 * Erro nao e punido: as cartas so voltam depois de um tempinho. Ao terminar: festa + botao "de novo".
 */
public class MemoryActivity extends KidActivity {
    private static final int[][] LEVELS = MemoryLogic.LEVELS; // linhas, colunas
    private Board board;
    private Widgets.RoundButton again;
    private int level, wins;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Screens.Frame f = Screens.kidFrame(this, Theme.LILAC, Theme.LILAC_DARK);
        board = new Board(this);
        f.content.addView(board, Screens.match());
        again = new Widgets.RoundButton(this, Theme.ORANGE, Theme.ORANGE_DARK, Icons.Kind.PLAY);
        int s = Theme.dp(this, 130);
        f.content.addView(again, new FrameLayout.LayoutParams(s, s, Gravity.CENTER));
        again.setVisibility(View.GONE);
        again.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                level = MemoryLogic.levelFor(wins);
                again.setVisibility(View.GONE);
                board.deal(LEVELS[level][0], LEVELS[level][1]);
            }
        });
        setContentView(f.root);
        board.post(new Runnable() {
            @Override
            public void run() { board.deal(LEVELS[0][0], LEVELS[0][1]); }
        });
    }

    void onWin() {
        wins++;
        Sound.get(this).play(Sound.WIN);
        again.setVisibility(View.VISIBLE);
        Widgets.popIn(again);
    }

    static final class Card {
        Icons.Kind face;
        int color;
        boolean up, done;
        float flip = 0f; // 0 = verso, 1 = figura (animado)
        RectF r = new RectF();
    }

    final class Board extends View {
        private final Icons.Kind[] faces = {Icons.Kind.STAR, Icons.Kind.HEART, Icons.Kind.SUN, Icons.Kind.MOON, Icons.Kind.FLOWER, Icons.Kind.FISH};
        private final int[] colors = {Theme.YELLOW, Theme.PINK, Theme.ORANGE, Theme.BLUE_DARK, Theme.LILAC_DARK, Theme.GREEN_DARK};
        private final List<Card> cards = new ArrayList<>();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Handler h = new Handler(Looper.getMainLooper());
        private Card first, second;
        private boolean locked;
        private int rows, cols;

        Board(Context c) { super(c); }

        void deal(int rows, int cols) {
            this.rows = rows;
            this.cols = cols;
            cards.clear();
            first = second = null;
            locked = false;
            int pairs = rows * cols / 2;
            List<Integer> idx = new ArrayList<>();
            for (int i = 0; i < faces.length; i++) idx.add(i);
            Collections.shuffle(idx);
            for (int i = 0; i < pairs; i++) {
                int k = idx.get(i);
                for (int t = 0; t < 2; t++) {
                    Card cd = new Card();
                    cd.face = faces[k];
                    cd.color = colors[k];
                    cards.add(cd);
                }
            }
            Collections.shuffle(cards);
            layoutCards();
            invalidate();
        }

        private void layoutCards() {
            if (getWidth() == 0 || rows == 0) return;
            float pad = Theme.dp(getContext(), 14);
            float cw = (getWidth() - pad * (cols + 1)) / cols;
            float ch = (getHeight() - pad * (rows + 1)) / rows;
            float size = Math.min(cw, ch * 1.0f);
            float ox = (getWidth() - (size * cols + pad * (cols - 1))) / 2f;
            float oy = (getHeight() - (size * rows + pad * (rows - 1))) / 2f;
            for (int i = 0; i < cards.size(); i++) {
                int r = i / cols, c = i % cols;
                float x = ox + c * (size + pad), y = oy + r * (size + pad);
                cards.get(i).r.set(x, y, x + size, y + size);
            }
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) { layoutCards(); }

        @Override
        protected void onDraw(Canvas c) {
            for (Card cd : cards) {
                float sx = Math.abs(cd.flip * 2 - 1); // largura aparente durante o giro
                boolean showFace = cd.flip >= 0.5f;
                float cx = cd.r.centerX(), w = cd.r.width() * Math.max(0.04f, sx) / 2f;
                RectF r = new RectF(cx - w, cd.r.top, cx + w, cd.r.bottom);
                float rad = cd.r.width() * 0.14f;
                p.setColor(showFace ? Theme.GREY : Theme.ORANGE_DARK);
                c.drawRoundRect(new RectF(r.left, r.top + 5, r.right, r.bottom + 5), rad, rad, p);
                p.setColor(showFace ? Theme.WHITE : Theme.ORANGE);
                c.drawRoundRect(r, rad, rad, p);
                c.save();
                c.scale(Math.max(0.04f, sx), 1f, cx, cd.r.centerY());
                if (showFace) {
                    Icons.draw(c, cd.face, cx, cd.r.centerY(), cd.r.width() * 0.7f, cd.color, Theme.WHITE);
                } else {
                    Icons.star(c, cx, cd.r.centerY(), cd.r.width() * 0.18f, 0x88FFFFFF);
                }
                c.restore();
                if (cd.done) {
                    p.setColor(0x33A9D9B6);
                    c.drawRoundRect(cd.r, rad, rad, p);
                }
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() != MotionEvent.ACTION_DOWN || locked) return true;
            for (Card cd : cards) {
                if (cd.r.contains(e.getX(), e.getY()) && !cd.up && !cd.done) { tap(cd); break; }
            }
            return true;
        }

        private void tap(Card cd) {
            Sound.get(getContext()).play(Sound.FLIP);
            flip(cd, true);
            if (first == null) { first = cd; return; }
            second = cd;
            locked = true;
            if (first.face == second.face) {
                h.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        first.done = second.done = true;
                        Sound.get(getContext()).play(Sound.TAP);
                        first = second = null;
                        locked = false;
                        invalidate();
                        if (allDone()) onWin();
                    }
                }, 450);
            } else {
                h.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        flip(first, false);
                        flip(second, false);
                        first = second = null;
                        locked = false;
                    }
                }, 1000);
            }
        }

        private boolean allDone() {
            for (Card cd : cards) if (!cd.done) return false;
            return true;
        }

        private void flip(final Card cd, boolean up) {
            cd.up = up;
            ValueAnimator a = ValueAnimator.ofFloat(cd.flip, up ? 1f : 0f);
            a.setDuration(260);
            a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator v) {
                    cd.flip = (Float) v.getAnimatedValue();
                    invalidate();
                }
            });
            a.start();
        }
    }
}
