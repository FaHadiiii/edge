package app.edge.dev;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    static final String FILE = "edge";
    static final String KEY_EDGE = "edge";
    static final String KEY_WIDTH = "strip_width";
    static final String KEY_STEP = "step_dp";
    static final String KEY_HAPTIC = "haptic";
    static final String KEY_COLOR = "accent";
    static final String KEY_RED_MIGRATED = "red_design_v1";
    static final String KEY_WEATHER = "weather_icon";
    static final String KEY_RUNNING = "running";
    static final String KEY_PANEL_INTERVAL = "panel_interval";

    private Prefs() {
    }

    static String zoneSlideKey(String zone) {
        return "zone_slide_" + zone;
    }

    static String zoneTapKey(String zone) {
        return "zone_tap_" + zone;
    }

    static String panelSlotKey(int slot) {
        return "panel_slot_" + slot;
    }

    static SharedPreferences get(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
}
