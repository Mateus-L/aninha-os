package br.aninhaos.app.games;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import java.io.File;

import br.aninhaos.app.R;
import br.aninhaos.app.core.AppLog;
import br.aninhaos.app.core.KidActivity;
import br.aninhaos.app.core.Prefs;
import br.aninhaos.app.core.Screens;

/**
 * "Carrinho" (v0.6.6): a gatinha passeia de carro e a paisagem vai passando devagar.
 * 8 cenarios em sequencia (fazenda, praia, floresta, cidade, montanha com neve, campo de flores, lago e noite),
 * trocando aos poucos (as cores se misturam). Ao fundo acontecem coisas de cada lugar: vaca, porco, galinha,
 * cabra, cachorro correndo junto, gato no muro, pato no lago, peixe pulando, barco, aviao, balao, borboletas,
 * coelho pulando, arco-iris, estrela cadente, neve caindo, passarinhos (17 tipos).
 * Toque no carro: buzina e pulinho. Toque num bicho: ele faz o som dele e pula. Sons das Bolhas reaproveitados.
 * Sem objetivo nem placar: e para olhar e cutucar. Sequencia e sorteio em {@link CarLogic} (testada na JVM).
 *
 * v0.7.0: carro conversivel (a gatinha aparece inteira da cintura para cima, com para-brisa e volante; toque
 * nela = miau) e musica propria do passeio em loop: Android/data/br.aninhaos.app/files/musica/carrinho.ogg
 * (escolhida pela familia, fora do APK/repo). Sem o arquivo, toca a trilha geral como antes. Sair do jogo para
 * tudo na hora (musica e efeitos).
 */
public class CarActivity extends KidActivity {
    static final int S_VACA = 0, S_PORCO = 1, S_GALINHA = 2, S_CABRA = 3, S_CACHORRO = 4, S_GATO = 5, S_PATO = 6,
            S_BOLHA = 7, S_BRILHO = 8, S_FUU = 9, S_BUZINA = 10, S_BOING = 11, S_SINO = 12, S_RISADA = 13;
    private static final int[] RAW = {R.raw.bicho_vaca, R.raw.bicho_porco, R.raw.bicho_galinha, R.raw.bicho_cabra,
            R.raw.bicho_cachorro, R.raw.bicho_gato, R.raw.bicho_pato, R.raw.som_bolha, R.raw.emo_brilho, R.raw.bloco_fuu,
            R.raw.bloco_buzina, R.raw.emo_boing, R.raw.bloco_sino, R.raw.emo_risada};

    /** QA pelo adb (AdminProvider carro_cena): abre o passeio ja num cenario. */
    public static volatile int qaScene = -1;
    static final boolean DEBUG_FPS = false; // medido no tablet: 38-46 q/s
    private SoundPool pool;
    private final int[] ids = new int[RAW.length];
    private World world;
    /** Posicao da gatinha no carro (fracao da largura, a partir do centro). */
    static final float CAT_DX = -0.1f;
    /** Musica do passeio (volume como o da trilha geral; os efeitos ficam por cima). */
    static final float MUSIC_VOLUME = 0.32f;
    private MediaPlayer music;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable startMusic = new Runnable() {
        @Override
        public void run() { startCarMusic(); }
    };

    static File musicFile(Context c) {
        File dir = c.getExternalFilesDir("musica");
        if (dir == null) return null;
        File f = new File(dir, "carrinho.ogg");
        return f.isFile() && f.length() > 0 ? f : null;
    }

    /** Com a musica propria, a trilha geral fica pausada; sem ela, segue a trilha geral. */
    @Override
    protected boolean wantsMusic() { return musicFile(this) == null; }

    @Override
    @SuppressWarnings("deprecation") // SoundPool.Builder so existe na API 21
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        pool = new SoundPool(4, AudioManager.STREAM_MUSIC, 0);
        for (int i = 0; i < RAW.length; i++) ids[i] = br.aninhaos.app.core.SoundLog.load(pool, this, RAW[i]);
        Screens.Frame f = Screens.kidFrame(this, 0xFFF06A6A, 0xFFC94F4F);
        world = new World(this);
        f.content.addView(world, Screens.match());
        setContentView(f.root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        world.running = true;
        world.last = 0;
        world.invalidate();
        // pequeno atraso: se o onResume mandou para a Hora de dormir/descanso, o onPause cancela antes de tocar
        ui.removeCallbacks(startMusic);
        ui.postDelayed(startMusic, 150);
    }

    @Override
    protected void onPause() {
        world.running = false;
        ui.removeCallbacks(startMusic);
        if (music != null) {
            try { if (music.isPlaying()) music.pause(); } catch (RuntimeException ignored) { }
        }
        if (pool != null) br.aninhaos.app.core.SoundLog.autoPause(pool); // buzina/bichos nao continuam tocando depois de sair
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacks(startMusic);
        releaseMusic();
        if (pool != null) pool.release();
        pool = null;
        super.onDestroy();
    }

    private void startCarMusic() {
        if (!Prefs.musicOn(this)) { releaseMusic(); return; }
        try {
            if (music == null) {
                File f = musicFile(this);
                if (f == null) return; // sem arquivo: a trilha geral ja esta tocando (wantsMusic)
                MediaPlayer m = new MediaPlayer();
                try {
                    m.setAudioStreamType(AudioManager.STREAM_MUSIC);
                    m.setDataSource(f.getAbsolutePath());
                    m.prepare();
                } catch (java.io.IOException | RuntimeException e) {
                    AppLog.w("musica do carrinho invalida", e);
                    m.release();
                    return;
                }
                m.setLooping(true);
                m.setVolume(MUSIC_VOLUME, MUSIC_VOLUME);
                music = m;
            }
            if (!music.isPlaying()) music.start();
        } catch (RuntimeException e) {
            AppLog.w("musica do carrinho", e);
            releaseMusic();
        }
    }

    private void releaseMusic() {
        if (music == null) return;
        try { music.stop(); } catch (RuntimeException ignored) { }
        music.release();
        music = null;
    }

    void sfx(int which, float vol, float rate) {
        if (pool == null || !Prefs.soundsOn(this)) return;
        br.aninhaos.app.core.SoundLog.play(pool, ids[which], vol, vol, 1, 0, rate);
    }

    // =========================================================================================

    static final class Ev {
        int type, scene;
        float wx, x, y, vx, vy, t, jump, seed, life = 30f;
        boolean reacted;
    }

    static final class Prop {
        int kind, scene;
        float wx, size;
    }

    static final class Bit {
        float x, y, vx, vy, life, max, size;
        int color;
    }

    static final int[] SKY_TOP = {0xFF8ED1F0, 0xFF7CC6EE, 0xFF9BD3E8, 0xFFA8D8F0, 0xFFB8DDF3, 0xFF9AD6F2, 0xFF8CCDEB, 0xFF1F2457};
    static final int[] SKY_BOT = {0xFFD8F1FB, 0xFFCDEFFC, 0xFFDDF2E8, 0xFFE6F4FA, 0xFFF0F8FC, 0xFFFFF1E0, 0xFFDDF3F8, 0xFF4B3F86};
    static final int[] FAR = {0xFF9CCB7E, 0xFF4FA9D9, 0xFF4E8F5A, 0xFFB9C3D6, 0xFFD3DEEA, 0xFFA9D88A, 0xFF7FB97A, 0xFF2E2A5E};
    static final int[] GRASS = {0xFF8BC76B, 0xFFF2DDA4, 0xFF6FAF5E, 0xFFC9D3C4, 0xFFF4F8FB, 0xFF96D07A, 0xFF8BC76B, 0xFF3A4A6A};
    static final int[] ROAD = {0xFF8A8494, 0xFF8A8494, 0xFF7E7A88, 0xFF6E6A78, 0xFF9AA0AE, 0xFF8A8494, 0xFF8A8494, 0xFF4A4660};

    final class World extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), st = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        final Random rnd = new Random();
        final List<Ev> evs = new ArrayList<>();
        final List<Prop> props = new ArrayList<>();
        final List<Bit> bits = new ArrayList<>();
        final Path[] far = new Path[CarLogic.SCENES];
        final Path[] farCaps = new Path[CarLogic.SCENES];
        final float[][] stars = new float[30][];
        final CatArt cat = new CatArt();
        final CatArt.Pose pose = new CatArt.Pose();
        final Path tmp = new Path();
        Shader skyShader;
        int skyKey = -1;
        boolean running;
        long last, nextEvent, nextPuff;
        /** 0..1: carinha feliz depois de um toque na gatinha. */
        float catJoy;
        float W, H, horizon, roadTop, roadBot, cam, speed, nextProp, carX, carY, carW, carH, bounce;
        int lastEvent = -1;

        World(Context c) {
            super(c);
            st.setStyle(Paint.Style.STROKE);
            st.setStrokeCap(Paint.Cap.ROUND);
            st.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            W = w;
            H = h;
            horizon = h * 0.5f;
            roadTop = h * 0.76f;
            roadBot = h * 0.93f;
            speed = w * 0.14f;
            carW = Math.min(w * 0.22f, h * 0.42f);
            carH = carW * 0.62f;
            carX = w * 0.3f;
            carY = (roadTop + roadBot) / 2f;
            for (int i = 0; i < CarLogic.SCENES; i++) { far[i] = null; farCaps[i] = null; }
            for (int i = 0; i < stars.length; i++) stars[i] = new float[]{rnd.nextFloat() * w, rnd.nextFloat() * horizon * 0.85f, 1 + rnd.nextFloat() * 2};
            if (qaScene >= 0) { cam = qaScene * CarLogic.SCENE_SCREENS * w + w * 0.2f; qaScene = -1; }
            props.clear();
            nextProp = cam + w * 0.2f;
            skyKey = -1;
        }

        float screens() { return cam / Math.max(1f, W); }

        // ------------------------------------------------------------------ toque

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() != MotionEvent.ACTION_DOWN) return true;
            float x = e.getX(), y = e.getY();
            // gatinha (cabeca, acima da porta do conversivel): miau e carinha feliz
            float catCx = carX + CAT_DX * carW, catHeadY = carY - carH * 0.3f - carH * 0.36f;
            if (Math.abs(x - catCx) < carH * 0.32f && Math.abs(y - catHeadY) < carH * 0.32f) {
                sfx(S_GATO, 0.9f, 1.05f);
                catJoy = 1f;
                return true;
            }
            if (Math.abs(x - carX) < carW * 0.55f && Math.abs(y - (carY - carH * 0.35f)) < carH * 0.65f) {
                sfx(S_BUZINA, 0.9f, 1f);
                bounce = 1f;
                puff(carX - carW * 0.55f, carY, 5);
                return true;
            }
            Ev best = null;
            float bd = H * 0.14f;
            for (Ev ev : evs) {
                float d = (float) Math.hypot(x - ev.x, y - (ev.y - H * 0.04f));
                if (d < bd) { bd = d; best = ev; }
            }
            if (best != null) react(best, 1f);
            return true;
        }

        void react(Ev ev, float vol) {
            ev.jump = 1f;
            ev.reacted = true;
            switch (ev.type) {
                case CarLogic.E_COW: sfx(S_VACA, vol, 1f); break;
                case CarLogic.E_PIG: sfx(S_PORCO, vol, 1f); break;
                case CarLogic.E_CHICKEN: sfx(S_GALINHA, vol, 1f); break;
                case CarLogic.E_GOAT: sfx(S_CABRA, vol, 1f); break;
                case CarLogic.E_DOG: sfx(S_CACHORRO, vol, 1f); break;
                case CarLogic.E_CAT: sfx(S_GATO, vol, 1f); break;
                case CarLogic.E_DUCK: sfx(S_PATO, vol, 1f); break;
                case CarLogic.E_FISH: sfx(S_BOLHA, vol, 1f); splash(ev.x, ev.y); break;
                case CarLogic.E_BOAT: sfx(S_SINO, vol, 1f); break;
                case CarLogic.E_RABBIT: sfx(S_BOING, vol * 0.8f, 1.2f); break;
                case CarLogic.E_PLANE: sfx(S_FUU, vol * 0.7f, 0.7f); break;
                case CarLogic.E_BALLOON:
                case CarLogic.E_BUTTERFLY: sfx(S_RISADA, vol * 0.6f, 1.1f); break;
                default: sfx(S_BRILHO, vol * 0.7f, 1f); break;
            }
        }

        // ------------------------------------------------------------------ mundo

        void spawnEvent(long now) {
            int sc = CarLogic.scene(screens() + 1f); // o que vem entrando pela direita
            int type = CarLogic.pickEvent(sc, lastEvent, rnd.nextInt(1 << 20));
            lastEvent = type;
            Ev ev = new Ev();
            ev.type = type;
            ev.scene = sc;
            ev.seed = rnd.nextFloat();
            ev.wx = cam + W * 1.1f;
            ev.y = horizon + (roadTop - horizon) * (0.7f + rnd.nextFloat() * 0.15f); // no gramado (abaixo da agua)
            switch (type) {
                case CarLogic.E_BIRDS: ev.x = W + 40; ev.y = H * (0.12f + rnd.nextFloat() * 0.18f); ev.vx = -W * 0.2f; ev.life = 9f; break;
                case CarLogic.E_PLANE: ev.x = W + 80; ev.y = H * (0.1f + rnd.nextFloat() * 0.12f); ev.vx = -W * 0.32f; ev.life = 6f; sfx(S_FUU, 0.35f, 0.6f); break;
                case CarLogic.E_BALLOON: ev.x = W * (0.75f + rnd.nextFloat() * 0.2f); ev.y = horizon; ev.vx = -W * 0.03f; ev.vy = -H * 0.035f; ev.life = 16f; break;
                case CarLogic.E_BUTTERFLY: ev.x = W + 30; ev.y = H * (0.45f + rnd.nextFloat() * 0.15f); ev.vx = -W * 0.08f; ev.life = 14f; break;
                case CarLogic.E_RAINBOW: ev.x = W * (0.55f + rnd.nextFloat() * 0.3f); ev.y = horizon; ev.life = 7f; sfx(S_BRILHO, 0.6f, 1f); break;
                case CarLogic.E_STAR: ev.x = W * (0.6f + rnd.nextFloat() * 0.35f); ev.y = H * (0.05f + rnd.nextFloat() * 0.12f); ev.vx = -W * 0.6f; ev.vy = H * 0.25f; ev.life = 1.4f; sfx(S_BRILHO, 0.5f, 1.2f); break;
                case CarLogic.E_SNOWFALL: ev.x = W / 2f; ev.y = 0; ev.life = 8f; break;
                case CarLogic.E_FISH:
                case CarLogic.E_DUCK:
                case CarLogic.E_BOAT: ev.y = horizon + (roadTop - horizon) * (sc == CarLogic.BEACH ? 0.35f : 0.5f); break;
                default: break;
            }
            evs.add(ev);
        }

        boolean ground(int type) {
            return type == CarLogic.E_COW || type == CarLogic.E_PIG || type == CarLogic.E_CHICKEN || type == CarLogic.E_GOAT
                    || type == CarLogic.E_DOG || type == CarLogic.E_CAT || type == CarLogic.E_DUCK || type == CarLogic.E_FISH
                    || type == CarLogic.E_BOAT || type == CarLogic.E_RABBIT;
        }

        void stepEvents(float dt) {
            for (int i = evs.size() - 1; i >= 0; i--) {
                Ev ev = evs.get(i);
                ev.t += dt;
                if (ev.jump > 0) ev.jump = Math.max(0, ev.jump - dt * 2.2f);
                if (ground(ev.type)) {
                    if (ev.type == CarLogic.E_DOG && ev.t < 6f) ev.wx += speed * dt * (ev.t < 4f ? 1.0f : 0.5f); // corre junto
                    if (ev.type == CarLogic.E_BOAT) ev.wx += speed * dt * 0.5f; // navega devagar
                    if (ev.type == CarLogic.E_RABBIT) ev.wx -= speed * dt * 0.25f;
                    ev.x = ev.wx - cam;
                    if (!ev.reacted && ev.x < W * 0.62f && ev.x > 0) react(ev, 0.55f); // passou pertinho: bicho reage
                    if (ev.x < -W * 0.3f) { evs.remove(i); continue; }
                } else {
                    ev.x += ev.vx * dt;
                    ev.y += ev.vy * dt;
                    if (ev.t > ev.life || ev.x < -W * 0.4f) { evs.remove(i); continue; }
                }
            }
        }

        void spawnProps() {
            while (nextProp < cam + W * 1.3f) {
                Prop pr = new Prop();
                pr.scene = CarLogic.scene(nextProp / Math.max(1f, W));
                pr.kind = rnd.nextInt(3);
                pr.wx = nextProp;
                pr.size = 0.85f + rnd.nextFloat() * 0.35f;
                props.add(pr);
                nextProp += W * (0.22f + rnd.nextFloat() * 0.25f);
            }
            for (int i = props.size() - 1; i >= 0; i--) if (props.get(i).wx - cam < -W * 0.4f) props.remove(i);
        }

        // ------------------------------------------------------------------ quadro

        @Override
        protected void onDraw(Canvas c) {
            long now = SystemClock.uptimeMillis();
            float dt = last == 0 ? 0.016f : Math.min(0.05f, (now - last) / 1000f);
            last = now;
            cam += speed * dt;
            float sc = screens();
            int s0 = CarLogic.scene(sc), s1 = (s0 + 1) % CarLogic.SCENES;
            float k = CarLogic.blend(sc);
            if (nextEvent == 0) nextEvent = now + 1500;
            if (now > nextEvent) { spawnEvent(now); nextEvent = now + 3200 + rnd.nextInt(2300); }
            spawnProps();
            stepEvents(dt);

            drawSky(c, s0, s1, k);
            drawFar(c, s0, s1, k);
            drawGround(c, s0, s1, k);
            for (Ev ev : evs) if (!ground(ev.type)) drawAir(c, ev, now);
            for (Prop pr : props) drawProp(c, pr);
            for (Ev ev : evs) if (ground(ev.type)) drawAnimal(c, ev, now);
            drawRoad(c, s0, s1, k);
            drawCar(c, now, dt, s0 == CarLogic.NIGHT ? 1f - k : s1 == CarLogic.NIGHT ? k : 0f);
            drawBits(c, dt);
            if (DEBUG_FPS) {
                frames++;
                if (now - fpsAt > 5000) { br.aninhaos.app.core.AppLog.i("carro fps=" + (frames * 1000 / (now - fpsAt)) + " cena=" + s0); frames = 0; fpsAt = now; }
            }
            if (running) postInvalidateOnAnimation();
        }

        int frames;
        long fpsAt;

        void drawSky(Canvas c, int s0, int s1, float k) {
            int key = k == 0f ? s0 : -2;
            if (key != skyKey || key == -2) {
                skyShader = new LinearGradient(0, 0, 0, horizon + H * 0.05f, CarLogic.mix(SKY_TOP[s0], SKY_TOP[s1], k),
                        CarLogic.mix(SKY_BOT[s0], SKY_BOT[s1], k), Shader.TileMode.CLAMP);
                skyKey = key;
            }
            p.setColor(0xFFFFFFFF); // o shader usa o alfa da cor do Paint: tem que ser opaco
            p.setShader(skyShader);
            c.drawRect(0, 0, W, horizon + H * 0.05f, p);
            p.setShader(null);
            float night = s0 == CarLogic.NIGHT ? 1f - k : s1 == CarLogic.NIGHT ? k : 0f;
            if (night > 0.02f) { // estrelas e lua
                p.setColor(((int) (night * 230)) << 24 | 0xFFF3C4);
                for (float[] s : stars) c.drawCircle(s[0], s[1], Math.round(s[2]), p);
                p.setColor(((int) (night * 255)) << 24 | 0xFFF3C4);
                c.drawCircle(W * 0.85f, H * 0.14f, Math.round(H * 0.07f), p);
                p.setColor(0xFFFFFFFF); // recorte da lua com o proprio degrade do ceu (nao fica um disco escuro)
                p.setShader(skyShader);
                c.drawCircle(W * 0.85f + H * 0.03f, H * 0.12f, Math.round(H * 0.06f), p);
                p.setShader(null);
            }
            if (night < 0.98f) { // sol
                p.setColor(((int) ((1 - night) * 255)) << 24 | 0xFFE27A);
                c.drawCircle(W * 0.86f, H * 0.13f, Math.round(H * 0.065f), p);
                // nuvens devagar
                p.setColor(((int) ((1 - night) * 230)) << 24 | 0xFFFFFF);
                for (int i = 0; i < 3; i++) {
                    float x = ((W * (0.3f + i * 0.45f) - cam * 0.08f) % (W * 1.4f) + W * 1.4f) % (W * 1.4f) - W * 0.2f;
                    float y = H * (0.1f + i * 0.07f);
                    cloud(c, x, y, H * (0.05f + i * 0.01f));
                }
            }
        }

        void cloud(Canvas c, float x, float y, float s) {
            c.drawCircle(x, y, Math.round(s), p);
            c.drawCircle(x + s * 1.1f, y + s * 0.2f, Math.round(s * 0.8f), p);
            c.drawCircle(x - s * 1.0f, y + s * 0.25f, Math.round(s * 0.7f), p);
            r.set(x - s * 1.6f, y + s * 0.2f, x + s * 1.8f, y + s * 0.85f);
            c.drawRoundRect(r, s * 0.4f, s * 0.4f, p);
        }

        /**
         * Silhueta distante de cada cenario. Gerada para 1 tela (periodica: comeca e termina no chao) e
         * repetida 2x num Path so (guardado e so transladado: o tablet nao refaz a forma a cada quadro).
         */
        Path farPath(int s) {
            if (far[s] != null) return far[s];
            Path one = new Path();
            Path caps = null;
            float base = horizon + H * 0.06f;
            Random rr = new Random(31 + s);
            one.moveTo(0, base);
            switch (s) {
                case CarLogic.CITY: { // predios
                    float x = 0;
                    while (x < W - W * 0.04f) {
                        float bw = Math.min(W * (0.06f + rr.nextFloat() * 0.06f), W - x - W * 0.01f), bh = H * (0.12f + rr.nextFloat() * 0.18f);
                        one.lineTo(x, base - bh);
                        one.lineTo(x + bw, base - bh);
                        one.lineTo(x + bw, base);
                        x += bw + W * 0.01f;
                        one.lineTo(x, base);
                    }
                    break;
                }
                case CarLogic.SNOW: { // montanhas com pico de neve
                    caps = new Path();
                    float x = 0;
                    while (x < W - W * 0.05f) {
                        float mw = Math.min(W * (0.22f + rr.nextFloat() * 0.15f), W - x), mh = H * (0.2f + rr.nextFloat() * 0.14f);
                        one.lineTo(x + mw / 2f, base - mh);
                        one.lineTo(x + mw, base);
                        caps.moveTo(x + mw / 2f, base - mh);
                        caps.lineTo(x + mw / 2f - mw * 0.14f, base - mh * 0.7f);
                        caps.lineTo(x + mw / 2f, base - mh * 0.78f);
                        caps.lineTo(x + mw / 2f + mw * 0.14f, base - mh * 0.7f);
                        caps.close();
                        x += mw;
                    }
                    break;
                }
                case CarLogic.BEACH: // mar: faixa reta
                    one.lineTo(0, base - H * 0.02f);
                    one.lineTo(W, base - H * 0.02f);
                    break;
                case CarLogic.FOREST: { // copas de arvores
                    float x = 0;
                    while (x < W - W * 0.02f) {
                        float tw = Math.min(W * (0.05f + rr.nextFloat() * 0.04f), W - x), th = H * (0.1f + rr.nextFloat() * 0.08f);
                        one.quadTo(x + tw / 2f, base - th * 2.2f, x + tw, base - H * 0.04f);
                        x += tw;
                    }
                    break;
                }
                default: { // morros redondos
                    float x = 0;
                    while (x < W - W * 0.05f) {
                        float hw = Math.min(W * (0.18f + rr.nextFloat() * 0.16f), W - x), hh = H * (0.06f + rr.nextFloat() * 0.1f);
                        one.quadTo(x + hw / 2f, base - hh * 2f, x + hw, base);
                        x += hw;
                    }
                }
            }
            one.lineTo(W, base);
            one.lineTo(W, base + H * 0.02f);
            one.lineTo(0, base + H * 0.02f);
            one.close();
            Path pa = new Path();
            pa.addPath(one);
            pa.addPath(one, W, 0);
            far[s] = pa;
            if (caps != null) {
                Path c2 = new Path();
                c2.addPath(caps);
                c2.addPath(caps, W, 0);
                farCaps[s] = c2;
            }
            return pa;
        }

        void drawFar(Canvas c, int s0, int s1, float k) {
            for (int pass = 0; pass < 2; pass++) {
                int s = pass == 0 ? s0 : s1;
                float a = pass == 0 ? 1f : k;
                if (a <= 0.01f) continue;
                float off = -((cam * 0.3f) % W);
                p.setColor((FAR[s] & 0xFFFFFF) | ((int) (a * 255) << 24));
                Path pa = farPath(s);
                c.save();
                c.translate(off, 0);
                c.drawPath(pa, p);
                if (farCaps[s] != null) { p.setColor(((int) (a * 255)) << 24 | 0xFFFFFF); c.drawPath(farCaps[s], p); }
                c.restore();
            }
        }

        void drawGround(Canvas c, int s0, int s1, float k) {
            int g = CarLogic.mix(GRASS[s0], GRASS[s1], k);
            p.setColor(g);
            c.drawRect(0, horizon + H * 0.05f, W, H, p);
            // agua (praia e lago) entre o horizonte e a estrada
            float water = (s0 == CarLogic.BEACH || s0 == CarLogic.LAKE ? 1f - k : 0f) + (s1 == CarLogic.BEACH || s1 == CarLogic.LAKE ? k : 0f);
            if (water > 0.01f) {
                int wc = s0 == CarLogic.LAKE || (s1 == CarLogic.LAKE && k > 0.5f) ? 0xFF6FB7DE : 0xFF4FA9D9;
                p.setColor((wc & 0xFFFFFF) | ((int) (water * 255) << 24));
                float wt = horizon + H * 0.05f, wb = horizon + (roadTop - horizon) * 0.62f;
                c.drawRect(0, wt, W, wb, p);
                st.setColor(((int) (water * 160)) << 24 | 0xFFFFFF);
                st.setStrokeWidth(H * 0.006f);
                float off = (cam * 0.6f) % (W * 0.12f);
                for (int row = 0; row < 3; row++) {
                    float y = wt + (wb - wt) * (0.25f + row * 0.25f);
                    for (float x = -off + row * W * 0.04f; x < W; x += W * 0.12f) c.drawLine(x, y, x + W * 0.04f, y, st);
                }
            }
        }

        void drawRoad(Canvas c, int s0, int s1, float k) {
            p.setColor(CarLogic.mix(ROAD[s0], ROAD[s1], k));
            c.drawRect(0, roadTop, W, roadBot, p);
            p.setColor(0x33000000);
            c.drawRect(0, roadBot - H * 0.012f, W, roadBot, p);
            p.setColor(0xFFF8E7A6);
            float dash = W * 0.08f, gap = W * 0.07f, off = cam % (dash + gap), y = (roadTop + roadBot) / 2f + H * 0.035f;
            for (float x = -off; x < W; x += dash + gap) {
                r.set(x, y - H * 0.006f, x + dash, y + H * 0.006f);
                c.drawRoundRect(r, H * 0.006f, H * 0.006f, p);
            }
        }

        // ------------------------------------------------------------------ cenario: objetos parados

        void drawProp(Canvas c, Prop pr) {
            float x = pr.wx - cam, base = roadTop - H * 0.005f, s = H * 0.11f * pr.size;
            if (x < -s * 3 || x > W + s * 3) return;
            switch (pr.scene) {
                case CarLogic.FARM:
                    if (pr.kind == 0) barn(c, x, base, s); else if (pr.kind == 1) hay(c, x, base, s); else tree(c, x, base, s, 0xFF6FAF5E);
                    break;
                case CarLogic.BEACH:
                    if (pr.kind == 2) umbrella(c, x, base, s); else palm(c, x, base, s);
                    break;
                case CarLogic.FOREST:
                    if (pr.kind == 0) mushroom(c, x, base, s * 0.6f); else pine(c, x, base, s * 1.2f, 0xFF3F7D4A, false);
                    break;
                case CarLogic.CITY:
                    if (pr.kind == 0) house(c, x, base, s, 0xFFF4A6BE, false); else if (pr.kind == 1) lamp(c, x, base, s, false); else tree(c, x, base, s, 0xFF7DBF77);
                    break;
                case CarLogic.SNOW:
                    if (pr.kind == 0) snowman(c, x, base, s * 0.8f); else pine(c, x, base, s * 1.1f, 0xFF4E8F5A, true);
                    break;
                case CarLogic.FLOWERS:
                    flowers(c, x, base, s, pr.kind);
                    break;
                case CarLogic.LAKE:
                    if (pr.kind == 0) reeds(c, x, base, s); else tree(c, x, base, s, 0xFF7DBF77);
                    break;
                default: // noite
                    if (pr.kind == 0) house(c, x, base, s, 0xFF6E6A9E, true); else if (pr.kind == 1) lamp(c, x, base, s, true); else tree(c, x, base, s, 0xFF2F4A5E);
            }
        }

        void tree(Canvas c, float x, float b, float s, int leaf) {
            p.setColor(0xFFA0714B);
            r.set(x - s * 0.1f, b - s * 0.9f, x + s * 0.1f, b);
            c.drawRect(r, p);
            p.setColor(leaf);
            c.drawCircle(x, b - s * 1.05f, Math.round(s * 0.5f), p);
            c.drawCircle(x - s * 0.32f, b - s * 0.8f, Math.round(s * 0.35f), p);
            c.drawCircle(x + s * 0.32f, b - s * 0.8f, Math.round(s * 0.35f), p);
        }

        void pine(Canvas c, float x, float b, float s, int col, boolean snow) {
            p.setColor(0xFF8B6440);
            c.drawRect(x - s * 0.07f, b - s * 0.3f, x + s * 0.07f, b, p);
            for (int i = 0; i < 3; i++) {
                float w = s * (0.45f - i * 0.1f), y = b - s * (0.25f + i * 0.3f);
                tmp.reset();
                tmp.moveTo(x - w, y);
                tmp.lineTo(x + w, y);
                tmp.lineTo(x, y - s * 0.45f);
                tmp.close();
                p.setColor(col);
                c.drawPath(tmp, p);
                if (snow) { p.setColor(0xFFFFFFFF); c.drawCircle(x, y - s * 0.4f, Math.round(s * 0.07f), p); }
            }
        }

        void barn(Canvas c, float x, float b, float s) {
            p.setColor(0xFFE0605C);
            r.set(x - s * 0.7f, b - s * 1.0f, x + s * 0.7f, b);
            c.drawRect(r, p);
            tmp.reset();
            tmp.moveTo(x - s * 0.8f, b - s * 0.95f);
            tmp.lineTo(x + s * 0.8f, b - s * 0.95f);
            tmp.lineTo(x, b - s * 1.55f);
            tmp.close();
            p.setColor(0xFFB8463F);
            c.drawPath(tmp, p);
            p.setColor(0xFFFFFFFF);
            r.set(x - s * 0.25f, b - s * 0.6f, x + s * 0.25f, b);
            c.drawRect(r, p);
            st.setColor(0xFFE0605C);
            st.setStrokeWidth(s * 0.06f);
            c.drawLine(r.left, r.top, r.right, r.bottom, st);
            c.drawLine(r.right, r.top, r.left, r.bottom, st);
        }

        void hay(Canvas c, float x, float b, float s) {
            p.setColor(0xFFE8C35A);
            r.set(x - s * 0.45f, b - s * 0.55f, x + s * 0.45f, b);
            c.drawRoundRect(r, s * 0.15f, s * 0.15f, p);
            st.setColor(0xFFC9A23E);
            st.setStrokeWidth(s * 0.04f);
            c.drawLine(x - s * 0.45f, b - s * 0.3f, x + s * 0.45f, b - s * 0.3f, st);
        }

        void palm(Canvas c, float x, float b, float s) {
            st.setColor(0xFFA0714B);
            st.setStrokeWidth(s * 0.14f);
            c.drawLine(x, b, x + s * 0.15f, b - s * 1.3f, st);
            st.setColor(0xFF5FA85A);
            st.setStrokeWidth(s * 0.12f);
            float tx = x + s * 0.15f, ty = b - s * 1.3f;
            for (int i = 0; i < 5; i++) {
                double a = Math.toRadians(200 + i * 35);
                c.drawLine(tx, ty, tx + (float) Math.cos(a) * s * 0.6f, ty + (float) Math.sin(a) * s * 0.35f + s * 0.15f, st);
            }
            p.setColor(0xFF8B6440);
            c.drawCircle(tx, ty + s * 0.08f, Math.round(s * 0.08f), p);
        }

        void umbrella(Canvas c, float x, float b, float s) {
            st.setColor(0xFFFFFFFF);
            st.setStrokeWidth(s * 0.05f);
            c.drawLine(x, b, x, b - s * 1.0f, st);
            r.set(x - s * 0.6f, b - s * 1.3f, x + s * 0.6f, b - s * 0.7f);
            p.setColor(0xFFF06A6A);
            c.drawArc(r, 180, 180, true, p);
            p.setColor(0xFFFFFFFF);
            c.drawArc(r, 240, 60, true, p);
        }

        void mushroom(Canvas c, float x, float b, float s) {
            p.setColor(0xFFF6EEDD);
            r.set(x - s * 0.18f, b - s * 0.5f, x + s * 0.18f, b);
            c.drawRoundRect(r, s * 0.08f, s * 0.08f, p);
            p.setColor(0xFFF06A6A);
            r.set(x - s * 0.5f, b - s * 0.85f, x + s * 0.5f, b - s * 0.15f);
            c.drawArc(r, 180, 180, true, p);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(x - s * 0.18f, b - s * 0.62f, Math.round(s * 0.07f), p);
            c.drawCircle(x + s * 0.2f, b - s * 0.68f, Math.round(s * 0.06f), p);
        }

        void house(Canvas c, float x, float b, float s, int col, boolean night) {
            p.setColor(col);
            r.set(x - s * 0.55f, b - s * 0.9f, x + s * 0.55f, b);
            c.drawRect(r, p);
            tmp.reset();
            tmp.moveTo(x - s * 0.65f, b - s * 0.85f);
            tmp.lineTo(x + s * 0.65f, b - s * 0.85f);
            tmp.lineTo(x, b - s * 1.35f);
            tmp.close();
            p.setColor(night ? 0xFF3F3A6E : 0xFFB98257);
            c.drawPath(tmp, p);
            p.setColor(night ? 0xFFFFE08A : 0xFFDFF3FB);
            r.set(x - s * 0.38f, b - s * 0.7f, x - s * 0.1f, b - s * 0.45f);
            c.drawRect(r, p);
            r.offset(s * 0.48f, 0);
            c.drawRect(r, p);
            p.setColor(night ? 0xFF2E2A5E : 0xFFB98257);
            r.set(x - s * 0.12f, b - s * 0.4f, x + s * 0.12f, b);
            c.drawRect(r, p);
        }

        void lamp(Canvas c, float x, float b, float s, boolean on) {
            st.setColor(0xFF5B5868);
            st.setStrokeWidth(s * 0.06f);
            c.drawLine(x, b, x, b - s * 1.4f, st);
            if (on) { p.setColor(0x44FFE08A); c.drawCircle(x, b - s * 1.4f, Math.round(s * 0.35f), p); }
            p.setColor(on ? 0xFFFFE08A : 0xFFE8E4D8);
            c.drawCircle(x, b - s * 1.4f, Math.round(s * 0.12f), p);
        }

        void snowman(Canvas c, float x, float b, float s) {
            p.setColor(0xFFFFFFFF);
            c.drawCircle(x, b - s * 0.4f, Math.round(s * 0.4f), p);
            c.drawCircle(x, b - s * 1.0f, Math.round(s * 0.28f), p);
            p.setColor(0xFF41414A);
            c.drawCircle(x - s * 0.1f, b - s * 1.05f, Math.round(s * 0.04f), p);
            c.drawCircle(x + s * 0.1f, b - s * 1.05f, Math.round(s * 0.04f), p);
            p.setColor(0xFFF2A65A);
            c.drawCircle(x, b - s * 0.97f, Math.round(s * 0.05f), p);
            p.setColor(0xFFF06A6A);
            r.set(x - s * 0.3f, b - s * 0.78f, x + s * 0.3f, b - s * 0.7f);
            c.drawRect(r, p);
        }

        void flowers(Canvas c, float x, float b, float s, int kind) {
            int[] cols = {0xFFF06A6A, 0xFFF8D25C, 0xFFF4A6BE, 0xFFA88AD8};
            for (int i = 0; i < 4; i++) {
                float fx = x + (i - 1.5f) * s * 0.35f, fy = b - s * (0.35f + (i % 2) * 0.15f);
                st.setColor(0xFF5FA85A);
                st.setStrokeWidth(s * 0.05f);
                c.drawLine(fx, b, fx, fy, st);
                p.setColor(cols[(i + kind) % cols.length]);
                for (int k = 0; k < 5; k++) {
                    double a = Math.toRadians(k * 72);
                    c.drawCircle(fx + (float) Math.cos(a) * s * 0.08f, fy + (float) Math.sin(a) * s * 0.08f, Math.round(s * 0.07f), p);
                }
                p.setColor(0xFFFFF1A8);
                c.drawCircle(fx, fy, Math.round(s * 0.05f), p);
            }
        }

        void reeds(Canvas c, float x, float b, float s) {
            st.setColor(0xFF5E9E58);
            st.setStrokeWidth(s * 0.05f);
            for (int i = 0; i < 4; i++) {
                float rx = x + (i - 1.5f) * s * 0.15f;
                c.drawLine(rx, b, rx + (i - 1.5f) * s * 0.05f, b - s * (0.8f + (i % 2) * 0.3f), st);
            }
            p.setColor(0xFF8B6440);
            r.set(x - s * 0.04f, b - s * 1.0f, x + s * 0.04f, b - s * 0.75f);
            c.drawRoundRect(r, s * 0.04f, s * 0.04f, p);
        }

        // ------------------------------------------------------------------ acontecimentos

        float hop(Ev ev) { return (float) Math.sin(ev.jump * Math.PI) * H * 0.06f; }

        void drawAnimal(Canvas c, Ev ev, long now) {
            float x = ev.x, y = ev.y - hop(ev), s = H * 0.075f;
            if (x < -s * 3 || x > W + s * 3) return;
            switch (ev.type) {
                case CarLogic.E_COW: quad(c, x, y, s, 0xFFFFFFFF, 0xFFF4B6C2, true, false); break;
                case CarLogic.E_PIG: quad(c, x, y, s * 0.85f, 0xFFF4B6C2, 0xFFE88FA3, false, true); break;
                case CarLogic.E_GOAT: quad(c, x, y, s * 0.85f, 0xFFE6E2DA, 0xFFC9C2B6, false, false); horns(c, x, y, s * 0.85f); break;
                case CarLogic.E_DOG: dog(c, x, y, s * 0.8f, ev.t); break;
                case CarLogic.E_CHICKEN: chicken(c, x, y, s * 0.6f, now); break;
                case CarLogic.E_CAT: { // sentada no muro
                    p.setColor(0xFFC9B9A6);
                    r.set(x - s * 1.2f, y - s * 0.6f, x + s * 1.2f, y + s * 0.4f);
                    c.drawRect(r, p);
                    pose.eyes = (now / 300) % 12 == 0 ? CatArt.EYE_SLEEPY : CatArt.EYE_OPEN;
                    pose.tail = 0.3f * (float) Math.sin(now / 400.0);
                    pose.mouth = CatArt.MOUTH_SMILE;
                    cat.draw(c, x, y - s * 1.25f, s * 0.6f, pose);
                    break;
                }
                case CarLogic.E_DUCK: duck(c, x, ev.y + (float) Math.sin(now / 300.0) * H * 0.006f - hop(ev) * 0.5f, s * 0.7f); break;
                case CarLogic.E_FISH: fish(c, ev); break;
                case CarLogic.E_BOAT: boat(c, x, ev.y + (float) Math.sin(now / 400.0) * H * 0.008f, s * 1.3f); break;
                case CarLogic.E_RABBIT: {
                    float ph = (ev.t * 1.6f) % 1f, yy = ev.y - (float) Math.sin(ph * Math.PI) * H * 0.05f - hop(ev);
                    rabbit(c, x, yy, s * 0.7f);
                    break;
                }
                default: break;
            }
        }

        void quad(Canvas c, float x, float y, float s, int body, int nose, boolean spots, boolean curly) {
            p.setColor(darkerOf(body));
            for (int i = 0; i < 4; i++) c.drawRect(x - s * 0.75f + i * s * 0.42f, y - s * 0.1f, x - s * 0.62f + i * s * 0.42f, y + s * 0.45f, p);
            p.setColor(body);
            r.set(x - s * 0.9f, y - s * 0.65f, x + s * 0.7f, y + s * 0.1f);
            c.drawRoundRect(r, s * 0.35f, s * 0.35f, p);
            if (spots) { p.setColor(0xFF41414A); c.drawCircle(x - s * 0.3f, y - s * 0.35f, Math.round(s * 0.18f), p); c.drawCircle(x + s * 0.25f, y - s * 0.2f, Math.round(s * 0.13f), p); }
            if (curly) { st.setColor(nose); st.setStrokeWidth(s * 0.07f); r.set(x + s * 0.65f, y - s * 0.55f, x + s * 0.95f, y - s * 0.25f); c.drawArc(r, 90, 270, false, st); }
            // cabeca (olhando para a esquerda, para o carrinho)
            p.setColor(body);
            c.drawCircle(x - s * 0.95f, y - s * 0.6f, Math.round(s * 0.38f), p);
            p.setColor(nose);
            r.set(x - s * 1.3f, y - s * 0.6f, x - s * 0.85f, y - s * 0.3f);
            c.drawOval(r, p);
            p.setColor(0xFF41414A);
            c.drawCircle(x - s * 1.02f, y - s * 0.75f, Math.round(s * 0.06f), p);
        }

        int darkerOf(int c) {
            return 0xFF000000 | ((int) (((c >> 16) & 255) * 0.8f) << 16) | ((int) (((c >> 8) & 255) * 0.8f) << 8) | (int) ((c & 255) * 0.8f);
        }

        void horns(Canvas c, float x, float y, float s) {
            st.setColor(0xFFB8A58A);
            st.setStrokeWidth(s * 0.08f);
            c.drawLine(x - s * 0.95f, y - s * 0.9f, x - s * 0.8f, y - s * 1.2f, st);
            c.drawLine(x - s * 1.1f, y - s * 0.9f, x - s * 1.15f, y - s * 1.2f, st);
        }

        void dog(Canvas c, float x, float y, float s, float t) {
            float run = (float) Math.sin(t * 18) * s * 0.12f;
            p.setColor(0xFF9C6B43);
            c.drawRect(x - s * 0.6f + run, y - s * 0.1f, x - s * 0.45f + run, y + s * 0.4f, p);
            c.drawRect(x + s * 0.35f - run, y - s * 0.1f, x + s * 0.5f - run, y + s * 0.4f, p);
            p.setColor(0xFFC08A5B);
            r.set(x - s * 0.8f, y - s * 0.55f, x + s * 0.7f, y + s * 0.05f);
            c.drawRoundRect(r, s * 0.3f, s * 0.3f, p);
            st.setColor(0xFFC08A5B);
            st.setStrokeWidth(s * 0.12f);
            c.drawLine(x + s * 0.65f, y - s * 0.4f, x + s * 0.95f, y - s * 0.7f + (float) Math.sin(t * 20) * s * 0.1f, st);
            c.drawCircle(x - s * 0.95f, y - s * 0.65f, Math.round(s * 0.36f), p);
            p.setColor(0xFF9C6B43);
            r.set(x - s * 0.95f, y - s * 0.95f, x - s * 0.7f, y - s * 0.45f);
            c.drawOval(r, p);
            p.setColor(0xFF41414A);
            c.drawCircle(x - s * 1.28f, y - s * 0.6f, Math.round(s * 0.07f), p);
            c.drawCircle(x - s * 1.05f, y - s * 0.75f, Math.round(s * 0.05f), p);
        }

        void chicken(Canvas c, float x, float y, float s, long now) {
            float peck = ((now / 600) % 3 == 0) ? s * 0.25f : 0f;
            p.setColor(0xFFF2A65A);
            c.drawRect(x - s * 0.15f, y, x - s * 0.08f, y + s * 0.5f, p);
            c.drawRect(x + s * 0.08f, y, x + s * 0.15f, y + s * 0.5f, p);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(x, y - s * 0.2f, Math.round(s * 0.5f), p);
            float hx = x - s * 0.45f, hy = y - s * 0.75f + peck;
            c.drawCircle(hx, hy, Math.round(s * 0.28f), p);
            p.setColor(0xFFF06A6A);
            c.drawCircle(hx, hy - s * 0.3f, Math.round(s * 0.1f), p);
            p.setColor(0xFFF2A65A);
            tmp.reset();
            tmp.moveTo(hx - s * 0.25f, hy - s * 0.05f);
            tmp.lineTo(hx - s * 0.45f, hy + s * 0.03f);
            tmp.lineTo(hx - s * 0.25f, hy + s * 0.1f);
            tmp.close();
            c.drawPath(tmp, p);
            p.setColor(0xFF41414A);
            c.drawCircle(hx - s * 0.08f, hy - s * 0.06f, Math.round(s * 0.05f), p);
        }

        void duck(Canvas c, float x, float y, float s) {
            p.setColor(0xFFF8D25C);
            r.set(x - s * 0.7f, y - s * 0.5f, x + s * 0.6f, y + s * 0.15f);
            c.drawOval(r, p);
            c.drawCircle(x - s * 0.55f, y - s * 0.65f, Math.round(s * 0.32f), p);
            p.setColor(0xFFF2A65A);
            r.set(x - s * 1.05f, y - s * 0.7f, x - s * 0.75f, y - s * 0.52f);
            c.drawOval(r, p);
            p.setColor(0xFF41414A);
            c.drawCircle(x - s * 0.65f, y - s * 0.75f, Math.round(s * 0.05f), p);
        }

        void fish(Canvas c, Ev ev) {
            float t = (ev.t % 4f), jt = t / 1.1f; // pula a cada 4 s
            if (jt >= 1f) return;
            float s = H * 0.035f, x = ev.x + (jt - 0.5f) * W * 0.06f, y = ev.y - (float) Math.sin(jt * Math.PI) * H * 0.12f;
            if (jt < 0.05f || (jt > 0.95f)) { if (rnd.nextInt(3) == 0) splash(x, ev.y); }
            c.save();
            c.rotate((jt - 0.5f) * 120f, x, y);
            p.setColor(0xFFF2A65A);
            r.set(x - s, y - s * 0.55f, x + s, y + s * 0.55f);
            c.drawOval(r, p);
            tmp.reset();
            tmp.moveTo(x + s * 0.8f, y);
            tmp.lineTo(x + s * 1.5f, y - s * 0.5f);
            tmp.lineTo(x + s * 1.5f, y + s * 0.5f);
            tmp.close();
            c.drawPath(tmp, p);
            p.setColor(0xFF41414A);
            c.drawCircle(x - s * 0.5f, y - s * 0.1f, Math.round(s * 0.12f), p);
            c.restore();
        }

        void boat(Canvas c, float x, float y, float s) {
            p.setColor(0xFFB98257);
            r.set(x - s * 0.8f, y - s * 0.4f, x + s * 0.8f, y + s * 0.4f);
            c.drawArc(r, 0, 180, true, p);
            st.setColor(0xFF6E6A78);
            st.setStrokeWidth(s * 0.05f);
            c.drawLine(x, y, x, y - s * 1.1f, st);
            tmp.reset();
            tmp.moveTo(x + s * 0.05f, y - s * 1.05f);
            tmp.lineTo(x + s * 0.65f, y - s * 0.15f);
            tmp.lineTo(x + s * 0.05f, y - s * 0.15f);
            tmp.close();
            p.setColor(0xFFFFFFFF);
            c.drawPath(tmp, p);
            p.setColor(0xFFF06A6A);
            r.set(x, y - s * 1.15f, x + s * 0.3f, y - s * 0.95f);
            c.drawRect(r, p);
        }

        void rabbit(Canvas c, float x, float y, float s) {
            p.setColor(0xFFFFFFFF);
            r.set(x - s * 0.15f, y - s * 1.35f, x + s * 0.0f, y - s * 0.7f);
            c.drawOval(r, p);
            r.set(x + s * 0.05f, y - s * 1.3f, x + s * 0.2f, y - s * 0.7f);
            c.drawOval(r, p);
            c.drawCircle(x, y - s * 0.6f, Math.round(s * 0.3f), p);
            r.set(x - s * 0.15f, y - s * 0.45f, x + s * 0.65f, y + s * 0.1f);
            c.drawOval(r, p);
            c.drawCircle(x + s * 0.68f, y - s * 0.2f, Math.round(s * 0.12f), p);
            p.setColor(0xFFF4A6BE);
            c.drawCircle(x - s * 0.25f, y - s * 0.58f, Math.round(s * 0.06f), p);
            p.setColor(0xFF41414A);
            c.drawCircle(x - s * 0.1f, y - s * 0.68f, Math.round(s * 0.05f), p);
        }

        void drawAir(Canvas c, Ev ev, long now) {
            float x = ev.x, y = ev.y - hop(ev);
            switch (ev.type) {
                case CarLogic.E_BIRDS: {
                    st.setStrokeWidth(H * 0.008f);
                    st.setColor(0xFF5B5868);
                    for (int i = 0; i < 4; i++) {
                        float bx = x + i * H * 0.07f, by = y + ((i & 1) == 0 ? 0 : H * 0.03f) + (float) Math.sin(now / 300.0 + i) * H * 0.01f;
                        float flap = (float) Math.sin(now / 90.0 + i) * H * 0.012f, w = H * 0.025f;
                        c.drawLine(bx - w, by - flap, bx, by, st);
                        c.drawLine(bx, by, bx + w, by - flap, st);
                    }
                    break;
                }
                case CarLogic.E_PLANE: {
                    float s = H * 0.05f;
                    st.setColor(0x88FFFFFF);
                    st.setStrokeWidth(s * 0.25f);
                    c.drawLine(x + s * 1.2f, y, x + s * 6f, y, st);
                    p.setColor(0xFFFFFFFF);
                    r.set(x - s * 1.3f, y - s * 0.3f, x + s * 1.3f, y + s * 0.3f);
                    c.drawRoundRect(r, s * 0.3f, s * 0.3f, p);
                    p.setColor(0xFFF06A6A);
                    tmp.reset();
                    tmp.moveTo(x + s * 0.8f, y - s * 0.2f);
                    tmp.lineTo(x + s * 1.3f, y - s * 0.9f);
                    tmp.lineTo(x + s * 1.35f, y - s * 0.2f);
                    tmp.close();
                    c.drawPath(tmp, p);
                    p.setColor(0xFFB3BEC6);
                    tmp.reset();
                    tmp.moveTo(x - s * 0.2f, y);
                    tmp.lineTo(x + s * 0.5f, y + s * 0.9f);
                    tmp.lineTo(x + s * 0.7f, y);
                    tmp.close();
                    c.drawPath(tmp, p);
                    p.setColor(0xFF7EC3E8);
                    for (int i = 0; i < 3; i++) c.drawCircle(x - s * 0.7f + i * s * 0.4f, y - s * 0.05f, Math.round(s * 0.1f), p);
                    break;
                }
                case CarLogic.E_BALLOON: {
                    float s = H * 0.09f;
                    st.setColor(0xFF8B6440);
                    st.setStrokeWidth(s * 0.03f);
                    c.drawLine(x - s * 0.35f, y - s * 0.3f, x - s * 0.18f, y + s * 0.45f, st);
                    c.drawLine(x + s * 0.35f, y - s * 0.3f, x + s * 0.18f, y + s * 0.45f, st);
                    p.setColor(0xFFF06A6A);
                    c.drawCircle(x, y - s * 0.75f, Math.round(s * 0.75f), p);
                    p.setColor(0xFFF8D25C);
                    r.set(x - s * 0.3f, y - s * 1.5f, x + s * 0.3f, y - s * 0.02f);
                    c.drawOval(r, p);
                    p.setColor(0xFFB98257);
                    r.set(x - s * 0.2f, y + s * 0.42f, x + s * 0.2f, y + s * 0.7f);
                    c.drawRoundRect(r, s * 0.05f, s * 0.05f, p);
                    break;
                }
                case CarLogic.E_BUTTERFLY: {
                    for (int i = 0; i < 2; i++) {
                        float bx = x + i * H * 0.12f, by = y + (float) Math.sin(ev.t * 2 + i * 2) * H * 0.05f;
                        float flap = 0.4f + 0.6f * Math.abs((float) Math.sin(now / 80.0 + i)), s = H * 0.03f;
                        p.setColor(i == 0 ? 0xFFF4A6BE : 0xFFA88AD8);
                        r.set(bx - s * 1.1f * flap, by - s, bx, by + s * 0.2f);
                        c.drawOval(r, p);
                        r.set(bx, by - s, bx + s * 1.1f * flap, by + s * 0.2f);
                        c.drawOval(r, p);
                        p.setColor(0xFF41414A);
                        r.set(bx - s * 0.12f, by - s * 0.8f, bx + s * 0.12f, by + s * 0.5f);
                        c.drawOval(r, p);
                    }
                    break;
                }
                case CarLogic.E_RAINBOW: {
                    float a = Math.min(1f, Math.min(ev.t, ev.life - ev.t) / 1.2f);
                    if (a <= 0) break;
                    int[] cols = {0xF06A6A, 0xF2A65A, 0xF8D25C, 0x7DBF77, 0x7EC3E8, 0xA88AD8};
                    st.setStrokeWidth(H * 0.022f);
                    st.setStrokeCap(Paint.Cap.BUTT);
                    for (int i = 0; i < cols.length; i++) {
                        float rad = H * (0.32f - i * 0.022f);
                        st.setColor(((int) (a * 180)) << 24 | cols[i]);
                        r.set(x - rad, horizon + H * 0.04f - rad, x + rad, horizon + H * 0.04f + rad);
                        c.drawArc(r, 180, 180, false, st);
                    }
                    st.setStrokeCap(Paint.Cap.ROUND);
                    break;
                }
                case CarLogic.E_STAR: {
                    float a = 1f - ev.t / ev.life;
                    st.setColor(((int) (a * 230)) << 24 | 0xFFF3C4);
                    st.setStrokeWidth(H * 0.008f);
                    c.drawLine(x, y, x + W * 0.08f, y - H * 0.035f, st);
                    p.setColor(((int) (a * 255)) << 24 | 0xFFFFFF);
                    c.drawCircle(x, y, Math.round(H * 0.008f), p);
                    break;
                }
                case CarLogic.E_SNOWFALL: {
                    float a = Math.min(1f, Math.min(ev.t, ev.life - ev.t) / 1f);
                    p.setColor(((int) (a * 230)) << 24 | 0xFFFFFF);
                    Random rr = new Random(7);
                    for (int i = 0; i < 40; i++) {
                        float fx = rr.nextFloat() * W, sp = 0.05f + rr.nextFloat() * 0.06f;
                        float fy = (rr.nextFloat() * H + ev.t * H * sp * 3f) % (roadTop);
                        c.drawCircle(fx + (float) Math.sin(ev.t * 2 + i) * H * 0.01f, fy, Math.round(H * (0.005f + rr.nextFloat() * 0.006f)), p);
                    }
                    break;
                }
                default: break;
            }
        }

        // ------------------------------------------------------------------ carrinho

        void drawCar(Canvas c, long now, float dt, float night) {
            if (bounce > 0) bounce = Math.max(0, bounce - dt * 2.5f);
            float bob = (float) Math.abs(Math.sin(now / 180.0)) * H * 0.004f + (float) Math.sin(bounce * Math.PI) * H * 0.05f;
            float x = carX, y = carY - bob, w = carW, h = carH;
            float wr = h * 0.2f, wy = carY + h * 0.08f;
            if (now > nextPuff) { nextPuff = now + 450; puff(x - w * 0.52f, y - h * 0.02f, 1); }
            // farol a noite
            if (night > 0.05f) {
                tmp.reset();
                tmp.moveTo(x + w * 0.5f, y - h * 0.2f);
                tmp.lineTo(x + w * 1.6f, y - h * 0.45f);
                tmp.lineTo(x + w * 1.6f, y + h * 0.25f);
                tmp.close();
                p.setColor(((int) (night * 70)) << 24 | 0xFFE08A);
                c.drawPath(tmp, p);
            }
            // sombra
            p.setColor(0x33000000);
            r.set(x - w * 0.5f, carY + h * 0.2f, x + w * 0.5f, carY + h * 0.32f);
            c.drawOval(r, p);
            // conversivel: encosto do banco, a gatinha da cintura para cima, volante e para-brisa
            float top = y - h * 0.3f;               // linha da porta
            float catX = x + CAT_DX * w, rad = h * 0.24f;
            if (catJoy > 0) catJoy = Math.max(0, catJoy - dt * 0.9f);
            p.setColor(0xFFB94545);                  // encosto
            r.set(catX - h * 0.36f, top - h * 0.34f, catX + h * 0.2f, top + h * 0.05f);
            c.drawRoundRect(r, h * 0.12f, h * 0.12f, p);
            pose.eyes = catJoy > 0.05f ? CatArt.EYE_HAPPY : (now / 250) % 16 == 0 ? CatArt.EYE_SLEEPY : CatArt.EYE_OPEN;
            pose.mouth = catJoy > 0.4f ? CatArt.MOUTH_OPEN : CatArt.MOUTH_SMILE;
            pose.mouthOpen = catJoy > 0.4f ? 0.6f : 0f;
            pose.blush = catJoy > 0.05f;
            pose.lookX = catJoy > 0.05f ? 0f : 0.6f;
            pose.lean = (float) Math.sin(now / 420.0) * 0.06f;   // balancinho no ritmo do passeio
            pose.earL = (float) Math.sin(now / 160.0) * 0.08f;   // vento nas orelhas
            pose.earR = (float) Math.sin(now / 160.0 + 1.3) * 0.08f;
            pose.pawR = 0.35f;                                   // patinha no volante
            pose.tail = 0;
            // centro do corpo um pouco acima da porta: cabeca e peito ficam a mostra
            float catY = top - rad * 0.15f - (float) Math.abs(Math.sin(now / 210.0)) * h * 0.012f;
            cat.draw(c, catX, catY, rad, pose);
            // cachecol balancando ao vento
            float ny = catY + PetLogic.HEAD_Y * rad + PetLogic.HEAD_R * rad * 0.92f;
            st.setColor(0xFF5BB6E8);
            st.setStrokeWidth(h * 0.07f);
            c.drawLine(catX - rad * 0.55f, ny, catX + rad * 0.55f, ny, st);
            st.setStrokeWidth(h * 0.055f);
            float wx0 = catX - rad * 0.5f, wy0 = ny;
            for (int k = 1; k <= 4; k++) {
                float wx1 = catX - rad * 0.5f - k * h * 0.07f;
                float wy1 = ny + h * 0.02f * k * 0.4f + (float) Math.sin(now / 110.0 + k * 1.1) * h * 0.022f * k * 0.5f;
                c.drawLine(wx0, wy0, wx1, wy1, st);
                wx0 = wx1;
                wy0 = wy1;
            }
            // volante (aro + coluna)
            float vx = catX + rad * 0.95f, vy = top - h * 0.12f;
            st.setColor(0xFF41414A);
            st.setStrokeWidth(h * 0.035f);
            c.drawLine(vx + h * 0.06f, top + h * 0.02f, vx, vy, st);
            c.drawCircle(vx, vy, h * 0.085f, st);
            // para-brisa inclinado (vidro clarinho com moldura)
            float bx = x + w * 0.2f, tx = x + w * 0.12f, wt = top - h * 0.36f;
            tmp.reset();
            tmp.moveTo(bx, top);
            tmp.lineTo(tx, wt);
            tmp.lineTo(tx + w * 0.05f, wt);
            tmp.lineTo(bx + w * 0.07f, top);
            tmp.close();
            p.setColor(0x88DFF3FB);
            c.drawPath(tmp, p);
            st.setColor(0xFFC94F4F);
            st.setStrokeWidth(h * 0.03f);
            c.drawPath(tmp, st);
            // corpo
            p.setColor(0xFFC94F4F);
            r.set(x - w * 0.5f, y - h * 0.3f + h * 0.04f, x + w * 0.5f, y + h * 0.12f + h * 0.04f);
            c.drawRoundRect(r, h * 0.16f, h * 0.16f, p);
            p.setColor(0xFFF06A6A);
            r.set(x - w * 0.5f, y - h * 0.3f, x + w * 0.5f, y + h * 0.12f);
            c.drawRoundRect(r, h * 0.16f, h * 0.16f, p);
            p.setColor(0xFFFFE08A); // farol
            c.drawCircle(x + w * 0.45f, y - h * 0.12f, Math.round(h * 0.07f), p);
            p.setColor(0xFFFFB0A8); // lanterna
            c.drawCircle(x - w * 0.46f, y - h * 0.12f, Math.round(h * 0.05f), p);
            p.setColor(0x55FFFFFF);
            r.set(x - w * 0.4f, y - h * 0.26f, x + w * 0.1f, y - h * 0.2f);
            c.drawRoundRect(r, h * 0.03f, h * 0.03f, p);
            // rodas girando
            float ang = cam / wr;
            for (int i = 0; i < 2; i++) {
                float wx = x + (i == 0 ? -w * 0.3f : w * 0.3f);
                p.setColor(0xFF41414A);
                c.drawCircle(wx, wy, Math.round(wr), p);
                p.setColor(0xFFD6DEE3);
                c.drawCircle(wx, wy, Math.round(wr * 0.5f), p);
                st.setColor(0xFF9AA5AD);
                st.setStrokeWidth(wr * 0.12f);
                for (int k = 0; k < 3; k++) {
                    double a = ang + k * Math.PI * 2 / 3;
                    c.drawLine(wx, wy, wx + (float) Math.cos(a) * wr * 0.45f, wy + (float) Math.sin(a) * wr * 0.45f, st);
                }
            }
        }

        void puff(float x, float y, int n) {
            for (int i = 0; i < n; i++) {
                Bit b = new Bit();
                b.x = x;
                b.y = y + (rnd.nextFloat() - 0.5f) * H * 0.02f;
                b.vx = -speed * (0.3f + rnd.nextFloat() * 0.3f);
                b.vy = -H * (0.02f + rnd.nextFloat() * 0.04f);
                b.max = b.life = 0.9f + rnd.nextFloat() * 0.4f;
                b.size = H * (0.012f + rnd.nextFloat() * 0.01f);
                b.color = 0xFFFFFFFF;
                bits.add(b);
            }
        }

        void splash(float x, float y) {
            for (int i = 0; i < 4; i++) {
                Bit b = new Bit();
                b.x = x;
                b.y = y;
                b.vx = (rnd.nextFloat() - 0.5f) * H * 0.4f;
                b.vy = -H * (0.2f + rnd.nextFloat() * 0.2f);
                b.max = b.life = 0.5f;
                b.size = H * 0.008f;
                b.color = 0xFFDFF3FB;
                bits.add(b);
            }
        }

        void drawBits(Canvas c, float dt) {
            for (int i = bits.size() - 1; i >= 0; i--) {
                Bit b = bits.get(i);
                b.life -= dt;
                if (b.life <= 0) { bits.remove(i); continue; }
                b.x += b.vx * dt;
                b.y += b.vy * dt;
                float a = b.life / b.max;
                p.setColor((b.color & 0xFFFFFF) | ((int) (a * 170) << 24));
                c.drawCircle(b.x, b.y, Math.round(b.size * (2f - a)), p);
            }
        }
    }
}
