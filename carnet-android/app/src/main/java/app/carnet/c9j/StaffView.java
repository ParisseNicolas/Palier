package app.carnet.c9j;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import java.util.List;

/** Vue d'une portée dessinée par StaffRender ; la hauteur s'adapte à la largeur disponible. */
final class StaffView extends View {
    private final List<Notation.Note> notes;
    private final List<int[]> slurs;
    private final int fifths, color;
    private final float s;
    private final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] px, py;
    private java.util.function.IntConsumer onNote;

    StaffView(Context c, List<Notation.Note> notes, int fifths, int color, float spacePx) { this(c, notes, fifths, color, spacePx, null); }

    StaffView(Context c, List<Notation.Note> notes, int fifths, int color, float spacePx, List<int[]> slurs) {
        super(c);
        this.notes = notes; this.fifths = fifths; this.color = color; this.s = spacePx; this.slurs = slurs;
        px = new float[notes.size()]; py = new float[notes.size()];
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        if (w <= 0) w = getResources().getDisplayMetrics().widthPixels;
        int h = (int) Math.ceil(StaffRender.draw(null, pt, w, s, notes, fifths, color, slurs));
        setMeasuredDimension(w, h);
    }

    @Override protected void onDraw(Canvas cv) { StaffRender.draw(cv, pt, getWidth(), s, notes, fifths, color, slurs, px, py); }

    /** Appelé avec l'indice de la note touchée (les silences sont ignorés). */
    void setOnNote(java.util.function.IntConsumer l) { onNote = l; }

    @Override public boolean onTouchEvent(android.view.MotionEvent e) {
        if (onNote == null) return false;
        if (e.getAction() == android.view.MotionEvent.ACTION_DOWN) return true;
        if (e.getAction() != android.view.MotionEvent.ACTION_UP) return true;
        int best = Notation.nearest(px, py, notes, e.getX(), e.getY(), 1.6f * s * 1.4f);
        if (best >= 0) { performClick(); onNote.accept(best); }
        return true;
    }

    @Override public boolean performClick() { return super.performClick(); }


}
