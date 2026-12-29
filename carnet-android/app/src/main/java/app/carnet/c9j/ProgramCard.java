package app.carnet.c9j;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Encadré de choix d'un programme : fond en dégradé avec pictogrammes dessinés en code, titre et une ligne de description. */
final class ProgramCard extends FrameLayout {
    private static final class Art extends View {
        private final Ui ui;
        private final String[] kinds;
        private final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        Art(Context c, Ui ui, String[] kinds) { super(c); this.ui = ui; this.kinds = kinds; }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), s = Math.min(h * 0.62f, ui.dp(70));
            for (int i = 0; i < kinds.length; i++) {
                float cx = w - s * 0.75f - i * s * 1.05f, cy = h * (i % 2 == 0 ? 0.42f : 0.62f);
                PathIcons.draw(cv, kinds[i], cx, cy, s, 0x55FFFFFF, 0, pt);
            }
        }
    }

    ProgramCard(Ui ui, String title, String subtitle, int colorFrom, int colorTo, String[] kinds, boolean selected, Runnable onClick) {
        super(ui.cx);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{colorFrom, colorTo});
        g.setCornerRadius(ui.dp(14));
        g.setStroke(selected ? ui.dp(3) : ui.dp(1), selected ? ui.fg : ui.line2);
        setBackground(g);
        addView(new Art(ui.cx, ui, kinds), new FrameLayout.LayoutParams(-1, -1));
        LinearLayout txt = new LinearLayout(ui.cx);
        txt.setOrientation(LinearLayout.VERTICAL);
        txt.setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14));
        txt.setGravity(Gravity.BOTTOM);
        TextView t = ui.text(title, 28, 0xFFFFFFFF, true);
        TextView s = ui.text(subtitle, 18, 0xFFEAF0F5, false);
        txt.addView(t);
        txt.addView(s);
        addView(txt, new FrameLayout.LayoutParams(-1, -1));
        if (selected) {
            TextView ck = ui.text("✓", 20, 0xFFFFFFFF, true);
            ck.setGravity(Gravity.CENTER);
            ck.setBackground(ui.box(ui.ok, 0, 20));
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ui.dp(36), ui.dp(36), Gravity.TOP | Gravity.END);
            lp.setMargins(0, ui.dp(10), ui.dp(10), 0);
            addView(ck, lp);
        }
        setMinimumHeight(ui.dp(150));
        setClickable(true);
        setOnClickListener(v -> onClick.run());
    }

    @Override protected void onMeasure(int w, int h) { super.onMeasure(w, MeasureSpec.makeMeasureSpec(Math.max(getMinimumHeight(), 0), MeasureSpec.EXACTLY)); }
}
