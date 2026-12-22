package br.aninhaos.app.games;

/** Regras do Jogo da memoria (logica pura, testada na JVM). */
public final class MemoryLogic {
    /** Tabuleiros (linhas, colunas): 3 pares -> 4 pares -> 6 pares. */
    public static final int[][] LEVELS = {{2, 3}, {2, 4}, {3, 4}};
    /** v0.10.5 (pedido do papai): so fica mais dificil depois de 3 partidas completas no mesmo tamanho. */
    public static final int WINS_PER_LEVEL = 3;

    private MemoryLogic() {}

    /** Nivel (indice em LEVELS) depois de `wins` partidas completas nesta abertura do jogo. */
    public static int levelFor(int wins) {
        return Math.max(0, Math.min(wins / WINS_PER_LEVEL, LEVELS.length - 1));
    }
}
