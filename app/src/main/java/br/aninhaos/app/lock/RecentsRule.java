package br.aninhaos.app.lock;

import java.util.List;

/**
 * Regra pura (testada na JVM) do "segurar o Home" (pedido da familia 05/12): segurar o botao Home do
 * tablet abre a lista de apps recentes do Android (SystemUI). O app nao consegue mudar o que o botao
 * faz (isso e do sistema), entao o LockService vigia a tela e, quando a lista aparece, devolve a
 * crianca para onde ela estava.
 */
public final class RecentsRule {
    private RecentsRule() { }

    /** Com a tela acesa: de quanto em quanto tempo olha o que esta na frente. */
    public static final long PERIOD_MS = 250;

    /** A tela da frente e a lista de recentes (ou o gerenciador de tarefas da Samsung)? */
    public static boolean isRecents(String pkg, String cls) {
        if (pkg == null) return false;
        if ("com.android.systemui".equals(pkg)) return cls != null && cls.contains(".recent.");
        return "com.sec.android.app.controlpanel".equals(pkg); // "Gerenciador de tarefas" da Samsung
    }

    /**
     * Para qual tarefa voltar: a primeira, abaixo da lista de recentes, que nao seja do sistema
     * (SystemUI/gerenciador). -1 = nenhuma serve (aí vai para a tela inicial do Aninha).
     * pkgs/clss: pacotes e classes do topo de cada tarefa, da frente para tras.
     */
    public static int returnTo(List<String> pkgs, List<String> clss) {
        for (int i = 1; i < pkgs.size(); i++) {
            String p = pkgs.get(i);
            if (p == null || isRecents(p, clss.get(i)) || "com.android.systemui".equals(p)) continue;
            return i;
        }
        return -1;
    }
}
