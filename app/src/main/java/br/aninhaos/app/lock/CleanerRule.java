package br.aninhaos.app.lock;

/**
 * #7 (v0.7.0): regra pura (sem Android, testada na JVM) de quais apps fechar em segundo plano.
 *
 * Fecha so app INSTALADO pelo usuario (jogos), que nao esta na frente nem visivel e que nao aparece na frente
 * ha pelo menos {@link #IDLE_MS}. Nunca fecha: o proprio Aninha, o app da frente, o teclado, nada do sistema.
 * O "ultimo uso" conhecido nunca e anterior ao inicio do servico: depois de o servico (re)comecar, nada e
 * fechado nos primeiros 10 min (nao se sabe ha quanto tempo o jogo foi usado).
 */
public final class CleanerRule {
    public static final long PERIOD_MS = 10 * 60_000L;
    public static final long IDLE_MS = 10 * 60_000L;
    /**
     * ActivityManager.RunningAppProcessInfo: FOREGROUND 100, PERCEPTIBLE 130 (ex.: tocando musica), VISIBLE 200
     * -> nunca fecha. 170 (CANT_SAVE_STATE) e como o 4.2 mostra o "app anterior" (ex.: Hair Salon depois do
     * Home): esse fecha, se estiver ha 10 min sem uso. 300/400/500: servico, fundo, vazio.
     */
    public static final int IMPORTANCE_FOREGROUND = 100, IMPORTANCE_PERCEPTIBLE = 130, IMPORTANCE_VISIBLE = 200;

    private CleanerRule() { }

    /**
     * @param importance       importancia do processo (100 frente, 130 perceptivel, 200 visivel, 300 servico, 400 fundo)
     * @param userApp          true = instalado pelo usuario (sem FLAG_SYSTEM / FLAG_UPDATED_SYSTEM_APP)
     * @param lastForeground   elapsedRealtime em que foi visto na frente pela ultima vez (0 = nunca)
     * @param serviceStart     elapsedRealtime do inicio do servico
     * @return null = fechar; senao o motivo de manter (para o log)
     */
    public static String keepReason(String pkg, String ownPkg, String foregroundPkg, String imePkg,
                                    boolean userApp, int importance, long lastForeground, long serviceStart, long now) {
        if (pkg == null || pkg.isEmpty()) return "sem pacote";
        if (pkg.equals(ownPkg)) return "aninha";
        if (pkg.equals(foregroundPkg)) return "na frente";
        if (pkg.equals(imePkg)) return "teclado";
        if (!userApp) return "sistema";
        if (importance == IMPORTANCE_FOREGROUND || importance == IMPORTANCE_PERCEPTIBLE || importance == IMPORTANCE_VISIBLE) return "visivel";
        long last = Math.max(lastForeground, serviceStart);
        if (now - last < IDLE_MS) return "usado ha pouco";
        return null;
    }

    /** Pacote do teclado a partir de Settings.Secure.DEFAULT_INPUT_METHOD ("pkg/.Classe"). */
    public static String imePackage(String defaultInputMethod) {
        if (defaultInputMethod == null) return null;
        int i = defaultInputMethod.indexOf('/');
        return i > 0 ? defaultInputMethod.substring(0, i) : defaultInputMethod;
    }
}
