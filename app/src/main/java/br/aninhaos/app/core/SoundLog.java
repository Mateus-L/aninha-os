package br.aninhaos.app.core;

import android.content.Context;
import android.media.SoundPool;


/** Ponto unico de acesso ao SoundPool dos jogos (load/play/stop/autoPause). */
public final class SoundLog {

    private SoundLog() {}

    public static int load(SoundPool pool, Context c, int res) {
        int id = pool.load(c, res, 1);
        return id;
    }

    public static int play(SoundPool pool, int id, float l, float r, int pri, int loop, float rate) {
        int s = pool.play(id, l, r, pri, loop, rate);
        return s;
    }

    public static void stop(SoundPool pool, int stream) {
        pool.stop(stream);
    }

    public static void autoPause(SoundPool pool) {
        pool.autoPause();
    }
}
