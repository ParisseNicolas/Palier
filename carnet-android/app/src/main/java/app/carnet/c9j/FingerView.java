package app.carnet.c9j;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Schéma simplifié d'un doigté : clé d'octave, trois trous de la main gauche, trois de la main droite (plein = doigt posé). */
final class FingerView extends View {
    private final Fingering.Fing f;
    private final int fg, accent;
    private final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);

    FingerView(Context c, Fingering.Fing f, int fg, int accent) { super(c); this.f = f; this.fg = fg; this.accent = accent; }

    @Override protected void onMeasure(int w, int h) {
        float d = getResources().getDisplayMetrics().density;
        setMeasuredDimension(MeasureSpec.getSize(w) > 0 ? MeasureSpec.getSize(w) : (int) (260 * d), (int) (210 * d));
    }

    @Override protected void onDraw(Canvas cv) {
        float d = getResources().getDisplayMetrics().density, r = 17 * d, cx = getWidth() / 2f;
        pt.setTextAlign(Paint.Align.CENTER);
        pt.setTextSize(13 * d);
        // clé d'octave (pouce gauche) en haut
        circle(cv, cx - 56 * d, 24 * d, r * 0.8f, f.octave, "O");
        pt.setStyle(Paint.Style.FILL);
        pt.setColor(fg);
        cv.drawText("octave", cx - 56 * d, 24 * d + r * 1.5f, pt);
        String[] n = {"1", "2", "3"};
        for (int i = 0; i < 3; i++) {
            float y = 64 * d + i * 44 * d;
            circle(cv, cx - 56 * d, y + 10 * d, r, f.left[i], n[i]);
            circle(cv, cx + 56 * d, y + 10 * d, r, f.right[i], n[i]);
        }
        pt.setStyle(Paint.Style.FILL);
        pt.setColor(fg);
        cv.drawText("main gauche", cx - 56 * d, 205 * d, pt);
        cv.drawText("main droite", cx + 56 * d, 205 * d, pt);
    }

    private void circle(Canvas cv, float x, float y, float r, boolean on, String label) {
        pt.setStyle(Paint.Style.FILL);
        pt.setColor(on ? accent : 0x00000000);
        cv.drawCircle(x, y, r, pt);
        pt.setStyle(Paint.Style.STROKE);
        pt.setStrokeWidth(2.5f);
        pt.setColor(fg);
        cv.drawCircle(x, y, r, pt);
        pt.setStyle(Paint.Style.FILL);
        pt.setColor(on ? 0xFFFFFFFF : fg);
        cv.drawText(label, x, y + 5 * getResources().getDisplayMetrics().density, pt);
    }
}
