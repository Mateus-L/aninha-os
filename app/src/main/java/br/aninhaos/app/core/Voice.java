package br.aninhaos.app.core;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioManager;
import android.media.MediaPlayer;

import java.io.File;

/**
 * Falas pre-gravadas: avisos do tempo de uso (res/raw/voz_*) e, desde a v0.8.0, o jogo Letras
 * (letra_*, palavra_*, silaba_*, nome_*, fala_*). Xilofone e bolhas continuam sem voz.
 * A familia pode gravar a propria voz: Android/data/br.aninhaos.app/files/sons/voz_10min.ogg (etc.)
 * tem prioridade sobre o embutido.
 * - Uma fala por vez (a nova interrompe a anterior).
 * - Abaixa a musica de fundo enquanto fala.
 * - Respeita o teto de volume e o liga/desliga "Voz" da area dos responsaveis.
 */
public final class Voice {
    private static Voice instance;
    private final Context ctx;
    private MediaPlayer player;

    public static synchronized Voice get(Context c) {
        if (instance == null) instance = new Voice(c.getApplicationContext());
        return instance;
    }

    private Voice(Context c) { ctx = c; }

    /** Arquivo de substituicao gravado pela familia (ou null). */
    public static File override(Context c, String name) {
        File dir = c.getExternalFilesDir("sons");
        if (dir == null) return null;
        File f = new File(dir, name + ".ogg");
        return f.isFile() && f.length() > 0 ? f : null;
    }

    /** Toca res/raw/&lt;name&gt; (ex.: "voz_10min"), ou a gravacao da familia. Ignora se desligado ou ausente. */
    public void say(String name) { say(name, null); }

    private Runnable after;
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());

    public boolean speaking() { return player != null; }

    /**
     * Fala e, ao terminar (ou se nao der para falar), roda `onDone` na thread principal.
     * Uma fala nova interrompe a anterior SEM rodar o onDone dela (a sequencia antiga e cancelada).
     */
    public void say(String name, final Runnable onDone) {
        after = null;
        if (!Prefs.voiceOn(ctx)) { done(onDone); return; }
        if (L.en()) name = name + "_en"; // v0.9.0: em ingles as falas tem o sufixo _en (sem cair no portugues)
        int res = ctx.getResources().getIdentifier(name, "raw", ctx.getPackageName());
        File custom = override(ctx, name);
        if (res == 0 && custom == null) { AppLog.w("fala ausente: " + name); done(onDone); return; }
        stop();
        Prefs.enforceVolumeCap(ctx);
        MediaPlayer mp = new MediaPlayer();
        try {
            mp.setAudioStreamType(AudioManager.STREAM_MUSIC);
            if (custom != null) {
                mp.setDataSource(custom.getAbsolutePath());
            } else {
                AssetFileDescriptor fd = ctx.getResources().openRawResourceFd(res);
                try {
                    mp.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
                } finally {
                    fd.close();
                }
            }
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer m) { Runnable a = after; after = null; stop(); if (a != null) a.run(); }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override
                public boolean onError(MediaPlayer m, int what, int extra) { Runnable a = after; after = null; stop(); if (a != null) a.run(); return true; }
            });
            mp.prepare();
            Sound.get(ctx).duck(true);
            mp.start();
            player = mp;
            after = onDone;
        } catch (java.io.IOException | RuntimeException e) {
            AppLog.w("falar " + name, e);
            mp.release();
            Sound.get(ctx).duck(false);
            done(onDone);
        }
    }

    /** Sem som (voz desligada/ausente): a sequencia continua depois de um instante. */
    private void done(final Runnable r) {
        if (r != null) handler.postDelayed(r, 350);
    }

    public void stop() {
        after = null;
        if (player != null) {
            try { player.stop(); } catch (RuntimeException ignored) { }
            player.release();
            player = null;
        }
        Sound.get(ctx).duck(false);
    }
}
