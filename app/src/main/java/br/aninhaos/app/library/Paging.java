package br.aninhaos.app.library;

/**
 * Paginas da tela Jogos (logica pura, testada na JVM).
 * Pagina 0: os 10 joguinhos do Aninha OS (v0.8.0: + Letras). Jogos instalados: paginas seguintes, 10 cada.
 * Grade fixa 2 x 5 (tiles grandes, sem rolagem).
 */
public final class Paging {
    public static final int PER_PAGE = 10, BUILTINS = 10;

    private Paging() {}

    public static int pageCount(int apps) {
        int first = PER_PAGE - BUILTINS;
        if (apps <= first) return 1;
        return 1 + (apps - first + PER_PAGE - 1) / PER_PAGE;
    }

    /** Indice do 1o jogo instalado na pagina. */
    public static int firstApp(int page) {
        return page == 0 ? 0 : (PER_PAGE - BUILTINS) + (page - 1) * PER_PAGE;
    }

    /** Quantos jogos instalados cabem na pagina. */
    public static int appSlots(int page) {
        return page == 0 ? PER_PAGE - BUILTINS : PER_PAGE;
    }

    public static int clamp(int page, int apps) {
        return Math.max(0, Math.min(page, pageCount(apps) - 1));
    }
}
