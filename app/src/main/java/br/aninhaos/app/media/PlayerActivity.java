package br.aninhaos.app.media;

import android.graphics.Color;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.VideoView;

import java.io.File;
import java.util.ArrayList;

import br.aninhaos.app.core.AppLog;
import br.aninhaos.app.core.Icons;
import br.aninhaos.app.core.KidActivity;
import br.aninhaos.app.core.Theme;
import br.aninhaos.app.core.Widgets;

/**
 * Player de filmes/desenhos do cartao SD.
 * - Controles grandes: casinha, anterior / play-pausa / proximo no meio, barra embaixo. Somem sozinhos apos 3 s;
 *   tocar na tela mostra (e tocar de novo esconde).
 * - v0.7.3 (pedido da familia): FILA da categoria aberta ({@link Playlist}). Acabou um video, aparece a seta de
 *   "proximo" por 3 s e o seguinte comeca sozinho (tocar na seta pula a espera); depois do ultimo volta ao primeiro.
 *   Video que nao abre e pulado com um aviso curto.
 * - Continua de onde parou (media_progress). Ao terminar, volta para o inicio na proxima vez.
 * - Tela sempre acesa durante o video.
 * Formato recomendado (docs/MIDIA_SD.md): MP4 H.264 + AAC, 480p.
 */
public class PlayerActivity extends KidActivity {
    public static final String EXTRA_PATH = "path";
    public static final String EXTRA_TITLE = "title";
    /** Fila: caminhos dos videos da categoria e a posicao do escolhido. Sem fila: so EXTRA_PATH. */
    public static final String EXTRA_PATHS = "paths";
    public static final String EXTRA_INDEX = "index";
    private static final long NEXT_WAIT_MS = 3000, SKIP_WAIT_MS = 2500;
    private static final long HIDE_MS = 3000;
    private static final long RESUME_MIN_MS = 5000;

    private VideoView video;
    private View controls;
    private Widgets.RoundButton playPause, prevBtn, nextBtn;
    private View nextOverlay, errorView;
    private ArrayList<String> paths;
    private Playlist list;
    private String path;
    private SeekBar bar;
    private TextView time;
    private String key;
    private int resumeAt;
    private boolean prepared, userSeeking;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable hide = new Runnable() {
        @Override
        public void run() {
            if (video != null && video.isPlaying()) controls.setVisibility(View.GONE);
        }
    };
    private final Runnable advance = new Runnable() {
        @Override
        public void run() { go(list.next()); }
    };
    private final Runnable progress = new Runnable() {
        @Override
        public void run() {
            if (prepared && !userSeeking) {
                int d = video.getDuration(), p = video.getCurrentPosition();
                if (d > 0) { bar.setMax(d); bar.setProgress(p); time.setText(fmt(p) + " / " + fmt(d)); }
            }
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected boolean wantsMusic() { return false; }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        paths = getIntent().getStringArrayListExtra(EXTRA_PATHS);
        int start = getIntent().getIntExtra(EXTRA_INDEX, 0);
        if (paths == null || paths.isEmpty()) {
            String one = getIntent().getStringExtra(EXTRA_PATH);
            if (one == null) { finish(); return; }
            paths = new ArrayList<>();
            paths.add(one);
            start = 0;
        }
        list = new Playlist(paths.size(), start);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        video = new VideoView(this);
        root.addView(video, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));

        // camada de controles
        FrameLayout ctl = new FrameLayout(this);
        controls = ctl;
        root.addView(ctl, new FrameLayout.LayoutParams(-1, -1));
        int bs = Theme.dp(this, 64), m = Theme.dp(this, 16);

        Widgets.RoundButton home = new Widgets.RoundButton(this, Theme.LILAC, Theme.LILAC_DARK, Icons.Kind.HOME);
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(bs, bs, Gravity.TOP | Gravity.START);
        hp.setMargins(m, m, m, m);
        ctl.addView(home, hp);
        home.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { finish(); }
        });

        // meio: anterior | play-pausa | proximo (botoes grandes, longe um do outro)
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.HORIZONTAL);
        mid.setGravity(Gravity.CENTER);
        int big = Theme.dp(this, 120), side = Theme.dp(this, 84), gap = Theme.dp(this, 56);
        prevBtn = new Widgets.RoundButton(this, Theme.BLUE, Theme.BLUE_DARK, Icons.Kind.LEFT);
        playPause = new Widgets.RoundButton(this, Theme.ORANGE, Theme.ORANGE_DARK, Icons.Kind.PAUSE);
        nextBtn = new Widgets.RoundButton(this, Theme.BLUE, Theme.BLUE_DARK, Icons.Kind.RIGHT);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(side, side);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(big, big);
        bp.setMargins(gap, 0, gap, 0);
        mid.addView(prevBtn, sp);
        mid.addView(playPause, bp);
        mid.addView(nextBtn, new LinearLayout.LayoutParams(side, side));
        ctl.addView(mid, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        playPause.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { toggle(); }
        });
        prevBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { savePosition(); go(list.prev()); }
        });
        nextBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { savePosition(); go(list.next()); }
        });
        if (!list.hasMany()) { prevBtn.setVisibility(View.GONE); nextBtn.setVisibility(View.GONE); }

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setBackgroundColor(0x88000000);
        int pad = Theme.dp(this, 14);
        bottom.setPadding(pad * 2, pad, pad * 2, pad);
        bar = new SeekBar(this);
        bottom.addView(bar, new LinearLayout.LayoutParams(0, Theme.dp(this, 44), 1f));
        time = new TextView(this);
        time.setTextColor(Color.WHITE);
        time.setTextSize(18);
        time.setTypeface(Theme.BOLD);
        time.setPadding(pad, 0, 0, 0);
        bottom.addView(time);
        ctl.addView(bottom, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) { if (fromUser) time.setText(fmt(p) + " / " + fmt(s.getMax())); }

            @Override
            public void onStartTrackingTouch(SeekBar s) { userSeeking = true; handler.removeCallbacks(hide); }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
                userSeeking = false;
                if (prepared) video.seekTo(s.getProgress());
                scheduleHide();
            }
        });

        // "acabou: vem o proximo" — seta grande verde por 3 s; tocar nela pula a espera
        FrameLayout ov = new FrameLayout(this);
        ov.setBackgroundColor(0xAA000000);
        Widgets.RoundButton goNext = new Widgets.RoundButton(this, Theme.GREEN, Theme.GREEN_DARK, Icons.Kind.RIGHT);
        int huge = Theme.dp(this, 150);
        ov.addView(goNext, new FrameLayout.LayoutParams(huge, huge, Gravity.CENTER));
        goNext.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { handler.removeCallbacks(advance); advance.run(); }
        });
        ov.setVisibility(View.GONE);
        nextOverlay = ov;
        root.addView(ov, new FrameLayout.LayoutParams(-1, -1));

        root.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() != MotionEvent.ACTION_DOWN) return true;
                if (controls.getVisibility() == View.VISIBLE && video.isPlaying()) {
                    handler.removeCallbacks(hide);
                    controls.setVisibility(View.GONE); // tocar de novo esconde
                } else {
                    controls.setVisibility(View.VISIBLE);
                    scheduleHide();
                }
                return true;
            }
        });

        video.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
            @Override
            public void onPrepared(MediaPlayer mp) {
                prepared = true;
                list.opened();
                if (resumeAt > 0 && resumeAt < mp.getDuration() - RESUME_MIN_MS) video.seekTo(resumeAt);
                video.start();
                awake(true);
                playPause.setIcon(Icons.Kind.PAUSE);
                scheduleHide();
            }
        });
        video.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
            @Override
            public void onCompletion(MediaPlayer mp) {
                resumeAt = 0;
                awake(false);
                playPause.setIcon(Icons.Kind.PLAY);
                if (list.hasMany()) {
                    controls.setVisibility(View.GONE);
                    nextOverlay.setVisibility(View.VISIBLE);
                    handler.removeCallbacks(advance);
                    handler.postDelayed(advance, NEXT_WAIT_MS);
                } else {
                    controls.setVisibility(View.VISIBLE);
                }
            }
        });
        video.setOnErrorListener(new MediaPlayer.OnErrorListener() {
            @Override
            public boolean onError(MediaPlayer mp, int what, int extra) {
                AppLog.w("video nao suportado what=" + what + " extra=" + extra);
                showError();
                return true; // evita o dialogo padrao do sistema
            }
        });
        setContentView(root);
        go(list.index());
    }

    /**
     * Abre o video i da fila SEMPRE do comeco (v0.10.5, pedido do papai: nada de "continuar de onde parou" entre
     * aberturas). So dentro da mesma abertura (tela apagou, aviso de tempo por cima) ele volta ao ponto em que estava.
     */
    private void go(int i) {
        handler.removeCallbacks(advance);
        nextOverlay.setVisibility(View.GONE);
        if (errorView != null) { ((FrameLayout) controls).removeView(errorView); errorView = null; }
        prepared = false;
        try { video.stopPlayback(); } catch (RuntimeException ignored) { }
        path = paths.get(i);
        File f = new File(path);
        if (!f.canRead()) { showError(); return; }
        key = ThumbnailLoader.key(f);
        resumeAt = 0;
        playPause.setIcon(Icons.Kind.PAUSE);
        bar.setProgress(0);
        time.setText("");
        controls.setVisibility(View.VISIBLE);
        scheduleHide();
        video.setVideoURI(Uri.fromFile(f));
    }

    private void toggle() {
        if (!prepared) return;
        if (video.isPlaying()) {
            video.pause();
            awake(false);
            playPause.setIcon(Icons.Kind.PLAY);
            handler.removeCallbacks(hide);
        } else {
            video.start();
            awake(true);
            playPause.setIcon(Icons.Kind.PAUSE);
            scheduleHide();
        }
    }

    /**
     * Tela acesa so enquanto o video toca (v0.10.6). Pausado ou no fim, vale o tempo normal do tablet (10 min) para
     * apagar; antes a tela ficava acesa para sempre com um video pausado.
     */
    private void awake(boolean on) {
        if (on) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private void scheduleHide() {
        handler.removeCallbacks(hide);
        handler.postDelayed(hide, HIDE_MS);
    }

    private void showError() {
        prepared = false;
        awake(false);
        final boolean skip = list.failed();
        TextView t = new TextView(this);
        t.setText(skip ? br.aninhaos.app.core.L.t("Este vídeo não abre neste tablet.\nIndo para o próximo…", "This video does not play on this tablet.\nGoing to the next one…")
                : br.aninhaos.app.core.L.t("Este vídeo não abre neste tablet.\nPeça para um adulto converter para MP4.", "This video does not play on this tablet.\nAsk a grown-up to convert it to MP4."));
        t.setTextColor(Color.WHITE);
        t.setTextSize(24);
        t.setTypeface(Theme.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setBackgroundColor(0xEE222228);
        if (errorView != null) ((FrameLayout) controls).removeView(errorView);
        errorView = t;
        ((FrameLayout) controls).addView(t, new FrameLayout.LayoutParams(-1, -1));
        controls.setVisibility(View.VISIBLE);
        handler.removeCallbacks(hide);
        if (skip) {
            handler.removeCallbacks(advance);
            handler.postDelayed(advance, SKIP_WAIT_MS);
        } else {
            handler.postDelayed(new Runnable() {
                @Override
                public void run() { finish(); }
            }, 4000);
        }
    }

    /** v0.10.5: nao grava mais a posicao no banco (cada video comeca do zero); fica so a posicao em memoria. */
    private void savePosition() {
        if (prepared) resumeAt = video.getCurrentPosition();
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(progress);
    }

    @Override
    protected void onPause() {
        savePosition();
        if (prepared && video.isPlaying()) video.pause();
        awake(false);
        if (prepared) resumeAt = video.getCurrentPosition();
        handler.removeCallbacks(progress);
        handler.removeCallbacks(hide);
        handler.removeCallbacks(advance); // sem pular sozinho com a tela fora
        if (nextOverlay != null) nextOverlay.setVisibility(View.GONE);
        super.onPause();
    }

    @Override
    protected void onStop() {
        super.onStop();
        // o VideoView libera o decodificador ao sair da tela; ao voltar, reprepara e retoma
        prepared = false;
        video.stopPlayback();
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        if (path != null) video.setVideoURI(Uri.fromFile(new File(path)));
    }

    private static String fmt(int ms) {
        int s = ms / 1000;
        return String.format(java.util.Locale.US, "%d:%02d", s / 60, s % 60);
    }
}
