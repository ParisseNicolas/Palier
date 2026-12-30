package app.carnet.c9j;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** Pictogrammes dessinés en code (traits fins) : exercices de force, types de cardio, repos. Repère de -12 à 12. */
final class PathIcons {
    private PathIcons() {}

    /** kind : squat, ohp, pull, dead, row, bench, velo, rameur, course, natation, rest. bg : couleur de fond du nœud (pour la lune). */
    static void draw(Canvas cv, String kind, float cx, float cy, float size, int color, int bg, Paint pt) {
        float u = size / 26f;
        pt.reset();
        pt.setAntiAlias(true);
        pt.setStyle(Paint.Style.STROKE);
        pt.setStrokeCap(Paint.Cap.ROUND);
        pt.setStrokeJoin(Paint.Join.ROUND);
        pt.setStrokeWidth(Math.max(1.5f, 1.9f * u));
        pt.setColor(color);
        cv.save();
        cv.translate(cx, cy);
        cv.scale(u, u);
        pt.setStrokeWidth(Math.max(1.5f, 1.9f * u) / u);
        switch (kind) {
            case "squat":   // de profil, barre vue par le bout (disque) sur le haut du dos
                head(cv, pt, 3.5f, -10); poly(cv, pt, 1, -6.5f, -3.5f, 1.5f, 3, 5.5f, 1, 11.5f); line(cv, pt, 1, 11.5f, 4.5f, 11.5f);
                poly(cv, pt, 0, -6, 4, -3, 1.5f, -1); circ(cv, pt, -2, -6.8f, 2.8f); break;
            case "ohp":
                bar(cv, pt, -10, 9); head(cv, pt, 0, -3.5f); line(cv, pt, 0, -1, 0, 7);
                poly(cv, pt, 0, 1, -5, -3, -5, -9.5f); poly(cv, pt, 0, 1, 5, -3, 5, -9.5f); line(cv, pt, 0, 7, -3, 12); line(cv, pt, 0, 7, 3, 12); break;
            case "pull":
                line(cv, pt, -9, -10, 9, -10); head(cv, pt, 0, -4.5f);
                line(cv, pt, -5, -10, -3, -2); line(cv, pt, 5, -10, 3, -2); line(cv, pt, 0, -2, 0, 6); line(cv, pt, 0, 6, -2, 11); line(cv, pt, 0, 6, 2, 11); break;
            case "dead":    // de profil, barre au sol vue par le bout (disque) devant les pieds
                head(cv, pt, 0, -8); poly(cv, pt, -3, -5, -8, 1, -2.5f, 6, -3, 11.5f); line(cv, pt, -5, 12, -1, 12);
                line(cv, pt, -3, -5, 2.5f, 6); circ(cv, pt, 3, 8.2f, 3.6f); break;
            case "row":     // buste penché, de profil, barre vue par le bout (disque) sous la poitrine
                head(cv, pt, 6.5f, -4); line(cv, pt, 3, -3, -5, 2); poly(cv, pt, -5, 2, -2.5f, 7, -4.5f, 12); line(cv, pt, -5.5f, 12.5f, -1, 12.5f);
                line(cv, pt, 3, -3, 3.5f, 3.2f); circ(cv, pt, 3.5f, 6.8f, 3.4f); break;
            case "bench":   // allongé, de profil, barre vue par le bout (disque) au-dessus de la poitrine
                line(cv, pt, -11, 7.5f, 7, 7.5f); line(cv, pt, -9, 7.5f, -9, 11); line(cv, pt, 5, 7.5f, 5, 11);
                head(cv, pt, -9.5f, 3.5f); line(cv, pt, -6.5f, 5, 4, 5); poly(cv, pt, 4, 5, 8, 2.5f, 9.5f, 10.5f);
                line(cv, pt, -5, 5, -5, -2); circ(cv, pt, -5, -5.3f, 3.4f); break;
            case "velo":
                circ(cv, pt, -6.5f, 5, 4.5f); circ(cv, pt, 6.5f, 5, 4.5f);
                poly(cv, pt, -6.5f, 5, -1, -2, 4.5f, -2, 6.5f, 5); line(cv, pt, -1, -2, 1, 5); line(cv, pt, 4.5f, -2, 3.5f, -6); line(cv, pt, -3, -3, 0, -3); break;
            case "rameur":
                line(cv, pt, -11, 9, 9, 9); circ(cv, pt, 8, 3.5f, 3.5f); head(cv, pt, -4, -6); line(cv, pt, -4, -3.5f, -6, 4);
                line(cv, pt, -6, 4, -2, 7); line(cv, pt, -3.5f, -2, 4.5f, 2.5f); line(cv, pt, -9, 7, -4, 7); break;
            case "course":
                head(cv, pt, 3, -9); line(cv, pt, 2, -6, -1, 2); poly(cv, pt, 1.5f, -5, -4, -1, -6, -4); poly(cv, pt, 1.5f, -5, 6, -2, 9, -3);
                poly(cv, pt, -1, 2, 3.5f, 6, 1.5f, 11.5f); poly(cv, pt, -1, 2, -5, 6.5f, -9, 5); break;
            case "natation":
                head(cv, pt, 4, -4); poly(cv, pt, -8, -2, -2, -5, 2, -1);
                wave(cv, pt, 4); wave(cv, pt, 9); break;
            case "sessA":   // lever de chaise : chaise et flèche vers le haut
                line(cv, pt, -8, 0, 0, 0); line(cv, pt, -8, 0, -8, -9); line(cv, pt, -8, 0, -8, 9); line(cv, pt, 0, 0, 0, 9);
                line(cv, pt, 7, 7, 7, -7); poly(cv, pt, 3.5f, -3.5f, 7, -7.5f, 10.5f, -3.5f); break;
            case "sessB":   // équilibre : debout sur une jambe, bras écartés
                head(cv, pt, 0, -9.5f); line(cv, pt, 0, -6.5f, 0, 2); line(cv, pt, -7, -3, 7, -3); line(cv, pt, 0, 2, 0, 11);
                poly(cv, pt, 0, 2, 5, 5, 5, 9); break;
            case "sessC":   // haltère
                line(cv, pt, -8, 0, 8, 0); line(cv, pt, -8, -4, -8, 4); line(cv, pt, -5, -6, -5, 6); line(cv, pt, 5, -6, 5, 6); line(cv, pt, 8, -4, 8, 4); break;
            case "sessMA":  // son et souffle : note tenue et ondes sonores
                circ(cv, pt, -6, 7, 3.2f); line(cv, pt, -2.8f, 7, -2.8f, -9); poly(cv, pt, 2, -4, 4.8f, 0, 2, 4); poly(cv, pt, 5.5f, -8, 10, 0, 5.5f, 8); break;
            case "sessMB":  // gammes : trois notes qui montent
                circ(cv, pt, -7, 8, 2.6f); line(cv, pt, -4.4f, 8, -4.4f, 0); circ(cv, pt, 0, 2.5f, 2.6f); line(cv, pt, 2.6f, 2.5f, 2.6f, -5.5f);
                circ(cv, pt, 7, -3, 2.6f); line(cv, pt, 9.6f, -3, 9.6f, -11); break;
            case "sessMC":  // morceau : deux croches reliées
                circ(cv, pt, -5.5f, 8, 3); circ(cv, pt, 5.5f, 5.5f, 3); line(cv, pt, -2.5f, 8, -2.5f, -8); line(cv, pt, 8.5f, 5.5f, 8.5f, -10.5f);
                poly(cv, pt, -2.5f, -8, 8.5f, -10.5f); poly(cv, pt, -2.5f, -4.5f, 8.5f, -7); break;
            case "rest": {
                pt.setStyle(Paint.Style.FILL);
                cv.drawCircle(0, 0, 8.5f, pt);
                pt.setColor(bg);
                cv.drawCircle(4, -3.5f, 7.5f, pt);
                break;
            }
            default:
                circ(cv, pt, 0, 0, 7); break;
        }
        cv.restore();
    }

    /** Icône d'un exercice de force ou d'un type de cardio, selon l'identifiant. */
    static String kindOfLift(String lid) { return lid == null ? "rest" : lid.equals("bench") ? "bench" : lid; }

    private static void line(Canvas cv, Paint p, float x1, float y1, float x2, float y2) { cv.drawLine(x1, y1, x2, y2, p); }
    private static void poly(Canvas cv, Paint p, float... a) {
        Path q = new Path();
        q.moveTo(a[0], a[1]);
        for (int i = 2; i + 1 < a.length; i += 2) q.lineTo(a[i], a[i + 1]);
        cv.drawPath(q, p);
    }
    private static void head(Canvas cv, Paint p, float x, float y) { cv.drawCircle(x, y, 2.4f, p); }
    private static void circ(Canvas cv, Paint p, float x, float y, float r) { cv.drawCircle(x, y, r, p); }
    private static void bar(Canvas cv, Paint p, float y, float half) { cv.drawLine(-half, y, half, y, p); plate(cv, p, -half, y); plate(cv, p, half, y); }
    private static void plate(Canvas cv, Paint p, float x, float y) { cv.drawLine(x, y - 3.2f, x, y + 3.2f, p); }
    private static void wave(Canvas cv, Paint p, float y) {
        Path q = new Path();
        q.moveTo(-11, y);
        q.quadTo(-8.25f, y - 3, -5.5f, y); q.quadTo(-2.75f, y + 3, 0, y); q.quadTo(2.75f, y - 3, 5.5f, y); q.quadTo(8.25f, y + 3, 11, y);
        cv.drawPath(q, p);
    }
}
