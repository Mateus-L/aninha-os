package br.aninhaos.app.games;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import br.aninhaos.app.R;
import br.aninhaos.app.core.KidActivity;
import br.aninhaos.app.core.Prefs;
import br.aninhaos.app.core.Screens;
import br.aninhaos.app.core.Theme;

/**
 * Bolhas (B5): bolhas de tamanhos e cores variados sobem; tocar estoura (som + faiscas).
 * 50% comuns, 40% com um emoji amigavel e 10% com um bichinho (BubbleKinds), cada um com som proprio.
 * Sons reais, leves e curtos (BigSoundBank e Freesound, todos CC0; ver docs/CREDITOS_SONS.md):
 * risadinha, sininhos, beijo, boing, "yay", beijinhos, "uau!"; gato, cachorro, cabra, vaca, pato, galinha e porco.
 * Sem pontos, sem derrota, sem tempo. No maximo 12 bolhas e 60 faiscas (leve para o PXA988).
 */
public class BubblesActivity extends KidActivity {
    private Field field;
    private SoundPool pool;
    private int popId;
    private final int[] emojiSound = new int[BubbleKinds.EMOJIS];
    private final int[] animalSound = new int[BubbleKinds.ANIMALS];

    @Override
    @SuppressWarnings("deprecation") // SoundPool.Builder so existe na API 21
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        pool = new SoundPool(6, AudioManager.STREAM_MUSIC, 0);
        popId = br.aninhaos.app.core.SoundLog.load(pool, this, R.raw.som_bolha);
        int[] em = new int[BubbleKinds.EMOJIS];
        em[BubbleKinds.SMILE] = R.raw.emo_risada;
        em[BubbleKinds.STAR_EYES] = R.raw.emo_brilho;
        em[BubbleKinds.KISS] = R.raw.emo_beijo;
        em[BubbleKinds.WINK] = R.raw.emo_boing;
        em[BubbleKinds.PARTY] = R.raw.emo_festa;
        em[BubbleKinds.LOVE] = R.raw.emo_amor;
        em[BubbleKinds.SURPRISE] = R.raw.emo_surpresa;
        for (int i = 0; i < em.length; i++) emojiSound[i] = br.aninhaos.app.core.SoundLog.load(pool, this, em[i]);
        int[] an = new int[BubbleKinds.ANIMALS];
        an[BubbleKinds.CAT] = R.raw.bicho_gato;
        an[BubbleKinds.DOG] = R.raw.bicho_cachorro;
        an[BubbleKinds.GOAT] = R.raw.bicho_cabra;
        an[BubbleKinds.COW] = R.raw.bicho_vaca;
        an[BubbleKinds.DUCK] = R.raw.bicho_pato;
        an[BubbleKinds.HEN] = R.raw.bicho_galinha;
        an[BubbleKinds.PIG] = R.raw.bicho_porco;
        for (int i = 0; i < an.length; i++) animalSound[i] = br.aninhaos.app.core.SoundLog.load(pool, this, an[i]);

        Screens.Frame f = Screens.kidFrame(this, Theme.BLUE, Theme.BLUE_DARK);
        field = new Field(this);
        f.content.addView(field, Screens.match());
        setContentView(f.root);
    }

    @Override
    protected void onResume() { super.onResume(); field.running = true; field.last = SystemClock.uptimeMillis(); field.postInvalidateOnAnimation(); }

    @Override
    protected void onPause() {
        field.running = false;
        if (pool != null) br.aninhaos.app.core.SoundLog.autoPause(pool); // #11: nenhum som continua depois de sair do jogo
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (pool != null) pool.release();
        pool = null;
        super.onDestroy();
    }

    void popSound(Bubble b) {
        if (pool == null || !Prefs.soundsOn(this)) return;
        // todos os arquivos tem o mesmo volume (-20 LUFS); com emoji/bichinho o "pop" fica baixinho por baixo
        float popVol = b.kind == BubbleKinds.PLAIN ? 1f : 0.35f;
        br.aninhaos.app.core.SoundLog.play(pool, popId, popVol, popVol, 1, 0, 1f);
        if (b.kind == BubbleKinds.EMOJI) br.aninhaos.app.core.SoundLog.play(pool, emojiSound[b.variant], 1f, 1f, 2, 0, 1f);
        else if (b.kind == BubbleKinds.ANIMAL) br.aninhaos.app.core.SoundLog.play(pool, animalSound[b.variant], 1f, 1f, 2, 0, 1f);
    }

    static final class Bubble { float x, y, r, vy, phase; int color, kind, variant; }

    static final class Spark { float x, y, vx, vy, life; int color; }

    final class Field extends View {
        private final int[] colors = {Theme.ORANGE, Theme.BLUE, Theme.LILAC, Theme.PINK, Theme.GREEN, Theme.YELLOW,
                0xFF6FCFC8, 0xFFF08A7E, 0xFFA88AD8, 0xFF7DBF90};
        private static final int MAX_BUBBLES = 12;
        private final List<Bubble> bubbles = new ArrayList<>();
        private final List<Spark> sparks = new ArrayList<>();
        private final Random rnd = new Random();
        private final Faces faces = new Faces();
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), ring = new Paint(Paint.ANTI_ALIAS_FLAG), shine = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean running;
        long last, nextSpawn;
        private int lastEmoji = -1, lastAnimal = -1;

        Field(Context c) {
            super(c);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(Theme.dp(c, 3));
            ring.setColor(0xAAFFFFFF);
            shine.setColor(0xCCFFFFFF);
        }

        private void spawn() {
            if (getWidth() == 0) return;
            Bubble b = new Bubble();
            float h = getHeight();
            b.kind = BubbleKinds.kind(rnd.nextDouble());
            if (b.kind == BubbleKinds.EMOJI) {
                b.variant = lastEmoji = BubbleKinds.pickVariant(BubbleKinds.EMOJIS, lastEmoji, rnd.nextDouble());
            } else if (b.kind == BubbleKinds.ANIMAL) {
                b.variant = lastAnimal = BubbleKinds.pickVariant(BubbleKinds.ANIMALS, lastAnimal, rnd.nextDouble());
            }
            // comuns: de bem pequenas a grandes; com desenho: sempre grandes o bastante para ver o rosto
            float min = b.kind == BubbleKinds.PLAIN ? 0.045f : 0.10f, span = b.kind == BubbleKinds.PLAIN ? 0.11f : 0.06f;
            b.r = h * (min + rnd.nextFloat() * span);
            b.x = b.r + rnd.nextFloat() * (getWidth() - 2 * b.r);
            b.y = h + b.r;
            // bolhas pequenas sobem um pouco mais rapido (parece mais natural)
            b.vy = h * (0.09f + rnd.nextFloat() * 0.08f) * (1.25f - b.r / h * 2f);
            b.phase = rnd.nextFloat() * 6.28f;
            b.color = colors[rnd.nextInt(colors.length)];
            bubbles.add(b);
        }

        @Override
        protected void onDraw(Canvas c) {
            long now = SystemClock.uptimeMillis();
            float dt = Math.min(0.05f, (now - last) / 1000f);
            last = now;
            if (running && now >= nextSpawn && bubbles.size() < MAX_BUBBLES) {
                spawn();
                nextSpawn = now + 450 + rnd.nextInt(600);
            }
            Iterator<Bubble> it = bubbles.iterator();
            while (it.hasNext()) {
                Bubble b = it.next();
                b.y -= b.vy * dt;
                b.phase += dt * 1.6f;
                float x = b.x + (float) Math.sin(b.phase) * b.r * 0.25f;
                if (b.y < -b.r) { it.remove(); continue; }
                boolean art = b.kind != BubbleKinds.PLAIN;
                fill.setColor((b.color & 0x00FFFFFF) | (art ? 0x70000000 : 0xB0000000));
                c.drawCircle(x, b.y, b.r, fill);
                if (b.kind == BubbleKinds.EMOJI) faces.emoji(c, b.variant, x, b.y + b.r * 0.06f, b.r * 0.58f);
                else if (b.kind == BubbleKinds.ANIMAL) faces.animal(c, b.variant, x, b.y + b.r * 0.08f, b.r * 0.6f);
                c.drawCircle(x, b.y, b.r, ring);
                c.drawCircle(x - b.r * 0.4f, b.y - b.r * 0.45f, b.r * (art ? 0.12f : 0.18f), shine);
            }
            Iterator<Spark> si = sparks.iterator();
            while (si.hasNext()) {
                Spark s = si.next();
                s.life -= dt * 1.8f;
                if (s.life <= 0) { si.remove(); continue; }
                s.x += s.vx * dt;
                s.y += s.vy * dt;
                s.vy += getHeight() * 0.8f * dt;
                fill.setColor(s.color);
                fill.setAlpha((int) (255 * s.life));
                c.drawCircle(s.x, s.y, Theme.dp(getContext(), 6) * s.life + 2, fill);
            }
            fill.setAlpha(255);
            if (running) postInvalidateOnAnimation();
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
                int i = e.getActionIndex();
                pop(e.getX(i), e.getY(i));
            }
            return true;
        }

        private void pop(float tx, float ty) {
            for (int k = bubbles.size() - 1; k >= 0; k--) {
                Bubble b = bubbles.get(k);
                float x = b.x + (float) Math.sin(b.phase) * b.r * 0.25f;
                float dx = tx - x, dy = ty - b.y;
                // area de toque generosa para dedos pequenos (bolhas pequeninas ganham ainda mais folga)
                float hit = Math.max(b.r * 1.25f, Theme.dp(getContext(), 34));
                if (dx * dx + dy * dy <= hit * hit) {
                    bubbles.remove(k);
                    popSound(b);
                    int n = b.kind == BubbleKinds.PLAIN ? 8 : 12;
                    for (int s = 0; s < n && sparks.size() < 60; s++) {
                        Spark sp = new Spark();
                        double ang = s * 2 * Math.PI / n + rnd.nextFloat() * 0.4;
                        float v = getHeight() * (0.4f + rnd.nextFloat() * 0.4f);
                        sp.x = x;
                        sp.y = b.y;
                        sp.vx = (float) Math.cos(ang) * v;
                        sp.vy = (float) Math.sin(ang) * v;
                        sp.life = 1f;
                        sp.color = b.kind == BubbleKinds.PLAIN ? b.color : colors[rnd.nextInt(colors.length)];
                        sparks.add(sp);
                    }
                    return;
                }
            }
        }
    }
}
