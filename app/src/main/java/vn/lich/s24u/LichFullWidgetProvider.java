package vn.lich.s24u;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.widget.RemoteViews;
import java.util.concurrent.Executors;

public class LichFullWidgetProvider extends AppWidgetProvider {
    public static final String ACTION_FULL_AUTO_UPDATE = "vn.lich.s24u.ACTION_FULL_AUTO_UPDATE";

    public static void refreshAll(Context context) {
        try {
            AppWidgetManager mgr = AppWidgetManager.getInstance(context);
            int[] ids = mgr.getAppWidgetIds(new ComponentName(context, LichFullWidgetProvider.class));
            if (ids != null && ids.length > 0) {
                renderFullWidgets(context, mgr, ids);
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent != null ? intent.getAction() : null;
        if (ACTION_FULL_AUTO_UPDATE.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            DayIconUpdater.updateTodayIcon(context);
            AppWidgetManager mgr = AppWidgetManager.getInstance(context);
            int[] ids = mgr.getAppWidgetIds(new ComponentName(context, LichFullWidgetProvider.class));
            if (ids != null && ids.length > 0) {
                onUpdate(context, mgr, ids);
            }
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        DayIconUpdater.updateTodayIcon(context);
        LichWidgetProvider.scheduleNextUpdate(context);
        renderFullWidgets(context, appWidgetManager, appWidgetIds);

        Executors.newSingleThreadExecutor().execute(() -> {
            WeatherHelper.fetchAndCache(context);
            renderFullWidgets(context, appWidgetManager, appWidgetIds);
        });
    }

    private static void renderFullWidgets(Context context, AppWidgetManager mgr, int[] ids) {
        Bitmap bmp = null;
        try {
            int bw = 720;
            int bh = 1560;
            bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.RGB_565);
            Canvas canvas = new Canvas(bmp);
            LichWallpaperService.renderWallpaperFrame(context, canvas, bw, bh, true);

            for (int id : ids) {
                RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.lich_full_widget);
                views.setImageViewBitmap(R.id.full_widget_img, bmp);
                Intent intent = new Intent(context, MainActivity.class);
                PendingIntent pi = PendingIntent.getActivity(
                    context, 1, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );
                views.setOnClickPendingIntent(R.id.full_widget_root, pi);
                mgr.updateAppWidget(id, views);
            }
        } catch (Throwable ignored) {
            try {
                if (bmp != null) bmp.recycle();
                int bw = 540;
                int bh = 1170;
                bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.RGB_565);
                Canvas canvas = new Canvas(bmp);
                LichWallpaperService.renderWallpaperFrame(context, canvas, bw, bh, true);
                for (int id : ids) {
                    RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.lich_full_widget);
                    views.setImageViewBitmap(R.id.full_widget_img, bmp);
                    Intent intent = new Intent(context, MainActivity.class);
                    PendingIntent pi = PendingIntent.getActivity(
                        context, 1, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                    );
                    views.setOnClickPendingIntent(R.id.full_widget_root, pi);
                    mgr.updateAppWidget(id, views);
                }
            } catch (Throwable ignored2) {
            }
        }
    }
}
