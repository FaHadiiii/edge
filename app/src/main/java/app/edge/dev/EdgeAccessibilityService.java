package app.edge.dev;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.util.DisplayMetrics;
import android.view.accessibility.AccessibilityEvent;

public class EdgeAccessibilityService extends AccessibilityService {

    private static EdgeAccessibilityService instance;

    public static EdgeAccessibilityService getInstance() {
        return instance;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public void onDestroy() {
        instance = null;
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }

    public boolean swipe(boolean down) {
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        float x = metrics.widthPixels / 2f;
        float from = metrics.heightPixels * (down ? 0.72f : 0.28f);
        float to = metrics.heightPixels * (down ? 0.28f : 0.72f);

        Path path = new Path();
        path.moveTo(x, from);
        path.lineTo(x, to);

        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(path, 0, 280);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(stroke)
                .build();
        return dispatchGesture(gesture, null, null);
    }

    public boolean global(int action) {
        return performGlobalAction(action);
    }
}
