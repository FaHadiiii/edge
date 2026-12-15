package app.edge.dev;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupWindow;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {

    private static final int[] ACCENTS = {
            0xFFD71920, 0xFF4DA3FF, 0xFFB58CFF, 0xFFFFB454, 0xFF8A8A8A};
    private static final int[] GLYPHS = {
            R.drawable.ic_glyph_phone,
            R.drawable.ic_glyph_message,
            R.drawable.ic_glyph_camera,
            R.drawable.ic_glyph_settings,
            R.drawable.ic_glyph_browser,
            R.drawable.ic_glyph_play,
            R.drawable.ic_glyph_mail,
            R.drawable.ic_glyph_photo,
            R.drawable.ic_glyph_music,
            R.drawable.ic_glyph_map,
            R.drawable.ic_glyph_calendar,
            R.drawable.ic_glyph_clock,
            R.drawable.ic_glyph_folder
    };
    private static final int STEP_MIN = 16;
    private static final int STEP_MAX = 80;
    private static final int WIDTH_MIN = 4;
    private static final int WIDTH_MAX = 40;
    private static final int SPEED_MIN = 600;
    private static final int SPEED_MAX = 10000;
    private static final int SPEED_STEP = 200;

    private SharedPreferences prefs;
    private TextView statusText;
    private TextView stepValue;
    private TextView widthValue;
    private View permissionButton;

    private View tabAccessibility;
    private View tabIcons;
    private View tabWidget;
    private ImageView tabIconAccessibility;
    private ImageView tabIconIcons;
    private ImageView tabIconWidget;
    private TextView tabLabelAccessibility;
    private TextView tabLabelIcons;
    private TextView tabLabelWidget;
    private int currentTab;

    private View weatherAuto;
    private View weatherSunny;
    private View weatherNight;
    private View weatherThunder;
    private ImageView weatherAutoSun;
    private ImageView weatherAutoMoon;
    private ImageView weatherSunnyIcon;
    private ImageView weatherNightIcon;
    private ImageView weatherThunderIcon;
    private TextView weatherAutoLabel;
    private TextView weatherSunnyLabel;
    private TextView weatherNightLabel;
    private TextView weatherThunderLabel;

    private ZoneMapView zoneMap;
    private View mapPage;
    private View settingsPage;
    private TextView btnPower;
    private TextView btnSettings;
    private Button btnSettingsDone;
    private TextView accessibilityStatus;
    private TextView brightnessStatus;
    private Button btnAccessibility;
    private Button btnBrightness;
    private View[] accentSwatches;

    private final List<ResolveInfo> apps = new ArrayList<>();
    private final AppAdapter appAdapter = new AppAdapter();
    private String[] glyphNames;
    private TextView iconsHint;
    private boolean tile = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        Ui.applyFont(findViewById(android.R.id.content));
        prefs = Prefs.get(this);

        if (!prefs.getBoolean(Prefs.KEY_RED_MIGRATED, false)) {
            prefs.edit()
                    .putInt(Prefs.KEY_COLOR, 0xFFD71920)
                    .putBoolean(Prefs.KEY_RED_MIGRATED, true)
                    .apply();
        }
        if (prefs.getInt(Prefs.KEY_COLOR, ACCENTS[0]) == 0xFF8A8F98) {
            prefs.edit().putInt(Prefs.KEY_COLOR, 0xFF8A8A8A).apply();
        }
        refreshPinnedIcons();

        statusText = findViewById(R.id.statusText);
        permissionButton = findViewById(R.id.btnPermission);
        stepValue = findViewById(R.id.stepValue);
        widthValue = findViewById(R.id.widthValue);

        permissionButton.setOnClickListener(v -> requestOverlayPermission());
        findViewById(R.id.btnWidget).setOnClickListener(v -> requestClockWidget());

        setupTabs();
        setupStep();
        setupWidth();
        setupScrollSpeed();
        setupHaptic();
        setupWeatherOptions();
        setupIconsTab();
        setupMap();
        setupPermissions();
        setupAccentColors();
        applyAccent(accent());
        requestNotificationPermission();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
        updatePermissionStatuses();
    }

    private void setupTabs() {
        tabAccessibility = findViewById(R.id.tabAccessibility);
        tabIcons = findViewById(R.id.tabIcons);
        tabWidget = findViewById(R.id.tabWidget);

        View navAccessibility = findViewById(R.id.navAccessibility);
        View navIcons = findViewById(R.id.navIcons);
        View navWidget = findViewById(R.id.navWidget);
        navAccessibility.setOnClickListener(v -> showTab(0));
        navIcons.setOnClickListener(v -> showTab(1));
        navWidget.setOnClickListener(v -> showTab(2));

        tabIconAccessibility = findViewById(R.id.tabIconAccessibility);
        tabIconIcons = findViewById(R.id.tabIconIcons);
        tabIconWidget = findViewById(R.id.tabIconWidget);
        tabLabelAccessibility = findViewById(R.id.tabLabelAccessibility);
        tabLabelIcons = findViewById(R.id.tabLabelIcons);
        tabLabelWidget = findViewById(R.id.tabLabelWidget);

        showTab(0);
    }

    private void showTab(int tab) {
        currentTab = tab;
        tabAccessibility.setVisibility(tab == 0 ? View.VISIBLE : View.GONE);
        tabIcons.setVisibility(tab == 1 ? View.VISIBLE : View.GONE);
        tabWidget.setVisibility(tab == 2 ? View.VISIBLE : View.GONE);
        applyTabColors(accent());
    }

    private void applyTabColors(int accent) {
        int dim = getColor(R.color.text_dim);
        styleTab(tabIconAccessibility, tabLabelAccessibility, currentTab == 0, accent, dim);
        styleTab(tabIconIcons, tabLabelIcons, currentTab == 1, accent, dim);
        styleTab(tabIconWidget, tabLabelWidget, currentTab == 2, accent, dim);
    }

    private void styleTab(ImageView icon, TextView label, boolean selected, int accent, int dim) {
        int color = selected ? accent : dim;
        icon.setColorFilter(color);
        label.setTextColor(color);
    }

    private int accent() {
        return prefs.getInt(Prefs.KEY_COLOR, ACCENTS[0]);
    }

    private void applyAccent(int accent) {
        int textColor = contrastText(accent);
        tintPrimary(findViewById(R.id.btnPermission), accent, textColor);
        tintPrimary(findViewById(R.id.btnWidget), accent, textColor);
        tintCompound(findViewById(R.id.hapticCheck), accent);
        tintCompound(findViewById(R.id.tileDark), accent);
        tintCompound(findViewById(R.id.tileBare), accent);
        tintSeekBar(findViewById(R.id.stepSeek), accent);
        tintSeekBar(findViewById(R.id.widthSeek), accent);
        tintSeekBar(findViewById(R.id.scrollSpeedSeek), accent);
        if (btnPower != null) {
            btnPower.setTextColor(accent);
        }
        if (btnSettings != null) {
            btnSettings.setTextColor(getColor(R.color.text_secondary));
        }
        if (zoneMap != null) {
            zoneMap.setAccent(accent);
        }
        applyTabColors(accent);
        updateWeatherSelection();
        updateAccentSwatches();
        updateZoneMap();
    }

    private void tintPrimary(Button button, int accent, int textColor) {
        GradientDrawable normal = new GradientDrawable();
        normal.setColor(accent);
        GradientDrawable pressed = new GradientDrawable();
        pressed.setColor(darken(accent, 0.78f));
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[]{android.R.attr.state_pressed}, pressed);
        background.addState(new int[]{}, normal);
        button.setBackground(background);
        button.setTextColor(textColor);
    }

    private void tintCompound(CompoundButton button, int accent) {
        button.setButtonTintList(ColorStateList.valueOf(accent));
    }

    private void tintSeekBar(SeekBar seekBar, int accent) {
        ColorStateList tint = ColorStateList.valueOf(accent);
        seekBar.setProgressTintList(tint);
        seekBar.setThumbTintList(tint);
    }

    private static int contrastText(int color) {
        double luminance = 0.299 * Color.red(color)
                + 0.587 * Color.green(color)
                + 0.114 * Color.blue(color);
        return luminance > 140 ? 0xFF0F1115 : 0xFFFFFFFF;
    }

    private static int darken(int color, float factor) {
        return Color.rgb(
                (int) (Color.red(color) * factor),
                (int) (Color.green(color) * factor),
                (int) (Color.blue(color) * factor));
    }

    private void setupStep() {
        SeekBar seek = findViewById(R.id.stepSeek);
        seek.setMax(STEP_MAX - STEP_MIN);
        int step = clamp(prefs.getInt(Prefs.KEY_STEP, 32), STEP_MIN, STEP_MAX);
        seek.setProgress(step - STEP_MIN);
        stepValue.setText(step + " dp per step");
        seek.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int value = STEP_MIN + progress;
                stepValue.setText(value + " dp per step");
                if (fromUser) {
                    prefs.edit().putInt(Prefs.KEY_STEP, value).apply();
                }
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                reloadIfRunning();
            }
        });
    }

    private void setupWidth() {
        SeekBar seek = findViewById(R.id.widthSeek);
        seek.setMax(WIDTH_MAX - WIDTH_MIN);
        int width = clamp(prefs.getInt(Prefs.KEY_WIDTH, 14), WIDTH_MIN, WIDTH_MAX);
        seek.setProgress(width - WIDTH_MIN);
        widthValue.setText(width + " dp wide");
        seek.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int value = WIDTH_MIN + progress;
                widthValue.setText(value + " dp wide");
                if (fromUser) {
                    prefs.edit().putInt(Prefs.KEY_WIDTH, value).apply();
                }
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                reloadIfRunning();
            }
        });
    }

    private void setupScrollSpeed() {
        SeekBar seek = findViewById(R.id.scrollSpeedSeek);
        TextView value = findViewById(R.id.scrollSpeedValue);
        int steps = (SPEED_MAX - SPEED_MIN) / SPEED_STEP;
        seek.setMax(steps);

        int interval = clampSpeed((int) prefs.getLong(Prefs.KEY_PANEL_INTERVAL, 1200));
        prefs.edit().putLong(Prefs.KEY_PANEL_INTERVAL, interval).apply();
        seek.setProgress((interval - SPEED_MIN) / SPEED_STEP);
        value.setText(getString(R.string.auto_scroll_interval_format, interval));

        seek.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int ms = SPEED_MIN + progress * SPEED_STEP;
                value.setText(getString(R.string.auto_scroll_interval_format, ms));
                if (fromUser) {
                    prefs.edit().putLong(Prefs.KEY_PANEL_INTERVAL, ms).apply();
                }
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                reloadIfRunning();
            }
        });
    }

    private int clampSpeed(int interval) {
        int stepped = Math.round((interval - SPEED_MIN) / (float) SPEED_STEP);
        int snapped = SPEED_MIN + stepped * SPEED_STEP;
        return Math.max(SPEED_MIN, Math.min(SPEED_MAX, snapped));
    }

    private void setupHaptic() {
        CheckBox check = findViewById(R.id.hapticCheck);
        check.setChecked(prefs.getBoolean(Prefs.KEY_HAPTIC, true));
        check.setOnCheckedChangeListener((button, checked) -> {
            prefs.edit().putBoolean(Prefs.KEY_HAPTIC, checked).apply();
            reloadIfRunning();
        });
    }

    private void setupAccentColors() {
        int[] ids = {R.id.accentRed, R.id.accentSky, R.id.accentLilac, R.id.accentAmber, R.id.accentGrey};
        String[] names = getResources().getStringArray(R.array.accent_names);
        accentSwatches = new View[ids.length];
        for (int i = 0; i < ids.length; i++) {
            View swatch = findViewById(ids[i]);
            accentSwatches[i] = swatch;
            swatch.setContentDescription(names[i]);
            final int color = ACCENTS[i];
            swatch.setOnClickListener(v -> {
                if (accent() == color) {
                    return;
                }
                prefs.edit().putInt(Prefs.KEY_COLOR, color).apply();
                applyAccent(color);
                reloadIfRunning();
            });
        }
        updateAccentSwatches();
    }

    private void updateAccentSwatches() {
        if (accentSwatches == null) {
            return;
        }
        int current = accent();
        for (int i = 0; i < accentSwatches.length; i++) {
            boolean selected = ACCENTS[i] == current;
            GradientDrawable background = new GradientDrawable();
            background.setColor(ACCENTS[i]);
            background.setStroke(selected ? dp(2) : dp(1),
                    selected ? 0xFFFFFFFF : getColor(R.color.border));
            accentSwatches[i].setBackground(background);
        }
    }

    private int dp(float value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }

    private void setupWeatherOptions() {
        weatherAuto = findViewById(R.id.weatherAuto);
        weatherSunny = findViewById(R.id.weatherSunny);
        weatherNight = findViewById(R.id.weatherNight);
        weatherThunder = findViewById(R.id.weatherThunder);
        weatherAutoSun = findViewById(R.id.weatherAutoSun);
        weatherAutoMoon = findViewById(R.id.weatherAutoMoon);
        weatherSunnyIcon = findViewById(R.id.weatherSunnyIcon);
        weatherNightIcon = findViewById(R.id.weatherNightIcon);
        weatherThunderIcon = findViewById(R.id.weatherThunderIcon);
        weatherAutoLabel = findViewById(R.id.weatherAutoLabel);
        weatherSunnyLabel = findViewById(R.id.weatherSunnyLabel);
        weatherNightLabel = findViewById(R.id.weatherNightLabel);
        weatherThunderLabel = findViewById(R.id.weatherThunderLabel);

        weatherAuto.setOnClickListener(v -> selectWeather("auto"));
        weatherSunny.setOnClickListener(v -> selectWeather("sunny"));
        weatherNight.setOnClickListener(v -> selectWeather("night"));
        weatherThunder.setOnClickListener(v -> selectWeather("thunder"));

        updateWeatherSelection();
    }

    private void selectWeather(String mode) {
        if (mode.equals(prefs.getString(Prefs.KEY_WEATHER, "auto"))) {
            return;
        }
        prefs.edit().putString(Prefs.KEY_WEATHER, mode).apply();
        ClockWidget.refresh(this);
        updateWeatherSelection();
    }

    private void updateWeatherSelection() {
        String mode = prefs.getString(Prefs.KEY_WEATHER, "auto");
        int accent = accent();
        int secondary = getColor(R.color.text_secondary);
        int border = getColor(R.color.border);
        int card = getColor(R.color.card);
        int stroke = Math.max(1, Math.round(getResources().getDisplayMetrics().density));

        styleWeatherTile(weatherAuto, weatherAutoLabel,
                new ImageView[]{weatherAutoSun, weatherAutoMoon},
                "auto".equals(mode), accent, secondary, border, card, stroke);
        styleWeatherTile(weatherSunny, weatherSunnyLabel,
                new ImageView[]{weatherSunnyIcon},
                "sunny".equals(mode), accent, secondary, border, card, stroke);
        styleWeatherTile(weatherNight, weatherNightLabel,
                new ImageView[]{weatherNightIcon},
                "night".equals(mode), accent, secondary, border, card, stroke);
        styleWeatherTile(weatherThunder, weatherThunderLabel,
                new ImageView[]{weatherThunderIcon},
                "thunder".equals(mode), accent, secondary, border, card, stroke);
    }

    private void styleWeatherTile(View tile, TextView label, ImageView[] icons,
                                  boolean selected, int accent, int secondary,
                                  int border, int card, int stroke) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(card);
        background.setStroke(stroke, selected ? accent : border);
        tile.setBackground(background);

        int color = selected ? accent : secondary;
        label.setTextColor(color);
        for (ImageView icon : icons) {
            icon.setColorFilter(color);
        }
    }

    private void setupIconsTab() {
        glyphNames = getResources().getStringArray(R.array.glyph_names);
        iconsHint = findViewById(R.id.iconsHint);
        iconsHint.setText(R.string.icons_loading);

        RadioGroup tileGroup = findViewById(R.id.tileGroup);
        tileGroup.setOnCheckedChangeListener((group, checkedId) -> {
            tile = checkedId == R.id.tileDark;
            appAdapter.notifyDataSetChanged();
        });

        ListView list = findViewById(R.id.appList);
        list.setAdapter(appAdapter);
        list.setOnItemClickListener((parent, view, position, id) ->
                showGlyphDialog(apps.get(position)));

        loadApps();
    }

    private void loadApps() {
        new Thread(() -> {
            PackageManager packageManager = getPackageManager();
            Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> resolved = packageManager.queryIntentActivities(intent, 0);

            Map<String, ResolveInfo> unique = new LinkedHashMap<>();
            for (ResolveInfo info : resolved) {
                String packageName = info.activityInfo.packageName;
                if (packageName.equals(getPackageName())) {
                    continue;
                }
                if (!unique.containsKey(packageName)) {
                    unique.put(packageName, info);
                }
            }

            List<ResolveInfo> result = new ArrayList<>(unique.values());
            Collections.sort(result, (a, b) -> a.loadLabel(packageManager).toString()
                    .compareToIgnoreCase(b.loadLabel(packageManager).toString()));

            runOnUiThread(() -> {
                apps.clear();
                apps.addAll(result);
                appAdapter.notifyDataSetChanged();
                iconsHint.setText(R.string.icons_hint);
            });
        }).start();
    }

    private void showGlyphDialog(ResolveInfo app) {
        View content = getLayoutInflater().inflate(R.layout.dialog_glyph, null);
        ImageView preview = content.findViewById(R.id.glyphPreview);
        TextView name = content.findViewById(R.id.glyphName);
        GridView grid = content.findViewById(R.id.glyphGrid);

        final int[] selected = {0};
        GlyphAdapter glyphAdapter = new GlyphAdapter(selected);
        grid.setAdapter(glyphAdapter);
        updatePreview(preview, name, 0);

        grid.setOnItemClickListener((parent, view, position, id) -> {
            selected[0] = position;
            glyphAdapter.notifyDataSetChanged();
            updatePreview(preview, name, position);
        });

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(app.loadLabel(getPackageManager()))
                .setView(content)
                .setPositiveButton(R.string.icons_add, (d, which) -> pin(app, selected[0]))
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        dialog.show();
        Ui.applyFont(dialog.getWindow().getDecorView());
        int accent = accent();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(accent);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(accent);
    }

    private void updatePreview(ImageView preview, TextView name, int index) {
        preview.setImageBitmap(IconRenderer.render(this, GLYPHS[index], tile));
        name.setText(glyphNames[index]);
    }

    private void pin(ResolveInfo app, int glyphIndex) {
        PackageManager packageManager = getPackageManager();
        ShortcutManager shortcutManager = getSystemService(ShortcutManager.class);
        if (shortcutManager == null || !shortcutManager.isRequestPinShortcutSupported()) {
            Toast.makeText(this, R.string.icons_unsupported, Toast.LENGTH_SHORT).show();
            return;
        }

        String packageName = app.activityInfo.packageName;
        String label = app.loadLabel(packageManager).toString();
        Bitmap bitmap = IconRenderer.render(this, GLYPHS[glyphIndex], tile);
        prefs.edit()
                .putInt("glyph." + packageName, GLYPHS[glyphIndex])
                .putBoolean("tile." + packageName, tile)
                .apply();

        Intent launch = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(new ComponentName(packageName, app.activityInfo.name))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        ShortcutInfo shortcut = new ShortcutInfo.Builder(this, "app." + packageName)
                .setShortLabel(label)
                .setLongLabel(label)
                .setIcon(Icon.createWithBitmap(bitmap))
                .setIntent(launch)
                .setLongLived(true)
                .build();

        try {
            boolean requested = shortcutManager.requestPinShortcut(shortcut, null);
            Toast.makeText(this, requested ? R.string.icons_requested : R.string.icons_failed,
                    Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.icons_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshPinnedIcons() {
        boolean rounded = prefs.getBoolean("icons_rounded_v1", false);
        boolean grey = prefs.getBoolean("icons_grey_v1", false);
        if (rounded && grey) {
            return;
        }
        try {
            ShortcutManager manager = getSystemService(ShortcutManager.class);
            if (manager == null) {
                return;
            }
            List<ShortcutInfo> updates = new ArrayList<>();
            for (ShortcutInfo info : manager.getPinnedShortcuts()) {
                String id = info.getId();
                Intent intent = info.getIntent();
                if (id == null || !id.startsWith("app.") || intent == null
                        || intent.getComponent() == null) {
                    continue;
                }
                String packageName = intent.getComponent().getPackageName();
                int glyph = resolveGlyph(packageName, String.valueOf(info.getShortLabel()));
                if (glyph == 0) {
                    continue;
                }
                prefs.edit().putInt("glyph." + packageName, glyph).apply();

                boolean useTile = prefs.getBoolean("tile." + packageName, true);
                Bitmap bitmap = IconRenderer.render(this, glyph, useTile);
                ShortcutInfo.Builder builder = new ShortcutInfo.Builder(this, id)
                        .setShortLabel(info.getShortLabel())
                        .setIcon(Icon.createWithBitmap(bitmap))
                        .setIntent(intent)
                        .setLongLived(true);
                if (info.getLongLabel() != null) {
                    builder.setLongLabel(info.getLongLabel());
                }
                updates.add(builder.build());
            }
            if (!updates.isEmpty()) {
                manager.updateShortcuts(updates);
            }
            prefs.edit()
                    .putBoolean("icons_rounded_v1", true)
                    .putBoolean("icons_grey_v1", true)
                    .apply();
        } catch (Exception ignored) {
        }
    }

    private int resolveGlyph(String packageName, String label) {
        int saved = prefs.getInt("glyph." + packageName, 0);
        if (saved != 0) {
            return saved;
        }
        String key = (packageName + " " + label).toLowerCase(Locale.ROOT);
        if (key.contains("settings")) {
            return R.drawable.ic_glyph_settings;
        }
        if (key.contains("camera")) {
            return R.drawable.ic_glyph_camera;
        }
        if (key.contains("chrome") || key.contains("browser")) {
            return R.drawable.ic_glyph_browser;
        }
        if (key.contains("vending") || key.contains("play")) {
            return R.drawable.ic_glyph_play;
        }
        if (key.contains("musically") || key.contains("trill") || key.contains("tiktok")
                || key.contains("music") || key.contains("spotify")) {
            return R.drawable.ic_glyph_music;
        }
        if (key.contains("gallery") || key.contains("photo")) {
            return R.drawable.ic_glyph_photo;
        }
        if (key.contains("dialer") || key.contains("contacts") || key.contains("phone")) {
            return R.drawable.ic_glyph_phone;
        }
        if (key.contains("message") || key.contains("sms")) {
            return R.drawable.ic_glyph_message;
        }
        if (key.contains("mail") || key.contains("gmail")) {
            return R.drawable.ic_glyph_mail;
        }
        if (key.contains("map")) {
            return R.drawable.ic_glyph_map;
        }
        if (key.contains("calendar")) {
            return R.drawable.ic_glyph_calendar;
        }
        if (key.contains("clock")) {
            return R.drawable.ic_glyph_clock;
        }
        if (key.contains("file") || key.contains("folder")) {
            return R.drawable.ic_glyph_folder;
        }
        return 0;
    }

    private void setupMap() {
        zoneMap = findViewById(R.id.zoneMap);
        mapPage = findViewById(R.id.mapPage);
        settingsPage = findViewById(R.id.settingsPage);
        btnPower = findViewById(R.id.btnPower);
        btnSettings = findViewById(R.id.btnSettings);
        btnSettingsDone = findViewById(R.id.btnSettingsDone);

        zoneMap.setOnZoneTapListener(zone -> showZonePopover(zone, zoneName(zone)));
        btnPower.setOnClickListener(v -> toggleService());
        btnSettings.setOnClickListener(v -> showSettings(true));
        btnSettingsDone.setOnClickListener(v -> showSettings(false));
        findViewById(R.id.btnPanelConfig).setOnClickListener(v -> showPanelDialog());

        updateZoneMap();
    }

    private void toggleService() {
        if (prefs.getBoolean(Prefs.KEY_RUNNING, false)) {
            stopServiceNow();
        } else {
            startServiceNow();
        }
    }

    private void showSettings(boolean show) {
        mapPage.setVisibility(show ? View.GONE : View.VISIBLE);
        settingsPage.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onBackPressed() {
        if (settingsPage != null && settingsPage.getVisibility() == View.VISIBLE) {
            showSettings(false);
            return;
        }
        super.onBackPressed();
    }

    private String zoneName(String zone) {
        if (Zones.LT.equals(zone)) {
            return getString(R.string.zone_top_left);
        }
        if (Zones.LB.equals(zone)) {
            return getString(R.string.zone_bottom_left);
        }
        if (Zones.RT.equals(zone)) {
            return getString(R.string.zone_top_right);
        }
        return getString(R.string.zone_bottom_right);
    }

    private void updateZoneMap() {
        if (zoneMap == null) {
            return;
        }
        zoneMap.setAccent(accent());
        zoneMap.setLabel(Zones.LT, zoneLabel(Zones.LT));
        zoneMap.setLabel(Zones.LB, zoneLabel(Zones.LB));
        zoneMap.setLabel(Zones.RT, zoneLabel(Zones.RT));
        zoneMap.setLabel(Zones.RB, zoneLabel(Zones.RB));
    }

    private String zoneLabel(String zone) {
        String slide = Zones.slide(prefs, zone);
        String tap = Zones.tap(prefs, zone);
        String s = "none".equals(slide) ? "" : shortSlide(slide);
        String t = "none".equals(tap) ? "" : shortTap(tap);
        if (!s.isEmpty() && !t.isEmpty()) {
            return s + "+" + t;
        }
        if (!s.isEmpty()) {
            return s;
        }
        if (!t.isEmpty()) {
            return t;
        }
        return "-";
    }

    private String shortSlide(String mode) {
        if ("volume".equals(mode)) {
            return "VOL";
        }
        if ("brightness".equals(mode)) {
            return "BRI";
        }
        return "";
    }

    private String shortTap(String mode) {
        switch (mode) {
            case "panel":
                return "PANEL";
            case "autoscroll":
                return "SCROLL";
            case "back":
                return "BACK";
            case "home":
                return "HOME";
            case "recents":
                return "RECENT";
            case "notifications":
                return "NOTIF";
            case "close":
                return "CLOSE";
            default:
                return "";
        }
    }

    private void showZonePopover(String zone, String title) {
        final PopupWindow[] holder = new PopupWindow[1];
        int pad = dp(14);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(pad, pad, pad, dp(10));
        GradientDrawable background = new GradientDrawable();
        background.setColor(getColor(R.color.card));
        background.setStroke(dp(1), getColor(R.color.border));
        content.setBackground(background);

        TextView header = new TextView(this);
        header.setText(title);
        header.setTextColor(getColor(R.color.text_primary));
        header.setTextSize(12);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        content.addView(header);

        content.addView(popoverLabel(R.string.slide_action_label));

        final List<TextView> slideChips = new ArrayList<>();
        LinearLayout slideRow = new LinearLayout(this);
        slideRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < Zones.SLIDE_MODES.length; i++) {
            final String mode = Zones.SLIDE_MODES[i];
            TextView chip = popoverChip(Zones.SLIDE_NAMES[i]);
            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(0, dp(34), 1f);
            params.setMargins(dp(2), dp(2), dp(2), dp(2));
            slideRow.addView(chip, params);
            chip.setOnClickListener(v -> {
                prefs.edit().putString(Prefs.zoneSlideKey(zone), mode).apply();
                updateZoneMap();
                reloadIfRunning();
                refreshPopoverChips(slideChips, Zones.SLIDE_MODES, Zones.slide(prefs, zone));
            });
            slideChips.add(chip);
        }
        content.addView(slideRow);

        content.addView(popoverLabel(R.string.tap_action_label));

        final List<TextView> tapChips = new ArrayList<>();
        for (int row = 0; row < 4; row++) {
            LinearLayout rowView = new LinearLayout(this);
            rowView.setOrientation(LinearLayout.HORIZONTAL);
            for (int col = 0; col < 2; col++) {
                int index = row * 2 + col;
                final String mode = Zones.TAP_MODES[index];
                TextView chip = popoverChip(Zones.TAP_NAMES[index]);
                LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(0, dp(34), 1f);
                params.setMargins(dp(2), dp(2), dp(2), dp(2));
                rowView.addView(chip, params);
                chip.setOnClickListener(v -> {
                    prefs.edit().putString(Prefs.zoneTapKey(zone), mode).apply();
                    updateZoneMap();
                    reloadIfRunning();
                    refreshPopoverChips(tapChips, Zones.TAP_MODES, Zones.tap(prefs, zone));
                });
                tapChips.add(chip);
            }
            content.addView(rowView);
        }

        TextView done = new TextView(this);
        done.setText(R.string.done);
        done.setTextColor(accent());
        done.setTextSize(10);
        done.setGravity(Gravity.END);
        done.setPadding(0, dp(8), dp(4), 0);
        done.setOnClickListener(v -> holder[0].dismiss());
        content.addView(done);

        Ui.applyFont(content);
        refreshPopoverChips(slideChips, Zones.SLIDE_MODES, Zones.slide(prefs, zone));
        refreshPopoverChips(tapChips, Zones.TAP_MODES, Zones.tap(prefs, zone));

        PopupWindow popup = new PopupWindow(content, dp(280),
                ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setOutsideTouchable(true);
        popup.setFocusable(true);
        holder[0] = popup;

        content.measure(
                View.MeasureSpec.makeMeasureSpec(dp(280), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int height = content.getMeasuredHeight();

        int[] location = new int[2];
        zoneMap.getLocationOnScreen(location);
        RectF bar = zoneMap.getZoneRect(zone);
        boolean right = Zones.RT.equals(zone) || Zones.RB.equals(zone);
        int x = right
                ? location[0] + Math.round(bar.left) - dp(280) - dp(10)
                : location[0] + Math.round(bar.right) + dp(10);
        int y = location[1] + Math.round(bar.centerY()) - height / 2;
        int minY = location[1] + dp(8);
        int maxY = location[1] + zoneMap.getHeight() - height - dp(8);
        y = Math.max(minY, Math.min(maxY, y));
        popup.showAtLocation(zoneMap, Gravity.TOP | Gravity.LEFT, x, y);
    }

    private TextView popoverLabel(int textRes) {
        TextView label = new TextView(this);
        label.setText(textRes);
        label.setTextColor(getColor(R.color.text_secondary));
        label.setTextSize(9);
        label.setPadding(0, dp(10), 0, dp(4));
        return label;
    }

    private TextView popoverChip(String label) {
        TextView chip = new TextView(this);
        chip.setText(label);
        chip.setTextSize(8);
        chip.setGravity(Gravity.CENTER);
        chip.setSingleLine(true);
        return chip;
    }

    private void refreshPopoverChips(List<TextView> chips, String[] modes, String selected) {
        int accent = accent();
        int border = getColor(R.color.border);
        int secondary = getColor(R.color.text_secondary);
        int background = getColor(R.color.bg);
        for (int i = 0; i < chips.size(); i++) {
            boolean isSelected = modes[i].equals(selected);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(background);
            bg.setStroke(isSelected ? dp(2) : dp(1), isSelected ? accent : border);
            chips.get(i).setBackground(bg);
            chips.get(i).setTextColor(isSelected ? accent : secondary);
        }
    }

    private void showPanelDialog() {
        int padding = Math.round(getResources().getDisplayMetrics().density * 18);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(padding, padding, padding, padding);

        final Spinner[] spinners = new Spinner[8];
        for (int i = 0; i < 8; i++) {
            TextView label = new TextView(this);
            label.setText(getString(R.string.panel_slot_format, i + 1));
            label.setTextColor(getColor(R.color.text_secondary));
            label.setTextSize(12);
            content.addView(label);

            Spinner spinner = new Spinner(this);
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_item, Zones.PANEL_NAMES);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinner.setAdapter(adapter);
            spinner.setSelection(Zones.panelIndex(Zones.panel(prefs, i)));
            content.addView(spinner);
            spinners[i] = spinner;
        }

        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.panel_config_title)
                .setView(scroll)
                .setPositiveButton(R.string.zone_dialog_save, (d, w) -> {
                    SharedPreferences.Editor editor = prefs.edit();
                    for (int i = 0; i < 8; i++) {
                        editor.putString(Prefs.panelSlotKey(i),
                                Zones.PANEL_MODES[spinners[i].getSelectedItemPosition()]);
                    }
                    editor.apply();
                    reloadIfRunning();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        dialog.show();
        styleDialog(dialog);
    }

    private void setupPermissions() {
        accessibilityStatus = findViewById(R.id.accessibilityStatus);
        brightnessStatus = findViewById(R.id.brightnessStatus);
        btnAccessibility = findViewById(R.id.btnAccessibility);
        btnBrightness = findViewById(R.id.btnBrightness);

        btnAccessibility.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        btnBrightness.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        Uri.parse("package:" + getPackageName()))));

        updatePermissionStatuses();
    }

    private void updatePermissionStatuses() {
        if (accessibilityStatus == null) {
            return;
        }
        boolean accessibility = isAccessibilityEnabled();
        accessibilityStatus.setText(getString(R.string.accessibility_status_format,
                getString(accessibility ? R.string.status_on : R.string.status_off)));
        btnAccessibility.setVisibility(accessibility ? View.GONE : View.VISIBLE);

        boolean brightness = Settings.System.canWrite(this);
        brightnessStatus.setText(getString(R.string.brightness_status_format,
                getString(brightness ? R.string.status_granted : R.string.status_missing)));
        btnBrightness.setVisibility(brightness ? View.GONE : View.VISIBLE);
    }

    private boolean isAccessibilityEnabled() {
        String enabled = Settings.Secure.getString(
                getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        String component = getPackageName() + "/" + EdgeAccessibilityService.class.getName();
        return enabled != null && enabled.contains(component);
    }

    private void styleDialog(AlertDialog dialog) {
        Ui.applyFont(dialog.getWindow().getDecorView());
        int accent = accent();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(accent);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(accent);
    }

    private void startServiceNow() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Grant overlay access first", Toast.LENGTH_SHORT).show();
            requestOverlayPermission();
            return;
        }
        requestNotificationPermission();
        Intent intent = new Intent(this, EdgeService.class)
                .setAction(EdgeService.ACTION_START);
        startForegroundService(intent);
        prefs.edit().putBoolean(Prefs.KEY_RUNNING, true).apply();
        updateStatus();
        Toast.makeText(this, "Edge active", Toast.LENGTH_SHORT).show();
    }

    private void stopServiceNow() {
        stopService(new Intent(this, EdgeService.class));
        prefs.edit().putBoolean(Prefs.KEY_RUNNING, false).apply();
        updateStatus();
    }

    private void requestClockWidget() {
        AppWidgetManager manager = getSystemService(AppWidgetManager.class);
        if (manager == null || !manager.isRequestPinAppWidgetSupported()) {
            Toast.makeText(this, R.string.widget_unsupported, Toast.LENGTH_SHORT).show();
            return;
        }
        ComponentName provider = new ComponentName(this, ClockWidget.class);
        boolean requested = manager.requestPinAppWidget(provider, null, null);
        Toast.makeText(this, requested ? R.string.widget_requested : R.string.widget_unsupported,
                Toast.LENGTH_SHORT).show();
    }

    private void reloadIfRunning() {
        if (!prefs.getBoolean(Prefs.KEY_RUNNING, false)) {
            return;
        }
        if (!Settings.canDrawOverlays(this)) {
            return;
        }
        startService(new Intent(this, EdgeService.class)
                .setAction(EdgeService.ACTION_RELOAD));
    }

    private void requestOverlayPermission() {
        if (Settings.canDrawOverlays(this)) {
            updateStatus();
            return;
        }
        startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())));
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 7);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        updateStatus();
    }

    private void updateStatus() {
        if (statusText == null) {
            return;
        }
        boolean overlay = Settings.canDrawOverlays(this);
        boolean running = prefs.getBoolean(Prefs.KEY_RUNNING, false);
        String state = overlay ? "Overlay granted" : "Overlay missing";
        statusText.setText(state + "  \u2022  " + (running ? "Active" : "Stopped"));
        if (btnPower != null) {
            btnPower.setText(running ? R.string.stop : R.string.start);
            btnPower.setTextColor(accent());
        }
        permissionButton.setVisibility(overlay ? View.GONE : View.VISIBLE);
    }

    private static int indexOfAccent(int accent) {
        for (int i = 0; i < ACCENTS.length; i++) {
            if (ACCENTS[i] == accent) {
                return i;
            }
        }
        return 0;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private abstract static class SimpleSeekListener implements SeekBar.OnSeekBarChangeListener {
        @Override
        public void onStartTrackingTouch(SeekBar seekBar) {
        }
    }

    private final class AppAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return apps.size();
        }

        @Override
        public ResolveInfo getItem(int position) {
            return apps.get(position);
        }

        @Override
        public long getItemId(int position) {
            return getItem(position).activityInfo.packageName.hashCode();
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View view = convertView;
            if (view == null) {
                view = getLayoutInflater().inflate(R.layout.item_app, parent, false);
            }
            ResolveInfo info = getItem(position);
            ImageView image = view.findViewById(R.id.appImage);
            TextView label = view.findViewById(R.id.appLabel);
            image.setImageDrawable(info.loadIcon(getPackageManager()));
            label.setText(info.loadLabel(getPackageManager()));
            return view;
        }
    }

    private final class GlyphAdapter extends BaseAdapter {
        private final int[] selected;

        GlyphAdapter(int[] selected) {
            this.selected = selected;
        }

        @Override
        public int getCount() {
            return GLYPHS.length;
        }

        @Override
        public Integer getItem(int position) {
            return GLYPHS[position];
        }

        @Override
        public long getItemId(int position) {
            return GLYPHS[position];
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ImageView view = (ImageView) (convertView != null ? convertView
                    : getLayoutInflater().inflate(R.layout.item_glyph, parent, false));
            view.setImageBitmap(IconRenderer.render(MainActivity.this, GLYPHS[position], tile));
            view.setAlpha(position == selected[0] ? 1f : 0.45f);
            return view;
        }
    }
}
