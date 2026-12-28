package app.carnet.c9j;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bibliothèque des exercices au poids du corps (programme senior). Pure, sans Android.
 * Inspirés du guide Otago (UNC, révision avril 2024) sauf ceux marqués « hors Otago » (JUGEMENT, sans source directe).
 * Chaque exercice a 1 à 3 niveaux (du plus facile au plus difficile).
 */
final class Exercises {
    private Exercises() {}

    static final String REPS = "reps", HOLD = "sec", STEPS = "pas";

    static final class Ex {
        final String id, name, unit, how;
        final int amount, sets;
        final boolean perSide, otago;
        final String[] levels;
        Ex(String id, String name, String unit, int amount, int sets, boolean perSide, boolean otago, String how, String... levels) {
            this.id = id; this.name = name; this.unit = unit; this.amount = amount; this.sets = sets; this.perSide = perSide; this.otago = otago; this.how = how; this.levels = levels;
        }
        int maxLevel() { return levels.length; }
        String levelText(int lvl) { return levels[Math.max(1, Math.min(levels.length, lvl)) - 1]; }
        /** « 2 séries de 10 répétitions », « 5 tenues de 10 s par jambe », « 4 fois 10 pas ». */
        String dose() {
            String per = perSide ? (unit.equals(REPS) ? " par côté" : " par jambe") : "";
            if (unit.equals(REPS)) return sets + (sets > 1 ? " séries" : " série") + " de " + amount + " répétitions" + per;
            if (unit.equals(HOLD)) return sets + (sets > 1 ? " tenues" : " tenue") + " de " + amount + " s" + per;
            return sets + " fois " + amount + " pas";
        }
    }

    private static final String HANDS1 = "Les deux mains sur le support", HANDS2 = "Une main sur le support", HANDS3 = "Sans les mains";
    private static final String SUP1 = "Avec appui des deux mains", SUP2 = "Avec une main", SUP3 = "Sans appui";

    private static final Map<String, Ex> ALL = new LinkedHashMap<>();
    private static void add(Ex e) { ALL.put(e.id, e); }

    static {
        add(new Ex("sit_stand", "Lever de chaise", REPS, 10, 2, false, true,
            "Assis au bord d'une chaise stable, pieds à plat. Lève-toi complètement, marque un temps, puis rassieds-toi lentement.",
            "Les deux mains sur la chaise ou les cuisses", "Une main", HANDS3));
        add(new Ex("half_squat", "Demi-squat", REPS, 10, 2, false, true,
            "Debout devant une chaise ou un plan de travail, descends à moitié en gardant les genoux au-dessus des orteils, remonte dès que les talons veulent décoller.",
            HANDS1, HANDS2, HANDS3));
        add(new Ex("calf_raise", "Élévation sur pointes", REPS, 10, 2, false, true,
            "Debout, face à un support, monte sur la pointe des pieds puis redescends lentement.",
            HANDS1, HANDS2, HANDS3));
        add(new Ex("wall_pushup", "Pompes au mur", REPS, 10, 2, false, false,
            "Face au mur, mains à hauteur des épaules, fléchis les coudes pour approcher la poitrine, puis repousse. Hors Otago (JUGEMENT).",
            "Pieds proches du mur", "Pieds un peu plus loin du mur", "Mains sur un plan de travail stable"));
        add(new Ex("tandem_stand", "Station talon-pointe", HOLD, 10, 5, true, true,
            "Un pied exactement devant l'autre, talon contre orteils. Tiens 10 secondes, puis change de pied.",
            SUP1, "Appui léger d'une main", SUP3));
        add(new Ex("head_turn", "Rotations de la tête", REPS, 5, 1, true, true,
            "Assis, tourne la tête lentement d'un côté puis de l'autre, autant que c'est confortable. Si tu as un vertige, arrête.",
            "Assis, lentement"));
        add(new Ex("chin_tuck", "Menton rentré", REPS, 10, 1, false, true,
            "Assis, fais reculer la tête en ligne droite, comme pour faire un double menton, sans la pencher.",
            "Assis"));
        add(new Ex("trunk_rot", "Rotation du tronc", REPS, 10, 1, true, true,
            "Debout, mains sur les hanches, tourne le haut du corps d'un côté puis de l'autre, autant que c'est confortable.",
            "Debout, mains sur les hanches"));
        add(new Ex("side_walk", "Marche latérale", STEPS, 10, 4, false, true,
            "Près d'un plan de travail, fais 10 pas sur le côté d'un sens, puis 10 pas dans l'autre sens.",
            SUP1, SUP2, SUP3));
        add(new Ex("back_walk", "Marche arrière", STEPS, 10, 4, false, true,
            "Près d'un mur ou d'un plan de travail, recule de 10 pas, fais demi-tour, reviens.",
            SUP1, SUP2, SUP3));
        add(new Ex("heel_toe_walk", "Marche talon-pointe", STEPS, 10, 4, false, true,
            "Avance en posant chaque pied exactement devant l'autre, talon contre orteils, sur 10 pas, puis reviens.",
            SUP1, SUP2, SUP3));
        add(new Ex("one_leg", "Station sur une jambe", HOLD, 10, 5, true, true,
            "Debout près d'un support, lève un pied et tiens 10 secondes, puis change de jambe. Objectif progressif : 30 secondes (JUGEMENT).",
            SUP1, "Appui léger d'une main", SUP3));
        add(new Ex("fig8", "Marche en 8", STEPS, 10, 4, false, true,
            "Marche à allure normale en dessinant un 8 autour de deux repères, dans les deux sens.",
            "Marche en 8, allure normale"));
        add(new Ex("knee_ext", "Extension du genou assis", REPS, 10, 2, true, true,
            "Assis sur une chaise, tends la jambe devant toi puis redescends lentement.",
            "Mouvement lent", "Pause de 2 secondes en haut", "Pause de 3 secondes en haut"));
        add(new Ex("knee_flex", "Flexion du genou debout", REPS, 10, 2, true, true,
            "Debout, tenu à un support, plie le genou pour ramener le talon vers la fesse, puis redescends.",
            HANDS1, HANDS2, HANDS3));
        add(new Ex("hip_abd", "Abduction de hanche", REPS, 10, 2, true, true,
            "Debout, tenu à un support, lève la jambe tendue sur le côté, puis redescends lentement.",
            HANDS1, HANDS2, HANDS3));
        add(new Ex("toe_raise", "Élévation des orteils", REPS, 10, 2, false, true,
            "Debout, tenu à un support, relève la pointe des pieds en gardant les talons au sol.",
            HANDS1, HANDS2, HANDS3));
        add(new Ex("row", "Tirage", REPS, 10, 2, false, false,
            "Penché légèrement, tire les coudes vers l'arrière en serrant les omoplates. Hors Otago (JUGEMENT).",
            "Serviette tendue entre les mains", "Bouteilles d'eau de 1 L", "Haltères de 3 kg (si tu en as)"));
        add(new Ex("plank", "Gainage en appui", HOLD, 10, 3, false, false,
            "Mains sur un appui stable, corps bien droit de la tête aux talons, ventre serré. Hors Otago (JUGEMENT).",
            "Mains sur le mur", "Mains sur un plan de travail", "Mains sur le dossier d'une chaise stable"));
    }

    static Ex get(String id) { return id == null ? null : ALL.get(id); }
    static boolean exists(String id) { return ALL.containsKey(id); }
    static List<String> ids() { return new ArrayList<>(ALL.keySet()); }

    /** Rappel de sécurité affiché avant chaque séance (source : guide Otago, UNC, 2024). */
    static final String SAFETY =
        "Fais les exercices près d'un support solide (plan de travail, mur, meuble stable). Ne retiens pas ton souffle : souffle en faisant l'effort. "
        + "Une courbature légère au début est normale, une douleur non. Arrête et demande un avis médical en cas de vertige, de douleur à la poitrine ou d'essoufflement. "
        + "Estimation de forme, pas un avis médical.";
}
