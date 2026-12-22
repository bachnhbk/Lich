package vn.lich.s24u;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.WallpaperManager;
import android.appwidget.AppWidgetManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.util.Calendar;
import java.util.concurrent.Executors;

public class WallpaperAutoUpdateReceiver extends BroadcastReceiver {
    public static final String ACTION_MIDNIGHT_REFRESH = "vn.lich.s24u.ACTION_WALLPAPER_MIDNIGHT_REFRESH";
    public static final String ACTION_PERIODIC_REFRESH = "vn.lich.s24u.ACTION_WALLPAPER_PERIODIC_REFRESH";
    private static final int REQ_MIDNIGHT = 9101;
    private static final int REQ_PERIODIC = 9102;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null) return;
        final PendingResult pr = goAsync();
        final Context appCtx = context.getApplicationContext();
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                // 1. Always keep dynamic launcher day icon synced
                DayIconUpdater.updateTodayIcon(appCtx);

                // 2. Refresh weather if needed
                WeatherHelper.fetchAndCache(appCtx);

                // 3. Re-render & apply static wallpaper automatically if user applied wallpaper via app
                SharedPreferences prefs = appCtx.getSharedPreferences("lich_prefs", Context.MODE_PRIVATE);
                boolean appliedByApp = prefs.getBoolean("wallpaper_applied_by_app", false);
                WallpaperManager wm = WallpaperManager.getInstance(appCtx);
                if (appliedByApp && wm.getWallpaperInfo() == null) {
                    int[] sz = resolveScreenSize(appCtx, prefs);
                    Bitmap out = Bitmap.createBitmap(sz[0], sz[1], Bitmap.Config.ARGB_8888);
                    Canvas canvas = new Canvas(out);
                    LichWallpaperService.renderWallpaperFrame(appCtx, canvas, sz[0], sz[1], true, 0.002f);
                    wm.setBitmap(out);
                    out.recycle();
                }

                // 4. Refresh all home-screen widgets
                broadcastWidgetRefresh(appCtx);

                // 5. Re-schedule next midnight (00:00:05) & next periodic weather refresh
                scheduleNextUpdates(appCtx);
            } catch (Exception ignored) {
            } finally {
                if (pr != null) pr.finish();
            }
        });
    }

    private static int[] resolveScreenSize(Context ctx, SharedPreferences prefs) {
        int savedW = prefs.getInt("wp_real_w", 0);
        int savedH = prefs.getInt("wp_real_h", 0);
        if (savedW >= 720 && savedH >= 1280) {
            return new int[]{savedW, savedH};
        }
        try {
            WindowManager wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
            if (wm != null) {
                if (Build.VERSION.SDK_INT >= 30) {
                    android.graphics.Rect b = wm.getMaximumWindowMetrics().getBounds();
                    if (b.width() > 0 && b.height() > 0) {
                        return new int[]{Math.max(b.width(), 720), Math.max(b.height(), 1280)};
                    }
                }
                DisplayMetrics dm = new DisplayMetrics();
                wm.getDefaultDisplay().getRealMetrics(dm);
                if (dm.widthPixels > 0 && dm.heightPixels > 0) {
                    return new int[]{Math.max(dm.widthPixels, 720), Math.max(dm.heightPixels, 1280)};
                }
            }
        } catch (Exception ignored) {}
        DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        return new int[]{Math.max(dm.widthPixels, 720), Math.max(dm.heightPixels, 1280)};
    }

    private static void broadcastWidgetRefresh(Context ctx) {
        try {
            AppWidgetManager awm = AppWidgetManager.getInstance(ctx);
            int[] ids1 = awm.getAppWidgetIds(new ComponentName(ctx, LichWidgetProvider.class));
            if (ids1 != null && ids1.length > 0) {
                Intent i1 = new Intent(ctx, LichWidgetProvider.class);
                i1.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
                i1.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids1);
                ctx.sendBroadcast(i1);
            }
            int[] ids2 = awm.getAppWidgetIds(new ComponentName(ctx, LichFullWidgetProvider.class));
            if (ids2 != null && ids2.length > 0) {
                Intent i2 = new Intent(ctx, LichFullWidgetProvider.class);
                i2.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
                i2.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids2);
                ctx.sendBroadcast(i2);
            }
        } catch (Exception ignored) {}
    }

    public static void scheduleNextUpdates(Context context) {
        try {
            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;

            // A. Exact/Doze-proof Midnight alarm at 00:00:05 tomorrow
            Calendar mid = Calendar.getInstance();
            mid.add(Calendar.DAY_OF_YEAR, 1);
            mid.set(Calendar.HOUR_OF_DAY, 0);
            mid.set(Calendar.MINUTE, 0);
            mid.set(Calendar.SECOND, 5);
            mid.set(Calendar.MILLISECOND, 0);

            Intent midIntent = new Intent(context, WallpaperAutoUpdateReceiver.class);
            midIntent.setAction(ACTION_MIDNIGHT_REFRESH);
            PendingIntent midPi = PendingIntent.getBroadcast(
                context, REQ_MIDNIGHT, midIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            scheduleAlarmSafe(am, mid.getTimeInMillis(), midPi);

            // B. Periodic hourly refresh (top of next hour + 15s) to keep weather & day/night icons fresh
            Calendar nextHr = Calendar.getInstance();
            nextHr.add(Calendar.HOUR_OF_DAY, 1);
            nextHr.set(Calendar.MINUTE, 0);
            nextHr.set(Calendar.SECOND, 15);
            nextHr.set(Calendar.MILLISECOND, 0);

            Intent perIntent = new Intent(context, WallpaperAutoUpdateReceiver.class);
            perIntent.setAction(ACTION_PERIODIC_REFRESH);
            PendingIntent perPi = PendingIntent.getBroadcast(
                context, REQ_PERIODIC, perIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            scheduleAlarmSafe(am, nextHr.getTimeInMillis(), perPi);
        } catch (Exception ignored) {}
    }

    private static void scheduleAlarmSafe(AlarmManager am, long triggerAtMs, PendingIntent pi) {
        if (Build.VERSION.SDK_INT >= 31) {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi);
            }
        } else if (Build.VERSION.SDK_INT >= 23) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi);
        } else {
            am.setExact(AlarmManager.RTC_WAKEUP, triggerAtMs, pi);
        }
    }
}
