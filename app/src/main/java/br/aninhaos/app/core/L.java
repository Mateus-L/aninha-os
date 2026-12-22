package br.aninhaos.app.core;

/**
 * Idioma do Aninha OS (v0.9.0): portugues (padrao) ou ingles, escolhido na Area dos pais.
 *
 * Os textos ficam lado a lado no codigo: {@code L.t("Jogos", "Games")}. Assim quem le o codigo ve as duas
 * versoes juntas e nada fica sem traducao. (Se um dia entrar um 3o idioma, vale migrar para strings.xml.)
 * As falas gravadas seguem a mesma regra: em ingles o app procura primeiro "&lt;nome&gt;_en" (ver Voice).
 * Classe pura: os testes na JVM trocam o idioma com {@link #setEnglish(boolean)}.
 */
public final class L {
    public static final String PT = "pt", EN = "en";
    private static volatile boolean english;

    private L() {}

    public static boolean en() { return english; }

    public static void setEnglish(boolean on) { english = on; }

    public static String code() { return english ? EN : PT; }

    /** Muda a cada troca de idioma: as telas ja abertas se recriam ao voltar (KidActivity.onResume). */
    private static volatile int version;

    public static int version() { return version; }

    public static void bump() { version++; }

    /** Texto no idioma atual. */
    public static String t(String pt, String en) { return english ? en : pt; }


    public static java.util.Locale locale() { return english ? java.util.Locale.US : new java.util.Locale("pt", "BR"); }
}
