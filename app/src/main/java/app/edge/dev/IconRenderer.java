package app.edge.dev;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

final class IconRenderer {

    static final int SIZE = 192;
    static final int TILE_COLOR = 0xFF151515;
    static final int GLYPH_COLOR = 0xFFFFFFFF;

    private IconRenderer() {
    }

    static Bitmap render(Context context, int glyphRes, boolean tile) {
        Bitmap bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        if (tile) {
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(TILE_COLOR);
            float inset = SIZE * 0.03f;
            RectF rect = new RectF(inset, inset, SIZE - inset, SIZE - inset);
            float radius = SIZE * 0.12f;
            canvas.drawRoundRect(rect, radius, radius, paint);
        }

        Drawable glyph = context.getResources().getDrawable(glyphRes, context.getTheme());
        if (glyph != null) {
            int size = Math.round(SIZE * 0.5f);
            int offset = (SIZE - size) / 2;
            glyph.setBounds(offset, offset, offset + size, offset + size);
            glyph.setTint(GLYPH_COLOR);
            glyph.draw(canvas);
        }
        return bitmap;
    }
}
