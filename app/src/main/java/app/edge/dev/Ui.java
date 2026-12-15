package app.edge.dev;

import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

final class Ui {

    private Ui() {
    }

    static void applyFont(View root) {
        if (root == null) {
            return;
        }
        Typeface typeface = root.getContext().getResources().getFont(R.font.led_dot_matrix);
        applyFont(root, typeface);
    }

    private static void applyFont(View view, Typeface typeface) {
        if (view instanceof TextView) {
            ((TextView) view).setTypeface(typeface);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                applyFont(group.getChildAt(i), typeface);
            }
        }
    }
}
