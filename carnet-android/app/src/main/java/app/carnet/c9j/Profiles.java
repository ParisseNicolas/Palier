package app.carnet.c9j;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Profils : noms de fichiers et de préférences par profil, validation des noms, effacement. Pur Java. Le profil « p1 » garde les noms d'origine, donc les données existantes ne sont pas déplacées. */
final class Profiles {
    private Profiles() {}

    static final String MAIN = "p1";
    static final int MAX = 8;

    static String fileName(String id) { return MAIN.equals(id) ? "carnet9j.json" : "carnet9j-" + id + ".json"; }
    static String prefsName(String id) { return MAIN.equals(id) ? "carnet-app" : "carnet-app-" + id; }
    static String draftName(String id) { return MAIN.equals(id) ? "gs-draft.json" : "gs-draft-" + id + ".json"; }

    static boolean validId(String id) { return id != null && id.matches("^p[0-9]{1,4}$"); }

    /** Nom nettoyé (espaces réduits, 24 caractères au plus), ou null s'il est vide. */
    static String cleanName(String s) {
        if (s == null) return null;
        String t = s.trim().replaceAll("\\s+", " ");
        if (t.isEmpty()) return null;
        return t.length() > 24 ? t.substring(0, 24).trim() : t;
    }

    static List<String> parseIds(String csv) {
        List<String> out = new ArrayList<>();
        if (csv != null) for (String x : csv.split(",")) if (validId(x.trim()) && !out.contains(x.trim())) out.add(x.trim());
        if (!out.contains(MAIN)) out.add(0, MAIN);
        return out;
    }

    static String joinIds(List<String> ids) { return String.join(",", ids); }

    /** Premier identifiant libre : p2, p3, ... */
    static String nextId(List<String> ids) {
        for (int i = 2; i < 10000; i++) if (!ids.contains("p" + i)) return "p" + i;
        return null;
    }

    /** Message d'erreur si le nom ne peut pas servir à un nouveau profil, sinon null. */
    static String checkNew(String name, List<String> names) {
        String c = cleanName(name);
        if (c == null) return "Donne un nom au profil.";
        for (String n : names) if (n.equalsIgnoreCase(c)) return "Ce nom existe déjà.";
        if (names.size() >= MAX) return "Huit profils au plus.";
        return null;
    }

    /** Fichiers qui composent les données d'un profil : fichier, copie précédente, fichier temporaire. */
    static List<File> dataFiles(File f) { return Arrays.asList(f, new File(f.getPath() + ".prev"), new File(f.getPath() + ".tmp")); }

    /** Garde une copie du fichier de données (une seule, remplacée à chaque fois) puis supprime les fichiers du profil. */
    static void backupAndWipe(File f, File draft) throws IOException {
        if (f.exists()) Files.copy(f.toPath(), new File(f.getPath() + ".avant-reset").toPath(), StandardCopyOption.REPLACE_EXISTING);
        for (File x : dataFiles(f)) if (x.exists() && !x.delete()) throw new IOException("Suppression impossible : " + x.getName());
        if (draft != null && draft.exists()) draft.delete();
    }

    /** Suppression complète d'un profil, copie de sécurité comprise. */
    static void deleteAll(File f, File draft) {
        for (File x : dataFiles(f)) x.delete();
        new File(f.getPath() + ".avant-reset").delete();
        if (draft != null) draft.delete();
    }
}
