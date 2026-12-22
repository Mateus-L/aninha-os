package br.aninhaos.app.lock;

import android.content.Context;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;

import java.io.File;

import br.aninhaos.app.R;
import br.aninhaos.app.core.AppLog;

/**
 * Musica da Hora de dormir: repete em loop enquanto a tela de dormir esta aberta e continua com a tela
 * apagada (wake lock parcial do proprio MediaPlayer), para a crianca pegar no sono ouvindo.
 *
 * Volume: cheio nos primeiros 5 min e depois baixa devagar ate silenciar aos 30 min (BedtimeRule.musicLevel),
 * com a tela acesa ou apagada; ai para e solta o wake lock. Se a tela de dormir for aberta de novo depois
 * disso (ela acordou), comeca outra vez do volume cheio. Sair da tela de dormir para a musica.
 *
 * Arquivo: Android/data/br.aninhaos.app/files/musica/dormir.ogg (gravado via adb, fora do APK/repo).
 * Sem ele, toca a caixinha de musica embutida.
 */
final class BedtimeMusic {
    static final float VOLUME = 0.5f;
    private static final long FADE_STEP_MS = 3000;

    private static MediaPlayer mp;
    private static final Handler H = new Handler(Looper.getMainLooper());
    private static long startedAt; // elapsedRealtime do inicio (conta tambem com a tela apagada)

    private BedtimeMusic() { }

    static File file(Context c) {
        File dir = c.getExternalFilesDir("musica");
        if (dir == null) return null;
        File f = new File(dir, "dormir.ogg");
        return f.isFile() && f.length() > 0 ? f : null;
    }

    private static MediaPlayer open(Context c) {
        MediaPlayer m = null;
        File f = file(c);
        if (f != null) {
            m = new MediaPlayer();
            try {
                m.setAudioStreamType(AudioManager.STREAM_MUSIC);
                m.setDataSource(f.getAbsolutePath());
                m.prepare();
            } catch (java.io.IOException | RuntimeException e) {
                AppLog.w("musica de dormir invalida, usando a embutida", e);
                m.release();
                m = null;
            }
        }
        if (m == null) m = MediaPlayer.create(c, R.raw.musica_fundo);
        if (m == null) return null;
        m.setLooping(true);
        // segura so a CPU (nao a tela) enquanto toca: a musica segue com a tela apagada
        m.setWakeMode(c, PowerManager.PARTIAL_WAKE_LOCK);
        return m;
    }

    /** Tela de dormir visivel: toca. Se ja estava tocando (tela acendeu de novo), continua o mesmo abaixar. */
    static void play(Context ctx) {
        try {
            if (mp == null) {
                mp = open(ctx.getApplicationContext());
                if (mp == null) return;
                startedAt = SystemClock.elapsedRealtime();
            }
            apply();
            if (!mp.isPlaying()) mp.start();
            H.removeCallbacks(fadeStep);
            H.postDelayed(fadeStep, FADE_STEP_MS);
        } catch (RuntimeException e) {
            AppLog.w("musica de dormir", e);
            release();
        }
    }

    /** Volume pelo tempo tocando; aos 30 min para de vez. */
    private static void apply() {
        if (mp == null) return;
        float k = BedtimeRule.musicLevel(SystemClock.elapsedRealtime() - startedAt);
        if (k <= 0f) { release(); return; }
        try { mp.setVolume(VOLUME * k, VOLUME * k); } catch (RuntimeException ignored) { }
    }

    private static final Runnable fadeStep = new Runnable() {
        @Override
        public void run() {
            apply();
            if (mp != null) H.postDelayed(this, FADE_STEP_MS);
        }
    };

    /** Tela apagou com a Hora de dormir aberta: a musica segue (o abaixar continua no mesmo ritmo). */
    static void screenOff() { /* nada a fazer: o fadeStep continua rodando com o wake lock do player */ }

    /** QA pelo adb: finge que a musica ja toca ha N minutos (para conferir o abaixar sem esperar). */
    static void qaElapsedMinutes(int min) {
        if (mp == null) return;
        startedAt = SystemClock.elapsedRealtime() - min * 60_000L;
        apply();
    }

    /** Saiu da tela de dormir (outra tela, PIN, Voltar): para e zera (voltando, comeca do volume cheio). */
    static void pause() { release(); }

    static void release() {
        H.removeCallbacks(fadeStep);
        if (mp != null) {
            try { mp.stop(); } catch (RuntimeException ignored) { }
            mp.release();
            mp = null;
        }
    }
}
