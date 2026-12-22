package br.aninhaos.app.media;

import android.content.Context;
import android.os.Environment;
import android.os.StatFs;

import java.io.File;
import java.io.IOException;
import java.util.List;

import br.aninhaos.app.core.AppLog;

/** Onde ficam as fotos do app e onde procurar a pasta Aninha. */
public final class MediaStorage {
    private MediaStorage() {}

    /**
     * Fotos da camera do app: armazenamento privado (ADR-005) com .nomedia, para nao aparecerem
     * em outros apps/galerias. Desinstalar o app apaga as fotos (aviso na area dos responsaveis).
     */
    public static File photosDir(Context c) {
        File d = c.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (d == null) d = new File(c.getFilesDir(), "Pictures"); // armazenamento indisponivel: interno
        if (!d.exists() && !d.mkdirs()) AppLog.w("nao criou pasta de fotos");
        File nomedia = new File(d, ".nomedia");
        if (!nomedia.exists()) {
            try { nomedia.createNewFile(); } catch (IOException e) { AppLog.w("sem .nomedia", e); }
        }
        return d;
    }

    /** Raizes onde a pasta "Aninha" e procurada: cartao SD primeiro, depois a memoria interna. */
    public static List<File> roots() {
        List<File> r = MediaScanner.defaultRoots();
        File internal = Environment.getExternalStorageDirectory();
        if (internal != null) r.add(internal);
        return r;
    }

    public static File findAninhaFolder() {
        return MediaScanner.findRoot(roots());
    }

    /** true se a pasta encontrada esta num cartao removivel (e nao na memoria interna). */
    public static boolean isOnSdCard(File aninha) {
        if (aninha == null) return false;
        File internal = Environment.getExternalStorageDirectory();
        return internal == null || !aninha.getAbsolutePath().startsWith(internal.getAbsolutePath());
    }

    /** Bytes livres (API 17: getAvailableBytes() so existe na 18). */
    @SuppressWarnings("deprecation")
    public static long freeBytes(File dir) {
        try {
            StatFs s = new StatFs(dir.getAbsolutePath());
            return (long) s.getAvailableBlocks() * (long) s.getBlockSize();
        } catch (RuntimeException e) {
            return -1;
        }
    }

    @SuppressWarnings("deprecation")
    public static long totalBytes(File dir) {
        try {
            StatFs s = new StatFs(dir.getAbsolutePath());
            return (long) s.getBlockCount() * (long) s.getBlockSize();
        } catch (RuntimeException e) {
            return -1;
        }
    }

    public static String human(long bytes) {
        if (bytes < 0) return "?";
        double gb = bytes / (1024.0 * 1024 * 1024);
        if (gb >= 1) return String.format(java.util.Locale.US, "%.1f GB", gb).replace('.', ',');
        return (bytes / (1024 * 1024)) + " MB";
    }
}
