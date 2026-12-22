package br.aninhaos.app.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Personalizacao da familia (v0.9.0). O Aninha OS publico e neutro: serve para qualquer crianca e familia.
 * Uma familia pode personalizar o seu tablet com res/raw/familia.properties (camada "private/", fora do
 * repositorio publico; ver docs/customization.md):
 *   crianca=Lia                          -> "Bom dia, Lia!", "jogos que Lia pode usar"
 *   area_pais.pt=Area da mamae Bia       -> titulo da Area dos pais (e .en=...)
 *   palavras.pt=LIA:nome_lia             -> palavras extras no "Palavras" do jogo Letras (antes das
 *   palavras.en=LIA:nome_lia                universais), com a fala de cada uma (res/raw da camada)
 *   letras.pt=LIAEOUBCDFGMNPSV           -> ordem das letras (ex.: as do nome da crianca primeiro)
 * Sem o arquivo: textos neutros e ordem padrao. Parsing puro (testado na JVM); a leitura do raw fica em load().
 */
public final class Family {
    public final String child;
    private final Properties p;

    public Family(Properties p) {
        this.p = p == null ? new Properties() : p;
        this.child = this.p.getProperty("crianca", "").trim();
    }

    private String get(String key, boolean en) {
        String v = p.getProperty(key + (en ? ".en" : ".pt"));
        return v == null ? null : v.trim();
    }

    public String parentArea(boolean en) {
        String v = get("area_pais", en);
        return v != null && v.length() > 0 ? v : (en ? "Parents' area" : "Área dos pais");
    }

    /** "Bom dia, Aninha!" ou so "Bom dia!". */
    public String greet(String base, String punct) {
        return child.length() > 0 ? base + ", " + child + punct : base + punct;
    }

    /** Palavras extras (texto e fala) para o jogo Letras, na ordem do arquivo. */
    public List<String[]> words(boolean en) {
        List<String[]> out = new ArrayList<>();
        String v = get("palavras", en);
        if (v == null || v.length() == 0) return out;
        for (String item : v.split(",")) {
            String[] kv = item.trim().split(":");
            if (kv.length == 2 && kv[0].trim().length() > 0) out.add(new String[]{kv[0].trim().toUpperCase(), kv[1].trim()});
        }
        return out;
    }

    /** Ordem das letras do jogo Letras (ou null = padrao do idioma). */
    public String letterOrder(boolean en) {
        String v = get("letras", en);
        return v == null || v.length() == 0 ? null : v.toUpperCase();
    }

    private static Family cached;

    /** Le res/raw/familia.properties, se existir na build (camada privada). */
    public static synchronized Family get(android.content.Context c) {
        if (cached != null) return cached;
        Properties p = new Properties();
        int id = c.getResources().getIdentifier("familia", "raw", c.getPackageName());
        if (id != 0) {
            java.io.InputStream in = null;
            try {
                in = c.getResources().openRawResource(id);
                p.load(new java.io.InputStreamReader(in, "UTF-8"));
            } catch (java.io.IOException | RuntimeException e) {
                AppLog.w("familia.properties", e);
            } finally {
                if (in != null) try { in.close(); } catch (java.io.IOException ignored) { }
            }
        }
        cached = new Family(p);
        return cached;
    }
}
