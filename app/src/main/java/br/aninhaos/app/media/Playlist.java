package br.aninhaos.app.media;

/**
 * Fila do player (v0.7.3, pedido da familia): os videos da categoria aberta, comecando no que ela tocou.
 * Acabou um, toca o proximo; depois do ultimo, volta ao primeiro (o tempo de uso e a Hora de dormir e que param).
 * Video que nao abre e pulado; se nenhum da fila abrir, desiste (evita ficar pulando para sempre).
 * Logica pura (testada na JVM).
 */
public final class Playlist {
    private final int size;
    private int index, failsInRow;

    public Playlist(int size, int start) {
        this.size = Math.max(0, size);
        this.index = this.size == 0 ? 0 : Math.max(0, Math.min(start, this.size - 1));
    }

    public int size() { return size; }

    public int index() { return index; }

    public boolean hasMany() { return size > 1; }

    /** Proximo (com volta ao inicio). */
    public int next() {
        if (size > 0) index = (index + 1) % size;
        return index;
    }

    /** Anterior (com volta ao fim). */
    public int prev() {
        if (size > 0) index = (index - 1 + size) % size;
        return index;
    }

    /** Video abriu: zera a contagem de erros seguidos. */
    public void opened() { failsInRow = 0; }

    /** Video nao abriu: true = pular para o proximo; false = desistir (todos falharam). */
    public boolean failed() {
        failsInRow++;
        return size > 1 && failsInRow < size;
    }
}
