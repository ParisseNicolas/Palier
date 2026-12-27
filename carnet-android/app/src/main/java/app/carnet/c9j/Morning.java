package app.carnet.c9j;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Mesure du matin (FC de repos et HRV, indicateur RMSSD), portée de amStats, amCheck, amWeek, amStart et amFinish du site.
 * 90 s de stabilisation puis 60 s d'enregistrement des intervalles RR. Temps injecté (millisecondes).
 */
final class Morning {
    static final int STAB = 90, REC = 60, MIN_BEATS = 30;
    static final double MAX_ART = 5;
    static final long SILENCE = 5000;

    static final class Stats { int beats, kept, pairs; double artPct, seconds; Double hr, rmssd, ln; }
    static final class Week { int n; Double ln, hr; }
    static final class Result { String date; boolean save; Map<String, Object> hrv; }
    /** Résultat d'un pas de temps : fail non nul = échec (retour à l'introduction), result non nul = mesure terminée. */
    static final class Step { String fail; Result result; boolean measuring; double s; String phase; double progress; }

    
    static Double mean(List<Double> a) {
        if (a.isEmpty()) return null;
        double s = 0;
        for (double x : a) s += x;
        return s / a.size();
    }

    /** Un intervalle est écarté hors de 300 à 2000 ms ou à plus de 20 % de la médiane de ses voisins. */
    static Stats stats(List<Double> rr) {
        int n = rr.size();
        boolean[] ok = new boolean[n];
        for (int i = 0; i < n; i++) {
            double v = rr.get(i);
            if (v < 300 || v > 2000) { ok[i] = false; continue; }
            List<Double> near = new ArrayList<>();
            for (int j = Math.max(0, i - 2); j < Math.min(n, i + 3); j++) { double x = rr.get(j); if (x >= 300 && x <= 2000) near.add(x); }
            Collections.sort(near);
            double m = near.size() % 2 == 1 ? near.get((near.size() - 1) / 2) : (near.get(near.size() / 2 - 1) + near.get(near.size() / 2)) / 2;
            ok[i] = Math.abs(v - m) <= 0.2 * m;
        }
        List<Double> good = new ArrayList<>(), sq = new ArrayList<>();
        for (int i = 0; i < n; i++) if (ok[i]) good.add(rr.get(i));
        for (int i = 1; i < n; i++) if (ok[i] && ok[i - 1]) { double d = rr.get(i) - rr.get(i - 1); sq.add(Math.pow(d, 2)); }
        Stats s = new Stats();
        Double rm = sq.isEmpty() ? null : Math.sqrt(mean(sq));
        s.beats = n; s.kept = good.size(); s.pairs = sq.size();
        s.artPct = n > 0 ? 100.0 * (n - good.size()) / n : 100;
        s.hr = good.isEmpty() ? null : 60000 / mean(good);
        s.rmssd = rm; s.ln = rm != null && rm > 0 ? Math.log(rm) : null;
        double tot = 0;
        for (double x : rr) tot += x;
        s.seconds = tot / 1000;
        return s;
    }

    static String check(Stats st) {
        if (st.beats == 0) return "La ceinture n'a transmis aucun intervalle entre battements.";
        if (st.artPct > MAX_ART) return "Signal trop irrégulier : " + Rules.fmt(st.artPct, 1) + " % des battements écartés (limite " + (int) MAX_ART + " %). Humidifie les électrodes et reste immobile.";
        if (st.kept < MIN_BEATS || st.seconds < REC * 0.85 || st.rmssd == null) return "Enregistrement incomplet. Vérifie le contact de la ceinture.";
        return "";
    }

    /** Moyenne de ln RMSSD et de la FC sur les 7 derniers jours, même position, au moins 3 mesures. */
    static Week week(Rules R, String pos) {
        String t = R.today(), from = Rules.addDays(t, -6);
        List<Double> ln = new ArrayList<>(), hr = new ArrayList<>();
        Map<String, Object> w = Rules.m(R.st.get("wellness"));
        if (w != null) for (Map.Entry<String, Object> e : w.entrySet()) {
            Object h = Rules.get(e.getValue(), "hrv");
            if (Rules.truthy(h) && pos.equals(Rules.get(h, "pos")) && e.getKey().compareTo(from) >= 0 && e.getKey().compareTo(t) <= 0) {
                double lv = Rules.num(Rules.get(h, "ln"));
                if (Rules.fin(lv) && lv != 0) ln.add(lv);   // mesure manuelle : pas de HRV
                hr.add(Rules.num(Rules.get(h, "hr")));
            }
        }
        Week k = new Week();
        k.n = hr.size();
        k.ln = ln.size() >= 3 ? mean(ln) : null;
        k.hr = hr.size() >= 3 ? mean(hr) : null;
        return k;
    }

    /** Mesure manuelle : nombre de battements comptés en 1 min. Entier de 30 à 150, sinon null. */
    static Integer manualBpm(String text) {
        double v = Rules.num(text == null ? "" : text.trim());
        if (!Rules.fin(v) || v != Math.rint(v) || v < 30 || v > 150) return null;
        return (int) v;
    }

    /** Entrée « hrv » d'une mesure manuelle : FC seulement, sans RMSSD ni ln (la HRV exige la ceinture). */
    static Map<String, Object> manualEntry(int bpm, String pos, long wallMs) {
        Map<String, Object> h = new LinkedHashMap<>();
        h.put("hr", (double) bpm);
        h.put("pos", pos);
        h.put("at", iso(wallMs));
        h.put("manual", Boolean.TRUE);
        return h;
    }

    static boolean doneToday(Rules R) {
        Object h = Rules.get(Rules.get(R.st.get("wellness"), R.today()), "hrv");
        return Rules.truthy(h);
    }

    /** Ouverture automatique à chaque ouverture de l'appli, sans créneau : tant que la mesure du jour est absente, que « Pas de mesure aujourd'hui » n'a pas été touché et que le carnet n'est pas vide. */
    static boolean shouldAutoOpen(Rules R, String dismissed) {
        return !doneToday(R) && !R.today().equals(dismissed) && !Data.isEmpty(R.st);
    }

    static String iso(long wallMs) {
        return DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC).format(Instant.ofEpochMilli(wallMs));
    }

    /* ---------- déroulé d'une mesure ---------- */
    private long began, last;
    private Long t0;
    private final List<Double> rr = new ArrayList<>();
    private final String pos, today;
    private final long wallOffset;     // heure murale = temps injecté + wallOffset
    private final int hour;

    /** now : horloge monotone ; wallNow : heure murale au même instant ; hour : heure locale (0 à 23). */
    Morning(long now, long wallNow, int hour, String pos, String today) {
        began = now; wallOffset = wallNow - now; this.hour = hour; this.pos = pos; this.today = today;
    }

    /** Abonnement aux mesures établi : le délai de 20 s sans donnée part d'ici. */
    void subscribed(long now) { began = now; }

    boolean started() { return t0 != null; }

    void onBeat(long now, int hr, double[] rrs, Boolean contact) {
        if (hr == 0 || Boolean.FALSE.equals(contact)) return;
        last = now;
        if (t0 == null) { t0 = now; return; }
        double s = (now - t0) / 1000.0;
        if (s > STAB && s <= STAB + REC && rrs != null) for (double x : rrs) rr.add(x);
    }

    Step tick(long now) {
        Step st = new Step();
        if (t0 == null) {
            if (now - began > 20000) st.fail = "Aucune donnée. Vérifie le contact de la ceinture.";
            return st;
        }
        double s = (now - t0) / 1000.0, total = STAB + REC;
        st.s = s; st.measuring = true;
        if (now - last > SILENCE) { st.fail = "Signal interrompu. Vérifie la ceinture et recommence."; return st; }
        if (s >= total + 0.5) {
            Stats k = stats(rr);
            String why = check(k);
            if (!why.isEmpty()) { st.fail = why; return st; }
            Result r = new Result();
            r.date = today; r.save = true;
            Map<String, Object> h = new LinkedHashMap<>();
            h.put("rmssd", (double) Math.round(k.rmssd * 10) / 10);
            h.put("ln", (double) Math.round((k.ln == null ? 0 : k.ln) * 1000) / 1000);
            h.put("hr", (double) Math.round(k.hr));
            h.put("pos", pos);
            h.put("at", iso(now + wallOffset));
            h.put("beats", (double) k.beats);
            h.put("artPct", (double) Math.round(k.artPct * 10) / 10);
            r.hrv = h;
            st.result = r;
            return st;
        }
        st.progress = Math.min(1, s / total);
        st.phase = s < STAB ? "Installe-toi" : "Mesure en cours";
        return st;
    }
}
