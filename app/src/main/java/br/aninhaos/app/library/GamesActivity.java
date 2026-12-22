package br.aninhaos.app.library;

import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import br.aninhaos.app.core.AppLog;
import br.aninhaos.app.core.Db;
import br.aninhaos.app.core.Icons;
import br.aninhaos.app.core.KidActivity;
import br.aninhaos.app.core.Screens;
import br.aninhaos.app.core.Theme;
import br.aninhaos.app.core.Widgets;
import br.aninhaos.app.games.BubblesActivity;
import br.aninhaos.app.games.MemoryActivity;
import br.aninhaos.app.games.PaintActivity;
import br.aninhaos.app.games.BlocksActivity;
import br.aninhaos.app.games.PathGameActivity;
import br.aninhaos.app.games.PetActivity;
import br.aninhaos.app.games.XylophoneActivity;
import br.aninhaos.app.media.MediaStorage;

/**
 * Biblioteca de jogos (B3): grade 2 x 5 com paginas.
 * Pagina 1 = joguinhos do Aninha OS + jogos instalados que couberem; paginas seguintes = 10 jogos cada.
 * Setas grandes e deslizar o dedo trocam de pagina; bolinhas mostram onde ela esta.
 * Jogos por APK seguem o padrao visual do sistema: card colorido + icone numa plaquinha branca.
 * Icone personalizado opcional: cartao SD, pasta Aninha/icones/&lt;pacote&gt;.png.
 */
public class GamesActivity extends KidActivity {
    private static final int COLS = Paging.PER_PAGE / 2;
    private static final int[][] PALETTE = {
            {Theme.ORANGE, Theme.ORANGE_DARK}, {Theme.BLUE, Theme.BLUE_DARK}, {Theme.LILAC, Theme.LILAC_DARK},
            {Theme.GREEN, Theme.GREEN_DARK}, {0xFFF4A3C6, 0xFFD97FA6}, {0xFF6FCFC8, 0xFF4FAFA8}};
    private Screens.Frame frame;
    private int page;
    private List<String> apps = new ArrayList<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        frame = Screens.kidFrame(this, Theme.ORANGE, Theme.ORANGE_DARK);
        setContentView(frame.root);
        render(true);
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        render(false); // a lista pode ter mudado na area dos responsaveis
    }

    private void render(boolean animate) {
        apps = Db.get(this).allowedPackages();
        page = Paging.clamp(page, apps.size());
        int pages = Paging.pageCount(apps.size());
        frame.content.removeAllViews();

        List<View> tiles = new ArrayList<>();
        if (page == 0) {
            tiles.add(builtin(Theme.BLUE, Theme.BLUE_DARK, Icons.Kind.BUBBLES, br.aninhaos.app.core.L.t("Bolhas", "Bubbles"), BubblesActivity.class));
            tiles.add(builtin(Theme.LILAC, Theme.LILAC_DARK, Icons.Kind.CARDS, br.aninhaos.app.core.L.t("Memória", "Memory"), MemoryActivity.class));
            tiles.add(builtin(Theme.GREEN, Theme.GREEN_DARK, Icons.Kind.BRUSH, br.aninhaos.app.core.L.t("Pintar", "Paint"), PaintActivity.class));
            tiles.add(builtin(Theme.ORANGE, Theme.ORANGE_DARK, Icons.Kind.NOTE, br.aninhaos.app.core.L.t("Xilofone", "Xylophone"), XylophoneActivity.class));
            tiles.add(builtin(0xFF8FD3CB, 0xFF5FB3A9, Icons.Kind.PATH, br.aninhaos.app.core.L.t("Caminho", "Path"), PathGameActivity.class));
            tiles.add(builtin(0xFFF2C14E, 0xFFD9A62E, Icons.Kind.PET, br.aninhaos.app.core.L.t("Gatinha", "Kitty"), PetActivity.class));
            tiles.add(builtin(0xFF7EC3E8, 0xFF5E9AC4, Icons.Kind.BLOCKS, br.aninhaos.app.core.L.t("Blocos", "Blocks"), BlocksActivity.class));
            tiles.add(builtin(0xFF9C8AD0, 0xFF7B68B3, Icons.Kind.TOOLS, br.aninhaos.app.core.L.t("Ferramentas", "Toys"), br.aninhaos.app.games.ToolsActivity.class));
            tiles.add(builtin(0xFFF06A6A, 0xFFC94F4F, Icons.Kind.CAR, br.aninhaos.app.core.L.t("Carrinho", "Car"), br.aninhaos.app.games.CarActivity.class));
            tiles.add(builtin(0xFFF08A9C, 0xFFC9657A, Icons.Kind.LETTERS, br.aninhaos.app.core.L.t("Letras", "Letters"), br.aninhaos.app.games.LettersActivity.class));
        }
        PackageManager pm = getPackageManager();
        int from = Paging.firstApp(page), to = Math.min(apps.size(), from + Paging.appSlots(page));
        for (int i = from; i < to; i++) tiles.add(installed(pm, apps.get(i)));

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.HORIZONTAL);
        outer.setGravity(Gravity.CENTER_VERTICAL);

        int arrowW = Theme.dp(this, pages > 1 ? 64 : 8);
        outer.addView(arrow(true, pages > 1 && page > 0), new LinearLayout.LayoutParams(arrowW, Theme.dp(this, 120)));

        SwipeGrid grid = new SwipeGrid(this, pages > 1);
        int idx = 0;
        for (int r = 0; r < 2; r++) {
            LinearLayout row = new LinearLayout(this);
            grid.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            for (int c = 0; c < COLS; c++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                int m = Theme.dp(this, 9);
                lp.setMargins(m, m, m, m);
                row.addView(idx < tiles.size() ? tiles.get(idx) : new View(this), lp);
                idx++;
            }
        }
        outer.addView(grid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        outer.addView(arrow(false, pages > 1 && page < pages - 1), new LinearLayout.LayoutParams(arrowW, Theme.dp(this, 120)));

        FrameLayout wrap = new FrameLayout(this);
        FrameLayout.LayoutParams olp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        olp.bottomMargin = Theme.dp(this, pages > 1 ? 30 : 10);
        wrap.addView(outer, olp);
        if (pages > 1) {
            FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(this, 26), Gravity.BOTTOM);
            wrap.addView(new Dots(this, pages, page), dlp);
        }
        frame.content.addView(wrap, Screens.match());
        if (animate) Widgets.popIn(tiles.toArray(new View[0]));
    }

    private void go(int delta) {
        int p = Paging.clamp(page + delta, apps.size());
        if (p == page) return;
        page = p;
        render(true);
    }

    private View arrow(final boolean left, boolean visible) {
        if (!visible) return new View(this);
        Widgets.RoundButton b = new Widgets.RoundButton(this, Theme.ORANGE, Theme.ORANGE_DARK, left ? Icons.Kind.LEFT : Icons.Kind.RIGHT);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { go(left ? -1 : 1); }
        });
        return b;
    }

    /**
     * Grade que tambem entende "deslizar para o lado" mesmo comecando em cima de um card:
     * intercepta o toque so quando o movimento e claramente horizontal (o toque simples continua no card).
     */
    final class SwipeGrid extends LinearLayout {
        private final boolean enabled;
        private final int slop;
        private float downX, downY;
        private boolean swiping;

        SwipeGrid(android.content.Context c, boolean enabled) {
            super(c);
            setOrientation(VERTICAL);
            this.enabled = enabled;
            slop = android.view.ViewConfiguration.get(c).getScaledTouchSlop() * 3;
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent e) {
            if (!enabled) return false;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: downX = e.getX(); downY = e.getY(); swiping = false; return false;
                case MotionEvent.ACTION_MOVE:
                    float dx = e.getX() - downX, dy = e.getY() - downY;
                    if (Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy) * 1.5f) { swiping = true; return true; }
                    return false;
                default: return false;
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (!enabled) return false;
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) { downX = e.getX(); downY = e.getY(); return true; }
            if (a == MotionEvent.ACTION_UP) {
                float dx = e.getX() - downX;
                if (swiping || Math.abs(dx) > getWidth() / 6f) {
                    if (Math.abs(dx) > getWidth() / 8f) go(dx < 0 ? 1 : -1);
                }
                swiping = false;
            }
            return true;
        }
    }

    private View builtin(int color, int dark, Icons.Kind icon, String label, final Class<?> target) {
        Widgets.Tile t = new Widgets.Tile(this, color, dark, icon, label);
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { startActivity(new Intent(GamesActivity.this, target)); }
        });
        return t;
    }

    /** Cor estavel por pacote: o mesmo jogo fica sempre com a mesma cor. */
    static int paletteIndex(String pkg) {
        return (pkg.hashCode() & 0x7FFFFFFF) % PALETTE.length;
    }

    private View installed(PackageManager pm, final String pkg) {
        String label = pkg;
        android.graphics.drawable.Drawable icon = null;
        final Intent launch = pm.getLaunchIntentForPackage(pkg);
        try {
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            label = String.valueOf(pm.getApplicationLabel(ai));
            icon = pm.getApplicationIcon(ai);
        } catch (PackageManager.NameNotFoundException e) {
            AppLog.w("jogo nao instalado: " + pkg);
        }
        int[] col = PALETTE[paletteIndex(pkg)];
        Widgets.Tile t = new Widgets.Tile(this, col[0], col[1], Icons.Kind.GAMES, label);
        t.setPlate(true);
        Bitmap custom = customIcon(pkg);
        if (custom != null) t.setBitmap(custom);
        else if (icon != null) t.setDrawable(icon);
        t.setDimmed(launch == null);
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (launch == null) {
                    Toast.makeText(GamesActivity.this, br.aninhaos.app.core.L.t("Este jogo não está instalado. Chame um adulto.", "This game is not installed. Call a grown-up."), Toast.LENGTH_LONG).show();
                    return;
                }
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                try {
                    startActivity(launch);
                } catch (RuntimeException e) {
                    AppLog.w("falha ao abrir jogo " + pkg, e);
                    Toast.makeText(GamesActivity.this, br.aninhaos.app.core.L.t("Não consegui abrir este jogo.", "Could not open this game."), Toast.LENGTH_LONG).show();
                }
            }
        });
        return t;
    }

    /** Aninha/icones/&lt;pacote&gt;.png no cartao SD (reduzido para ~256 px: pouca memoria). */
    private Bitmap customIcon(String pkg) {
        File aninha = MediaStorage.findAninhaFolder();
        if (aninha == null) return null;
        File f = new File(new File(aninha, "icones"), pkg + ".png");
        if (!f.isFile() || f.length() > 4 * 1024 * 1024) return null;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            int sample = 1;
            while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= 256) sample *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            return BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        } catch (RuntimeException | OutOfMemoryError e) {
            AppLog.w("icone personalizado invalido", e instanceof RuntimeException ? (RuntimeException) e : new RuntimeException("OOM"));
            return null;
        }
    }

    /** Bolinhas de pagina. */
    static final class Dots extends View {
        private final Paint on = new Paint(Paint.ANTI_ALIAS_FLAG), off = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int n, cur;

        Dots(android.content.Context c, int n, int cur) {
            super(c);
            this.n = n;
            this.cur = cur;
            on.setColor(Theme.ORANGE_DARK);
            off.setColor(Theme.GREY);
        }

        @Override
        protected void onDraw(Canvas c) {
            float r = getHeight() * 0.26f, gap = r * 3.2f;
            float x0 = getWidth() / 2f - gap * (n - 1) / 2f;
            for (int i = 0; i < n; i++) c.drawCircle(x0 + i * gap, getHeight() / 2f, i == cur ? r * 1.25f : r, i == cur ? on : off);
        }
    }
}
