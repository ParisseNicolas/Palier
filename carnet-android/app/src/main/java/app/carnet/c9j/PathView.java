package app.carnet.c9j;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

import java.util.List;

/** Chemin sinueux d'un nœud par jour (un micro-cycle), dans le style des parcours d'apprentissage. Toucher un nœud le sélectionne. */
final class PathView extends View {
    interface OnPick { void pick(int c, int d); }

    private final Ui ui;
    private final List<PlanPath.Node> nodes;
    private final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final OnPick cb;
    private int selC = -1, selD = -1;
    private final float[] nx, ny;
    private static final float[] OFF = {0f, 0.45f, 0.8f, 0.45f, 0f, -0.45f, -0.8f, -0.45f};

    PathView(Context cx, Ui ui, List<PlanPath.Node> nodes, OnPick cb) {
        super(cx);
        this.ui = ui; this.nodes = nodes; this.cb = cb;
        nx = new float[nodes.size()]; ny = new float[nodes.size()];
    }

    void select(int c, int d) { selC = c; selD = d; invalidate(); }

    private float step() { return ui.dp(78); }
    private float r() { return ui.dp(26); }

    @Override protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), Math.round(step() * nodes.size() + ui.dp(18)));
    }

    private void layout() {
        float w = getWidth(), amp = Math.min(w * 0.30f, ui.dp(110));
        for (int i = 0; i < nodes.size(); i++) { nx[i] = w / 2f + amp * OFF[i % OFF.length]; ny[i] = ui.dp(14) + r() + i * step(); }
    }

    @Override protected void onDraw(Canvas cv) {
        layout();
        pt.reset(); pt.setAntiAlias(true); pt.setStyle(Paint.Style.STROKE); pt.setStrokeCap(Paint.Cap.ROUND); pt.setStrokeWidth(ui.dp(6));
        for (int i = 0; i + 1 < nodes.size(); i++) {
            PlanPath.Node a = nodes.get(i);
            boolean passed = a.state.equals(PlanPath.DONE) || (a.state.equals(PlanPath.REST) && a.date.compareTo(App.get().rules.today()) < 0);
            pt.setColor(passed ? ui.ok : ui.line2);
            cv.drawLine(nx[i], ny[i], nx[i + 1], ny[i + 1], pt);
        }
        for (int i = 0; i < nodes.size(); i++) drawNode(cv, nodes.get(i), nx[i], ny[i]);
    }

    private void drawNode(Canvas cv, PlanPath.Node n, float x, float y) {
        float r = n.planned() ? r() : r() * 0.72f;
        int fill, stroke, ink;
        boolean done = n.state.equals(PlanPath.DONE);
        String today = App.get().rules.today();
        boolean restPast = n.state.equals(PlanPath.REST) && n.date.compareTo(today) < 0;
        if (done) { fill = ui.ok; stroke = ui.ok; ink = ui.dark ? ui.bg : 0xFFFFFFFF; }
        else if (n.state.equals(PlanPath.TODO) || n.state.equals(PlanPath.PARTIAL)) { fill = ui.forceSoft; stroke = ui.force; ink = ui.force; }
        else if (n.state.equals(PlanPath.MISSED)) { fill = ui.line; stroke = ui.line2; ink = ui.muted; }
        else if (restPast) { fill = ui.okSoft; stroke = ui.ok; ink = ui.ok; }
        else { fill = ui.surface2; stroke = ui.line2; ink = n.hasForce() || n.hasSession() ? ui.force : n.hasCardio() ? ui.cardio : ui.muted; }
        pt.reset(); pt.setAntiAlias(true);
        if (selC == n.c && selD == n.d) { pt.setStyle(Paint.Style.STROKE); pt.setStrokeWidth(ui.dp(3)); pt.setColor(ui.fg); cv.drawCircle(x, y, r + ui.dp(6), pt); pt.reset(); pt.setAntiAlias(true); }
        pt.setStyle(Paint.Style.FILL); pt.setColor(fill); cv.drawCircle(x, y, r, pt);
        pt.setStyle(Paint.Style.STROKE); pt.setStrokeWidth(ui.dp(n.today ? 4 : 2)); pt.setColor(n.today ? ui.force : stroke); cv.drawCircle(x, y, r, pt);
        String kind = n.hasForce() ? n.lift : n.hasCardio() ? n.sport : n.hasSession() ? "sess" + (App.get().rules.prog().isMusic() ? "M" : "") + n.session : "rest";
        boolean both = n.hasForce() && n.hasCardio();
        boolean past = n.date.compareTo(today) < 0;
        if (both) {
            // force et cardio le même jour : chaque partie a son propre état (faite, à faire, manquée)
            int fInk = n.fDone ? ui.ok : past ? ui.muted : ui.force;
            PathIcons.draw(cv, kind, x - r * 0.12f, y - r * 0.1f, r * 1.05f, done ? ink : fInk, fill, pt);
            float br = r * 0.45f, bx = x + r * 0.72f, by = y + r * 0.72f;
            int bFill = n.cDone ? ui.ok : past ? ui.line : ui.cardioSoft;
            int bLine = n.cDone ? ui.ok : past ? ui.line2 : ui.cardio;
            int bInk = n.cDone ? (ui.dark ? ui.bg : 0xFFFFFFFF) : past ? ui.muted : ui.cardio;
            pt.reset(); pt.setAntiAlias(true); pt.setStyle(Paint.Style.FILL); pt.setColor(ui.surface); cv.drawCircle(bx, by, br + ui.dp(2.5f), pt);
            pt.setColor(bFill); cv.drawCircle(bx, by, br, pt);
            pt.setStyle(Paint.Style.STROKE); pt.setStrokeWidth(ui.dp(1.5f)); pt.setColor(bLine); cv.drawCircle(bx, by, br, pt);
            PathIcons.draw(cv, n.sport, bx, by, br * 1.5f, bInk, bFill, pt);
        } else PathIcons.draw(cv, kind, x, y, r * 1.15f, ink, fill, pt);
        if (n.adj) { pt.reset(); pt.setAntiAlias(true); pt.setStyle(Paint.Style.FILL); pt.setColor(ui.warn); cv.drawCircle(x - r * 0.8f, y - r * 0.8f, ui.dp(5), pt); }
        if (done || (both && n.fDone)) {
            pt.reset(); pt.setAntiAlias(true); pt.setStyle(Paint.Style.FILL); pt.setColor(ui.surface); cv.drawCircle(x + r * 0.78f, y - r * 0.78f, ui.dp(9), pt);
            pt.setStyle(Paint.Style.STROKE); pt.setStrokeWidth(ui.dp(2)); pt.setColor(ui.ok); pt.setStrokeCap(Paint.Cap.ROUND);
            float cx = x + r * 0.78f, cy = y - r * 0.78f;
            cv.drawLine(cx - ui.dp(4), cy, cx - ui.dp(1), cy + ui.dp(3), pt); cv.drawLine(cx - ui.dp(1), cy + ui.dp(3), cx + ui.dp(4), cy - ui.dp(3), pt);
        }
        pt.reset(); pt.setAntiAlias(true); pt.setTextAlign(Paint.Align.CENTER); pt.setTextSize(ui.dp(Ui.sz(12))); pt.setColor(n.today ? ui.force : ui.muted);
        pt.setFakeBoldText(n.today);
        cv.drawText(n.day + " · " + Rules.dshort(n.date), x, y + r + ui.dp(13), pt);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_UP) {
            layout();
            for (int i = 0; i < nodes.size(); i++) {
                float dx = e.getX() - nx[i], dy = e.getY() - ny[i];
                if (dx * dx + dy * dy <= (r() + ui.dp(10)) * (r() + ui.dp(10))) { performClick(); cb.pick(nodes.get(i).c, nodes.get(i).d); return true; }
            }
        }
        return e.getAction() == MotionEvent.ACTION_DOWN || super.onTouchEvent(e);
    }

    @Override public boolean performClick() { return super.performClick(); }
}
