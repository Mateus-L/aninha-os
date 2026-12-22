package br.aninhaos.app.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import br.aninhaos.app.R;
import br.aninhaos.app.core.Icons;
import br.aninhaos.app.core.Prefs;
import br.aninhaos.app.games.CatArt;

/**
 * Abertura animada do Aninha OS (v0.8.0), ~6,8 s, uma vez por boot (ver {@link Opening}).
 *
 * Roteiro: noite estrelada que amanhece → o sol nasce sorrindo, girando os raios → morros e flores sobem →
 * as letras A-n-i-n-h-a caem uma a uma, quicando, cada uma com uma nota do xilofone (escala subindo) →
 * a gatinha pula de tras do morro e acena com um "miau" → chuva de confete e baloes subindo → some.
 * Tocar na tela solta estrelinhas e uma nota (nao pula a abertura: a crianca toca em tudo).
 * Tudo desenhado em pixels (sem canvas.scale: no 4.2 com GPU fica borrado). Sons so do proprio app.
 */
public class OpeningView extends View {
    public interface Done { void run(); }

    private static final int[] LETTER_COLORS = {0xFFF7A35C, 0xFFF0789A, 0xFF6FA9D8, 0xFF7DBF90, 0xFFA88AD8, 0xFFF2B33D};
    private static final String WORD = "Aninha";
    private static final long LETTER0 = 1500, LETTER_STEP = 260, LETTER_FALL = 620;
    private static final long CAT_AT = 3400, PARTY_AT = 3700;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path tmp = new Path();
    private final Random rnd = new Random(11);
    private final CatArt cat = new CatArt();
    private final CatArt.Pose pose = new CatArt.Pose();
    private final List<float[]> bits = new ArrayList<>();   // x, y, vx, vy, vida, max, tam, cor, tipo(0 confete,1 brilho), giro
    private final float[][] stars = new float[34][3];       // x, y (0..1), fase
    private final float[][] balloons = new float[7][4];     // x (0..1), atraso ms, cor idx, balanco
    private Shader dayShader, nightShader;
    private Path hillBack, hillFront;
    private float W, H;
    private long start = -1, lastFrame;
    private boolean finished;
    private Done done;
    private SoundPool pool;
    private final int[] notes = new int[8];
    private int sMiau, sBrilho, sFesta, sPop;
    private int nextLetterSound, catSaid, partySaid;
    // v0.10.5: espera o sistema acalmar antes de comecar (ver Opening.Gate)
    private final Opening.Gate gate = new Opening.Gate();
    private boolean ready, focused;
    private long waitStart = -1, animT, lastCpuRead, lastLog;
    private long[] lastCpu;
    private float idle = -1f;
    private int soundsToLoad, soundsLoaded;

    public OpeningView(Context c) {
        super(c);
        s.setStyle(Paint.Style.STROKE);
        s.setStrokeCap(Paint.Cap.ROUND);
        s.setStrokeJoin(Paint.Join.ROUND);
        txt.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
        txt.setTextAlign(Paint.Align.CENTER);
        for (float[] st : stars) { st[0] = rnd.nextFloat(); st[1] = rnd.nextFloat() * 0.6f; st[2] = rnd.nextFloat() * 6.28f; }
        for (int i = 0; i < balloons.length; i++) {
            balloons[i][0] = 0.07f + i * 0.143f + (rnd.nextFloat() - 0.5f) * 0.05f;
            balloons[i][1] = 3800 + rnd.nextInt(900);
            balloons[i][2] = i % LETTER_COLORS.length;
            balloons[i][3] = rnd.nextFloat() * 6.28f;
        }
        loadSounds(c);
    }

    @SuppressWarnings("deprecation") // SoundPool.Builder so existe na API 21
    private void loadSounds(Context c) {
        pool = new SoundPool(5, AudioManager.STREAM_MUSIC, 0);
        soundsToLoad = 12;
        pool.setOnLoadCompleteListener(new SoundPool.OnLoadCompleteListener() {
            @Override
            public void onLoadComplete(SoundPool sp, int id, int status) { soundsLoaded++; }
        });
        int[] xilo = {R.raw.inst_xilo_0, R.raw.inst_xilo_1, R.raw.inst_xilo_2, R.raw.inst_xilo_3,
                R.raw.inst_xilo_4, R.raw.inst_xilo_5, R.raw.inst_xilo_6, R.raw.inst_xilo_7};
        for (int i = 0; i < 8; i++) notes[i] = br.aninhaos.app.core.SoundLog.load(pool, c, xilo[i]);
        sMiau = br.aninhaos.app.core.SoundLog.load(pool, c, R.raw.pet_miau1);
        sBrilho = br.aninhaos.app.core.SoundLog.load(pool, c, R.raw.emo_brilho);
        sFesta = br.aninhaos.app.core.SoundLog.load(pool, c, R.raw.emo_festa);
        sPop = br.aninhaos.app.core.SoundLog.load(pool, c, R.raw.pet_pop);
    }

    public void setOnDone(Done d) { done = d; }

    private void sfx(int id, float vol, float rate) {
        if (pool == null || !Prefs.soundsOn(getContext())) return;
        br.aninhaos.app.core.SoundLog.play(pool, id, vol, vol, 1, 0, rate);
    }

    public void release() {
        if (pool != null) pool.release();
        pool = null;
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        W = w; H = h;
        dayShader = new LinearGradient(0, 0, 0, h, new int[]{0xFF8FD0F5, 0xFFFCE3C4, 0xFFFFC98F}, new float[]{0f, 0.62f, 1f}, Shader.TileMode.CLAMP);
        nightShader = new LinearGradient(0, 0, 0, h, new int[]{0xFF232A5C, 0xFF4B3F7A, 0xFF9A6B8E}, new float[]{0f, 0.65f, 1f}, Shader.TileMode.CLAMP);
        hillBack = new Path();
        hillBack.moveTo(0, h * 0.80f);
        hillBack.cubicTo(w * 0.18f, h * 0.64f, w * 0.38f, h * 0.70f, w * 0.52f, h * 0.76f);
        hillBack.cubicTo(w * 0.70f, h * 0.83f, w * 0.85f, h * 0.62f, w, h * 0.70f);
        hillBack.lineTo(w, h); hillBack.lineTo(0, h); hillBack.close();
        hillFront = new Path();
        hillFront.moveTo(0, h * 0.90f);
        hillFront.cubicTo(w * 0.25f, h * 0.80f, w * 0.40f, h * 0.83f, w * 0.50f, h * 0.84f);
        hillFront.cubicTo(w * 0.62f, h * 0.85f, w * 0.80f, h * 0.78f, w, h * 0.88f);
        hillFront.lineTo(w, h); hillFront.lineTo(0, h); hillFront.close();
    }

    @Override
    public void onWindowFocusChanged(boolean hasWindowFocus) {
        super.onWindowFocusChanged(hasWindowFocus);
        focused = hasWindowFocus;
    }

    /** Boot do Android terminado e a animacao dele parada (true se nao der para ler). */
    private static boolean bootDone() {
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            java.lang.reflect.Method get = sp.getMethod("get", String.class);
            String done = (String) get.invoke(null, "sys.boot_completed");
            String anim = (String) get.invoke(null, "init.svc.bootanim");
            return !"0".equals(done) && !"".equals(done) && !"running".equals(anim);
        } catch (Exception | LinkageError e) {
            return true;
        }
    }

    private static long[] readCpu() {
        java.io.BufferedReader in = null;
        try {
            in = new java.io.BufferedReader(new java.io.FileReader("/proc/stat"), 256);
            return Opening.parseCpuLine(in.readLine());
        } catch (java.io.IOException | RuntimeException e) {
            return null;
        } finally {
            if (in != null) try { in.close(); } catch (java.io.IOException ignored) { }
        }
    }

    /** Tela de espera: o mesmo ceu de noite do comeco da abertura, com estrelas piscando e tres pontinhos. */
    private void drawWaiting(Canvas c, long now) {
        drawSky(c, 0, now - waitStart);
        p.setShader(null);
        for (int i = 0; i < 3; i++) {
            float u = (float) Math.sin((now - waitStart) / 260.0 - i * 0.7);
            p.setColor(0xFFFFF6D0);
            p.setAlpha((int) (110 + 110 * Math.max(0f, u)));
            c.drawCircle(W / 2f + (i - 1) * H * 0.05f, H * 0.82f - Math.max(0f, u) * H * 0.012f, H * 0.011f, p);
        }
        p.setAlpha(255);
    }

    @Override
    protected void onDetachedFromWindow() {
        release();
        super.onDetachedFromWindow();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (ready && (e.getActionMasked() == MotionEvent.ACTION_DOWN || e.getActionMasked() == MotionEvent.ACTION_POINTER_DOWN)) {
            int i = e.getActionIndex();
            sparkle(e.getX(i), e.getY(i), 14);
            sfx(notes[rnd.nextInt(8)], 0.55f, 1f);
        }
        return true;
    }

    private void sparkle(float x, float y, int n) {
        for (int i = 0; i < n; i++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            float v = (0.15f + rnd.nextFloat() * 0.35f) * H;
            bits.add(new float[]{x, y, (float) Math.cos(a) * v, (float) Math.sin(a) * v, 0, 0.7f + rnd.nextFloat() * 0.4f,
                    H * (0.012f + rnd.nextFloat() * 0.012f), LETTER_COLORS[rnd.nextInt(LETTER_COLORS.length)], 1, 0});
        }
    }

    private void confetti() {
        for (int i = 0; i < 70; i++) {
            bits.add(new float[]{rnd.nextFloat() * W, -H * 0.05f - rnd.nextFloat() * H * 0.3f, (rnd.nextFloat() - 0.5f) * H * 0.2f,
                    H * (0.25f + rnd.nextFloat() * 0.25f), 0, 3.2f, H * (0.012f + rnd.nextFloat() * 0.01f),
                    LETTER_COLORS[rnd.nextInt(LETTER_COLORS.length)], 0, rnd.nextFloat() * 360f});
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        if (W <= 0) return;
        long now = SystemClock.uptimeMillis();
        if (!ready) {
            if (waitStart < 0) { waitStart = now; lastFrame = now; focused = hasWindowFocus(); }
            long frameMs = now - lastFrame;
            lastFrame = now;
            if (now - lastCpuRead >= 500) {
                long[] cpu = readCpu();
                if (lastCpu != null) idle = Opening.idleFraction(lastCpu, cpu);
                lastCpu = cpu;
                lastCpuRead = now;
            }
            float cpuIdle = idle;
            boolean go = gate.feed(frameMs, bootDone(), focused, soundsLoaded >= soundsToLoad, cpuIdle, now - waitStart);
            if (now - lastLog >= 5000) {
                lastLog = now;
                br.aninhaos.app.core.AppLog.i("abertura: esperando (" + gate.why() + ", ocioso " + Math.round(idle * 100)
                        + "%, quadro " + frameMs + " ms)");
            }
            if (!go) {
                drawWaiting(c, now);
                postInvalidateOnAnimation();
                return;
            }
            ready = true;
            br.aninhaos.app.core.AppLog.i("abertura: comecando depois de " + (now - waitStart) / 1000 + " s de espera (" + gate.why() + ")");
            start = now;
            animT = 0;
        }
        // relogio da animacao anda no maximo MAX_STEP_MS por quadro: se engasgar, a animacao (e o som) esperam
        long step = Math.min(Opening.MAX_STEP_MS, Math.max(0, now - lastFrame));
        animT += step;
        long t = animT;
        float dt = step / 1000f;
        lastFrame = now;

        events(t);
        drawSky(c, t, t);
        drawSun(c, t);
        drawClouds(c, t);
        drawBalloons(c, t);
        float hillRise = Opening.smooth(Opening.span(t, 500, 1500));
        float hy = (1f - hillRise) * H * 0.35f;
        c.save();
        c.translate(0, hy);
        p.setShader(null);
        p.setColor(0xFF9ED39A);
        c.drawPath(hillBack, p);
        c.restore();
        drawCat(c, t, hy);
        c.save();
        c.translate(0, hy);
        p.setColor(0xFF7DBF77);
        c.drawPath(hillFront, p);
        c.restore();
        drawFlowers(c, t, hy);
        drawWord(c, t);
        drawHearts(c, t);
        drawBits(c, dt);

        if (t < Opening.DURATION_MS) {
            postInvalidateOnAnimation();
        } else if (!finished) {
            finished = true;
            if (done != null) done.run();
            postInvalidateOnAnimation(); // continua animando durante o "sumir"
        } else if (t < Opening.DURATION_MS + Opening.FADE_MS + 200) {
            postInvalidateOnAnimation();
        }
    }

    private void events(long t) {
        while (nextLetterSound < WORD.length() && t >= LETTER0 + nextLetterSound * LETTER_STEP + (long) (LETTER_FALL * 0.6f)) {
            sfx(notes[Math.min(7, nextLetterSound + (nextLetterSound >= 3 ? 1 : 0))], 0.7f, 1f); // do re mi fa... sobe
            float x = letterX(nextLetterSound);
            sparkle(x, H * 0.40f, 6);
            nextLetterSound++;
        }
        if (catSaid == 0 && t >= CAT_AT + 300) { catSaid = 1; sfx(sMiau, 0.8f, 1.05f); }
        if (partySaid == 0 && t >= PARTY_AT) {
            partySaid = 1;
            sfx(notes[7], 0.7f, 1f);
            sfx(sBrilho, 0.6f, 1f);
            confetti();
        }
        if (partySaid == 1 && t >= PARTY_AT + 500) { partySaid = 2; sfx(sFesta, 0.55f, 1f); }
    }

    private void drawSky(Canvas c, long t, long tw) {
        p.setColor(0xFFFFFFFF); // opaco: o confete do quadro anterior deixa o Paint com alfa baixo
        p.setShader(dayShader);
        c.drawRect(0, 0, W, H, p);
        float night = 1f - Opening.smooth(Opening.span(t, 200, 1700));
        if (night > 0.01f) {
            p.setShader(nightShader);
            p.setColor(0xFFFFFFFF);
            p.setAlpha((int) (255 * night));
            c.drawRect(0, 0, W, H, p);
            p.setAlpha(255);
            p.setShader(null);
            for (float[] st : stars) {
                float twk = 0.55f + 0.45f * (float) Math.sin(st[2] + tw / 220f);
                p.setColor(0xFFFFF6D0);
                p.setAlpha((int) (255 * night * twk));
                c.drawCircle(st[0] * W, st[1] * H, H * 0.006f + H * 0.004f * twk, p);
            }
            p.setAlpha(255);
        }
        p.setShader(null);
    }

    private void drawSun(Canvas c, long t) {
        float u = Opening.smooth(Opening.span(t, 300, 2000));
        float R = H * 0.11f;
        float cx = W * 0.83f, cy = H * 0.72f - u * H * 0.52f;
        // brilho
        p.setColor(0x33FFE9A0);
        c.drawCircle(cx, cy, R * 2.1f, p);
        p.setColor(0x44FFE08A);
        c.drawCircle(cx, cy, R * 1.55f, p);
        // raios girando
        s.setColor(0xFFFFC94D);
        s.setStrokeWidth(R * 0.16f);
        double rot = t / 1400.0;
        for (int i = 0; i < 12; i++) {
            double a = rot + i * Math.PI / 6;
            float r0 = R * 1.22f, r1 = R * (1.55f + 0.08f * (float) Math.sin(t / 200.0 + i));
            c.drawLine(cx + (float) Math.cos(a) * r0, cy + (float) Math.sin(a) * r0,
                    cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1, s);
        }
        p.setColor(0xFFFFD45C);
        c.drawCircle(cx, cy, R, p);
        // carinha
        boolean blink = (t % 2600) < 140;
        s.setColor(0xFF8A5A2B);
        s.setStrokeWidth(R * 0.09f);
        float ex = R * 0.33f, ey = cy - R * 0.12f;
        if (blink) {
            c.drawLine(cx - ex - R * 0.1f, ey, cx - ex + R * 0.1f, ey, s);
            c.drawLine(cx + ex - R * 0.1f, ey, cx + ex + R * 0.1f, ey, s);
        } else {
            p.setColor(0xFF8A5A2B);
            c.drawCircle(cx - ex, ey, R * 0.09f, p);
            c.drawCircle(cx + ex, ey, R * 0.09f, p);
        }
        r.set(cx - R * 0.38f, cy - R * 0.15f, cx + R * 0.38f, cy + R * 0.48f);
        c.drawArc(r, 20, 140, false, s);
        p.setColor(0x66F08A7E);
        c.drawCircle(cx - R * 0.55f, cy + R * 0.18f, R * 0.14f, p);
        c.drawCircle(cx + R * 0.55f, cy + R * 0.18f, R * 0.14f, p);
    }

    private void drawClouds(Canvas c, long t) {
        float a = Opening.smooth(Opening.span(t, 600, 1800));
        if (a <= 0) return;
        p.setColor(0xFFFFFFFF);
        p.setAlpha((int) (235 * a));
        cloud(c, ((t / 40f) % (W + H)) - H * 0.4f + W * 0.08f, H * 0.17f, H * 0.07f);
        cloud(c, W * 0.55f - (t / 60f) % (W * 0.6f), H * 0.30f, H * 0.055f);
        p.setAlpha(255);
    }

    private void cloud(Canvas c, float x, float y, float k) {
        c.drawCircle(x, y, k, p);
        c.drawCircle(x + k * 1.1f, y - k * 0.45f, k * 1.2f, p);
        c.drawCircle(x + k * 2.3f, y, k * 0.95f, p);
        r.set(x - k * 0.2f, y - k * 0.1f, x + k * 2.6f, y + k * 0.75f);
        c.drawRoundRect(r, k * 0.4f, k * 0.4f, p);
    }

    private void drawBalloons(Canvas c, long t) {
        for (float[] b : balloons) {
            float u = (t - b[1]) / 3200f;
            if (u <= 0) continue;
            float k = H * 0.055f;
            float x = b[0] * W + (float) Math.sin(b[3] + t / 500.0) * H * 0.02f;
            float y = H * 1.1f - u * H * 1.25f;
            if (y < -k * 4) continue;
            s.setColor(0x99FFFFFF);
            s.setStrokeWidth(Math.max(1.5f, H * 0.003f));
            tmp.reset();
            tmp.moveTo(x, y + k * 1.15f);
            tmp.quadTo(x + (float) Math.sin(t / 300.0 + b[3]) * k * 0.5f, y + k * 2f, x, y + k * 2.9f);
            c.drawPath(tmp, s);
            p.setColor(LETTER_COLORS[(int) b[2]]);
            r.set(x - k * 0.85f, y - k, x + k * 0.85f, y + k * 1.1f);
            c.drawOval(r, p);
            tmp.reset();
            tmp.moveTo(x, y + k * 1.05f);
            tmp.lineTo(x - k * 0.18f, y + k * 1.3f);
            tmp.lineTo(x + k * 0.18f, y + k * 1.3f);
            tmp.close();
            c.drawPath(tmp, p);
            p.setColor(0x66FFFFFF);
            r.set(x - k * 0.5f, y - k * 0.7f, x - k * 0.15f, y - k * 0.1f);
            c.drawOval(r, p);
        }
    }

    private void drawCat(Canvas c, long t, float hy) {
        if (t < CAT_AT) return;
        float u = Math.min(1f, (t - CAT_AT) / 650f);
        float jump = Opening.bounce(u);
        float R = H * 0.085f;
        float baseY = H * 0.86f + hy;
        float cy = baseY + R * 2.4f - jump * R * 3.7f; // pula ate o corpo aparecer acima do morro
        float cx = W * 0.5f;
        long tc = t - CAT_AT;
        pose.eyes = (tc > 400 && tc < 1300) ? CatArt.EYE_HAPPY : ((t % 2300) < 130 ? CatArt.EYE_BLINK : CatArt.EYE_OPEN);
        pose.mouth = (tc > 250 && tc < 900) ? CatArt.MOUTH_OPEN : CatArt.MOUTH_SMILE;
        pose.mouthOpen = (tc > 250 && tc < 900) ? 0.8f : 0f;
        pose.tail = (float) Math.sin(t / 260.0) * 0.5f;
        pose.pawR = tc > 500 ? 0.5f + 0.5f * (float) Math.sin(t / 150.0) : 0f; // acena
        pose.lean = (float) Math.sin(t / 520.0) * 0.08f;
        pose.blush = true;
        pose.earL = (float) Math.sin(t / 330.0) * 0.08f;
        pose.earR = -pose.earL;
        cat.draw(c, cx, cy, R, pose);
    }

    private void drawFlowers(Canvas c, long t, float hy) {
        int[] cols = {0xFFF4C9D8, 0xFFFFFFFF, 0xFFF8E6A8, 0xFFC9B3EC, 0xFFF08A9C};
        for (int i = 0; i < 9; i++) {
            long at = 1300 + i * 110;
            float u = Opening.bounce(Opening.span(t, at, at + 500));
            if (u <= 0) continue;
            float x = W * (0.05f + i * 0.112f) + (i % 2) * H * 0.03f;
            if (Math.abs(x - W * 0.5f) < H * 0.16f) continue; // lugar da gatinha
            float y = H * (0.905f + (i % 3) * 0.025f) + hy;
            float k = H * 0.022f * u;
            s.setColor(0xFF5E9F58);
            s.setStrokeWidth(H * 0.006f);
            c.drawLine(x, y, x, y + H * 0.05f, s);
            p.setColor(cols[i % cols.length]);
            double sw = Math.sin(t / 400.0 + i) * 0.2;
            for (int j = 0; j < 5; j++) {
                double a = sw + j * Math.PI * 2 / 5;
                c.drawCircle(x + (float) Math.cos(a) * k, y + (float) Math.sin(a) * k, k * 0.75f, p);
            }
            p.setColor(0xFFF2B33D);
            c.drawCircle(x, y, k * 0.6f, p);
        }
    }

    private float letterX(int i) {
        float size = H * 0.26f;
        float step = size * 0.68f;
        float total = step * WORD.length();
        return W * 0.42f - total / 2f + step / 2f + i * step;
    }

    private void drawWord(Canvas c, long t) {
        float size = H * 0.26f;
        txt.setTextSize(size);
        float restY = H * 0.47f;
        for (int i = 0; i < WORD.length(); i++) {
            long at = LETTER0 + i * LETTER_STEP;
            if (t < at) continue;
            float u = Opening.bounce(Opening.span(t, at, at + LETTER_FALL));
            float y = -size * 0.4f + (restY + size * 0.4f) * u;
            // depois de pousar, cada letra "danca" de leve, em onda
            float wave = t > at + LETTER_FALL ? (float) Math.sin((t - at) / 300.0 - i * 0.7) * H * 0.012f : 0f;
            float x = letterX(i);
            String ch = String.valueOf(WORD.charAt(i));
            float rot = (1f - u) * (i % 2 == 0 ? -25f : 25f) + (float) Math.sin(t / 420.0 + i) * 3f;
            c.save();
            c.rotate(rot, x, y + wave - size * 0.35f);
            // sombra
            txt.setStyle(Paint.Style.FILL);
            txt.setColor(0x33000000);
            c.drawText(ch, x + size * 0.03f, y + wave + size * 0.04f, txt);
            // contorno branco
            txt.setStyle(Paint.Style.STROKE);
            txt.setStrokeWidth(size * 0.09f);
            txt.setStrokeJoin(Paint.Join.ROUND);
            txt.setColor(0xFFFFFFFF);
            c.drawText(ch, x, y + wave, txt);
            txt.setStyle(Paint.Style.FILL);
            txt.setColor(LETTER_COLORS[i % LETTER_COLORS.length]);
            c.drawText(ch, x, y + wave, txt);
            c.restore();
        }
        // "OS" pequeno, depois da palavra
        float uo = Opening.bounce(Opening.span(t, LETTER0 + WORD.length() * LETTER_STEP + 200, LETTER0 + WORD.length() * LETTER_STEP + 700));
        if (uo > 0) {
            float k = H * 0.075f;
            float x = letterX(WORD.length() - 1) + size * 0.68f + k * 0.2f;
            float y = restY - size * 0.36f;
            p.setColor(0xFFE8833A);
            float rr = k * 0.95f * uo;
            c.drawCircle(x, y, rr, p);
            p.setColor(0xFFFFFFFF);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(k * 0.12f);
            c.drawCircle(x, y, rr, p);
            p.setStyle(Paint.Style.FILL);
            if (uo > 0.6f) {
                txt.setTextSize(k * 0.9f);
                txt.setColor(0xFFFFFFFF);
                c.drawText("OS", x, y + k * 0.32f, txt);
            }
        }
    }

    private void drawHearts(Canvas c, long t) {
        for (int i = 0; i < 3; i++) {
            long at = PARTY_AT + 200 + i * 180;
            float u = Opening.bounce(Opening.span(t, at, at + 500));
            if (u <= 0) continue;
            float x = W * 0.42f + (i - 1) * H * 0.12f;
            float y = H * 0.57f + (float) Math.sin(t / 300.0 + i) * H * 0.008f;
            float k = H * 0.032f * u;
            p.setColor(i == 1 ? 0xFFF08A9C : 0xFFF4A7B9);
            heart(c, x, y, k);
        }
    }

    private void heart(Canvas c, float x, float y, float k) {
        c.drawCircle(x - k * 0.5f, y - k * 0.25f, k * 0.58f, p);
        c.drawCircle(x + k * 0.5f, y - k * 0.25f, k * 0.58f, p);
        tmp.reset();
        tmp.moveTo(x - k * 1.05f, y - k * 0.05f);
        tmp.lineTo(x + k * 1.05f, y - k * 0.05f);
        tmp.lineTo(x, y + k * 1.05f);
        tmp.close();
        c.drawPath(tmp, p);
    }

    private void drawBits(Canvas c, float dt) {
        for (int i = bits.size() - 1; i >= 0; i--) {
            float[] b = bits.get(i);
            b[4] += dt;
            if (b[4] >= b[5]) { bits.remove(i); continue; }
            b[0] += b[2] * dt;
            b[1] += b[3] * dt;
            if (b[8] == 0) { b[2] *= 0.99f; b[9] += 220f * dt; } else { b[3] += H * 0.5f * dt; b[2] *= 0.97f; }
            float fade = 1f - b[4] / b[5];
            int alpha = (int) (255 * Math.min(1f, fade * 1.6f));
            p.setColor((alpha << 24) | ((int) b[7] & 0xFFFFFF));
            if (b[8] == 0) {
                c.save();
                c.rotate(b[9], b[0], b[1]);
                c.drawRect(b[0] - b[6], b[1] - b[6] * 0.45f, b[0] + b[6], b[1] + b[6] * 0.45f, p);
                c.restore();
            } else {
                Icons.star(c, b[0], b[1], b[6] * 1.3f, p.getColor());
            }
        }
    }
}
