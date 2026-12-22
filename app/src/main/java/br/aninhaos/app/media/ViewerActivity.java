package br.aninhaos.app.media;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;

import br.aninhaos.app.core.AppLog;
import br.aninhaos.app.core.Db;
import br.aninhaos.app.core.Icons;
import br.aninhaos.app.core.KidActivity;
import br.aninhaos.app.core.Theme;
import br.aninhaos.app.core.Widgets;

/** Foto em tela cheia. Deslizar ou setas grandes para navegar. Excluir so no modo administrador. */
public class ViewerActivity extends KidActivity {
    public static final String EXTRA_PATHS = "paths";
    public static final String EXTRA_INDEX = "index";
    public static final String EXTRA_CAN_DELETE = "can_delete";

    private ArrayList<String> paths;
    private int index;
    private ImageView image;
    private Bitmap shown;
    private int screenW, screenH;
    private Widgets.RoundButton prev, next;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        paths = getIntent().getStringArrayListExtra(EXTRA_PATHS);
        index = getIntent().getIntExtra(EXTRA_INDEX, 0);
        if (paths == null || paths.isEmpty()) { finish(); return; }
        DisplayMetrics dm = getResources().getDisplayMetrics();
        screenW = dm.widthPixels;
        screenH = dm.heightPixels;

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF222228);
        image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(image, new FrameLayout.LayoutParams(-1, -1));

        int bs = Theme.dp(this, 64), m = Theme.dp(this, 16);
        Widgets.RoundButton home = new Widgets.RoundButton(this, Theme.LILAC, Theme.LILAC_DARK, Icons.Kind.HOME);
        root.addView(home, lp(bs, Gravity.TOP | Gravity.START, m));
        home.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { finish(); }
        });
        prev = new Widgets.RoundButton(this, Theme.ORANGE, Theme.ORANGE_DARK, Icons.Kind.LEFT);
        root.addView(prev, lp(bs, Gravity.CENTER_VERTICAL | Gravity.START, m));
        prev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { go(-1); }
        });
        next = new Widgets.RoundButton(this, Theme.ORANGE, Theme.ORANGE_DARK, Icons.Kind.RIGHT);
        root.addView(next, lp(bs, Gravity.CENTER_VERTICAL | Gravity.END, m));
        next.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { go(1); }
        });

        if (getIntent().getBooleanExtra(EXTRA_CAN_DELETE, false)) {
            Widgets.RoundButton del = new Widgets.RoundButton(this, Theme.RED_SOFT, 0xFFC96A60, Icons.Kind.TRASH);
            root.addView(del, lp(bs, Gravity.TOP | Gravity.END, m));
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) { confirmDelete(); }
            });
        }

        // Deslizar por DISTANCIA (nao por velocidade): criancas arrastam devagar.
        final float minSwipe = Theme.dp(this, 80);
        image.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY, lastX, lastY;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = lastX = e.getX();
                        downY = lastY = e.getY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        lastX = e.getX();
                        lastY = e.getY();
                        return true;
                    case MotionEvent.ACTION_UP:
                        // usa a ultima posicao do MOVE: o "input swipe" do 4.2 manda o UP com a posicao inicial
                        float dx = lastX - downX, dy = lastY - downY;
                        if (Math.abs(dx) > minSwipe && Math.abs(dx) > Math.abs(dy) * 1.5f) go(dx < 0 ? 1 : -1);
                        return true;
                    default:
                        return true;
                }
            }
        });
        setContentView(root);
        showCurrent();
    }

    private FrameLayout.LayoutParams lp(int size, int gravity, int margin) {
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(size, size, gravity);
        p.setMargins(margin, margin, margin, margin);
        return p;
    }

    private void go(int delta) {
        int n = index + delta;
        if (n < 0 || n >= paths.size()) return;
        index = n;
        showCurrent();
    }

    private void showCurrent() {
        prev.setVisibility(index > 0 ? View.VISIBLE : View.INVISIBLE);
        next.setVisibility(index < paths.size() - 1 ? View.VISIBLE : View.INVISIBLE);
        image.setImageDrawable(null);
        if (shown != null) { shown.recycle(); shown = null; }
        try {
            shown = ThumbnailLoader.decodeSampled(new File(paths.get(index)), screenW, screenH);
        } catch (OutOfMemoryError e) {
            AppLog.w("OOM ao abrir foto", e);
        }
        if (shown != null) image.setImageBitmap(shown);
        else Toast.makeText(this, br.aninhaos.app.core.L.t("Não consegui abrir esta foto.", "Could not open this photo."), Toast.LENGTH_SHORT).show();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle(br.aninhaos.app.core.L.t("Apagar esta foto?", "Delete this photo?"))
                .setMessage(br.aninhaos.app.core.L.t("A foto será apagada para sempre.", "The photo will be deleted forever."))
                .setNegativeButton(br.aninhaos.app.core.L.t("Cancelar", "Cancel"), null)
                .setPositiveButton(br.aninhaos.app.core.L.t("Apagar", "Delete"), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) { deleteCurrent(); }
                })
                .show();
    }

    private void deleteCurrent() {
        File f = new File(paths.get(index));
        if (f.delete()) {
            Db.get(this).audit("PHOTO_DELETED", null); // sem caminho/nome (privacidade)
            paths.remove(index);
            if (paths.isEmpty()) { finish(); return; }
            if (index >= paths.size()) index = paths.size() - 1;
            showCurrent();
        } else {
            Toast.makeText(this, br.aninhaos.app.core.L.t("Não foi possível apagar.", "Could not delete."), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        if (image != null) image.setImageDrawable(null);
        if (shown != null) { shown.recycle(); shown = null; }
        super.onDestroy();
    }
}
