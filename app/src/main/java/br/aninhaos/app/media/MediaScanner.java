package br.aninhaos.app.media;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Varre a pasta "Aninha" do cartao SD (Java puro, sem APIs Android: testavel na JVM).
 *
 * Estrutura esperada no cartao (nomes livres, maiusculas/minusculas tanto faz):
 *   Aninha/
 *     Filmes/      -> vira a categoria "Filmes"
 *     Desenhos/    -> vira a categoria "Desenhos"
 *       Peppa/     -> subpastas entram na categoria do 1o nivel
 *     Fotos/
 *     video_solto.mp4 -> categoria "Outros"
 *
 * Regras: ignora arquivos/pastas ocultos (".") e pastas com ".nomedia"; profundidade maxima 4;
 * no maximo MAX_ITEMS itens (protege a memoria com cartoes enormes).
 */
public final class MediaScanner {
    public static final String ROOT_FOLDER = "Aninha";
    public static final int MAX_DEPTH = 4;
    public static final int MAX_ITEMS = 3000;
    public static final String OTHERS = "Outros";

    /** Raizes candidatas do cartao SD no Galaxy Tab 3 Lite (4.2) e em outros aparelhos. */
    public static final String[] SD_ROOTS = {
            "/storage/extSdCard", "/mnt/extSdCard", "/storage/sdcard1", "/mnt/sdcard/external_sd",
            "/storage/external_SD", "/mnt/external_sd", "/storage/usbdisk"
    };

    private static final String[] VIDEO_EXT = {"mp4", "m4v", "3gp", "3g2", "mkv", "webm", "avi", "mov", "ts"};
    private static final String[] IMAGE_EXT = {"jpg", "jpeg", "png", "gif", "bmp", "webp"};

    public enum Type { VIDEO, IMAGE }

    public static final class Item {
        public final File file;
        public final Type type;
        public final String category;
        public final String title;

        Item(File f, Type t, String category) {
            this.file = f;
            this.type = t;
            this.category = category;
            this.title = prettyTitle(f.getName());
        }
    }

    public static final class Result {
        /** Pasta "Aninha" encontrada (ou null). */
        public File root;
        /** Categoria -> itens, na ordem de exibicao. */
        public final Map<String, List<Item>> categories = new LinkedHashMap<>();
        public int total;
        public boolean truncated;
    }

    private MediaScanner() {}

    /** Procura a pasta Aninha nas raizes dadas (a primeira que existir vence). */
    public static File findRoot(List<File> roots) {
        for (File r : roots) {
            if (r == null || !r.isDirectory() || !r.canRead()) continue;
            File[] kids = r.listFiles();
            if (kids == null) continue;
            for (File k : kids) {
                if (k.isDirectory() && k.getName().equalsIgnoreCase(ROOT_FOLDER)) return k;
            }
        }
        return null;
    }

    public static List<File> defaultRoots() {
        List<File> out = new ArrayList<>();
        for (String p : SD_ROOTS) out.add(new File(p));
        return out;
    }

    public static Result scan(File aninhaRoot) {
        Result res = new Result();
        res.root = aninhaRoot;
        if (aninhaRoot == null || !aninhaRoot.isDirectory()) return res;
        File[] kids = aninhaRoot.listFiles();
        if (kids == null) return res;
        sortByName(kids);
        List<Item> loose = new ArrayList<>();
        for (File k : kids) {
            if (res.total >= MAX_ITEMS) { res.truncated = true; break; }
            if (k.getName().startsWith(".")) continue;
            if (k.isDirectory()) {
                List<Item> items = new ArrayList<>();
                String cat = prettyTitle(k.getName());
                walk(k, cat, 1, items, res);
                if (!items.isEmpty()) {
                    List<Item> existing = res.categories.get(cat);
                    if (existing == null) res.categories.put(cat, items); else existing.addAll(items);
                }
            } else {
                Type t = typeOf(k.getName());
                if (t != null) { loose.add(new Item(k, t, OTHERS)); res.total++; }
            }
        }
        if (!loose.isEmpty()) res.categories.put(OTHERS, loose);
        return res;
    }

    private static void walk(File dir, String cat, int depth, List<Item> out, Result res) {
        if (depth > MAX_DEPTH || new File(dir, ".nomedia").exists()) return;
        File[] kids = dir.listFiles();
        if (kids == null) return;
        sortByName(kids);
        for (File k : kids) {
            if (res.total >= MAX_ITEMS) { res.truncated = true; return; }
            if (k.getName().startsWith(".")) continue;
            if (k.isDirectory()) {
                walk(k, cat, depth + 1, out, res);
            } else {
                Type t = typeOf(k.getName());
                if (t != null) { out.add(new Item(k, t, cat)); res.total++; }
            }
        }
    }

    public static Type typeOf(String name) {
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) return null;
        String ext = name.substring(dot + 1).toLowerCase(Locale.US);
        for (String e : VIDEO_EXT) if (e.equals(ext)) return Type.VIDEO;
        for (String e : IMAGE_EXT) if (e.equals(ext)) return Type.IMAGE;
        return null;
    }

    /** "02_o_patinho-feio.mp4" -> "O patinho feio". */
    public static String prettyTitle(String fileName) {
        String s = fileName;
        int dot = s.lastIndexOf('.');
        if (dot > 0) s = s.substring(0, dot);
        s = s.replace('_', ' ').replace('-', ' ').replace('.', ' ').trim();
        s = s.replaceFirst("^\\d{1,3}\\s+", ""); // remove numeracao inicial "01 "
        s = s.replaceAll("\\s+", " ").trim();
        if (s.isEmpty()) return fileName;
        return s.substring(0, 1).toUpperCase(new Locale("pt", "BR")) + s.substring(1);
    }

    /** Ordem natural: "Ep 2" antes de "Ep 10". */
    static void sortByName(File[] files) {
        java.util.Arrays.sort(files, new Comparator<File>() {
            @Override
            public int compare(File a, File b) { return naturalCompare(a.getName(), b.getName()); }
        });
    }

    static int naturalCompare(String a, String b) {
        int i = 0, j = 0;
        String x = a.toLowerCase(Locale.US), y = b.toLowerCase(Locale.US);
        while (i < x.length() && j < y.length()) {
            char ca = x.charAt(i), cb = y.charAt(j);
            if (Character.isDigit(ca) && Character.isDigit(cb)) {
                int si = i, sj = j;
                while (i < x.length() && Character.isDigit(x.charAt(i))) i++;
                while (j < y.length() && Character.isDigit(y.charAt(j))) j++;
                String na = x.substring(si, i).replaceFirst("^0+(?=.)", "");
                String nb = y.substring(sj, j).replaceFirst("^0+(?=.)", "");
                if (na.length() != nb.length()) return na.length() - nb.length();
                int c = na.compareTo(nb);
                if (c != 0) return c;
            } else {
                if (ca != cb) return ca - cb;
                i++;
                j++;
            }
        }
        return (x.length() - i) - (y.length() - j);
    }

    /** Lista as fotos tiradas pela camera do app (mais recentes primeiro). */
    public static List<Item> cameraPhotos(File dir) {
        List<Item> out = new ArrayList<>();
        if (dir == null) return out;
        File[] kids = dir.listFiles();
        if (kids == null) return out;
        for (File k : kids) {
            if (k.isFile() && !k.getName().startsWith(".") && typeOf(k.getName()) == Type.IMAGE && k.length() > 0) {
                out.add(new Item(k, Type.IMAGE, "Minhas fotos"));
            }
        }
        Collections.sort(out, new Comparator<Item>() {
            @Override
            public int compare(Item a, Item b) {
                long x = b.file.lastModified(), y = a.file.lastModified(); // Long.compare e API 19
                return x < y ? -1 : (x == y ? 0 : 1);
            }
        });
        return out;
    }
}
