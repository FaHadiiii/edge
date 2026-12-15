package app.edge.dev;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.format.DateFormat;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class ClockWidget extends AppWidgetProvider {

    private static final String ACTION_TICK = "app.edge.dev.action.CLOCK_TICK";
    private static final int WIDTH = 512;
    private static final int HEIGHT = 260;

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            appWidgetManager.updateAppWidget(appWidgetId, buildViews(context));
        }
        scheduleNextTick(context);
    }

    @Override
    public void onEnabled(Context context) {
        scheduleNextTick(context);
    }

    @Override
    public void onDisabled(Context context) {
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager != null) {
            manager.cancel(tickIntent(context));
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (ACTION_TICK.equals(intent.getAction())) {
            updateAll(context);
            scheduleNextTick(context);
            return;
        }
        super.onReceive(context, intent);
    }

    private static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, ClockWidget.class));
        for (int id : ids) {
            manager.updateAppWidget(id, buildViews(context));
        }
    }

    static void refresh(Context context) {
        updateAll(context);
        scheduleNextTick(context);
    }

    private static RemoteViews buildViews(Context context) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_clock);
        views.setImageViewBitmap(R.id.widgetImage, renderClock(context));
        views.setImageViewResource(R.id.widgetWeather, weatherIcon(context));

        PendingIntent open = PendingIntent.getActivity(context, 0,
                new Intent(context, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widgetRoot, open);
        return views;
    }

    private static int weatherIcon(Context context) {
        String mode = Prefs.get(context).getString(Prefs.KEY_WEATHER, "auto");
        if ("sunny".equals(mode)) {
            return R.drawable.ic_weather_sunny;
        }
        if ("night".equals(mode)) {
            return R.drawable.ic_weather_night;
        }
        if ("thunder".equals(mode)) {
            return R.drawable.ic_weather_thunder;
        }
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return hour >= 6 && hour < 18 ? R.drawable.ic_weather_sunny : R.drawable.ic_weather_night;
    }

    private static Bitmap renderClock(Context context) {
        boolean is24Hour = DateFormat.is24HourFormat(context);
        Locale locale = Locale.getDefault();
        Date now = new Date();
        String timeText = new SimpleDateFormat(is24Hour ? "HH:mm" : "h:mm", locale).format(now);
        String dateText = new SimpleDateFormat("EEE d MMM", locale).format(now);

        Typeface typeface = context.getResources().getFont(R.font.led_dot_matrix);

        Paint timePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        timePaint.setTypeface(typeface);
        timePaint.setColor(0xFFECECEC);
        timePaint.setTextSize(HEIGHT * 0.26f);
        timePaint.setSubpixelText(true);

        Paint datePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        datePaint.setTypeface(typeface);
        datePaint.setColor(0xFF9A9A9A);
        datePaint.setTextSize(HEIGHT * 0.09f);
        datePaint.setSubpixelText(true);

        Bitmap bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(0x00000000);

        Paint.FontMetrics timeMetrics = timePaint.getFontMetrics();
        Paint.FontMetrics dateMetrics = datePaint.getFontMetrics();
        float gap = HEIGHT * 0.025f;
        float timeHeight = timeMetrics.descent - timeMetrics.ascent;
        float dateHeight = dateMetrics.descent - dateMetrics.ascent;
        float blockHeight = timeHeight + gap + dateHeight;
        float top = (HEIGHT - blockHeight) / 2f;

        float padding = WIDTH * 0.02f;

        float timeBaseline = top - timeMetrics.ascent;
        float dateBaseline = top + timeHeight + gap - dateMetrics.ascent;
        canvas.drawText(timeText, padding, timeBaseline, timePaint);
        canvas.drawText(dateText, padding, dateBaseline, datePaint);

        return bitmap;
    }

    static void scheduleNextTick(Context context) {
        AppWidgetManager widgetManager = AppWidgetManager.getInstance(context);
        ComponentName provider = new ComponentName(context, ClockWidget.class);
        if (widgetManager.getAppWidgetIds(provider).length == 0) {
            return;
        }
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager == null) {
            return;
        }
        long now = System.currentTimeMillis();
        long next = now - (now % 60000L) + 60000L;
        try {
            manager.setExact(AlarmManager.RTC, next, tickIntent(context));
        } catch (SecurityException e) {
            manager.set(AlarmManager.RTC, next, tickIntent(context));
        }
    }

    private static PendingIntent tickIntent(Context context) {
        Intent intent = new Intent(context, ClockWidget.class).setAction(ACTION_TICK);
        return PendingIntent.getBroadcast(context, 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
