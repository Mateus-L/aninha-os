package br.aninhaos.app.games;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import br.aninhaos.app.R;
import br.aninhaos.app.core.KidActivity;
import br.aninhaos.app.core.Prefs;
import br.aninhaos.app.core.Screens;
import br.aninhaos.app.core.Theme;

/**
 * "Gatinha": cuidar de um bichinho (v0.5). Sem texto, sem derrota, sem tempo.
 *
 * Quatro cantinhos (botoes redondos a esquerda):
 *  - Carinho: passar o dedo na gatinha faz ela ronronar; tocar na cabeca, ela mia e pula.
 *  - Comida: arrastar um peixinho do pote ate a boca; ela mastiga (crocante) e lambe os beicos.
 *  - Banho: o sabonete faz espuma onde esfrega; o chuveiro (mangueira flexivel) vai para onde o dedo
 *    levar e a agua cai embaixo dele, tirando a espuma; no fim ela se sacode e brilha.
 *  - Bola: jogar/arremessar a bola; ela quica e a gatinha corre atras, pula e bate com a patinha.
 * Fome, limpeza e diversao caem devagar com o tempo; quando uma esta baixa, aparece um balaozinho
 * com o desenho do que ela quer (tocar no balao leva para o cantinho certo).
 *
 * Desempenho (PXA986 + GC1000): fundos pre-desenhados em bitmap RGB_565 por cenario; particulas
 * com teto; ~25 quadros/s parada e 60 so com interacao.
 */
public class PetActivity extends KidActivity {
    static final String PREFS = "aninha_pet";
    /** Liga o log de quadros/s (logcat, tag AninhaPet) para medir no tablet. Medido em 2026-11-28: parada ~20 (de proposito),
     *  banho com espuma ~42, chuveiro ~35, bola ~50. */
    static final boolean DEBUG_FPS = false;
    // sons
    static final int S_MIAU = 0, S_BOCEJO = 5, S_CROC = 6, S_NHAM = 7, S_MASTIGA = 8, S_ESFREGA = 9, S_PLIM = 10,
            S_POP = 11, S_PINGA = 12, S_SACODE = 13, S_BOLA = 14, S_RONROM = 15, S_CHUVEIRO = 16, S_BRILHO = 17, S_PATO = 18;
    private static final int[] RAW = {R.raw.pet_miau1, R.raw.pet_miau2, R.raw.pet_miau3, R.raw.pet_miau4, R.raw.pet_miau5,
            R.raw.pet_bocejo, R.raw.pet_crocante, R.raw.pet_nham, R.raw.pet_mastiga, R.raw.pet_esfrega, R.raw.pet_plim,
            R.raw.pet_pop, R.raw.pet_pinga, R.raw.pet_sacode, R.raw.pet_bola, R.raw.pet_ronrom, R.raw.pet_chuveiro,
            R.raw.emo_brilho, R.raw.bicho_pato};

    private SoundPool pool;
    private final int[] ids = new int[RAW.length];
    private int purrStream, showerStream;
    private PetView view;
    private PetLogic.Needs needs;
    private final Random rnd = new Random();

    @Override
    @SuppressWarnings("deprecation") // SoundPool.Builder so existe na API 21
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        pool = new SoundPool(8, AudioManager.STREAM_MUSIC, 0);
        for (int i = 0; i < RAW.length; i++) ids[i] = br.aninhaos.app.core.SoundLog.load(pool, this, RAW[i]);
        needs = loadNeeds();
        Screens.Frame f = Screens.kidFrame(this, Theme.ORANGE, Theme.ORANGE_DARK);
        view = new PetView(this);
        f.content.addView(view, Screens.match());
        setContentView(f.root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        needs.decay(System.currentTimeMillis());
        view.resume();
    }

    @Override
    protected void onPause() {
        setPurr(false);
        setShower(false);
        view.pause();
        saveNeeds();
        if (pool != null) br.aninhaos.app.core.SoundLog.autoPause(pool); // #11: nenhum som continua depois de sair do jogo
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (pool != null) pool.release();
        pool = null;
        super.onDestroy();
    }

    private PetLogic.Needs loadNeeds() {
        SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
        long now = System.currentTimeMillis();
        PetLogic.Needs n = new PetLogic.Needs(sp.getLong("ultimo", now));
        n.v[0] = sp.getFloat("fome", 0.6f);
        n.v[1] = sp.getFloat("limpeza", 0.6f);
        n.v[2] = sp.getFloat("diversao", 0.6f);
        n.decay(now);
        return n;
    }

    private void saveNeeds() {
        needs.decay(System.currentTimeMillis());
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putFloat("fome", needs.v[0]).putFloat("limpeza", needs.v[1])
                .putFloat("diversao", needs.v[2]).putLong("ultimo", needs.lastMs).apply();
    }

    void sfx(int which, float vol, float rate) {
        if (pool == null || !Prefs.soundsOn(this)) return;
        br.aninhaos.app.core.SoundLog.play(pool, ids[which], vol, vol, 1, 0, rate);
    }

    void meow() { sfx(S_MIAU + rnd.nextInt(5), 1f, 0.95f + rnd.nextFloat() * 0.15f); }

    void setPurr(boolean on) {
        if (pool == null) return;
        if (on && purrStream == 0 && Prefs.soundsOn(this)) purrStream = br.aninhaos.app.core.SoundLog.play(pool, ids[S_RONROM], 0.9f, 0.9f, 2, -1, 1f);
        else if (!on && purrStream != 0) { br.aninhaos.app.core.SoundLog.stop(pool, purrStream); purrStream = 0; }
    }

    void setShower(boolean on) {
        if (pool == null) return;
        if (on && showerStream == 0 && Prefs.soundsOn(this)) showerStream = br.aninhaos.app.core.SoundLog.play(pool, ids[S_CHUVEIRO], 0.75f, 0.75f, 2, -1, 1f);
        else if (!on && showerStream != 0) { br.aninhaos.app.core.SoundLog.stop(pool, showerStream); showerStream = 0; }
    }

    // =========================================================================================

    static final class Particle {
        static final int HEART = 0, SPARKLE = 1, CRUMB = 2, DROP = 3, SPLASH = 4, BUBBLE = 5, ZZZ = 6, SPRAY = 7;
        int kind, color;
        float x, y, vx, vy, life, max, size, rot;
    }

    static final class Treat {
        static final int BOWL = 0, DRAG = 1, BACK = 2, EATEN = 3;
        float hx, hy, x, y, fromX, fromY, t, pop = 1f;
        int state;
    }

    final class PetView extends View {
        static final int HOME = 0, FOOD = 1, BATH = 2, BALL = 3;
        static final int OWN_NONE = 0, OWN_PET = 1, OWN_SOAP = 2, OWN_SHOWER = 3, OWN_BALL = 4, OWN_TREAT = 10;

        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        final Path path = new Path();
        final CatArt art = new CatArt();
        final CatArt.Pose pose = new CatArt.Pose();
        final List<Particle> parts = new ArrayList<>();
        final Bitmap[] bg = new Bitmap[3];

        int mode = HOME;
        float W, H, railW, floorY, R, catHomeX, catX, catY;
        long last, modeAt;
        boolean running;

        // ponteiros (multitoque): ate 4 dedos, cada um "segura" uma coisa
        final int[] ptrId = {-1, -1, -1, -1};
        final int[] ptrOwn = new int[4];
        final float[] ptrX = new float[4], ptrY = new float[4], ptrDownX = new float[4], ptrDownY = new float[4];
        final long[] ptrDownT = new long[4];
        final float[] ptrMoved = new float[4];

        // expressao e corpo
        int exprEyes = -1, exprMouth = -1;
        long exprUntil, nextBlink, blinkUntil, nextTwitch, lastTouch, sleepyAt;
        float twitchL, twitchR, tailAmp = 0.35f, tailSpeed = 1f, jumpY, jumpV, bob, lookTX, lookTY;
        int chewStage;
        boolean fullMeowed;
        long lastWetHit;
        boolean sleepy, yawned;
        long heartAt, meowAt;

        // comida
        final Treat[] treats = new Treat[4];
        float bowlX, bowlY;
        long chewUntil, chewStart, refillAt, fullUntil;

        // banho
        final PetLogic.Foam foam = new PetLogic.Foam(rnd);
        float soapHX, soapHY, soapX, soapY, soapBackT = 1f, soapFromX, soapFromY, lastRubX, lastRubY;
        float pipeX, pipeY, headHX, headHY, headX, headY, headBackT = 1f, headFromX, headFromY;
        float hoseCX, hoseCY, hoseVX, hoseVY; // ponto de controle da mangueira com mola (balanca)
        float wet, rinseFlash;
        boolean watering;
        long waterOffAt, rubSoundAt, shakeStart, shakeUntil, wetMeowAt;
        /** Secagem: 6 balancadas de 380 ms (pedido da familia, v0.7.2). */
        static final int SHAKES = 6;
        static final long SHAKE_MS = 380;
        int shakesDone;
        float wetAtShake;
        float tubTop;

        // bola
        PetLogic.Ball ball;
        float catVX, walkPhase, batAnim, batSide = 1;
        long batCooldown;
        final float[] ballHist = new float[6]; // x,y,t dos ultimos movimentos com o dedo
        boolean ballHeld;

        PetView(Context c) {
            super(c);
            st.setStyle(Paint.Style.STROKE);
            st.setStrokeCap(Paint.Cap.ROUND);
            st.setStrokeJoin(Paint.Join.ROUND);
            for (int i = 0; i < treats.length; i++) treats[i] = new Treat();
            long now = SystemClock.uptimeMillis();
            nextBlink = now + 1500;
            nextTwitch = now + 2500;
            lastTouch = now;
        }

        void resume() {
            running = true;
            last = 0;
            lastTouch = SystemClock.uptimeMillis();
            invalidate();
        }

        void pause() {
            running = false;
            watering = false;
            for (int i = 0; i < 4; i++) ptrId[i] = -1;
        }

        // ------------------------------------------------------------------ layout

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            W = w;
            H = h;
            railW = Math.min(w * 0.13f, h * 0.24f);
            floorY = h * 0.88f;
            R = h * 0.155f;
            catHomeX = railW + (w - railW) * 0.47f;
            catX = catHomeX;
            catY = floorY - 1.32f * R;
            tubTop = catY + 0.62f * R;
            bowlX = w - (w - railW) * 0.17f;
            bowlY = floorY - R * 0.15f;
            layoutTreats();
            soapHX = railW + (w - railW) * 0.14f;
            soapHY = floorY - R * 1.25f;
            soapX = soapHX;
            soapY = soapHY;
            pipeX = w - (w - railW) * 0.1f;
            pipeY = h * 0.02f;
            headHX = pipeX - R * 0.35f;
            headHY = h * 0.34f;
            headX = headHX;
            headY = headHY;
            hoseCX = pipeX;
            hoseCY = headHY;
            ball = new PetLogic.Ball(catHomeX + R * 2.6f, floorY - R * 0.4f, R * 0.4f);
            for (int i = 0; i < bg.length; i++) { if (bg[i] != null) bg[i].recycle(); bg[i] = null; }
        }

        void layoutTreats() {
            for (int i = 0; i < treats.length; i++) {
                Treat t = treats[i];
                t.hx = bowlX + (i - 1.5f) * R * 0.34f;
                t.hy = bowlY - R * 0.55f - ((i % 2) * R * 0.12f);
                if (t.state != Treat.DRAG) { t.x = t.hx; t.y = t.hy; t.state = Treat.BOWL; }
            }
        }

        // ------------------------------------------------------------------ toque

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            long now = SystemClock.uptimeMillis();
            lastTouch = now;
            if (sleepy) { sleepy = false; express(CatArt.EYE_WIDE, -1, 500); }
            int act = e.getActionMasked();
            switch (act) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_POINTER_DOWN: {
                    int idx = e.getActionIndex();
                    down(e.getPointerId(idx), e.getX(idx), e.getY(idx), now);
                    break;
                }
                case MotionEvent.ACTION_MOVE:
                    for (int i = 0; i < e.getPointerCount(); i++) move(e.getPointerId(i), e.getX(i), e.getY(i), now);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_POINTER_UP: {
                    int idx = e.getActionIndex();
                    up(e.getPointerId(idx), e.getX(idx), e.getY(idx), now, false);
                    break;
                }
                case MotionEvent.ACTION_CANCEL:
                    for (int i = 0; i < 4; i++) if (ptrId[i] >= 0) up(ptrId[i], ptrX[i], ptrY[i], now, true);
                    break;
                default:
                    break;
            }
            invalidate();
            return true;
        }

        int slot(int id) {
            for (int i = 0; i < 4; i++) if (ptrId[i] == id) return i;
            return -1;
        }

        boolean owned(int own) {
            for (int i = 0; i < 4; i++) if (ptrId[i] >= 0 && ptrOwn[i] == own) return true;
            return false;
        }

        void down(int id, float x, float y, long now) {
            int s = -1;
            for (int i = 0; i < 4; i++) if (ptrId[i] < 0) { s = i; break; }
            if (s < 0) return;
            // botoes do trilho
            if (x < railW) {
                int m = railHit(y);
                if (m >= 0 && m != mode) setMode(m, now);
                return;
            }
            // balao de pensamento (pede alguma coisa)
            int need = mode == HOME ? needs.mostNeeded() : -1;
            if (need >= 0 && dist(x, y, bubbleX(), bubbleY()) < R * 0.75f) {
                setMode(need == PetLogic.Needs.FOOD ? FOOD : need == PetLogic.Needs.CLEAN ? BATH : BALL, now);
                return;
            }
            // bolhinhas soltas no ar (estouram)
            for (int i = parts.size() - 1; i >= 0; i--) {
                Particle q = parts.get(i);
                if (q.kind == Particle.BUBBLE && dist(x, y, q.x, q.y) < q.size + R * 0.15f) {
                    popBubble(q);
                    parts.remove(i);
                    return;
                }
            }
            int own = OWN_NONE;
            if (mode == FOOD && chewUntil < now) {
                for (int i = 0; i < treats.length; i++) {
                    Treat t = treats[i];
                    if (t.state == Treat.BOWL && t.pop >= 1f && dist(x, y, t.x, t.y) < R * 0.38f && !owned(OWN_TREAT + i)) {
                        own = OWN_TREAT + i;
                        t.state = Treat.DRAG;
                        sfx(S_PLIM, 0.6f, 1.2f);
                        break;
                    }
                }
            } else if (mode == BATH && duckY > 0 && dist(x, y, duckX, duckY) < R * 0.42f) {
                tapDuck(now); // patinho de borracha: "qua" + pulinho (toque, nao arrasta)
                return;
            } else if (mode == BATH && shakeUntil < now) {
                if (!owned(OWN_SHOWER) && dist(x, y, headX, headY) < R * 0.7f) {
                    own = OWN_SHOWER;
                    headBackT = 1f;
                } else if (!owned(OWN_SOAP) && dist(x, y, soapX, soapY) < R * 0.6f) {
                    own = OWN_SOAP;
                    soapBackT = 1f;
                    lastRubX = x;
                    lastRubY = y;
                }
            } else if (mode == BALL && !owned(OWN_BALL) && dist(x, y, ball.x, ball.y) < ball.r * 1.6f) {
                own = OWN_BALL;
                ballHeld = true;
                ball.vx = ball.vy = 0;
                ballHist[0] = x; ballHist[1] = y; ballHist[2] = now;
                ballHist[3] = x; ballHist[4] = y; ballHist[5] = now;
            }
            if (own == OWN_NONE && onCat(x, y)) own = OWN_PET;
            ptrId[s] = id;
            ptrOwn[s] = own;
            ptrX[s] = ptrDownX[s] = x;
            ptrY[s] = ptrDownY[s] = y;
            ptrDownT[s] = now;
            ptrMoved[s] = 0;
        }

        void move(int id, float x, float y, long now) {
            int s = slot(id);
            if (s < 0) return;
            float dx = x - ptrX[s], dy = y - ptrY[s];
            ptrMoved[s] += (float) Math.hypot(dx, dy);
            ptrX[s] = x;
            ptrY[s] = y;
            int own = ptrOwn[s];
            if (own >= OWN_TREAT) {
                Treat t = treats[own - OWN_TREAT];
                t.x = x;
                t.y = y;
            } else if (own == OWN_SOAP) {
                soapX = x;
                soapY = y;
                rub(x, y, now);
            } else if (own == OWN_SHOWER) {
                headX = clamp(x, railW + R * 0.4f, W - R * 0.3f);
                headY = clamp(y, R * 0.3f, floorY - R * 0.8f);
            } else if (own == OWN_BALL) {
                ball.x = clamp(x, railW + ball.r, W - ball.r);
                ball.y = clamp(y, ball.r, floorY - ball.r);
                System.arraycopy(ballHist, 3, ballHist, 0, 3);
                ballHist[3] = ball.x; ballHist[4] = ball.y; ballHist[5] = now;
            } else if (own == OWN_PET && ptrMoved[s] > R * 0.15f) {
                petting(x, y, now);
            }
        }

        void up(int id, float x, float y, long now, boolean cancel) {
            int s = slot(id);
            if (s < 0) return;
            int own = ptrOwn[s];
            boolean tap = ptrMoved[s] < R * 0.15f && now - ptrDownT[s] < 400;
            ptrId[s] = -1;
            if (own >= OWN_TREAT) {
                Treat t = treats[own - OWN_TREAT];
                // posicao do petisco (segue o dedo), nao a do evento de soltar: mais robusto
                if (!cancel && dist(t.x, t.y, mouthX(), mouthY()) < R * 0.65f) eat(t, now);
                else { t.state = Treat.BACK; t.fromX = t.x; t.fromY = t.y; t.t = 0; sfx(S_PLIM, 0.5f, 0.9f); }
            } else if (own == OWN_SOAP) {
                soapBackT = 0; soapFromX = soapX; soapFromY = soapY;
            } else if (own == OWN_SHOWER) {
                headBackT = 0; headFromX = headX; headFromY = headY;
            } else if (own == OWN_BALL) {
                ballHeld = false;
                float dt = Math.max(16f, ballHist[5] - ballHist[2]) / 1000f;
                if (tap) { ball.vy = -1100f; ball.vx = (rnd.nextFloat() - 0.5f) * 500f; }
                else {
                    ball.vx = clamp((ballHist[3] - ballHist[0]) / dt, -2600f, 2600f);
                    ball.vy = clamp((ballHist[4] - ballHist[1]) / dt, -3000f, 2000f);
                }
            } else if (own == OWN_PET && tap) {
                boop(x, y, now);
            }
        }

        // ------------------------------------------------------------------ modos

        void setMode(int m, long now) {
            mode = m;
            modeAt = now;
            sfx(S_PLIM, 0.8f, 1f);
            hop(0.55f);
            for (int i = 0; i < 4; i++) ptrId[i] = -1;
            watering = false;
            setShower(false);
            setPurr(false);
            ballHeld = false;
            bob = 0;
            if (m != BALL) { catX = catHomeX; catVX = 0; }
            if (m == BALL) { ball.x = catX + R * 2.6f; ball.y = floorY - ball.r - R * 1.5f; ball.vx = 0; ball.vy = 0; }
            if (m == FOOD) { for (Treat t : treats) if (t.state != Treat.EATEN) { t.state = Treat.BOWL; t.x = t.hx; t.y = t.hy; } }
            if (m == BATH) { soapX = soapHX; soapY = soapHY; headX = headHX; headY = headHY; }
            express(CatArt.EYE_HAPPY, CatArt.MOUTH_SMILE, 500);
        }

        int railHit(float y) {
            for (int i = 0; i < 4; i++) if (Math.abs(y - railY(i)) < railR() * 1.15f) return i;
            return -1;
        }

        float railR() { return Math.min(railW * 0.33f, H * 0.09f); }

        float railY(int i) { return H * (0.14f + i * 0.24f); }

        // ------------------------------------------------------------------ reacoes

        void express(int eyes, int mouth, long ms) {
            exprEyes = eyes;
            exprMouth = mouth;
            exprUntil = SystemClock.uptimeMillis() + ms;
        }

        void hop(float strength) { if (jumpY >= 0 && jumpV == 0) jumpV = -R * 6f * strength; }

        boolean onCat(float x, float y) {
            float lx = (x - catX) / R, ly = (y - (catY + jumpY)) / R;
            return PetLogic.onBody(lx, ly) || (ly < PetLogic.HEAD_Y && ly > PetLogic.HEAD_Y - 1.3f && Math.abs(lx) < 0.95f);
        }

        float mouthX() { return catX; }

        float mouthY() { return catY + jumpY + (PetLogic.HEAD_Y + 0.32f) * R; }

        float bubbleX() { return catX + R * 1.45f; }

        float bubbleY() { return catY + (PetLogic.HEAD_Y - 1.25f) * R; }

        /** Barriguinha cheia: so para a festinha depois de comer (lambe os beicos). Nao bloqueia mais a comida:
         *  ela sempre aceita o peixinho (pedido da familia 05/12: a crianca nao entendia a recusa). */
        boolean full() { return needs.v[PetLogic.Needs.FOOD] > 0.97f; }

        void boop(float x, float y, long now) {
            meow();
            hop(0.5f);
            express(CatArt.EYE_HAPPY, CatArt.MOUTH_OPEN, 650);
            for (int i = 0; i < 3; i++) heart(x + (rnd.nextFloat() - 0.5f) * R * 0.5f, y - R * 0.2f);
            needs.add(PetLogic.Needs.FUN, 0.02f);
        }

        void petting(float x, float y, long now) {
            setPurr(true);
            express(CatArt.EYE_HAPPY, CatArt.MOUTH_SMILE, 400);
            pose.blush = true;
            tailAmp = 0.6f;
            if (now - heartAt > 330) { heartAt = now; heart(x, y - R * 0.25f); }
            needs.add(PetLogic.Needs.FUN, 0.0015f);
        }

        void heart(float x, float y) {
            if (parts.size() > 160) return;
            Particle q = new Particle();
            q.kind = Particle.HEART;
            q.x = x; q.y = y;
            q.vx = (rnd.nextFloat() - 0.5f) * R * 0.8f;
            q.vy = -R * (1.6f + rnd.nextFloat());
            q.max = q.life = 1.1f;
            q.size = R * (0.13f + rnd.nextFloat() * 0.07f);
            q.color = rnd.nextInt(3) == 0 ? 0xFFF4A6BE : Theme.RED_SOFT;
            parts.add(q);
        }

        void sparkles(float x, float y, int n, float spread) {
            for (int i = 0; i < n && parts.size() < 200; i++) {
                Particle q = new Particle();
                q.kind = Particle.SPARKLE;
                double a = rnd.nextDouble() * Math.PI * 2;
                float d = spread * rnd.nextFloat();
                q.x = x + (float) Math.cos(a) * d; q.y = y + (float) Math.sin(a) * d;
                q.vy = -R * 0.3f;
                q.max = q.life = 0.6f + rnd.nextFloat() * 0.7f;
                q.size = R * (0.08f + rnd.nextFloat() * 0.1f);
                q.color = rnd.nextBoolean() ? 0xFFFFD45C : 0xFFFFFFFF;
                parts.add(q);
            }
        }

        // ------------------------------------------------------------------ comida

        void eat(Treat t, long now) {
            t.state = Treat.EATEN;
            chewStart = now;
            chewUntil = now + 1300;
            chewStage = 0;
            sfx(S_CROC, 1f, 1f);
            needs.add(PetLogic.Needs.FOOD, 0.2f);
            for (int i = 0; i < 6; i++) crumb();
            boolean empty = true;
            for (Treat o : treats) if (o.state != Treat.EATEN) empty = false;
            if (empty) refillAt = now + 1900;
            if (full()) { fullUntil = chewUntil + 1600; fullMeowed = false; }
        }

        // ------------------------------------------------------------------ patinho de borracha

        float duckX, duckY;   // centro do patinho (atualizado ao desenhar a banheira)
        long duckAt;          // ultimo toque
        static final long DUCK_MS = 650;

        void tapDuck(long now) {
            if (now - duckAt < 350) return; // nao empilha "qua" com toques muito seguidos
            duckAt = now;
            sfx(S_PATO, 0.9f, 1.05f + rnd.nextFloat() * 0.2f);
            for (int i = 0; i < 3; i++) { // bolhinhas que sobem do patinho (da para estourar)
                Particle q = new Particle();
                q.kind = Particle.BUBBLE;
                q.x = duckX + (rnd.nextFloat() - 0.5f) * R * 0.3f;
                q.y = duckY - R * 0.1f;
                q.vx = (rnd.nextFloat() - 0.5f) * R * 0.5f;
                q.vy = -R * (0.5f + rnd.nextFloat() * 0.4f);
                q.max = q.life = 3f + rnd.nextFloat() * 2f;
                q.size = R * (0.07f + rnd.nextFloat() * 0.06f);
                q.rot = rnd.nextFloat() * 6.28f;
                parts.add(q);
            }
        }

        void crumb() {
            Particle q = new Particle();
            q.kind = Particle.CRUMB;
            q.x = mouthX() + (rnd.nextFloat() - 0.5f) * R * 0.3f;
            q.y = mouthY() + R * 0.1f;
            q.vx = (rnd.nextFloat() - 0.5f) * R * 2.5f;
            q.vy = -R * rnd.nextFloat() * 1.5f;
            q.max = q.life = 0.9f;
            q.size = R * (0.035f + rnd.nextFloat() * 0.03f);
            q.color = rnd.nextBoolean() ? 0xFFC98B4E : 0xFFE0A763;
            parts.add(q);
        }

        // ------------------------------------------------------------------ banho

        void rub(float x, float y, long now) {
            float lx = (x - catX) / R, ly = (y - (catY + jumpY)) / R;
            if (!PetLogic.onBody(lx, ly) || y > tubTop) return;
            if (dist(x, y, lastRubX, lastRubY) < R * 0.13f) return;
            lastRubX = x;
            lastRubY = y;
            int n = foam.rub(lx, ly);
            express(CatArt.EYE_HAPPY, CatArt.MOUTH_SMILE, 400);
            pose.blush = true;
            if (now - rubSoundAt > 260) {
                rubSoundAt = now;
                sfx(S_ESFREGA, 0.9f, 0.9f + rnd.nextFloat() * 0.25f);
                if (n > 0 && rnd.nextInt(3) == 0) sfx(S_PLIM, 0.5f, 1.1f + rnd.nextFloat() * 0.3f);
            }
            // bolhinhas soltas sobem do sabonete (da para estourar)
            if (rnd.nextInt(4) == 0) {
                int free = 0;
                for (Particle q : parts) if (q.kind == Particle.BUBBLE) free++;
                if (free < 14) {
                    Particle q = new Particle();
                    q.kind = Particle.BUBBLE;
                    q.x = x; q.y = y;
                    q.vx = (rnd.nextFloat() - 0.5f) * R * 0.5f;
                    q.vy = -R * (0.45f + rnd.nextFloat() * 0.4f);
                    q.max = q.life = 5f + rnd.nextFloat() * 3f;
                    q.size = R * (0.09f + rnd.nextFloat() * 0.12f);
                    q.rot = rnd.nextFloat() * 6.28f;
                    parts.add(q);
                }
            }
        }

        /** Gotas espirrando para o lado da balancada (dir -1 esquerda, 1 direita). */
        void shakeSpray(int dir) {
            for (int i = 0; i < 16; i++) {
                Particle q = new Particle();
                q.kind = Particle.SPRAY;
                double a = (dir > 0 ? 0 : Math.PI) + (rnd.nextDouble() - 0.5) * 1.6;
                float sp = R * (2.5f + rnd.nextFloat() * 3f);
                q.x = catX + (float) Math.cos(a) * R * 0.7f;
                q.y = catY + (float) Math.sin(a) * R * 0.9f - R * 0.5f;
                q.vx = (float) Math.cos(a) * sp; q.vy = (float) Math.sin(a) * sp - R * 2f;
                q.max = q.life = 0.8f;
                q.size = R * (0.05f + rnd.nextFloat() * 0.05f);
                parts.add(q);
            }
        }

        void popBubble(Particle q) {
            sfx(S_POP, 0.9f, 0.9f + rnd.nextFloat() * 0.4f);
            for (int i = 0; i < 6; i++) {
                Particle k = new Particle();
                k.kind = Particle.SPLASH;
                double a = i * Math.PI / 3;
                k.x = q.x; k.y = q.y;
                k.vx = (float) Math.cos(a) * R * 1.2f; k.vy = (float) Math.sin(a) * R * 1.2f;
                k.max = k.life = 0.25f;
                k.size = R * 0.035f;
                k.color = 0xFFFFFFFF;
                parts.add(k);
            }
        }

        void waterStep(float dt, long now) {
            boolean held = owned(OWN_SHOWER);
            if (held && !watering) { watering = true; setShower(true); }
            if (!held && watering) { watering = false; waterOffAt = now; setShower(false); }
            if (watering) {
                int spawn = 4;
                for (int i = 0; i < spawn && parts.size() < 230; i++) {
                    Particle q = new Particle();
                    q.kind = Particle.DROP;
                    q.x = headX + (rnd.nextFloat() - 0.5f) * R * 0.55f;
                    q.y = headY + R * 0.22f;
                    q.vx = (rnd.nextFloat() - 0.5f) * R * 0.6f;
                    q.vy = R * (5f + rnd.nextFloat() * 2f);
                    q.max = q.life = 2f;
                    q.size = R * (0.11f + rnd.nextFloat() * 0.08f);
                    parts.add(q);
                }
            }
            // secar (v0.7.2): sem espuma e sem chuveiro ha meio segundo, qualquer molhadinho -> 6 balancadas
            // seguidas (~2,3 s); cada uma espirra agua e tira 1/6 do molhado. Antes: so com wet > 0,35
            // (molhada de leve ficava ~20 s secando sozinha) e uma sacudida so.
            if (!watering && shakeUntil == 0 && wet > 0.05f && now - waterOffAt > 500 && foam.clean()) {
                shakeStart = now;
                shakeUntil = now + SHAKES * SHAKE_MS;
                shakesDone = 0;
                wetAtShake = wet;
            }
            if (shakeUntil > now) {
                int k = (int) ((now - shakeStart) / SHAKE_MS); // balancada atual (0..5)
                if (k >= shakesDone) {
                    shakesDone = k + 1;
                    if (k % 2 == 0) sfx(S_SACODE, 1f, 0.95f + rnd.nextFloat() * 0.15f);
                    wet = wetAtShake * (1f - shakesDone / (float) SHAKES);
                    shakeSpray(k % 2 == 0 ? -1 : 1);
                }
            }
            if (shakeUntil > 0 && now >= shakeUntil) {
                shakeUntil = 0;
                shakesDone = 0;
                boolean realBath = foam.made >= 10;
                needs.add(PetLogic.Needs.CLEAN, realBath ? 1f : 0.3f);
                foam.reset();
                wet = 0;
                sparkles(catX, catY - R * 0.6f, 24, R * 1.6f);
                sfx(S_BRILHO, 1f, 1f);
                meow();
                hop(0.6f);
                express(CatArt.EYE_HAPPY, CatArt.MOUTH_OPEN, 900);
                for (int i = 0; i < 4; i++) heart(catX + (rnd.nextFloat() - 0.5f) * R * 2f, catY - R * 1.5f);
            }
            if (!watering && shakeUntil == 0) wet = Math.max(0, wet - dt * 0.02f);
            if (watering && now > wetMeowAt && wet > 0.3f && rnd.nextInt(90) == 0) { wetMeowAt = now + 2500; meow(); }
        }

        // ------------------------------------------------------------------ bola

        void ballStep(float dt, long now) {
            float left = railW, right = W;
            if (!ballHeld) {
                float imp = ball.step(dt, left, right, floorY);
                if (imp > 250f) sfx(S_BOLA, Math.min(1f, imp / 1800f + 0.15f), 0.95f + rnd.nextFloat() * 0.1f);
            }
            // gatinha corre atras quando a bola esta longe
            float dx = ball.x - catX;
            boolean onGround = jumpY >= 0 && jumpV == 0;
            float want = 0;
            boolean playful = now < lastTouch + 7000; // depois de um tempo sem a crianca, ela senta e so olha
            if (!ballHeld && playful && Math.abs(dx) > R * 1.1f) want = Math.signum(dx) * R * 4.2f;
            catVX += (want - catVX) * Math.min(1f, dt * 6f);
            catX = clamp(catX + catVX * dt, railW + R * 1.2f, W - R * 1.85f); // o rabo cabe na tela
            if (Math.abs(catVX) > R * 0.5f) walkPhase += dt * 11f;
            // pula para pegar a bola que vem caindo por cima
            if (onGround && playful && !ballHeld && Math.abs(dx) < R * 1.0f && ball.y < catY - R * 2.6f && ball.vy > 0
                    && ball.y > catY - R * 4.5f) {
                jumpV = -R * 7.5f;
            }
            // bate com a patinha quando a bola esta perto
            float headY0 = catY + jumpY + PetLogic.HEAD_Y * R;
            boolean nearLow = Math.abs(dx) < R * 1.35f && ball.y > catY - R * 0.4f;
            boolean nearHead = Math.abs(dx) < R * 1.2f && Math.abs(ball.y - headY0) < R * 1.3f && jumpY < -R * 0.3f;
            if (playful && !ballHeld && (nearLow || nearHead) && now > batCooldown) {
                batCooldown = now + 650;
                batAnim = 1f;
                batSide = dx >= 0 ? 1 : -1;
                float away = (catX < (railW + W) / 2f) ? 1 : -1;
                if (rnd.nextInt(3) == 0) away = -away;
                ball.vx = away * R * (4.5f + rnd.nextFloat() * 3f);
                ball.vy = -R * (6f + rnd.nextFloat() * 3f);
                sfx(S_BOLA, 0.9f, 1.15f);
                if (rnd.nextInt(3) == 0) meow();
                express(CatArt.EYE_HAPPY, CatArt.MOUTH_OPEN, 450);
                heart(ball.x, ball.y);
                needs.add(PetLogic.Needs.FUN, 0.05f);
            }
            batAnim = Math.max(0, batAnim - dt * 3.2f);
        }

        // ------------------------------------------------------------------ quadro

        int frames;
        long fpsAt, drawNs;

        @Override
        protected void onDraw(Canvas c) {
            long t0 = System.nanoTime();
            onDraw2(c);
            drawNs += System.nanoTime() - t0;
            frames++;
            long now = SystemClock.uptimeMillis();
            if (DEBUG_FPS && now - fpsAt > 3000) {
                if (fpsAt > 0) android.util.Log.d("AninhaPet", "quadros/s " + (frames * 1000 / (now - fpsAt)) + " desenho ms " + (drawNs / 1000000 / Math.max(1, frames)) + " particulas " + parts.size() + " espuma " + foam.blobs.size());
                fpsAt = now; frames = 0; drawNs = 0;
            }
        }

        void onDraw2(Canvas c) {
            long now = SystemClock.uptimeMillis();
            float dt = last == 0 ? 0.016f : Math.min(0.05f, (now - last) / 1000f);
            last = now;
            float t = now / 1000f;
            update(dt, now, t);

            int scene = mode == BATH ? 1 : mode == BALL ? 2 : 0;
            if (bg[scene] == null) bg[scene] = makeBg(scene);
            c.drawBitmap(bg[scene], 0, 0, null);

            if (mode == FOOD) drawBowl(c, now);
            if (mode == BATH) drawSoapDish(c);

            // gatinha (sacudindo no fim do banho)
            float shakeX = 0;
            if (shakeUntil > now) {
                // uma balancada = uma ida e volta inteira; forte no meio de cada uma
                float ph = ((now - shakeStart) % SHAKE_MS) / (float) SHAKE_MS;
                float swing = (float) Math.sin(ph * Math.PI * 2) * (float) Math.sin(ph * Math.PI);
                shakeX = swing * R * 0.16f;
                pose.lean = swing * 0.35f; // cabeca acompanha a balancada
            }
            art.draw(c, catX + shakeX, catY + jumpY + bob, R, pose);
            if (mode == BATH) {
                drawFoam(c, shakeX, now);
                drawTub(c);
            }
            if (mode == BALL) drawBall(c);
            if (mode == FOOD) drawTreats(c, now);
            drawParticles(c, dt);
            if (mode == BATH) {
                drawSoap(c);
                drawShower(c);
            }
            if (mode == HOME) drawThought(c, t);
            drawRail(c, now);

            boolean busy = mode != HOME || !parts.isEmpty() || jumpV != 0 || jumpY != 0 || anyPointer() || bob != 0
                    || now < exprUntil;
            if (running) {
                if (busy) postInvalidateOnAnimation();
                else postInvalidateDelayed(40);
            }
        }

        boolean anyPointer() {
            for (int i = 0; i < 4; i++) if (ptrId[i] >= 0) return true;
            return false;
        }

        void update(float dt, long now, float t) {
            needs.decay(System.currentTimeMillis());
            // pulo
            if (jumpV != 0 || jumpY < 0) {
                jumpV += R * 24f * dt;
                jumpY += jumpV * dt;
                if (jumpY >= 0) { jumpY = 0; jumpV = 0; }
            }
            // carinho acabou: para o ronrom
            boolean petting = false;
            for (int i = 0; i < 4; i++) if (ptrId[i] >= 0 && ptrOwn[i] == OWN_PET && ptrMoved[i] > R * 0.15f) petting = true;
            boolean soaping = owned(OWN_SOAP) && mode == BATH;
            setPurr(petting || (soaping && now - rubSoundAt < 600));
            if (!petting && !soaping) { pose.blush = false; tailAmp += (0.35f - tailAmp) * dt * 2f; }

            // piscar e mexer orelhas
            if (now > nextBlink) { blinkUntil = now + 140; nextBlink = now + 2500 + rnd.nextInt(3500); }
            if (now > nextTwitch) {
                if (rnd.nextBoolean()) twitchL = 0.35f; else twitchR = 0.35f;
                nextTwitch = now + 1800 + rnd.nextInt(4000);
            }
            twitchL *= (float) Math.pow(0.02, dt);
            twitchR *= (float) Math.pow(0.02, dt);

            // sono: depois de um tempo sem toque no cantinho do carinho, boceja e fica sonolenta
            if (mode == HOME && !anyPointer()) {
                long idle = now - lastTouch;
                if (idle > 22000 && !yawned) { yawned = true; sfx(S_BOCEJO, 1f, 1f); express(CatArt.EYE_SLEEPY, CatArt.MOUTH_OPEN, 1400); }
                if (idle > 24000 && !sleepy) sleepy = true;
                if (sleepy && rnd.nextInt(70) == 0) zzz();
            } else { yawned = false; sleepy = false; }

            // balao de pensamento mia de vez em quando
            if (mode == HOME && needs.mostNeeded() >= 0 && now > meowAt && now - lastTouch > 4000) {
                meowAt = now + 9000 + rnd.nextInt(5000);
                if (!sleepy) meow();
            }

            // olhar: segue o dedo / a bola / o peixinho
            float tx = 0, ty = 0;
            boolean target = false;
            for (int i = 0; i < 4; i++) if (ptrId[i] >= 0) { tx = ptrX[i]; ty = ptrY[i]; target = true; }
            if (mode == BALL) { tx = ball.x; ty = ball.y; target = true; }
            if (target) {
                float hx = catX, hy = catY + PetLogic.HEAD_Y * R;
                float d = Math.max(1f, (float) Math.hypot(tx - hx, ty - hy));
                lookTX = (tx - hx) / d;
                lookTY = (ty - hy) / d;
            } else {
                lookTX = (float) Math.sin(t * 0.7f) * 0.3f;
                lookTY = 0.1f;
            }
            pose.lookX += (lookTX - pose.lookX) * Math.min(1f, dt * 8f);
            pose.lookY += (lookTY - pose.lookY) * Math.min(1f, dt * 8f);

            // modos
            int eyes = sleepy ? CatArt.EYE_SLEEPY : CatArt.EYE_OPEN, mouth = CatArt.MOUTH_SMILE;
            float mouthOpen = 0;
            pose.pawL = pose.pawR = 0;
            pose.earsDown += ((mode == BATH ? wet * 0.8f : 0) - pose.earsDown) * Math.min(1f, dt * 5f);
            pose.lean += (0 - pose.lean) * Math.min(1f, dt * 6f);
            if (mode == FOOD) {
                updateTreats(dt, now);
                // boca abre quando o peixinho chega perto
                float best = 99;
                for (int i = 0; i < 4; i++) {
                    if (ptrId[i] >= 0 && ptrOwn[i] >= OWN_TREAT) best = Math.min(best, dist(ptrX[i], ptrY[i], mouthX(), mouthY()) / R);
                }
                if (best < 2.4f) { // sempre abre a boca: nao existe mais "nao quero"
                    eyes = CatArt.EYE_WIDE;
                    mouth = CatArt.MOUTH_OPEN;
                    mouthOpen = clamp((2.4f - best) / 1.6f, 0, 1);
                }
                if (chewUntil > now) {
                    float ph = (now - chewStart) / 1000f;
                    mouth = CatArt.MOUTH_OPEN;
                    mouthOpen = 0.15f + 0.35f * (float) Math.abs(Math.sin(ph * 14));
                    eyes = CatArt.EYE_HAPPY;
                    pose.blush = true;
                    if (ph > 0.45f && chewStage == 0) { chewStage = 1; sfx(S_NHAM, 0.9f, 1f); }
                    if (ph > 0.85f && chewStage == 1) { chewStage = 2; sfx(S_MASTIGA, 0.9f, 1f); }
                    if (rnd.nextInt(8) == 0) crumb();
                } else if (fullUntil > now) {
                    mouth = CatArt.MOUTH_LICK;
                    eyes = CatArt.EYE_HAPPY;
                    float ph = (now % 600) / 600f;
                    pose.pawL = pose.pawR = 0.25f + 0.15f * (float) Math.sin(ph * 6.28f); // esfrega a barriguinha
                    if (!fullMeowed) { fullMeowed = true; meow(); for (int i = 0; i < 3; i++) heart(catX, catY - R); }
                }
            } else if (mode == BATH) {
                updateBath(dt, now);
                if (watering && now - lastWetHit < 200) { eyes = CatArt.EYE_SQUEEZE; }
            } else if (mode == BALL) {
                ballStep(dt, now);
                if (ballHeld) eyes = CatArt.EYE_WIDE;
                if (batAnim > 0) { if (batSide > 0) pose.pawR = batAnim; else pose.pawL = batAnim; }
                if (Math.abs(catVX) > R * 0.5f) {
                    pose.pawL = Math.max(pose.pawL, 0.18f * (0.5f + 0.5f * (float) Math.sin(walkPhase)));
                    pose.pawR = Math.max(pose.pawR, 0.18f * (0.5f - 0.5f * (float) Math.sin(walkPhase)));
                    pose.lean = Math.signum(catVX) * 0.12f;
                    bob = -Math.abs((float) Math.sin(walkPhase)) * R * 0.12f;
                } else { bob *= 0.8f; if (Math.abs(bob) < 0.5f) bob = 0; }
                tailAmp = 0.6f;
                tailSpeed = 2f;
            }
            if (mode != BALL) tailSpeed += (1f - tailSpeed) * dt;
            if (now < exprUntil) {
                if (exprEyes >= 0) eyes = exprEyes;
                if (exprMouth >= 0) { mouth = exprMouth; if (mouth == CatArt.MOUTH_OPEN) mouthOpen = Math.max(mouthOpen, 0.6f); }
            }
            if (now < blinkUntil && eyes == CatArt.EYE_OPEN) eyes = CatArt.EYE_BLINK;
            pose.eyes = eyes;
            pose.mouth = mouth;
            pose.mouthOpen = mouthOpen;
            pose.breath = (float) Math.sin(t * 2.1f);
            pose.tail = (float) Math.sin(t * 2.6f * tailSpeed) * tailAmp;
            pose.earL = -twitchL;
            pose.earR = -twitchR;
            pose.wet = mode == BATH ? wet : 0;
            if (needs.mood() > 0.7f && !pose.blush && mode == HOME) pose.blush = (now / 4000) % 3 == 0;

            // particulas
            for (int i = parts.size() - 1; i >= 0; i--) {
                Particle q = parts.get(i);
                q.life -= dt;
                if (q.life <= 0) { parts.remove(i); continue; }
                switch (q.kind) {
                    case Particle.HEART:
                    case Particle.ZZZ:
                        q.x += q.vx * dt; q.y += q.vy * dt; q.vx *= 0.97f;
                        break;
                    case Particle.SPARKLE:
                        q.y += q.vy * dt; q.rot += dt * 3;
                        break;
                    case Particle.BUBBLE:
                        q.rot += dt * 2.5f;
                        q.x += (q.vx + (float) Math.sin(q.rot) * R * 0.25f) * dt;
                        q.y += q.vy * dt;
                        if (q.y < -q.size) q.life = 0;
                        break;
                    case Particle.DROP:
                        dropStep(q, dt);
                        break;
                    default: // migalha, respingo, spray: com gravidade
                        q.vy += R * 14f * dt;
                        q.x += q.vx * dt; q.y += q.vy * dt;
                        if (q.kind == Particle.CRUMB && q.y > floorY) { q.y = floorY; q.vy = 0; q.vx *= 0.8f; }
                }
            }
        }

        void dropStep(Particle q, float dt) {
            q.vy += R * 16f * dt;
            float ny = q.y + q.vy * dt;
            q.x += q.vx * dt;
            float lx = (q.x - catX) / R;
            float top = PetLogic.topAt(lx);
            float topY = Float.isNaN(top) ? Float.NaN : catY + jumpY + top * R;
            if (!Float.isNaN(topY) && q.y < topY && ny >= topY && topY < tubTop) {
                // bateu na gatinha: molha e tira a espuma naquela faixa
                wet = Math.min(1f, wet + 0.012f);
                lastWetHit = SystemClock.uptimeMillis();
                if (foam.rinse(lx - 0.09f, lx + 0.09f, top - 0.05f) > 0) rinseFlash = 1f;
                q.life = 0;
                if (rnd.nextInt(3) == 0) splash(q.x, topY, 2);
                return;
            }
            if (ny > tubTop + R * 0.1f && Math.abs(q.x - catX) < R * 1.6f) { // caiu na banheira
                q.life = 0;
                if (rnd.nextInt(4) == 0) splash(q.x, tubTop + R * 0.1f, 2);
                return;
            }
            if (ny > floorY) {
                q.life = 0;
                if (rnd.nextInt(3) == 0) splash(q.x, floorY, 3);
                return;
            }
            q.y = ny;
        }

        void splash(float x, float y, int n) {
            for (int i = 0; i < n && parts.size() < 240; i++) {
                Particle k = new Particle();
                k.kind = Particle.SPLASH;
                k.x = x; k.y = y;
                k.vx = (rnd.nextFloat() - 0.5f) * R * 3f;
                k.vy = -R * (1.5f + rnd.nextFloat() * 1.5f);
                k.max = k.life = 0.35f;
                k.size = R * (0.03f + rnd.nextFloat() * 0.03f);
                k.color = 0xFFBFE6FA;
                parts.add(k);
            }
        }

        void zzz() {
            Particle q = new Particle();
            q.kind = Particle.ZZZ;
            q.x = catX + R * 0.6f;
            q.y = catY + (PetLogic.HEAD_Y - 0.8f) * R;
            q.vx = R * 0.4f;
            q.vy = -R * 0.6f;
            q.max = q.life = 2f;
            q.size = R * 0.3f;
            parts.add(q);
        }

        void updateTreats(float dt, long now) {
            for (int i = 0; i < treats.length; i++) {
                Treat t = treats[i];
                if (t.state == Treat.BACK) {
                    t.t = Math.min(1f, t.t + dt / 0.35f);
                    float e = t.t * t.t * (3 - 2 * t.t);
                    t.x = t.fromX + (t.hx - t.fromX) * e;
                    t.y = t.fromY + (t.hy - t.fromY) * e - (float) Math.sin(t.t * Math.PI) * R * 0.5f;
                    if (t.t >= 1f) t.state = Treat.BOWL;
                }
                if (t.pop < 1f) t.pop = Math.min(1f, t.pop + dt * 3f);
            }
            if (refillAt > 0 && now > refillAt) {
                refillAt = 0;
                for (Treat t : treats) { t.state = Treat.BOWL; t.x = t.hx; t.y = t.hy; t.pop = 0; }
                sfx(S_PLIM, 0.8f, 1.3f);
                sparkles(bowlX, bowlY - R * 0.5f, 8, R * 0.6f);
            }
        }

        void updateBath(float dt, long now) {
            if (soapBackT < 1f) {
                soapBackT = Math.min(1f, soapBackT + dt / 0.4f);
                float e = soapBackT * soapBackT * (3 - 2 * soapBackT);
                soapX = soapFromX + (soapHX - soapFromX) * e;
                soapY = soapFromY + (soapHY - soapFromY) * e;
            }
            if (headBackT < 1f) {
                headBackT = Math.min(1f, headBackT + dt / 0.5f);
                float e = headBackT * headBackT * (3 - 2 * headBackT);
                headX = headFromX + (headHX - headFromX) * e;
                headY = headFromY + (headHY - headFromY) * e;
            }
            // mangueira: o ponto de controle segue (com mola) um ponto abaixo do meio do caminho
            float tx = (pipeX + headX) / 2f, sag = Math.max(R * 0.6f, Math.abs(headX - pipeX) * 0.35f);
            float ty = Math.max(pipeY, headY) + sag;
            hoseVX += ((tx - hoseCX) * 60f - hoseVX * 7f) * dt;
            hoseVY += ((ty - hoseCY) * 60f - hoseVY * 7f) * dt;
            hoseCX += hoseVX * dt;
            hoseCY += hoseVY * dt;
            waterStep(dt, now);
            rinseFlash = Math.max(0, rinseFlash - dt * 3f);
        }

        // ------------------------------------------------------------------ desenho

        void drawRail(Canvas c, long now) {
            p.setColor(0x66FFFFFF);
            r.set(0, 0, railW, H);
            c.drawRect(r, p);
            int[] col = {0xFFF4A6BE, Theme.ORANGE, Theme.BLUE, Theme.GREEN};
            int[] dark = {0xFFE07C9A, Theme.ORANGE_DARK, Theme.BLUE_DARK, Theme.GREEN_DARK};
            float rr = railR(), x = railW / 2f;
            for (int i = 0; i < 4; i++) {
                float y = railY(i);
                boolean sel = i == mode;
                float k = sel ? 1.08f : 0.92f;
                // pede atencao quando a necessidade esta baixa
                int need = i == FOOD ? PetLogic.Needs.FOOD : i == BATH ? PetLogic.Needs.CLEAN : i == BALL ? PetLogic.Needs.FUN : -1;
                boolean low = need >= 0 && needs.low(need) && !sel;
                if (low) k *= 1f + 0.06f * (float) Math.sin(now / 180.0);
                float rad = rr * k;
                if (sel) { p.setColor(Theme.WHITE); c.drawCircle(x, y, rad + rr * 0.14f, p); }
                p.setColor(dark[i]);
                c.drawCircle(x, y + rad * 0.09f, rad, p);
                p.setColor(col[i]);
                c.drawCircle(x, y, rad, p);
                railIcon(c, i, x, y, rad * 0.62f);
                if (low) { p.setColor(Theme.RED_SOFT); c.drawCircle(x + rad * 0.72f, y - rad * 0.72f, rad * 0.2f, p); }
            }
        }

        void railIcon(Canvas c, int i, float x, float y, float s) {
            switch (i) {
                case HOME: heartShape(c, x, y + s * 0.08f, s * 0.95f, Theme.WHITE); break;
                case FOOD: fish(c, x, y, s * 1.5f, Theme.WHITE, Theme.ORANGE_DARK, 0); break;
                case BATH:
                    p.setColor(Theme.WHITE);
                    c.drawCircle(x - s * 0.35f, y + s * 0.2f, s * 0.42f, p);
                    c.drawCircle(x + s * 0.3f, y - s * 0.25f, s * 0.32f, p);
                    c.drawCircle(x + s * 0.42f, y + s * 0.4f, s * 0.2f, p);
                    p.setColor(Theme.BLUE);
                    c.drawCircle(x - s * 0.47f, y + s * 0.08f, s * 0.1f, p);
                    break;
                default: drawBallAt(c, x, y, s * 0.85f, 0.4f, false);
            }
        }

        void drawThought(Canvas c, float t) {
            int need = needs.mostNeeded();
            if (need < 0 || jumpV != 0) return;
            float bx = bubbleX(), by = bubbleY() + (float) Math.sin(t * 2.2f) * R * 0.06f;
            p.setColor(0x22000000);
            c.drawCircle(bx, by + R * 0.06f, R * 0.62f, p);
            p.setColor(Theme.WHITE);
            c.drawCircle(bx, by, R * 0.62f, p);
            c.drawCircle(catX + R * 0.95f, catY + (PetLogic.HEAD_Y - 0.65f) * R, R * 0.12f, p);
            c.drawCircle(catX + R * 0.78f, catY + (PetLogic.HEAD_Y - 0.4f) * R, R * 0.07f, p);
            float s = R * 0.42f;
            if (need == PetLogic.Needs.FOOD) fish(c, bx, by, s * 1.6f, Theme.ORANGE, Theme.ORANGE_DARK, 0);
            else if (need == PetLogic.Needs.CLEAN) {
                p.setColor(Theme.BLUE);
                c.drawCircle(bx - s * 0.3f, by + s * 0.15f, s * 0.38f, p);
                c.drawCircle(bx + s * 0.32f, by - s * 0.2f, s * 0.28f, p);
                c.drawCircle(bx + s * 0.38f, by + s * 0.38f, s * 0.16f, p);
            } else drawBallAt(c, bx, by, s * 0.8f, t, false);
        }

        void drawBowl(Canvas c, long now) {
            float w = R * 1.55f, h = R * 0.55f;
            p.setColor(0x22000000);
            r.set(bowlX - w * 0.55f, bowlY + h * 0.1f, bowlX + w * 0.55f, bowlY + h * 0.45f);
            c.drawOval(r, p);
            p.setColor(0xFFC25F7E);
            r.set(bowlX - w / 2, bowlY - h * 0.75f, bowlX + w / 2, bowlY + h * 0.35f);
            c.drawRoundRect(r, h * 0.5f, h * 0.5f, p);
            p.setColor(0xFFE88AA6);
            r.set(bowlX - w / 2, bowlY - h * 0.8f, bowlX + w / 2, bowlY - h * 0.45f);
            c.drawOval(r, p);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(bowlX - w * 0.25f, bowlY - h * 0.15f, h * 0.08f, p);
            c.drawCircle(bowlX, bowlY - h * 0.05f, h * 0.08f, p);
            c.drawCircle(bowlX + w * 0.25f, bowlY - h * 0.15f, h * 0.08f, p);
        }

        void drawTreats(Canvas c, long now) {
            for (int i = 0; i < treats.length; i++) {
                Treat t = treats[i];
                if (t.state == Treat.EATEN) continue;
                float s = R * 0.5f * (t.state == Treat.DRAG ? 1.25f : 1f) * (0.3f + 0.7f * t.pop);
                float wob = t.state == Treat.BOWL ? (float) Math.sin(now / 300.0 + i) * 0.12f : 0;
                fish(c, t.x, t.y, s, i % 2 == 0 ? 0xFF7EC3E8 : 0xFFF2A65A, i % 2 == 0 ? 0xFF4E95C2 : 0xFFD9822B, wob);
            }
        }

        /** Peixinho (petisco) centrado em (x, y), comprimento s. */
        void fish(Canvas c, float x, float y, float s, int color, int dark, float rot) {
            c.save();
            c.rotate((float) Math.toDegrees(rot), x, y);
            p.setColor(dark);
            c.save();
            c.translate(x, y);
            c.drawPath(shape(SH_FISHTAIL, Math.round(s)), p);
            c.restore();
            p.setColor(color);
            r.set(x - s * 0.5f, y - s * 0.24f, x + s * 0.28f, y + s * 0.24f);
            c.drawOval(r, p);
            p.setColor(Theme.TEXT);
            c.drawCircle(x - s * 0.3f, y - s * 0.04f, s * 0.05f, p);
            st.setColor(dark);
            st.setStrokeWidth(s * 0.04f);
            c.drawLine(x - s * 0.08f, y - s * 0.16f, x - s * 0.08f, y + s * 0.16f, st);
            c.restore();
        }

        void drawSoapDish(Canvas c) {
            p.setColor(0xFFB9DCEB);
            r.set(soapHX - R * 0.55f, soapHY + R * 0.15f, soapHX + R * 0.55f, soapHY + R * 0.32f);
            c.drawRoundRect(r, R * 0.1f, R * 0.1f, p);
        }

        void drawSoap(Canvas c) {
            float w = R * 0.75f, h = R * 0.42f;
            boolean held = owned(OWN_SOAP);
            float k = held ? 1.1f : 1f;
            p.setColor(0xFFE07C9A);
            r.set(soapX - w / 2 * k, soapY - h / 2 * k + h * 0.12f, soapX + w / 2 * k, soapY + h / 2 * k + h * 0.12f);
            c.drawRoundRect(r, h * 0.45f, h * 0.45f, p);
            p.setColor(0xFFF4A6BE);
            r.set(soapX - w / 2 * k, soapY - h / 2 * k, soapX + w / 2 * k, soapY + h / 2 * k);
            c.drawRoundRect(r, h * 0.45f, h * 0.45f, p);
            p.setColor(0x99FFFFFF);
            r.set(soapX - w * 0.32f, soapY - h * 0.32f, soapX + w * 0.05f, soapY - h * 0.12f);
            c.drawRoundRect(r, h * 0.1f, h * 0.1f, p);
            heartShape(c, soapX + w * 0.15f, soapY + h * 0.05f, h * 0.35f, 0xCCFFFFFF);
        }

        Path hose = new Path();
        long hoseKey = Long.MIN_VALUE;

        void drawShower(Canvas c) {
            // cano na parede e mangueira flexivel (curva com mola)
            st.setColor(0xFF9AA7B0);
            st.setStrokeWidth(R * 0.16f);
            // so remonta a mangueira quando ela mexe (parada, o Android reaproveita a forma)
            long key = ((long) Math.round(hoseCX) << 48) ^ ((long) Math.round(hoseCY) << 32) ^ ((long) Math.round(headX) << 16) ^ Math.round(headY);
            if (key != hoseKey) {
                hoseKey = key;
                hose = new Path();
                hose.moveTo(pipeX, pipeY);
                hose.cubicTo(pipeX, Math.round(hoseCY * 0.6f + pipeY * 0.4f), Math.round(hoseCX), Math.round(hoseCY),
                        Math.round(headX + R * 0.05f), Math.round(headY - R * 0.25f));
            }
            c.drawPath(hose, st);
            st.setColor(0xFFC3CDD4);
            st.setStrokeWidth(R * 0.09f);
            c.drawPath(hose, st);
            p.setColor(0xFF9AA7B0);
            r.set(pipeX - R * 0.2f, 0, pipeX + R * 0.2f, pipeY + R * 0.18f);
            c.drawRoundRect(r, R * 0.06f, R * 0.06f, p);
            // suporte na parede (onde o chuveiro descansa)
            p.setColor(0xFFB3BEC6);
            r.set(headHX - R * 0.12f, headHY - R * 0.62f, headHX + R * 0.12f, headHY - R * 0.4f);
            c.drawRoundRect(r, R * 0.05f, R * 0.05f, p);
            // chuveiro: cabo + ducha redonda virada para baixo
            boolean held = owned(OWN_SHOWER);
            float k = held ? 1.1f : 1f;
            p.setColor(0xFFB3BEC6);
            r.set(headX - R * 0.07f, headY - R * 0.4f * k, headX + R * 0.07f, headY);
            c.drawRoundRect(r, R * 0.05f, R * 0.05f, p);
            p.setColor(0xFF8D9AA3);
            r.set(headX - R * 0.36f * k, headY - R * 0.12f, headX + R * 0.36f * k, headY + R * 0.24f * k);
            c.drawOval(r, p);
            p.setColor(0xFFD6DEE3);
            r.set(headX - R * 0.36f * k, headY - R * 0.16f, headX + R * 0.36f * k, headY + R * 0.14f * k);
            c.drawOval(r, p);
            p.setColor(0xFF7FB8DA);
            for (int i = -2; i <= 2; i++) c.drawCircle(headX + i * R * 0.11f * k, headY + R * 0.02f, R * 0.025f, p);
        }

        void drawTub(Canvas c) {
            float l = catX - R * 1.75f, rt = catX + R * 1.75f, top = tubTop, bot = floorY + R * 0.05f;
            // agua com espuma na borda
            p.setColor(0xFFFFFFFF);
            for (int i = 0; i < 9; i++) c.drawCircle(l + R * 0.25f + i * (rt - l - R * 0.5f) / 8f, top + R * 0.04f, R * 0.17f, p);
            p.setColor(0xFFF4C9D8);
            r.set(l, top, rt, bot);
            c.drawRoundRect(r, R * 0.45f, R * 0.45f, p);
            p.setColor(0xFFFBE3EC);
            r.set(l, top, rt, top + R * 0.18f);
            c.drawRoundRect(r, R * 0.1f, R * 0.1f, p);
            p.setColor(0xFFE0A5BB);
            r.set(l + R * 0.25f, bot - R * 0.05f, l + R * 0.5f, bot + R * 0.14f);
            c.drawRoundRect(r, R * 0.06f, R * 0.06f, p);
            r.set(rt - R * 0.5f, bot - R * 0.05f, rt - R * 0.25f, bot + R * 0.14f);
            c.drawRoundRect(r, R * 0.06f, R * 0.06f, p);
            // patinho de borracha: ao toque da um pulinho, amassa e balanca
            float dx = rt - R * 0.55f, dy = top - R * 0.05f;
            duckX = dx; duckY = dy;
            float k = (SystemClock.uptimeMillis() - duckAt) / (float) DUCK_MS;
            boolean anim = duckAt > 0 && k < 1f;
            if (anim) {
                float q = (float) Math.sin(k * Math.PI);
                c.save();
                c.translate(dx, dy - q * R * 0.28f);
                c.rotate((float) Math.sin(k * Math.PI * 3) * 14f * (1f - k));
                c.scale(1f + 0.12f * (1f - q), 1f - 0.12f * (1f - q) + 0.08f * q);
                c.translate(-dx, -dy);
            }
            p.setColor(0xFFFFD45C);
            r.set(dx - R * 0.22f, dy - R * 0.1f, dx + R * 0.22f, dy + R * 0.12f);
            c.drawOval(r, p);
            c.drawCircle(dx - R * 0.12f, dy - R * 0.17f, R * 0.12f, p);
            p.setColor(0xFFF2A65A);
            r.set(dx - R * 0.33f, dy - R * 0.2f, dx - R * 0.2f, dy - R * 0.12f);
            c.drawOval(r, p);
            p.setColor(Theme.TEXT);
            c.drawCircle(dx - R * 0.15f, dy - R * 0.2f, R * 0.025f, p);
            if (anim) c.restore();
        }

        // Espuma: desenhada numa imagem so quando muda (esfregar/enxaguar) e colada inteira a cada quadro.
        // 100 bolhas x 3 circulos = 300 chamadas por quadro derrubavam o tablet para ~30 quadros/s.
        Bitmap foamBmp;
        int foamSeen = -1, foamMadeSeen = -1;

        void drawFoam(Canvas c, float shakeX, long now) {
            if (foam.blobs.isEmpty()) return;
            int bw = Math.round(R * 2.5f), bh = Math.round(R * 3.4f);
            float ox = bw / 2f, oy = (-PetLogic.HEAD_Y + 1.05f) * R; // centro da gatinha dentro da imagem
            if (foamBmp == null || foamBmp.getWidth() != bw) {
                if (foamBmp != null) foamBmp.recycle();
                foamBmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
                foamSeen = -1;
            }
            if (foamSeen != foam.blobs.size() || foamMadeSeen != foam.made) {
                foamSeen = foam.blobs.size();
                foamMadeSeen = foam.made;
                foamBmp.eraseColor(0);
                Canvas fc = new Canvas(foamBmp);
                for (float[] b : foam.blobs) {
                    float x = ox + b[0] * R, y = oy + b[1] * R, rad = b[2] * R;
                    p.setColor(0xFFDCEFFA);
                    fc.drawCircle(x, y + rad * 0.12f, rad, p);
                    p.setColor(0xFFFFFFFF);
                    fc.drawCircle(x, y, rad * 0.92f, p);
                    p.setColor(0xFFBFE6FA);
                    fc.drawCircle(x + rad * 0.35f, y - rad * 0.35f, rad * 0.18f, p);
                }
            }
            float wob = (float) Math.sin(now / 300.0) * R * 0.01f;
            c.drawBitmap(foamBmp, catX + shakeX - ox, catY + jumpY + bob - oy + wob, null);
        }

        void drawBall(Canvas c) {
            // sombra no chao (diminui quando a bola sobe)
            float hgt = Math.max(0, floorY - ball.y - ball.r);
            float k = Math.max(0.3f, 1f - hgt / (H * 0.8f));
            p.setColor(0x22000000);
            r.set(ball.x - ball.r * k, floorY - ball.r * 0.16f * k, ball.x + ball.r * k, floorY + ball.r * 0.16f * k);
            c.drawOval(r, p);
            drawBallAt(c, ball.x, ball.y, ball.r * (ballHeld ? 1.08f : 1f), ball.spin, false);
        }

        void drawBallAt(Canvas c, float x, float y, float rad, float spin, boolean white) {
            p.setColor(white ? Theme.WHITE : 0xFFF06A6A);
            c.drawCircle(x, y, rad, p);
            st.setStrokeWidth(rad * 0.22f);
            st.setColor(white ? Theme.GREEN_DARK : 0xFFFFD45C);
            c.save();
            c.rotate((float) Math.toDegrees(spin), x, y);
            r.set(x - rad * 0.75f, y - rad * 1.1f, x + rad * 0.75f, y + rad * 1.1f);
            c.drawArc(r, -60, 120, false, st);
            st.setColor(white ? Theme.GREEN_DARK : 0xFF7EC3E8);
            c.drawArc(r, 120, 120, false, st);
            c.restore();
            if (!white) {
                p.setColor(0x88FFFFFF);
                c.drawCircle(x - rad * 0.35f, y - rad * 0.4f, rad * 0.2f, p);
            }
        }

        float[] lines = new float[400];

        void drawParticles(Canvas c, float dt) {
            int nl = 0;
            for (Particle q : parts) {
                if (q.kind != Particle.DROP) continue;
                if (lines.length < (nl + 1) * 4) lines = java.util.Arrays.copyOf(lines, lines.length * 2);
                lines[nl * 4] = q.x; lines[nl * 4 + 1] = q.y - q.size; lines[nl * 4 + 2] = q.x; lines[nl * 4 + 3] = q.y;
                nl++;
            }
            if (nl > 0) { // agua do chuveiro: todas as gotas numa chamada so
                st.setColor(0xCC7FC4EC);
                st.setStrokeWidth(R * 0.045f);
                c.drawLines(lines, 0, nl * 4, st);
            }
            for (Particle q : parts) {
                float a = Math.min(1f, q.life / (q.max * 0.4f));
                switch (q.kind) {
                    case Particle.HEART:
                        heartShape(c, q.x, q.y, q.size, (q.color & 0x00FFFFFF) | ((int) (a * 255) << 24));
                        break;
                    case Particle.SPARKLE:
                        float tw = 0.55f + 0.45f * (float) Math.abs(Math.sin(q.rot * 3));
                        sparkle(c, q.x, q.y, q.size, (q.color & 0x00FFFFFF) | ((int) (a * tw * 255) << 24));
                        break;
                    case Particle.BUBBLE:
                        st.setStrokeWidth(q.size * 0.12f);
                        st.setColor(0xAAFFFFFF);
                        float br = Math.round(q.size);
                        c.drawCircle(q.x, q.y, br, st);
                        p.setColor(0x33BFE6FA);
                        c.drawCircle(q.x, q.y, br, p);
                        p.setColor(0xCCFFFFFF);
                        c.drawCircle(q.x - br * 0.35f, q.y - br * 0.35f, Math.round(br * 0.18f), p);
                        break;
                    case Particle.DROP:
                        break; // ja desenhadas acima
                    case Particle.ZZZ:
                        st.setColor((0x7A7A85) | ((int) (a * 200) << 24));
                        st.setStrokeWidth(q.size * 0.14f);
                        c.save();
                        c.translate(q.x, q.y);
                        c.drawPath(shape(SH_Z, Math.round(q.size)), st);
                        c.restore();
                        break;
                    case Particle.SPRAY:
                        p.setColor(0xCC9ED6F5);
                        c.drawCircle(q.x, q.y, Math.max(1, Math.round(q.size)), p);
                        break;
                    default:
                        p.setColor((q.color & 0x00FFFFFF) | ((int) (a * 255) << 24));
                        c.drawCircle(q.x, q.y, Math.max(1, Math.round(q.size)), p);
                }
            }
        }

        void heartShape(Canvas c, float x, float y, float s, int color) {
            p.setColor(color);
            c.save();
            c.translate(x, y);
            c.drawPath(shape(SH_HEART, Math.max(2, Math.round(s))), p);
            c.restore();
        }

        void sparkle(Canvas c, float x, float y, float s, int color) {
            p.setColor(color);
            c.save();
            c.translate(x, y);
            c.drawPath(shape(SH_SPARK, Math.max(2, Math.round(s))), p);
            c.restore();
        }

        // ------------------------------------------------------------------ cenarios (bitmap)

        Bitmap makeBg(int scene) {
            int w = Math.max(1, (int) W), h = Math.max(1, (int) H);
            Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565);
            Canvas c = new Canvas(b);
            Paint q = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
            if (scene == 0) { // quarto
                q.setShader(new LinearGradient(0, 0, 0, floorY, 0xFFFFF3E3, 0xFFFDE3C8, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, w, floorY, q);
                q.setShader(null);
                // janela
                float wx = w * 0.72f, wy = h * 0.1f, ww = w * 0.18f, wh = h * 0.32f;
                q.setColor(0xFFFFFFFF);
                r.set(wx - 8, wy - 8, wx + ww + 8, wy + wh + 8);
                c.drawRoundRect(r, 14, 14, q);
                q.setColor(0xFFBFE3F7);
                r.set(wx, wy, wx + ww, wy + wh);
                c.drawRoundRect(r, 10, 10, q);
                q.setColor(0xFFFFFFFF);
                c.drawCircle(wx + ww * 0.3f, wy + wh * 0.35f, wh * 0.1f, q);
                c.drawCircle(wx + ww * 0.42f, wy + wh * 0.32f, wh * 0.13f, q);
                c.drawCircle(wx + ww * 0.55f, wy + wh * 0.36f, wh * 0.09f, q);
                c.drawRect(wx + ww / 2 - 3, wy, wx + ww / 2 + 3, wy + wh, q);
                c.drawRect(wx, wy + wh / 2 - 3, wx + ww, wy + wh / 2 + 3, q);
                // quadrinho com coracao
                float px = railW + (w - railW) * 0.12f, py = h * 0.14f;
                q.setColor(0xFFE8833A);
                r.set(px, py, px + h * 0.18f, py + h * 0.2f);
                c.drawRoundRect(r, 8, 8, q);
                q.setColor(0xFFFFF6EC);
                r.set(px + 7, py + 7, px + h * 0.18f - 7, py + h * 0.2f - 7);
                c.drawRoundRect(r, 5, 5, q);
                Paint keep = p;
                heartShape(c, px + h * 0.09f, py + h * 0.1f, h * 0.045f, Theme.RED_SOFT);
                p.setColor(keep.getColor());
                // chao de madeira
                q.setColor(0xFFE9C9A0);
                c.drawRect(0, floorY, w, h, q);
                q.setColor(0xFFDDB98C);
                for (int i = 0; i < 4; i++) c.drawRect(0, floorY + i * (h - floorY) / 4f, w, floorY + i * (h - floorY) / 4f + 2, q);
                q.setColor(0xFFD8B086);
                c.drawRect(0, floorY - 6, w, floorY, q);
                // tapete redondo debaixo da gatinha
                q.setColor(0xFFC9B3EC);
                r.set(catHomeX - R * 2.3f, floorY - R * 0.22f, catHomeX + R * 2.3f, floorY + R * 0.38f);
                c.drawOval(r, q);
                q.setColor(0xFFDCCBF3);
                r.set(catHomeX - R * 1.8f, floorY - R * 0.12f, catHomeX + R * 1.8f, floorY + R * 0.28f);
                c.drawOval(r, q);
            } else if (scene == 1) { // banheiro: azulejos
                q.setColor(0xFFE3F3F9);
                c.drawRect(0, 0, w, floorY, q);
                q.setColor(0xFFCFE7F1);
                float tile = h * 0.11f;
                for (float y = tile; y < floorY; y += tile) c.drawRect(0, y - 1.5f, w, y + 1.5f, q);
                for (float x = 0; x < w; x += tile) c.drawRect(x - 1.5f, 0, x + 1.5f, floorY, q);
                q.setColor(0xFFBFDCE8);
                c.drawRect(0, floorY, w, h, q);
                q.setColor(0xFFAFD0DE);
                for (float x = 0; x < w; x += tile * 1.5f) c.drawRect(x - 1.5f, floorY, x + 1.5f, h, q);
                // prateleira do sabonete
                q.setColor(0xFFFFFFFF);
                r.set(soapHX - R * 0.75f, soapHY + R * 0.28f, soapHX + R * 0.75f, soapHY + R * 0.4f);
                c.drawRoundRect(r, R * 0.05f, R * 0.05f, q);
            } else { // jardim
                q.setShader(new LinearGradient(0, 0, 0, floorY, 0xFFBFE3F7, 0xFFE8F6FC, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, w, floorY, q);
                q.setShader(null);
                q.setColor(0xFFFFE08A);
                c.drawCircle(w * 0.86f, h * 0.14f, h * 0.08f, q);
                q.setColor(0xFFFFFFFF);
                float[][] clouds = {{0.32f, 0.12f}, {0.6f, 0.2f}};
                for (float[] k : clouds) {
                    c.drawCircle(w * k[0], h * k[1], h * 0.05f, q);
                    c.drawCircle(w * k[0] + h * 0.06f, h * k[1] - h * 0.02f, h * 0.065f, q);
                    c.drawCircle(w * k[0] + h * 0.13f, h * k[1], h * 0.045f, q);
                }
                q.setColor(0xFFB8E0B0);
                r.set(-w * 0.1f, floorY - h * 0.2f, w * 0.55f, floorY + h * 0.2f);
                c.drawOval(r, q);
                q.setColor(0xFFA5D79E);
                r.set(w * 0.4f, floorY - h * 0.16f, w * 1.1f, floorY + h * 0.2f);
                c.drawOval(r, q);
                // cerquinha
                q.setColor(0xFFFFFFFF);
                for (float x = railW; x < w; x += h * 0.09f) {
                    r.set(x, floorY - h * 0.17f, x + h * 0.045f, floorY);
                    c.drawRoundRect(r, h * 0.02f, h * 0.02f, q);
                }
                c.drawRect(railW, floorY - h * 0.13f, w, floorY - h * 0.11f, q);
                q.setColor(0xFF8CCB86);
                c.drawRect(0, floorY, w, h, q);
                q.setColor(0xFF7DBF77);
                for (float x = 6; x < w; x += h * 0.07f) {
                    r.set(x, floorY + (x * 7 % 23), x + 4, floorY + (x * 7 % 23) + h * 0.03f);
                    c.drawRoundRect(r, 2, 2, q);
                }
                // florzinhas
                int[] fl = {0xFFF4A6BE, 0xFFFFD45C, 0xFFFFFFFF};
                for (int i = 0; i < 7; i++) {
                    float fx = railW + (w - railW) * (0.06f + i * 0.14f), fy = floorY + (h - floorY) * (0.35f + (i % 3) * 0.2f);
                    q.setColor(fl[i % 3]);
                    for (int k = 0; k < 5; k++) {
                        double a = k * Math.PI * 2 / 5;
                        c.drawCircle(fx + (float) Math.cos(a) * h * 0.012f, fy + (float) Math.sin(a) * h * 0.012f, h * 0.009f, q);
                    }
                    q.setColor(0xFFF2A65A);
                    c.drawCircle(fx, fy, h * 0.007f, q);
                }
            }
            return b;
        }

        // Formas com Path ficam em cache por (tipo, tamanho inteiro) e sao desenhadas com translate:
        // no Android 4.2 um Path montado de novo a cada quadro e rasterizado e enviado a GPU toda vez.
        final java.util.HashMap<Long, Path> shapes = new java.util.HashMap<>();
        static final int SH_HEART = 1, SH_SPARK = 2, SH_FISHTAIL = 3, SH_Z = 4;

        Path shape(int kind, int size) {
            long key = ((long) kind << 32) | (size & 0xffffffffL);
            Path pa = shapes.get(key);
            if (pa != null) return pa;
            pa = new Path();
            float sz = size;
            if (kind == SH_HEART) {
                pa.moveTo(0, sz * 0.75f);
                pa.cubicTo(-sz * 1.25f, -sz * 0.1f, -sz * 0.55f, -sz * 1.05f, 0, -sz * 0.35f);
                pa.cubicTo(sz * 0.55f, -sz * 1.05f, sz * 1.25f, -sz * 0.1f, 0, sz * 0.75f);
                pa.close();
            } else if (kind == SH_SPARK) {
                pa.moveTo(0, -sz);
                pa.quadTo(0, 0, sz, 0);
                pa.quadTo(0, 0, 0, sz);
                pa.quadTo(0, 0, -sz, 0);
                pa.quadTo(0, 0, 0, -sz);
                pa.close();
            } else if (kind == SH_FISHTAIL) {
                pa.moveTo(sz * 0.18f, 0);
                pa.lineTo(sz * 0.5f, -sz * 0.22f);
                pa.lineTo(sz * 0.5f, sz * 0.22f);
                pa.close();
            } else {
                float h = sz * 0.5f;
                pa.moveTo(-h, -h);
                pa.lineTo(h, -h);
                pa.lineTo(-h, h);
                pa.lineTo(h, h);
            }
            if (shapes.size() > 300) shapes.clear();
            shapes.put(key, pa);
            return pa;
        }

        float dist(float x1, float y1, float x2, float y2) { return (float) Math.hypot(x1 - x2, y1 - y2); }

        float clamp(float v, float lo, float hi) { return v < lo ? lo : (v > hi ? hi : v); }
    }
}
