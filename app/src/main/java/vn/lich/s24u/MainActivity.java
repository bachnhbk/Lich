package vn.lich.s24u;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.WallpaperManager;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private static final int REQ_LOC = 101;
    private static final int REQ_PICK_WP = 202;
    private static final int REQ_NOTIF = 303;
    private WebView webView;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowFileAccessFromFileURLs(true);
        settings.setGeolocationEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        webView.addJavascriptInterface(new AndroidBridge(), "AndroidBridge");
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                view.evaluateJavascript("window.syncAndroidStyle && window.syncAndroidStyle();", null);
                view.evaluateJavascript("window.syncAndroidWeather && window.syncAndroidWeather();", null);
                view.evaluateJavascript("window.syncAndroidWallpaper && window.syncAndroidWallpaper();", null);
                handleOpenTabIntent(getIntent());
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                callback.invoke(origin, true, false);
            }
        });
        webView.setFitsSystemWindows(true);
        getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
        getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().setStatusBarColor(android.graphics.Color.parseColor("#FDF8F5"));
        androidx.core.view.WindowInsetsControllerCompat ctrl =
            androidx.core.view.WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (ctrl != null) {
            ctrl.setAppearanceLightStatusBars(true);
        }
        setContentView(webView);
        webView.loadUrl("file:///android_asset/www/index.html");

        NoteReminderHelper.ensureChannel(this);
        requestNotificationIfNeeded();
        NoteReminderHelper.rescheduleAfterBoot(this);
        requestLocationIfNeeded();
        LichWidgetProvider.scheduleNextUpdate(this);
        DayIconUpdater.updateTodayIcon(this);
        WallpaperAutoUpdateReceiver.scheduleNextUpdates(this);
    }

    private void requestNotificationIfNeeded() {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
            }
        }
    }

    private void requestLocationIfNeeded() {
        boolean hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (!hasCoarse) {
            ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION},
                REQ_LOC);
        } else {
            refreshWeatherInBackground();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOC) {
            refreshWeatherInBackground();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_WP && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            Executors.newSingleThreadExecutor().execute(() -> {
                boolean ok = WallpaperStore.saveOriginalFromUri(MainActivity.this, uri);
                runOnUiThread(() -> {
                    if (ok) {
                        StyleConfig.saveWallpaperPosition(MainActivity.this, 0, 0, 100);
                        Toast.makeText(MainActivity.this, "Đã chọn ảnh! Hãy kéo chỉnh vị trí cho phù hợp.", Toast.LENGTH_SHORT).show();
                        if (webView != null) {
                            webView.evaluateJavascript("window.closeDrawer && window.closeDrawer(); window.syncAndroidWallpaper && window.syncAndroidWallpaper(); setTimeout(function(){ window.openWallpaperAdjuster && window.openWallpaperAdjuster(); }, 120);", null);
                        }
                        broadcastAllWidgets();
                    } else {
                        Toast.makeText(MainActivity.this, "Không đọc được ảnh từ máy, hãy thử ảnh khác.", Toast.LENGTH_LONG).show();
                    }
                });
            });
        }
    }

    
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleOpenTabIntent(intent);
    }

    private void handleOpenTabIntent(Intent intent) {
        if (intent == null || webView == null) return;
        String tab = intent.getStringExtra("open_tab");
        if (tab != null && !tab.isEmpty()) {
            intent.removeExtra("open_tab");
            final String safeTab = tab.replace("'", "");
            webView.postDelayed(() -> webView.evaluateJavascript(
                "window.openDrawer && window.openDrawer('" + safeTab + "'); window.syncAndroidWeather && window.syncAndroidWeather();",
                null
            ), 120);
        }
    }

    private int[] getRealScreenSize() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Rect b = getWindowManager().getMaximumWindowMetrics().getBounds();
                if (b.width() > 0 && b.height() > 0) {
                    return new int[]{Math.max(b.width(), 720), Math.max(b.height(), 1280)};
                }
            }
            DisplayMetrics realDm = new DisplayMetrics();
            getWindowManager().getDefaultDisplay().getRealMetrics(realDm);
            if (realDm.widthPixels > 0 && realDm.heightPixels > 0) {
                return new int[]{Math.max(realDm.widthPixels, 720), Math.max(realDm.heightPixels, 1280)};
            }
        } catch (Exception ignored) {}
        DisplayMetrics dm = getResources().getDisplayMetrics();
        return new int[]{Math.max(dm.widthPixels, 720), Math.max(dm.heightPixels, 1280)};
    }

    private final android.os.Handler wpHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable autoReapplyStaticWp = () -> {
        SharedPreferences prefs = getSharedPreferences("lich_prefs", MODE_PRIVATE);
        if (!prefs.getBoolean("wallpaper_applied_by_app", false)) return;
        WallpaperManager wm = WallpaperManager.getInstance(MainActivity.this);
        if (wm.getWallpaperInfo() != null) return; // live wallpaper already auto-redraws
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                int[] sz = getRealScreenSize();
                int w = sz[0];
                int h = sz[1];
                Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(out);
                LichWallpaperService.renderWallpaperFrame(MainActivity.this, canvas, w, h, true, 0.002f);
                wm.setBitmap(out);
                out.recycle();
            } catch (Exception ignored) {}
        });
    };

    private void scheduleAutoWallpaperSync() {
        wpHandler.removeCallbacks(autoReapplyStaticWp);
        wpHandler.postDelayed(autoReapplyStaticWp, 450);
    }

    private void broadcastAllWidgets() {
        Intent intent = new Intent(MainActivity.this, LichWidgetProvider.class);
        intent.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
        int[] ids = AppWidgetManager.getInstance(MainActivity.this)
            .getAppWidgetIds(new ComponentName(MainActivity.this, LichWidgetProvider.class));
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids);
        sendBroadcast(intent);
        LichFullWidgetProvider.refreshAll(MainActivity.this);
        scheduleAutoWallpaperSync();
    }

    private void refreshWeatherInBackground() {
        Executors.newSingleThreadExecutor().execute(() -> {
            WeatherHelper.fetchAndCache(MainActivity.this);
            runOnUiThread(() -> {
                if (webView != null) {
                    webView.evaluateJavascript("window.syncAndroidWeather && window.syncAndroidWeather();", null);
                }
            });
            broadcastAllWidgets();
        });
    }

    public class AndroidBridge {
        @JavascriptInterface
        public void pickWallpaperFromDevice() {
            runOnUiThread(() -> {
                try {
                    Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                    intent.setType("image/*");
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    startActivityForResult(Intent.createChooser(intent, "Chọn ảnh nền gốc từ máy"), REQ_PICK_WP);
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Không mở được thư viện ảnh: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        }

        @JavascriptInterface
        public void resetWallpaperToDefault() {
            WallpaperStore.clearCustomWallpaper(MainActivity.this);
            StyleConfig.saveWallpaperPosition(MainActivity.this, 0, 0, 100);
            runOnUiThread(() -> {
                if (webView != null) {
                    webView.evaluateJavascript("window.syncAndroidWallpaper && window.syncAndroidWallpaper();", null);
                }
                Toast.makeText(MainActivity.this, "Đã khôi phục ảnh nền mặc định", Toast.LENGTH_SHORT).show();
            });
            Executors.newSingleThreadExecutor().execute(() -> broadcastAllWidgets());
        }

        @JavascriptInterface
        public String getCustomWallpaperUri() {
            return WallpaperStore.getCustomWallpaperPreviewDataUri(MainActivity.this);
        }

        @JavascriptInterface
        public String getStyleConfigJson() {
            try {
                StyleConfig c = StyleConfig.load(MainActivity.this);
                JSONObject o = new JSONObject();
                o.put("theme", c.theme);
                o.put("bgTone", c.bgTone);
                o.put("dockStyle", c.dockStyle);
                o.put("glassOpacity", c.glassOpacity);
                o.put("showCanChi", c.showCanChi);
                o.put("wpOffX", c.wpOffX);
                o.put("wpOffY", c.wpOffY);
                o.put("wpZoom", c.wpZoom);
                return o.toString();
            } catch (Exception e) {
                return "{}";
            }
        }

        @JavascriptInterface
        public void saveStyleConfig(String theme, String bgTone, String dockStyle, int glassOpacity, boolean showCanChi) {
            StyleConfig.save(MainActivity.this, theme, bgTone, dockStyle, glassOpacity, showCanChi);
            Executors.newSingleThreadExecutor().execute(() -> broadcastAllWidgets());
        }

        @JavascriptInterface
        public void saveWallpaperPosition(int posX, int posY, int zoom) {
            StyleConfig.saveWallpaperPosition(MainActivity.this, posX, posY, zoom);
            Executors.newSingleThreadExecutor().execute(() -> broadcastAllWidgets());
        }

        @JavascriptInterface
        public int getWeatherIntervalMinutes() {
            return getSharedPreferences("lich_prefs", MODE_PRIVATE).getInt("weather_interval_min", 30);
        }

        @JavascriptInterface
        public void setWeatherIntervalMinutes(int minutes) {
            int clean = Math.max(15, minutes);
            SharedPreferences.Editor ed = getSharedPreferences("lich_prefs", MODE_PRIVATE).edit();
            ed.putInt("weather_interval_min", clean);
            ed.apply();
            LichWidgetProvider.scheduleNextUpdate(MainActivity.this);
            runOnUiThread(() -> Toast.makeText(MainActivity.this, "Đã đặt tự cập nhật thời tiết mỗi " + clean + " phút", Toast.LENGTH_SHORT).show());
        }

        @JavascriptInterface
        public String getCachedWeatherJson() {
            try {
                WeatherHelper.WeatherData d = WeatherHelper.getCached(MainActivity.this);
                JSONObject o = new JSONObject();
                o.put("address", d.address);
                o.put("temp", d.temp);
                o.put("feelsLike", d.feelsLike);
                o.put("windSpeed", d.windSpeed);
                o.put("humidity", d.humidity);
                o.put("rainChance", d.rainChance);
                o.put("weatherCode", d.weatherCode);
                o.put("desc", d.desc);
                o.put("todayRange", d.todayRange);
                o.put("todayMin", d.todayMin);
                o.put("todayMax", d.todayMax);
                o.put("sunrise", d.sunrise);
                o.put("sunset", d.sunset);
                o.put("emoji", WeatherHelper.weatherEmojiNow(d.weatherCode));
                if (d.fullJson != null && !d.fullJson.isEmpty()) {
                    try {
                        JSONObject fj = new JSONObject(d.fullJson);
                        if (fj.has("hourly")) o.put("hourly", fj.getJSONArray("hourly"));
                        if (fj.has("daily")) o.put("daily", fj.getJSONArray("daily"));
                    } catch (Exception ignored) {}
                }
                JSONArray dates = new JSONArray();
                JSONArray ranges = new JSONArray();
                JSONArray maxes = new JSONArray();
                JSONArray emojis = new JSONArray();
                for (int i = 0; i < 3; i++) {
                    dates.put(d.nextDates[i]);
                    ranges.put(d.nextRanges[i]);
                    maxes.put(d.nextMax[i]);
                    emojis.put(WeatherHelper.weatherEmoji(d.nextCodes[i]));
                }
                JSONArray hLabels = new JSONArray();
                JSONArray hTemps = new JSONArray();
                JSONArray hEmojis = new JSONArray();
                for (int i = 0; i < 3; i++) {
                    hLabels.put(d.nextHourLabels[i]);
                    hTemps.put(d.nextHourTemps[i]);
                    hEmojis.put(WeatherHelper.weatherEmojiForHour(d.nextHourCodes[i], d.nextHourLabels[i]));
                }
                o.put("nextDates", dates);
                o.put("nextRanges", ranges);
                o.put("nextMax", maxes);
                o.put("nextEmojis", emojis);
                o.put("nextHourLabels", hLabels);
                o.put("nextHourTemps", hTemps);
                o.put("nextHourEmojis", hEmojis);
                return o.toString();
            } catch (Exception e) {
                return "{}";
            }
        }

        @JavascriptInterface
        public void refreshGpsWeather() {
            refreshWeatherInBackground();
            runOnUiThread(() -> Toast.makeText(MainActivity.this, "Đang cập nhật thời tiết theo vị trí hiện tại...", Toast.LENGTH_SHORT).show());
        }

        @JavascriptInterface
        public void setStaticCalendarWallpaper() {
            Executors.newSingleThreadExecutor().execute(() -> {
                WeatherHelper.fetchAndCache(MainActivity.this);
                broadcastAllWidgets();
                runOnUiThread(() -> {
                    try {
                        int[] sz = getRealScreenSize();
                        int w = sz[0];
                        int h = sz[1];
                        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                        Canvas canvas = new Canvas(out);
                        LichWallpaperService.renderWallpaperFrame(MainActivity.this, canvas, w, h, true, 0.002f);
                        WallpaperManager.getInstance(MainActivity.this).setBitmap(out);
                        getSharedPreferences("lich_prefs", MODE_PRIVATE).edit()
                            .putBoolean("wallpaper_applied_by_app", true)
                            .putInt("wp_real_w", w)
                            .putInt("wp_real_h", h)
                            .apply();
                        WallpaperAutoUpdateReceiver.scheduleNextUpdates(MainActivity.this);
                        out.recycle();
                        Toast.makeText(MainActivity.this, "Đã áp dụng hình nền & đồng bộ toàn bộ widget!", Toast.LENGTH_LONG).show();
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, "Lỗi đặt hình nền: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
            });
        }

        @JavascriptInterface
        public void syncNotes(String notesJson) {
            NoteReminderHelper.syncAndScheduleAll(MainActivity.this, notesJson);
        }

        @JavascriptInterface
        public void testNoteNotification(String text, String tag, String time) {
            runOnUiThread(() -> {
                if (android.os.Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(MainActivity.this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(MainActivity.this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
                    Toast.makeText(MainActivity.this, "Hãy cấp quyền Thông báo để lời nhắc hiện lên màn hình điện thoại.", Toast.LENGTH_LONG).show();
                    return;
                }
                NoteReminderHelper.showNotification(MainActivity.this, "test-preview", text, tag, time);
                Toast.makeText(MainActivity.this, "Đã gửi thử thông báo ra màn hình!", Toast.LENGTH_SHORT).show();
            });
        }

        @JavascriptInterface
        public void openLiveWallpaper() {
            runOnUiThread(() -> {
                try {
                    Intent intent = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
                    intent.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                        new ComponentName(MainActivity.this, LichWallpaperService.class));
                    startActivity(intent);
                } catch (Exception e) {
                    setStaticCalendarWallpaper();
                }
            });
        }
    }

    
    @Override
    protected void onResume() {
        super.onResume();
        long last = getSharedPreferences("lich_prefs", MODE_PRIVATE).getLong("weather_updated_at", 0L);
        if (System.currentTimeMillis() - last > 2 * 60 * 1000L) {
            refreshWeatherInBackground();
        } else if (webView != null) {
            webView.evaluateJavascript("window.syncAndroidWeather && window.syncAndroidWeather();", null);
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
