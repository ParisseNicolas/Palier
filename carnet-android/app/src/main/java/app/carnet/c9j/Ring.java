package app.carnet.c9j;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Cercle de progression : le nombre au centre, l'arc se remplit jusqu'à l'objectif. */
final class Ring extends View {
    private final Ui ui;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private double frac;
    private String main = "", sub = "";
    private int color;

    Ring(Context c, Ui ui) { super(c); this.ui = ui; }

    void set(double frac, String main, String sub, int color) { this.frac = frac; this.main = main; this.sub = sub; this.color = color; invalidate(); }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), sw = ui.dp(16), d = Math.min(w, h) - sw;
        r.set((w - d) / 2, (h - d) / 2, (w + d) / 2, (h + d) / 2);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sw); p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(ui.line2);
        c.drawArc(r, 0, 360, false, p);
        if (frac > 0) { p.setColor(color); c.drawArc(r, -90, (float) (360 * Math.min(1, frac)), false, p); }
        p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.CENTER); p.setStrokeWidth(0);
        p.setColor(ui.fg); p.setFakeBoldText(true); p.setTextSize(ui.dp(36));
        c.drawText(main, w / 2, h / 2 + ui.dp(8), p);
        p.setFakeBoldText(false); p.setColor(ui.muted); p.setTextSize(ui.dp(14));
        c.drawText(sub, w / 2, h / 2 + ui.dp(30), p);
    }
}
