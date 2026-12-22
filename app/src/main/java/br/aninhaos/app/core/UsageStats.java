package br.aninhaos.app.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Resumo semanal de uso (logica pura, testada na JVM).
 *
 * O que e guardado (so no tablet, sem internet): quantos segundos de tela acesa em cada tela/jogo por dia,
 * e quantos segundos por hora do dia. Nada de conteudo, nada de fotos, nada de toques. Apagado com 8 semanas.
 */
public final class UsageStats {
    private UsageStats() { }

    public static final int KEEP_DAYS = 56;

    /** Uma linha do banco: dia (epoch day local), chave (tela ou "app:pacote") e segundos. */
    public static final class Row {
        public final long day;
        public final String key;
        public final long secs;

        public Row(long day, String key, long secs) { this.day = day; this.key = key; this.secs = secs; }
    }

    public static final class Summary {
        public final long[] perDay = new long[7]; // [0] = 6 dias atras ... [6] = hoje
        public long week, prevWeek;
        public int activeDays;
        public final List<Row> top = new ArrayList<>(); // day = 0
        public int peakBucket = -1;                     // 0 madrugada, 1 manha, 2 tarde, 3 noite
        public long peakSecs;
    }

    /** Dia local (epoch day) de um instante, dado o deslocamento do fuso naquele instante. */
    public static long localDay(long millis, long tzOffsetMs) {
        long t = millis + tzOffsetMs, d = t / 86_400_000L;
        return (t % 86_400_000L != 0 && t < 0) ? d - 1 : d; // floorDiv (Math.floorDiv so existe na API 24)
    }

    /** Hora do dia -> periodo: 0 madrugada (0-6h), 1 manha (6-12h), 2 tarde (12-18h), 3 noite (18-24h). */
    public static int bucket(int hour) { return Math.max(0, Math.min(3, hour / 6)); }

    public static final String[] BUCKET_NAMES = {"de madrugada (0h–6h)", "de manhã (6h–12h)", "à tarde (12h–18h)", "à noite (18h–24h)"};
    public static final String[] BUCKET_NAMES_EN = {"overnight (0–6h)", "in the morning (6–12h)", "in the afternoon (12–18h)", "in the evening (18–24h)"};

    public static String bucketName(int b) { return (L.en() ? BUCKET_NAMES_EN : BUCKET_NAMES)[Math.max(0, Math.min(3, b))]; }

    /**
     * @param today  dia local de hoje
     * @param daily  linhas por (dia, chave) — pode conter dias fora da janela (ignorados)
     * @param hourly linhas por (dia, "hora") com key = hora 0..23 em texto
     */
    public static Summary summarize(long today, List<Row> daily, List<Row> hourly) {
        Summary s = new Summary();
        Map<String, Long> byKey = new HashMap<>();
        for (Row r : daily) {
            long age = today - r.day;
            if (age >= 0 && age < 7) {
                s.perDay[(int) (6 - age)] += r.secs;
                s.week += r.secs;
                Long cur = byKey.get(r.key);
                byKey.put(r.key, (cur == null ? 0 : cur) + r.secs);
            } else if (age >= 7 && age < 14) {
                s.prevWeek += r.secs;
            }
        }
        for (long d : s.perDay) if (d >= 60) s.activeDays++;
        List<Row> all = new ArrayList<>();
        for (Map.Entry<String, Long> e : byKey.entrySet()) all.add(new Row(0, e.getKey(), e.getValue()));
        Collections.sort(all, new Comparator<Row>() {
            @Override
            public int compare(Row a, Row b) {
                int c = b.secs < a.secs ? -1 : b.secs > a.secs ? 1 : 0; // Long.compare so na API 19
                return c != 0 ? c : a.key.compareTo(b.key);
            }
        });
        for (int i = 0; i < all.size() && i < 5; i++) if (all.get(i).secs >= 60) s.top.add(all.get(i));
        long[] buckets = new long[4];
        for (Row r : hourly) {
            long age = today - r.day;
            if (age < 0 || age >= 7) continue;
            try { buckets[bucket(Integer.parseInt(r.key))] += r.secs; } catch (NumberFormatException ignored) { }
        }
        for (int b = 0; b < 4; b++) if (buckets[b] > s.peakSecs) { s.peakSecs = buckets[b]; s.peakBucket = b; }
        return s;
    }

    /** "1 h 05 min", "45 min", "menos de 1 min". */
    public static String duration(long secs) {
        long min = secs / 60;
        if (min < 1) return br.aninhaos.app.core.L.t("menos de 1 min", "less than 1 min");
        if (min < 60) return min + " min";
        long h = min / 60, m = min % 60;
        return m == 0 ? h + " h" : h + " h " + (m < 10 ? "0" : "") + m + " min";
    }

    /** Nome amigavel das telas do Aninha (chave = nome curto da classe). Jogos instalados sao tratados fora. */
    public static String label(String key) {
        switch (key) {
            case "HomeActivity": return br.aninhaos.app.core.L.t("Tela inicial", "Home screen");
            case "GamesActivity": return br.aninhaos.app.core.L.t("Tela Jogos", "Games screen");
            case "BubblesActivity": return br.aninhaos.app.core.L.t("Bolhas", "Bubbles");
            case "MemoryActivity": return br.aninhaos.app.core.L.t("Memória", "Memory");
            case "PaintActivity": return br.aninhaos.app.core.L.t("Pintar", "Paint");
            case "XylophoneActivity": return br.aninhaos.app.core.L.t("Xilofone", "Xylophone");
            case "PathGameActivity": return br.aninhaos.app.core.L.t("Caminho", "Path");
            case "PetActivity": return br.aninhaos.app.core.L.t("Gatinha", "Kitty");
            case "BlocksActivity": return br.aninhaos.app.core.L.t("Blocos", "Blocks");
            case "ToolsActivity": return br.aninhaos.app.core.L.t("Ferramentas", "Toys");
            case "CarActivity": return br.aninhaos.app.core.L.t("Carrinho", "Car");
            case "BedtimeActivity": return br.aninhaos.app.core.L.t("Hora de dormir", "Bedtime");
            case "MediaActivity":
            case "ViewerActivity":
            case "PlayerActivity": return br.aninhaos.app.core.L.t("Fotos e filmes", "Photos & videos");
            case "LettersActivity": return L.t("Letras", "Letters");
            case "CameraActivity": return br.aninhaos.app.core.L.t("Câmera", "Camera");
            default: return key;
        }
    }

    /** Chave guardada para uma tela do Aninha (as tres telas de fotos/filmes contam juntas). */
    public static String keyFor(String className) {
        if (className.equals("ViewerActivity") || className.equals("PlayerActivity")) return "MediaActivity";
        return className;
    }

    /** Telas que NAO contam como uso da crianca (bloqueio, PIN, area dos pais, descanso). */
    public static boolean ignored(String className) {
        return className.equals("LockActivity") || className.equals("PinActivity") || className.equals("ParentalActivity")
                || className.equals("AppPickerActivity") || className.equals("TimeUpActivity");
    }
}
