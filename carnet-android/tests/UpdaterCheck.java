package app.carnet.c9j;
import java.util.*;
public class T3 {
  static int bad = 0;
  static void eq(Object a, Object b, String m) { if (!Objects.equals(a, b)) { bad++; System.out.println("ECHEC " + m + " : " + a + " /= " + b); } else System.out.println("ok " + m); }
  public static void main(String[] x) {
    // réponse fictive au format de l'API GitHub releases/latest
    String ok = "{\"tag_name\":\"build-12\",\"name\":\"Carnet 0.8 (build 12)\",\"assets\":[{\"name\":\"notes.txt\",\"size\":5,\"browser_download_url\":\"https://github.com/ParisseNicolas/Palier/releases/download/build-12/notes.txt\"},{\"name\":\"carnet-12.apk\",\"size\":1234567,\"browser_download_url\":\"https://github.com/ParisseNicolas/Palier/releases/download/build-12/carnet-12.apk\"}]}";
    Updater.Info i = Updater.parseLatest(ok);
    eq(i != null, true, "lecture valide");
    eq(i.code, 12, "build 12"); eq(i.size, 1234567L, "taille"); eq(i.url.endsWith("carnet-12.apk"), true, "choisit l'APK");
    eq(i.name, "Carnet 0.8 (build 12)", "nom");
    eq(Updater.isNewer(i, 9), true, "12 > 9"); eq(Updater.isNewer(i, 12), false, "12 = 12"); eq(Updater.isNewer(i, 13), false, "12 < 13");
    eq(Updater.isNewer(null, 1), false, "null");
    eq(Updater.parseLatest("{\"tag_name\":\"v1\",\"assets\":[]}"), null, "tag inattendu");
    eq(Updater.parseLatest("{\"tag_name\":\"build-3\",\"assets\":[]}"), null, "sans APK");
    eq(Updater.parseLatest("pas du json"), null, "json invalide");
    eq(Updater.parseLatest("[1,2]"), null, "pas un objet");
    // APK hébergé hors du dépôt : refusé
    eq(Updater.parseLatest("{\"tag_name\":\"build-5\",\"assets\":[{\"name\":\"a.apk\",\"size\":1,\"browser_download_url\":\"https://exemple.org/a.apk\"}]}"), null, "adresse hors dépôt refusée");
    eq(Updater.parseLatest("{\"tag_name\":\"build-5\",\"assets\":[{\"name\":\"a.apk\",\"size\":1,\"browser_download_url\":\"http://github.com/ParisseNicolas/Palier/releases/download/build-5/a.apk\"}]}"), null, "http refusé");
    System.out.println(bad == 0 ? "TOUT OK" : bad + " échec(s)");
  }
}
