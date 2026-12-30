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

    StaffView(Context c, List<Notation.Note> notes, int fifths, int color, float spacePx) { this(c, notes, fifths, color, spacePx, null); }

    StaffView(Context c, List<Notation.Note> notes, int fifths, int color, float spacePx, List<int[]> slurs) {
        super(c);
        this.notes = notes; this.fifths = fifths; this.color = color; this.s = spacePx; this.slurs = slurs;
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        if (w <= 0) w = getResources().getDisplayMetrics().widthPixels;
        int h = (int) Math.ceil(StaffRender.draw(null, pt, w, s, notes, fifths, color, slurs));
        setMeasuredDimension(w, h);
    }

    @Override protected void onDraw(Canvas cv) { StaffRender.draw(cv, pt, getWidth(), s, notes, fifths, color, slurs); }
}
