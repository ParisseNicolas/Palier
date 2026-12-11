package app.carnet.c9j;

import java.io.File;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

/** Vérifications du noyau : aller-retour JSON, import, stockage atomique, rapport. Usage : CoreCheck <dossier> <textes.json> */
public class CoreCheck {
    static int ko = 0, ok = 0;
    static void check(String n, boolean c) { if (c) ok++; else { ko++; System.out.println("ECHEC " + n); } }

    public static void main(String[] a) throws Exception {
        // 1. JSON : mêmes sorties que JSON.stringify(JSON.parse(x)) (fichier produit par node)
        List<Object> pairs = Rules.l(Json.parse(Files.readString(new File(a[1]).toPath())));
        for (Object p : pairs) {
            String in = (String) Rules.at(p, 0), want = (String) Rules.at(p, 1);
            String got;
            try { got = Json.stringify(Json.parse(in)); } catch (Json.ParseError e) { got = "ERREUR"; }
            check("json " + in, got.equals(want));
        }
        // 2. import : rejets
        String[] bad = {"", "{}", "[]", "{\"v\":2,\"settings\":{}}", "{\"v\":1}", "{\"v\":1,\"settings\":[]}", "pas du json", "{\"v\":1,\"settings\":{}} x"};
        for (String b : bad) check("rejet " + b, Data.parse(b) == null);
        check("bom accepté", Data.parse("﻿{\"v\":1,\"settings\":{}}") != null);
        Map<String, Object> d0 = Data.parse("{\"v\":1,\"settings\":{},\"inconnu\":{\"x\":[1,2]}}");
        check("champ inconnu conservé", Data.toJson(d0).contains("\"inconnu\":{\"x\":[1,2]}"));
        check("défauts vides", Data.isEmpty(Data.defaults()) && Data.isEmpty(Data.parse("{\"v\":1,\"settings\":{}}")));
        // 3. stockage
        File dir = new File(a[0]); dir.mkdirs();
        File f = new File(dir, "carnet9j.json");
        for (File x : dir.listFiles()) x.delete();
        check("premier lancement = défauts", Data.isEmpty(Data.load(f)));
        Map<String, Object> s1 = Data.parse("{\"v\":1,\"settings\":{\"rounding\":5},\"maxes\":{\"squat\":\"100\"}}");
        Data.save(f, s1);
        check("relecture identique", Data.toJson(Data.load(f)).equals(Data.toJson(s1)));
        Map<String, Object> s2 = Data.parse("{\"v\":1,\"settings\":{\"rounding\":2.5},\"maxes\":{\"squat\":\"110\"}}");
        Data.save(f, s2);
        check("version précédente conservée", new File(f.getPath() + ".prev").exists());
        Files.writeString(f.toPath(), "{coupé", StandardCharsets.UTF_8);
        check("fichier corrompu : reprise sur .prev", Data.toJson(Data.load(f)).equals(Data.toJson(s1)));
        Files.writeString(new File(f.getPath() + ".prev").toPath(), "x", StandardCharsets.UTF_8);
        check("tout corrompu : null (aucune écriture)", Data.load(f) == null);
        check("pas de .tmp résiduel", !new File(f.getPath() + ".tmp").exists());
        // 4. rapport sur un jeu d'exemple
        Map<String, Object> cases = Rules.m(Json.parse(Files.readString(new File(a[2]).toPath())));
        Map<String, Object> st = Data.merge(Data.defaults(), Rules.m(Rules.m(cases.get("fixtures")).get("A")));
        Rules R = new Rules(st, () -> LocalDate.parse("2026-12-10"));
        List<String> rep = Report.build(R);
        for (String s : rep) System.out.println("  | " + s);
        check("rapport non vide", rep.size() > 10);
        check("rapport sans erreur", rep.stream().noneMatch(s -> s.contains("null") || s.contains("NaN")));
        System.out.println(ok + " vérifications réussies, " + ko + " échecs");
        System.exit(ko == 0 ? 0 : 1);
    }
}
