package br.aninhaos.app.media;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.aninhaos.app.core.Icons;
import br.aninhaos.app.core.KidActivity;
import br.aninhaos.app.core.Screens;
import br.aninhaos.app.core.Theme;
import br.aninhaos.app.core.Widgets;

/**
 * "Fotos e filmes": fotos tiradas na camera do app + filmes/desenhos/fotos da pasta Aninha do
 * cartao SD. Categorias = pastas de 1o nivel. A varredura roda fora da UI a cada retorno a tela
 * (o cartao pode ter sido trocado).
 * Modo administrador (EXTRA_ADMIN): so "Minhas fotos", com exclusao mediante confirmacao.
 */
public class MediaActivity extends KidActivity {
    public static final String EXTRA_ADMIN = "admin";
    private static final String MY_PHOTOS = "Minhas fotos";

    private Screens.Frame frame;
    private LinearLayout chips;
    private GridView grid;
    private FrameLayout emptyHolder;
    private final Map<String, List<MediaScanner.Item>> data = new LinkedHashMap<>();
    private String current = MY_PHOTOS;
    private boolean admin;
    private boolean userPicked; // a crianca ja escolheu uma categoria nesta visita
    private int scanGen;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        admin = getIntent().getBooleanExtra(EXTRA_ADMIN, false);
        frame = Screens.kidFrame(this, Theme.LILAC, Theme.LILAC_DARK);

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setGravity(Gravity.CENTER_VERTICAL);
        hs.addView(chips);
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER);
        hp.leftMargin = Theme.dp(this, 84);
        hp.rightMargin = Theme.dp(this, 170);
        frame.topBar.addView(hs, hp);

        grid = new GridView(this);
        grid.setNumColumns(3);
        int sp = Theme.dp(this, 14);
        grid.setHorizontalSpacing(sp);
        grid.setVerticalSpacing(sp);
        grid.setPadding(Theme.dp(this, 22), Theme.dp(this, 8), Theme.dp(this, 22), Theme.dp(this, 16));
        grid.setClipToPadding(false);
        grid.setSelector(new android.graphics.drawable.ColorDrawable(0));
        grid.setVerticalScrollBarEnabled(false);
        frame.content.addView(grid, Screens.match());

        emptyHolder = new FrameLayout(this);
        frame.content.addView(emptyHolder, Screens.match());

        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int pos, long id) {
                br.aninhaos.app.core.Sound.get(MediaActivity.this).play(br.aninhaos.app.core.Sound.TAP);
                open(pos);
            }
        });
        setContentView(frame.root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        rescan();
    }

    private void rescan() {
        final int gen = ++scanGen;
        if (data.isEmpty()) showMessage(Screens.message(this, br.aninhaos.app.core.L.t("Procurando fotos e filmes…", "Looking for photos and videos…"), 20));
        final File photos = MediaStorage.photosDir(this);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final Map<String, List<MediaScanner.Item>> found = new LinkedHashMap<>();
                found.put(MY_PHOTOS, MediaScanner.cameraPhotos(photos));
                if (!admin) {
                    MediaScanner.Result r = MediaScanner.scan(MediaStorage.findAninhaFolder());
                    found.putAll(r.categories);
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (gen != scanGen || isFinishing()) return;
                        data.clear();
                        data.putAll(found);
                        List<MediaScanner.Item> cur = data.get(current);
                        if (cur == null || (cur.isEmpty() && !userPicked)) current = firstNonEmpty();
                        buildChips();
                        show(current);
                    }
                });
            }
        }, "media-scan").start();
    }

    private String firstNonEmpty() {
        for (Map.Entry<String, List<MediaScanner.Item>> e : data.entrySet()) {
            if (!e.getValue().isEmpty()) return e.getKey();
        }
        return MY_PHOTOS;
    }

    private void buildChips() {
        chips.removeAllViews();
        if (data.size() <= 1) return; // so "Minhas fotos": nada a escolher
        for (final String cat : data.keySet()) {
            TextView c = new TextView(this);
            c.setText(MY_PHOTOS.equals(cat) ? br.aninhaos.app.core.L.t("Minhas fotos", "My photos") : cat);
            c.setTextSize(18);
            c.setTypeface(Theme.BOLD);
            boolean sel = cat.equals(current);
            c.setTextColor(sel ? Theme.WHITE : Theme.TEXT);
            c.setBackgroundColor(sel ? Theme.LILAC_DARK : 0x22A88AD8);
            int ph = Theme.dp(this, 18), pv = Theme.dp(this, 8);
            c.setPadding(ph, pv, ph, pv);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Theme.dp(this, 10);
            chips.addView(c, lp);
            c.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    current = cat;
                    userPicked = true;
                    buildChips();
                    show(cat);
                }
            });
        }
    }

    private void show(String cat) {
        List<MediaScanner.Item> items = data.get(cat);
        if (items == null) items = new ArrayList<>();
        grid.setAdapter(new Adapter(items));
        if (!items.isEmpty()) {
            emptyHolder.setVisibility(View.GONE);
            grid.setVisibility(View.VISIBLE);
            return;
        }
        String msg;
        if (admin) msg = br.aninhaos.app.core.L.t("Nenhuma foto tirada pela câmera ainda.", "No camera photos yet.");
        else if (MY_PHOTOS.equals(cat) && data.size() <= 1) {
            msg = br.aninhaos.app.core.L.t("Tire fotos com a câmera!\n\nFilmes e desenhos: um adulto coloca o cartão SD com a pasta \"Aninha\".", "Take photos with the camera!\n\nMovies and cartoons: a grown-up puts in the SD card with the \"Aninha\" folder.");
        } else msg = br.aninhaos.app.core.L.t("Nada aqui ainda.", "Nothing here yet.");
        showMessage(Screens.emptyState(this, MY_PHOTOS.equals(cat) ? Icons.Kind.CAMERA : Icons.Kind.FILM, Theme.LILAC, msg));
    }

    private void showMessage(View v) {
        grid.setVisibility(View.GONE);
        emptyHolder.removeAllViews();
        emptyHolder.addView(v, Screens.match());
        emptyHolder.setVisibility(View.VISIBLE);
    }

    private void open(int pos) {
        List<MediaScanner.Item> items = data.get(current);
        if (items == null || pos >= items.size()) return;
        MediaScanner.Item it = items.get(pos);
        if (it.type == MediaScanner.Type.VIDEO) {
            // fila: todos os videos da categoria, comecando no tocado (acabou um, vem o proximo)
            ArrayList<String> vids = new ArrayList<>();
            int start = 0;
            for (MediaScanner.Item x : items) {
                if (x.type != MediaScanner.Type.VIDEO) continue;
                if (x == it) start = vids.size();
                vids.add(x.file.getAbsolutePath());
            }
            Intent i = new Intent(this, PlayerActivity.class);
            i.putExtra(PlayerActivity.EXTRA_PATH, it.file.getAbsolutePath());
            i.putExtra(PlayerActivity.EXTRA_TITLE, it.title);
            i.putStringArrayListExtra(PlayerActivity.EXTRA_PATHS, vids);
            i.putExtra(PlayerActivity.EXTRA_INDEX, start);
            startActivity(i);
            return;
        }
        // Fotos: o visualizador navega so entre as fotos da categoria atual
        ArrayList<String> paths = new ArrayList<>();
        int index = 0;
        for (MediaScanner.Item x : items) {
            if (x.type != MediaScanner.Type.IMAGE) continue;
            if (x == it) index = paths.size();
            paths.add(x.file.getAbsolutePath());
        }
        Intent i = new Intent(this, ViewerActivity.class);
        i.putStringArrayListExtra(ViewerActivity.EXTRA_PATHS, paths);
        i.putExtra(ViewerActivity.EXTRA_INDEX, index);
        i.putExtra(ViewerActivity.EXTRA_CAN_DELETE, admin && MY_PHOTOS.equals(current));
        startActivity(i);
    }

    private class Adapter extends BaseAdapter {
        private final List<MediaScanner.Item> items;

        Adapter(List<MediaScanner.Item> items) { this.items = items; }

        @Override
        public int getCount() { return items.size(); }

        @Override
        public Object getItem(int p) { return items.get(p); }

        @Override
        public long getItemId(int p) { return p; }

        @Override
        public View getView(int p, View convert, ViewGroup parent) {
            Thumb t = convert instanceof Thumb ? (Thumb) convert : new Thumb();
            t.bind(items.get(p));
            return t;
        }
    }

    /** Miniatura na grade: card com imagem, titulo e selo de "play" nos videos. */
    private class Thumb extends Widgets.Tile implements ThumbnailLoader.Target {
        private Object key;

        Thumb() {
            super(MediaActivity.this, Theme.WHITE, Theme.GREY, null, "");
            setLayoutParams(new AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(MediaActivity.this, 200)));
            setClickable(false); // o clique e tratado pela GridView
        }

        void bind(MediaScanner.Item it) {
            key = ThumbnailLoader.key(it.file);
            setBitmap(null);
            setText(it.title);
            boolean video = it.type == MediaScanner.Type.VIDEO;
            setColors(video ? Theme.ORANGE : Theme.BLUE, video ? Theme.ORANGE_DARK : Theme.BLUE_DARK);
            setBadge(video ? Icons.Kind.PLAY : null);
            ThumbnailLoader.get(MediaActivity.this).load(it, this);
        }

        @Override
        public Object currentKey() { return key; }

        @Override
        public void onThumbnail(Object k, Bitmap b) {
            if (k.equals(key)) setBitmap(b);
        }
    }
}
