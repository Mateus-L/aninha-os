package br.aninhaos.app.games;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * "Caminho do bichinho" (B6): logica pura, sem Android, testada na JVM (tests/RunTests).
 * Grade N x N; a gatinha sai do inicio e precisa chegar no biscoito seguindo a fila de setas.
 * Setas ABSOLUTAS (como nas cartinhas impressas): cima, direita, baixo, esquerda. A gatinha nao gira.
 */
public final class PathLevels {
    public static final int UP = 0, RIGHT = 1, DOWN = 2, LEFT = 3;
    static final int[] DR = {-1, 0, 1, 0};
    static final int[] DC = {0, 1, 0, -1};

    /** Uma fase. rocks: celulas bloqueadas {linha, coluna}. allowed: setas que aparecem. */
    public static final class Level {
        public final int size, startR, startC, goalR, goalC;
        public final int[][] rocks;
        public final int[] allowed;

        Level(int size, int sr, int sc, int gr, int gc, int[] allowed, int[]... rocks) {
            this.size = size;
            startR = sr;
            startC = sc;
            goalR = gr;
            goalC = gc;
            this.allowed = allowed;
            this.rocks = rocks;
        }

        public boolean isRock(int r, int c) {
            for (int[] k : rocks) if (k[0] == r && k[1] == c) return true;
            return false;
        }

        public boolean inside(int r, int c) { return r >= 0 && c >= 0 && r < size && c < size; }

        /** Menor numero de setas (BFS com as setas permitidas). -1 = impossivel. */
        public int optimal() {
            int[][] dist = new int[size][size];
            for (int[] row : dist) java.util.Arrays.fill(row, -1);
            ArrayDeque<int[]> q = new ArrayDeque<>();
            dist[startR][startC] = 0;
            q.add(new int[]{startR, startC});
            while (!q.isEmpty()) {
                int[] p = q.poll();
                if (p[0] == goalR && p[1] == goalC) return dist[p[0]][p[1]];
                for (int d : allowed) {
                    int r = p[0] + DR[d], c = p[1] + DC[d];
                    if (inside(r, c) && !isRock(r, c) && dist[r][c] < 0) {
                        dist[r][c] = dist[p[0]][p[1]] + 1;
                        q.add(new int[]{r, c});
                    }
                }
            }
            return -1;
        }

        /** Quantas setas cabem na fila: o necessario + 2 de folga (para errar e corrigir), no maximo 8. */
        public int maxQueue() { return Math.min(8, optimal() + 2); }
    }

    private static final int[] U = {UP}, R = {RIGHT}, UR = {UP, RIGHT}, DRt = {DOWN, RIGHT}, URD = {UP, RIGHT, DOWN},
            ALL = {UP, RIGHT, DOWN, LEFT};

    /** 12 fases, da reta ao labirintinho. Mudou alguma? rode scripts/test.sh: o teste confere que todas tem solucao. */
    public static final Level[] LEVELS = {
            new Level(3, 2, 1, 1, 1, U),                                    // 1: um passo para cima
            new Level(3, 2, 1, 0, 1, U),                                    // 2: dois passos
            new Level(3, 2, 0, 2, 2, R),                                    // 3: para o lado
            new Level(3, 2, 0, 1, 1, UR),                                   // 4: primeira curva
            new Level(3, 2, 0, 0, 2, UR),                                   // 5: escadinha
            new Level(3, 0, 0, 2, 2, DRt),                                  // 6: descendo
            new Level(3, 2, 0, 2, 2, URD, new int[]{2, 1}),                 // 7: primeira pedra
            new Level(3, 0, 2, 2, 0, ALL, new int[]{1, 1}),                 // 8: todas as setas
            new Level(4, 3, 0, 0, 3, ALL, new int[]{2, 1}, new int[]{1, 2}),
            new Level(4, 3, 3, 0, 0, ALL, new int[]{1, 1}, new int[]{2, 2}, new int[]{3, 1}),
            new Level(4, 0, 0, 3, 3, ALL, new int[]{0, 1}, new int[]{1, 1}, new int[]{2, 3}, new int[]{3, 1}),
            new Level(4, 3, 0, 0, 0, ALL, new int[]{2, 0}, new int[]{2, 1}, new int[]{0, 1}, new int[]{1, 3}),
    };

    /** Resultado de rodar a fila. path inclui o inicio. bumpAt = indice da seta que bateu (-1 = nao bateu). */
    public static final class Run {
        public final List<int[]> path = new ArrayList<>();
        public int bumpAt = -1;
        public boolean success;
        /** Indice da seta em que chegou no biscoito (o resto da fila e ignorado: chegou, ganhou). */
        public int goalAt = -1;
    }

    private PathLevels() {}

    public static Run run(Level lv, List<Integer> cmds) {
        Run out = new Run();
        int r = lv.startR, c = lv.startC;
        out.path.add(new int[]{r, c});
        for (int i = 0; i < cmds.size(); i++) {
            int d = cmds.get(i);
            int nr = r + DR[d], nc = c + DC[d];
            if (!lv.inside(nr, nc) || lv.isRock(nr, nc)) {
                out.bumpAt = i; // bate (borda ou pedra), para ali
                return out;
            }
            r = nr;
            c = nc;
            out.path.add(new int[]{r, c});
            if (r == lv.goalR && c == lv.goalC) {
                out.success = true;
                out.goalAt = i;
                return out;
            }
        }
        return out;
    }
}
