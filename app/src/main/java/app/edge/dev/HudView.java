package app.edge.dev;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

class HudView extends View {

    private final Paint background = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bar = new RectF();
    private final float density;

    private float fraction;
    private boolean right;
    private int accent = 0xFF35E0B0;
    private String caption = "VOL";

    HudView(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        background.setColor(0xE6141414);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(dp(1));
        border.setColor(0x26FFFFFF);
        label.setColor(0xFFECECEC);
        label.setTextSize(dp(13));
        label.setTextAlign(Paint.Align.CENTER);
        label.setFakeBoldText(true);
        label.setTypeface(context.getResources().getFont(R.font.led_dot_matrix));
        fill.setColor(accent);
    }

    void setData(boolean rightEdge, int accentColor, float volumeFraction, String captionText) {
        right = rightEdge;
        accent = accentColor;
        fraction = Math.max(0f, Math.min(1f, volumeFraction));
        caption = captionText;
        fill.setColor(accent);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float barWidth = dp(40);
        float barHeight = Math.min(dp(180), getHeight() * 0.5f);
        float margin = dp(12);
        float left = right ? getWidth() - margin - barWidth : margin;
        float top = (getHeight() - barHeight) / 2f;
        bar.set(left, top, left + barWidth, top + barHeight);

        canvas.drawRect(bar, background);

        float filled = barHeight * fraction;
        if (filled > 0f) {
            canvas.drawRect(bar.left, bar.bottom - filled, bar.right, bar.bottom, fill);
        }

        canvas.drawRect(bar, border);

        String text = caption + " " + Math.round(fraction * 100) + "%";
        canvas.drawText(text, bar.centerX(), bar.top - dp(12), label);
    }

    private float dp(float value) {
        return value * density;
    }
}
