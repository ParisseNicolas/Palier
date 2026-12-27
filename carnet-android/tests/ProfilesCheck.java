package app.carnet.c9j;
import java.io.File;
import java.nio.file.Files;
import java.util.*;

/** Profils : noms de fichiers, identifiants, noms, copie de sécurité et effacement. DONNÉES D'EXEMPLE fictives. */
public class ProfilesCheck {
  static int bad = 0, ok = 0;
  static void eq(Object a, Object b, String m) { if (!Objects.equals(a, b)) { bad++; System.out.println("ECHEC " + m + " : " + a + " /= " + b); } else ok++; }
  public static void main(String[] x) throws Exception {
    // le profil principal garde les noms d'origine : aucune donnée existante n'est déplacée
    eq(Profiles.fileName("p1"), "carnet9j.json", "fichier principal");
    eq(Profiles.prefsName("p1"), "carnet-app", "préférences principales");
    eq(Profiles.draftName("p1"), "gs-draft.json", "brouillon principal");
    eq(Profiles.fileName("p2"), "carnet9j-p2.json", "fichier p2");
    eq(Profiles.prefsName("p2"), "carnet-app-p2", "préférences p2");
    eq(Profiles.draftName("p3"), "gs-draft-p3.json", "brouillon p3");
    eq(Profiles.validId("p12"), true, "id valide"); eq(Profiles.validId("../x"), false, "id avec chemin refusé");
    eq(Profiles.validId("p"), false, "id vide refusé"); eq(Profiles.validId(null), false, "null refusé"); eq(Profiles.validId("p12345"), false, "id trop long refusé");
    eq(Profiles.parseIds(null), Arrays.asList("p1"), "registre vide : principal");
    eq(Profiles.parseIds("p2,p3"), Arrays.asList("p1", "p2", "p3"), "principal toujours présent, en premier");
    eq(Profiles.parseIds("p1,p2,p2,xx,../a, p4"), Arrays.asList("p1", "p2", "p4"), "doublons et ids invalides écartés");
    eq(Profiles.joinIds(Arrays.asList("p1", "p2")), "p1,p2", "assemblage");
    eq(Profiles.nextId(Arrays.asList("p1")), "p2", "premier id libre");
    eq(Profiles.nextId(Arrays.asList("p1", "p2", "p4")), "p3", "trou réutilisé");
    eq(Profiles.cleanName("  Test   un  "), "Test un", "espaces réduits");
    eq(Profiles.cleanName("   "), null, "nom vide");
    eq(Profiles.cleanName("abcdefghijklmnopqrstuvwxyz0123").length(), 24, "24 caractères au plus");
    eq(Profiles.checkNew("", Arrays.asList("Principal")) != null, true, "nom vide refusé");
    eq(Profiles.checkNew("principal", Arrays.asList("Principal")) != null, true, "doublon refusé, casse ignorée");
    eq(Profiles.checkNew("Test", Arrays.asList("Principal")), null, "nom libre accepté");
    List<String> huit = new ArrayList<>(); for (int i = 0; i < 8; i++) huit.add("n" + i);
    eq(Profiles.checkNew("Neuf", huit) != null, true, "plus de huit profils refusé");

    // copie de sécurité puis effacement
    File dir = Files.createTempDirectory("prof").toFile();
    File f = new File(dir, "carnet9j-p2.json"), draft = new File(dir, "gs-draft-p2.json");
    Files.write(f.toPath(), "{\"v\":1,\"secret\":\"exemple\"}".getBytes("UTF-8"));
    Files.write(new File(f.getPath() + ".prev").toPath(), "prev".getBytes("UTF-8"));
    Files.write(new File(f.getPath() + ".tmp").toPath(), "tmp".getBytes("UTF-8"));
    Files.write(draft.toPath(), "d".getBytes("UTF-8"));
    Profiles.backupAndWipe(f, draft);
    eq(f.exists(), false, "fichier effacé"); eq(new File(f.getPath() + ".prev").exists(), false, ".prev effacé");
    eq(new File(f.getPath() + ".tmp").exists(), false, ".tmp effacé"); eq(draft.exists(), false, "brouillon effacé");
    File bak = new File(f.getPath() + ".avant-reset");
    eq(bak.exists(), true, "copie de sécurité créée");
    eq(new String(Files.readAllBytes(bak.toPath()), "UTF-8"), "{\"v\":1,\"secret\":\"exemple\"}", "copie identique à l'original");
    eq(Data.load(f) != null && Data.isEmpty(Data.load(f)), true, "après effacement : carnet vide comme au premier lancement");
    // une seconde réinitialisation sans fichier ne casse pas la copie existante
    Profiles.backupAndWipe(f, draft);
    eq(bak.exists(), true, "copie conservée si rien à copier");
    // suppression complète
    Profiles.deleteAll(f, draft);
    eq(bak.exists(), false, "copie supprimée avec le profil");
    for (File c : dir.listFiles()) c.delete(); dir.delete();
    System.out.println("ProfilesCheck : " + ok + " OK, " + bad + " échecs");
    if (bad > 0) System.exit(1);
  }
}
