package app.carnet.c9j;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Rangée de pastilles : étapes faites pleines, courante cerclée, à venir grises. */
final class Dots extends View {
    private int n, cur;
    private float k = 1f;   // échelle des pastilles (grand écran, mode senior)
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Ui ui;
    Dots(Context c, Ui ui) { super(c); this.ui = ui; }
    private java.util.function.IntConsumer pick;
    void setOnPick(java.util.function.IntConsumer f) { pick = f; }
    void setScale(float s) { k = s; }
    private float x0() { float r = ui.dp(6) * k, gap = ui.dp(10) * k, w = n * 2 * r + (n - 1) * gap; return (getWidth() - w) / 2 + r; }
    @Override public boolean onTouchEvent(android.view.MotionEvent e) {
        if (e.getAction() == android.view.MotionEvent.ACTION_DOWN) return n > 0;
        if (e.getAction() != android.view.MotionEvent.ACTION_UP || n <= 0 || pick == null) return false;
        float step = (2 * ui.dp(6) + ui.dp(10)) * k;
        int k = Math.round((e.getX() - x0()) / step);
        if (k >= 0 && k < cur) pick.accept(k);   // seules les étapes déjà passées sont cliquables
        return true;
    }
    void set(int n, int cur) { if (n != this.n || cur != this.cur) { this.n = n; this.cur = cur; invalidate(); } }
    @Override protected void onDraw(Canvas c) {
        if (n <= 0) return;
        float r = ui.dp(6) * k, gap = ui.dp(10) * k, w = n * 2 * r + (n - 1) * gap;
        float x = (getWidth() - w) / 2 + r, y = getHeight() / 2f;
        for (int k = 0; k < n; k++, x += 2 * r + gap) {
            if (k < cur) { p.setStyle(Paint.Style.FILL); p.setColor(Notif.CUR); c.drawCircle(x, y, r, p); }
            else if (k == cur) {
                p.setStyle(Paint.Style.FILL); p.setColor(Notif.CUR); c.drawCircle(x, y, r * 0.55f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(ui.dp(2) * k); c.drawCircle(x, y, r * 1.25f, p);
            } else { p.setStyle(Paint.Style.FILL); p.setColor(ui.line2); c.drawCircle(x, y, r, p); }
        }
    }
}
