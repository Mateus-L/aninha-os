package br.aninhaos.app.games;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import br.aninhaos.app.core.AppLog;
import br.aninhaos.app.core.Icons;
import br.aninhaos.app.core.KidActivity;
import br.aninhaos.app.core.Screens;
import br.aninhaos.app.core.Sound;
import br.aninhaos.app.core.Theme;
import br.aninhaos.app.core.Widgets;
import br.aninhaos.app.media.MediaStorage;

/**
 * Pintura com o dedo. 8 cores grandes, pincel fino/grosso, "folha nova" e "guardar" (vai para
 * "Minhas fotos"). Multitoque: cada dedo desenha a sua linha. Som de rabisco (ScribbleSound) enquanto o dedo
 * se mexe, mais alto quanto mais rapido o traco.
 * Memoria: um unico Bitmap RGB_565 do tamanho da area (~1 MB em 1024x600).
 */
public class PaintActivity extends KidActivity {
    private static final int[] COLORS = {0xFFE8833A, 0xFFF08A7E, 0xFFF4C9D8, 0xFFF8D25C, 0xFF7DBF90, 0xFF6FA9D8, 0xFFA88AD8, 0xFF41414A};
    private Canvasboard board;
    private ScribbleSound scribble; // criado no onCreate (o contexto ainda nao existe no construtor)
    private final View[] swatches = new View[COLORS.length];

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Screens.Frame f = Screens.kidFrame(this, Theme.GREEN, Theme.GREEN_DARK);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        f.content.addView(row, Screens.match());

        // paleta (coluna da esquerda)
        LinearLayout pal = new LinearLayout(this);
        pal.setOrientation(LinearLayout.VERTICAL);
        pal.setGravity(Gravity.CENTER_HORIZONTAL);
        int pw = Theme.dp(this, 78);
        row.addView(pal, new LinearLayout.LayoutParams(pw, ViewGroup.LayoutParams.MATCH_PARENT));
        for (int i = 0; i < COLORS.length; i++) {
            final int idx = i;
            View sw = new View(this) {
                final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                @Override
                protected void onDraw(Canvas c) {
                    float r = Math.min(getWidth(), getHeight()) / 2f * (isSelected() ? 0.95f : 0.72f);
                    if (isSelected()) { p.setColor(Theme.WHITE); c.drawCircle(getWidth() / 2f, getHeight() / 2f, r + 4, p); }
                    p.setColor(COLORS[idx]);
                    c.drawCircle(getWidth() / 2f, getHeight() / 2f, r, p);
                }
            };
            swatches[i] = sw;
            pal.addView(sw, new LinearLayout.LayoutParams(pw, 0, 1f));
            sw.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) { selectColor(idx); Sound.get(PaintActivity.this).play(Sound.TAP); }
            });
        }

        scribble = new ScribbleSound(this);
        board = new Canvasboard(this);
        board.scribble = scribble;
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        int m = Theme.dp(this, 8);
        bp.setMargins(m, 0, m, m);
        row.addView(board, bp);

        // ferramentas (coluna da direita): grosso, fino, folha nova, guardar
        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.VERTICAL);
        tools.setGravity(Gravity.CENTER);
        row.addView(tools, new LinearLayout.LayoutParams(pw, ViewGroup.LayoutParams.MATCH_PARENT));
        tool(tools, Icons.Kind.BIG, Theme.BLUE, Theme.BLUE_DARK, new Runnable() { public void run() { board.width = 0.035f; } });
        tool(tools, Icons.Kind.SMALL, Theme.BLUE, Theme.BLUE_DARK, new Runnable() { public void run() { board.width = 0.012f; } });
        tool(tools, Icons.Kind.CLOSE, Theme.RED_SOFT, 0xFFC96A60, new Runnable() { public void run() { board.clear(); } });
        tool(tools, Icons.Kind.SAVE, Theme.ORANGE, Theme.ORANGE_DARK, new Runnable() { public void run() { save(); } });

        setContentView(f.root);
        selectColor(5);
    }

    private void tool(LinearLayout parent, Icons.Kind k, int color, int dark, final Runnable action) {
        Widgets.RoundButton b = new Widgets.RoundButton(this, color, dark, k);
        int s = Theme.dp(this, 64);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(s, s);
        lp.setMargins(0, Theme.dp(this, 6), 0, Theme.dp(this, 6));
        parent.addView(b, lp);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { action.run(); }
        });
    }

    private void selectColor(int i) {
        for (int k = 0; k < swatches.length; k++) { swatches[k].setSelected(k == i); swatches[k].invalidate(); }
        board.color = COLORS[i];
    }

    private void save() {
        final Bitmap copy = board.snapshot();
        if (copy == null) return;
        final File dir = MediaStorage.photosDir(this);
        new Thread(new Runnable() {
            @Override
            public void run() {
                String name = "DESENHO_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
                File tmp = new File(dir, name + ".tmp"), dst = new File(dir, name + ".jpg");
                boolean ok = false;
                FileOutputStream os = null;
                try {
                    os = new FileOutputStream(tmp);
                    copy.compress(Bitmap.CompressFormat.JPEG, 90, os);
                    os.getFD().sync();
                    os.close();
                    os = null;
                    ok = tmp.renameTo(dst);
                } catch (Exception e) {
                    AppLog.w("salvar desenho", e);
                } finally {
                    if (os != null) try { os.close(); } catch (Exception ignored) { }
                    if (!ok) tmp.delete();
                    copy.recycle();
                }
                final boolean fok = ok;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() { if (fok) { Sound.get(PaintActivity.this).play(Sound.WIN); board.flash(); } }
                });
            }
        }, "save-drawing").start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        scribble.open();
    }

    @Override
    protected void onPause() {
        scribble.close();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        board.release();
        super.onDestroy();
    }

    static final class Canvasboard extends View {
        int color = 0xFF6FA9D8;
        float width = 0.035f; // fracao da altura
        private Bitmap bmp;
        private Canvas cv;
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG), blit = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Path[] paths = new Path[10];
        private final float[][] lastPt = new float[10][2];
        private final int[] pathColor = new int[10];
        private final float[] pathWidth = new float[10];
        private float flashAlpha;
        ScribbleSound scribble;

        Canvasboard(Context c) {
            super(c);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            if (w <= 0 || h <= 0) return;
            if (scribble != null) scribble.setHeight(h);
            Bitmap nb = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565);
            Canvas nc = new Canvas(nb);
            nc.drawColor(Theme.WHITE);
            if (bmp != null) { nc.drawBitmap(bmp, 0, 0, null); bmp.recycle(); }
            bmp = nb;
            cv = nc;
        }

        void clear() {
            if (cv == null) return;
            cv.drawColor(Theme.WHITE);
            invalidate();
        }

        Bitmap snapshot() { return bmp == null ? null : bmp.copy(Bitmap.Config.RGB_565, false); }

        void release() { if (bmp != null) { bmp.recycle(); bmp = null; } }

        void flash() {
            flashAlpha = 1f;
            animate().scaleX(0.97f).scaleY(0.97f).setDuration(120).withEndAction(new Runnable() {
                @Override
                public void run() { animate().scaleX(1f).scaleY(1f).setDuration(200).start(); }
            }).start();
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            if (bmp != null) c.drawBitmap(bmp, 0, 0, blit);
            for (int i = 0; i < paths.length; i++) {
                if (paths[i] == null) continue;
                stroke.setColor(pathColor[i]);
                stroke.setStrokeWidth(pathWidth[i]);
                c.drawPath(paths[i], stroke);
            }
            if (flashAlpha > 0) {
                Paint p = new Paint();
                p.setColor(Theme.WHITE);
                p.setAlpha((int) (200 * flashAlpha));
                c.drawRect(0, 0, getWidth(), getHeight(), p);
                flashAlpha -= 0.08f;
                postInvalidateOnAnimation();
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
                int i = e.getActionIndex(), id = e.getPointerId(i);
                if (id < paths.length) {
                    paths[id] = new Path();
                    paths[id].moveTo(e.getX(i), e.getY(i));
                    paths[id].lineTo(e.getX(i) + 0.1f, e.getY(i) + 0.1f); // um toque ja vira um ponto
                    lastPt[id][0] = e.getX(i);
                    lastPt[id][1] = e.getY(i);
                    pathColor[id] = color;
                    pathWidth[id] = Math.max(4f, getHeight() * width);
                }
                if (scribble != null) scribble.fingers(e.getPointerCount());
            } else if (a == MotionEvent.ACTION_MOVE) {
                for (int i = 0; i < e.getPointerCount(); i++) {
                    int id = e.getPointerId(i);
                    if (id >= paths.length || paths[id] == null) continue;
                    float x = e.getX(i), y = e.getY(i);
                    if (scribble != null) scribble.moved((float) Math.hypot(x - lastPt[id][0], y - lastPt[id][1]));
                    paths[id].quadTo(lastPt[id][0], lastPt[id][1], (x + lastPt[id][0]) / 2, (y + lastPt[id][1]) / 2);
                    lastPt[id][0] = x;
                    lastPt[id][1] = y;
                }
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_POINTER_UP || a == MotionEvent.ACTION_CANCEL) {
                int i = e.getActionIndex(), id = e.getPointerId(i);
                commit(id);
                boolean all = a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL;
                if (all) for (int k = 0; k < paths.length; k++) commit(k);
                if (scribble != null) scribble.fingers(all ? 0 : e.getPointerCount() - 1);
            }
            invalidate();
            return true;
        }

        private void commit(int id) {
            if (id >= paths.length || paths[id] == null || cv == null) return;
            stroke.setColor(pathColor[id]);
            stroke.setStrokeWidth(pathWidth[id]);
            cv.drawPath(paths[id], stroke);
            paths[id] = null;
        }
    }
}
