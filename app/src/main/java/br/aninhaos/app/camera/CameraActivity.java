package br.aninhaos.app.camera;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.hardware.Camera;
import android.os.Bundle;
import android.view.Gravity;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import br.aninhaos.app.core.AppLog;
import br.aninhaos.app.core.Icons;
import br.aninhaos.app.core.KidActivity;
import br.aninhaos.app.core.Theme;
import br.aninhaos.app.core.Widgets;
import br.aninhaos.app.media.MediaStorage;

/**
 * Camera propria (ADR-003): Camera API 1 + SurfaceView, botao de disparo enorme.
 * Nao usa Intent da camera do sistema (de la a crianca sairia para galeria/compartilhamento).
 * - So camera traseira (o SM-T111M nao tem frontal). Ate ~2 MP, JPEG qualidade 85.
 * - Gravacao atomica: .tmp -> renomeia so quando completo.
 * - Libera a camera em onPause (senao ela fica presa para o sistema).
 * - Menos de 200 MB livres: bloqueia com mensagem amigavel.
 */
public class CameraActivity extends KidActivity implements SurfaceHolder.Callback {
    private static final long MIN_FREE_BYTES = 200L * 1024 * 1024;
    private static final int MAX_PIXELS = 2_100_000;

    private Camera camera;
    private SurfaceHolder holder;
    private boolean surfaceReady, busy;
    private Widgets.RoundButton shutter;
    private View flash;
    private ImageView lastThumb;
    private TextView message;
    private int rotation;

    @Override
    protected boolean wantsMusic() { return false; }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);

        SurfaceView sv = new SurfaceView(this);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        holder = sv.getHolder();
        holder.addCallback(this);
        holder.setType(SurfaceHolder.SURFACE_TYPE_PUSH_BUFFERS); // necessario em aparelhos antigos

        flash = new View(this);
        flash.setBackgroundColor(0xFFFFFFFF);
        flash.setAlpha(0f);
        root.addView(flash, new FrameLayout.LayoutParams(-1, -1));

        int m = Theme.dp(this, 16);
        Widgets.RoundButton home = new Widgets.RoundButton(this, Theme.BLUE, Theme.BLUE_DARK, Icons.Kind.HOME);
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(Theme.dp(this, 64), Theme.dp(this, 64), Gravity.TOP | Gravity.START);
        hp.setMargins(m, m, m, m);
        root.addView(home, hp);
        home.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { finish(); }
        });

        shutter = new Widgets.RoundButton(this, Theme.ORANGE, Theme.ORANGE_DARK, Icons.Kind.CAMERA);
        int s = Theme.dp(this, 120);
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(s, s, Gravity.CENTER_VERTICAL | Gravity.END);
        sp.rightMargin = Theme.dp(this, 28);
        root.addView(shutter, sp);
        shutter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { takePicture(); }
        });

        lastThumb = new ImageView(this);
        lastThumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        lastThumb.setBackgroundColor(Theme.WHITE);
        int ts = Theme.dp(this, 96);
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(ts, ts, Gravity.BOTTOM | Gravity.START);
        tp.setMargins(m, m, m, m);
        int bpad = Theme.dp(this, 4);
        lastThumb.setPadding(bpad, bpad, bpad, bpad);
        lastThumb.setVisibility(View.GONE);
        root.addView(lastThumb, tp);

        message = new TextView(this);
        message.setTextColor(Theme.WHITE);
        message.setTextSize(24);
        message.setTypeface(Theme.BOLD);
        message.setGravity(Gravity.CENTER);
        message.setBackgroundColor(0xCC222228);
        message.setVisibility(View.GONE);
        root.addView(message, new FrameLayout.LayoutParams(-1, -1));

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        File dir = MediaStorage.photosDir(this);
        if (MediaStorage.freeBytes(dir) >= 0 && MediaStorage.freeBytes(dir) < MIN_FREE_BYTES) {
            showMessage(br.aninhaos.app.core.L.t("A memória está cheia.\nChame um adulto.", "Storage is full.\nCall a grown-up."));
            return;
        }
        openCamera();
        if (camera != null && surfaceReady) startPreview();
    }

    @Override
    protected void onPause() {
        releaseCamera();
        super.onPause();
    }

    private void openCamera() {
        if (camera != null) return;
        try {
            int id = backCameraId();
            if (id < 0) { showMessage(br.aninhaos.app.core.L.t("Este tablet não tem câmera disponível.", "This tablet has no camera available.")); return; }
            camera = Camera.open(id);
            configure(id);
            message.setVisibility(View.GONE);
            shutter.setEnabled(true);
        } catch (RuntimeException e) {
            AppLog.w("camera ocupada/indisponivel", e);
            camera = null;
            showMessage(br.aninhaos.app.core.L.t("A câmera está ocupada.\nTente de novo daqui a pouco.", "The camera is busy.\nTry again in a moment."));
        }
    }

    private static int backCameraId() {
        Camera.CameraInfo info = new Camera.CameraInfo();
        int n = Camera.getNumberOfCameras();
        for (int i = 0; i < n; i++) {
            Camera.getCameraInfo(i, info);
            if (info.facing == Camera.CameraInfo.CAMERA_FACING_BACK) return i;
        }
        return n > 0 ? 0 : -1;
    }

    private void configure(int id) {
        Camera.CameraInfo info = new Camera.CameraInfo();
        Camera.getCameraInfo(id, info);
        int degrees;
        switch (getWindowManager().getDefaultDisplay().getRotation()) {
            case Surface.ROTATION_90: degrees = 90; break;
            case Surface.ROTATION_180: degrees = 180; break;
            case Surface.ROTATION_270: degrees = 270; break;
            default: degrees = 0;
        }
        rotation = info.facing == Camera.CameraInfo.CAMERA_FACING_FRONT
                ? (360 - (info.orientation + degrees) % 360) % 360
                : (info.orientation - degrees + 360) % 360;
        camera.setDisplayOrientation(rotation);

        Camera.Parameters p = camera.getParameters();
        Camera.Size pic = bestPictureSize(p.getSupportedPictureSizes());
        if (pic != null) p.setPictureSize(pic.width, pic.height);
        Camera.Size prev = bestPreviewSize(p.getSupportedPreviewSizes(), pic);
        if (prev != null) p.setPreviewSize(prev.width, prev.height);
        p.setJpegQuality(85);
        p.setRotation(info.facing == Camera.CameraInfo.CAMERA_FACING_FRONT ? (info.orientation + degrees) % 360 : rotation);
        List<String> focus = p.getSupportedFocusModes();
        if (focus != null && focus.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE)) {
            p.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
        }
        try {
            camera.setParameters(p);
        } catch (RuntimeException e) {
            AppLog.w("parametros da camera recusados; usando padrao", e);
        }
    }

    private static Camera.Size bestPictureSize(List<Camera.Size> sizes) {
        if (sizes == null) return null;
        Camera.Size best = null;
        for (Camera.Size s : sizes) {
            long px = (long) s.width * s.height;
            if (px > MAX_PIXELS) continue;
            if (best == null || px > (long) best.width * best.height) best = s;
        }
        return best != null ? best : sizes.get(0);
    }

    private Camera.Size bestPreviewSize(List<Camera.Size> sizes, Camera.Size pic) {
        if (sizes == null || sizes.isEmpty()) return null;
        double target = pic != null ? (double) pic.width / pic.height : 4.0 / 3.0;
        int maxW = getResources().getDisplayMetrics().widthPixels;
        Camera.Size best = null;
        double bestScore = Double.MAX_VALUE;
        for (Camera.Size s : sizes) {
            if (s.width > Math.max(maxW, 1280)) continue;
            double score = Math.abs((double) s.width / s.height - target) * 1000 + Math.abs(maxW - s.width) / 10.0;
            if (score < bestScore) { bestScore = score; best = s; }
        }
        return best != null ? best : sizes.get(0);
    }

    private void startPreview() {
        try {
            camera.setPreviewDisplay(holder);
            camera.startPreview();
            busy = false;
        } catch (Exception e) {
            AppLog.w("preview falhou", e);
            showMessage(br.aninhaos.app.core.L.t("Não consegui ligar a câmera.", "Could not start the camera."));
        }
    }

    private void takePicture() {
        if (camera == null || busy) return;
        busy = true;
        try {
            camera.takePicture(new Camera.ShutterCallback() {
                @Override
                public void onShutter() { blink(); } // callback nao-nulo = som de obturador do sistema
            }, null, new Camera.PictureCallback() {
                @Override
                public void onPictureTaken(final byte[] data, Camera cam) {
                    save(data);
                    try { cam.startPreview(); } catch (RuntimeException ignored) { }
                    busy = false;
                }
            });
        } catch (RuntimeException e) {
            AppLog.w("takePicture falhou", e);
            busy = false;
        }
    }

    private void blink() {
        flash.setAlpha(0.9f);
        flash.animate().alpha(0f).setDuration(350).start();
    }

    private void save(final byte[] jpeg) {
        final File dir = MediaStorage.photosDir(this);
        new Thread(new Runnable() {
            @Override
            public void run() {
                String name = "IMG_" + new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(new Date());
                File tmp = new File(dir, name + ".tmp");
                File dst = new File(dir, name + ".jpg");
                FileOutputStream os = null;
                boolean ok = false;
                try {
                    os = new FileOutputStream(tmp);
                    os.write(jpeg);
                    os.getFD().sync(); // garante no disco antes de renomear (bateria pode acabar)
                    os.close();
                    os = null;
                    ok = tmp.renameTo(dst);
                } catch (Exception e) {
                    AppLog.w("falha ao salvar foto", e);
                } finally {
                    if (os != null) try { os.close(); } catch (Exception ignored) { }
                    if (!ok) tmp.delete();
                }
                final Bitmap thumb = ok ? decodeThumb(jpeg) : null;
                final boolean saved = ok;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (saved && thumb != null) {
                            lastThumb.setImageBitmap(thumb);
                            lastThumb.setVisibility(View.VISIBLE);
                            lastThumb.setScaleX(1.4f);
                            lastThumb.setScaleY(1.4f);
                            lastThumb.animate().scaleX(1f).scaleY(1f).setDuration(250).start();
                        }
                    }
                });
            }
        }, "photo-save").start();
    }

    private static Bitmap decodeThumb(byte[] jpeg) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = 8;
        try {
            return BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length, o);
        } catch (OutOfMemoryError e) {
            return null;
        }
    }

    private void showMessage(String s) {
        message.setText(s);
        message.setVisibility(View.VISIBLE);
        shutter.setEnabled(false);
    }

    private void releaseCamera() {
        if (camera != null) {
            try { camera.stopPreview(); } catch (RuntimeException ignored) { }
            camera.release();
            camera = null;
        }
    }

    @Override
    public void surfaceCreated(SurfaceHolder h) {
        surfaceReady = true;
        if (camera != null) startPreview();
    }

    @Override
    public void surfaceChanged(SurfaceHolder h, int format, int w, int hgt) {
        if (camera == null) return;
        try { camera.stopPreview(); } catch (RuntimeException ignored) { }
        startPreview();
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder h) {
        surfaceReady = false;
    }
}
