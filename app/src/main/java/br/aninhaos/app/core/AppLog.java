package br.aninhaos.app.core;

import android.util.Log;

/** Log tecnico. Regra: nunca registrar PIN, nomes de arquivo de fotos ou dados da crianca. */
public final class AppLog {
    private static final String TAG = "AninhaOS";

    private AppLog() {}

    public static void i(String msg) { Log.i(TAG, msg); }

    public static void w(String msg) { Log.w(TAG, msg); }

    public static void w(String msg, Throwable t) { Log.w(TAG, msg + ": " + t.getClass().getSimpleName() + " " + t.getMessage()); }

    public static void e(String msg, Throwable t) { Log.e(TAG, msg, t); }
}
