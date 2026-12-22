package br.aninhaos.app.games;

import java.util.List;

/**
 * Logica pura do jogo Blocos (sem Android: testada na JVM).
 *
 * Encaixar: cada figura e um conjunto de "vagas" (forma + tamanho + giro + posicao) num quadro 10x10.
 * Uma peca entra numa vaga livre de MESMA forma e tamanho, com giro equivalente (um quadrado girado
 * continua quadrado), se for solta perto o bastante. Pecas iguais (rodas, petalas) servem em qualquer vaga igual.
 *
 * Construir: blocos sao caixas alinhadas (sem tombar); cada bloco cai ate o chao ou ate o topo do bloco
 * mais alto que esteja embaixo dele. Simples e previsivel para criancinhas.
 */
public final class BlockLogic {
    private BlockLogic() { }

    public static final int SQ = 0, RECT = 1, TRI = 2, CIRC = 3, SEMI = 4;
    public static final int A_LIGHT = 0, A_APPLES = 1, A_SPRINKLES = 2, A_FACE = 3, A_DRIVE = 4, A_BOB = 5, A_FLY = 6,
            A_SWIM = 7, A_FLAGS = 8, A_GROW = 9, A_SPIN = 10, A_DUCK = 11, A_PLANE = 12, A_FLUTTER = 13, A_SPOTS = 14,
            A_ROBOT = 15, A_WALK = 16, A_CANDLE = 17,
            // v0.7.9: festas das figuras 25-36
            A_OWL = 18, A_HELI = 19, A_RAIN = 20, A_WHALE = 21, A_BIRD = 22, A_RAINBOW = 23;
    /** A partir desta fase (indice), as pecas chegam giradas e a crianca toca para girar. */
    public static final int ROTATE_FROM = 7;
    public static final float SNAP_TOL = 1.3f;

    /** Forma com tamanho de base (giro 0) e posicao do centro da caixa ja girada. */
    public static final class Piece {
        public final int kind, color;
        public final float w, h;
        public float x, y;
        public int rot;

        public Piece(int kind, float w, float h, float x, float y, int rot, int color) {
            this.kind = kind; this.w = w; this.h = h; this.x = x; this.y = y; this.rot = rot & 3; this.color = color;
        }

        public Piece copy() { return new Piece(kind, w, h, x, y, rot, color); }

        /** Largura/altura da caixa no giro atual. */
        public float bw() { return (rot & 1) == 1 ? h : w; }

        public float bh() { return (rot & 1) == 1 ? w : h; }
    }

    public static final class Figure {
        public final String name;
        public final int anim;
        public final Piece[] slots;

        Figure(String name, int anim, Piece... slots) { this.name = name; this.anim = anim; this.slots = slots; }
    }

    static Piece p(int k, float w, float h, float x, float y, int rot, int color) { return new Piece(k, w, h, x, y, rot, color); }

    static Figure fig(String n, int a, Piece... ps) { return new Figure(n, a, ps); }

    public static final Figure[] FIGURES = {
        fig("casa", A_LIGHT, p(SQ, 4f, 4f, 5f, 6.6f, 0, 0xFFF2A65A), p(TRI, 5.4f, 2.6f, 5f, 3.3f, 0, 0xFFF06A6A)),
        fig("arvore", A_APPLES, p(RECT, 1.4f, 3.2f, 5f, 7.6f, 0, 0xFFB98257), p(CIRC, 5f, 5f, 5f, 3.9f, 0, 0xFF7DBF77)),
        fig("sorvete", A_SPRINKLES, p(TRI, 3f, 4.2f, 5f, 6.7f, 2, 0xFFF2A65A), p(CIRC, 3.4f, 3.4f, 5f, 3.3f, 0, 0xFFF4A6BE)),
        fig("gatinha", A_FACE, p(CIRC, 5.2f, 5.2f, 5f, 5.9f, 0, 0xFFF2A65A), p(TRI, 2f, 2f, 3.35f, 3.45f, 0, 0xFFF2A65A), p(TRI, 2f, 2f, 6.65f, 3.45f, 0, 0xFFF2A65A)),
        fig("carro", A_DRIVE, p(RECT, 7.6f, 2.2f, 5f, 6.1f, 0, 0xFFF06A6A), p(SEMI, 4.4f, 2.2f, 5f, 3.9f, 0, 0xFF7EC3E8), p(CIRC, 2f, 2f, 2.9f, 7.4f, 0, 0xFF6E6A78), p(CIRC, 2f, 2f, 7.1f, 7.4f, 0, 0xFF6E6A78)),
        fig("barco", A_BOB, p(SEMI, 6.4f, 3.2f, 5f, 7.6f, 2, 0xFFB98257), p(RECT, 0.6f, 4.6f, 5f, 3.7f, 0, 0xFFB98257), p(TRI, 3f, 3.6f, 6.9f, 4.1f, 0, 0xFFFFFFFF)),
        fig("foguete", A_FLY, p(RECT, 2.6f, 4.4f, 5f, 5.6f, 0, 0xFFB3BEC6), p(TRI, 2.6f, 2.2f, 5f, 2.3f, 0, 0xFFF06A6A), p(CIRC, 1.4f, 1.4f, 5f, 4.8f, 0, 0xFF7EC3E8), p(TRI, 1.6f, 2f, 3.05f, 7f, 0, 0xFFF2A65A), p(TRI, 1.6f, 2f, 6.95f, 7f, 0, 0xFFF2A65A)),
        fig("boneco", A_FACE, p(CIRC, 4.4f, 4.4f, 5f, 7.3f, 0, 0xFFFFFFFF), p(CIRC, 3.2f, 3.2f, 5f, 3.9f, 0, 0xFFFFFFFF), p(CIRC, 2.2f, 2.2f, 5f, 1.8f, 0, 0xFFFFFFFF), p(TRI, 0.8f, 1.4f, 5.95f, 1.95f, 1, 0xFFF2A65A)),
        fig("peixe", A_SWIM, p(CIRC, 4.8f, 4.8f, 4f, 5f, 0, 0xFF7EC3E8), p(TRI, 3f, 3.2f, 7.7f, 5f, 3, 0xFFF2A65A)),
        fig("trem", A_DRIVE, p(RECT, 4.2f, 3f, 3.5f, 5.6f, 0, 0xFFF06A6A), p(SQ, 2.6f, 2.6f, 6.9f, 5.8f, 0, 0xFF7EC3E8), p(RECT, 1f, 1.8f, 6.9f, 3.6f, 0, 0xFF6E6A78), p(CIRC, 1.8f, 1.8f, 2.4f, 7.9f, 0, 0xFF6E6A78), p(CIRC, 1.8f, 1.8f, 4.6f, 7.9f, 0, 0xFF6E6A78), p(CIRC, 1.8f, 1.8f, 6.9f, 7.9f, 0, 0xFF6E6A78)),
        fig("castelo", A_FLAGS, p(RECT, 6.4f, 3.6f, 5f, 7.2f, 0, 0xFFB3BEC6), p(SQ, 1.8f, 1.8f, 2.7f, 4.5f, 0, 0xFFB3BEC6), p(SQ, 1.8f, 1.8f, 7.3f, 4.5f, 0, 0xFFB3BEC6), p(TRI, 2.2f, 1.8f, 2.7f, 2.7f, 0, 0xFFA88AD8), p(TRI, 2.2f, 1.8f, 7.3f, 2.7f, 0, 0xFFA88AD8), p(SEMI, 2f, 1f, 5f, 8.5f, 0, 0xFFB98257)),
        fig("flor", A_GROW, p(RECT, 0.6f, 4f, 5f, 7.6f, 0, 0xFF7DBF77), p(CIRC, 1.8f, 1.8f, 5f, 3.5f, 0, 0xFFF8D25C), p(CIRC, 1.8f, 1.8f, 5f, 1.75f, 0, 0xFFF4A6BE), p(CIRC, 1.8f, 1.8f, 3.25f, 3.5f, 0, 0xFFF4A6BE), p(CIRC, 1.8f, 1.8f, 6.75f, 3.5f, 0, 0xFFF4A6BE), p(CIRC, 1.8f, 1.8f, 5f, 5.25f, 0, 0xFFF4A6BE)),
        // v0.6.3: mais 12 figuras (todas com pecas giradas na bandeja)
        fig("sol", A_SPIN, p(CIRC, 4.4f, 4.4f, 5f, 5f, 0, 0xFFF8D25C), p(TRI, 1.8f, 1.6f, 5f, 1.9f, 0, 0xFFF2A65A), p(TRI, 1.8f, 1.6f, 8.1f, 5f, 1, 0xFFF2A65A), p(TRI, 1.8f, 1.6f, 5f, 8.1f, 2, 0xFFF2A65A), p(TRI, 1.8f, 1.6f, 1.9f, 5f, 3, 0xFFF2A65A)),
        fig("coelho", A_FACE, p(CIRC, 4.4f, 4.4f, 5f, 7.4f, 0, 0xFFFFFFFF), p(CIRC, 3.2f, 3.2f, 5f, 4.2f, 0, 0xFFFFFFFF), p(RECT, 0.9f, 2.8f, 4.15f, 1.6f, 0, 0xFFF4A6BE), p(RECT, 0.9f, 2.8f, 5.85f, 1.6f, 0, 0xFFF4A6BE)),
        fig("pato", A_DUCK, p(SEMI, 5.6f, 2.8f, 4.4f, 7f, 2, 0xFFF8D25C), p(CIRC, 2.6f, 2.6f, 6.6f, 4.4f, 0, 0xFFF8D25C), p(TRI, 1f, 1.2f, 8.4f, 4.6f, 1, 0xFFF2A65A)),
        fig("caminhao", A_DRIVE, p(RECT, 5f, 3.2f, 3.4f, 5.4f, 0, 0xFF7DBF77), p(SQ, 2.6f, 2.6f, 7.6f, 5.7f, 0, 0xFFF06A6A), p(CIRC, 1.8f, 1.8f, 2.2f, 7.6f, 0, 0xFF6E6A78), p(CIRC, 1.8f, 1.8f, 4.6f, 7.6f, 0, 0xFF6E6A78), p(CIRC, 1.8f, 1.8f, 7.6f, 7.6f, 0, 0xFF6E6A78)),
        fig("aviao", A_PLANE, p(RECT, 6.4f, 1.6f, 4.8f, 5f, 0, 0xFF7EC3E8), p(CIRC, 1.6f, 1.6f, 8f, 5f, 0, 0xFF7EC3E8), p(TRI, 2.4f, 3.2f, 5f, 6.5f, 3, 0xFFB3BEC6), p(TRI, 1.8f, 2f, 2.3f, 3.2f, 0, 0xFFF06A6A)),
        fig("borboleta", A_FLUTTER, p(RECT, 0.8f, 4.4f, 5f, 5.2f, 0, 0xFF6E6A78), p(CIRC, 3f, 3f, 3.3f, 3.9f, 0, 0xFFF4A6BE), p(CIRC, 3f, 3f, 6.7f, 3.9f, 0, 0xFFF4A6BE), p(CIRC, 2.2f, 2.2f, 3.6f, 6.6f, 0, 0xFFA88AD8), p(CIRC, 2.2f, 2.2f, 6.4f, 6.6f, 0, 0xFFA88AD8)),
        fig("cogumelo", A_SPOTS, p(RECT, 2f, 3f, 5f, 7.4f, 0, 0xFFFFFFFF), p(SEMI, 6f, 3f, 5f, 4.4f, 0, 0xFFF06A6A)),
        fig("robo", A_ROBOT, p(SQ, 3.4f, 3.4f, 5f, 6.3f, 0, 0xFFB3BEC6), p(SQ, 2.6f, 2.6f, 5f, 3.3f, 0, 0xFFB3BEC6), p(RECT, 0.4f, 1f, 5f, 1.5f, 0, 0xFF6E6A78), p(CIRC, 0.9f, 0.9f, 5f, 0.75f, 0, 0xFFF06A6A), p(RECT, 0.8f, 2.4f, 2.9f, 6f, 0, 0xFF7EC3E8), p(RECT, 0.8f, 2.4f, 7.1f, 6f, 0, 0xFF7EC3E8), p(RECT, 0.9f, 1.6f, 4.1f, 8.8f, 0, 0xFF6E6A78), p(RECT, 0.9f, 1.6f, 5.9f, 8.8f, 0, 0xFF6E6A78)),
        fig("onibus", A_DRIVE, p(RECT, 8.4f, 3.4f, 5f, 5.6f, 0, 0xFFF8D25C), p(SQ, 1.4f, 1.4f, 2.2f, 5f, 0, 0xFFFFFFFF), p(SQ, 1.4f, 1.4f, 4f, 5f, 0, 0xFFFFFFFF), p(SQ, 1.4f, 1.4f, 5.8f, 5f, 0, 0xFFFFFFFF), p(RECT, 1.2f, 2.4f, 8f, 5.9f, 0, 0xFF7EC3E8), p(CIRC, 1.8f, 1.8f, 2.6f, 7.5f, 0, 0xFF6E6A78), p(CIRC, 1.8f, 1.8f, 7.2f, 7.5f, 0, 0xFF6E6A78)),
        fig("tartaruga", A_WALK, p(SEMI, 5.6f, 2.8f, 5f, 5.6f, 0, 0xFF7DBF77), p(CIRC, 1.8f, 1.8f, 8.4f, 6.2f, 0, 0xFFA6D99B), p(SQ, 1.2f, 1.2f, 3.3f, 7.6f, 0, 0xFF5E9E58), p(SQ, 1.2f, 1.2f, 6.7f, 7.6f, 0, 0xFF5E9E58), p(TRI, 1f, 1f, 1.8f, 6.6f, 3, 0xFF5E9E58)),
        fig("estrela", A_SPIN, p(TRI, 6f, 5.2f, 5f, 4.3f, 0, 0xFFF8D25C), p(TRI, 6f, 5.2f, 5f, 5.7f, 2, 0xFFF8D25C)),
        fig("bolo", A_CANDLE, p(RECT, 7f, 2.4f, 5f, 7.6f, 0, 0xFFF4A6BE), p(RECT, 5f, 2f, 5f, 5.4f, 0, 0xFFFFFFFF), p(RECT, 0.6f, 1.8f, 5f, 3.5f, 0, 0xFF7EC3E8), p(CIRC, 0.9f, 0.9f, 3.4f, 3.95f, 0, 0xFFF06A6A), p(CIRC, 0.9f, 0.9f, 6.6f, 3.95f, 0, 0xFFF06A6A)),
        // v0.7.9 (pedido da familia 06/12: "ela amou"): mais 12 figuras, todas com pecas giradas na bandeja
        fig("cachorro", A_WALK, p(RECT, 5f, 2.4f, 4.2f, 6.3f, 0, 0xFFF2A65A), p(TRI, 0.9f, 2f, 2f, 4.2f, 0, 0xFFF2A65A), p(RECT, 1f, 2f, 2.4f, 8.4f, 0, 0xFFF2A65A), p(RECT, 1f, 2f, 5.9f, 8.4f, 0, 0xFFF2A65A), p(CIRC, 3f, 3f, 7.4f, 4.6f, 0, 0xFFF2A65A), p(TRI, 1.2f, 1.8f, 6.5f, 4.4f, 2, 0xFFB98257)),
        fig("coruja", A_OWL, p(CIRC, 4.6f, 4.6f, 5f, 7.1f, 0, 0xFFB98257), p(CIRC, 4f, 4f, 5f, 4.1f, 0, 0xFFD3A57A), p(TRI, 1.2f, 1.4f, 3.4f, 2f, 0, 0xFFB98257), p(TRI, 1.2f, 1.4f, 6.6f, 2f, 0, 0xFFB98257), p(CIRC, 1.6f, 1.6f, 4.1f, 3.9f, 0, 0xFFFFFFFF), p(CIRC, 1.6f, 1.6f, 5.9f, 3.9f, 0, 0xFFFFFFFF), p(TRI, 0.8f, 1f, 5f, 5.1f, 2, 0xFFF2A65A)),
        fig("joaninha", A_FLUTTER, p(CIRC, 5.6f, 5.6f, 5f, 5.9f, 0, 0xFFF06A6A), p(SEMI, 3f, 1.5f, 5f, 2.6f, 0, 0xFF41414A), p(CIRC, 1.2f, 1.2f, 3.6f, 4.9f, 0, 0xFF41414A), p(CIRC, 1.2f, 1.2f, 6.4f, 4.9f, 0, 0xFF41414A), p(CIRC, 1.2f, 1.2f, 3.7f, 7.1f, 0, 0xFF41414A), p(CIRC, 1.2f, 1.2f, 6.3f, 7.1f, 0, 0xFF41414A)),
        fig("girafa", A_WALK, p(RECT, 4.6f, 2.2f, 4.1f, 6.3f, 0, 0xFFF8D25C), p(RECT, 1.2f, 4.2f, 5.8f, 3.2f, 0, 0xFFF8D25C), p(CIRC, 2f, 2f, 6.6f, 1.4f, 0, 0xFFF8D25C), p(RECT, 0.9f, 2.6f, 2.4f, 8.6f, 0, 0xFFF2A65A), p(RECT, 0.9f, 2.6f, 5.6f, 8.6f, 0, 0xFFF2A65A), p(TRI, 0.8f, 1.8f, 1.4f, 7.1f, 2, 0xFFF2A65A)),
        fig("baleia", A_WHALE, p(SEMI, 7f, 3.5f, 4.4f, 6.1f, 0, 0xFF5B8FD9), p(TRI, 2.4f, 2.2f, 8.45f, 6.6f, 3, 0xFF5B8FD9), p(SEMI, 5f, 1.2f, 4.4f, 8.4f, 2, 0xFF7EC3E8)),
        fig("helicoptero", A_HELI, p(CIRC, 4.2f, 4.2f, 4.2f, 5.8f, 0, 0xFFF06A6A), p(RECT, 4.2f, 0.9f, 7.6f, 5.3f, 0, 0xFFF06A6A), p(TRI, 1.4f, 1.6f, 9.2f, 4.4f, 0, 0xFFF2A65A), p(RECT, 0.6f, 1.2f, 4.2f, 3.2f, 0, 0xFF6E6A78), p(RECT, 7f, 0.6f, 4.2f, 2.4f, 0, 0xFF6E6A78), p(RECT, 5f, 0.6f, 4.2f, 8.6f, 0, 0xFF6E6A78)),
        fig("bicicleta", A_DRIVE, p(CIRC, 3f, 3f, 2.5f, 6.9f, 0, 0xFF6E6A78), p(CIRC, 3f, 3f, 7.5f, 6.9f, 0, 0xFF6E6A78), p(TRI, 4.6f, 2.6f, 5f, 5.2f, 2, 0xFFF06A6A), p(RECT, 1.8f, 0.6f, 2.9f, 3.6f, 0, 0xFF41414A), p(RECT, 0.6f, 2.4f, 7f, 4.8f, 0, 0xFFB3BEC6)),
        fig("trator", A_DRIVE, p(RECT, 5.6f, 2.4f, 5.4f, 5.9f, 0, 0xFF7DBF77), p(SQ, 2.8f, 2.8f, 3.4f, 3.4f, 0, 0xFFF06A6A), p(RECT, 0.6f, 1.8f, 7.4f, 3.8f, 0, 0xFF6E6A78), p(CIRC, 4f, 4f, 3.1f, 7.4f, 0, 0xFF6E6A78), p(CIRC, 2.4f, 2.4f, 7.6f, 8.1f, 0, 0xFF6E6A78)),
        fig("guarda-chuva", A_RAIN, p(SEMI, 7.6f, 3.8f, 5f, 3.4f, 0, 0xFFA88AD8), p(RECT, 0.6f, 4.6f, 5f, 7.4f, 0, 0xFF6E6A78), p(SEMI, 1.6f, 0.8f, 4.5f, 9.5f, 2, 0xFF6E6A78)),
        fig("cupcake", A_SPRINKLES, p(RECT, 4.4f, 2.8f, 5f, 7.6f, 0, 0xFF7EC3E8), p(SEMI, 5.6f, 2.8f, 5f, 4.8f, 0, 0xFFF4A6BE), p(CIRC, 1.4f, 1.4f, 5f, 2.8f, 0, 0xFFF06A6A)),
        fig("arco-iris", A_RAINBOW, p(SEMI, 8.4f, 4.2f, 5f, 5.6f, 0, 0xFFF06A6A), p(SEMI, 6.8f, 3.4f, 5f, 6f, 0, 0xFFF2A65A), p(SEMI, 5.2f, 2.6f, 5f, 6.4f, 0, 0xFFF8D25C), p(SEMI, 3.6f, 1.8f, 5f, 6.8f, 0, 0xFF7DBF77), p(CIRC, 2.4f, 2.4f, 1.6f, 7.8f, 0, 0xFFFFFFFF), p(CIRC, 2.4f, 2.4f, 8.4f, 7.8f, 0, 0xFFFFFFFF)),
        fig("casinha-passaro", A_BIRD, p(SQ, 3.8f, 3.8f, 5f, 6.1f, 0, 0xFFF2A65A), p(TRI, 5.4f, 2.4f, 5f, 3f, 0, 0xFFF06A6A), p(CIRC, 1.4f, 1.4f, 5f, 5.6f, 0, 0xFF41414A), p(RECT, 1.6f, 0.6f, 5f, 7.1f, 0, 0xFFB98257), p(RECT, 0.9f, 1.9f, 5f, 9f, 0, 0xFFB98257)),
    };

    /** v0.7.9: as 24 figuras que existiam ate a 0.7.8; a 25a (indice 24) e a primeira das novas. */
    public static final int FIRST_NEW = 24;

    /**
     * Migracao unica da 0.7.9: quem ja tinha liberado a ultima figura antiga (max >= 23) vai direto para a
     * primeira nova, em vez de repetir as antigas ate chegar nelas. Roda uma vez so (migrated).
     */
    public static boolean jumpToNew(int max, boolean migrated, int n) {
        return !migrated && n > FIRST_NEW && max >= FIRST_NEW - 1;
    }

    /**
     * Proxima figura depois de completar a fase `level` (de n). Enquanto ainda falta alguma, segue em ordem;
     * depois que ela completou TODAS (allDone), sorteia qualquer uma, nunca a mesma de agora (r = sorteio >= 0).
     */
    public static int nextLevel(int level, int n, boolean allDone, int r) {
        if (n <= 1) return 0;
        if (!allDone) return level + 1 < n ? level + 1 : 0;
        int k = Math.abs(r) % (n - 1); // 0..n-2
        return k >= level ? k + 1 : k;
    }

    /** Quantos giros diferentes a forma tem (1 = girar nao muda nada). */
    public static int symmetry(Piece p) {
        switch (p.kind) {
            case CIRC:
            case SQ:
                return 1;
            case RECT:
                return Math.abs(p.w - p.h) < 0.01f ? 1 : 2;
            default:
                return 4;
        }
    }

    public static boolean sameShape(Piece a, Piece b) {
        if (a.kind != b.kind) return false;
        if (a.kind == SQ || a.kind == CIRC) return Math.abs(a.w - b.w) < 0.01f;
        return Math.abs(a.w - b.w) < 0.01f && Math.abs(a.h - b.h) < 0.01f;
    }

    public static boolean rotFits(Piece piece, int rot, Piece slot) {
        int s = symmetry(slot);
        return ((rot - slot.rot) % s + s) % s == 0;
    }

    /** Vaga livre que aceita a peca solta em (x, y) com giro rot; -1 se nenhuma. Escolhe a mais perto. */
    public static int snap(Figure f, boolean[] filled, Piece piece, int rot, float x, float y) {
        int best = -1;
        float bestD = SNAP_TOL;
        for (int i = 0; i < f.slots.length; i++) {
            Piece s = f.slots[i];
            if (filled[i] || !sameShape(piece, s) || !rotFits(piece, rot, s)) continue;
            float d = (float) Math.hypot(s.x - x, s.y - y);
            if (d < bestD) { bestD = d; best = i; }
        }
        return best;
    }

    /**
     * v0.7.4 (pedido da familia): soltou a peca CERTA em cima da vaga, mas virada -> a peca gira sozinha e encaixa
     * (ela nao descobre sozinha que o toque gira). Mesma forma e tamanho, perto da vaga; o giro nao importa.
     * Usado so depois de {@link #snap} falhar. -1 se nenhuma.
     */
    public static int snapAnyRot(Figure f, boolean[] filled, Piece piece, float x, float y) {
        int best = -1;
        float bestD = SNAP_TOL;
        for (int i = 0; i < f.slots.length; i++) {
            Piece s = f.slots[i];
            if (filled[i] || !sameShape(piece, s)) continue;
            float d = (float) Math.hypot(s.x - x, s.y - y);
            if (d < bestD) { bestD = d; best = i; }
        }
        return best;
    }

    /** As caixas (ja giradas) de duas pecas se cruzam? (folga de 5% para encostar nao contar) */
    public static boolean boxesOverlap(Piece a, Piece b) {
        float ox = (a.bw() + b.bw()) / 2f - Math.abs(a.x - b.x), oy = (a.bh() + b.bh()) / 2f - Math.abs(a.y - b.y);
        return ox > 0.05f * Math.min(a.bw(), b.bw()) && oy > 0.05f * Math.min(a.bh(), b.bh());
    }

    /** Quartos de volta (0..3, sentido horario) para a peca no giro rot ficar como a vaga. */
    public static int turnsTo(int rot, Piece slot) {
        for (int k = 0; k < 4; k++) if (rotFits(null, (rot + k) & 3, slot)) return k;
        return 0;
    }

    /** Giro inicial da peca na bandeja: certo nas primeiras fases; depois, errado (quando a forma permite). */
    public static int trayRot(int level, Piece slot, int seed) {
        int s = symmetry(slot);
        if (level < ROTATE_FROM || s == 1) return slot.rot;
        int off = 1 + Math.abs(seed) % (s - 1); // 1..s-1: nunca o giro certo
        return (slot.rot + off) & 3;
    }

    // ------------------------------------------------------------------ construir

    /** Bloco empilhavel: caixa de largura w e altura h (ja girada), centro x, base em bottom (y cresce para baixo). */
    public static final class Block {
        public int kind, rot, color;
        public float w, h, x, bottom, rest;

        public Block(int kind, float w, float h, float x, float bottom, int rot, int color) {
            this.kind = kind; this.w = w; this.h = h; this.x = x; this.bottom = bottom; this.rot = rot; this.color = color;
        }

        public float top() { return bottom - h; }

        /** Gira 90 graus em torno do centro da base (troca largura e altura). */
        public void rotate() {
            float t = w; w = h; h = t;
            rot = (rot + 1) & 3;
        }
    }

    static boolean overlapX(Block a, Block b) {
        return a.x - a.w / 2f < b.x + b.w / 2f - 0.02f && b.x - b.w / 2f < a.x + a.w / 2f - 0.02f;
    }

    /**
     * Calcula onde cada bloco para (campo rest = base final). Os mais baixos assentam primeiro;
     * cada um para no chao ou em cima do mais alto ja assentado que esteja embaixo dele.
     */
    public static void settle(List<Block> blocks, float floor) {
        Block[] order = blocks.toArray(new Block[0]);
        java.util.Arrays.sort(order, new java.util.Comparator<Block>() {
            @Override
            public int compare(Block a, Block b) { return Float.compare(b.bottom, a.bottom); }
        });
        for (int i = 0; i < order.length; i++) {
            Block b = order[i];
            float rest = floor;
            for (int j = 0; j < i; j++) {
                Block o = order[j];
                if (overlapX(b, o)) rest = Math.min(rest, o.rest - o.h);
            }
            b.rest = rest;
        }
    }

    /** Altura da torre (do chao ate o topo do bloco mais alto ja assentado). */
    public static float towerHeight(List<Block> blocks, float floor) {
        float top = floor;
        for (Block b : blocks) top = Math.min(top, b.rest - b.h);
        return floor - top;
    }
}
