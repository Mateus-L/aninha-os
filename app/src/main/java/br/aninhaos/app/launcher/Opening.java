package br.aninhaos.app.launcher;

/**
 * Regras da abertura do Aninha OS (logica pura, testada na JVM).
 *
 * A abertura aparece UMA vez por boot, na primeira vez que a Home e criada depois de ligar o tablet,
 * nao importa quanto o Android demorou para iniciar. (A versao antiga so aparecia se a Home abrisse
 * ate 2 min depois de ligar; neste tablet o boot costuma passar disso, por isso a familia nunca a viu.)
 * Identidade do boot: /proc/sys/kernel/random/boot_id (muda a cada boot); sem ele, o instante do boot
 * (relogio - tempo ligado) arredondado.
 */
public final class Opening {
    /** Duracao da animacao (ms), sem contar o "sumir" de 450 ms. */
    public static final long DURATION_MS = 6800;
    public static final long FADE_MS = 450;

    private Opening() {}

    /** Mostrar a abertura? bootId = boot atual; lastShown = boot em que ja mostrou (ou null). */
    public static boolean shouldShow(String bootId, String lastShown) {
        if (bootId == null || bootId.length() == 0) return false;
        return !bootId.equals(lastShown);
    }

    /** Identidade alternativa: instante do boot em minutos (o relogio pode andar alguns segundos). */
    public static String fallbackBootId(long nowMs, long elapsedMs) {
        return "t" + Math.round((nowMs - elapsedMs) / 60000.0);
    }

    /** Quique de queda: 0..1 → 0 (no alto) .. 1 (no lugar), passando do ponto e voltando. */
    public static float bounce(float u) {
        if (u <= 0f) return 0f;
        if (u >= 1f) return 1f;
        // queda acelerada ate 60%, depois dois quiques amortecidos
        if (u < 0.6f) { float a = u / 0.6f; return a * a; }
        if (u < 0.85f) { float a = (u - 0.6f) / 0.25f; return 1f - 0.12f * (float) Math.sin(Math.PI * a); }
        float a = (u - 0.85f) / 0.15f;
        return 1f - 0.04f * (float) Math.sin(Math.PI * a);
    }

    /** Suaviza 0..1 (comeco e fim devagar). */
    public static float smooth(float u) {
        u = Math.max(0f, Math.min(1f, u));
        return u * u * (3f - 2f * u);
    }

    /** Progresso 0..1 de um trecho [from, to] (ms) da animacao. */
    public static float span(long t, long from, long to) {
        if (t <= from) return 0f;
        if (t >= to) return 1f;
        return (t - from) / (float) (to - from);
    }

    /** Teto de um quadro no relogio da animacao: se o tablet engasgar, a animacao espera (nao pula nem perde o som). */
    public static final long MAX_STEP_MS = 50;

    /**
     * Portao da abertura (v0.10.5). No boot o Android ainda esta carregando: os quadros saiam a 1-2 por segundo e os
     * sons tocavam no tempo certo, entao a familia ouvia a abertura sem ver. Agora a tela fica num ceu de noite com
     * estrelas piscando (leve) ate o sistema "acalmar", e so ai a abertura comeca do inicio.
     * Pronto quando: boot terminado, animacao do Android parou, a janela tem foco, os sons carregaram, os quadros
     * estao fluindo (< FRAME_OK_MS) ha SMOOTH_MS seguidos e o processador esta pelo menos IDLE_MIN ocioso.
     * Dado desconhecido (nao deu para ler) nao segura. Seguranca: depois de MAX_WAIT_MS comeca de qualquer jeito.
     */
    public static final class Gate {
        public static final long MAX_WAIT_MS = 90000, SMOOTH_MS = 1500, FRAME_OK_MS = 45;
        public static final float IDLE_MIN = 0.35f;
        private long smoothFor;
        private String why = "esperando";

        /**
         * @param frameMs intervalo desde o quadro anterior
         * @param bootDone sys.boot_completed=1 e a animacao de boot do Android parou (ou nao deu para ler)
         * @param idle fracao ociosa do processador no ultimo meio segundo (0..1), ou &lt; 0 se nao deu para ler
         * @param waited ms desde que a tela de espera apareceu
         */
        public boolean feed(long frameMs, boolean bootDone, boolean focus, boolean soundsReady, float idle, long waited) {
            if (waited >= MAX_WAIT_MS) { why = "tempo maximo"; return true; }
            if (!bootDone) { smoothFor = 0; why = "boot"; return false; }
            if (!focus) { smoothFor = 0; why = "foco"; return false; }
            if (!soundsReady) { smoothFor = 0; why = "sons"; return false; }
            if (frameMs > FRAME_OK_MS) { smoothFor = 0; why = "quadros"; return false; }
            smoothFor += frameMs;
            if (idle >= 0 && idle < IDLE_MIN) { why = "processador"; return false; }
            if (smoothFor < SMOOTH_MS) { why = "quadros"; return false; }
            why = "pronto";
            return true;
        }

        /** O que esta segurando (para o log). */
        public String why() { return why; }
    }

    /** Fracao ociosa entre duas leituras da 1a linha de /proc/stat ("cpu  user nice system idle iowait ..."). */
    public static float idleFraction(long[] before, long[] after) {
        if (before == null || after == null || before.length < 4 || after.length < 4) return -1f;
        long tot = 0, idle = 0;
        for (int i = 0; i < Math.min(before.length, after.length); i++) {
            long d = after[i] - before[i];
            if (d < 0) return -1f;
            tot += d;
            if (i == 3 || i == 4) idle += d; // idle + iowait
        }
        return tot <= 0 ? -1f : idle / (float) tot;
    }

    /** Le os numeros da linha "cpu ..." de /proc/stat (null se nao for essa linha). */
    public static long[] parseCpuLine(String line) {
        if (line == null || !line.startsWith("cpu ")) return null;
        String[] f = line.trim().split("\\s+");
        long[] v = new long[Math.min(7, f.length - 1)];
        try {
            for (int i = 0; i < v.length; i++) v[i] = Long.parseLong(f[i + 1]);
        } catch (NumberFormatException e) {
            return null;
        }
        return v;
    }
}
