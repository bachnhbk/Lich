package vn.lich.s24u;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.widget.RemoteViews;
import java.util.concurrent.Executors;

public class LichWidgetProvider extends AppWidgetProvider {
    public static final String ACTION_AUTO_UPDATE = "vn.lich.s24u.ACTION_AUTO_UPDATE";

    public static void scheduleNextUpdate(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("lich_prefs", Context.MODE_PRIVATE);
        int mins = prefs.getInt("weather_interval_min", 30);
        if (mins < 15) mins = 15;
        long intervalMs = mins * 60L * 1000L;

        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent intent = new Intent(context, LichWidgetProvider.class);
        intent.setAction(ACTION_AUTO_UPDATE);
        PendingIntent pi = PendingIntent.getBroadcast(
            context, 1001, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        am.cancel(pi);
        am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + intervalMs, pi);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent != null ? intent.getAction() : null;
        if (ACTION_AUTO_UPDATE.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            DayIconUpdater.updateTodayIcon(context);
            AppWidgetManager mgr = AppWidgetManager.getInstance(context);
            int[] ids = mgr.getAppWidgetIds(new ComponentName(context, LichWidgetProvider.class));
            if (ids != null && ids.length > 0) {
                onUpdate(context, mgr, ids);
            }
            scheduleNextUpdate(context);
        }
    }

    @Override
    public void onEnabled(Context context) {
        super.onEnabled(context);
        scheduleNextUpdate(context);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        scheduleNextUpdate(context);
        DayIconUpdater.updateTodayIcon(context);
        renderWidgets(context, appWidgetManager, appWidgetIds);

        Executors.newSingleThreadExecutor().execute(() -> {
            WeatherHelper.fetchAndCache(context);
            renderWidgets(context, appWidgetManager, appWidgetIds);
            LichFullWidgetProvider.refreshAll(context);
        });
    }

    private void renderWidgets(Context context, AppWidgetManager mgr, int[] ids) {
        int bw = 640;
        int bh = 470;
        Bitmap bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        BlocRenderer.drawBlocCard(context, canvas, 6f, 4f, bw - 12f, bh - 8f, true);

        for (int appWidgetId : ids) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.lich_widget);
            views.setImageViewBitmap(R.id.widget_canvas_img, bmp);

            Intent intent = new Intent(context, MainActivity.class);
            PendingIntent pendingIntent = PendingIntent.getActivity(
                context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent);
            mgr.updateAppWidget(appWidgetId, views);
        }
    }
}
