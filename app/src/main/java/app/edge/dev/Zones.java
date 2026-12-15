package app.edge.dev;

import android.content.SharedPreferences;

final class Zones {

    static final String LT = "lt";
    static final String LB = "lb";
    static final String RT = "rt";
    static final String RB = "rb";

    static final String[] SLIDE_MODES = {"volume", "brightness", "none"};
    static final String[] SLIDE_NAMES = {"Volume", "Brightness", "None"};

    static final String[] TAP_MODES = {
            "panel", "autoscroll", "back", "home", "recents", "notifications", "close", "none"};
    static final String[] TAP_NAMES = {
            "Action panel", "Auto-scroll", "Back", "Home", "Recents", "Notifications",
            "Close panel", "None"};

    static final String[] PANEL_MODES = {
            "autoscroll", "scroll_up", "scroll_down", "speed_down", "speed_up",
            "back", "home", "recents", "notifications", "close", "none"};
    static final String[] PANEL_NAMES = {
            "Auto-scroll", "Scroll up", "Scroll down", "Speed -", "Speed +",
            "Back", "Home", "Recents", "Notifications", "Close panel", "None"};

    static final String[] DEFAULT_PANEL = {
            "autoscroll", "scroll_up", "scroll_down", "back",
            "home", "recents", "notifications", "close"};

    private Zones() {
    }

    static String defaultSlide(String zone) {
        if (RB.equals(zone)) {
            return "volume";
        }
        if (LB.equals(zone)) {
            return "brightness";
        }
        return "none";
    }

    static String defaultTap(String zone) {
        return RT.equals(zone) ? "panel" : "none";
    }

    static String slide(SharedPreferences prefs, String zone) {
        return prefs.getString(Prefs.zoneSlideKey(zone), defaultSlide(zone));
    }

    static String tap(SharedPreferences prefs, String zone) {
        return prefs.getString(Prefs.zoneTapKey(zone), defaultTap(zone));
    }

    static String panel(SharedPreferences prefs, int slot) {
        return prefs.getString(Prefs.panelSlotKey(slot), DEFAULT_PANEL[slot]);
    }

    static String zoneKey(boolean right, boolean top) {
        return (right ? "r" : "l") + (top ? "t" : "b");
    }

    static String slideName(String mode) {
        for (int i = 0; i < SLIDE_MODES.length; i++) {
            if (SLIDE_MODES[i].equals(mode)) {
                return SLIDE_NAMES[i];
            }
        }
        return SLIDE_NAMES[SLIDE_NAMES.length - 1];
    }

    static String tapName(String mode) {
        for (int i = 0; i < TAP_MODES.length; i++) {
            if (TAP_MODES[i].equals(mode)) {
                return TAP_NAMES[i];
            }
        }
        return TAP_NAMES[TAP_NAMES.length - 1];
    }

    static String panelName(String mode) {
        for (int i = 0; i < PANEL_MODES.length; i++) {
            if (PANEL_MODES[i].equals(mode)) {
                return PANEL_NAMES[i];
            }
        }
        return PANEL_NAMES[PANEL_NAMES.length - 1];
    }

    static int slideIndex(String mode) {
        for (int i = 0; i < SLIDE_MODES.length; i++) {
            if (SLIDE_MODES[i].equals(mode)) {
                return i;
            }
        }
        return SLIDE_MODES.length - 1;
    }

    static int tapIndex(String mode) {
        for (int i = 0; i < TAP_MODES.length; i++) {
            if (TAP_MODES[i].equals(mode)) {
                return i;
            }
        }
        return TAP_MODES.length - 1;
    }

    static int panelIndex(String mode) {
        for (int i = 0; i < PANEL_MODES.length; i++) {
            if (PANEL_MODES[i].equals(mode)) {
                return i;
            }
        }
        return PANEL_MODES.length - 1;
    }
}
