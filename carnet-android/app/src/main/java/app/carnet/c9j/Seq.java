package app.carnet.c9j;

import java.util.ArrayList;
import java.util.List;

/** Suite d'un mouvement de force : 2 min de cardio, 3 séries d'échauffement (% du TM), puis les séries de travail prévues. */
final class Seq {
    private Seq() {}

    /** Version de la suite : change quand la suite change, pour ignorer une progression enregistrée avec l'ancienne. */
    static final int VERSION = 2;
    static String key(String date, String lid) { return date + "/" + lid + "/" + VERSION; }

    static final int CARDIO = 0, WARM = 1, WORK = 2;

    static final class Step {
        final int kind;
        final boolean work;
        final int n, total;      // numéro (à partir de 1) dans son groupe et taille du groupe
        final double reps, kg;
        final int pct;
        Step(int kind, int n, int t, double reps, int pct, double kg) { this.kind = kind; work = kind == WORK; this.n = n; total = t; this.reps = reps; this.pct = pct; this.kg = kg; }
    }

    /** tm : training max du mouvement (NaN si inconnu). */
    static List<Step> steps(List<Rules.PSet> pr, double tm, double inc) {
        List<Step> out = new ArrayList<>();
        out.add(new Step(CARDIO, 1, 1, Double.NaN, 0, Double.NaN));
        List<Warmup.Set> w = Warmup.sets(tm, inc);
        for (int i = 0; i < w.size(); i++) out.add(new Step(WARM, i + 1, w.size(), w.get(i).reps, w.get(i).pct, w.get(i).kg));
        for (int i = 0; i < pr.size(); i++) out.add(new Step(WORK, i + 1, pr.size(), pr.get(i).reps, (int) Math.round(pr.get(i).pct), pr.get(i).kg));
        return out;
    }

    /** Valide une série de travail comme prévu (reps et charge prévues). Cardio et échauffement n'écrivent rien dans le carnet. */
    static void validate(Actions a, int c, String d, Step s) {
        if (!s.work) return;
        a.setForceSet(c, d, s.n - 1, "reps", Rules.fmt(s.reps));
        if (!Double.isNaN(s.kg)) a.setForceSet(c, d, s.n - 1, "kg", Rules.fmt(s.kg));
    }

    /** Charge en forme courte pour la notification : « 52,5 kg », « 40 % » sans max, « +5 kg » ou « PdC » pour les tractions (bw = poids de corps, NaN si inconnu). */
    static String loadShort(Step s, boolean pull, double bw) {
        if (Double.isNaN(s.kg)) return s.pct + " %";
        if (pull && !Double.isNaN(bw)) {
            double d = Math.round((s.kg - bw) * 100) / 100.0;
            return d == 0 ? "PdC" : (d > 0 ? "+" : "") + Rules.fmt(d) + " kg";
        }
        return Rules.fmt(s.kg) + " kg";
    }

    /** Reps affichées : « 5 », et « 5+ » sur la dernière série de travail (faire le maximum de répétitions). */
    static String repsText(Step s) { return Rules.fmt(s.reps) + (s.work && s.n == s.total ? "+" : ""); }

    /** Ligne courante : « Cardio 2 min · chrono », « Éch. 2/3 · 5 × 50 kg » ou « Série 1/3 · 5 × 65 kg ». */
    static String current(Step s, boolean pull, double bw) {
        if (s.kind == CARDIO) return "Cardio " + Warmup.CARDIO_MIN + " min · chrono";
        return (s.work ? "Série " : "Éch. ") + s.n + "/" + s.total + " · " + repsText(s) + " × " + loadShort(s, pull, bw);
    }

    /** Ligne suivante : « Puis cardio 2 min », « Puis 5 × 62,5 kg » ou « Puis série 1 : 5 × 65 kg ». */
    static String next(Step s, boolean pull, double bw) {
        if (s.kind == CARDIO) return "Puis cardio " + Warmup.CARDIO_MIN + " min";
        return "Puis " + (s.work ? "série " + s.n + " : " : "") + repsText(s) + " × " + loadShort(s, pull, bw);
    }

    /** Titre de l'écran de suivi : « Cardio 2 min », « Échauffement 2/3 », « Série 3/3 · maximum de reps ». */
    static String title(Step s) {
        if (s.kind == CARDIO) return "Cardio " + Warmup.CARDIO_MIN + " min";
        if (s.kind == WARM) return "Échauffement " + s.n + "/" + s.total;
        return "Série " + s.n + "/" + s.total + (s.n == s.total ? " · maximum de reps" : "");
    }

    /** Détail : « 5+ × 85 kg » (load = charge en texte), ou « Chrono seul, sans mesure de FC » pour le cardio. */
    static String detail(Step s, String load) {
        return s.kind == CARDIO ? "Chrono seul, sans mesure de FC" : repsText(s) + " × " + load;
    }

    /* ---------- chrono : il ne tourne que pendant le cardio, puis entre deux séries (jamais avant la première) ---------- */

    /** Effet d'un appui sur le bouton principal (ou sur la notification). */
    static final class Move {
        final boolean validate;   // inscrire la série de travail au carnet
        final int di;             // avance de l'index
        final boolean chrono;     // le chrono repart de zéro après l'appui
        Move(boolean v, int di, boolean c) { validate = v; this.di = di; chrono = c; }
    }

    /** Cardio fini : première série, sans chrono. Série faite : repos chronométré jusqu'à la suivante, sauf après la toute dernière. */
    static Move move(Step s, boolean isLast) { return new Move(s.work, 1, s.kind != CARDIO && !isLast); }

    /** Plus petit indice de série de travail parmi les étapes [j, i[ (séries à effacer si l'on revient à l'étape j), ou -1 s'il n'y en a pas. */
    static int workFrom(List<Step> st, int j, int i) {
        int m = -1;
        for (int k = Math.max(0, j); k < i && k < st.size(); k++) if (st.get(k).work && (m < 0 || st.get(k).n - 1 < m)) m = st.get(k).n - 1;
        return m;
    }

    /** Le chrono affiché : « GO » avant la première série (ni cardio ni chrono lancé), sinon le chrono. */
    static boolean showGo(Step s, boolean chronoOn) { return s.kind != CARDIO && !chronoOn; }

    /** Libellé du bouton principal. */
    static String button(Step s) { return s.kind == CARDIO ? "Cardio terminé" : "Série faite"; }

    /** Ligne de la liste : « 5 × 65 kg » (load = charge en texte) ou « 2 min » pour le cardio. */
    static String rowMain(Step s, String load) { return s.kind == CARDIO ? Warmup.CARDIO_MIN + " min" : repsText(s) + " × " + load; }

    /** Sous-titre de la ligne : « Développé couché · Échauffement 2/3 », ou « Cardio » seul pour le cardio (sans nom d'exercice). */
    static String rowSub(Step s, String lift) { if (s.kind == CARDIO) return "Cardio"; return lift + " · " + (s.kind == WARM ? "Échauffement " + s.n + "/" + s.total : "Série " + s.n + "/" + s.total + (s.n == s.total ? " · max de reps" : "")); }
}
