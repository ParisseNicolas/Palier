package app.carnet.c9j;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

import java.util.ArrayList;
import java.util.List;

/**
 * Dessin d'une portée en clé de sol (traits et polygones seulement : aucune police musicale, donc identique sur tous les téléphones).
 * s : espace entre deux lignes, en pixels. Sans canvas (null), ne fait que mesurer.
 */
final class StaffRender {
    private StaffRender() {}

    private static final int BOTTOM_STEP = 30, MID_STEP = 34;   // mi4 (ligne du bas) et si4 (ligne du milieu)

    /** Largeur horizontale d'une note, selon sa durée (espace s). */
    private static float noteW(double beats, float s) { return s * (float) (1.9 + 1.6 * Math.sqrt(beats)); }

    /** Dessine (ou mesure) les notes sur une largeur donnée ; retourne la hauteur utilisée. */
    static float draw(Canvas cv, Paint pt, float width, float s, List<Notation.Note> notes, int fifths, int color) {
        List<List<Notation.Note>> ms = Notation.measures(notes);
        float clefW = 3.6f * s, keyW = Math.abs(fifths) * 1.05f * s + (fifths != 0 ? 0.8f * s : 0), head = 0.4f * s + clefW + keyW;
        float padL = 1.0f * s, padR = 0.8f * s;
        // largeur de chaque mesure
        float[] mw = new float[ms.size()];
        int[][] acc = new int[ms.size()][];
        for (int i = 0; i < ms.size(); i++) {
            acc[i] = Notation.accidentals(ms.get(i), fifths);
            float w = padL + padR;
            for (int j = 0; j < ms.get(i).size(); j++) w += noteW(ms.get(i).get(j).beats, s) + (acc[i][j] != 2 ? 1.2f * s : 0);
            mw[i] = w;
        }
        // répartition en systèmes
        List<List<Integer>> sys = new ArrayList<>();
        List<Integer> cur = new ArrayList<>();
        float used = head;
        for (int i = 0; i < ms.size(); i++) {
            if (!cur.isEmpty() && used + mw[i] > width - 0.4f * s) { sys.add(cur); cur = new ArrayList<>(); used = head; }
            cur.add(i); used += mw[i];
        }
        if (!cur.isEmpty()) sys.add(cur);
        float sysH = 11.6f * s, y0 = 0;
        if (cv == null) return sys.size() * sysH;
        for (int si = 0; si < sys.size(); si++) {
            List<Integer> row = sys.get(si);
            float top = y0 + 3.6f * s, x = 0.4f * s;
            float sum = 0;
            for (int i : row) sum += mw[i];
            float room = width - 0.4f * s - head;
            float k = (si < sys.size() - 1 || sum > room * 0.7f) && sum < room ? room / sum : 1f;
            lines(cv, pt, color, x, top, width - 0.4f * s, s);
            clef(cv, pt, color, x + 0.4f * s, top, s);
            keySig(cv, pt, color, x + 0.4f * s + clefW, top, s, fifths);
            float mx = x + head - 0.4f * s;
            for (int ri = 0; ri < row.size(); ri++) {
                int mi = row.get(ri);
                float w = mw[mi] * k;
                measure(cv, pt, color, ms.get(mi), acc[mi], mx, w, top, s, padL * k, k);
                mx += w;
                boolean last = si == sys.size() - 1 && ri == row.size() - 1 && mi == ms.size() - 1;
                bar(cv, pt, color, mx, top, s, last);
            }
            y0 += sysH;
        }
        return sys.size() * sysH;
    }

    private static float yOf(int step, float top, float s) { return top + 4 * s - (step - BOTTOM_STEP) * s / 2f; }

    private static void stroke(Paint pt, int color, float w) { pt.reset(); pt.setAntiAlias(true); pt.setStyle(Paint.Style.STROKE); pt.setStrokeCap(Paint.Cap.ROUND); pt.setStrokeWidth(w); pt.setColor(color); }
    private static void fill(Paint pt, int color) { pt.reset(); pt.setAntiAlias(true); pt.setStyle(Paint.Style.FILL); pt.setColor(color); }

    private static void lines(Canvas cv, Paint pt, int color, float x1, float top, float x2, float s) {
        stroke(pt, color, Math.max(1f, s * 0.09f));
        for (int i = 0; i < 5; i++) cv.drawLine(x1, top + i * s, x2, top + i * s, pt);
    }

    private static void bar(Canvas cv, Paint pt, int color, float x, float top, float s, boolean last) {
        stroke(pt, color, Math.max(1f, s * 0.1f));
        cv.drawLine(x, top, x, top + 4 * s, pt);
        if (last) { stroke(pt, color, s * 0.3f); cv.drawLine(x + 0.45f * s, top, x + 0.45f * s, top + 4 * s, pt); }
    }

    /** Clé de sol : hampe, boucle autour de la ligne du sol, crochet du bas. */
    private static void clef(Canvas cv, Paint pt, int color, float x, float top, float s) {
        stroke(pt, color, Math.max(1.4f, s * 0.14f));
        Path p = new Path();
        // du crochet du bas, vers le haut le long de la hampe, boucle du haut, puis grande boucle autour du sol
        p.moveTo(x + 0.2f * s, top + 5.3f * s);
        p.quadTo(x + 0.5f * s, top + 6.0f * s, x + 1.2f * s, top + 5.5f * s);
        p.quadTo(x + 1.7f * s, top + 5.0f * s, x + 1.4f * s, top + 4.3f * s);
        p.lineTo(x + 1.0f * s, top - 0.6f * s);
        p.quadTo(x + 0.9f * s, top - 1.7f * s, x + 1.6f * s, top - 1.5f * s);
        p.quadTo(x + 2.0f * s, top - 0.8f * s, x + 1.4f * s, top + 0.9f * s);
        p.lineTo(x + 0.9f * s, top + 3.5f * s);
        p.quadTo(x + 0.2f * s, top + 4.0f * s, x + 0.2f * s, top + 2.8f * s);
        p.quadTo(x + 0.3f * s, top + 1.9f * s, x + 1.3f * s, top + 2.2f * s);
        p.quadTo(x + 2.2f * s, top + 2.6f * s, x + 1.8f * s, top + 3.6f * s);
        p.quadTo(x + 1.4f * s, top + 4.2f * s, x + 0.8f * s, top + 3.9f * s);
        cv.drawPath(p, pt);
    }

    private static final int[] SHARP_STEPS = {38, 35, 39, 36, 33, 37, 34}, FLAT_STEPS = {34, 37, 33, 36, 32, 35, 31};   // fa do sol ré la mi si ; si mi la ré sol do fa

    private static void keySig(Canvas cv, Paint pt, int color, float x, float top, float s, int fifths) {
        int n = Math.min(7, Math.abs(fifths));
        for (int i = 0; i < n; i++) {
            int step = fifths > 0 ? SHARP_STEPS[i] : FLAT_STEPS[i];
            glyph(cv, pt, color, fifths > 0 ? 1 : -1, x + 0.6f * s + i * 1.05f * s, yOf(step, top, s), s);
        }
    }

    /** Altération centrée en (x, y) : 1 dièse, -1 bémol, 0 bécarre. */
    private static void glyph(Canvas cv, Paint pt, int color, int kind, float x, float y, float s) {
        stroke(pt, color, Math.max(1.2f, s * 0.12f));
        if (kind == 1) {
            cv.drawLine(x - 0.28f * s, y - 1.2f * s, x - 0.28f * s, y + 1.2f * s, pt);
            cv.drawLine(x + 0.28f * s, y - 1.3f * s, x + 0.28f * s, y + 1.1f * s, pt);
            stroke(pt, color, Math.max(1.6f, s * 0.22f));
            cv.drawLine(x - 0.6f * s, y + 0.25f * s, x + 0.6f * s, y - 0.25f * s, pt);
            cv.drawLine(x - 0.6f * s, y + 0.85f * s, x + 0.6f * s, y + 0.35f * s, pt);
        } else if (kind == -1) {
            cv.drawLine(x - 0.3f * s, y - 1.6f * s, x - 0.3f * s, y + 0.7f * s, pt);
            Path p = new Path();
            p.moveTo(x - 0.3f * s, y + 0.7f * s);
            p.quadTo(x + 0.8f * s, y + 0.1f * s, x + 0.55f * s, y - 0.5f * s);
            p.quadTo(x + 0.3f * s, y - 0.9f * s, x - 0.3f * s, y - 0.2f * s);
            cv.drawPath(p, pt);
        } else {
            cv.drawLine(x - 0.3f * s, y - 1.2f * s, x - 0.3f * s, y + 0.6f * s, pt);
            cv.drawLine(x + 0.3f * s, y - 0.6f * s, x + 0.3f * s, y + 1.2f * s, pt);
            stroke(pt, color, Math.max(1.6f, s * 0.2f));
            cv.drawLine(x - 0.3f * s, y - 0.25f * s, x + 0.3f * s, y - 0.5f * s, pt);
            cv.drawLine(x - 0.3f * s, y + 0.55f * s, x + 0.3f * s, y + 0.3f * s, pt);
        }
    }

    private static Path ellipse(float cx, float cy, float a, float b) {
        Path p = new Path();
        double rot = Math.toRadians(-22);
        for (int i = 0; i <= 20; i++) {
            double t = 2 * Math.PI * i / 20;
            float ex = (float) (a * Math.cos(t)), ey = (float) (b * Math.sin(t));
            float px = cx + (float) (ex * Math.cos(rot) - ey * Math.sin(rot)), py = cy + (float) (ex * Math.sin(rot) + ey * Math.cos(rot));
            if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
        }
        return p;
    }

    private static boolean dotted(double beats) { return Math.abs(beats - 1.5) < 1e-9 || Math.abs(beats - 0.75) < 1e-9 || Math.abs(beats - 3) < 1e-9; }
    private static double base(double beats) { return dotted(beats) ? beats / 1.5 : beats; }

    private static void measure(Canvas cv, Paint pt, int color, List<Notation.Note> m, int[] acc, float mx, float w, float top, float s, float padL, float k) {
        int n = m.size();
        float[] nx = new float[n], hy = new float[n];
        float x = mx + padL;
        for (int i = 0; i < n; i++) {
            Notation.Note nt = m.get(i);
            if (acc[i] != 2) x += 1.2f * s;
            nx[i] = x + 0.62f * s;
            hy[i] = yOf(nt.step, top, s);
            x += noteW(nt.beats, s) * k;
        }
        // groupes de croches : notes consécutives de moins d'un temps dans le même temps de la mesure
        int[] grp = new int[n];
        double pos = 0;
        int g = 0;
        for (int i = 0; i < n; i++) {
            double b = base(m.get(i).beats);
            if (b < 1 - 1e-9) { grp[i] = (int) Math.floor(pos + 1e-9) + 1; } else grp[i] = 0;
            pos += m.get(i).beats;
        }
        for (int i = 0; i < n; i++) {
            Notation.Note nt = m.get(i);
            double b = base(nt.beats);
            // lignes supplémentaires
            stroke(pt, color, Math.max(1f, s * 0.09f));
            for (int st = BOTTOM_STEP - 2; st >= nt.step; st -= 2) { float yy = yOf(st, top, s); cv.drawLine(nx[i] - 1.0f * s, yy, nx[i] + 1.0f * s, yy, pt); }
            for (int st = 40; st <= nt.step; st += 2) { float yy = yOf(st, top, s); cv.drawLine(nx[i] - 1.0f * s, yy, nx[i] + 1.0f * s, yy, pt); }
            if (acc[i] != 2) glyph(cv, pt, color, acc[i], nx[i] - 1.45f * s, hy[i], s);
            boolean hollow = b >= 2 - 1e-9;
            Path head = ellipse(nx[i], hy[i], 0.66f * s, 0.46f * s);
            if (hollow) { stroke(pt, color, Math.max(1.4f, s * 0.16f)); cv.drawPath(head, pt); } else { fill(pt, color); cv.drawPath(head, pt); }
            if (dotted(nt.beats)) { fill(pt, color); float dy = (nt.step % 2 == 0) ? -0.5f * s : 0; cv.drawCircle(nx[i] + 1.15f * s, hy[i] + dy, 0.2f * s, pt); }
        }
        // hampes, barres et crochets
        int i = 0;
        while (i < n) {
            double b = base(m.get(i).beats);
            if (b >= 4 - 1e-9) { i++; continue; }   // ronde : pas de hampe
            if (grp[i] == 0) { stem(cv, pt, color, nx[i], hy[i], m.get(i).step, s, 0); i++; continue; }
            int j = i;
            while (j + 1 < n && grp[j + 1] == grp[i]) j++;
            beamGroup(cv, pt, color, m, nx, hy, i, j, s);
            i = j + 1;
        }
    }

    private static boolean up(int step) { return step < MID_STEP; }

    private static void stem(Canvas cv, Paint pt, int color, float x, float y, int step, float s, int flags) {
        boolean u = up(step);
        float sx = u ? x + 0.62f * s : x - 0.62f * s, ey = u ? y - 3.4f * s : y + 3.4f * s;
        stroke(pt, color, Math.max(1.2f, s * 0.11f));
        cv.drawLine(sx, y, sx, ey, pt);
    }

    private static void beamGroup(Canvas cv, Paint pt, int color, List<Notation.Note> m, float[] nx, float[] hy, int a, int b, float s) {
        double avg = 0;
        for (int i = a; i <= b; i++) avg += m.get(i).step;
        avg /= (b - a + 1);
        boolean u = avg < MID_STEP;
        float end = u ? Float.MAX_VALUE : -Float.MAX_VALUE;
        for (int i = a; i <= b; i++) end = u ? Math.min(end, hy[i] - 3.4f * s) : Math.max(end, hy[i] + 3.4f * s);
        float off = u ? 0.62f * s : -0.62f * s;
        stroke(pt, color, Math.max(1.2f, s * 0.11f));
        for (int i = a; i <= b; i++) cv.drawLine(nx[i] + off, hy[i], nx[i] + off, end, pt);
        if (b > a) {
            beam(cv, pt, color, nx[a] + off, nx[b] + off, end, u, s, 0);
            // deuxième barre : suites de doubles croches
            int i = a;
            while (i <= b) {
                if (base(m.get(i).beats) <= 0.25 + 1e-9) {
                    int j = i;
                    while (j + 1 <= b && base(m.get(j + 1).beats) <= 0.25 + 1e-9) j++;
                    if (j > i) beam(cv, pt, color, nx[i] + off, nx[j] + off, end, u, s, 1);
                    else beam(cv, pt, color, nx[i] + off, nx[i] + off + (i == b ? -1 : 1) * 0.9f * s, end, u, s, 1);
                    i = j + 1;
                } else i++;
            }
        } else {
            // note seule : crochet
            stroke(pt, color, Math.max(1.4f, s * 0.14f));
            Path p = new Path();
            float sx = nx[a] + off, dir = u ? 1 : -1;
            p.moveTo(sx, end);
            p.quadTo(sx + 0.3f * s, end + dir * 1.3f * s, sx + 1.0f * s, end + dir * 2.0f * s);
            cv.drawPath(p, pt);
        }
    }

    private static void beam(Canvas cv, Paint pt, int color, float x1, float x2, float end, boolean up, float s, int level) {
        float th = 0.5f * s, y = up ? end + level * 0.8f * s : end - level * 0.8f * s - th;
        Path p = new Path();
        p.moveTo(Math.min(x1, x2), y); p.lineTo(Math.max(x1, x2), y); p.lineTo(Math.max(x1, x2), y + th); p.lineTo(Math.min(x1, x2), y + th); p.lineTo(Math.min(x1, x2), y);
        fill(pt, color);
        cv.drawPath(p, pt);
    }
}
