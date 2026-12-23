package app.carnet.c9j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Graphiques portés du site (hrChart, barChart, rhrChart) sous forme de primitives géométriques
 * dans un repère W x H. La vue Android les dessine ; les tests les comparent au SVG du site.
 */
final class ChartPrims {
    private ChartPrims() {}

    static final class Prim {
        String type;      // line, rect, text, path, polyline, circle, polygon
        String role;      // grid, axis, band, mk, ln, force, cardio, line2, text, dash
        double[] n = new double[0];
        String s = "";    // texte, ou tracé d'un path
        String anchor = "start";
    }

    static final class Chart {
        double w, h, font = 12;
        final List<Prim> p = new ArrayList<>();
    }

    private static Prim prim(String type, String role, double... n) {
        Prim x = new Prim(); x.type = type; x.role = role; x.n = n;
        return x;
    }
    private static Prim text(double x, double y, String anchor, String s, String role) {
        Prim t = prim("text", role, x, y); t.anchor = anchor; t.s = s;
        return t;
    }
    private static double r1(double v) { return Math.round(v * 10) / 10.0; }
    private static String f(double v) { return Json.numberToString(v); }

    /* ---------- courbe de FC ---------- */
    static final class Band { double t0, t1, lo, hi; Band(double a, double b, double c, double d) { t0 = a; t1 = b; lo = c; hi = d; } }

    static Chart hr(List<Object> ser, int bin, double xMaxIn, List<Band> bands, List<Double> marks, double hIn) {
        final double W = 360, H = hIn > 0 ? hIn : 110, L = 30, R = 6, Tp = 6, B = 16, pw = W - L - R, ph = H - Tp - B;
        if (ser == null) ser = new ArrayList<>();
        if (bands == null) bands = new ArrayList<>();
        if (marks == null) marks = new ArrayList<>();
        boolean any = false;
        double mn = Double.POSITIVE_INFINITY, mx = Double.NEGATIVE_INFINITY;
        for (Object o : ser) if (o instanceof Number) { double v = ((Number) o).doubleValue(); any = true; mn = Math.min(mn, v); mx = Math.max(mx, v); }
        for (Band b : bands) { any = true; mn = Math.min(mn, Math.min(b.lo, b.hi)); mx = Math.max(mx, Math.max(b.lo, b.hi)); }
        double lo = any ? mn : 60, hi = any ? mx : 180;
        lo = Math.floor((lo - 5) / 10) * 10; hi = Math.ceil((hi + 5) / 10) * 10;
        if (hi - lo < 40) hi = lo + 40;
        double xMax = Math.max(Math.max(xMaxIn, ser.size() * (double) bin), 1);
        double step = xMax > 2400 ? 600 : xMax > 900 ? 300 : xMax > 300 ? 120 : 60;
        final double lo_ = lo, hi_ = hi, xMax_ = xMax;
        java.util.function.DoubleUnaryOperator X = t -> r1(L + pw * Math.min(1, t / xMax_));
        java.util.function.DoubleUnaryOperator Y = v -> r1(Tp + ph * (1 - (v - lo_) / (hi_ - lo_)));
        Chart c = new Chart(); c.w = W; c.h = H; c.font = 9;
        double[] gv = {lo, (lo + hi) / 2, hi};
        for (double v : gv) {
            c.p.add(prim("line", "grid", L, Y.applyAsDouble(v), W - R, Y.applyAsDouble(v)));
            c.p.add(text(L - 4, Y.applyAsDouble(v) + 3, "end", String.valueOf(Math.round(v)), "text"));
        }
        for (Band b : bands) {
            c.p.add(prim("rect", "band", X.applyAsDouble(b.t0), Y.applyAsDouble(b.hi), Math.max(0, X.applyAsDouble(b.t1) - X.applyAsDouble(b.t0)), Math.max(0, Y.applyAsDouble(b.lo) - Y.applyAsDouble(b.hi))));
        }
        for (double t : marks) c.p.add(prim("line", "mk", X.applyAsDouble(t), Tp, X.applyAsDouble(t), Tp + ph));
        for (double t = 0; t <= xMax; t += step) c.p.add(text(X.applyAsDouble(t), H - 3, "middle", Math.round(t / 60) + (t == 0 ? " min" : ""), "text"));
        StringBuilder d = new StringBuilder();
        boolean open = false;
        int len = 0;
        for (int i = 0; i < ser.size(); i++) {
            Object o = ser.get(i);
            if (!(o instanceof Number)) { if (open && len == 1) d.append("l0.01 0"); open = false; continue; }
            d.append(open ? "L" : "M").append(f(X.applyAsDouble(i * (double) bin + bin / 2.0))).append(' ').append(f(Y.applyAsDouble(((Number) o).doubleValue())));
            if (!open) len = 0;
            open = true; len++;
        }
        if (open && len == 1) d.append("l0.01 0");
        if (d.length() > 0) { Prim p = prim("path", "ln"); p.s = d.toString(); c.p.add(p); }
        return c;
    }

    /* ---------- minutes de cardio par cycle ---------- */
    static final class BarRow { String label; double p, d; BarRow(String l, double p, double d) { label = l; this.p = p; this.d = d; } }

    static Chart bars(List<BarRow> rows) {
        final double W = 560, H = 200, L = 40, B = 28, T = 12, R = 8, ih = H - T - B, iw = W - L - R;
        double max = 60;
        for (BarRow r : rows) max = Math.max(max, Math.max(r.p, r.d));
        double top = Math.ceil(max / 60) * 60;
        Chart c = new Chart(); c.w = W; c.h = H;
        double[] tv = {0, top / 2, top};
        for (double t : tv) {
            double y = T + ih - ih * t / top;
            c.p.add(prim("line", "axis", L, y, W - R, y));
            c.p.add(text(L - 6, y + 4, "end", String.valueOf(Math.round(t)), "text"));
        }
        double gw = iw / rows.size(), bw = Math.min(34, gw / 3);
        for (int i = 0; i < rows.size(); i++) {
            BarRow r = rows.get(i);
            double cx = L + gw * i + gw / 2, hp = ih * r.p / top, hd = ih * r.d / top;
            c.p.add(prim("rect", "line2", cx - bw - 2, T + ih - hp, bw, hp));
            c.p.add(prim("rect", "cardio", cx + 2, T + ih - hd, bw, hd));
            c.p.add(text(cx, H - 9, "middle", r.label, "text"));
        }
        return c;
    }

    /* ---------- FC de repos au réveil ---------- */
    static Chart rhr(List<Rules.Meas> pts, String from, String to, Double baseV) {
        final double W = 560, H = 190, L = 40, B = 28, T = 12, R = 12, ih = H - T - B, iw = W - L - R;
        final int span = Math.max(1, Rules.diffDays(from, to));
        double mn = Double.POSITIVE_INFINITY, mx = Double.NEGATIVE_INFINITY;
        for (Rules.Meas p : pts) { mn = Math.min(mn, p.hr); mx = Math.max(mx, p.hr); }
        if (baseV != null) { mn = Math.min(mn, baseV); mx = Math.max(mx, baseV); }
        final double lo = Math.floor(mn - 2), hi = Math.ceil(mx + 2);
        java.util.function.ToDoubleFunction<String> X = d -> L + iw * Rules.diffDays(from, d) / span;
        java.util.function.DoubleUnaryOperator Y = v -> T + ih - ih * (v - lo) / (hi - lo);
        Chart c = new Chart(); c.w = W; c.h = H;
        double[] gv = {lo, (lo + hi) / 2, hi};
        for (double t : gv) {
            double y = Y.applyAsDouble(t);
            c.p.add(prim("line", "axis", L, y, W - R, y));
            c.p.add(text(L - 6, y + 4, "end", String.valueOf(Math.round(t)), "text"));
        }
        if (baseV != null) {
            double y = Y.applyAsDouble(baseV);
            c.p.add(prim("line", "dash", L, y, W - R, y));
            c.p.add(text(W - R, y - 5, "end", "base " + Rules.fmt(baseV, 1), "force"));
        }
        List<List<Rules.Meas>> seg = new ArrayList<>();
        List<Rules.Meas> cur = new ArrayList<>();
        for (int i = 0; i < pts.size(); i++) {
            if (i > 0 && Rules.diffDays(pts.get(i - 1).date, pts.get(i).date) > 7) { seg.add(cur); cur = new ArrayList<>(); }
            cur.add(pts.get(i));
        }
        if (!cur.isEmpty()) seg.add(cur);
        for (List<Rules.Meas> g : seg) {
            if (g.size() > 1) {
                double[] xy = new double[g.size() * 2];
                for (int i = 0; i < g.size(); i++) { xy[2 * i] = X.applyAsDouble(g.get(i).date); xy[2 * i + 1] = Y.applyAsDouble(g.get(i).hr); }
                c.p.add(prim("polyline", "cardio", xy));
            }
        }
        if (span <= 120 || pts.size() <= 40) {
            for (Rules.Meas p : pts) {
                double x = X.applyAsDouble(p.date), y = Y.applyAsDouble(p.hr);
                if ("assis".equals(p.pos)) c.p.add(prim("polygon", "cardio", x, y - 5, x + 5, y, x, y + 5, x - 5, y));
                else c.p.add(prim("circle", "cardio", x, y, 3.5));
            }
        }
        c.p.add(text(L, H - 9, "start", Rules.dshort(from), "text"));
        c.p.add(text(W - R, H - 9, "end", Rules.dshort(to), "text"));
        return c;
    }

    /* ---------- évolution d'un max : paliers datés, valeur maintenue jusqu'à aujourd'hui ---------- */
    /** pts : {jours depuis from, valeur} triés par date. */
    static Chart maxes(List<double[]> pts, int spanDays, String from, String to) {
        final double W = 560, H = 120, L = 44, B = 22, T = 10, R = 14, ih = H - T - B, iw = W - L - R;
        final int span = Math.max(1, spanDays);
        double mn = Double.POSITIVE_INFINITY, mx = Double.NEGATIVE_INFINITY;
        for (double[] q : pts) { mn = Math.min(mn, q[1]); mx = Math.max(mx, q[1]); }
        if (pts.isEmpty()) { mn = 0; mx = 1; }
        double pad = Math.max(2.5, (mx - mn) * 0.15);
        final double lo = mn - pad, hi = mx + pad;
        java.util.function.DoubleUnaryOperator X = d -> L + iw * d / span;
        java.util.function.DoubleUnaryOperator Y = v -> T + ih - ih * (v - lo) / (hi - lo);
        Chart c = new Chart(); c.w = W; c.h = H;
        double[] gv = {mn, mx};
        for (double t : gv) {
            double y = Y.applyAsDouble(t);
            c.p.add(prim("line", "axis", L, y, W - R, y));
            c.p.add(text(L - 6, y + 4, "end", Rules.fmt(t), "text"));
            if (mn == mx) break;
        }
        if (!pts.isEmpty()) {
            double[] xy = new double[(pts.size() + 1) * 2];
            for (int i = 0; i < pts.size(); i++) { xy[2 * i] = X.applyAsDouble(pts.get(i)[0]); xy[2 * i + 1] = Y.applyAsDouble(pts.get(i)[1]); }
            xy[2 * pts.size()] = X.applyAsDouble(span);
            xy[2 * pts.size() + 1] = Y.applyAsDouble(pts.get(pts.size() - 1)[1]);
            if (pts.size() > 1 || span > 0) c.p.add(prim("polyline", "force", xy));
            for (double[] q : pts) c.p.add(prim("circle", "force", X.applyAsDouble(q[0]), Y.applyAsDouble(q[1]), 3.5));
        }
        c.p.add(text(L, H - 6, "start", Rules.dshort(from), "text"));
        c.p.add(text(W - R, H - 6, "end", Rules.dshort(to), "text"));
        return c;
    }

    /* ---------- sommeil : une barre par nuit (heures), moyenne 7 jours, repère de 8 h ---------- */
    /** pts, avg : {jours depuis from, heures}. */
    static Chart sleep(List<double[]> pts, List<double[]> avg, int spanDays, String from, String to) {
        final double W = 560, H = 190, L = 40, B = 28, T = 12, R = 12, ih = H - T - B, iw = W - L - R;
        final int span = Math.max(1, spanDays);
        double mx = 9;
        for (double[] q : pts) mx = Math.max(mx, Math.ceil(q[1]));
        final double hi = mx;
        java.util.function.DoubleUnaryOperator X = d -> L + iw * d / span;
        java.util.function.DoubleUnaryOperator Y = v -> T + ih - ih * v / hi;
        Chart c = new Chart(); c.w = W; c.h = H;
        for (double t : new double[]{0, hi / 2, hi}) {
            double y = Y.applyAsDouble(t);
            c.p.add(prim("line", "axis", L, y, W - R, y));
            c.p.add(text(L - 6, y + 4, "end", Rules.fmt(t, 1) + " h", "text"));
        }
        double bw = Math.max(1.5, Math.min(14, iw / (span + 1) * 0.7));
        for (double[] q : pts) {
            double h = Math.max(0, ih * q[1] / hi);
            c.p.add(prim("rect", "line2", X.applyAsDouble(q[0]) - bw / 2, T + ih - h, bw, h));
        }
        List<List<double[]>> seg = new ArrayList<>();
        List<double[]> cur = new ArrayList<>();
        for (int i = 0; i < avg.size(); i++) {
            if (i > 0 && avg.get(i)[0] - avg.get(i - 1)[0] > 7) { seg.add(cur); cur = new ArrayList<>(); }
            cur.add(avg.get(i));
        }
        if (!cur.isEmpty()) seg.add(cur);
        for (List<double[]> g : seg) if (g.size() > 1) {
            double[] xy = new double[g.size() * 2];
            for (int i = 0; i < g.size(); i++) { xy[2 * i] = X.applyAsDouble(g.get(i)[0]); xy[2 * i + 1] = Y.applyAsDouble(g.get(i)[1]); }
            c.p.add(prim("polyline", "force", xy));
        }
        c.p.add(text(L, H - 9, "start", Rules.dshort(from), "text"));
        c.p.add(text(W - R, H - 9, "end", Rules.dshort(to), "text"));
        return c;
    }

    /* ---------- poids : même cadre que la FC de repos ; points, moyenne 7 jours, objectif ---------- */
    /** pts, avg : {jours depuis from, kg}. */
    static Chart weight(List<double[]> pts, List<double[]> avg, int spanDays, String from, String to, Double goal) {
        final double W = 560, H = 190, L = 40, B = 28, T = 12, R = 12, ih = H - T - B, iw = W - L - R;
        final int span = Math.max(1, spanDays);
        double mn = Double.POSITIVE_INFINITY, mx = Double.NEGATIVE_INFINITY;
        for (double[] q : pts) { mn = Math.min(mn, q[1]); mx = Math.max(mx, q[1]); }
        if (goal != null) { mn = Math.min(mn, goal); mx = Math.max(mx, goal); }
        if (pts.isEmpty() && goal == null) { mn = 60; mx = 80; }
        final double lo = Math.floor(mn - 0.5), hi = Math.max(Math.ceil(mx + 0.5), lo + 2);
        java.util.function.DoubleUnaryOperator X = d -> L + iw * d / span;
        java.util.function.DoubleUnaryOperator Y = v -> T + ih - ih * (v - lo) / (hi - lo);
        Chart c = new Chart(); c.w = W; c.h = H;
        double[] gv = {lo, (lo + hi) / 2, hi};
        for (double t : gv) {
            double y = Y.applyAsDouble(t);
            c.p.add(prim("line", "axis", L, y, W - R, y));
            c.p.add(text(L - 6, y + 4, "end", Rules.fmt(t, 1), "text"));
        }
        if (goal != null) {
            double y = Y.applyAsDouble(goal);
            c.p.add(prim("line", "dash", L, y, W - R, y));
            c.p.add(text(W - R, y - 5, "end", "objectif " + Rules.fmt(goal, 1), "force"));
        }
        List<List<double[]>> seg = new ArrayList<>();
        List<double[]> cur = new ArrayList<>();
        for (int i = 0; i < avg.size(); i++) {
            if (i > 0 && avg.get(i)[0] - avg.get(i - 1)[0] > 7) { seg.add(cur); cur = new ArrayList<>(); }
            cur.add(avg.get(i));
        }
        if (!cur.isEmpty()) seg.add(cur);
        for (List<double[]> g : seg) if (g.size() > 1) {
            double[] xy = new double[g.size() * 2];
            for (int i = 0; i < g.size(); i++) { xy[2 * i] = X.applyAsDouble(g.get(i)[0]); xy[2 * i + 1] = Y.applyAsDouble(g.get(i)[1]); }
            c.p.add(prim("polyline", "force", xy));
        }
        if (span <= 120 || pts.size() <= 40) for (double[] q : pts) c.p.add(prim("circle", "cardio", X.applyAsDouble(q[0]), Y.applyAsDouble(q[1]), 3.5));
        c.p.add(text(L, H - 9, "start", Rules.dshort(from), "text"));
        c.p.add(text(W - R, H - 9, "end", Rules.dshort(to), "text"));
        return c;
    }

    /* ---------- HRV du matin : points, moyenne 7 jours, plage de normalité ---------- */
    static Chart hrv(List<Rules.Meas> pts, List<double[]> avg, String from, String to, Double bandLo, Double bandHi) {
        final double W = 560, H = 190, L = 40, B = 28, T = 12, R = 12, ih = H - T - B, iw = W - L - R;
        final int span = Math.max(1, Rules.diffDays(from, to));
        double mn = Double.POSITIVE_INFINITY, mx = Double.NEGATIVE_INFINITY;
        for (Rules.Meas p : pts) { mn = Math.min(mn, p.ln); mx = Math.max(mx, p.ln); }
        if (bandLo != null) { mn = Math.min(mn, bandLo); mx = Math.max(mx, bandHi); }
        final double lo = Math.floor((mn - 0.1) * 10) / 10, hi = Math.ceil((mx + 0.1) * 10) / 10;
        java.util.function.ToDoubleFunction<String> X = d -> L + iw * Rules.diffDays(from, d) / span;
        java.util.function.DoubleUnaryOperator Y = v -> T + ih - ih * (v - lo) / (hi - lo);
        Chart c = new Chart(); c.w = W; c.h = H;
        double[] gv = {lo, (lo + hi) / 2, hi};
        for (double t : gv) {
            double y = Y.applyAsDouble(t);
            c.p.add(prim("line", "axis", L, y, W - R, y));
            c.p.add(text(L - 6, y + 4, "end", Rules.fmt(t, 1), "text"));
        }
        if (bandLo != null) c.p.add(prim("rect", "band", L, Y.applyAsDouble(bandHi), iw, Math.max(0, Y.applyAsDouble(bandLo) - Y.applyAsDouble(bandHi))));
        for (Rules.Meas p : pts) {
            double x = X.applyAsDouble(p.date), y = Y.applyAsDouble(p.ln);
            if ("assis".equals(p.pos)) c.p.add(prim("polygon", "cardio", x, y - 4, x + 4, y, x, y + 4, x - 4, y));
            else c.p.add(prim("circle", "cardio", x, y, 3));
        }
        if (avg.size() > 1) {
            double[] xy = new double[avg.size() * 2];
            for (int i = 0; i < avg.size(); i++) { xy[2 * i] = L + iw * avg.get(i)[0] / span; xy[2 * i + 1] = Y.applyAsDouble(avg.get(i)[1]); }
            c.p.add(prim("polyline", "force", xy));
        }
        c.p.add(text(L, H - 9, "start", Rules.dshort(from), "text"));
        c.p.add(text(W - R, H - 9, "end", Rules.dshort(to), "text"));
        return c;
    }

    /** SVG minimal des primitives, pour comparer la géométrie avec celle du site. */
    static String toSvg(Chart c) {
        StringBuilder b = new StringBuilder("<svg>");
        for (Prim p : c.p) {
            switch (p.type) {
                case "line": b.append("<line x1=\"").append(f(p.n[0])).append("\" y1=\"").append(f(p.n[1])).append("\" x2=\"").append(f(p.n[2])).append("\" y2=\"").append(f(p.n[3])).append("\"/>"); break;
                case "rect": b.append("<rect x=\"").append(f(p.n[0])).append("\" y=\"").append(f(p.n[1])).append("\" width=\"").append(f(p.n[2])).append("\" height=\"").append(f(p.n[3])).append("\"/>"); break;
                case "text": b.append("<text x=\"").append(f(p.n[0])).append("\" y=\"").append(f(p.n[1])).append("\" text-anchor=\"").append(p.anchor).append("\">").append(p.s.replace("&", "&amp;").replace("<", "&lt;")).append("</text>"); break;
                case "path": b.append("<path d=\"").append(p.s).append("\"/>"); break;
                case "circle": b.append("<circle cx=\"").append(f(p.n[0])).append("\" cy=\"").append(f(p.n[1])).append("\" r=\"").append(f(p.n[2])).append("\"/>"); break;
                case "polyline": case "polygon": {
                    StringBuilder pts = new StringBuilder();
                    for (int i = 0; i < p.n.length; i += 2) { if (i > 0) pts.append(' '); pts.append(f(p.n[i])).append(',').append(f(p.n[i + 1])); }
                    b.append('<').append(p.type).append(" points=\"").append(pts).append("\"/>");
                    break;
                }
                default: break;
            }
        }
        return b.append("</svg>").toString();
    }

    /* ---------- séances mesurées : courbe et bandes ---------- */
    @SuppressWarnings("unchecked")
    static Chart measured(Map<String, Object> it, double h) {
        String kind = String.valueOf(it.get("kind"));
        int bin = Rules.fin(Rules.num(it.get("bin"))) ? (int) Rules.num(it.get("bin")) : 5;
        List<Object> ser = Rules.l(it.get("s"));
        List<Object> ph = Rules.l(it.get("ph"));
        List<Band> bands = new ArrayList<>();
        List<Double> marks = new ArrayList<>();
        if (ph == null) ph = new ArrayList<>();
        double dur = Rules.num(it.get("dur"));
        Map<String, Object> zone = Rules.m(it.get("zone"));
        for (Object r : ph) {
            double t0 = Rules.num(Rules.at(r, 0)), t1raw = Rules.num(Rules.at(r, 1));
            if (t0 > 0) marks.add(t0);
            if (kind.equals("guided") && zone != null) {
                Object z = Rules.at(r, 3);
                Object rg = z instanceof String ? zone.get(z) : null;
                if (rg != null) {
                    double lo = Rules.num(Rules.at(rg, 0)), hi = Rules.num(Rules.at(rg, 1));
                    if (Rules.fin(lo) && Rules.fin(hi)) bands.add(new Band(t0, Rules.at(r, 1) == null ? dur : t1raw, lo, hi));
                }
            }
        }
        double n = ser == null ? 0 : ser.size();
        double xMax = kind.equals("ramp") ? Rules.num(it.get("xmax")) : Math.max(dur, n * bin);
        if (!Rules.fin(xMax)) xMax = 0;
        return hr(ser, bin, xMax, bands, marks, h);
    }
}
