package br.aninhaos.app.lock;

/**
 * Quem esta na frente agora, para o LockService nao cobrir com a tela de descanso
 * uma tela dos responsaveis (PIN, area dos responsaveis, escolha de jogos).
 * Contador simples no processo do app (as telas rodam todas na thread principal).
 */
public final class Guard {
    private static int admin;

    private Guard() {}

    public static synchronized void adminResumed() { admin++; }

    public static synchronized void adminPaused() { admin = Math.max(0, admin - 1); }

    public static synchronized boolean adminOnTop() { return admin > 0; }
}
