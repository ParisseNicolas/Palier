package app.carnet.c9j;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Données du carnet : même schéma que le site (clé de stockage carnet9j-v1, champ v = 1).
 * L'état est une arborescence de Map et de List, ce qui garantit qu'une sauvegarde du site
 * s'importe et se réexporte sans perte (champs inconnus compris).
 */
final class Data {
    private Data() {}

    /** Valeurs par défaut, identiques à defaults() du site. */
    private static final String DEFAULTS =
        "{\"v\":1,\"settings\":{\"refMode\":\"1rm\",\"tmFactor\":90,\"rounding\":2.5,\"bodyweight\":\"\",\"amrap\":false,"
      + "\"rhrThreshold\":5,\"incHaut\":2.5,\"incBas\":5,\"pauseReduce\":5},"
      + "\"maxes\":{},\"maxHist\":[],\"cardioHist\":[],\"fcmaxHist\":[],\"measured\":[],"
      + "\"rampPrefs\":{\"warm\":\"\",\"first\":\"\",\"step\":10},"
      + "\"cycles\":{\"c5\":{\"name\":\"Cycle 5\",\"sets\":[[5,65],[5,70],[5,85]]},"
      + "\"c3\":{\"name\":\"Cycle 3\",\"sets\":[[3,70],[3,80],[3,90]]},"
      + "\"c531\":{\"name\":\"Cycle 5/3/1\",\"sets\":[[5,75],[3,85],[1,95]]},"
      + "\"rec\":{\"name\":\"Cycle de récupération\",\"sets\":[[5,40],[5,50],[5,60]]}},"
      + "\"cardioPlan\":{\"normal\":{\"J1\":[\"rien\",0],\"J2\":[\"facile\",30],\"J3\":[\"frac\",50],\"J4\":[\"facile\",40],"
      + "\"J5\":[\"rien\",0],\"J6\":[\"facile\",75],\"J7\":[\"rien\",0],\"J8\":[\"frac\",50],\"J9\":[\"facile\",60]},"
      + "\"deload\":{\"J1\":[\"rien\",0],\"J2\":[\"rien\",0],\"J3\":[\"facile\",45],\"J4\":[\"rien\",0],\"J5\":[\"rien\",0],"
      + "\"J6\":[\"facile\",45],\"J7\":[\"rien\",0],\"J8\":[\"rien\",0],\"J9\":[\"facile\",45]}},"
      + "\"plan\":null,\"logs\":{},\"wellness\":{},\"archive\":[],\"pauses\":[],\"archiveLogs\":[]}";

    @SuppressWarnings("unchecked")
    static Map<String, Object> defaults() {
        try {
            return (Map<String, Object>) Json.parse(DEFAULTS);
        } catch (Json.ParseError e) {
            throw new IllegalStateException(e);
        }
    }

    static boolean isObj(Object o) { return o instanceof Map; }

    /** merge() du site : fusion récursive, sauf maxes, logs et wellness qui sont remplacés en bloc. */
    @SuppressWarnings("unchecked")
    static Map<String, Object> merge(Map<String, Object> base, Map<String, Object> extra) {
        for (Map.Entry<String, Object> e : extra.entrySet()) {
            String k = e.getKey();
            Object ev = e.getValue(), bv = base.get(k);
            if (isObj(bv) && isObj(ev) && !k.equals("maxes") && !k.equals("logs") && !k.equals("wellness")) {
                merge((Map<String, Object>) bv, (Map<String, Object>) ev);
            } else {
                base.put(k, ev);
            }
        }
        return base;
    }

    /** Même contrôle que bkParse() du site : objet JSON avec v = 1 et un objet settings. Sinon null. */
    @SuppressWarnings("unchecked")
    static Map<String, Object> parse(String text) {
        if (text == null) return null;
        if (!text.isEmpty() && text.charAt(0) == '﻿') text = text.substring(1);
        try {
            Object o = Json.parse(text);
            if (!(o instanceof Map)) return null;
            Map<String, Object> m = (Map<String, Object>) o;
            Object v = m.get("v");
            if (!(v instanceof Double) || ((Double) v) != 1.0 || !isObj(m.get("settings"))) return null;
            return merge(defaults(), m);
        } catch (Json.ParseError e) {
            return null;
        }
    }

    static String toJson(Map<String, Object> s) { return Json.stringify(s); }

    static boolean isEmpty(Map<String, Object> s) { return toJson(s).equals(toJson(defaults())); }

    /** Résumé des quantités, pour contrôler un import. */
    @SuppressWarnings("unchecked")
    static List<String> summary(Map<String, Object> s) {
        List<String> out = new ArrayList<>();
        out.add("Charges maximales : " + size(s.get("maxes")));
        out.add("Historique des maxes : " + size(s.get("maxHist")));
        out.add("FC max enregistrées : " + size(s.get("fcmaxHist")));
        out.add("Mesures de forme (VO2max) : " + size(s.get("cardioHist")));
        out.add("Mesures du matin et bien-être : " + size(s.get("wellness")));
        out.add("Séances mesurées (courbes) : " + size(s.get("measured")));
        out.add("Journaux de séances : " + size(s.get("logs")));
        out.add("Macro-cycles archivés : " + size(s.get("archive")));
        out.add("Pauses : " + size(s.get("pauses")));
        Object p = s.get("plan");
        out.add("Plan en cours : " + (p instanceof Map ? "début le " + ((Map<String, Object>) p).get("start") : "aucun"));
        return out;
    }

    private static int size(Object o) {
        if (o instanceof Map) return ((Map<?, ?>) o).size();
        if (o instanceof List) return ((List<?>) o).size();
        return 0;
    }

    /* ---------- fichier dans l'espace privé de l'application ---------- */

    /** Écrit dans un fichier temporaire, force l'écriture, conserve l'ancienne version en .prev, puis renomme. */
    static void save(File f, Map<String, Object> s) throws IOException {
        byte[] b = toJson(s).getBytes(StandardCharsets.UTF_8);
        File tmp = new File(f.getPath() + ".tmp");
        try (FileOutputStream o = new FileOutputStream(tmp)) {
            o.write(b);
            o.getFD().sync();
        }
        File prev = new File(f.getPath() + ".prev");
        if (f.exists()) {
            if (prev.exists() && !prev.delete()) throw new IOException("Impossible de remplacer " + prev);
            if (!f.renameTo(prev)) throw new IOException("Impossible de conserver l'ancienne version");
        }
        if (!tmp.renameTo(f)) throw new IOException("Impossible de finaliser l'écriture");
    }

    /**
     * Lit le fichier ; s'il est illisible, tente la version précédente (.prev).
     * Renvoie les valeurs par défaut seulement si aucun fichier n'existe (premier lancement).
     * Renvoie null si des fichiers existent mais aucun n'est lisible : l'appelant ne doit alors rien écrire
     * (même règle que le site : ne jamais écraser des données par un carnet vide).
     */
    static Map<String, Object> load(File f) {
        boolean any = false;
        for (File c : new File[]{f, new File(f.getPath() + ".prev")}) {
            if (!c.exists()) continue;
            any = true;
            try {
                Map<String, Object> m = parse(readAll(c));
                if (m != null) return m;
            } catch (IOException ignored) { }
        }
        return any ? null : defaults();
    }

    static String readAll(File f) throws IOException {
        try (FileInputStream in = new FileInputStream(f)) {
            return readAll(in);
        }
    }

    /** Lecture complète d'un flux, sans readAllBytes (absent avant Android 13). Limite de taille : 64 Mo. */
    static String readAll(java.io.InputStream in) throws IOException {
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(1 << 16);
        byte[] buf = new byte[1 << 14];
        int n;
        while ((n = in.read(buf)) > 0) {
            o.write(buf, 0, n);
            if (o.size() > 64 * 1024 * 1024) throw new IOException("Fichier trop volumineux");
        }
        return new String(o.toByteArray(), StandardCharsets.UTF_8);
    }
}
