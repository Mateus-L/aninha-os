package br.aninhaos.app.games;

import android.content.Context;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import br.aninhaos.app.R;
import br.aninhaos.app.core.Prefs;

/**
 * Som de "rabisco" do Pintar: um loop curto de lapis no papel (gravacao real CC0) que so soa enquanto
 * o dedo se mexe. O volume e a velocidade do som acompanham a rapidez do traco (parado = silencio).
 * Um tique de 40 ms suaviza (sobe rapido, desce em ~150 ms) para nao "picotar".
 */
final class ScribbleSound {
    static final float MAX_VOL = 0.75f;
    private final int raw;
    private final float maxVol;
    private static final long TICK_MS = 40;

    private final Context ctx;
    private final Handler h = new Handler(Looper.getMainLooper());
    private SoundPool pool;
    private int id, stream;
    private boolean loaded;
    private float dist;          // pixels percorridos desde o ultimo tique
    private float level;         // 0..1 suavizado
    private int fingers;
    private float viewH = 600;
    private long lastTick;
    // janela de ~120 ms (3 tiques) para a velocidade: toque real chega a ~60 Hz, mas com folga nao picota
    private final float[] win = new float[3], winT = new float[3];
    private int wi;

    ScribbleSound(Context c) { this(c, R.raw.pintar_rabisco, MAX_VOL); }

    /** Mesmo comportamento com outro loop (ex.: ziper das Ferramentas). */
    ScribbleSound(Context c, int rawLoop, float maxVolume) {
        ctx = c.getApplicationContext();
        raw = rawLoop;
        maxVol = maxVolume;
    }

    @SuppressWarnings("deprecation") // SoundPool.Builder so existe na API 21
    void open() {
        if (pool != null) return;
        pool = new SoundPool(1, AudioManager.STREAM_MUSIC, 0);
        pool.setOnLoadCompleteListener(new SoundPool.OnLoadCompleteListener() {
            @Override
            public void onLoadComplete(SoundPool sp, int sid, int status) { loaded = status == 0; }
        });
        id = br.aninhaos.app.core.SoundLog.load(pool, ctx, raw);
    }

    void close() {
        h.removeCallbacks(tick);
        running = false;
        if (pool != null) pool.release();
        pool = null;
        loaded = false;
        stream = 0;
        level = 0;
        fingers = 0;
    }

    void setHeight(float hPx) { if (hPx > 0) viewH = hPx; }

    /** Dedo encostou / saiu (contagem de dedos na tela). */
    void fingers(int n) {
        fingers = n;
        if (n > 0) start();
    }

    /** Distancia que algum dedo andou (em pixels). */
    void moved(float px) { dist += px; }

    private void start() {
        if (running) return;
        running = true;
        lastTick = SystemClock.uptimeMillis();
        dist = 0;
        for (int i = 0; i < win.length; i++) { win[i] = 0; winT[i] = TICK_MS / 1000f; }
        h.postDelayed(tick, TICK_MS);
    }

    private boolean running;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            long now = SystemClock.uptimeMillis();
            float dt = Math.max(0.01f, (now - lastTick) / 1000f);
            lastTick = now;
            win[wi] = dist;
            winT[wi] = dt;
            wi = (wi + 1) % win.length;
            dist = 0;
            float sd = 0, st = 0;
            for (int i = 0; i < win.length; i++) { sd += win[i]; st += winT[i]; }
            float speed = st > 0 ? sd / st : 0; // px/s
            float target = fingers > 0 ? ScribbleMath.target(speed, viewH) : 0f;
            level = ScribbleMath.smooth(level, target, dt);
            apply();
            if (fingers == 0 && level <= 0.01f) {
                stop();
                running = false;
                return;
            }
            h.postDelayed(this, TICK_MS);
        }
    };

    private void apply() {
        if (pool == null || !loaded || !Prefs.soundsOn(ctx)) return;
        float v = level * maxVol;
        if (v > 0.01f) {
            if (stream == 0) stream = br.aninhaos.app.core.SoundLog.play(pool, id, v, v, 1, -1, ScribbleMath.rate(level));
            else {
                pool.setVolume(stream, v, v);
                pool.setRate(stream, ScribbleMath.rate(level));
            }
        } else if (stream != 0) {
            pool.setVolume(stream, 0, 0);
        }
    }

    private void stop() {
        if (pool != null && stream != 0) br.aninhaos.app.core.SoundLog.stop(pool, stream);
        stream = 0;
        level = 0;
    }
}
