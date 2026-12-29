package app.carnet.c9j;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Les jours d'un cycle : un petit cercle par jour, coche quand l'objectif est atteint, jour courant en gras. */
final class CycleRings extends View {
    private final Ui ui;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private long[] v = new long[0];
    private int today = -1;   // indice du jour courant dans le cycle ; -1 : cycle futur, 99 : cycle passé

    CycleRings(Context c, Ui ui) { super(c); this.ui = ui; }

    void set(long[] v, int today) { this.v = v; this.today = today; invalidate(); }

    @Override protected void onDraw(Canvas c) {
        int n = v.length;
        float w = getWidth(), cell = w / n, d = Math.min(cell * 0.78f, ui.dp(40)), sw = Math.max(ui.dp(3), d * 0.14f);
        float cy = ui.dp(34);
        p.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < n; i++) {
            float cx = cell * (i + 0.5f);
            boolean future = i > today, isToday = i == today, reached = v[i] >= Steps.GOAL;
            r.set(cx - d / 2 + sw / 2, cy - d / 2 + sw / 2, cx + d / 2 - sw / 2, cy + d / 2 - sw / 2);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sw); p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(ui.line2);
            c.drawArc(r, 0, 360, false, p);
            if (!future && v[i] > 0) { p.setColor(reached ? ui.ok : ui.cardio); c.drawArc(r, -90, (float) (360 * Steps.fraction(v[i])), false, p); }
            p.setStyle(Paint.Style.FILL); p.setStrokeWidth(0);
            if (reached && !future) { p.setColor(ui.ok); p.setFakeBoldText(true); p.setTextSize(ui.dp(Ui.sz(14))); c.drawText("✓", cx, cy - d / 2 - ui.dp(4), p); }
            p.setColor(isToday ? ui.fg : ui.muted); p.setFakeBoldText(isToday); p.setTextSize(ui.dp(Ui.sz(13)));
            c.drawText("J" + (i + 1), cx, cy + d / 2 + ui.dp(18), p);
        }
        p.setFakeBoldText(false);
    }

    @Override protected void onMeasure(int wm, int hm) { setMeasuredDimension(View.MeasureSpec.getSize(wm), ui.dp(34 + 20 + 26)); }
}
