package br.aninhaos.app.media;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.ThumbnailUtils;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.LruCache;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import br.aninhaos.app.core.AppLog;

/**
 * Miniaturas de fotos e videos.
 * - Memoria: LruCache dimensionado por getMemoryClass()/8.
 * - Disco: cache/thumbs/<md5(caminho+data)>.jpg (gerar miniatura de video e caro no PXA988).
 * - Uma unica thread de decodificacao (nao disputa CPU com a UI).
 * - O pedido mais recente para um alvo vence (evita imagem trocada ao rolar a grade).
 */
public final class ThumbnailLoader {
    public interface Target {
        /** Identificador do pedido atual do alvo; o resultado so e aplicado se ainda bater. */
        Object currentKey();
        void onThumbnail(Object key, Bitmap b);
    }

    private static ThumbnailLoader instance;

    private final LruCache<String, Bitmap> mem;
    private final ExecutorService exec = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final File diskDir;
    private final int size;

    public static synchronized ThumbnailLoader get(Context c) {
        if (instance == null) instance = new ThumbnailLoader(c.getApplicationContext());
        return instance;
    }

    private ThumbnailLoader(Context c) {
        ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        int mb = am != null ? am.getMemoryClass() : 32;
        mem = new LruCache<String, Bitmap>(Math.max(2, mb / 8) * 1024 * 1024) {
            @Override
            protected int sizeOf(String k, Bitmap b) { return b.getRowBytes() * b.getHeight(); }
        };
        diskDir = new File(c.getCacheDir(), "thumbs");
        if (!diskDir.exists()) diskDir.mkdirs();
        size = Math.round(220 * c.getResources().getDisplayMetrics().density);
    }

    public void load(final MediaScanner.Item item, final Target target) {
        final String key = key(item.file);
        Bitmap cached = mem.get(key);
        if (cached != null) {
            target.onThumbnail(key, cached);
            return;
        }
        exec.execute(new Runnable() {
            @Override
            public void run() {
                if (!key.equals(target.currentKey())) return; // alvo ja foi reciclado
                Bitmap b = fromDisk(key);
                if (b == null) {
                    b = generate(item);
                    if (b != null) toDisk(key, b);
                }
                if (b == null) return;
                mem.put(key, b);
                final Bitmap fb = b;
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        if (key.equals(target.currentKey())) target.onThumbnail(key, fb);
                    }
                });
            }
        });
    }

    public static String key(File f) {
        return md5(f.getAbsolutePath() + "|" + f.lastModified() + "|" + f.length());
    }

    private Bitmap generate(MediaScanner.Item item) {
        try {
            if (item.type == MediaScanner.Type.VIDEO) {
                Bitmap v = ThumbnailUtils.createVideoThumbnail(item.file.getAbsolutePath(), MediaStore.Images.Thumbnails.MINI_KIND);
                return v == null ? null : scale(v);
            }
            return decodeSampled(item.file, size, size);
        } catch (Throwable t) { // OOM ou arquivo corrompido: nunca derruba a galeria
            AppLog.w("miniatura falhou", t);
            return null;
        }
    }

    private Bitmap scale(Bitmap b) {
        float s = Math.min(1f, (float) size / Math.max(b.getWidth(), b.getHeight()));
        if (s >= 1f) return b;
        Bitmap out = Bitmap.createScaledBitmap(b, Math.round(b.getWidth() * s), Math.round(b.getHeight() * s), true);
        if (out != b) b.recycle();
        return out;
    }

    /** Decodifica com inSampleSize (nunca carrega a foto inteira na memoria). */
    public static Bitmap decodeSampled(File f, int reqW, int reqH) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        if (o.outWidth <= 0 || o.outHeight <= 0) return null;
        int sample = 1;
        while (o.outWidth / (sample * 2) >= reqW && o.outHeight / (sample * 2) >= reqH) sample *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = sample;
        o.inPreferredConfig = Bitmap.Config.RGB_565; // metade da memoria; suficiente para fotos
        o.inPurgeable = true;
        o.inInputShareable = true;
        return BitmapFactory.decodeFile(f.getAbsolutePath(), o);
    }

    private Bitmap fromDisk(String key) {
        File f = new File(diskDir, key + ".jpg");
        if (!f.exists()) return null;
        return BitmapFactory.decodeFile(f.getAbsolutePath());
    }

    private void toDisk(String key, Bitmap b) {
        File tmp = new File(diskDir, key + ".tmp");
        OutputStream os = null;
        try {
            os = new FileOutputStream(tmp);
            b.compress(Bitmap.CompressFormat.JPEG, 80, os);
            os.close();
            os = null;
            if (!tmp.renameTo(new File(diskDir, key + ".jpg"))) tmp.delete();
        } catch (Exception e) {
            AppLog.w("cache de miniatura", e);
            tmp.delete();
        } finally {
            if (os != null) try { os.close(); } catch (Exception ignored) { }
        }
    }

    private static String md5(String s) {
        try {
            MessageDigest d = MessageDigest.getInstance("MD5");
            byte[] h = d.digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte x : h) sb.append(String.format("%02x", x & 0xff));
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(s.hashCode());
        }
    }
}
