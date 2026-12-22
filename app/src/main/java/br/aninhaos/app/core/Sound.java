package br.aninhaos.app.core;

import android.content.Context;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Handler;
import android.os.Looper;

import br.aninhaos.app.R;

/**
 * Trilha de fundo + efeitos curtos.
 * - Trilha: MediaPlayer em loop, volume baixo, so nas telas infantis que pedem (KidActivity.wantsMusic).
 *   Pausa com atraso de 400 ms ao sair de uma tela: trocar entre telas do Aninha nao corta a musica;
 *   abrir um jogo instalado, video ou camera pausa.
 * - Efeitos: SoundPool (baixa latencia, pouca memoria).
 * - Responsaveis ligam/desligam em Prefs.musicOn / Prefs.soundsOn.
 */
public final class Sound {
    public static final int TAP = 0, POP = 1, WIN = 2, FLIP = 3;
    private static final float MUSIC_VOLUME = 0.30f, MUSIC_DUCKED = 0.07f;
    private static Sound instance;

    private final Context ctx;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private MediaPlayer music;
    private SoundPool pool;
    private final int[] fx = new int[4];
    private final int[] notes = new int[8];
    private int resumedScreens;
    private boolean ducked;
    /** Multiplicador da musica (hora de dormir: vai baixando ate silenciar). 1 = normal. */
    private float musicScale = 1f;

    private final Runnable pauseLater = new Runnable() {
        @Override
        public void run() {
            if (resumedScreens > 0) return;
            if (music != null && music.isPlaying()) music.pause();
            if (pool != null) br.aninhaos.app.core.SoundLog.autoPause(pool); // #11: saiu do Aninha (jogo instalado, video): efeitos param
        }
    };

    /**
     * #11: o Aninha pede o foco de audio ao aparecer. Jogos instalados que ficaram tocando em segundo plano
     * (ex.: Hair Salon 3) recebem "perda de foco" e, se seguem a regra do Android, param a musica.
     * Ao perder o foco (um jogo instalado abriu e pediu) so anota: a trilha ja pausou com a tela, e na volta
     * ao Aninha o foco e pedido de novo.
     */
    private final AudioManager.OnAudioFocusChangeListener focusListener = new AudioManager.OnAudioFocusChangeListener() {
        @Override
        public void onAudioFocusChange(int change) { if (change < 0) hasFocus = false; }
    };
    private boolean hasFocus;

    private void requestFocus() {
        if (hasFocus) return;
        try {
            AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
            hasFocus = am != null && am.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        } catch (RuntimeException e) {
            AppLog.w("foco de audio", e);
        }
    }

    public static synchronized Sound get(Context c) {
        if (instance == null) instance = new Sound(c.getApplicationContext());
        return instance;
    }

    private Sound(Context c) {
        ctx = c;
    }

    @SuppressWarnings("deprecation") // SoundPool.Builder so existe na API 21
    private void ensurePool() {
        if (pool != null) return;
        pool = new SoundPool(4, AudioManager.STREAM_MUSIC, 0);
        fx[TAP] = br.aninhaos.app.core.SoundLog.load(pool, ctx, R.raw.som_toque);
        fx[POP] = br.aninhaos.app.core.SoundLog.load(pool, ctx, R.raw.som_bolha);
        fx[WIN] = br.aninhaos.app.core.SoundLog.load(pool, ctx, R.raw.som_vitoria);
        fx[FLIP] = br.aninhaos.app.core.SoundLog.load(pool, ctx, R.raw.som_virar);
        int[] raw = {R.raw.nota_0, R.raw.nota_1, R.raw.nota_2, R.raw.nota_3, R.raw.nota_4, R.raw.nota_5, R.raw.nota_6, R.raw.nota_7};
        for (int i = 0; i < raw.length; i++) notes[i] = br.aninhaos.app.core.SoundLog.load(pool, ctx, raw[i]);
    }

    /** Chamado no onResume de toda tela infantil. */
    public void screenResumed(boolean wantsMusic) {
        resumedScreens++;
        handler.removeCallbacks(pauseLater);
        ensurePool();
        requestFocus();
        if (wantsMusic && Prefs.musicOn(ctx)) startMusic();
        else if (music != null && music.isPlaying()) music.pause();
    }

    /** Chamado no onPause de toda tela infantil. */
    public void screenPaused() {
        resumedScreens = Math.max(0, resumedScreens - 1);
        handler.removeCallbacks(pauseLater);
        handler.postDelayed(pauseLater, 400);
    }

    /**
     * Trilha escolhida pelos responsaveis: Android/data/br.aninhaos.app/files/musica/fundo.ogg
     * (gravada via adb, fica fora do APK e do repositorio). Sem ela, toca a caixinha de musica embutida.
     */
    static java.io.File customMusic(Context c) {
        java.io.File dir = c.getExternalFilesDir("musica");
        if (dir == null) return null;
        java.io.File f = new java.io.File(dir, "fundo.ogg");
        return f.isFile() && f.length() > 0 ? f : null;
    }

    private MediaPlayer openMusic() {
        java.io.File f = customMusic(ctx);
        if (f != null) {
            MediaPlayer mp = new MediaPlayer();
            try {
                mp.setAudioStreamType(AudioManager.STREAM_MUSIC);
                mp.setDataSource(f.getAbsolutePath());
                mp.prepare();
                return mp;
            } catch (java.io.IOException | RuntimeException e) {
                AppLog.w("trilha personalizada invalida, usando a embutida", e);
                mp.release();
            }
        }
        return MediaPlayer.create(ctx, R.raw.musica_fundo);
    }

    private void startMusic() {
        try {
            if (music == null) {
                music = openMusic();
                if (music == null) return;
                music.setLooping(true);
                float v = (ducked ? MUSIC_DUCKED : MUSIC_VOLUME) * musicScale;
                music.setVolume(v, v);
            }
            if (!music.isPlaying()) music.start();
        } catch (RuntimeException e) {
            AppLog.w("musica de fundo", e);
        }
    }

    /** Abaixa a musica enquanto a voz fala (Voice). */
    public void duck(boolean on) {
        ducked = on;
        if (music != null) {
            float v = (on ? MUSIC_DUCKED : MUSIC_VOLUME) * musicScale;
            try { music.setVolume(v, v); } catch (RuntimeException ignored) { }
        }
    }

    /** Volume relativo da musica (0..1). A hora de dormir baixa devagar; as outras telas voltam a 1. */
    public void setMusicScale(float scale) {
        musicScale = Math.max(0f, Math.min(1f, scale));
        if (music != null) {
            float v = (ducked ? MUSIC_DUCKED : MUSIC_VOLUME) * musicScale;
            try { music.setVolume(v, v); } catch (RuntimeException ignored) { }
        }
    }

    /** Desliga e libera (ex.: responsavel desligou a musica). */
    public void stopMusic() {
        if (music != null) {
            try { music.stop(); } catch (RuntimeException ignored) { }
            music.release();
            music = null;
        }
    }

    public void play(int which) {
        if (!Prefs.soundsOn(ctx)) return;
        ensurePool();
        br.aninhaos.app.core.SoundLog.play(pool, fx[which], 1f, 1f, 1, 0, 1f); // arquivos ja nivelados (-20 LUFS, scripts/audio_to_ogg.py)
    }

    /** Toca a nota i (0..7) do xilofone. */
    public void note(int i) {
        ensurePool();
        if (i >= 0 && i < notes.length) br.aninhaos.app.core.SoundLog.play(pool, notes[i], 1f, 1f, 1, 0, 1f);
    }
}
