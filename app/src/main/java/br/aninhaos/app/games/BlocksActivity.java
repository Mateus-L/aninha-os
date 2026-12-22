package br.aninhaos.app.games;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Random;

import br.aninhaos.app.R;
import br.aninhaos.app.core.KidActivity;
import br.aninhaos.app.core.Prefs;
import br.aninhaos.app.core.Screens;
import br.aninhaos.app.core.Theme;

/**
 * "Blocos" (v0.6): formas e blocos para brincar de construir (habilidade espacial).
 *
 * Dois cantinhos (botoes a esquerda), sem texto:
 *  - Encaixar: 24 figuras (casa, arvore, sorvete, gatinha, carro, barco, foguete, boneco de neve, peixe,
 *    trem, castelo, flor; v0.6.3: sol, coelho, pato, caminhao, aviao, borboleta, cogumelo, robo, onibus,
 *    tartaruga, estrela, bolo). Arrastar cada peca da bandeja ate a sombra certa (forma e TAMANHO contam).
 *    v0.6.3, mais vida: pecas entram na bandeja quicando, a sombra certa acende quando a peca chega perto,
 *    a peca encaixada "amassa" e solta um anel, a errada balanca antes de voltar, parada ha 7 s uma peca
 *    se mexe e a vaga dela pisca (dica), a figura nova aparece aos poucos.
 *    Da fase 8 em diante as pecas chegam giradas: tocar na peca gira. Completa → a figura ganha vida
 *    (carro anda e buzina, foguete voa, barco balanca, peixe nada, casa acende a janela...).
 *  - Construir: arrastar blocos para empilhar; caem ate o chao ou ate outro bloco. Tocar gira; arrastar
 *    de volta para a bandeja tira; o botao do vento derruba tudo (com barulho de blocos caindo).
 * Logica (encaixe, giro, empilhar) em {@link BlockLogic}, testada na JVM.
 */
public class BlocksActivity extends KidActivity {
    private static final String PREFS = "aninha_jogos", K_LEVEL = "blocos_fase", K_MAX = "blocos_max",
            K_MIG = "blocos_mig_079", // v0.7.9: migracao unica para as figuras novas ja feita
            K_DONE = "blocos_feitas"; // v0.7.9: quantas figuras existiam quando ela completou todas (modo sorteio)
    static final int S_TOC = 0, S_TOC2 = 1, S_CAI = 2, S_BUZINA = 3, S_FUU = 4, S_SINO = 5, S_PLIM = 6, S_BRILHO = 7,
            S_MIAU = 8, S_VITORIA = 9, S_PATO = 10, S_BOING = 11,
            S_AU = 12, S_CAMPAINHA = 13, S_HELICE = 14, S_PINGA = 15, S_BOLHA = 16, S_FLAUTA = 17;
    private static final int[] RAW = {R.raw.bloco_toc, R.raw.bloco_toc2, R.raw.bloco_cai, R.raw.bloco_buzina, R.raw.bloco_fuu,
            R.raw.bloco_sino, R.raw.pet_plim, R.raw.emo_brilho, R.raw.pet_miau1, R.raw.som_vitoria,
            R.raw.bicho_pato, R.raw.emo_boing,
            R.raw.bicho_cachorro, R.raw.fer_campainha, R.raw.fer_spinner, R.raw.pet_pinga, R.raw.som_bolha, R.raw.inst_flauta_2};

    /** QA pelo adb (AdminProvider blocos_demo): monta a figura sozinha para conferir a animacao. */
    public static volatile boolean demo;
    /** QA pelo adb (AdminProvider blocos_ver): mostra uma figura SEM mexer no progresso dela; -1 = nada. */
    public static volatile int preview = -1;
    private SoundPool pool;
    private final int[] ids = new int[RAW.length];
    private Board board;

    @Override
    @SuppressWarnings("deprecation") // SoundPool.Builder so existe na API 21
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        pool = new SoundPool(6, AudioManager.STREAM_MUSIC, 0);
        for (int i = 0; i < RAW.length; i++) ids[i] = br.aninhaos.app.core.SoundLog.load(pool, this, RAW[i]);
        Screens.Frame f = Screens.kidFrame(this, 0xFFF2A65A, 0xFFD9822B);
        board = new Board(this);
        f.content.addView(board, Screens.match());
        ResetButton rb = ResetButton.addTo(f, this, 0xFFF2A65A, 0xFFD9822B, new Runnable() { // Encaixar volta para a fase 1
            @Override
            public void run() { board.resetProgress(); }
        });
        rb.setInstant(true); // v0.7.9 (pedido da familia): nos Blocos zera no toque, sem segurar
        setContentView(f.root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        board.running = true;
        int pv = preview;
        if (pv >= 0) { preview = -1; board.startPreview(pv); }
        board.invalidate();
    }

    @Override
    protected void onPause() {
        board.running = false;
        if (pool != null) br.aninhaos.app.core.SoundLog.autoPause(pool); // #11: nenhum som continua depois de sair do jogo
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (pool != null) pool.release();
        pool = null;
        super.onDestroy();
    }

    void sfx(int which, float vol, float rate) {
        if (pool == null || !Prefs.soundsOn(this)) return;
        br.aninhaos.app.core.SoundLog.play(pool, ids[which], vol, vol, 1, 0, rate);
    }

    SharedPreferences prefs() { return getSharedPreferences(PREFS, MODE_PRIVATE); }

    // =========================================================================================

    static final class TrayPiece {
        BlockLogic.Piece pc;          // forma (rot = giro atual)
        float homeX, homeY, homeK;    // lugar e escala na bandeja
        float x, y, k = 1f;           // posicao (px) e escala atuais
        float fromX, fromY, fromK, t = 1f, toX, toY, toK;
        float spin;                   // animacao de giro (graus restantes)
        int slot = -1;                // vaga ocupada (-1 = solta)
        boolean bouncy;               // entrada na bandeja com quique
        float pop, shake, wiggle;     // amassadinha ao encaixar, balanco ao errar, dica quando parada
    }

    static final class Bit {
        float x, y, vx, vy, life, max, size, rot, vr;
        int color, kind; // 0 confete, 1 poeira, 2 fogo, 3 bolha, 4 fumaca, 5 brilho
    }

    final class Board extends View {
        static final int PUZZLE = 0, BUILD = 1;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        final Random rnd = new Random();
        final HashMap<Long, Path> paths = new HashMap<>();
        final List<Bit> bits = new ArrayList<>();
        boolean running;
        int mode = PUZZLE;
        float W, H, railW;
        long last;

        // encaixar
        int level, maxUnlocked;
        BlockLogic.Figure fig;
        final List<TrayPiece> tray = new ArrayList<>();
        boolean[] filled;
        float bx, by, S, U, trayX0, trayY0, trayX1, trayY1, dotsY, dotsX0, dotsStep;
        TrayPiece drag;
        float dragDX, dragDY, downX, downY, moved;
        long downT, celebrateAt, lastTouch;
        boolean celebrating;
        int hintSlot = -1, idleSlot = -1;   // vaga que acende (peca perto) / vaga da dica
        float boardIn = 1f;                 // aparecer da figura nova (0..1)
        int dotsPerRow = 12;

        // construir
        final List<BlockLogic.Block> blocks = new ArrayList<>();
        final HashMap<BlockLogic.Block, Float> vy = new HashMap<>();
        final HashMap<BlockLogic.Block, Float> squash = new HashMap<>();
        BlockLogic.Block dragB;
        boolean dragNew, tumbling;
        long tumbleAt, towerCheer;
        float floorY, U2, buildX1, kTrayX, kBtnY;
        final float[][] kinds = { // tipo, largura, altura (em U2), cor
                {BlockLogic.SQ, 2, 2, 0xFFF06A6A}, {BlockLogic.RECT, 4, 1, 0xFF7EC3E8}, {BlockLogic.RECT, 1, 3, 0xFF7DBF77},
                {BlockLogic.TRI, 2, 2, 0xFFF8D25C}, {BlockLogic.CIRC, 2, 2, 0xFFA88AD8}, {BlockLogic.SEMI, 3, 1.5f, 0xFFF2A65A}};
        final List<float[]> tumble = new ArrayList<>(); // por bloco: vx, vy, rot, vr

        Board(Context c) {
            super(c);
            st.setStyle(Paint.Style.STROKE);
            st.setStrokeCap(Paint.Cap.ROUND);
            st.setStrokeJoin(Paint.Join.ROUND);
            SharedPreferences sp = prefs();
            int n = BlockLogic.FIGURES.length;
            maxUnlocked = Math.max(0, Math.min(n - 1, sp.getInt(K_MAX, 0)));
            doneN = sp.getInt(K_DONE, 0);
            level = Math.max(0, Math.min(maxUnlocked, sp.getInt(K_LEVEL, 0)));
            if (!sp.getBoolean(K_MIG, false)) {
                if (BlockLogic.jumpToNew(maxUnlocked, false, n)) { // ja tinha chegado na ultima antiga: comeca nas novas
                    maxUnlocked = Math.max(maxUnlocked, BlockLogic.FIRST_NEW);
                    level = BlockLogic.FIRST_NEW;
                    br.aninhaos.app.core.AppLog.i("blocos: figuras novas liberadas, comecando na " + (level + 1));
                }
                sp.edit().putBoolean(K_MIG, true).putInt(K_LEVEL, level).putInt(K_MAX, maxUnlocked).apply();
            }
        }

        // ------------------------------------------------------------------ layout

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            W = w;
            H = h;
            railW = Math.min(w * 0.11f, h * 0.21f);
            S = h * 0.9f;
            bx = railW + (w - railW) * 0.03f;
            by = (h - S) / 2f;
            U = S / 10f;
            trayX0 = bx + S + h * 0.04f;
            trayX1 = w - h * 0.03f;
            int n = BlockLogic.FIGURES.length;
            dotsPerRow = Math.min(n, 12);
            int rows = (n + dotsPerRow - 1) / dotsPerRow;
            dotsStep = Math.min((trayX1 - trayX0) / dotsPerRow, h * 0.06f);
            dotsX0 = trayX0 + ((trayX1 - trayX0) - dotsStep * (dotsPerRow - 1)) / 2f;
            dotsY = h * 0.055f;
            trayY0 = Math.max(h * 0.14f, dotsY + dotsStep * (rows - 1) + dotsStep * 0.9f);
            trayY1 = h * 0.97f;
            floorY = h * 0.9f;
            U2 = h / 11.5f;
            buildX1 = w - h * 0.32f;
            kTrayX = (buildX1 + w) / 2f;
            kBtnY = h * 0.9f;
            loadLevel(level);
        }

        int doneN;           // v0.7.9: completou todas as figuras (quando havia doneN) -> depois sorteia
        boolean previewing;  // QA: figura mostrada sem salvar progresso

        boolean allDone() { return doneN >= BlockLogic.FIGURES.length; }

        void startPreview(int i) {
            if (i < 0 || i >= BlockLogic.FIGURES.length) return;
            previewing = true;
            mode = PUZZLE;
            bits.clear();
            if (W > 0) loadLevel(i); else level = i;
        }

        void resetProgress() {
            celebrating = false;
            bits.clear();
            maxUnlocked = 0;
            doneN = 0;
            previewing = false;
            prefs().edit().putInt(K_DONE, 0).apply();
            mode = PUZZLE;
            loadLevel(0);
            sfx(S_PLIM, 0.9f, 0.9f);
            invalidate();
        }

        void loadLevel(int i) {
            level = i;
            fig = BlockLogic.FIGURES[i];
            filled = new boolean[fig.slots.length];
            celebrating = false;
            drag = null;
            tray.clear();
            for (int k = 0; k < fig.slots.length; k++) {
                TrayPiece t = new TrayPiece();
                t.pc = fig.slots[k].copy();
                t.pc.rot = BlockLogic.trayRot(level, fig.slots[k], rnd.nextInt(1000));
                tray.add(t);
            }
            java.util.Collections.shuffle(tray, rnd);
            layoutTray();
            // pecas entram de baixo, uma depois da outra, com quique
            for (int k = 0; k < tray.size(); k++) {
                TrayPiece t = tray.get(k);
                t.x = t.homeX; t.y = H + U * 2; t.k = t.homeK;
                moveTo(t, t.homeX, t.homeY, t.homeK);
                t.t = -0.25f * k;
                t.bouncy = true;
            }
            boardIn = 0f;
            hintSlot = idleSlot = -1;
            lastTouch = SystemClock.uptimeMillis();
            if (!previewing) prefs().edit().putInt(K_LEVEL, level).putInt(K_MAX, maxUnlocked).apply();
        }

        /** Arruma as pecas soltas na bandeja em prateleiras; diminui a escala ate caber. */
        void layoutTray() {
            if (W == 0) return;
            float k = 1f;
            float gap = U * 0.35f;
            for (int tries = 0; tries < 12; tries++) {
                float x = trayX0, y = trayY0, rowH = 0;
                boolean ok = true;
                for (TrayPiece t : tray) {
                    if (t.slot >= 0) continue;
                    float pw = t.pc.bw() * U * k, ph = t.pc.bh() * U * k;
                    if (x + pw > trayX1 && x > trayX0) { x = trayX0; y += rowH + gap; rowH = 0; }
                    t.homeX = x + pw / 2f;
                    t.homeY = y + ph / 2f;
                    t.homeK = k;
                    x += pw + gap;
                    rowH = Math.max(rowH, ph);
                    if (y + ph > trayY1 || pw > trayX1 - trayX0) ok = false;
                }
                if (ok) break;
                k *= 0.88f;
            }
            // centraliza na vertical o que sobrou
        }

        // ------------------------------------------------------------------ toque

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX(), y = e.getY();
            long now = SystemClock.uptimeMillis();
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                downX = x; downY = y; moved = 0; downT = now;
                lastTouch = now;
                idleSlot = -1;
                if (x < railW) {
                    int m = y < H / 2f ? PUZZLE : BUILD;
                    if (m != mode) { mode = m; sfx(S_PLIM, 0.8f, 1f); }
                    invalidate();
                    return true;
                }
                if (mode == PUZZLE) puzzleDown(x, y); else buildDown(x, y);
            } else if (a == MotionEvent.ACTION_MOVE) {
                moved += Math.hypot(x - downX, y - downY);
                downX = x; downY = y;
                if (mode == PUZZLE && drag != null) {
                    drag.x = x + dragDX; drag.y = y + dragDY;
                    int hs = BlockLogic.snap(fig, filled, drag.pc, drag.pc.rot, (drag.x - bx) / U, (drag.y - by) / U);
                    if (hs >= 0 && hs != hintSlot) sfx(S_TOC2, 0.35f, 1.6f); // chegou perto da vaga certa
                    hintSlot = hs;
                }
                if (mode == BUILD && dragB != null) { dragB.x = x; dragB.bottom = y + dragB.h / 2f; }
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                boolean tap = moved < U * 0.3f && now - downT < 450;
                if (mode == PUZZLE) puzzleUp(tap); else buildUp(tap);
            }
            invalidate();
            return true;
        }

        void puzzleDown(float x, float y) {
            if (celebrating) return;
            // bolinhas das fases
            int row = Math.round((y - dotsY) / dotsStep);
            if (row >= 0 && Math.abs(y - (dotsY + row * dotsStep)) < dotsStep * 0.5f) {
                int col = Math.round((x - dotsX0) / dotsStep);
                int i = row * dotsPerRow + col;
                if (col >= 0 && col < dotsPerRow && i <= maxUnlocked && i != level && Math.abs(x - (dotsX0 + col * dotsStep)) < dotsStep * 0.6f) {
                    sfx(S_TOC2, 0.8f, 1f);
                    loadLevel(i);
                    return;
                }
            }
            for (int i = tray.size() - 1; i >= 0; i--) {
                TrayPiece t = tray.get(i);
                if (t.slot >= 0) continue;
                float hw = Math.max(t.pc.bw() * U * t.k / 2f, U * 0.6f), hh = Math.max(t.pc.bh() * U * t.k / 2f, U * 0.6f);
                if (Math.abs(x - t.x) < hw && Math.abs(y - t.y) < hh) {
                    drag = t;
                    dragDX = t.x - x;
                    dragDY = t.y - y;
                    tray.remove(i);
                    tray.add(t); // desenha por cima
                    t.t = 1f;
                    sfx(S_TOC2, 0.7f, 1.1f);
                    return;
                }
            }
        }

        void puzzleUp(boolean tap) {
            TrayPiece t = drag;
            drag = null;
            hintSlot = -1;
            if (t == null) return;
            if (tap) {
                if (level >= BlockLogic.ROTATE_FROM && BlockLogic.symmetry(t.pc) > 1) { // tocar gira
                    t.pc.rot = (t.pc.rot + 1) & 3;
                    t.spin = 90;
                    sfx(S_TOC2, 0.8f, 0.9f);
                    // gira no lugar (antes a bandeja era rearrumada e a peca "fugia" do dedo);
                    // so empurra para dentro da bandeja se a caixa girada passar da borda
                    float hw = t.pc.bw() * U * t.homeK / 2f, hh = t.pc.bh() * U * t.homeK / 2f;
                    t.homeX = Math.max(trayX0 + hw, Math.min(trayX1 - hw, t.homeX));
                    t.homeY = Math.max(trayY0 + hh, Math.min(trayY1 - hh, t.homeY));
                }
                moveTo(t, t.homeX, t.homeY, t.homeK);
                return;
            }
            float ux = (t.x - bx) / U, uy = (t.y - by) / U;
            int s = BlockLogic.snap(fig, filled, t.pc, t.pc.rot, ux, uy);
            if (s < 0) {
                // v0.7.4: peca certa solta na vaga, mas virada -> gira sozinha (animada) e encaixa
                s = BlockLogic.snapAnyRot(fig, filled, t.pc, ux, uy);
                if (s >= 0) {
                    int k = BlockLogic.turnsTo(t.pc.rot, fig.slots[s]);
                    t.pc.rot = (t.pc.rot + k) & 3;
                    t.spin = 90f * k;
                    sfx(S_TOC2, 0.8f, 0.9f);
                }
            }
            if (s >= 0) {
                filled[s] = true;
                t.slot = s;
                BlockLogic.Piece sl = fig.slots[s];
                moveTo(t, bx + sl.x * U, by + sl.y * U, 1f);
                t.pop = 1f;
                ring(bx + sl.x * U, by + sl.y * U, Math.max(sl.bw(), sl.bh()) * U * 0.6f, darker(sl.color));
                sfx(S_TOC, 1f, 1f);
                sfx(S_PLIM, 0.6f, 1.2f);
                sparkle(bx + sl.x * U, by + sl.y * U, 6, U); // as outras pecas ficam onde estao (nao pulam)
                boolean done = true;
                for (boolean f : filled) done &= f;
                if (done) celebrate();
            } else {
                t.shake = 0.4f; // "nao e aqui": balanca e volta
                moveTo(t, t.homeX, t.homeY, t.homeK);
                sfx(S_TOC2, 0.6f, 0.8f);
            }
        }

        void moveTo(TrayPiece t, float x, float y, float k) {
            t.fromX = t.x; t.fromY = t.y; t.fromK = t.k;
            t.toX = x; t.toY = y; t.toK = k;
            t.t = 0;
        }

        void celebrate() {
            celebrating = true;
            celebrateAt = SystemClock.uptimeMillis();
            sfx(S_VITORIA, 0.9f, 1f);
            switch (fig.anim) {
                case BlockLogic.A_DRIVE:
                    if (fig.name.equals("bicicleta")) sfx(S_CAMPAINHA, 0.9f, 1.1f);
                    else sfx(S_BUZINA, 1f, fig.name.equals("trator") ? 0.75f : 1f);
                    break;
                case BlockLogic.A_OWL: // "hu-hu" da coruja: duas notas graves de flauta
                    sfx(S_FLAUTA, 0.8f, 1f);
                    postDelayed(new Runnable() { @Override public void run() { sfx(S_FLAUTA, 0.8f, 0.84f); } }, 420);
                    break;
                case BlockLogic.A_HELI: sfx(S_HELICE, 0.9f, 1.2f); break;
                case BlockLogic.A_RAIN:
                    sfx(S_PINGA, 0.9f, 1f);
                    postDelayed(new Runnable() { @Override public void run() { sfx(S_PINGA, 0.8f, 1.2f); } }, 300);
                    break;
                case BlockLogic.A_WHALE: sfx(S_BOLHA, 1f, 0.8f); break;
                case BlockLogic.A_BIRD: // piu-piu
                    sfx(S_PLIM, 0.8f, 1.9f);
                    postDelayed(new Runnable() { @Override public void run() { sfx(S_PLIM, 0.8f, 2f); } }, 260);
                    break;
                case BlockLogic.A_RAINBOW: sfx(S_SINO, 0.9f, 1.2f); break;
                case BlockLogic.A_FLY: sfx(S_FUU, 1f, 1f); break;
                case BlockLogic.A_BOB:
                case BlockLogic.A_SWIM: sfx(S_SINO, 0.9f, 1f); break;
                case BlockLogic.A_DUCK: sfx(S_PATO, 1f, 1f); break;
                case BlockLogic.A_PLANE: sfx(S_FUU, 1f, 0.8f); break;
                case BlockLogic.A_ROBOT: sfx(S_PLIM, 1f, 1.5f); sfx(S_BOING, 0.7f, 1.3f); break;
                case BlockLogic.A_WALK:
                    if (fig.name.equals("cachorro")) { sfx(S_AU, 1f, 1f); break; }
                    sfx(S_BOING, 0.8f, 1f);
                    break;
                case BlockLogic.A_SPOTS: sfx(S_BOING, 0.8f, 1f); break;
                default: break;
            }
            if (fig.name.equals("gatinha")) sfx(S_MIAU, 1f, 1f);
            else if (fig.anim != BlockLogic.A_DRIVE && fig.anim != BlockLogic.A_FLY && fig.anim != BlockLogic.A_PLANE
                    && fig.anim != BlockLogic.A_DUCK) sfx(S_BRILHO, 0.8f, 1f);
            for (int i = 0; i < 50; i++) {
                Bit b = new Bit();
                b.kind = 0;
                b.x = bx + S / 2f; b.y = by + S * 0.4f;
                double ang = rnd.nextDouble() * Math.PI * 2;
                float sp = U * (4 + rnd.nextFloat() * 6);
                b.vx = (float) Math.cos(ang) * sp; b.vy = (float) Math.sin(ang) * sp - U * 6;
                b.rot = rnd.nextFloat() * 360; b.vr = (rnd.nextFloat() - 0.5f) * 720;
                b.max = b.life = 2.5f;
                b.size = U * 0.12f;
                int[] cols = {0xFFF06A6A, 0xFFF8D25C, 0xFF7EC3E8, 0xFF7DBF77, 0xFFA88AD8, 0xFFF4A6BE};
                b.color = cols[rnd.nextInt(cols.length)];
                bits.add(b);
            }
            if (previewing) return; // QA: nao mexe no progresso dela
            int n = BlockLogic.FIGURES.length;
            if (level == maxUnlocked && maxUnlocked < n - 1) maxUnlocked++;
            if (level == n - 1) doneN = n; // completou a ultima: daqui em diante as figuras vem sorteadas
            prefs().edit().putInt(K_MAX, maxUnlocked).putInt(K_DONE, doneN).apply();
        }

        void sparkle(float x, float y, int n, float spread) {
            for (int i = 0; i < n; i++) {
                Bit b = new Bit();
                b.kind = 5;
                b.x = x + (rnd.nextFloat() - 0.5f) * spread; b.y = y + (rnd.nextFloat() - 0.5f) * spread;
                b.vy = -U * 0.8f;
                b.max = b.life = 0.6f + rnd.nextFloat() * 0.4f;
                b.size = U * (0.15f + rnd.nextFloat() * 0.15f);
                b.color = rnd.nextBoolean() ? 0xFFFFD45C : 0xFFFFFFFF;
                bits.add(b);
            }
        }

        /** Anel que se abre (encaixe). */
        void ring(float x, float y, float size, int color) {
            Bit b = new Bit();
            b.kind = 6;
            b.x = x; b.y = y;
            b.max = b.life = 0.45f;
            b.size = size;
            b.color = color;
            bits.add(b);
        }

        // ------------------------------------------------------------------ construir: toque

        void buildDown(float x, float y) {
            if (tumbling) return;
            // botao do vento (derrubar)
            if (Math.hypot(x - kTrayX, y - kBtnY) < U2 * 0.9f) {
                if (!blocks.isEmpty()) knockDown();
                return;
            }
            // bandeja: cria um bloco novo
            if (x > buildX1) {
                if (blocks.size() >= 30) return;
                for (int i = 0; i < kinds.length; i++) {
                    if (Math.abs(y - kindY(i)) < U2 * 0.75f) {
                        float[] k = kinds[i];
                        dragB = new BlockLogic.Block((int) k[0], k[1] * U2, k[2] * U2, x, y + k[2] * U2 / 2f, 0, (int) k[3]);
                        dragNew = true;
                        sfx(S_TOC2, 0.7f, 1.1f);
                        return;
                    }
                }
                return;
            }
            // pegar um bloco ja colocado (o de cima)
            for (int i = blocks.size() - 1; i >= 0; i--) {
                BlockLogic.Block b = blocks.get(i);
                if (Math.abs(x - b.x) < b.w / 2f && y < b.bottom && y > b.top()) {
                    blocks.remove(i);
                    vy.remove(b);
                    dragB = b;
                    dragNew = false;
                    BlockLogic.settle(blocks, floorY); // os de cima caem
                    sfx(S_TOC2, 0.7f, 1.1f);
                    return;
                }
            }
        }

        void buildUp(boolean tap) {
            BlockLogic.Block b = dragB;
            dragB = null;
            if (b == null) return;
            if (!dragNew && tap) { // tocar gira
                b.rotate();
                sfx(S_TOC2, 0.8f, 0.9f);
            } else if (b.x > buildX1) { // devolveu para a bandeja: some
                sfx(S_TOC2, 0.6f, 0.7f);
                puff(b.x, b.bottom - b.h / 2f);
                BlockLogic.settle(blocks, floorY);
                return;
            }
            b.x = Math.max(railW + b.w / 2f, Math.min(buildX1 - b.w / 2f, b.x));
            b.bottom = Math.min(b.bottom, floorY);
            blocks.add(b);
            vy.put(b, 0f);
            BlockLogic.settle(blocks, floorY);
        }

        float kindY(int i) { return H * 0.08f + i * (H * 0.62f / (kinds.length - 1)); }

        void knockDown() {
            tumbling = true;
            tumbleAt = SystemClock.uptimeMillis();
            tumble.clear();
            for (BlockLogic.Block b : blocks) {
                float dir = b.x < (railW + buildX1) / 2f ? -1 : 1;
                if (rnd.nextInt(4) == 0) dir = -dir;
                tumble.add(new float[]{dir * U2 * (3 + rnd.nextFloat() * 5), -U2 * (4 + rnd.nextFloat() * 6), 0, dir * (200 + rnd.nextFloat() * 400)});
            }
            sfx(S_CAI, 1f, 1f);
        }

        void puff(float x, float y) {
            for (int i = 0; i < 8; i++) {
                Bit b = new Bit();
                b.kind = 1;
                double a = i * Math.PI / 4;
                b.x = x; b.y = y;
                b.vx = (float) Math.cos(a) * U2 * 2; b.vy = (float) Math.sin(a) * U2 * 2;
                b.max = b.life = 0.35f;
                b.size = U2 * 0.15f;
                b.color = 0xFFE9DED2;
                bits.add(b);
            }
        }

        // ------------------------------------------------------------------ quadro

        @Override
        protected void onDraw(Canvas c) {
            long now = SystemClock.uptimeMillis();
            float dt = last == 0 ? 0.016f : Math.min(0.05f, (now - last) / 1000f);
            last = now;
            if (mode == PUZZLE) drawPuzzle(c, now, dt); else drawBuild(c, now, dt);
            drawBits(c, dt);
            drawRail(c);
            boolean busy = drag != null || dragB != null || celebrating || tumbling || !bits.isEmpty() || anyAnim();
            if (running) {
                if (busy) postInvalidateOnAnimation();
                else postInvalidateDelayed(120); // parado: quase nada a fazer
            }
        }

        boolean anyAnim() {
            if (boardIn < 1f || hintSlot >= 0 || idleSlot >= 0) return true;
            for (TrayPiece t : tray) if (t.t < 1f || t.spin > 0 || t.pop > 0 || t.shake > 0 || t.wiggle > 0) return true;
            if (!squash.isEmpty()) return true;
            for (BlockLogic.Block b : blocks) if (b.bottom < b.rest - 0.5f) return true;
            return false;
        }

        void drawRail(Canvas c) {
            p.setColor(0x55FFFFFF);
            c.drawRect(0, 0, railW, H, p);
            float rr = Math.min(railW * 0.36f, H * 0.12f), x = railW / 2f;
            for (int i = 0; i < 2; i++) {
                float y = H * (i == 0 ? 0.28f : 0.72f);
                boolean sel = i == mode;
                float rad = rr * (sel ? 1.08f : 0.92f);
                if (sel) { p.setColor(Theme.WHITE); c.drawCircle(x, y, rad + rr * 0.14f, p); }
                p.setColor(i == 0 ? 0xFFD9822B : 0xFF5E9AC4);
                c.drawCircle(x, y + rad * 0.09f, rad, p);
                p.setColor(i == 0 ? 0xFFF2A65A : 0xFF7EC3E8);
                c.drawCircle(x, y, rad, p);
                float s = rad * 0.55f;
                if (i == 0) { // encaixar: casinha (quadrado + telhado)
                    drawShape(c, BlockLogic.SQ, x, y + s * 0.35f, s * 0.9f, s * 0.9f, 0, Theme.WHITE, 0, false);
                    drawShape(c, BlockLogic.TRI, x, y - s * 0.45f, s * 1.3f, s * 0.7f, 0, Theme.WHITE, 0, false);
                } else { // construir: torre de blocos
                    drawShape(c, BlockLogic.RECT, x, y + s * 0.5f, s * 1.4f, s * 0.5f, 0, Theme.WHITE, 0, false);
                    drawShape(c, BlockLogic.SQ, x - s * 0.25f, y - s * 0.05f, s * 0.6f, s * 0.6f, 0, Theme.WHITE, 0, false);
                    drawShape(c, BlockLogic.TRI, x - s * 0.25f, y - s * 0.6f, s * 0.6f, s * 0.5f, 0, Theme.WHITE, 0, false);
                }
            }
        }

        // ---- encaixar

        void drawPuzzle(Canvas c, long now, float dt) {
            // quadro
            p.setColor(0x14000000);
            r.set(bx, by + U * 0.12f, bx + S, by + S + U * 0.12f);
            c.drawRoundRect(r, U * 0.6f, U * 0.6f, p);
            p.setColor(0xFFFFFBF5);
            r.set(bx, by, bx + S, by + S);
            c.drawRoundRect(r, U * 0.6f, U * 0.6f, p);
            // bolinhas das fases
            for (int i = 0; i < BlockLogic.FIGURES.length; i++) {
                float x = dotsX0 + (i % dotsPerRow) * dotsStep, y = dotsY + (i / dotsPerRow) * dotsStep, rad = dotsStep * 0.24f;
                if (i == level) { p.setColor(Theme.WHITE); c.drawCircle(x, y, rad * 1.8f, p); p.setColor(0xFFD9822B); c.drawCircle(x, y, rad * 1.35f, p); }
                else { p.setColor(i < maxUnlocked ? Theme.GREEN_DARK : i == maxUnlocked ? 0xFFF2A65A : Theme.GREY); c.drawCircle(x, y, rad, p); }
            }

            float t = celebrating ? (now - celebrateAt) / 1000f : 0;
            float dx = 0, dy = 0, grow = 1f, spin = 0f, flap = 1f;
            if (celebrating) {
                switch (fig.anim) {
                    case BlockLogic.A_DRIVE:
                        if (t < 1.3f) dx = (t / 1.3f) * (t / 1.3f) * (W - bx);
                        else if (t < 2.5f) { float k = 1 - (t - 1.3f) / 1.2f; dx = -k * k * (bx + S); }
                        break;
                    case BlockLogic.A_FLY:
                        if (t < 0.5f) dx = (float) Math.sin(t * 80) * U * 0.08f;
                        else if (t < 1.6f) { float k = (t - 0.5f) / 1.1f; dy = -k * k * (H + S); flame(now); }
                        else if (t < 2.6f) { float k = 1 - (t - 1.6f); dy = k * k * H; }
                        break;
                    case BlockLogic.A_BOB:
                        dy = (float) Math.sin(t * 5) * U * 0.25f;
                        break;
                    case BlockLogic.A_SWIM:
                        dx = (float) Math.sin(t * 3) * U * 1.2f;
                        dy = (float) Math.sin(t * 6) * U * 0.2f;
                        if (rnd.nextInt(8) == 0) bubble(bx + (4 - 2.6f) * U + dx, by + 4.5f * U + dy);
                        break;
                    case BlockLogic.A_GROW:
                    case BlockLogic.A_SPOTS:
                        grow = 1f + 0.12f * (float) Math.sin(Math.min(t, 1.5f) * Math.PI * 2) * (1 - Math.min(t, 1.5f) / 1.5f);
                        break;
                    case BlockLogic.A_SPIN: {
                        float k = Math.min(1f, t / 2.4f);
                        spin = 360f * k * k * (3 - 2 * k);
                        if (rnd.nextInt(5) == 0) sparkle(bx + S / 2f, by + S / 2f, 1, S * 0.8f);
                        break;
                    }
                    case BlockLogic.A_DUCK:
                        dy = (float) Math.sin(t * 5) * U * 0.25f;
                        dx = (float) Math.sin(t * 1.6f) * U * 0.6f;
                        break;
                    case BlockLogic.A_PLANE:
                        if (t < 1.4f) { float k = t / 1.4f; dx = k * k * (W - bx); dy = -k * U * 2.5f; if (rnd.nextInt(3) == 0) smoke(bx + 1.2f * U + dx, by + 5 * U + dy); }
                        else if (t < 2.6f) { float k = 1 - (t - 1.4f) / 1.2f; dx = -k * k * (bx + S); dy = -k * U * 1.5f; }
                        break;
                    case BlockLogic.A_FLUTTER:
                        flap = 0.55f + 0.45f * Math.abs((float) Math.cos(t * 11));
                        dy = -(float) Math.sin(Math.min(t, 3f) * Math.PI / 3f) * U * 1.2f;
                        dx = (float) Math.sin(t * 2.2f) * U * 0.5f;
                        if (rnd.nextInt(6) == 0) sparkle(bx + S / 2f + dx, by + S * 0.5f + dy, 1, S * 0.5f);
                        break;
                    case BlockLogic.A_WALK:
                        dx = (float) Math.sin(t * 1.4f) * U * 1.0f;
                        dy = -Math.abs((float) Math.sin(t * 7)) * U * 0.1f;
                        break;
                    case BlockLogic.A_OWL: // balanca a cabeca de um lado para o outro
                        spin = (float) Math.sin(t * 5) * 7f * Math.max(0f, 1f - t / 3.2f);
                        break;
                    case BlockLogic.A_HELI: // sobe, paira e desce
                        dy = -(float) Math.sin(Math.min(t, 3.2f) / 3.2f * Math.PI) * U * 2.6f;
                        dx = (float) Math.sin(t * 2.2f) * U * 0.3f;
                        break;
                    case BlockLogic.A_RAIN:
                        spin = (float) Math.sin(t * 3) * 4f;
                        break;
                    case BlockLogic.A_WHALE:
                        dy = (float) Math.sin(t * 4) * U * 0.25f;
                        dx = (float) Math.sin(t * 1.3f) * U * 0.4f;
                        break;
                    case BlockLogic.A_RAINBOW:
                        grow = 1f + 0.08f * (float) Math.sin(Math.min(t, 1.5f) * Math.PI * 2) * (1 - Math.min(t, 1.5f) / 1.5f);
                        if (rnd.nextInt(3) == 0) sparkle(bx + S * (0.15f + rnd.nextFloat() * 0.7f), by + S * (0.15f + rnd.nextFloat() * 0.5f), 1, U);
                        break;
                    default:
                        dy = -Math.abs((float) Math.sin(t * 6)) * U * 0.35f * Math.max(0, 1 - t / 2f);
                }
                if (t > 3.4f) {
                    if (previewing) { // QA: volta para a fase dela
                        previewing = false;
                        loadLevel(Math.max(0, Math.min(maxUnlocked, prefs().getInt(K_LEVEL, 0))));
                        return;
                    }
                    int n = BlockLogic.FIGURES.length;
                    loadLevel(BlockLogic.nextLevel(level, n, allDone(), rnd.nextInt(Math.max(1, n - 1))));
                    return;
                }
            }
            // sombras (vagas) e pecas encaixadas, na ordem da figura
            if (boardIn < 1f) boardIn = Math.min(1f, boardIn + dt / 0.45f);
            int sa = (int) (255 * boardIn);
            float pulse = 0.5f + 0.5f * (float) Math.sin(now / 140.0);
            for (int i = 0; i < fig.slots.length; i++) {
                if (filled[i] && pieceIn(i) != null && pieceIn(i).t >= 1f) continue;
                drawSlot(c, i, sa, pulse);
            }
            if (celebrating && (fig.anim == BlockLogic.A_BOB || fig.anim == BlockLogic.A_DUCK || fig.anim == BlockLogic.A_WHALE)) waves(c, now);
            c.save();
            c.translate(dx, dy);
            if (grow != 1f) c.scale(1f, grow, bx + S / 2f, by + S * 0.95f);
            if (spin != 0f) c.rotate(spin, bx + S / 2f, by + S / 2f);
            if (flap != 1f) c.scale(flap, 1f, bx + S / 2f, by + S / 2f);
            for (int i = 0; i < fig.slots.length; i++) {
                TrayPiece tp = pieceIn(i);
                if (tp != null && tp.t >= 1f) drawPiece(c, tp);
            }
            if (celebrating) decorate(c, t, now);
            c.restore();
            // v0.7.6: vaga vazia que ficou DEBAIXO de uma peca ja encaixada (janelas do onibus, porta do castelo,
            // janela do foguete, nariz do boneco...) e desenhada de novo por cima, como um "buraco" — antes sumia.
            if (!celebrating) {
                for (int i = 0; i < fig.slots.length; i++) {
                    if (filled[i] || !coveredByPlaced(i)) continue;
                    drawSlot(c, i, sa, pulse);
                }
            }
            // pecas em movimento e na bandeja
            for (TrayPiece tp : tray) {
                if (tp.t < 1f) {
                    tp.t = Math.min(1f, tp.t + dt / (tp.bouncy ? 0.42f : 0.22f));
                    float q = Math.max(0f, tp.t);
                    float e = tp.bouncy ? backOut(q) : q * q * (3 - 2 * q);
                    if (tp.t >= 1f && tp.bouncy) { tp.bouncy = false; sfx(S_TOC2, 0.3f, 1.1f + rnd.nextFloat() * 0.4f); }
                    tp.x = tp.fromX + (tp.toX - tp.fromX) * e;
                    tp.y = tp.fromY + (tp.toY - tp.fromY) * e;
                    tp.k = tp.fromK + (tp.toK - tp.fromK) * e;
                } else if (tp == drag) {
                    tp.k += (1f - tp.k) * Math.min(1f, dt * 12f);
                }
                if (tp.spin > 0) tp.spin = Math.max(0, tp.spin - dt * 600);
                if (tp.pop > 0) tp.pop = Math.max(0, tp.pop - dt / 0.35f);
                if (tp.shake > 0) tp.shake = Math.max(0, tp.shake - dt);
                if (tp.wiggle > 0) { tp.wiggle = Math.max(0, tp.wiggle - dt); if (tp.wiggle == 0) idleSlot = -1; }
                if (tp.slot >= 0 && tp.t >= 1f) continue;
                drawPiece(c, tp);
            }
            if (!celebrating && drag == null && now - lastTouch > 7000) idleHint(now);
            if (demo && !celebrating && drag == null && boardIn >= 1f && !anyMoving()) demoFill();
        }

        boolean anyMoving() {
            for (TrayPiece tp : tray) if (tp.t < 1f) return true;
            return false;
        }

        void demoFill() {
            demo = false;
            for (int i = 0; i < fig.slots.length; i++) {
                if (filled[i]) continue;
                for (TrayPiece tp : tray) {
                    if (tp.slot >= 0 || !BlockLogic.sameShape(tp.pc, fig.slots[i])) continue;
                    tp.pc.rot = fig.slots[i].rot;
                    tp.slot = i;
                    filled[i] = true;
                    moveTo(tp, bx + fig.slots[i].x * U, by + fig.slots[i].y * U, 1f);
                    break;
                }
            }
            postDelayed(new Runnable() {
                @Override
                public void run() { celebrate(); invalidate(); }
            }, 400);
        }

        /** Parada ha 7 s: uma peca solta se mexe e a vaga dela pisca. Repete a cada ~5 s. */
        void idleHint(long now) {
            lastTouch = now - 2000;
            for (TrayPiece tp : tray) {
                if (tp.slot >= 0 || tp.t < 1f) continue;
                for (int i = 0; i < fig.slots.length; i++) {
                    if (filled[i] || !BlockLogic.sameShape(tp.pc, fig.slots[i])) continue;
                    tp.wiggle = 1.4f;
                    idleSlot = i;
                    return;
                }
            }
        }

        float backOut(float q) {
            float c1 = 1.70158f, c3 = c1 + 1f, u = q - 1f;
            return 1f + c3 * u * u * u + c1 * u * u;
        }

        TrayPiece pieceIn(int slot) {
            for (TrayPiece t : tray) if (t.slot == slot) return t;
            return null;
        }

        void drawSlot(Canvas c, int i, int sa, float pulse) {
            BlockLogic.Piece sl = fig.slots[i];
            float sx = bx + sl.x * U, sy = by + sl.y * U;
            if (i == hintSlot || i == idleSlot) { // vaga certa acende (pulsando)
                int glow = i == hintSlot ? 0xFFFFE3A8 : 0xFFFFF0D2;
                float g = 1f + 0.06f * pulse;
                drawShape(c, sl.kind, sx, sy, sl.w * U * g, sl.h * U * g, sl.rot, glow, 0xFFF2A65A, false);
            } else {
                drawShape(c, sl.kind, sx, sy, sl.w * U, sl.h * U, sl.rot, (sa << 24) | 0xEADFD3, (sa << 24) | 0xD8CABC, false);
            }
        }

        /** A vaga i (vazia) fica embaixo de alguma peca ja encaixada? (caixas se cruzam) */
        boolean coveredByPlaced(int i) {
            BlockLogic.Piece a = fig.slots[i];
            for (int j = 0; j < fig.slots.length; j++) {
                if (j == i || !filled[j]) continue;
                TrayPiece tp = pieceIn(j);
                if (tp == null || tp.t < 1f) continue;
                if (BlockLogic.boxesOverlap(a, fig.slots[j])) return true;
            }
            return false;
        }

        void drawPiece(Canvas c, TrayPiece t) {
            BlockLogic.Piece pc = t.pc;
            float k = t.k * (t == drag ? 1.04f : 1f);
            float sx = 1f, sy = 1f, ox = 0;
            if (t.pop > 0) { // amassadinha: achata e estica
                float q = 1f - t.pop, a = (float) Math.sin(q * Math.PI * 2) * (1f - q) * 0.18f;
                sx = 1f + a; sy = 1f - a;
            }
            if (t.shake > 0) ox = (float) Math.sin(t.shake * 45) * U * 0.18f * (t.shake / 0.4f);
            float rotd = -t.spin + (t.wiggle > 0 ? (float) Math.sin(t.wiggle * 18) * 9f : 0f);
            boolean tr = rotd != 0;
            if (tr) { c.save(); c.rotate(rotd, t.x, t.y); }
            boolean odd = (pc.rot & 1) == 1; // largura/altura na tela trocam no giro impar
            float w = pc.w * U * k * (odd ? sy : sx), h = pc.h * U * k * (odd ? sx : sy);
            drawShape(c, pc.kind, t.x + ox, t.y + (pc.h * U * k - h) * (odd ? 0 : 0.5f), w, h, pc.rot, pc.color, darker(pc.color), true);
            if (tr) c.restore();
        }

        /** Enfeites da figura completa (rosto, janela, macas, bandeiras...). Coordenadas no quadro. */
        void decorate(Canvas c, float t, long now) {
            BlockLogic.Piece top = null;
            for (int i = 0; i < fig.slots.length; i++) {
                BlockLogic.Piece s = fig.slots[i];
                if (s.kind == BlockLogic.CIRC && (top == null || s.y < top.y)) top = s;
            }
            switch (fig.anim) {
                case BlockLogic.A_FACE:
                case BlockLogic.A_SWIM:
                    if (top != null) face(c, bx + top.x * U, by + top.y * U, top.w * U / 2f, fig.anim == BlockLogic.A_SWIM);
                    break;
                case BlockLogic.A_LIGHT:
                    for (BlockLogic.Piece s : fig.slots) if (s.kind == BlockLogic.SQ) {
                        float x = bx + s.x * U, y = by + s.y * U;
                        p.setColor(0xFFFFE08A);
                        r.set(x - U * 1.4f, y - U * 1.3f, x - U * 0.3f, y - U * 0.2f);
                        c.drawRoundRect(r, U * 0.15f, U * 0.15f, p);
                        p.setColor(0xFFB98257);
                        r.set(x + U * 0.3f, y - U * 0.4f, x + U * 1.3f, y + U * 2f);
                        c.drawRoundRect(r, U * 0.2f, U * 0.2f, p);
                        if (rnd.nextInt(10) == 0) smoke(x + U * 1.3f, by + 1.6f * U);
                    }
                    break;
                case BlockLogic.A_APPLES:
                    if (top != null) {
                        float[][] ap = {{-1.2f, -0.6f}, {0.9f, -1.1f}, {0.2f, 0.4f}, {-0.5f, 1.2f}, {1.4f, 0.7f}};
                        for (int i = 0; i < ap.length; i++) {
                            float k = Math.min(1f, Math.max(0, (t - i * 0.15f) * 4));
                            p.setColor(0xFFE8494F);
                            c.drawCircle(bx + (top.x + ap[i][0]) * U, by + (top.y + ap[i][1]) * U, U * 0.38f * k, p);
                        }
                    }
                    break;
                case BlockLogic.A_SPRINKLES:
                    if (top != null) {
                        int[] cols = {0xFFF06A6A, 0xFF7EC3E8, 0xFFF8D25C, 0xFF7DBF77, 0xFFFFFFFF};
                        Random rr = new Random(3);
                        st.setStrokeWidth(U * 0.14f);
                        BlockLogic.Piece cream = null; // cupcake: granulado na cobertura (meia-lua)
                        for (BlockLogic.Piece s : fig.slots) if (s.kind == BlockLogic.SEMI) cream = s;
                        for (int i = 0; i < 12; i++) {
                            float x, y;
                            if (cream != null) {
                                double a = Math.PI + rr.nextDouble() * Math.PI;
                                float d = 0.25f + rr.nextFloat() * 0.6f;
                                x = bx + (cream.x + (float) Math.cos(a) * d * cream.w / 2f) * U;
                                y = by + (cream.y + cream.h / 2f + (float) Math.sin(a) * d * cream.h) * U;
                            } else {
                                double a = rr.nextDouble() * Math.PI * 2;
                                float d = rr.nextFloat() * top.w / 2f * 0.75f;
                                x = bx + (top.x + (float) Math.cos(a) * d) * U;
                                y = by + (top.y + (float) Math.sin(a) * d) * U;
                            }
                            st.setColor(cols[i % cols.length]);
                            float ang = rr.nextFloat() * 3f;
                            c.drawLine(x, y, x + (float) Math.cos(ang) * U * 0.3f, y + (float) Math.sin(ang) * U * 0.3f, st);
                        }
                    }
                    break;
                case BlockLogic.A_FLAGS:
                    for (BlockLogic.Piece s : fig.slots) if (s.kind == BlockLogic.TRI) {
                        float x = bx + s.x * U, y = by + (s.y - s.h / 2f) * U;
                        st.setColor(0xFF6E6A78);
                        st.setStrokeWidth(U * 0.1f);
                        c.drawLine(x, y, x, y - U * 1.4f, st);
                        float wv = (float) Math.sin(now / 150.0) * U * 0.15f;
                        Path fl = new Path();
                        fl.moveTo(x, y - U * 1.4f);
                        fl.lineTo(x + U * 1.0f, y - U * 1.15f + wv);
                        fl.lineTo(x, y - U * 0.9f);
                        fl.close();
                        p.setColor(0xFFF06A6A);
                        c.drawPath(fl, p);
                    }
                    break;
                case BlockLogic.A_DRIVE:
                    if (fig.name.equals("trator") && rnd.nextInt(4) == 0) {
                        for (BlockLogic.Piece s : fig.slots) if (s.kind == BlockLogic.RECT && s.w < 1f) smoke(bx + s.x * U, by + (s.y - s.h / 2f) * U);
                    }
                    for (BlockLogic.Piece s : fig.slots) if (s.kind == BlockLogic.CIRC) { // rodas girando
                        float x = bx + s.x * U, y = by + s.y * U, rad = s.w * U / 2f;
                        p.setColor(0xFFD6DEE3);
                        c.drawCircle(x, y, rad * 0.35f, p);
                        st.setColor(0xFFD6DEE3);
                        st.setStrokeWidth(rad * 0.12f);
                        float ang = t * 14;
                        for (int k = 0; k < 3; k++) {
                            double a = ang + k * Math.PI * 2 / 3;
                            c.drawLine(x, y, x + (float) Math.cos(a) * rad * 0.75f, y + (float) Math.sin(a) * rad * 0.75f, st);
                        }
                    }
                    break;
                case BlockLogic.A_GROW:
                    if (top != null && rnd.nextInt(6) == 0) sparkle(bx + top.x * U, by + top.y * U, 2, U * 3f);
                    break;
                case BlockLogic.A_FLUTTER:
                    if (fig.name.equals("joaninha")) { // anteninhas e carinha na cabeca
                        for (BlockLogic.Piece s : fig.slots) if (s.kind == BlockLogic.SEMI) {
                            float hx = bx + s.x * U, hy = by + (s.y - s.h / 2f) * U;
                            st.setColor(0xFF41414A);
                            st.setStrokeWidth(U * 0.12f);
                            float wob = (float) Math.sin(now / 120.0) * U * 0.15f;
                            c.drawLine(hx - U * 0.4f, hy + U * 0.1f, hx - U * 0.9f + wob, hy - U * 0.9f, st);
                            c.drawLine(hx + U * 0.4f, hy + U * 0.1f, hx + U * 0.9f + wob, hy - U * 0.9f, st);
                            p.setColor(0xFF41414A);
                            c.drawCircle(hx - U * 0.9f + wob, hy - U * 0.9f, U * 0.2f, p);
                            c.drawCircle(hx + U * 0.9f + wob, hy - U * 0.9f, U * 0.2f, p);
                            p.setColor(Theme.WHITE);
                            c.drawCircle(hx - U * 0.45f, hy + U * 0.75f, U * 0.18f, p);
                            c.drawCircle(hx + U * 0.45f, hy + U * 0.75f, U * 0.18f, p);
                        }
                    }
                    break;
                case BlockLogic.A_OWL: { // olhos que olham para os lados e piscam
                    boolean blink = (now / 140) % 12 == 0;
                    float look = (float) Math.sin(t * 2.5f);
                    for (BlockLogic.Piece s : fig.slots) if (s.kind == BlockLogic.CIRC && s.color == 0xFFFFFFFF) {
                        float ex = bx + s.x * U, ey = by + s.y * U, er = s.w * U / 2f;
                        if (blink) {
                            p.setColor(0xFFD3A57A);
                            c.drawCircle(ex, ey, er, p);
                            st.setColor(0xFF6B4A2E);
                            st.setStrokeWidth(U * 0.12f);
                            c.drawLine(ex - er * 0.7f, ey, ex + er * 0.7f, ey, st);
                        } else {
                            p.setColor(0xFF41414A);
                            c.drawCircle(ex + look * er * 0.35f, ey, er * 0.45f, p);
                            p.setColor(Theme.WHITE);
                            c.drawCircle(ex + look * er * 0.35f - er * 0.15f, ey - er * 0.15f, er * 0.13f, p);
                        }
                    }
                    break;
                }
                case BlockLogic.A_HELI: {
                    BlockLogic.Piece rotor = null, cab = null;
                    for (BlockLogic.Piece s : fig.slots) {
                        if (s.kind == BlockLogic.RECT && s.h < 1f && s.y < 4f && (rotor == null || s.w > rotor.w)) rotor = s;
                        if (s.kind == BlockLogic.CIRC) cab = s;
                    }
                    if (cab != null) { // janela da cabine
                        p.setColor(0xFFBFE6F7);
                        c.drawCircle(bx + (cab.x - cab.w * 0.12f) * U, by + (cab.y - cab.w * 0.1f) * U, cab.w * U * 0.26f, p);
                    }
                    if (rotor != null) { // helice girando (borrao)
                        float k = 0.45f + 0.55f * Math.abs((float) Math.cos(t * 26));
                        p.setColor(0x55FFFFFF);
                        r.set(bx + (rotor.x - rotor.w / 2f * k) * U, by + (rotor.y - 0.5f) * U, bx + (rotor.x + rotor.w / 2f * k) * U, by + (rotor.y + 0.5f) * U);
                        c.drawOval(r, p);
                    }
                    break;
                }
                case BlockLogic.A_RAIN: { // chuvinha: passa ao lado do guarda-chuva e para em cima dele
                    BlockLogic.Piece cano = null;
                    for (BlockLogic.Piece s : fig.slots) if (s.kind == BlockLogic.SEMI && s.rot == 0) cano = s;
                    st.setColor(0xFF7EC3E8);
                    st.setStrokeWidth(U * 0.14f);
                    for (int i = 0; i < 18; i++) {
                        float fx = ((i * 0.618f) % 1f) * 10f, fy = ((t * 0.9f + i * 0.37f) % 1f) * 11f - 1f;
                        if (cano != null && Math.abs(fx - cano.x) < cano.w / 2f && fy > cano.y - cano.h / 2f) continue;
                        float x = bx + fx * U, y = by + fy * U;
                        c.drawLine(x, y, x - U * 0.12f, y + U * 0.5f, st);
                    }
                    break;
                }
                case BlockLogic.A_WHALE: {
                    BlockLogic.Piece body = null;
                    for (BlockLogic.Piece s : fig.slots) if (s.kind == BlockLogic.SEMI && s.rot == 0) body = s;
                    if (body != null) {
                        float ex = bx + (body.x - body.w * 0.28f) * U, ey = by + (body.y + body.h * 0.15f) * U;
                        p.setColor(0xFF41414A);
                        c.drawCircle(ex, ey, U * 0.28f, p);
                        p.setColor(Theme.WHITE);
                        c.drawCircle(ex - U * 0.08f, ey - U * 0.08f, U * 0.09f, p);
                        // esguicho de agua
                        float sx = bx + (body.x - body.w * 0.12f) * U, sy = by + (body.y - body.h / 2f) * U;
                        float k = Math.min(1f, t * 1.5f);
                        p.setColor(0xFF7EC3E8);
                        for (int i = 0; i < 7; i++) {
                            float ph = ((t * 1.2f + i / 7f) % 1f);
                            float ang = (i - 3) * 0.28f;
                            float h = (float) Math.sin(ph * Math.PI) * U * 2.6f * k;
                            float x = sx + (float) Math.sin(ang) * ph * U * 1.8f, y = sy - h;
                            c.drawCircle(x, y, U * 0.18f * (1f - ph * 0.5f), p);
                        }
                    }
                    break;
                }
                case BlockLogic.A_BIRD: { // passarinho sai do buraco
                    BlockLogic.Piece hole = null;
                    for (BlockLogic.Piece s : fig.slots) if (s.kind == BlockLogic.CIRC && (hole == null || s.w < hole.w)) hole = s;
                    if (hole != null && t > 0.25f) {
                        float k = Math.min(1f, (t - 0.25f) * 3f);
                        float hx = bx + hole.x * U, hy = by + hole.y * U - k * U * 0.5f + (float) Math.sin(t * 9) * U * 0.08f;
                        float br = hole.w * U * 0.5f * k;
                        p.setColor(0xFFF8D25C);
                        c.drawCircle(hx, hy, br, p);
                        p.setColor(0xFF41414A);
                        c.drawCircle(hx + br * 0.25f, hy - br * 0.2f, br * 0.15f, p);
                        Path bk = new Path();
                        bk.moveTo(hx + br * 0.7f, hy - br * 0.05f);
                        bk.lineTo(hx + br * 1.35f, hy + br * 0.12f);
                        bk.lineTo(hx + br * 0.7f, hy + br * 0.3f);
                        bk.close();
                        p.setColor(0xFFF2A65A);
                        c.drawPath(bk, p);
                    }
                    break;
                }
                case BlockLogic.A_RAINBOW: // nuvens sorridentes
                    for (BlockLogic.Piece s : fig.slots) if (s.kind == BlockLogic.CIRC) face(c, bx + s.x * U, by + s.y * U, s.w * U / 2f, false);
                    break;
                case BlockLogic.A_DUCK:
                case BlockLogic.A_WALK:
                    if (fig.name.equals("girafa")) giraffeSpots(c);
                    if (top != null) face(c, bx + top.x * U + top.w * U * 0.45f, by + top.y * U, top.w * U / 2f, true);
                    break;
                case BlockLogic.A_SPIN:
                    for (BlockLogic.Piece s : fig.slots) if (s.kind == BlockLogic.CIRC) face(c, bx + s.x * U, by + s.y * U, s.w * U / 2f, false);
                    if (fig.name.equals("estrela")) face(c, bx + 5 * U, by + 5 * U, U * 1.6f, false);
                    break;
                case BlockLogic.A_SPOTS:
                    for (BlockLogic.Piece s : fig.slots) if (s.kind == BlockLogic.SEMI) {
                        float[][] sp = {{-0.32f, 0.1f, 0.12f}, {0.05f, -0.25f, 0.1f}, {0.33f, 0.15f, 0.11f}, {-0.05f, 0.3f, 0.08f}};
                        for (int i = 0; i < sp.length; i++) {
                            float k = Math.min(1f, Math.max(0, (t - 0.2f - i * 0.18f) * 5));
                            p.setColor(Theme.WHITE);
                            c.drawCircle(bx + (s.x + sp[i][0] * s.w) * U, by + (s.y + sp[i][1] * s.h) * U, Math.max(1, Math.round(sp[i][2] * s.w * U * k)), p);
                        }
                    }
                    break;
                case BlockLogic.A_ROBOT: {
                    BlockLogic.Piece head = null, body = null, ball = null;
                    for (BlockLogic.Piece s : fig.slots) {
                        if (s.kind == BlockLogic.SQ && (head == null || s.w < head.w)) head = s;
                        if (s.kind == BlockLogic.SQ && (body == null || s.w > body.w)) body = s;
                        if (s.kind == BlockLogic.CIRC) ball = s;
                    }
                    if (head != null) { // olhos que piscam e boca de grade
                        float hx = bx + head.x * U, hy = by + head.y * U, hs = head.w * U;
                        boolean blink = (now / 180) % 9 == 0;
                        p.setColor(0xFF7EE0F0);
                        if (blink) { r.set(hx - hs * 0.32f, hy - hs * 0.12f, hx - hs * 0.1f, hy - hs * 0.06f); c.drawRect(r, p); r.offset(hs * 0.42f, 0); c.drawRect(r, p); }
                        else { c.drawCircle(hx - hs * 0.21f, hy - hs * 0.1f, Math.round(hs * 0.12f), p); c.drawCircle(hx + hs * 0.21f, hy - hs * 0.1f, Math.round(hs * 0.12f), p); }
                        p.setColor(0xFF6E6A78);
                        r.set(hx - hs * 0.25f, hy + hs * 0.15f, hx + hs * 0.25f, hy + hs * 0.3f);
                        c.drawRoundRect(r, hs * 0.04f, hs * 0.04f, p);
                    }
                    if (body != null) { // botoes que acendem em sequencia
                        int[] cols = {0xFFF06A6A, 0xFFF8D25C, 0xFF7DBF77};
                        float bxx = bx + body.x * U, byy = by + body.y * U, bs = body.w * U;
                        int on = (int) (now / 200) % 3;
                        for (int i = 0; i < 3; i++) {
                            p.setColor(i == on ? cols[i] : darker(darker(cols[i])));
                            c.drawCircle(bxx + (i - 1) * bs * 0.25f, byy, Math.round(bs * 0.08f), p);
                        }
                    }
                    if (ball != null) { // antena brilhando
                        float g = 0.5f + 0.5f * (float) Math.sin(now / 90.0);
                        p.setColor(((int) (g * 140)) << 24 | 0xFFE08A);
                        c.drawCircle(bx + ball.x * U, by + ball.y * U, Math.round(ball.w * U * (0.7f + g * 0.3f)), p);
                    }
                    break;
                }
                case BlockLogic.A_CANDLE:
                    for (BlockLogic.Piece s : fig.slots) if (s.kind == BlockLogic.RECT && s.w < 1f) { // chama da vela
                        float fx = bx + s.x * U, fy = by + (s.y - s.h / 2f) * U - U * 0.45f;
                        float fl = 1f + 0.15f * (float) Math.sin(now / 60.0) + 0.1f * (float) Math.sin(now / 37.0);
                        p.setColor(0x55FFD45C);
                        c.drawCircle(fx, fy, Math.round(U * 0.7f * fl), p);
                        p.setColor(0xFFF8A23C);
                        r.set(fx - U * 0.22f * fl, fy - U * 0.45f * fl, fx + U * 0.22f * fl, fy + U * 0.3f);
                        c.drawOval(r, p);
                        p.setColor(0xFFFFE08A);
                        r.set(fx - U * 0.1f, fy - U * 0.2f * fl, fx + U * 0.1f, fy + U * 0.22f);
                        c.drawOval(r, p);
                        if (rnd.nextInt(7) == 0) sparkle(fx, fy - U * 0.5f, 1, U * 1.2f);
                    }
                    break;
                default:
                    break;
            }
        }

        void face(Canvas c, float x, float y, float rad, boolean sideways) {
            p.setColor(0xFF41414A);
            float ex = sideways ? -rad * 0.35f : rad * 0.32f;
            if (sideways) {
                c.drawCircle(x + ex, y - rad * 0.2f, rad * 0.12f, p);
            } else {
                c.drawCircle(x - ex, y - rad * 0.12f, rad * 0.11f, p);
                c.drawCircle(x + ex, y - rad * 0.12f, rad * 0.11f, p);
                st.setColor(0xFF41414A);
                st.setStrokeWidth(rad * 0.07f);
                r.set(x - rad * 0.28f, y - rad * 0.05f, x + rad * 0.28f, y + rad * 0.35f);
                c.drawArc(r, 20, 140, false, st);
                p.setColor(0x66F08A7E);
                c.drawCircle(x - rad * 0.55f, y + rad * 0.15f, rad * 0.14f, p);
                c.drawCircle(x + rad * 0.55f, y + rad * 0.15f, rad * 0.14f, p);
            }
            p.setColor(Theme.WHITE);
        }

        /** Girafa completa: manchinhas no corpo/pescoco e dois chifrinhos na cabeca. */
        void giraffeSpots(Canvas c) {
            p.setColor(0xFFC98A4B);
            for (BlockLogic.Piece s : fig.slots) {
                if (s.kind != BlockLogic.RECT || s.color != 0xFFF8D25C) continue;
                float[][] sp = s.w > s.h ? new float[][]{{-0.3f, -0.15f}, {0.05f, 0.2f}, {0.3f, -0.2f}} : new float[][]{{0f, -0.3f}, {0f, 0.05f}, {0f, 0.35f}};
                for (float[] q : sp) c.drawCircle(bx + (s.x + q[0] * s.w) * U, by + (s.y + q[1] * s.h) * U, U * 0.28f, p);
            }
            for (BlockLogic.Piece s : fig.slots) if (s.kind == BlockLogic.CIRC) {
                float hx = bx + s.x * U, hy = by + (s.y - s.w / 2f) * U;
                st.setColor(0xFFB98257);
                st.setStrokeWidth(U * 0.14f);
                c.drawLine(hx - U * 0.35f, hy + U * 0.15f, hx - U * 0.45f, hy - U * 0.45f, st);
                c.drawLine(hx + U * 0.25f, hy + U * 0.15f, hx + U * 0.25f, hy - U * 0.45f, st);
                p.setColor(0xFFB98257);
                c.drawCircle(hx - U * 0.45f, hy - U * 0.5f, U * 0.16f, p);
                c.drawCircle(hx + U * 0.25f, hy - U * 0.5f, U * 0.16f, p);
                p.setColor(0xFFC98A4B);
            }
        }

        void waves(Canvas c, long now) {
            st.setColor(0xFF7EC3E8);
            st.setStrokeWidth(U * 0.25f);
            float y = by + 9.2f * U, off = (now % 1200) / 1200f * U * 2;
            for (float x = bx - U * 2 + off; x < bx + S; x += U * 2) {
                r.set(x, y - U * 0.5f, x + U * 2, y + U * 0.5f);
                c.drawArc(r, 0, 180, false, st);
            }
        }

        void flame(long now) {
            for (int i = 0; i < 2; i++) {
                Bit b = new Bit();
                b.kind = 2;
                b.x = bx + 5 * U + (rnd.nextFloat() - 0.5f) * U; b.y = by + 8.5f * U;
                b.vx = (rnd.nextFloat() - 0.5f) * U * 2; b.vy = U * (6 + rnd.nextFloat() * 4);
                b.max = b.life = 0.5f;
                b.size = U * (0.25f + rnd.nextFloat() * 0.2f);
                b.color = rnd.nextBoolean() ? 0xFFF8D25C : 0xFFF2A65A;
                bits.add(b);
            }
        }

        void bubble(float x, float y) {
            Bit b = new Bit();
            b.kind = 3;
            b.x = x; b.y = y; b.vy = -U * 2; b.vx = 0;
            b.max = b.life = 1.2f;
            b.size = U * (0.15f + rnd.nextFloat() * 0.15f);
            bits.add(b);
        }

        void smoke(float x, float y) {
            Bit b = new Bit();
            b.kind = 4;
            b.x = x; b.y = y; b.vy = -U * 1.5f; b.vx = U * 0.4f;
            b.max = b.life = 1.6f;
            b.size = U * 0.35f;
            bits.add(b);
        }

        // ---- construir

        void drawBuild(Canvas c, long now, float dt) {
            // chao e bandeja
            p.setColor(0xFFE9C9A0);
            c.drawRect(railW, floorY, W, H, p);
            p.setColor(0xFFD8B086);
            c.drawRect(railW, floorY - 3, W, floorY, p);
            p.setColor(0x55FFFFFF);
            r.set(buildX1 + U2 * 0.2f, H * 0.02f, W - U2 * 0.15f, H * 0.8f);
            c.drawRoundRect(r, U2 * 0.4f, U2 * 0.4f, p);
            boolean full = blocks.size() >= 30;
            for (int i = 0; i < kinds.length; i++) {
                float[] k = kinds[i];
                float s = Math.min(1f, 1.5f / Math.max(k[1], k[2]));
                int col = full ? Theme.GREY : (int) k[3];
                drawShape(c, (int) k[0], kTrayX, kindY(i), k[1] * U2 * s, k[2] * U2 * s, 0, col, darker(col), true);
            }
            // botao do vento
            p.setColor(blocks.isEmpty() ? Theme.GREY_DARK : 0xFF5E9AC4);
            c.drawCircle(kTrayX, kBtnY + U2 * 0.08f, U2 * 0.75f, p);
            p.setColor(blocks.isEmpty() ? Theme.GREY : 0xFF7EC3E8);
            c.drawCircle(kTrayX, kBtnY, U2 * 0.75f, p);
            st.setColor(Theme.WHITE);
            st.setStrokeWidth(U2 * 0.1f);
            for (int i = 0; i < 3; i++) {
                float y = kBtnY + (i - 1) * U2 * 0.25f, x0 = kTrayX - U2 * 0.45f, x1 = kTrayX + U2 * (0.25f - i * 0.1f);
                c.drawLine(x0, y, x1, y, st);
                r.set(x1 - U2 * 0.12f, y - U2 * 0.24f, x1 + U2 * 0.12f, y);
                c.drawArc(r, 90, -270, false, st);
            }

            if (tumbling) {
                float t = (now - tumbleAt) / 1000f;
                for (int i = 0; i < blocks.size() && i < tumble.size(); i++) {
                    BlockLogic.Block b = blocks.get(i);
                    float[] m = tumble.get(i);
                    m[1] += U2 * 25 * dt;
                    b.x += m[0] * dt;
                    b.bottom += m[1] * dt;
                    m[2] += m[3] * dt;
                    c.save();
                    c.rotate(m[2], b.x, b.bottom - b.h / 2f);
                    drawBlock(c, b);
                    c.restore();
                }
                if (t > 1.4f) { tumbling = false; blocks.clear(); vy.clear(); squash.clear(); }
                return;
            }
            squash.keySet().retainAll(blocks); // bloco tirado da torre nao deixa animacao pendurada
            // queda com gravidade ate o lugar certo
            for (BlockLogic.Block b : blocks) {
                Float v = vy.get(b);
                float sp = v == null ? 0 : v;
                if (b.bottom < b.rest - 0.5f) {
                    sp += U2 * 30 * dt;
                    b.bottom = Math.min(b.rest, b.bottom + sp * dt);
                    if (b.bottom >= b.rest) { land(b, sp); sp = 0; }
                    vy.put(b, sp);
                } else if (b.bottom > b.rest + 0.5f) { // subiu (outro bloco entrou embaixo): encaixa direto
                    b.bottom = b.rest;
                }
                drawBlock(c, b);
            }
            if (dragB != null) {
                // sombrinha de onde vai cair
                p.setColor(0x22000000);
                r.set(dragB.x - dragB.w / 2f, floorY - U2 * 0.12f, dragB.x + dragB.w / 2f, floorY + U2 * 0.12f);
                c.drawOval(r, p);
                drawBlock(c, dragB);
            }
        }

        void land(BlockLogic.Block b, float speed) {
            if (speed > U2 * 4) squash.put(b, Math.min(1f, speed / (U2 * 20)));
            if (speed > U2 * 2) {
                sfx(S_TOC, Math.min(1f, 0.3f + speed / (U2 * 25)), 0.9f + rnd.nextFloat() * 0.2f);
                for (int i = 0; i < 4; i++) {
                    Bit d = new Bit();
                    d.kind = 1;
                    d.x = b.x + (i < 2 ? -1 : 1) * b.w / 2f; d.y = b.bottom;
                    d.vx = (i < 2 ? -1 : 1) * U2 * (1 + rnd.nextFloat()); d.vy = -U2 * rnd.nextFloat();
                    d.max = d.life = 0.35f;
                    d.size = U2 * 0.1f;
                    d.color = 0xFFF3E6D6;
                    bits.add(d);
                }
            }
            long now = SystemClock.uptimeMillis();
            if (BlockLogic.towerHeight(blocks, floorY) > H * 0.6f && now > towerCheer) { // torre bem alta!
                towerCheer = now + 8000;
                sfx(S_BRILHO, 0.9f, 1f);
                sparkle(b.x, b.top(), 10, U2 * 2);
            }
        }

        void drawBlock(Canvas c, BlockLogic.Block b) {
            // a caixa ja girada tem w x h; a forma base e (w,h) no giro 0 -> desfaz a troca para desenhar
            float bw = (b.rot & 1) == 1 ? b.h : b.w, bh = (b.rot & 1) == 1 ? b.w : b.h;
            Float sq = squash.get(b);
            if (sq != null) { // achata um pouquinho ao bater no chao/bloco e volta
                float q = sq, a = (float) Math.sin((1f - q) * Math.PI * 3) * q * 0.14f;
                float fx = 1f + a, fy = 1f - a;
                boolean odd = (b.rot & 1) == 1;
                float w = bw * (odd ? fy : fx), h = bh * (odd ? fx : fy);
                float hh = odd ? w : h; // altura na tela
                drawShape(c, b.kind, b.x, b.bottom - hh / 2f, w, h, b.rot, b.color, darker(b.color), true);
                q -= 0.05f;
                if (q <= 0) squash.remove(b); else squash.put(b, q);
                return;
            }
            drawShape(c, b.kind, b.x, b.bottom - b.h / 2f, bw, bh, b.rot, b.color, darker(b.color), true);
        }

        void drawBits(Canvas c, float dt) {
            for (int i = bits.size() - 1; i >= 0; i--) {
                Bit b = bits.get(i);
                b.life -= dt;
                if (b.life <= 0) { bits.remove(i); continue; }
                float a = Math.min(1f, b.life / (b.max * 0.4f));
                if (b.kind == 0) { b.vy += U * 14 * dt; b.rot += b.vr * dt; }
                else if (b.kind == 1 || b.kind == 2) { b.vy += (b.kind == 1 ? U2 * 6 : 0) * dt; }
                b.x += b.vx * dt;
                b.y += b.vy * dt;
                switch (b.kind) {
                    case 0:
                        c.save();
                        c.rotate(b.rot, b.x, b.y);
                        p.setColor(b.color);
                        c.drawRect(b.x - b.size, b.y - b.size * 0.6f, b.x + b.size, b.y + b.size * 0.6f, p);
                        c.restore();
                        break;
                    case 6: { // anel do encaixe
                        float f = 1f - b.life / b.max;
                        st.setColor((b.color & 0xFFFFFF) | ((int) ((1f - f) * 200) << 24));
                        st.setStrokeWidth(Math.max(2f, U * 0.18f * (1f - f)));
                        c.drawCircle(b.x, b.y, Math.round(b.size * (0.7f + f * 0.9f)), st);
                        break;
                    }
                    case 3:
                        st.setColor(0xAAFFFFFF);
                        st.setStrokeWidth(b.size * 0.25f);
                        c.drawCircle(b.x, b.y, Math.round(b.size), st);
                        break;
                    case 4:
                        p.setColor(((int) (a * 120)) << 24 | 0xFFFFFF);
                        c.drawCircle(b.x, b.y, Math.round(b.size * (2 - a)), p);
                        break;
                    case 5:
                        p.setColor((b.color & 0xFFFFFF) | ((int) (a * 255) << 24));
                        c.save();
                        c.translate(b.x, b.y);
                        c.drawPath(spark(Math.round(b.size)), p);
                        c.restore();
                        break;
                    default:
                        p.setColor((b.color & 0xFFFFFF) | ((int) (a * 255) << 24));
                        c.drawCircle(b.x, b.y, Math.max(1, Math.round(b.size)), p);
                }
            }
        }

        // ------------------------------------------------------------------ formas

        /**
         * Desenha uma forma centrada em (cx, cy). w,h = tamanho em px no giro 0; rot = quartos de volta.
         * relief: sombra mais escura embaixo (cara de bloco de madeira). Sem relief e com dark != 0: vaga
         * (preenchida com color e contornada com dark).
         */
        void drawShape(Canvas c, int kind, float cx, float cy, float w, float h, int rot, int color, int dark, boolean relief) {
            float bw = (rot & 1) == 1 ? h : w, bh = (rot & 1) == 1 ? w : h;
            if (relief) {
                float drop = Math.max(2f, Math.min(bw, bh) * 0.08f);
                p.setColor(dark);
                shape(c, kind, cx, cy + drop, w, h, rot, p);
            }
            p.setColor(color);
            shape(c, kind, cx, cy, w, h, rot, p);
            if (!relief && dark != 0) {
                st.setColor(dark);
                st.setStrokeWidth(Math.max(2f, U * 0.08f));
                shape(c, kind, cx, cy, w, h, rot, st);
            }
        }

        void shape(Canvas c, int kind, float cx, float cy, float w, float h, int rot, Paint paint) {
            float bw = (rot & 1) == 1 ? h : w, bh = (rot & 1) == 1 ? w : h;
            switch (kind) {
                case BlockLogic.SQ:
                case BlockLogic.RECT: {
                    float rad = Math.min(bw, bh) * 0.12f;
                    r.set(cx - bw / 2f, cy - bh / 2f, cx + bw / 2f, cy + bh / 2f);
                    c.drawRoundRect(r, rad, rad, paint);
                    break;
                }
                case BlockLogic.CIRC:
                    c.drawCircle(cx, cy, Math.round(w / 2f), paint);
                    break;
                case BlockLogic.TRI:
                    c.save();
                    c.translate(cx, cy);
                    if (rot != 0) c.rotate(rot * 90);
                    c.drawPath(tri(Math.round(w), Math.round(h)), paint);
                    c.restore();
                    break;
                default: // semicirculo: lado reto embaixo no giro 0
                    c.save();
                    c.translate(cx, cy);
                    if (rot != 0) c.rotate(rot * 90);
                    r.set(-w / 2f, -h / 2f, w / 2f, h * 1.5f);
                    c.drawArc(r, 180, 180, true, paint);
                    c.restore();
            }
        }

        Path tri(int w, int h) {
            long key = ((long) w << 32) | (h & 0xffffffffL);
            Path pa = paths.get(key);
            if (pa != null) return pa;
            pa = new Path();
            float rr = Math.min(w, h) * 0.08f;
            pa.moveTo(-w / 2f + rr, h / 2f);
            pa.lineTo(w / 2f - rr, h / 2f);
            pa.lineTo(0, -h / 2f + rr);
            pa.close();
            if (paths.size() > 200) paths.clear();
            paths.put(key, pa);
            return pa;
        }

        Path spark(int s) {
            long key = (99L << 32) | s;
            Path pa = paths.get(key);
            if (pa != null) return pa;
            pa = new Path();
            pa.moveTo(0, -s);
            pa.quadTo(0, 0, s, 0);
            pa.quadTo(0, 0, 0, s);
            pa.quadTo(0, 0, -s, 0);
            pa.quadTo(0, 0, 0, -s);
            pa.close();
            paths.put(key, pa);
            return pa;
        }

        int darker(int c) {
            int r0 = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
            if (r0 > 240 && g > 240 && b > 240) return 0xFFD6DEE3; // branco: borda cinza
            return 0xFF000000 | ((int) (r0 * 0.78f) << 16) | ((int) (g * 0.78f) << 8) | (int) (b * 0.78f);
        }
    }
}
