package app.edge.dev;

import android.accessibilityservice.AccessibilityService;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class EdgeService extends Service {

    static final String ACTION_START = "app.edge.dev.action.START";
    static final String ACTION_STOP = "app.edge.dev.action.STOP";
    static final String ACTION_RELOAD = "app.edge.dev.action.RELOAD";

    private static final String CHANNEL_ID = "edge";
    private static final int NOTIFICATION_ID = 11;
    private static final int BRIGHTNESS_MAX = 255;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<View> strips = new ArrayList<>();

    private WindowManager windowManager;
    private AudioManager audioManager;
    private Vibrator vibrator;
    private SharedPreferences prefs;

    private HudView hud;
    private boolean hudAttached;

    private View panel;
    private boolean panelAttached;
    private boolean panelRight;

    private boolean autoScrolling;
    private long autoScrollInterval = 1200;

    private float stepPx = 1f;
    private boolean haptic = true;
    private int accent = 0xFFD71920;

    private final Runnable hideHud = new Runnable() {
        @Override
        public void run() {
            if (hud == null) {
                return;
            }
            hud.animate().alpha(0f).setDuration(200).withEndAction(new Runnable() {
                @Override
                public void run() {
                    detachHud();
                }
            }).start();
        }
    };

    private final Runnable autoScrollTick = new Runnable() {
        @Override
        public void run() {
            if (!autoScrolling) {
                return;
            }
            EdgeAccessibilityService service = accessibility();
            if (service == null) {
                stopAutoScroll();
                toast(getString(R.string.accessibility_needed));
                return;
            }
            service.swipe(true);
            handler.postDelayed(this, autoScrollInterval);
        }
    };

    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (Intent.ACTION_SCREEN_OFF.equals(action)) {
                stopAutoScroll();
                detachAll();
            } else if (Intent.ACTION_SCREEN_ON.equals(action)
                    || Intent.ACTION_CONFIGURATION_CHANGED.equals(action)) {
                hidePanel();
                detachAll();
                attachOverlays();
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        audioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
        vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        prefs = Prefs.get(this);
        createChannel();

        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_CONFIGURATION_CHANGED);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(screenReceiver, filter);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (ACTION_STOP.equals(action)) {
            stopSelf();
            return START_NOT_STICKY;
        }

        startForeground(NOTIFICATION_ID, buildNotification());
        prefs.edit().putBoolean(Prefs.KEY_RUNNING, true).apply();

        detachAll();
        attachOverlays();
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        stopAutoScroll();
        hidePanel();
        try {
            unregisterReceiver(screenReceiver);
        } catch (Exception ignored) {
        }
        detachAll();
        prefs.edit().putBoolean(Prefs.KEY_RUNNING, false).apply();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createChannel() {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW);
        channel.setShowBadge(false);
        manager.createNotificationChannel(channel);
    }

    private Notification buildNotification() {
        PendingIntent content = PendingIntent.getActivity(this, 1,
                new Intent(this, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop = PendingIntent.getService(this, 2,
                new Intent(this, EdgeService.class).setAction(ACTION_STOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        return new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notif_dots)
                .setContentTitle(getString(R.string.notif_title))
                .setContentText(getString(R.string.notif_text))
                .setContentIntent(content)
                .setOngoing(true)
                .setShowWhen(false)
                .addAction(R.drawable.ic_notif_dots, getString(R.string.notif_stop), stop)
                .build();
    }

    private void attachOverlays() {
        if (!Settings.canDrawOverlays(this)) {
            return;
        }
        stepPx = Math.max(dp(12), dp(prefs.getInt(Prefs.KEY_STEP, 32)));
        haptic = prefs.getBoolean(Prefs.KEY_HAPTIC, true);
        accent = prefs.getInt(Prefs.KEY_COLOR, 0xFFD71920);
        autoScrollInterval = Math.max(600, Math.min(10000,
                prefs.getLong(Prefs.KEY_PANEL_INTERVAL, 1200)));
        int widthPx = Math.max(dp(4), dp(prefs.getInt(Prefs.KEY_WIDTH, 14)));

        addStrip(true, widthPx);
        addStrip(false, widthPx);
    }

    private void addStrip(boolean right, int widthPx) {
        View strip = new View(this);
        strip.setOnTouchListener(new StripTouch(right));

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                widthPx,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | (right ? Gravity.RIGHT : Gravity.LEFT);

        try {
            windowManager.addView(strip, params);
            strips.add(strip);
        } catch (Exception ignored) {
        }
    }

    private void detachAll() {
        handler.removeCallbacks(hideHud);
        detachHud();
        hidePanel();
        for (View strip : strips) {
            try {
                windowManager.removeView(strip);
            } catch (Exception ignored) {
            }
        }
        strips.clear();
    }

    private void detachHud() {
        if (hud != null) {
            hud.animate().cancel();
            if (hudAttached) {
                try {
                    windowManager.removeView(hud);
                } catch (Exception ignored) {
                }
            }
            hudAttached = false;
            hud.setAlpha(0f);
        }
    }

    private void showHud(boolean right, float fraction, String caption) {
        handler.removeCallbacks(hideHud);
        if (hud == null) {
            hud = new HudView(this);
        }

        if (!hudAttached) {
            WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            params.gravity = Gravity.TOP | Gravity.LEFT;
            hud.setAlpha(0f);
            try {
                windowManager.addView(hud, params);
                hudAttached = true;
            } catch (Exception ignored) {
                return;
            }
        }

        hud.setData(right, accent, fraction, caption);
        hud.animate().cancel();
        hud.animate().alpha(1f).setDuration(120).start();
        handler.postDelayed(hideHud, 1100);
    }

    private void adjustVolume(int direction, boolean right) {
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0);
        tick();
        showHud(right, volumeFraction(), "VOL");
    }

    private void adjustBrightness(int direction, boolean right) {
        if (!Settings.System.canWrite(this)) {
            toast(getString(R.string.brightness_needed));
            return;
        }
        int current = Settings.System.getInt(
                getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128);
        int step = Math.max(1, Math.round(BRIGHTNESS_MAX / 15f));
        int next = Math.max(1, Math.min(BRIGHTNESS_MAX, current + direction * step));
        try {
            Settings.System.putInt(getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
            Settings.System.putInt(getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, next);
        } catch (Exception ignored) {
            return;
        }
        tick();
        showHud(right, next / (float) BRIGHTNESS_MAX, "BRI");
    }

    private float volumeFraction() {
        int max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        int current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
        if (max <= 0) {
            return 0f;
        }
        return Math.max(0f, Math.min(1f, current / (float) max));
    }

    private float brightnessFraction() {
        try {
            int current = Settings.System.getInt(
                    getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128);
            return Math.max(0f, Math.min(1f, current / (float) BRIGHTNESS_MAX));
        } catch (Exception e) {
            return 0f;
        }
    }

    private void tick() {
        if (haptic && vibrator != null && vibrator.hasVibrator()) {
            try {
                vibrator.vibrate(VibrationEffect.createOneShot(12, 120));
            } catch (Exception ignored) {
            }
        }
    }

    private EdgeAccessibilityService accessibility() {
        return EdgeAccessibilityService.getInstance();
    }

    private void performTap(String zone, boolean right) {
        switch (Zones.tap(prefs, zone)) {
            case "panel":
                showPanel(right);
                break;
            case "autoscroll":
                toggleAutoScroll();
                break;
            case "back":
                global(AccessibilityService.GLOBAL_ACTION_BACK);
                break;
            case "home":
                global(AccessibilityService.GLOBAL_ACTION_HOME);
                break;
            case "recents":
                global(AccessibilityService.GLOBAL_ACTION_RECENTS);
                break;
            case "notifications":
                global(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS);
                break;
            case "close":
                hidePanel();
                break;
            default:
                break;
        }
    }

    private void global(int action) {
        EdgeAccessibilityService service = accessibility();
        if (service == null) {
            toast(getString(R.string.accessibility_needed));
            return;
        }
        service.global(action);
    }

    private void scrollScreen(boolean down) {
        EdgeAccessibilityService service = accessibility();
        if (service == null) {
            toast(getString(R.string.accessibility_needed));
            return;
        }
        service.swipe(down);
    }

    private void toggleAutoScroll() {
        if (autoScrolling) {
            stopAutoScroll();
            toast(getString(R.string.auto_scroll_off));
            refreshPanel();
            return;
        }
        if (accessibility() == null) {
            toast(getString(R.string.accessibility_needed));
            return;
        }
        autoScrolling = true;
        autoScrollInterval = Math.max(600, Math.min(10000,
                prefs.getLong(Prefs.KEY_PANEL_INTERVAL, 1200)));
        handler.removeCallbacks(autoScrollTick);
        handler.post(autoScrollTick);
        toast(getString(R.string.auto_scroll_on));
        refreshPanel();
    }

    private void stopAutoScroll() {
        autoScrolling = false;
        handler.removeCallbacks(autoScrollTick);
    }

    private void changeSpeed(int delta) {
        autoScrollInterval = Math.max(600, Math.min(10000, autoScrollInterval + delta));
        prefs.edit().putLong(Prefs.KEY_PANEL_INTERVAL, autoScrollInterval).apply();
        toast("Speed: " + autoScrollInterval + " ms");
    }

    private void showPanel(boolean right) {
        if (panelAttached) {
            hidePanel();
            return;
        }
        panelRight = right;

        List<String> actions = new ArrayList<>();
        for (int slot = 0; slot < 8; slot++) {
            String action = Zones.panel(prefs, slot);
            if (!"none".equals(action)) {
                actions.add(action);
            }
        }
        if (actions.isEmpty()) {
            toast(getString(R.string.panel_empty));
            return;
        }

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);

        GradientDrawable background = new GradientDrawable();
        background.setColor(getColor(R.color.card));
        background.setStroke(Math.max(1, Math.round(getResources().getDisplayMetrics().density)),
                getColor(R.color.border));
        container.setBackground(background);
        int pad = dp(6);
        container.setPadding(pad, pad, pad, pad);

        int buttonSize = dp(36);
        for (int index = 0; index < actions.size(); index++) {
            final String action = actions.get(index);

            ImageView button = new ImageView(this);
            button.setImageResource(panelIcon(action));
            button.setColorFilter(accent);
            button.setContentDescription(Zones.panelName(action));
            button.setBackground(panelButtonBackground());
            button.setPadding(dp(7), dp(7), dp(7), dp(7));

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(buttonSize, buttonSize);
            int margin = dp(3);
            params.setMargins(margin, margin, margin, margin);
            container.addView(button, params);
            button.setOnClickListener(v -> performPanelAction(action));
        }

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                dp(36 + 6 + 12),
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | (right ? Gravity.RIGHT : Gravity.LEFT);
        params.x = dp(6);
        params.y = dp(150);

        try {
            windowManager.addView(container, params);
            panel = container;
            panelAttached = true;
        } catch (Exception ignored) {
        }
    }

    private GradientDrawable panelButtonBackground() {
        GradientDrawable background = new GradientDrawable();
        background.setColor(getColor(R.color.bg));
        background.setStroke(Math.max(1, Math.round(getResources().getDisplayMetrics().density)),
                getColor(R.color.border));
        return background;
    }

    private void hidePanel() {
        if (panel != null) {
            try {
                windowManager.removeView(panel);
            } catch (Exception ignored) {
            }
        }
        panel = null;
        panelAttached = false;
    }

    private void refreshPanel() {
        if (!panelAttached) {
            return;
        }
        boolean right = panelRight;
        hidePanel();
        showPanel(right);
    }

    private int panelIcon(String action) {
        switch (action) {
            case "autoscroll":
                return autoScrolling ? R.drawable.ic_action_stop : R.drawable.ic_action_play;
            case "scroll_up":
                return R.drawable.ic_action_up;
            case "scroll_down":
                return R.drawable.ic_action_down;
            case "speed_up":
                return R.drawable.ic_action_plus;
            case "speed_down":
                return R.drawable.ic_action_minus;
            case "back":
                return R.drawable.ic_action_back;
            case "home":
                return R.drawable.ic_action_home;
            case "recents":
                return R.drawable.ic_action_recents;
            case "notifications":
                return R.drawable.ic_action_notifications;
            case "close":
                return R.drawable.ic_action_close;
            default:
                return R.drawable.ic_action_play;
        }
    }

    private void performPanelAction(String action) {
        switch (action) {
            case "autoscroll":
                toggleAutoScroll();
                break;
            case "scroll_up":
                scrollScreen(false);
                break;
            case "scroll_down":
                scrollScreen(true);
                break;
            case "speed_down":
                changeSpeed(500);
                break;
            case "speed_up":
                changeSpeed(-500);
                break;
            case "back":
                global(AccessibilityService.GLOBAL_ACTION_BACK);
                break;
            case "home":
                global(AccessibilityService.GLOBAL_ACTION_HOME);
                break;
            case "recents":
                global(AccessibilityService.GLOBAL_ACTION_RECENTS);
                break;
            case "notifications":
                global(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS);
                break;
            case "close":
                hidePanel();
                break;
            default:
                break;
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private int dp(float value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }

    private final class StripTouch implements View.OnTouchListener {

        private final boolean right;
        private float downX;
        private float downY;
        private float lastY;
        private float accumulated;
        private boolean engaged;
        private boolean cancelled;
        private String slideMode = "none";

        private long lastTapTime;
        private float lastTapY;
        private String lastTapZone = "";

        StripTouch(boolean right) {
            this.right = right;
        }

        @Override
        public boolean onTouch(View view, MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: {
                    float y = event.getY();
                    boolean top = y < view.getHeight() / 2f;
                    String zone = Zones.zoneKey(right, top);

                    long now = SystemClock.uptimeMillis();
                    boolean doubleTap = now - lastTapTime < 350
                            && zone.equals(lastTapZone)
                            && Math.abs(y - lastTapY) < dp(40);
                    if (doubleTap) {
                        lastTapTime = 0;
                        performTap(zone, right);
                        return true;
                    }

                    lastTapTime = now;
                    lastTapY = y;
                    lastTapZone = zone;

                    downX = event.getX();
                    downY = y;
                    lastY = y;
                    accumulated = 0f;
                    engaged = false;
                    cancelled = false;
                    slideMode = Zones.slide(prefs, zone);
                    return true;
                }
                case MotionEvent.ACTION_MOVE: {
                    float x = event.getX();
                    float y = event.getY();
                    if (!engaged) {
                        if (cancelled) {
                            return true;
                        }
                        float totalX = Math.abs(x - downX);
                        float totalY = Math.abs(y - downY);
                        if (totalY < dp(12)) {
                            return true;
                        }
                        if (totalX > totalY) {
                            cancelled = true;
                            return true;
                        }
                        engaged = true;
                        lastTapTime = 0;
                        lastY = y;
                        accumulated = 0f;
                        if ("volume".equals(slideMode)) {
                            showHud(right, volumeFraction(), "VOL");
                        } else if ("brightness".equals(slideMode)) {
                            showHud(right, brightnessFraction(), "BRI");
                        }
                        return true;
                    }
                    if ("none".equals(slideMode)) {
                        return true;
                    }
                    float delta = lastY - y;
                    lastY = y;
                    if (accumulated != 0f && Math.signum(delta) != Math.signum(accumulated)) {
                        accumulated = 0f;
                    }
                    accumulated += delta;
                    while (accumulated >= stepPx) {
                        accumulated -= stepPx;
                        if ("volume".equals(slideMode)) {
                            adjustVolume(AudioManager.ADJUST_RAISE, right);
                        } else {
                            adjustBrightness(1, right);
                        }
                    }
                    while (accumulated <= -stepPx) {
                        accumulated += stepPx;
                        if ("volume".equals(slideMode)) {
                            adjustVolume(AudioManager.ADJUST_LOWER, right);
                        } else {
                            adjustBrightness(-1, right);
                        }
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    return true;
                default:
                    return true;
            }
        }
    }
}
