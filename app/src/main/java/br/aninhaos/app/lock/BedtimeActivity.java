package br.aninhaos.app.lock;

import android.content.Context;
import android.content.Intent;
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
import android.view.WindowManager;
import android.widget.FrameLayout;

import java.util.Random;

import br.aninhaos.app.R;
import br.aninhaos.app.core.AppLog;
import br.aninhaos.app.core.Icons;
import br.aninhaos.app.core.KidActivity;
import br.aninhaos.app.core.Prefs;
import br.aninhaos.app.core.Theme;
import br.aninhaos.app.core.Widgets;
import br.aninhaos.app.games.CatArt;
import br.aninhaos.app.parental.Brightness;
import br.aninhaos.app.parental.PinActivity;

/**
 * Hora de dormir (no lugar da Camera na Home).
 *
 * Cena calma de noite: a gatinha dorme na caminha com gorrinho e cobertor, respirando devagar e soltando
 * "Zzz"; estrelas piscam e brilham mais quando tocadas (notinha baixinha); carinho na gatinha faz um
 * ronrom bem baixo; toque nela = bocejo (boca abre devagar, se espreguica, som baixinho); ovelhinhas pulam
 * por cima dela, da esquerda para a direita, e so fazem "bee" quando tocadas; luas, estrelas, nuvens,
 * carneirinhos e "z" caem bem devagar (estimulo baixo). Sem desafio,
 * sem placar. A musica de dormir (BedtimeMusic) repete em loop e continua com a tela apagada; o brilho fica
 * reduzido. A tela nao se mantem acesa: apaga no tempo normal do tablet.
 *
 * No horario configurado na Area dos pais, todas as telas infantis vem para ca (KidActivity e LockService);
 * so o cadeado (segurar 2 s + PIN) sai. Fora do horario, e so mais um cantinho (Voltar funciona).
 */
public class BedtimeActivity extends KidActivity {
    static volatile boolean resumed;
    private static final long HOLD_MS = 2000, LEAVE_CHECK_MS = 600;

    private SoundPool pool;
    private final int[] notes = new int[8];
    private int purrId, purrStream, yawnId, baaId;
    private NightView view;
    private final android.os.Handler ui = new android.os.Handler();
    /** Depois do onPause: tela apagada -> musica segue; saiu para outra tela -> pausa. */
    private final Runnable leaveCheck = new Runnable() {
        @Override
        public void run() {
            if (resumed) return;
            if (screenOn()) BedtimeMusic.pause();
            else BedtimeMusic.screenOff();
        }
    };

    public static void show(Context c) {
        try {
            Intent i = new Intent(c, BedtimeActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION
                    | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            c.startActivity(i);
        } catch (RuntimeException e) {
            AppLog.w("abrir hora de dormir", e);
        }
    }

    /** QA pelo adb (AdminProvider dormir_musica_min). */
    public static void qaMusicMinutes(final int min) {
        new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() { BedtimeMusic.qaElapsedMinutes(min); }
        });
    }

    @Override
    protected boolean respectsTimeLimit() { return false; }

    /** A trilha geral pausa aqui: esta tela toca a propria musica de dormir. */
    @Override
    protected boolean wantsMusic() { return false; }

    @SuppressWarnings("deprecation") // isInteractive so existe na API 20
    boolean screenOn() {
        android.os.PowerManager pm = (android.os.PowerManager) getSystemService(POWER_SERVICE);
        return pm == null || pm.isScreenOn();
    }

    @Override
    @SuppressWarnings("deprecation") // SoundPool.Builder so existe na API 21
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);
        pool = new SoundPool(6, AudioManager.STREAM_MUSIC, 0);
        int[] raw = {R.raw.nota_0, R.raw.nota_1, R.raw.nota_2, R.raw.nota_3, R.raw.nota_4, R.raw.nota_5, R.raw.nota_6, R.raw.nota_7};
        for (int i = 0; i < raw.length; i++) notes[i] = br.aninhaos.app.core.SoundLog.load(pool, this, raw[i]);
        purrId = br.aninhaos.app.core.SoundLog.load(pool, this, R.raw.pet_ronrom);
        yawnId = br.aninhaos.app.core.SoundLog.load(pool, this, R.raw.pet_bocejo);
        baaId = br.aninhaos.app.core.SoundLog.load(pool, this, R.raw.bicho_cabra); // "mee" (Freesound 171152 'sheep 1'), um pouco mais agudo

        FrameLayout root = new FrameLayout(this);
        view = new NightView(this);
        root.addView(view, new FrameLayout.LayoutParams(-1, -1));
        // cadeado discreto (segurar 2 s): so um adulto sai daqui no horario de dormir
        View lock = new View(this) {
            final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onDraw(Canvas c) {
                bg.setColor(isPressed() ? 0x55FFFFFF : 0x22FFFFFF);
                float r = Math.min(getWidth(), getHeight()) / 2f;
                c.drawCircle(getWidth() / 2f, getHeight() / 2f, r, bg);
                Icons.draw(c, Icons.Kind.LOCK, getWidth() / 2f, getHeight() / 2f, r * 1.1f, 0x66FFFFFF, 0);
            }

            @Override
            public void setPressed(boolean p) { super.setPressed(p); invalidate(); }
        };
        int ls = Theme.dp(this, 40);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ls, ls);
        lp.leftMargin = lp.topMargin = Theme.dp(this, 12);
        root.addView(lock, lp);
        Widgets.setHoldListener(lock, HOLD_MS, new Runnable() {
            @Override
            public void run() { startActivity(new Intent(BedtimeActivity.this, PinActivity.class)); }
        });
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        ui.removeCallbacks(leaveCheck);
        if (Prefs.musicOn(this)) BedtimeMusic.play(this);
        else BedtimeMusic.pause();
        // brilho baixinho so nesta tela (nunca mais forte que o brilho do tablet)
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = Math.min(Brightness.currentPct(this), 15) / 100f;
        getWindow().setAttributes(lp);
        view.running = true;
        view.invalidate();
    }

    @Override
    protected void onPause() {
        resumed = false;
        view.running = false;
        setPurr(false);
        if (pool != null) br.aninhaos.app.core.SoundLog.autoPause(pool); // #11: nenhum som continua depois de sair do jogo
        ui.removeCallbacks(leaveCheck);
        ui.postDelayed(leaveCheck, LEAVE_CHECK_MS);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (pool != null) pool.release();
        pool = null;
        ui.removeCallbacks(leaveCheck);
        if (isFinishing()) BedtimeMusic.release();
        else if (!resumed) leaveCheck.run(); // destruida pelo sistema: mantem a regra (pausa ou limite)
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (Bedtime.isNow(this)) return; // no horario de dormir, Voltar nao sai
        super.onBackPressed();
    }

    void note(int i) {
        if (pool != null && Prefs.soundsOn(this)) br.aninhaos.app.core.SoundLog.play(pool, notes[i], 0.35f, 0.35f, 1, 0, 1f);
    }

    /** Bocejo sutil (mais baixo que nos jogos: e hora de dormir). */
    void yawnSound() {
        if (pool != null && Prefs.soundsOn(this)) br.aninhaos.app.core.SoundLog.play(pool, yawnId, 0.4f, 0.4f, 1, 0, 1f);
    }

    void baa() {
        if (pool != null && Prefs.soundsOn(this)) br.aninhaos.app.core.SoundLog.play(pool, baaId, 0.45f, 0.45f, 1, 0, 1.1f);
    }

    void setPurr(boolean on) {
        if (pool == null) return;
        if (on && purrStream == 0 && Prefs.soundsOn(this)) purrStream = br.aninhaos.app.core.SoundLog.play(pool, purrId, 0.4f, 0.4f, 1, -1, 0.92f);
        else if (!on && purrStream != 0) { br.aninhaos.app.core.SoundLog.stop(pool, purrStream); purrStream = 0; }
    }

    // =========================================================================================

    static final int MAX_FALL = 10;
    static final long FALL_EVERY_MS = 2600;

    static final long SHEEP_EVERY_MS = 7500, SHEEP_CROSS_MS = 9000, SQUASH_MS = 380;

    /** Ovelhinha que atravessa a tela pulando por cima da gatinha. */
    static final class Hopper {
        BedtimeAnim.SheepPath path;
        float u;            // 0..1 do caminho
        long tappedAt;      // ultimo toque (amassadinha + "bee")
    }

    static final class Faller {
        int kind;
        float x0, y, half, vy, phase, sway, rot, vrot, alpha;
    }

    final class NightView extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        final CatArt cat = new CatArt();
        final CatArt.Pose pose = new CatArt.Pose();
        final Random rnd = new Random(7);
        boolean running;
        Bitmap bg;
        float W, H, R, catX, catY;
        // estrelas: x, y, tamanho, fase, brilho extra (toque)
        float[][] stars;
        final float[][] zzz = new float[4][]; // x, y, vida
        long nextZ, shootAt, shootStart, lastFrame;
        float shootX, shootY;
        boolean petting;
        float downX, downY, moved;
        // coisinhas caindo devagar: lua, estrela, nuvem, carneirinho, "z"
        final Faller[] fallers = new Faller[MAX_FALL];
        final Paint fallPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
        final RectF fr = new RectF();
        Bitmap[] sprites;
        long nextFall;
        // bocejo (toque na gatinha) e ovelhinhas pulando
        long yawnStart;
        boolean downOnCat;
        final Hopper[] hoppers = new Hopper[2];
        Bitmap[] sheep;
        float sheepHalf;
        long nextSheep;
        final Paint sheepPaint = new Paint(Paint.FILTER_BITMAP_FLAG);

        NightView(Context c) {
            super(c);
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            W = w;
            H = h;
            R = h * 0.14f;
            catX = w * 0.5f;
            catY = h * 0.78f - R * 0.3f;
            stars = new float[24][];
            for (int i = 0; i < stars.length; i++) {
                float x, y;
                do { x = rnd.nextFloat() * w; y = rnd.nextFloat() * h * 0.55f + h * 0.04f; }
                while (Math.abs(x - w * 0.82f) < h * 0.14f && y < h * 0.32f); // nao em cima da lua
                stars[i] = new float[]{x, y, h * (0.012f + rnd.nextFloat() * 0.014f), rnd.nextFloat() * 6.28f, 0};
            }
            if (bg != null) bg.recycle();
            bg = null;
            shootAt = SystemClock.uptimeMillis() + 15000;
            if (sprites != null) for (Bitmap b : sprites) b.recycle();
            sprites = FallArt.sprites(Math.round(R * 0.9f));
            // ja comeca com algumas no ar (tela nao abre vazia)
            for (int i = 0; i < fallers.length; i++) fallers[i] = null;
            for (int i = 0; i < 5; i++) spawn(H * (0.08f + 0.6f * rnd.nextFloat()));
            nextFall = SystemClock.uptimeMillis() + FALL_EVERY_MS;
            sheepHalf = R * 0.62f; // grande o bastante para o dedo dela
            if (sheep != null) for (Bitmap b : sheep) b.recycle();
            sheep = FallArt.jumpSheep(Math.round(sheepHalf * 2));
            for (int i = 0; i < hoppers.length; i++) hoppers[i] = null;
            nextSheep = SystemClock.uptimeMillis() + 1200; // a primeira aparece logo
        }

        BedtimeAnim.SheepPath sheepPath() {
            float catTop = catY - R * 2.35f; // ponta do gorrinho
            float ground = H * 0.87f - sheepHalf * 0.62f, apex = catTop - sheepHalf * 0.7f - R * 0.15f;
            return new BedtimeAnim.SheepPath(W, catX, R * 2f, ground, apex, sheepHalf);
        }

        void drawSheep(Canvas c, float dt, long now) {
            if (now > nextSheep) {
                boolean spaced = true; // nao nasce colada na anterior
                for (Hopper h : hoppers) if (h != null && h.u < 0.45f) spaced = false;
                for (int i = 0; spaced && i < hoppers.length; i++) {
                    if (hoppers[i] != null) continue;
                    Hopper h = new Hopper();
                    h.path = sheepPath();
                    hoppers[i] = h;
                    break;
                }
                nextSheep = now + SHEEP_EVERY_MS + rnd.nextInt(2000);
            }
            for (int i = 0; i < hoppers.length; i++) {
                Hopper h = hoppers[i];
                if (h == null) continue;
                h.u += dt * 1000f / SHEEP_CROSS_MS;
                if (h.u >= 1f) { hoppers[i] = null; continue; }
                BedtimeAnim.SheepPath sp = h.path;
                float x = sp.x(h.u), y = sp.y(h.u);
                int frame = sp.airborne(h.u) ? 2 : ((int) (x / (sheepHalf * 1.6f)) & 1);
                float k = (now - h.tappedAt) / (float) SQUASH_MS, sx = 1f, sy = 1f;
                if (h.tappedAt > 0 && k < 1f) { // amassadinha de quem levou um toque
                    float q = (float) Math.sin(k * Math.PI);
                    sx = 1f + 0.16f * q;
                    sy = 1f - 0.16f * q;
                    for (int j = 0; j < 3; j++) { // tres estrelinhas saindo
                        double a = -Math.PI / 2 + (j - 1) * 0.8;
                        float d = sheepHalf * (0.9f + 0.6f * k);
                        star(c, x + (float) Math.cos(a) * d, y + (float) Math.sin(a) * d, sheepHalf * 0.18f,
                                ((int) ((1f - k) * 220)) << 24 | 0xFFF3C4);
                    }
                }
                sheepPaint.setAlpha(240);
                c.save();
                c.translate(x, y);
                c.rotate(sp.angle(h.u));
                c.scale(sx, sy);
                fr.set(-sheepHalf, -sheepHalf, sheepHalf, sheepHalf);
                c.drawBitmap(sheep[frame], null, fr, sheepPaint);
                c.restore();
            }
        }

        /** Toque numa ovelhinha: "bee" + amassadinha. */
        boolean tapSheep(float x, float y, long now) {
            for (Hopper h : hoppers) {
                if (h == null || !h.path.hit(h.u, x, y)) continue;
                if (now - h.tappedAt > 700) { h.tappedAt = now; baa(); AppLog.i("dormir: ovelhinha tocada (bee)"); }
                return true;
            }
            return false;
        }

        boolean onCat(float x, float y) {
            return Math.abs(x - catX) < R * 1.3f && y > catY - R * 2.2f && y < catY + R * 1.4f;
        }

        void spawn(float y) {
            for (int i = 0; i < fallers.length; i++) {
                if (fallers[i] != null) continue;
                Faller f = new Faller();
                float k = rnd.nextFloat();
                f.kind = k < 0.32f ? FallArt.STAR : k < 0.56f ? FallArt.MOON : k < 0.72f ? FallArt.CLOUD : k < 0.87f ? FallArt.SHEEP : FallArt.Z;
                float big = f.kind == FallArt.CLOUD || f.kind == FallArt.SHEEP ? 1.5f : f.kind == FallArt.MOON ? 1.25f : 1f;
                f.half = R * (0.17f + rnd.nextFloat() * 0.11f) * big;
                f.x0 = W * (0.04f + rnd.nextFloat() * 0.92f);
                f.y = y;
                f.vy = R * (0.25f + rnd.nextFloat() * 0.2f);
                f.phase = rnd.nextFloat() * 6.28f;
                f.sway = R * (0.15f + rnd.nextFloat() * 0.25f);
                f.rot = rnd.nextFloat() * 40 - 20;
                boolean spins = f.kind == FallArt.STAR || f.kind == FallArt.MOON;
                f.vrot = spins ? (rnd.nextBoolean() ? 1 : -1) * (5 + rnd.nextFloat() * 9) : 0;
                f.alpha = 0.45f + rnd.nextFloat() * 0.25f;
                fallers[i] = f;
                return;
            }
        }

        void drawFallers(Canvas c, float dt, float t, long now) {
            if (now > nextFall) {
                nextFall = now + FALL_EVERY_MS + rnd.nextInt(1500);
                spawn(-R * 0.5f);
            }
            for (int i = 0; i < fallers.length; i++) {
                Faller f = fallers[i];
                if (f == null) continue;
                f.y += f.vy * dt;
                if (f.y - f.half > H * 0.95f) { fallers[i] = null; continue; }
                f.rot += f.vrot * dt;
                float x = f.x0 + (float) Math.sin(t * 0.45f + f.phase) * f.sway;
                float rot = f.vrot != 0 ? f.rot : f.rot * 0.3f + 7f * (float) Math.sin(t * 0.6f + f.phase);
                // aparece devagar no alto e some devagar perto das colinas
                float fin = Math.min(1f, Math.max(0f, (f.y + R * 0.5f) / (H * 0.15f)));
                float fout = Math.min(1f, Math.max(0f, (H * 0.92f - f.y) / (H * 0.22f)));
                int a = (int) (255 * f.alpha * fin * fout);
                if (a <= 2) continue;
                fallPaint.setAlpha(a);
                c.save();
                c.translate(x, f.y);
                c.rotate(rot);
                fr.set(-f.half, -f.half, f.half, f.half);
                c.drawBitmap(sprites[f.kind], null, fr, fallPaint);
                c.restore();
            }
        }

        Bitmap makeBg() {
            Bitmap b = Bitmap.createBitmap((int) W, (int) H, Bitmap.Config.RGB_565);
            Canvas c = new Canvas(b);
            Paint q = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
            q.setShader(new LinearGradient(0, 0, 0, H, 0xFF1F2457, 0xFF4B3F86, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, W, H, q);
            q.setShader(null);
            // lua crescente
            float mx = W * 0.82f, my = H * 0.17f, mr = H * 0.1f;
            q.setColor(0xFFFFF3C4);
            c.drawCircle(mx, my, mr, q);
            q.setShader(new LinearGradient(0, 0, 0, H, 0xFF1F2457, 0xFF4B3F86, Shader.TileMode.CLAMP));
            c.drawCircle(mx + mr * 0.45f, my - mr * 0.25f, mr * 0.85f, q);
            q.setShader(null);
            // colinas
            q.setColor(0xFF3A3170);
            r.set(-W * 0.2f, H * 0.7f, W * 0.6f, H * 1.3f);
            c.drawOval(r, q);
            q.setColor(0xFF33295F);
            r.set(W * 0.35f, H * 0.74f, W * 1.2f, H * 1.3f);
            c.drawOval(r, q);
            // tapete
            q.setColor(0xFF5E4B9E);
            r.set(catX - R * 3f, H * 0.83f, catX + R * 3f, H * 0.98f);
            c.drawOval(r, q);
            return b;
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX(), y = e.getY();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = x; downY = y; moved = 0;
                    downOnCat = false;
                    if (tapSheep(x, y, SystemClock.uptimeMillis())) { invalidate(); return true; }
                    // estrela tocada brilha mais, com uma notinha baixinha
                    for (int i = 0; i < stars.length; i++) {
                        float[] s = stars[i];
                        if (Math.hypot(x - s[0], y - s[1]) < H * 0.06f) {
                            s[4] = 1f;
                            note(4 + (i % 4));
                            invalidate();
                            return true;
                        }
                    }
                    downOnCat = onCat(x, y);
                    break;
                case MotionEvent.ACTION_MOVE:
                    moved += Math.hypot(x - downX, y - downY);
                    downX = x; downY = y;
                    if (onCat(x, y) && moved > R * 0.15f) { petting = true; setPurr(true); }
                    break;
                case MotionEvent.ACTION_UP:
                    // toque (sem arrastar) na gatinha: ela boceja, se ja nao estiver bocejando
                    long nowUp = SystemClock.uptimeMillis();
                    if (downOnCat && !petting && moved < R * 0.15f && nowUp - yawnStart > BedtimeAnim.YAWN_MS) {
                        yawnStart = nowUp;
                        yawnSound();
                        AppLog.i("dormir: bocejo");
                    }
                    petting = false;
                    setPurr(false);
                    break;
                case MotionEvent.ACTION_CANCEL:
                    petting = false;
                    setPurr(false);
                    break;
                default:
                    break;
            }
            invalidate();
            return true;
        }

        @Override
        protected void onDraw(Canvas c) {
            long now = SystemClock.uptimeMillis();
            float dt = lastFrame == 0 ? 0.05f : Math.min(0.1f, (now - lastFrame) / 1000f);
            lastFrame = now;
            float t = now / 1000f;
            if (bg == null) bg = makeBg();
            c.drawBitmap(bg, 0, 0, null);

            // estrelas (piscam devagar; tocadas brilham e esfriam)
            for (float[] s : stars) {
                s[4] = Math.max(0, s[4] - dt * 0.6f);
                float tw = 0.45f + 0.35f * (float) Math.sin(t * 0.9f + s[3]) + s[4] * 0.6f;
                int a = (int) (Math.min(1f, tw) * 255);
                if (s[4] > 0) { p.setColor((int) (s[4] * 90) << 24 | 0xFFF3C4); c.drawCircle(s[0], s[1], s[2] * 3.2f, p); }
                star(c, s[0], s[1], s[2] * (1f + s[4]), (a << 24) | 0xFFF3C4);
            }
            // estrela cadente de vez em quando
            if (now > shootAt) {
                shootStart = now;
                shootAt = now + 20000 + rnd.nextInt(20000);
                shootX = W * (0.15f + rnd.nextFloat() * 0.4f);
                shootY = H * (0.05f + rnd.nextFloat() * 0.15f);
            }
            float st = (now - shootStart) / 1200f;
            if (st >= 0 && st < 1) {
                float x = shootX + st * W * 0.3f, y = shootY + st * H * 0.15f;
                p.setStrokeWidth(H * 0.006f);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(((int) ((1 - st) * 200) << 24) | 0xFFF3C4);
                c.drawLine(x - W * 0.06f, y - H * 0.03f, x, y, p);
            }

            drawFallers(c, dt, t, now);

            // caminha (fundo), gatinha dormindo, cobertor e borda da caminha
            p.setColor(0xFF9C6B43);
            r.set(catX - R * 1.9f, catY + R * 0.2f, catX + R * 1.9f, catY + R * 1.55f);
            c.drawOval(r, p);
            CatArt.Pose q = pose;
            q.eyes = CatArt.EYE_SLEEPY; // olhos fechados
            q.mouth = 0;
            q.nightcap = true;
            q.blush = true;
            q.lean = 0.12f + (petting ? 0.06f * (float) Math.sin(t * 3) : 0);
            q.breath = (float) Math.sin(t * 1.1f) * 1.6f; // respiracao lenta e funda
            q.tail = 0.15f * (float) Math.sin(t * 0.6f);
            q.earL = q.earR = 0;
            float yu = (now - yawnStart) / (float) BedtimeAnim.YAWN_MS;
            if (yawnStart > 0 && yu < 1f) { // bocejo: boca abre devagar, cabeca endireita, se espreguica
                float o = BedtimeAnim.yawnOpen(yu);
                q.mouth = CatArt.MOUTH_OPEN;
                q.mouthOpen = o;
                q.lean -= 0.16f * o;
                q.breath += 1.4f * o;
                q.earL = -0.3f * o;
                q.earR = 0.3f * o;
                if (yu > 0.95f) nextZ = 0; // no fim do bocejo sai um "z" na hora
            }
            cat.draw(c, catX, catY, R, q);
            // cobertor com estrelinhas
            p.setColor(0xFFF4A6BE);
            r.set(catX - R * 1.55f, catY - R * 0.05f + (float) Math.sin(t * 1.1f) * R * 0.02f, catX + R * 1.55f, catY + R * 1.4f);
            c.drawRoundRect(r, R * 0.35f, R * 0.35f, p);
            p.setColor(0xFFF8C5D6);
            r.set(catX - R * 1.55f, r.top, catX + R * 1.55f, r.top + R * 0.25f);
            c.drawRoundRect(r, R * 0.15f, R * 0.15f, p);
            for (int i = 0; i < 5; i++) star(c, catX + (i - 2) * R * 0.55f, catY + R * (0.55f + (i % 2) * 0.35f), R * 0.09f, 0xCCFFFFFF);
            p.setColor(0xFFB98257);
            r.set(catX - R * 2f, catY + R * 1.05f, catX + R * 2f, catY + R * 1.6f);
            c.drawRoundRect(r, R * 0.3f, R * 0.3f, p);

            drawSheep(c, dt, now);

            // Zzz subindo
            if (now > nextZ) {
                nextZ = now + 2600;
                for (int i = 0; i < zzz.length; i++) if (zzz[i] == null) { zzz[i] = new float[]{catX + R * 0.7f, catY - R * 2.1f, 3f}; break; }
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeJoin(Paint.Join.ROUND);
            for (int i = 0; i < zzz.length; i++) {
                float[] z = zzz[i];
                if (z == null) continue;
                z[2] -= dt;
                if (z[2] <= 0) { zzz[i] = null; continue; }
                z[0] += dt * R * 0.25f;
                z[1] -= dt * R * 0.35f;
                float a = Math.min(1f, z[2] / 1.5f), s = R * (0.18f + (3f - z[2]) * 0.05f);
                p.setColor(((int) (a * 200)) << 24 | 0xE8E4FF);
                p.setStrokeWidth(s * 0.18f);
                c.save();
                c.translate(z[0], z[1]);
                c.drawPath(zPath(Math.round(s)), p);
                c.restore();
            }
            p.setStyle(Paint.Style.FILL);

            if (running) postInvalidateDelayed(50); // ~20 quadros/s: tudo e devagar aqui
        }

        final java.util.HashMap<Integer, Path> zCache = new java.util.HashMap<>(), sCache = new java.util.HashMap<>();

        Path zPath(int s) {
            Path pa = zCache.get(s);
            if (pa != null) return pa;
            pa = new Path();
            float h = s * 0.5f;
            pa.moveTo(-h, -h);
            pa.lineTo(h, -h);
            pa.lineTo(-h, h);
            pa.lineTo(h, h);
            if (zCache.size() > 60) zCache.clear();
            zCache.put(s, pa);
            return pa;
        }

        void star(Canvas c, float x, float y, float s, int color) {
            int k = Math.max(2, Math.round(s));
            Path pa = sCache.get(k);
            if (pa == null) {
                pa = new Path();
                pa.moveTo(0, -k);
                pa.quadTo(0, 0, k, 0);
                pa.quadTo(0, 0, 0, k);
                pa.quadTo(0, 0, -k, 0);
                pa.quadTo(0, 0, 0, -k);
                pa.close();
                if (sCache.size() > 80) sCache.clear();
                sCache.put(k, pa);
            }
            p.setColor(color);
            c.save();
            c.translate(x, y);
            c.drawPath(pa, p);
            c.restore();
        }
    }
}
