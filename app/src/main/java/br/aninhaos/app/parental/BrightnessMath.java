package br.aninhaos.app.parental;

/** Conta do brilho (sem Android, testada na JVM): porcentagem da tela <-> nivel 0..255 do sistema. */
public final class BrightnessMath {
    /** Minimo de 10%: com 0 a tela fica preta e parece que o tablet desligou. */
    public static final int MIN_PCT = 10, MAX_PCT = 100;

    private BrightnessMath() { }

    public static int toLevel(int pct) {
        int p = Math.max(MIN_PCT, Math.min(MAX_PCT, pct));
        return Math.round(p * 255f / 100f);
    }

    public static int toPct(int level) {
        int p = Math.round(Math.max(0, Math.min(255, level)) * 100f / 255f);
        return Math.max(MIN_PCT, Math.min(MAX_PCT, p));
    }
}
