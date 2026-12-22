package br.aninhaos.app.games;

/**
 * Conteudo e regras do jogo "Letras" (v0.8.0; logica pura, testada na JVM). Base na pesquisa de 14/12
 * (docs/LETRAS_PESQUISA.md): literacia emergente aos ~2 anos = vocabulario + brincar com os sons das palavras
 * + contato com as letras, comecando pelas do proprio nome, sempre sem cobranca e sem erro.
 *
 *  - Letras: letra de forma MAIUSCULA com uma figura cujo nome comeca com ela ("A de abelha"). A figura
 *    nasce de dentro da letra (pista visual ligada a letra, que ajuda a guardar o nome dela).
 *    Ordem publica: vogais, depois consoantes frequentes. Uma familia pode por as letras do nome da crianca
 *    primeiro (letras.pt no familia.properties): a pesquisa indica comecar pelo proprio nome.
 *  - Palavras: montar MAMAE, PAPAI, VOVO... arrastando as letras ate a sombra igual (casar formas,
 *    como nos Blocos). Cada letra encaixada diz o proprio nome; no fim le em silabas e inteiro.
 *
 * v0.9.0: conteudo por idioma (pt padrao, en) e por familia. O publico e neutro (vogais primeiro, palavras da
 * familia universal); uma familia pode por o nome da crianca na frente (core/Family, camada private/).
 * Os nomes dos arquivos de fala sao os mesmos nos dois idiomas: em ingles o Voice toca "<nome>_en".
 *  - Baloes: uma figura e um balao por silaba (BO-LA). Estourar o balao que pula diz a silaba e acende o
 *    pedaco da palavra; no fim diz a palavra inteira (consciencia silabica, como bater palmas).
 */
public final class LetterLogic {
    private LetterLogic() {}

    // Figuras (desenhadas em LetterArt)
    public static final int ABELHA = 0, NAVIO = 1, SOL = 2, OVO = 3, FLOR = 4, ILHA = 5, ESTRELA = 6, UVA = 7,
            BOLA = 8, CASA = 9, DADO = 10, GATO = 11, LUA = 12, MACA = 13, PATO = 14, VACA = 15, BANANA = 16,
            PEIXE = 17, AVIAO = 18,
            // v0.10.1: alfabeto completo (pt 26 letras, en 26 letras)
            HIPOPOTAMO = 19, JACARE = 20, KIWI = 21, QUEIJO = 22, RATO = 23, TARTARUGA = 24, WAFFLE = 25, XICARA = 26,
            YAKISOBA = 27, ZEBRA = 28, CORUJA = 29, GUARDACHUVA = 30, LIMAO = 31, NINHO = 32, VAN = 33, AGUAVIVA = 34,
            RAINHA = 35, ARCOIRIS = 36, XILOFONE = 37, IOIO = 38;
    public static final int PICTURES = 39;
    /** Nome do arquivo de fala de cada figura (res/raw/palavra_*). */
    public static final String[] WORD_CLIP = {"abelha", "navio", "sol", "ovo", "flor", "ilha", "estrela", "uva",
            "bola", "casa", "dado", "gato", "lua", "maca", "pato", "vaca", "banana", "peixe", "aviao",
            "hipopotamo", "jacare", "kiwi", "queijo", "rato", "tartaruga", "waffle", "xicara", "yakisoba", "zebra", "coruja",
            "guardachuva", "limao", "ninho", "van", "aguaviva", "rainha", "arcoiris", "xilofone", "ioio"};
    /** Palavra escrita (maiusculas, com acento) de cada figura. */
    public static final String[] WORD = {"ABELHA", "NAVIO", "SOL", "OVO", "FLOR", "ILHA", "ESTRELA", "UVA",
            "BOLA", "CASA", "DADO", "GATO", "LUA", "MAÇÃ", "PATO", "VACA", "BANANA", "PEIXE", "AVIÃO",
            "HIPOPÓTAMO", "JACARÉ", "KIWI", "QUEIJO", "RATO", "TARTARUGA", "WAFFLE", "XÍCARA", "YAKISOBA", "ZEBRA", "CORUJA",
            "GUARDA-CHUVA", "LIMÃO", "NINHO", "VAN", "ÁGUA-VIVA", "RAINHA", "ARCO-ÍRIS", "XILOFONE", "IOIÔ"};
    public static final String[] WORD_EN = {"BEE", "SHIP", "SUN", "EGG", "FLOWER", "ISLAND", "STAR", "GRAPES",
            "BALL", "HOUSE", "DICE", "CAT", "MOON", "APPLE", "DUCK", "COW", "BANANA", "FISH", "PLANE",
            "HIPPO", "ALLIGATOR", "KIWI", "CHEESE", "RAT", "TURTLE", "WAFFLE", "CUP", "NOODLES", "ZEBRA", "OWL",
            "UMBRELLA", "LEMON", "NEST", "VAN", "JELLYFISH", "QUEEN", "RAINBOW", "XYLOPHONE", "YO-YO"};

    public static final class Letter {
        public final char ch;
        public final int picture;
        public final int color;

        Letter(char ch, int picture, int color) { this.ch = ch; this.picture = picture; this.color = color; }

        /** res/raw/letra_x (so o nome da letra). */
        public String clip() { return "letra_" + Character.toLowerCase(ch); }

        /** res/raw/letra_x_de ("A, de abelha!"). */
        public String clipDe() { return clip() + "_de"; }
    }

    // ---------------------------------------------------------------- Sons (v0.10.0)
    // Cada letra com um som de verdade que comeca (ou e feito) com o som dela: a abelha faz "zzz", o ventilador
    // "vvv". Pista para o SOM da letra (fonema), somada ao nome (pesquisa de 15/12: nome + som juntos, figuras
    // como pista; ideia geral de onomatopeias, lista e desenhos proprios). Cenas desenhadas em SoundArt.
    public static final int SC_ESPIRRO = 0, SC_ECA = 1, SC_FREADA = 2, SC_SURPRESA = 3, SC_CORUJA = 4, SC_COBRA = 5,
            SC_VENTILADOR = 6, SC_ABELHA = 7, SC_VELA = 8, SC_GOSTOSO = 9, SC_SILENCIO = 10, SC_CANTAR = 11, SC_NAO = 12,
            SC_BALAO = 13, SC_PIPOCA = 14, SC_TAMBOR = 15, SC_RELOGIO = 16, SC_GALINHA = 17, SC_PEIXE = 18;
    public static final int SCENES = 19;

    public static final class Sound {
        public final char ch;
        public final int scene;
        public final String text;   // como aparece escrito (a 1a letra ganha a cor da letra)
        public final int color;

        Sound(char ch, int scene, String text, int color) { this.ch = ch; this.scene = scene; this.text = text; this.color = color; }

        /** res/raw/som_x: so o som ("Zzzz!"). */
        public String clip() { return "som_" + Character.toLowerCase(ch); }

        /** res/raw/som_x_faz: "A letra Z faz... Zzzz!". */
        public String clipFaz() { return clip() + "_faz"; }
    }

    /** Ordem alfabetica (v0.10.1). */
    public static final Sound[] SOUNDS = {
            new Sound('A', SC_ESPIRRO, "ATCHIM!", 0xFFF06A6A), new Sound('B', SC_BALAO, "BUM!", 0xFFF06A6A),
            new Sound('C', SC_GALINHA, "CÓ-CÓ-CÓ", 0xFF7DBF77), new Sound('D', SC_TAMBOR, "DUM-DUM", 0xFFF2A65A),
            new Sound('E', SC_ECA, "ÉCA!", 0xFFF2B33D), new Sound('F', SC_VELA, "FFFF", 0xFFA88AD8),
            new Sound('G', SC_PEIXE, "GLUB-GLUB", 0xFF5E9AC4), new Sound('I', SC_FREADA, "IIIH!", 0xFF3FB3A8),
            new Sound('L', SC_CANTAR, "LÁ-LÁ-LÁ", 0xFF7C83C9), new Sound('M', SC_GOSTOSO, "MMMM", 0xFFE0565B),
            new Sound('N', SC_NAO, "NÃ-NÃO", 0xFFF06A6A), new Sound('O', SC_SURPRESA, "ÓÓÓH!", 0xFF7DBF77),
            new Sound('P', SC_PIPOCA, "POC-POC", 0xFFF2B33D), new Sound('S', SC_COBRA, "SSSS", 0xFFF2A65A),
            new Sound('T', SC_RELOGIO, "TIC-TAC", 0xFF5E9AC4), new Sound('U', SC_CORUJA, "UUU-UUU", 0xFF9B6BC9),
            new Sound('V', SC_VENTILADOR, "VVVV", 0xFF3FB3A8), new Sound('X', SC_SILENCIO, "XIIIU!", 0xFF5E9AC4),
            new Sound('Z', SC_ABELHA, "ZZZZ", 0xFFF2B33D),
    };

    /** Em ingles so consoantes: as vogais do ingles tem varios sons e as onomatopeias nao batem. */
    public static final Sound[] SOUNDS_EN = {
            new Sound('B', SC_BALAO, "BOOM!", 0xFFF06A6A), new Sound('C', SC_GALINHA, "CLUCK!", 0xFF7DBF77),
            new Sound('D', SC_TAMBOR, "DUM-DUM", 0xFFF2A65A), new Sound('F', SC_VELA, "FFFF", 0xFFA88AD8),
            new Sound('G', SC_PEIXE, "GLUG-GLUG", 0xFF5E9AC4), new Sound('L', SC_CANTAR, "LA-LA-LA", 0xFF7C83C9),
            new Sound('M', SC_GOSTOSO, "MMMM", 0xFFE0565B), new Sound('N', SC_NAO, "NO-NO", 0xFFF06A6A),
            new Sound('P', SC_PIPOCA, "POP-POP", 0xFFF2B33D), new Sound('S', SC_COBRA, "SSSS", 0xFFF2A65A),
            new Sound('T', SC_RELOGIO, "TICK-TOCK", 0xFF5E9AC4), new Sound('V', SC_VENTILADOR, "VVVV", 0xFF3FB3A8),
            new Sound('Z', SC_ABELHA, "ZZZZ", 0xFFF2B33D),
    };

    /** O som de uma letra (null se a letra nao tem som no idioma). */
    public static Sound soundOf(Sound[] sounds, char ch) {
        for (Sound s : sounds) if (s.ch == Character.toUpperCase(ch)) return s;
        return null;
    }

    /** Letras em portugues (ordem da familia original; a ordem publica vem de content()). */
    public static final Letter[] LETTERS = {
            new Letter('A', AVIAO, 0xFFF06A6A), new Letter('N', NAVIO, 0xFF5E9AC4), new Letter('S', SOL, 0xFFF2A65A),
            new Letter('O', OVO, 0xFF7DBF77), new Letter('F', FLOR, 0xFFA88AD8), new Letter('I', ILHA, 0xFF3FB3A8),
            new Letter('E', ESTRELA, 0xFFF2B33D), new Letter('U', UVA, 0xFF9B6BC9), new Letter('B', BOLA, 0xFFF06A6A),
            new Letter('C', CASA, 0xFF5E9AC4), new Letter('D', DADO, 0xFFF2A65A), new Letter('G', GATO, 0xFF7DBF77),
            new Letter('L', LUA, 0xFF7C83C9), new Letter('M', MACA, 0xFFE0565B), new Letter('P', PATO, 0xFFF2B33D),
            new Letter('V', VACA, 0xFF3FB3A8),
            new Letter('T', TARTARUGA, 0xFF7DBF77), new Letter('R', RATO, 0xFF9AA0A8), new Letter('J', JACARE, 0xFF5FAE55),
            new Letter('Z', ZEBRA, 0xFF41414A), new Letter('X', XICARA, 0xFF5E9AC4), new Letter('Q', QUEIJO, 0xFFF2B33D),
            new Letter('H', HIPOPOTAMO, 0xFFA88AD8), new Letter('K', KIWI, 0xFF7DBF77), new Letter('W', WAFFLE, 0xFFF2A65A),
            new Letter('Y', YAKISOBA, 0xFFE0565B),
    };

    /** Letras em ingles: so as que tem figura com a mesma inicial no ingles. */
    public static final Letter[] LETTERS_EN = {
            new Letter('A', MACA, 0xFFE0565B), new Letter('E', OVO, 0xFF7DBF77), new Letter('I', ILHA, 0xFF3FB3A8),
            new Letter('M', LUA, 0xFF7C83C9), new Letter('B', BOLA, 0xFFF06A6A), new Letter('D', PATO, 0xFFF2B33D),
            new Letter('C', GATO, 0xFF7DBF77), new Letter('S', SOL, 0xFFF2A65A), new Letter('F', PEIXE, 0xFF5E9AC4),
            new Letter('G', UVA, 0xFF9B6BC9), new Letter('H', CASA, 0xFF5E9AC4),
            new Letter('O', CORUJA, 0xFF9B6BC9), new Letter('U', GUARDACHUVA, 0xFFF06A6A), new Letter('P', AVIAO, 0xFF6FA9D8),
            new Letter('T', TARTARUGA, 0xFF7DBF77), new Letter('L', LIMAO, 0xFFF2B33D), new Letter('N', NINHO, 0xFFF2A65A),
            new Letter('R', ARCOIRIS, 0xFFF06A6A), new Letter('J', AGUAVIVA, 0xFFA88AD8), new Letter('K', KIWI, 0xFF7DBF77),
            new Letter('V', VAN, 0xFF3FB3A8), new Letter('Z', ZEBRA, 0xFF41414A), new Letter('W', WAFFLE, 0xFFF2A65A),
            new Letter('Q', RAINHA, 0xFFE0565B), new Letter('X', XILOFONE, 0xFF5E9AC4), new Letter('Y', IOIO, 0xFFE0565B),
    };

    /** Ordem publica: alfabetica (ate a v0.10.0 eram as vogais primeiro). */
    public static final String ORDER_PT = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    /** v0.10.1: ordem alfabetica nos dois idiomas (pedido da familia: "A, B, C, D..."). */
    public static final String ORDER_EN = ORDER_PT;

    /** Palavras da familia (universais). O jogo recebe antes delas as palavras da familia (ex.: o nome da crianca). */
    public static final String[][] WORDS_PT = {{"MAMÃE", "nome_mamae"}, {"PAPAI", "nome_papai"}, {"VOVÓ", "nome_vovoa"},
            {"VOVÔ", "nome_vovoo"}, {"BEBÊ", "nome_bebe"}};
    public static final String[][] WORDS_EN = {{"MOM", "nome_mom"}, {"DAD", "nome_dad"}, {"BABY", "nome_baby"}};

    public static final class Syllables {
        public final int picture;
        public final String[] parts;   // como aparece escrito
        public final String[] clips;   // res/raw/silaba_*
        public final String word;      // palavra inteira escrita
        public final String wordClip;  // fala da palavra inteira

        Syllables(int picture, String[] parts, String[] clips) {
            this(picture, parts, clips, WORD[picture], "palavra_" + WORD_CLIP[picture]);
        }

        Syllables(int picture, String[] parts, String[] clips, String word, String wordClip) {
            this.picture = picture; this.parts = parts; this.clips = clips; this.word = word; this.wordClip = wordClip;
        }
    }

    public static final Syllables[] SYLLABLES = {
            new Syllables(BOLA, new String[]{"BO", "LA"}, new String[]{"bo", "la"}),
            new Syllables(GATO, new String[]{"GA", "TO"}, new String[]{"ga", "to"}),
            new Syllables(UVA, new String[]{"U", "VA"}, new String[]{"u", "va"}),
            new Syllables(PATO, new String[]{"PA", "TO"}, new String[]{"pa", "to"}),
            new Syllables(CASA, new String[]{"CA", "SA"}, new String[]{"ca", "sa"}),
            new Syllables(BANANA, new String[]{"BA", "NA", "NA"}, new String[]{"ba", "na", "na"}),
            new Syllables(LUA, new String[]{"LU", "A"}, new String[]{"lu", "a"}),
            new Syllables(VACA, new String[]{"VA", "CA"}, new String[]{"va", "ca"}),
            new Syllables(OVO, new String[]{"O", "VO"}, new String[]{"o", "vo"}),
            new Syllables(ABELHA, new String[]{"A", "BE", "LHA"}, new String[]{"a", "be", "lha"}),
            new Syllables(MACA, new String[]{"MA", "ÇÃ"}, new String[]{"ma", "ca2"}),
            new Syllables(PEIXE, new String[]{"PEI", "XE"}, new String[]{"pei", "xe"}),
            new Syllables(DADO, new String[]{"DA", "DO"}, new String[]{"da", "do"}),
    };

    public static final Syllables[] SYLLABLES_EN = {
            new Syllables(MACA, new String[]{"AP", "PLE"}, new String[]{"ap", "ple"}, "APPLE", "palavra_maca"),
            new Syllables(BANANA, new String[]{"BA", "NA", "NA"}, new String[]{"ba", "na", "na"}, "BANANA", "palavra_banana"),
            new Syllables(GATO, new String[]{"KIT", "TY"}, new String[]{"kit", "ty"}, "KITTY", "palavra_kitty"),
            new Syllables(FLOR, new String[]{"FLOW", "ER"}, new String[]{"flow", "er"}, "FLOWER", "palavra_flor"),
            new Syllables(PATO, new String[]{"DUCK", "Y"}, new String[]{"duck", "y"}, "DUCKY", "palavra_ducky"),
            new Syllables(ILHA, new String[]{"IS", "LAND"}, new String[]{"is", "land"}, "ISLAND", "palavra_ilha"),
            new Syllables(ABELHA, new String[]{"BUM", "BLE", "BEE"}, new String[]{"bum", "ble", "bee"}, "BUMBLEBEE", "palavra_bumblebee"),
    };

    /** Tudo o que o jogo mostra e fala, para um idioma e uma familia. */
    public static final class Content {
        public final Letter[] letters;
        public final String[] words;      // modo Palavras
        public final String[] wordClips;
        public final Syllables[] syllables;
        public final String[] pictureWord; // nome escrito de cada figura
        public final int familyWords;      // quantas palavras do inicio vieram da familia (ganham estrela)
        public final Sound[] sounds;       // modo Sons

        Content(Letter[] letters, String[] words, String[] wordClips, Syllables[] syllables, String[] pictureWord, int familyWords,
                Sound[] sounds) {
            this.letters = letters; this.words = words; this.wordClips = wordClips; this.syllables = syllables; this.pictureWord = pictureWord;
            this.familyWords = familyWords;
            this.sounds = sounds;
        }
    }

    /**
     * @param order    ordem das letras da familia (null = padrao); letras que nao existem no idioma sao ignoradas
     *                 e as que faltarem entram no fim, na ordem padrao
     * @param extra    palavras da familia {texto, fala}, antes das universais (ignora as de letras sem fala)
     */
    public static Content content(boolean en, String order, java.util.List<String[]> extra) {
        Letter[] all = en ? LETTERS_EN : LETTERS;
        String def = en ? ORDER_EN : ORDER_PT;
        java.util.List<Letter> ls = new java.util.ArrayList<>();
        for (String o : new String[]{order == null ? "" : order, def}) {
            for (int i = 0; i < o.length(); i++) {
                Letter l = find(all, o.charAt(i));
                if (l != null && !ls.contains(l)) ls.add(l);
            }
        }
        for (Letter l : all) if (!ls.contains(l)) ls.add(l);
        java.util.List<String> w = new java.util.ArrayList<>(), wc = new java.util.ArrayList<>();
        if (extra != null) {
            for (String[] e : extra) {
                if (e == null || e.length < 2 || e[0].length() == 0 || w.contains(e[0])) continue;
                w.add(e[0]);
                wc.add(e[1]);
            }
        }
        int fam = w.size();
        for (String[] e : en ? WORDS_EN : WORDS_PT) {
            if (w.contains(e[0])) continue;
            w.add(e[0]);
            wc.add(e[1]);
        }
        return new Content(ls.toArray(new Letter[0]), w.toArray(new String[0]), wc.toArray(new String[0]),
                en ? SYLLABLES_EN : SYLLABLES, en ? WORD_EN : WORD, fam, en ? SOUNDS_EN : SOUNDS);
    }

    private static Letter find(Letter[] all, char ch) {
        for (Letter l : all) if (l.ch == Character.toUpperCase(ch)) return l;
        return null;
    }

    /** Nome da letra para a fala: letras com acento ou til dizem o nome da letra base (Ã → "A"). */
    public static char base(char ch) {
        switch (ch) {
            case 'Ã': case 'Á': case 'Â': case 'À': return 'A';
            case 'É': case 'Ê': return 'E';
            case 'Í': return 'I';
            case 'Ó': case 'Ô': case 'Õ': return 'O';
            case 'Ú': return 'U';
            case 'Ç': return 'C';
            default: return Character.toUpperCase(ch);
        }
    }

    /** Fala do nome de uma letra qualquer das palavras (ha fala para todas as letras usadas, nos dois idiomas). */
    public static String letterClip(char ch) { return "letra_" + Character.toLowerCase(base(ch)); }

    /**
     * Vaga para a peca `ch` solta em (x): a vaga vazia de mesma letra mais perto, se a distancia for < maxDist;
     * senao -1. Letras iguais servem em qualquer vaga igual (OVO: os dois O sao trocaveis).
     */
    public static int slotFor(String word, boolean[] filled, char ch, float[] slotX, float[] slotY, float x, float y, float maxDist) {
        int best = -1;
        float bd = maxDist;
        for (int i = 0; i < word.length(); i++) {
            if (filled[i] || word.charAt(i) != ch) continue;
            float d = (float) Math.hypot(slotX[i] - x, slotY[i] - y);
            if (d < bd) { bd = d; best = i; }
        }
        return best;
    }

    public static boolean complete(boolean[] filled) {
        for (boolean f : filled) if (!f) return false;
        return true;
    }

    /**
     * Ordem das pecas na bandeja: embaralhada, mas a fileira nunca forma a propria palavra (senao e so
     * arrastar cada peca para cima). Compara as LETRAS: em OVO, trocar os dois O nao conta como embaralhar.
     */
    public static int[] trayOrder(String word, java.util.Random rnd) {
        int n = word.length();
        int[] o = new int[n];
        for (int i = 0; i < n; i++) o[i] = i;
        if (n < 2) return o;
        for (int tries = 0; tries < 50; tries++) {
            for (int i = n - 1; i > 0; i--) {
                int j = rnd.nextInt(i + 1);
                int t = o[i]; o[i] = o[j]; o[j] = t;
            }
            for (int i = 0; i < n; i++) if (word.charAt(o[i]) != word.charAt(i)) return o;
        }
        return o; // palavra de letras todas iguais: qualquer ordem
    }

    /** Proximo item em ciclo (as listas recomecam do inicio). */
    public static int next(int i, int n) { return n <= 0 ? 0 : (i + 1) % n; }

    public static int prev(int i, int n) { return n <= 0 ? 0 : (i - 1 + n) % n; }
}
