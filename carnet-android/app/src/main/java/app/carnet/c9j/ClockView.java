package app.carnet.c9j;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

/**
 * Horloge à aiguilles réglable au doigt : la petite aiguille (heures) change l'heure, la grande (minutes) change les minutes.
 * Un toucher près du centre prend l'aiguille des heures, plus loin celle des minutes. Une graduation d'heure = 30 degrés, de minute = 6 degrés.
 * L'heure va de 0 à 23 (passer 12 h fait passer de matin à après-midi) ; tourner les minutes ne change pas l'heure.
 */
final class ClockView extends View {
    interface Listener { void onChange(int hour, int minute); }

    private final Ui ui;
    private final int accent;
    private final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int hour, minute;
    private boolean hourHand;
    private double prevAngle, acc;
    private Listener listener;

    ClockView(Context cx, Ui ui, int accent, int hour, int minute) {
        super(cx);
        this.ui = ui;
        this.accent = accent;
        this.hour = hour;
        this.minute = minute;
    }

    void listener(Listener l) { listener = l; }
    int hour() { return hour; }
    int minute() { return minute; }

    /** Réglage depuis les champs numériques. */
    void set(int h, int m) {
        if (h == hour && m == minute) return;
        hour = h; minute = m;
        invalidate();
    }

    private double angle(float x, float y) {
        double a = Math.toDegrees(Math.atan2(x - getWidth() / 2f, -(y - getHeight() / 2f)));
        return a < 0 ? a + 360 : a;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f, R = Math.min(cx, cy);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                hourHand = Math.hypot(e.getX() - cx, e.getY() - cy) < R * 0.5;
                prevAngle = angle(e.getX(), e.getY());
                acc = 0;
                return true;
            case MotionEvent.ACTION_MOVE: {
                double a = angle(e.getX(), e.getY());
                acc += Sleep.normDelta(prevAngle, a);
                prevAngle = a;
                double step = hourHand ? 30 : 6;
                int n = (int) (acc / step);
                if (n != 0) {
                    acc -= n * step;
                    if (hourHand) hour = ((hour + n) % 24 + 24) % 24;
                    else minute = ((minute + n) % 60 + 60) % 60;
                    invalidate();
                    if (listener != null) listener.onChange(hour, minute);
                }
                return true;
            }
            default:
                getParent().requestDisallowInterceptTouchEvent(false);
                return true;
        }
    }

    @Override protected void onMeasure(int w, int h) {
        int s = Math.min(View.MeasureSpec.getSize(w), ui.dp(170));
        setMeasuredDimension(s, s);
    }

    @Override protected void onDraw(Canvas cv) {
        float w = getWidth(), cx = w / 2f, cy = getHeight() / 2f, r = w / 2f - ui.dp(4);
        pt.reset(); pt.setAntiAlias(true);
        pt.setStyle(Paint.Style.FILL); pt.setColor(ui.surface); cv.drawCircle(cx, cy, r, pt);
        pt.setStyle(Paint.Style.STROKE); pt.setStrokeWidth(ui.dp(2)); pt.setColor(ui.line2); cv.drawCircle(cx, cy, r, pt);
        for (int i = 0; i < 12; i++) {
            double a = Math.toRadians(i * 30);
            float l = i % 3 == 0 ? ui.dp(9) : ui.dp(5);
            pt.setStrokeWidth(i % 3 == 0 ? ui.dp(2) : ui.dp(1));
            pt.setColor(ui.muted);
            cv.drawLine(cx + (float) Math.sin(a) * (r - l), cy - (float) Math.cos(a) * (r - l), cx + (float) Math.sin(a) * (r - ui.dp(2)), cy - (float) Math.cos(a) * (r - ui.dp(2)), pt);
        }
        pt.setStyle(Paint.Style.FILL); pt.setTextAlign(Paint.Align.CENTER); pt.setTextSize(ui.dp(13)); pt.setColor(ui.muted);
        String[] nb = {"12", "3", "6", "9"};
        for (int i = 0; i < 4; i++) {
            double a = Math.toRadians(i * 90);
            cv.drawText(nb[i], cx + (float) Math.sin(a) * (r - ui.dp(24)), cy - (float) Math.cos(a) * (r - ui.dp(24)) + ui.dp(5), pt);
        }
        hand(cv, cx, cy, ((hour % 12) * 30 + minute * 0.5) , r * 0.5f, ui.dp(6), accent);
        hand(cv, cx, cy, minute * 6, r * 0.8f, ui.dp(3), ui.fg);
        pt.setStyle(Paint.Style.FILL); pt.setColor(ui.fg); cv.drawCircle(cx, cy, ui.dp(4), pt);
    }

    private void hand(Canvas cv, float cx, float cy, double deg, float len, float width, int color) {
        double a = Math.toRadians(deg);
        pt.setStyle(Paint.Style.STROKE); pt.setStrokeCap(Paint.Cap.ROUND); pt.setStrokeWidth(width); pt.setColor(color);
        cv.drawLine(cx, cy, cx + (float) Math.sin(a) * len, cy - (float) Math.cos(a) * len, pt);
    }
}
