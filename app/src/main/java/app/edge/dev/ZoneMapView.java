package app.edge.dev;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

public class ZoneMapView extends View {

    interface OnZoneTapListener {
        void onZoneTap(String zone);
    }

    private final Paint boxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF lt = new RectF();
    private final RectF lb = new RectF();
    private final RectF rt = new RectF();
    private final RectF rb = new RectF();
    private final float density;
    private final Typeface typeface;

    private int accent = 0xFF8A8A8A;
    private String labelLt = "-";
    private String labelLb = "-";
    private String labelRt = "-";
    private String labelRb = "-";
    private String pressedZone;
    private OnZoneTapListener listener;

    public ZoneMapView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        typeface = getResources().getFont(R.font.led_dot_matrix);

        boxPaint.setColor(0xFF262626);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(sp(9));
        textPaint.setTypeface(typeface);
        textPaint.setColor(0xFF9A9A9A);
    }

    void setAccent(int color) {
        accent = color;
        invalidate();
    }

    void setLabel(String zone, String label) {
        if (Zones.LT.equals(zone)) {
            labelLt = label;
        } else if (Zones.LB.equals(zone)) {
            labelLb = label;
        } else if (Zones.RT.equals(zone)) {
            labelRt = label;
        } else if (Zones.RB.equals(zone)) {
            labelRb = label;
        }
        invalidate();
    }

    void setOnZoneTapListener(OnZoneTapListener listener) {
        this.listener = listener;
    }

    private void geometry() {
        float boxWidth = dp(18);
        float top = getHeight() * 0.10f;
        float topEnd = getHeight() * 0.45f;
        float bottomStart = getHeight() * 0.55f;
        float bottomEnd = getHeight() * 0.90f;

        lt.set(0, top, boxWidth, topEnd);
        lb.set(0, bottomStart, boxWidth, bottomEnd);
        rt.set(getWidth() - boxWidth, top, getWidth(), topEnd);
        rb.set(getWidth() - boxWidth, bottomStart, getWidth(), bottomEnd);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        geometry();

        drawBox(canvas, lt, labelLt);
        drawBox(canvas, lb, labelLb);
        drawBox(canvas, rt, labelRt);
        drawBox(canvas, rb, labelRb);
    }

    private void drawBox(Canvas canvas, RectF rect, String label) {
        canvas.drawRect(rect, boxPaint);

        if ("-".equals(label)) {
            Paint stripe = new Paint(Paint.ANTI_ALIAS_FLAG);
            stripe.setColor(0xFF3A3A3A);
            stripe.setStrokeWidth(dp(1.2f));
            canvas.save();
            canvas.clipRect(rect);
            float step = dp(7);
            for (float x = rect.left - rect.height(); x < rect.right + rect.height(); x += step) {
                canvas.drawLine(x, rect.bottom, x + rect.height(), rect.top, stripe);
            }
            canvas.restore();
            return;
        }

        textPaint.setColor(accent);
        Paint.FontMetrics metrics = textPaint.getFontMetrics();
        float textWidth = textPaint.measureText(label);
        float cx = rect.centerX();
        float cy = rect.centerY();

        canvas.save();
        canvas.rotate(-90, cx, cy);
        canvas.drawText(label, cx - textWidth / 2f,
                cy - (metrics.ascent + metrics.descent) / 2f, textPaint);
        canvas.restore();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();

        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            pressedZone = zoneAt(x, y);
            return pressedZone != null;
        }
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            String zone = zoneAt(x, y);
            if (pressedZone != null && pressedZone.equals(zone) && listener != null) {
                listener.onZoneTap(zone);
            }
            pressedZone = null;
            return true;
        }
        if (event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
            pressedZone = null;
            return true;
        }
        return pressedZone != null;
    }

    private String zoneAt(float x, float y) {
        if (lt.contains(x, y)) {
            return Zones.LT;
        }
        if (lb.contains(x, y)) {
            return Zones.LB;
        }
        if (rt.contains(x, y)) {
            return Zones.RT;
        }
        if (rb.contains(x, y)) {
            return Zones.RB;
        }
        return null;
    }

    RectF getZoneRect(String zone) {
        if (Zones.LT.equals(zone)) {
            return lt;
        }
        if (Zones.LB.equals(zone)) {
            return lb;
        }
        if (Zones.RT.equals(zone)) {
            return rt;
        }
        return rb;
    }

    private float dp(float value) {
        return value * density;
    }

    private float sp(float value) {
        return value * getResources().getDisplayMetrics().scaledDensity;
    }
}
