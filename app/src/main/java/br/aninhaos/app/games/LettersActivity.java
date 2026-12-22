package br.aninhaos.app.games;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import br.aninhaos.app.R;
import br.aninhaos.app.core.AppLog;
import br.aninhaos.app.core.Icons;
import br.aninhaos.app.core.KidActivity;
import br.aninhaos.app.core.Prefs;
import br.aninhaos.app.core.Screens;
import br.aninhaos.app.core.Theme;
import br.aninhaos.app.core.Voice;

/**
 * "Letras" (v0.8.0): primeiro contato com as letras, para ~2 anos. Sem texto para ler, sem erro, sem tempo.
 * Tres cantinhos (botoes a esquerda), conteudo e regras em {@link LetterLogic}:
 *  1. Letras: letra grande + figura que nasce dela. Chega dizendo "A, de abelha!"; tocar na letra diz o nome
 *     dela; tocar na figura diz a palavra e a figura ganha vida. Seta verde (ou deslizar) = proxima.
 *     Embaixo, a fileira das letras (toque pula direto para uma delas).
 *  2. Palavras: MAMAE, PAPAI, VOVO... (+ as da familia, ex.: o nome da crianca). Arrastar cada letra para a sombra igual; encaixou → diz a letra.
 *     Completo → le em silabas e inteiro ("Bo, la. Bola!"), festa, e vem o proximo nome.
 *  3. Baloes: figura + um balao por silaba. Estourar o balao que esta pulando diz a silaba e acende o
 *     pedaco da palavra; no fim diz a palavra inteira e a figura ganha vida.
 *  4. Sons (v0.10.0): o SOM de cada letra com uma cena que faz esse som ("A letra Z faz... zzzz!", a abelha voa).
 *     Tocar na letra diz nome + som ("Ze! Zzzz!"); tocar na cena repete o som e a cena se mexe (SoundArt).
 *     No cantinho Letras, tocar na letra tambem passa a dizer o nome e o som (quando a letra tem som).
 * As falas sao arquivos res/raw (voz gerada, ver scripts/make_letter_voices.py); a familia pode gravar
 * a propria voz por cima (core/Voice). Falas so depois de um toque da crianca, exceto a apresentacao.
 */
public class LettersActivity extends KidActivity {
    static final int LETRAS = 0, NOME = 1, BALOES = 2, SONS = 3, MODES = 4;
    private static final String PREFS = "aninha_jogos", K_MODE = "letras_modo", K_LETTER = "letras_letra",
            K_NAME = "letras_nome", K_SYL = "letras_silabas",
            K_SOUND = "letras_som";
    static final int S_POP = 0, S_BOING = 1, S_PLIM = 2, S_VITORIA = 3, S_BRILHO = 4, S_MIAU = 5, S_PATO = 6,
            S_VACA = 7, S_BUZINA = 8, S_TOC = 9, S_TOQUE = 10, S_GALINHA = 11, S_TAMBOR = 12, S_BOLHA = 13, S_FUU = 14,
            S_NHAM = 15, S_NOTA = 16, S_SURPRESA = 17;
    private static final int[] RAW = {R.raw.pet_pop, R.raw.emo_boing, R.raw.pet_plim, R.raw.som_vitoria, R.raw.emo_brilho,
            R.raw.pet_miau1, R.raw.bicho_pato, R.raw.bicho_vaca, R.raw.bloco_buzina, R.raw.bloco_toc, R.raw.som_toque,
            R.raw.bicho_galinha, R.raw.inst_tambor_0, R.raw.som_bolha, R.raw.bloco_fuu, R.raw.pet_nham, R.raw.nota_4,
            R.raw.emo_surpresa};
    private static final int[] COLORS = {0xFFF06A6A, 0xFF6FA9D8, 0xFFF2A65A, 0xFF7DBF77, 0xFFA88AD8, 0xFF3FB3A8, 0xFFF2B33D};

    /** QA pelo adb (AdminProvider letras_ver): abre num cantinho/item; -1 = nada. */
    public static volatile int qaMode = -1, qaItem = -1;
    /** QA pelo adb (letras_demo): completa sozinho o nome/baloes da tela para conferir a festa. */
    public static volatile boolean qaDemo;

    private SoundPool pool;
    private final int[] ids = new int[RAW.length];
    private Board board;

    @Override
    @SuppressWarnings("deprecation") // SoundPool.Builder so existe na API 21
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        pool = new SoundPool(5, AudioManager.STREAM_MUSIC, 0);
        for (int i = 0; i < RAW.length; i++) ids[i] = br.aninhaos.app.core.SoundLog.load(pool, this, RAW[i]);
        Screens.Frame f = Screens.kidFrame(this, 0xFFF08A9C, 0xFFC9657A);
        board = new Board(this);
        f.content.addView(board, Screens.match());
        ResetButton rb = ResetButton.addTo(f, this, 0xFFF08A9C, 0xFFC9657A, new Runnable() { // volta tudo para o comeco
            @Override
            public void run() { board.resetProgress(); }
        });
        rb.setInstant(true); // como nos Blocos: vale no toque (14/12, pedido da familia)
        setContentView(f.root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        board.running = true;
        int m = qaMode;
        if (m >= 0) { qaMode = -1; board.qaOpen(m, qaItem); qaItem = -1; }
        board.resumed();
        board.invalidate();
    }

    @Override
    protected void onPause() {
        board.running = false;
        Voice.get(this).stop();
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

    // ------------------------------------------------------------------------------------------------

    static final class Tile {
        char ch;
        int color, slot = -1, home;      // vaga ocupada; lugar na bandeja
        float homeX, homeY, x, y, fromX, fromY, toX, toY, t = 1f;
        float pop, wiggle, jump;
    }

    static final class Balloon {
        float x, y, phase, wiggle, inflate;
        int color;
        boolean popped;
    }

    final class Board extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint tx = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        final android.graphics.Path tri = new android.graphics.Path();
        final Random rnd = new Random();
        final LetterArt art = new LetterArt();
        final SoundArt sart = new SoundArt();
        final CatArt cat = new CatArt();
        final CatArt.Pose pose = new CatArt.Pose();
        /** Conteudo do idioma escolhido + palavras da familia (v0.9.0). */
        final boolean en = br.aninhaos.app.core.L.en();
        final LetterLogic.Content CT;
        final String sfxLang = en ? "_en" : "";
        final List<float[]> bits = new ArrayList<>(); // x, y, vx, vy, vida, max, tam, cor, giro
        boolean running;
        int mode;
        float W, H, railW, PX, PW;
        long last, lastTouch, enterAt;
        int seq;                                  // muda a cada troca: cancela falas encadeadas antigas
        boolean[] greeted = new boolean[MODES];

        // Sons
        int soundIdx;
        float soundIn = 1f, sceneAct;
        long sceneSfxAt = -1, actAt = -1;

        // Letras
        int letter;
        float letterIn = 1f, picAct, letterJump, letterWiggle, arrowPulse;
        int touches;
        float downX, downY;
        boolean swiping;

        // Nome
        int nameIdx;
        String word = "";
        boolean[] filled = new boolean[0];
        float[] slotX = new float[0], slotY = new float[0];
        float slotSz, tileSz;
        final List<Tile> tiles = new ArrayList<>();
        Tile drag;
        float dragDX, dragDY, moved;
        boolean nameDone;
        long nameDoneAt, waveAt = -1;

        // Baloes
        int sylIdx, nextBalloon;
        final List<Balloon> balloons = new ArrayList<>();
        boolean[] lit = new boolean[0];
        boolean sylDone;
        long sylDoneAt;

        Board(Context c) {
            super(c);
            s.setStyle(Paint.Style.STROKE);
            s.setStrokeCap(Paint.Cap.ROUND);
            s.setStrokeJoin(Paint.Join.ROUND);
            tx.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            tx.setTextAlign(Paint.Align.CENTER);
            br.aninhaos.app.core.Family fam = br.aninhaos.app.core.Family.get(c);
            CT = LetterLogic.content(en, fam.letterOrder(en), fam.words(en));
            SharedPreferences sp = prefs();
            mode = Math.max(0, Math.min(MODES - 1, sp.getInt(K_MODE, LETRAS)));
            letter = Math.max(0, Math.min(CT.letters.length - 1, sp.getInt(K_LETTER + sfxLang, 0)));
            nameIdx = Math.max(0, Math.min(CT.words.length - 1, sp.getInt(K_NAME + sfxLang, 0)));
            sylIdx = Math.max(0, Math.min(CT.syllables.length - 1, sp.getInt(K_SYL + sfxLang, 0)));
            soundIdx = Math.max(0, Math.min(CT.sounds.length - 1, sp.getInt(K_SOUND + sfxLang, 0)));
        }

        Voice voice() { return Voice.get(getContext()); }

        /** Fala e depois roda `then` (se a tela/item nao mudou nesse meio tempo). */
        void say(String clip, final Runnable then) {
            final int my = seq;
            voice().say(clip, then == null ? null : new Runnable() {
                @Override
                public void run() { if (my == seq && running) then.run(); }
            });
        }

        void save() {
            prefs().edit().putInt(K_MODE, mode).putInt(K_LETTER + sfxLang, letter).putInt(K_NAME + sfxLang, nameIdx).putInt(K_SYL + sfxLang, sylIdx)
                    .putInt(K_SOUND + sfxLang, soundIdx).apply();
        }

        /** Botao de recomecar: primeira letra, primeira palavra, primeiros baloes; o cantinho aberto recomeca com a apresentacao. */
        void resetProgress() {
            letter = 0;
            nameIdx = 0;
            sylIdx = 0;
            soundIdx = 0;
            greeted = new boolean[MODES];
            sfx(S_PLIM, 0.8f, 0.9f);
            if (W > 0) enterMode(true);
            save();
            AppLog.i("letras: recomecar (" + CT.letters[0].ch + " / " + CT.words[0] + " / " + CT.syllables[0].word + ")");
        }

        void qaOpen(int m, int item) {
            mode = Math.max(0, Math.min(MODES - 1, m));
            greeted[mode] = true;
            if (item >= 0) {
                if (mode == LETRAS) letter = item % CT.letters.length;
                else if (mode == NOME) nameIdx = item % CT.words.length;
                else if (mode == SONS) soundIdx = item % CT.sounds.length;
                else sylIdx = item % CT.syllables.length;
            }
            if (W > 0) enterMode(false);
        }

        void resumed() {
            if (W > 0 && word.length() == 0) enterMode(true);
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            W = w; H = h;
            railW = Math.min(w * 0.11f, h * 0.21f);
            PX = railW;
            PW = w - railW;
            enterMode(true);
        }

        void enterMode(boolean greet) {
            seq++;
            voice().stop();
            enterAt = SystemClock.uptimeMillis();
            lastTouch = enterAt;
            bits.clear();
            if (mode == LETRAS) startLetter(false);
            else if (mode == NOME) startName();
            else if (mode == SONS) startSound(false);
            else startSyllables();
            if (greet && !greeted[mode]) {
                greeted[mode] = true;
                final int m = mode;
                say(m == LETRAS ? "fala_letras" : m == NOME ? "fala_nome" : m == SONS ? "fala_sons" : "fala_baloes", new Runnable() {
                    @Override
                    public void run() {
                        if (m == LETRAS) say(CT.letters[letter].clipDe(), null);
                        else if (m == SONS) introSound();
                    }
                });
            } else if (mode == LETRAS) {
                say(CT.letters[letter].clipDe(), null);
            } else if (mode == SONS) {
                introSound();
            }
            save();
            AppLog.i("letras: cantinho " + mode);
        }

        // ---------------------------------------------------------------- letras

        void startLetter(boolean speak) {
            letterIn = 0f;
            picAct = 0f;
            touches = 0;
            arrowPulse = 0f;
            if (speak) {
                seq++;
                say(CT.letters[letter].clipDe(), null);
            }
            save();
        }

        void goLetter(int i) {
            if (i == letter) return;
            letter = i;
            sfx(S_PLIM, 0.6f, 1f);
            startLetter(true);
        }

        float cardCX() { return PX + PW * 0.29f; }

        float cardCY() { return H * 0.43f; }

        float cardH() { return H * 0.74f; }

        float picCX() { return PX + PW * 0.69f; }

        float picCY() { return H * 0.36f; }

        float picK() { return H * 0.25f; }

        float rowY() { return H * 0.91f; }

        float rowStep() { return Math.min(PW * 0.86f / CT.letters.length, H * 0.1f); }

        float rowX(int i) { return PX + PW / 2f + (i - (CT.letters.length - 1) / 2f) * rowStep(); }

        float arrowX() { return W - H * 0.10f; }

        float arrowY() { return H * 0.43f; }

        void letterDown(float x, float y) {
            LetterLogic.Letter L = CT.letters[letter];
            if (Math.abs(y - rowY()) < rowStep() * 0.7f) {
                int i = Math.round((x - rowX(0)) / rowStep());
                if (i >= 0 && i < CT.letters.length) { goLetter(i); return; }
            }
            if (Math.hypot(x - arrowX(), y - arrowY()) < H * 0.11f) { goLetter(LetterLogic.next(letter, CT.letters.length)); return; }
            float ch = cardH();
            if (Math.abs(x - cardCX()) < ch * 0.42f && Math.abs(y - cardCY()) < ch * 0.52f) {
                letterJump = 1f;
                touches++;
                sfx(S_TOC, 0.5f, 1.1f);
                seq++;
                final LetterLogic.Sound snd = LetterLogic.soundOf(CT.sounds, L.ch);
                say(L.clip(), snd == null ? null : new Runnable() { // nome + som juntos (v0.10.0)
                    @Override
                    public void run() { say(snd.clip(), null); }
                });
                return;
            }
            if (Math.abs(x - picCX()) < picK() * 1.1f && Math.abs(y - picCY()) < picK() * 1.35f) {
                touches++;
                touchPicture(L.picture);
            }
        }

        void touchPicture(final int pic) {
            picAct = 1f;
            seq++;
            say("palavra_" + LetterLogic.WORD_CLIP[pic], new Runnable() {
                @Override
                public void run() { pictureSound(pic); }
            });
            sparkle(picCX(), picCY(), 8);
        }

        void pictureSound(int pic) {
            switch (pic) {
                case LetterLogic.GATO: sfx(S_MIAU, 0.8f, 1f); break;
                case LetterLogic.PATO: sfx(S_PATO, 0.8f, 1f); break;
                case LetterLogic.VACA: sfx(S_VACA, 0.7f, 1f); break;
                case LetterLogic.NAVIO: sfx(S_BUZINA, 0.6f, 0.8f); break;
                case LetterLogic.BOLA: sfx(S_BOING, 0.7f, 1f); break;
                case LetterLogic.VAN: sfx(S_BUZINA, 0.6f, 1.1f); break;
                case LetterLogic.XILOFONE: sfx(S_NOTA, 0.7f, 1f); break;
                case LetterLogic.AGUAVIVA: case LetterLogic.TARTARUGA: sfx(S_BOLHA, 0.6f, 1f); break;
                case LetterLogic.CORUJA: case LetterLogic.RAINHA: case LetterLogic.ARCOIRIS: sfx(S_BRILHO, 0.6f, 1f); break;
                default: sfx(S_BRILHO, 0.5f, 1f); break;
            }
        }

        void drawLetters(Canvas c, long now, float dt) {
            LetterLogic.Letter L = CT.letters[letter];
            letterIn = Math.min(1f, letterIn + dt * 1.6f);
            picAct = Math.max(0f, picAct - dt * 0.28f);
            letterJump = Math.max(0f, letterJump - dt * 2.2f);
            float u = br.aninhaos.app.launcher.Opening.bounce(letterIn);
            // cartao da letra
            float ch = cardH(), cw = ch * 0.78f, cx = cardCX(), cy = cardCY();
            float jy = -(float) Math.sin(letterJump * Math.PI) * H * 0.06f;
            float dropY = (1f - u) * -H;
            p.setColor(0x18000000);
            r.set(cx - cw / 2f, cy - ch / 2f + H * 0.015f + dropY, cx + cw / 2f, cy + ch / 2f + H * 0.015f + dropY);
            c.drawRoundRect(r, H * 0.05f, H * 0.05f, p);
            p.setColor(0xFFFFFBF5);
            r.set(cx - cw / 2f, cy - ch / 2f + dropY, cx + cw / 2f, cy + ch / 2f + dropY);
            c.drawRoundRect(r, H * 0.05f, H * 0.05f, p);
            float wig = letterJump > 0 ? (float) Math.sin(letterJump * 20) * 6f * letterJump : (float) Math.sin(now / 900.0) * 2f;
            c.save();
            c.rotate(wig, cx, cy + dropY);
            glyph(c, String.valueOf(L.ch), cx, cy + dropY + jy, ch * 0.78f, L.color);
            c.restore();
            // figura: nasce da letra e vai para o lugar dela
            float pu = br.aninhaos.app.launcher.Opening.smooth(Math.max(0f, (letterIn - 0.35f) / 0.65f));
            if (pu > 0) {
                float px = cx + (picCX() - cx) * pu, py = cy + (picCY() - cy) * pu, k = picK() * (0.25f + 0.75f * pu);
                if (pu >= 1f) {
                    p.setColor(0x66FFFFFF);
                    c.drawCircle(px, py, k * 1.15f, p);
                }
                art.draw(c, L.picture, px, py, k, now, picAct);
                // a palavra embaixo, com a primeira letra na cor da letra (liga a figura a letra)
                if (pu >= 1f) drawWord(c, CT.pictureWord[L.picture], picCX(), H * 0.76f, H * 0.095f, L.color);
            }
            // seta para a proxima (pulsa depois de explorar)
            if (touches >= 2 || now - lastTouch > 7000) arrowPulse += dt;
            float pr = H * 0.085f * (1f + 0.08f * (float) Math.sin(arrowPulse * 6));
            p.setColor(0xFF5FAE55);
            c.drawCircle(arrowX(), arrowY() + H * 0.01f, pr, p);
            p.setColor(0xFF7DBF77);
            c.drawCircle(arrowX(), arrowY(), pr, p);
            Icons.draw(c, Icons.Kind.RIGHT, arrowX(), arrowY(), pr * 1.1f, Theme.WHITE, 0);
            // fileira de letras
            float st = rowStep();
            tx.setTextSize(st * 0.62f);
            for (int i = 0; i < CT.letters.length; i++) {
                float x = rowX(i), y = rowY();
                boolean cur = i == letter;
                p.setColor(cur ? CT.letters[i].color : 0x55FFFFFF);
                c.drawCircle(x, y, st * (cur ? 0.48f : 0.40f), p);
                tx.setColor(cur ? Theme.WHITE : 0xFF8A8A94);
                c.drawText(String.valueOf(CT.letters[i].ch), x, baseline(y), tx);
            }
        }

        void drawWord(Canvas c, String w, float cx, float cy, float size, int firstColor) {
            tx.setTextSize(size);
            float total = tx.measureText(w);
            float x = cx - total / 2f;
            for (int i = 0; i < w.length(); i++) {
                String ch = String.valueOf(w.charAt(i));
                float cwid = tx.measureText(ch);
                tx.setColor(i == 0 ? firstColor : 0xFF6E6E78);
                c.drawText(ch, x + cwid / 2f, baseline(cy), tx);
                x += cwid;
            }
        }

        float baseline(float cy) {
            Paint.FontMetrics fm = tx.getFontMetrics();
            return cy - (fm.ascent + fm.descent) / 2f;
        }

        /** Letra grande com contorno branco e sombra. */
        void glyph(Canvas c, String ch, float cx, float cy, float size, int color) {
            tx.setTextSize(size);
            float by = baseline(cy);
            tx.setStyle(Paint.Style.FILL);
            tx.setColor(0x22000000);
            c.drawText(ch, cx + size * 0.025f, by + size * 0.035f, tx);
            tx.setStyle(Paint.Style.STROKE);
            tx.setStrokeJoin(Paint.Join.ROUND);
            tx.setStrokeWidth(size * 0.07f);
            tx.setColor(Theme.WHITE);
            c.drawText(ch, cx, by, tx);
            tx.setStyle(Paint.Style.FILL);
            tx.setColor(color);
            c.drawText(ch, cx, by, tx);
        }

        // ---------------------------------------------------------------- sons (v0.10.0)

        void startSound(boolean speak) {
            soundIn = 0f;
            sceneAct = 0f;
            sceneSfxAt = -1;
            actAt = -1;
            touches = 0;
            arrowPulse = 0f;
            if (speak) {
                seq++;
                introSound();
            }
            save();
        }

        /** "A letra Z faz... zzzz!" e a cena toca junto. */
        void introSound() {
            final LetterLogic.Sound sd = CT.sounds[soundIdx];
            sceneAct = 0.25f;
            actAt = SystemClock.uptimeMillis() + 1950; // a cena "faz" o som junto com o fim da frase
            say(sd.clipFaz(), new Runnable() {
                @Override
                public void run() { sceneSfx(sd.scene); }
            });
        }

        void goSound(int i) {
            if (i == soundIdx) return;
            soundIdx = i;
            sfx(S_PLIM, 0.6f, 1f);
            startSound(true);
        }

        float soundRowStep() { return Math.min(PW * 0.86f / CT.sounds.length, H * 0.1f); }

        float soundRowX(int i) { return PX + PW / 2f + (i - (CT.sounds.length - 1) / 2f) * soundRowStep(); }

        void soundDown(float x, float y) {
            final LetterLogic.Sound sd = CT.sounds[soundIdx];
            if (Math.abs(y - rowY()) < soundRowStep() * 0.7f) {
                int i = Math.round((x - soundRowX(0)) / soundRowStep());
                if (i >= 0 && i < CT.sounds.length) { goSound(i); return; }
            }
            if (Math.hypot(x - arrowX(), y - arrowY()) < H * 0.11f) { goSound(LetterLogic.next(soundIdx, CT.sounds.length)); return; }
            float ch = cardH();
            if (Math.abs(x - cardCX()) < ch * 0.42f && Math.abs(y - cardCY()) < ch * 0.52f) { // nome + som
                letterJump = 1f;
                touches++;
                sfx(S_TOC, 0.5f, 1.1f);
                seq++;
                say(LetterLogic.letterClip(sd.ch), new Runnable() {
                    @Override
                    public void run() { sceneAct = 1f; actAt = -1; say(sd.clip(), null); }
                });
                return;
            }
            if (Math.abs(x - picCX()) < picK() * 1.2f && Math.abs(y - picCY()) < picK() * 1.35f) { // so o som + cena
                touches++;
                sceneAct = 1f;
                actAt = -1;
                seq++;
                say(sd.clip(), new Runnable() {
                    @Override
                    public void run() { sceneSfx(sd.scene); }
                });
                sparkle(picCX(), picCY(), 6);
            }
        }

        /** Efeito de verdade depois da fala (quando a cena tem um). */
        void sceneSfx(int scene) {
            switch (scene) {
                case LetterLogic.SC_GALINHA: sfx(S_GALINHA, 0.7f, 1f); break;
                case LetterLogic.SC_TAMBOR: sfx(S_TAMBOR, 0.8f, 1f); sceneSfxAt = SystemClock.uptimeMillis() + 260; break;
                case LetterLogic.SC_PEIXE: sfx(S_BOLHA, 0.7f, 1f); break;
                case LetterLogic.SC_VELA: sfx(S_FUU, 0.6f, 1f); break;
                case LetterLogic.SC_VENTILADOR: sfx(S_FUU, 0.4f, 1.3f); break;
                case LetterLogic.SC_GOSTOSO: sfx(S_NHAM, 0.7f, 1f); break;
                case LetterLogic.SC_CANTAR: sfx(S_NOTA, 0.6f, 1f); break;
                case LetterLogic.SC_SURPRESA: sfx(S_SURPRESA, 0.6f, 1f); break;
                case LetterLogic.SC_BALAO: sfx(S_POP, 0.9f, 0.8f); break;
                case LetterLogic.SC_PIPOCA: sfx(S_POP, 0.7f, 1.2f); sceneSfxAt = SystemClock.uptimeMillis() + 220; break;
                case LetterLogic.SC_RELOGIO: sfx(S_TOC, 0.6f, 1.2f); sceneSfxAt = SystemClock.uptimeMillis() + 500; break;
                default: break;
            }
            boolean timeline = scene == LetterLogic.SC_ESPIRRO || scene == LetterLogic.SC_BALAO || scene == LetterLogic.SC_VELA
                    || scene == LetterLogic.SC_FREADA; // cenas com comeco-meio-fim: nao recomecam no efeito
            if (!timeline && sceneAct < 0.6f) sceneAct = 0.9f;
        }

        void drawSounds(Canvas c, long now, float dt) {
            LetterLogic.Sound sd = CT.sounds[soundIdx];
            if (sceneSfxAt > 0 && now >= sceneSfxAt) { // segunda batida (dum-DUM, poc-POC, tic-TAC)
                sceneSfxAt = -1;
                if (sd.scene == LetterLogic.SC_TAMBOR) sfx(S_TAMBOR, 0.8f, 0.85f);
                else if (sd.scene == LetterLogic.SC_PIPOCA) sfx(S_POP, 0.7f, 1.35f);
                else if (sd.scene == LetterLogic.SC_RELOGIO) sfx(S_TOC, 0.6f, 0.95f);
            }
            if (actAt > 0 && now >= actAt) { actAt = -1; sceneAct = 1f; }
            soundIn = Math.min(1f, soundIn + dt * 1.6f);
            sceneAct = Math.max(0f, sceneAct - dt * 0.3f);
            letterJump = Math.max(0f, letterJump - dt * 2.2f);
            float u = br.aninhaos.app.launcher.Opening.bounce(soundIn);
            float ch = cardH(), cw = ch * 0.78f, cx = cardCX(), cy = cardCY();
            float jy = -(float) Math.sin(letterJump * Math.PI) * H * 0.06f;
            float dropY = (1f - u) * -H;
            p.setColor(0x18000000);
            r.set(cx - cw / 2f, cy - ch / 2f + H * 0.015f + dropY, cx + cw / 2f, cy + ch / 2f + H * 0.015f + dropY);
            c.drawRoundRect(r, H * 0.05f, H * 0.05f, p);
            p.setColor(0xFFFFFBF5);
            r.set(cx - cw / 2f, cy - ch / 2f + dropY, cx + cw / 2f, cy + ch / 2f + dropY);
            c.drawRoundRect(r, H * 0.05f, H * 0.05f, p);
            float wig = letterJump > 0 ? (float) Math.sin(letterJump * 20) * 6f * letterJump
                    : (float) Math.sin(now / 900.0) * 2f + (sceneAct > 0.3f ? (float) Math.sin(now / 60.0) * 3f * sceneAct : 0f);
            c.save();
            c.rotate(wig, cx, cy + dropY);
            glyph(c, String.valueOf(sd.ch), cx, cy + dropY + jy, ch * 0.78f, sd.color);
            c.restore();
            // cena (entra junto com a letra)
            float pu = br.aninhaos.app.launcher.Opening.smooth(Math.max(0f, (soundIn - 0.35f) / 0.65f));
            if (pu > 0) {
                float px = picCX(), py = picCY() + (1f - pu) * H * 0.3f, k = picK() * (0.4f + 0.6f * pu);
                p.setColor(0x66FFFFFF);
                c.drawCircle(px, py, k * 1.15f, p);
                sart.draw(c, sd.scene, px, py, k, now, sceneAct);
                if (pu >= 1f) {
                    float bump = 1f + 0.12f * sceneAct * (float) Math.abs(Math.sin(now / 120.0));
                    drawWord(c, sd.text, picCX(), H * 0.76f, H * 0.085f * bump, sd.color);
                }
            }
            // seta e fileira (igual ao cantinho Letras)
            if (touches >= 2 || now - lastTouch > 7000) arrowPulse += dt;
            float pr = H * 0.085f * (1f + 0.08f * (float) Math.sin(arrowPulse * 6));
            p.setColor(0xFF5FAE55);
            c.drawCircle(arrowX(), arrowY() + H * 0.01f, pr, p);
            p.setColor(0xFF7DBF77);
            c.drawCircle(arrowX(), arrowY(), pr, p);
            Icons.draw(c, Icons.Kind.RIGHT, arrowX(), arrowY(), pr * 1.1f, Theme.WHITE, 0);
            float st = soundRowStep();
            tx.setTextSize(st * 0.62f);
            for (int i = 0; i < CT.sounds.length; i++) {
                float x = soundRowX(i), y = rowY();
                boolean cur = i == soundIdx;
                p.setColor(cur ? CT.sounds[i].color : 0x55FFFFFF);
                c.drawCircle(x, y, st * (cur ? 0.48f : 0.40f), p);
                tx.setColor(cur ? Theme.WHITE : 0xFF8A8A94);
                c.drawText(String.valueOf(CT.sounds[i].ch), x, baseline(y), tx);
            }
        }

        // ---------------------------------------------------------------- meu nome

        void startName() {
            word = CT.words[nameIdx];
            int n = word.length();
            filled = new boolean[n];
            slotX = new float[n];
            slotY = new float[n];
            nameDone = false;
            waveAt = -1;
            drag = null;
            slotSz = Math.min(PW * 0.84f / n, H * 0.30f);
            float gap = slotSz * 0.08f;
            float x0 = PX + PW / 2f - (n * slotSz + (n - 1) * gap) / 2f + slotSz / 2f;
            for (int i = 0; i < n; i++) { slotX[i] = x0 + i * (slotSz + gap); slotY[i] = H * 0.36f; }
            tiles.clear();
            tileSz = slotSz * 0.86f;
            int[] order = LetterLogic.trayOrder(word, rnd);
            float tg = tileSz * 0.25f;
            float tx0 = PX + PW / 2f - (n * tileSz + (n - 1) * tg) / 2f + tileSz / 2f;
            for (int k = 0; k < n; k++) {
                Tile t = new Tile();
                t.ch = word.charAt(order[k]);
                t.color = COLORS[(order[k] + nameIdx * 2) % COLORS.length];
                t.home = k;
                t.homeX = tx0 + k * (tileSz + tg);
                t.homeY = H * 0.80f;
                t.x = t.homeX;
                t.y = H + tileSz;                       // entram de baixo, quicando, uma a uma
                t.fromX = t.homeX; t.fromY = t.y; t.toX = t.homeX; t.toY = t.homeY;
                t.t = -0.15f * k;
                tiles.add(t);
            }
            save();
        }

        Tile tileAt(float x, float y) {
            for (int i = tiles.size() - 1; i >= 0; i--) {
                Tile t = tiles.get(i);
                if (Math.abs(x - t.x) < tileSz * 0.6f && Math.abs(y - t.y) < tileSz * 0.6f) return t;
            }
            return null;
        }

        void nameDown(float x, float y) {
            if (nameDone) return;
            Tile t = tileAt(x, y);
            if (t == null) {
                for (int i = 0; i < word.length(); i++) { // tocar numa vaga ja preenchida: diz a letra
                    if (filled[i] && Math.abs(x - slotX[i]) < slotSz / 2f && Math.abs(y - slotY[i]) < slotSz / 2f) {
                        seq++;
                        say(LetterLogic.letterClip(word.charAt(i)), null);
                        for (Tile tt : tiles) if (tt.slot == i) tt.jump = 1f;
                    }
                }
                return;
            }
            if (t.slot >= 0) { seq++; say(LetterLogic.letterClip(t.ch), null); t.jump = 1f; return; }
            drag = t;
            dragDX = t.x - x;
            dragDY = t.y - y;
            moved = 0;
            tiles.remove(t);
            tiles.add(t); // por cima
            sfx(S_TOQUE, 0.4f, 1.2f);
        }

        void nameMove(float x, float y) {
            if (drag == null) return;
            drag.x = x + dragDX;
            drag.y = y + dragDY;
            drag.t = 1f;
        }

        void nameUp() {
            Tile t = drag;
            drag = null;
            if (t == null) return;
            if (moved < H * 0.03f) { // so tocou: diz a letra e pula
                seq++;
                say(LetterLogic.letterClip(t.ch), null);
                t.jump = 1f;
                t.fromX = t.x; t.fromY = t.y; t.toX = t.homeX; t.toY = t.homeY; t.t = 0f;
                return;
            }
            int slot = LetterLogic.slotFor(word, filled, t.ch, slotX, slotY, t.x, t.y, slotSz * 0.75f);
            if (slot >= 0) {
                filled[slot] = true;
                t.slot = slot;
                t.fromX = t.x; t.fromY = t.y; t.toX = slotX[slot]; t.toY = slotY[slot]; t.t = 0f;
                t.pop = 1f;
                sfx(S_POP, 0.7f, 1f);
                sparkle(slotX[slot], slotY[slot], 8);
                seq++;
                if (LetterLogic.complete(filled)) {
                    final int my = nameIdx;
                    say(LetterLogic.letterClip(t.ch), new Runnable() {
                        @Override
                        public void run() { if (my == nameIdx) finishName(); }
                    });
                } else {
                    say(LetterLogic.letterClip(t.ch), null);
                }
            } else {
                t.wiggle = 1f;
                t.fromX = t.x; t.fromY = t.y; t.toX = t.homeX; t.toY = t.homeY; t.t = 0f;
                sfx(S_BOING, 0.35f, 1.2f);
            }
        }

        void finishName() {
            nameDone = true;
            nameDoneAt = SystemClock.uptimeMillis();
            waveAt = nameDoneAt;
            sfx(S_VITORIA, 0.6f, 1f);
            confetti();
            say(CT.wordClips[nameIdx], new Runnable() {
                @Override
                public void run() {
                    say("fala_parabens" + (1 + rnd.nextInt(4)), new Runnable() {
                        @Override
                        public void run() {
                            postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    if (mode != NOME || !nameDone) return;
                                    nameIdx = LetterLogic.next(nameIdx, CT.words.length);
                                    seq++;
                                    startName();
                                }
                            }, 1200);
                        }
                    });
                }
            });
            AppLog.i("letras: nome montado " + word);
        }

        void drawName(Canvas c, long now, float dt) {
            int n = word.length();
            // icone acima: estrela (palavras da familia, ex.: o nome da crianca) ou coracao (mamae, papai...)
            float iy = H * 0.10f;
            if (nameIdx < CT.familyWords) Icons.star(c, PX + PW / 2f, iy, H * 0.07f, 0xFFF2B33D);
            else Icons.draw(c, Icons.Kind.HEART, PX + PW / 2f, iy, H * 0.12f, 0xFFF08A9C, 0);
            // vagas (sombra da letra)
            for (int i = 0; i < n; i++) {
                float x = slotX[i], y = slotY[i], h = slotSz / 2f;
                p.setColor(0x14000000);
                r.set(x - h, y - h + H * 0.012f, x + h, y + h + H * 0.012f);
                c.drawRoundRect(r, slotSz * 0.16f, slotSz * 0.16f, p);
                p.setColor(0xFFFFFBF5);
                r.set(x - h, y - h, x + h, y + h);
                c.drawRoundRect(r, slotSz * 0.16f, slotSz * 0.16f, p);
                if (!filled[i]) {
                    tx.setTextSize(slotSz * 0.78f);
                    tx.setStyle(Paint.Style.FILL);
                    boolean near = drag != null && drag.ch == word.charAt(i)
                            && Math.hypot(drag.x - x, drag.y - y) < slotSz * 0.9f;
                    tx.setColor(near ? 0xFFF7D9A8 : 0xFFE8E2DA);
                    c.drawText(String.valueOf(word.charAt(i)), x, baseline(y), tx);
                }
            }
            // pecas
            for (Tile t : tiles) {
                if (t != drag && t.t < 1f) {
                    t.t = Math.min(1f, t.t + dt * 3.2f);
                    float e = t.slot < 0 && t.fromY > H ? br.aninhaos.app.launcher.Opening.bounce(Math.max(0f, t.t))
                            : br.aninhaos.app.launcher.Opening.smooth(Math.max(0f, t.t));
                    t.x = t.fromX + (t.toX - t.fromX) * e;
                    t.y = t.fromY + (t.toY - t.fromY) * e;
                    if (t.t >= 1f && t.fromY > H) sfx(S_TOC, 0.25f, 1.3f);
                    if (t.t >= 1f) t.fromY = t.y;
                }
                t.pop = Math.max(0f, t.pop - dt * 3f);
                t.wiggle = Math.max(0f, t.wiggle - dt * 2.5f);
                t.jump = Math.max(0f, t.jump - dt * 2.5f);
                float wave = 0f;
                if (waveAt > 0 && t.slot >= 0) {
                    float wt = (now - waveAt) / 1000f - t.slot * 0.18f;
                    if (wt > 0 && wt < 1.2f) wave = (float) Math.sin(wt / 1.2f * Math.PI * 2) * H * 0.04f * (1.2f - wt);
                }
                float jy = -(float) Math.sin(t.jump * Math.PI) * H * 0.05f + wave;
                float sz = tileSz * (1f + 0.12f * t.pop) * (t == drag ? 1.08f : 1f);
                float rot = t.wiggle > 0 ? (float) Math.sin(t.wiggle * 25) * 12f * t.wiggle : 0f;
                drawTile(c, t, t.x, t.y + jy, sz, rot);
            }
            if (nameDone) drawCheerCat(c, now);
            // dica: parada ha 8 s, uma letra solta pula
            if (!nameDone && drag == null && now - lastTouch > 8000) {
                for (Tile t : tiles) if (t.slot < 0) { t.jump = 1f; lastTouch = now - 5000; break; }
            }
            if (qaDemo && !nameDone && now - enterAt > 1500) { qaDemo = false; qaFillName(); }
        }

        void drawTile(Canvas c, Tile t, float x, float y, float sz, float rot) {
            c.save();
            c.rotate(rot, x, y);
            float h = sz / 2f;
            p.setColor(darker(t.color));
            r.set(x - h, y - h + sz * 0.06f, x + h, y + h + sz * 0.06f);
            c.drawRoundRect(r, sz * 0.2f, sz * 0.2f, p);
            p.setColor(t.color);
            r.set(x - h, y - h, x + h, y + h);
            c.drawRoundRect(r, sz * 0.2f, sz * 0.2f, p);
            tx.setTextSize(tileSz * 0.74f);
            tx.setStyle(Paint.Style.FILL);
            tx.setColor(Theme.WHITE);
            c.drawText(String.valueOf(t.ch), x, baseline(y), tx);
            c.restore();
        }

        void qaFillName() {
            for (Tile t : tiles) {
                if (t.slot >= 0) continue;
                t.x = PX + PW / 2f; t.y = H * 0.36f;
                int slot = LetterLogic.slotFor(word, filled, t.ch, slotX, slotY, slotX[0], slotY[0], W * 2);
                if (slot < 0) continue;
                filled[slot] = true;
                t.slot = slot;
                t.fromX = t.homeX; t.fromY = t.homeY; t.toX = slotX[slot]; t.toY = slotY[slot]; t.t = 0f;
            }
            finishName();
        }

        void drawCheerCat(Canvas c, long now) {
            float u = Math.min(1f, (now - nameDoneAt) / 600f);
            float R = H * 0.075f;
            float x = W - R * 2.2f, y = H + R * 2f - br.aninhaos.app.launcher.Opening.bounce(u) * R * 4.2f;
            pose.eyes = CatArt.EYE_HAPPY;
            pose.mouth = CatArt.MOUTH_OPEN;
            pose.mouthOpen = 0.6f;
            pose.pawR = 0.5f + 0.5f * (float) Math.sin(now / 140.0);
            pose.pawL = 0.5f + 0.5f * (float) Math.sin(now / 140.0 + 2);
            pose.tail = (float) Math.sin(now / 250.0) * 0.5f;
            pose.blush = true;
            cat.draw(c, x, y, R, pose);
        }

        // ---------------------------------------------------------------- baloes

        void startSyllables() {
            LetterLogic.Syllables sy = CT.syllables[sylIdx];
            int n = sy.parts.length;
            balloons.clear();
            lit = new boolean[n];
            nextBalloon = 0;
            sylDone = false;
            picAct = 0f;
            float step = Math.min(PW * 0.26f, H * 0.34f);
            for (int i = 0; i < n; i++) {
                Balloon b = new Balloon();
                b.x = PX + PW / 2f + (i - (n - 1) / 2f) * step;
                b.y = H * 0.80f;
                b.phase = rnd.nextFloat() * 6.28f;
                b.color = COLORS[(i * 2 + sylIdx) % COLORS.length];
                b.inflate = -0.2f * i;
                balloons.add(b);
            }
            save();
        }

        float balloonR() { return H * 0.105f; }

        void syllableDown(float x, float y) {
            LetterLogic.Syllables sy = CT.syllables[sylIdx];
            if (Math.abs(x - (PX + PW / 2f)) < H * 0.25f && Math.abs(y - H * 0.29f) < H * 0.25f) { // tocar na figura
                picAct = 1f;
                seq++;
                say(sy.wordClip, null);
                return;
            }
            if (sylDone) return;
            for (int i = 0; i < balloons.size(); i++) {
                Balloon b = balloons.get(i);
                if (b.popped) continue;
                float by = b.y + bob(b);
                if (Math.hypot(x - b.x, y - by) < balloonR() * 1.25f) {
                    if (i == nextBalloon) popBalloon(i);
                    else { b.wiggle = 1f; sfx(S_BOING, 0.3f, 1.3f); }
                    return;
                }
            }
        }

        float bob(Balloon b) {
            return (float) Math.sin(b.phase + SystemClock.uptimeMillis() / 420.0) * H * 0.015f;
        }

        void popBalloon(int i) {
            final LetterLogic.Syllables sy = CT.syllables[sylIdx];
            Balloon b = balloons.get(i);
            b.popped = true;
            lit[i] = true;
            nextBalloon = i + 1;
            sfx(S_POP, 0.8f, 0.9f + rnd.nextFloat() * 0.2f);
            burst(b.x, b.y + bob(b), b.color);
            seq++;
            if (nextBalloon >= sy.parts.length) {
                final int my = sylIdx;
                say("silaba_" + sy.clips[i], new Runnable() {
                    @Override
                    public void run() { if (my == sylIdx) finishSyllables(); }
                });
            } else {
                say("silaba_" + sy.clips[i], null);
            }
        }

        void finishSyllables() {
            final LetterLogic.Syllables sy = CT.syllables[sylIdx];
            sylDone = true;
            sylDoneAt = SystemClock.uptimeMillis();
            picAct = 1f;
            confetti();
            sfx(S_VITORIA, 0.5f, 1f);
            say(sy.wordClip, new Runnable() {
                @Override
                public void run() {
                    pictureSound(sy.picture);
                    Runnable nextWord = new Runnable() {
                        @Override
                        public void run() {
                            postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    if (mode != BALOES || !sylDone) return;
                                    sylIdx = LetterLogic.next(sylIdx, CT.syllables.length);
                                    seq++;
                                    startSyllables();
                                }
                            }, 1500);
                        }
                    };
                    if (rnd.nextInt(3) == 0) say("fala_parabens" + (1 + rnd.nextInt(4)), nextWord);
                    else nextWord.run();
                }
            });
            AppLog.i("letras: baloes " + sy.word);
        }

        void drawSyllables(Canvas c, long now, float dt) {
            LetterLogic.Syllables sy = CT.syllables[sylIdx];
            picAct = Math.max(0f, picAct - dt * 0.3f);
            float pcx = PX + PW / 2f, pcy = H * 0.29f, k = H * 0.21f;
            p.setColor(0x66FFFFFF);
            c.drawCircle(pcx, pcy, k * 1.2f, p);
            art.draw(c, sy.picture, pcx, pcy, k, now, picAct);
            // a palavra dividida, cada pedaco acende na cor do seu balao
            float size = H * 0.11f;
            tx.setTextSize(size);
            tx.setStyle(Paint.Style.FILL);
            float gap = size * 0.35f, total = 0;
            for (String part : sy.parts) total += tx.measureText(part);
            total += gap * (sy.parts.length - 1);
            float x = pcx - total / 2f, y = H * 0.585f;
            for (int i = 0; i < sy.parts.length; i++) {
                float w = tx.measureText(sy.parts[i]);
                float jump = 0f;
                if (sylDone) {
                    float wt = (now - sylDoneAt) / 1000f - i * 0.15f;
                    if (wt > 0 && wt < 1f) jump = (float) Math.sin(wt * Math.PI) * H * 0.03f;
                }
                tx.setColor(lit[i] ? balloons.get(i).color : 0xFFCFC9C1);
                c.drawText(sy.parts[i], x + w / 2f, baseline(y) - jump, tx);
                if (i < sy.parts.length - 1) {
                    p.setColor(0xFFCFC9C1);
                    c.drawCircle(x + w + gap / 2f, y, size * 0.06f, p);
                }
                x += w + gap;
            }
            // baloes
            float R = balloonR();
            for (int i = 0; i < balloons.size(); i++) {
                Balloon b = balloons.get(i);
                if (b.popped) continue;
                b.inflate = Math.min(1f, b.inflate + dt * 2.5f);
                if (b.inflate <= 0) continue;
                b.wiggle = Math.max(0f, b.wiggle - dt * 2.5f);
                boolean next = i == nextBalloon && !sylDone;
                float bounce = next ? (float) Math.abs(Math.sin(now / 260.0)) * H * 0.035f : 0f;
                float bx = b.x + (b.wiggle > 0 ? (float) Math.sin(b.wiggle * 25) * H * 0.02f * b.wiggle : 0f);
                float by = b.y + bob(b) - bounce;
                float rr = R * br.aninhaos.app.launcher.Opening.bounce(b.inflate);
                drawBalloon(c, bx, by, rr, b.color, sy.parts[i], next, now);
            }
            if (!sylDone && now - lastTouch > 8000) { // dica: o balao da vez balanca
                if (nextBalloon < balloons.size()) balloons.get(nextBalloon).wiggle = 1f;
                lastTouch = now - 5000;
            }
            if (qaDemo && !sylDone && now - enterAt > 1500 && nextBalloon < balloons.size() && !Voice.get(getContext()).speaking()) {
                popBalloon(nextBalloon);
                if (nextBalloon >= balloons.size()) qaDemo = false;
            }
        }

        void drawBalloon(Canvas c, float x, float y, float R, int color, String text, boolean glow, long now) {
            if (glow) {
                p.setColor(0x55FFFFFF);
                c.drawCircle(x, y, R * 1.25f, p);
            }
            s.setColor(0xAA8A8A94);
            s.setStrokeWidth(Math.max(1.5f, H * 0.004f));
            c.drawLine(x, y + R * 1.05f, x + (float) Math.sin(now / 300.0) * R * 0.15f, y + R * 1.9f, s);
            p.setColor(color);
            r.set(x - R * 0.88f, y - R, x + R * 0.88f, y + R * 1.05f);
            c.drawOval(r, p);
            tri.reset();
            tri.moveTo(x, y + R * 0.98f);
            tri.lineTo(x - R * 0.15f, y + R * 1.2f);
            tri.lineTo(x + R * 0.15f, y + R * 1.2f);
            tri.close();
            c.drawPath(tri, p);
            p.setColor(0x55FFFFFF);
            r.set(x - R * 0.55f, y - R * 0.72f, x - R * 0.18f, y - R * 0.12f);
            c.drawOval(r, p);
            if (R > balloonR() * 0.6f) {
                tx.setTextSize(balloonR() * 0.62f);
                tx.setColor(Theme.WHITE);
                c.drawText(text, x, baseline(y), tx);
            }
        }

        // ---------------------------------------------------------------- comum

        int darker(int c) {
            int r0 = (int) (((c >> 16) & 0xFF) * 0.8f), g = (int) (((c >> 8) & 0xFF) * 0.8f), b = (int) ((c & 0xFF) * 0.8f);
            return 0xFF000000 | (r0 << 16) | (g << 8) | b;
        }

        void sparkle(float x, float y, int n) {
            for (int i = 0; i < n; i++) {
                double a = rnd.nextDouble() * Math.PI * 2;
                float v = (0.2f + rnd.nextFloat() * 0.35f) * H;
                bits.add(new float[]{x, y, (float) Math.cos(a) * v, (float) Math.sin(a) * v, 0, 0.6f + rnd.nextFloat() * 0.3f,
                        H * (0.012f + rnd.nextFloat() * 0.01f), COLORS[rnd.nextInt(COLORS.length)], 1});
            }
        }

        void burst(float x, float y, int color) {
            for (int i = 0; i < 18; i++) {
                double a = rnd.nextDouble() * Math.PI * 2;
                float v = (0.3f + rnd.nextFloat() * 0.5f) * H;
                bits.add(new float[]{x, y, (float) Math.cos(a) * v, (float) Math.sin(a) * v, 0, 0.5f + rnd.nextFloat() * 0.3f,
                        H * (0.012f + rnd.nextFloat() * 0.012f), color, 0, rnd.nextFloat() * 360});
            }
        }

        void confetti() {
            for (int i = 0; i < 50; i++) {
                bits.add(new float[]{PX + rnd.nextFloat() * PW, -H * 0.05f - rnd.nextFloat() * H * 0.25f, (rnd.nextFloat() - 0.5f) * H * 0.2f,
                        H * (0.3f + rnd.nextFloat() * 0.3f), 0, 2.6f, H * (0.012f + rnd.nextFloat() * 0.01f),
                        COLORS[rnd.nextInt(COLORS.length)], 0, rnd.nextFloat() * 360});
            }
        }

        void drawBits(Canvas c, float dt) {
            for (int i = bits.size() - 1; i >= 0; i--) {
                float[] b = bits.get(i);
                b[4] += dt;
                if (b[4] >= b[5]) { bits.remove(i); continue; }
                b[0] += b[2] * dt;
                b[1] += b[3] * dt;
                b[3] += H * 0.6f * dt;
                b[2] *= 0.98f;
                int alpha = (int) (255 * Math.min(1f, (1f - b[4] / b[5]) * 1.8f));
                int col = (alpha << 24) | ((int) b[7] & 0xFFFFFF);
                if (b[8] == 0) {
                    if (b.length > 9) b[9] += 300 * dt;
                    c.save();
                    c.rotate(b.length > 9 ? b[9] : 0, b[0], b[1]);
                    p.setColor(col);
                    c.drawRect(b[0] - b[6], b[1] - b[6] * 0.45f, b[0] + b[6], b[1] + b[6] * 0.45f, p);
                    c.restore();
                } else {
                    Icons.star(c, b[0], b[1], b[6] * 1.3f, col);
                }
            }
        }

        void drawRail(Canvas c) {
            p.setColor(0x55FFFFFF);
            c.drawRect(0, 0, railW, H, p);
            float rr = Math.min(railW * 0.36f, H * 0.095f), x = railW / 2f;
            int[] cols = {0xFFF06A6A, 0xFF6FA9D8, 0xFFA88AD8, 0xFFF2A65A};
            for (int i = 0; i < MODES; i++) {
                float y = railY(i);
                boolean sel = i == mode;
                float rad = rr * (sel ? 1.08f : 0.92f);
                if (sel) { p.setColor(Theme.WHITE); c.drawCircle(x, y, rad + rr * 0.14f, p); }
                p.setColor(darker(cols[i]));
                c.drawCircle(x, y + rad * 0.09f, rad, p);
                p.setColor(cols[i]);
                c.drawCircle(x, y, rad, p);
                tx.setStyle(Paint.Style.FILL);
                tx.setColor(Theme.WHITE);
                if (i == LETRAS) { // "A" grande
                    tx.setTextSize(rad * 1.25f);
                    c.drawText("A", x, baseline(y), tx);
                } else if (i == NOME) { // tres pecas pequenas: A B C (neutro)
                    float k = rad * 0.42f;
                    for (int j = -1; j <= 1; j++) {
                        p.setColor(Theme.WHITE);
                        r.set(x + j * k * 1.1f - k / 2f, y - k / 2f, x + j * k * 1.1f + k / 2f, y + k / 2f);
                        c.drawRoundRect(r, k * 0.2f, k * 0.2f, p);
                        tx.setTextSize(k * 0.8f);
                        tx.setColor(cols[i]);
                        c.drawText(j < 0 ? "A" : j == 0 ? "B" : "C", x + j * k * 1.1f, baseline(y), tx);
                    }
                } else if (i == SONS) { // letra pequena + ondas de som
                    tx.setTextSize(rad * 0.95f);
                    c.drawText("S", x - rad * 0.22f, baseline(y), tx);
                    s.setColor(Theme.WHITE);
                    s.setStrokeWidth(rad * 0.09f);
                    for (int j = 0; j < 2; j++) {
                        float rr2 = rad * (0.35f + j * 0.22f);
                        r.set(x + rad * 0.05f - rr2, y - rr2, x + rad * 0.05f + rr2, y + rr2);
                        c.drawArc(r, -40, 80, false, s);
                    }
                } else { // dois baloes
                    for (int j = -1; j <= 1; j += 2) {
                        p.setColor(Theme.WHITE);
                        float bx = x + j * rad * 0.28f, by = y - rad * 0.1f + j * rad * 0.08f;
                        r.set(bx - rad * 0.26f, by - rad * 0.32f, bx + rad * 0.26f, by + rad * 0.3f);
                        c.drawOval(r, p);
                        s.setColor(Theme.WHITE);
                        s.setStrokeWidth(rad * 0.05f);
                        c.drawLine(bx, by + rad * 0.3f, x, y + rad * 0.62f, s);
                    }
                }
            }
        }

        float railY(int i) { return H * (0.14f + i * 0.24f); }

        int railAt(float y) { return Math.max(0, Math.min(MODES - 1, Math.round((y / H - 0.14f) / 0.24f))); }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX(), y = e.getY();
            long now = SystemClock.uptimeMillis();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    lastTouch = now;
                    downX = x; downY = y;
                    swiping = false;
                    if (x < railW) {
                        int m = railAt(y);
                        if (m != mode) { mode = m; sfx(S_PLIM, 0.8f, 1f); enterMode(true); }
                        invalidate();
                        return true;
                    }
                    if (mode == LETRAS) letterDown(x, y);
                    else if (mode == NOME) nameDown(x, y);
                    else if (mode == SONS) soundDown(x, y);
                    else syllableDown(x, y);
                    break;
                case MotionEvent.ACTION_MOVE:
                    moved += Math.hypot(x - downX, y - downY);
                    if (mode == NOME) nameMove(x, y);
                    else if (mode == LETRAS && !swiping && Math.abs(x - downX) > H * 0.25f && Math.abs(y - downY) < H * 0.2f) {
                        swiping = true; // deslizar troca de letra
                        goLetter(x < downX ? LetterLogic.next(letter, CT.letters.length)
                                : LetterLogic.prev(letter, CT.letters.length));
                    } else if (mode == SONS && !swiping && Math.abs(x - downX) > H * 0.25f && Math.abs(y - downY) < H * 0.2f) {
                        swiping = true;
                        goSound(x < downX ? LetterLogic.next(soundIdx, CT.sounds.length)
                                : LetterLogic.prev(soundIdx, CT.sounds.length));
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    lastTouch = now;
                    if (mode == NOME) nameUp();
                    break;
                default:
                    break;
            }
            if (mode == NOME && e.getActionMasked() == MotionEvent.ACTION_MOVE) { downX = x; downY = y; }
            invalidate();
            return true;
        }

        @Override
        protected void onDraw(Canvas c) {
            if (W <= 0) return;
            long now = SystemClock.uptimeMillis();
            float dt = last == 0 ? 0.016f : Math.min(0.05f, (now - last) / 1000f);
            last = now;
            drawRail(c);
            if (mode == LETRAS) drawLetters(c, now, dt);
            else if (mode == NOME) drawName(c, now, dt);
            else if (mode == SONS) drawSounds(c, now, dt);
            else drawSyllables(c, now, dt);
            drawBits(c, dt);
            if (running) postInvalidateOnAnimation();
        }
    }
}
