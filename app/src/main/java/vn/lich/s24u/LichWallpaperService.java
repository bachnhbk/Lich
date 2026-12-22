package vn.lich.s24u;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.service.wallpaper.WallpaperService;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import java.util.concurrent.Executors;

public class LichWallpaperService extends WallpaperService {
    private static int sampleAdaptiveMistColor(Bitmap bmp, boolean topEdge, int fallbackRgb) {
        try {
            int bw = bmp.getWidth();
            int bh = bmp.getHeight();
            if (bw <= 0 || bh <= 0) return fallbackRgb;
            int yStart = topEdge ? 0 : Math.max(0, (int) (bh * 0.84f));
            int yEnd = topEdge ? Math.max(1, (int) (bh * 0.16f)) : bh;
            int stepX = Math.max(1, bw / 24);
            int stepY = Math.max(1, (yEnd - yStart) / 8);
            long sumR = 0, sumG = 0, sumB = 0, count = 0;
            for (int y = yStart; y < yEnd; y += stepY) {
                for (int x = 0; x < bw; x += stepX) {
                    int px = bmp.getPixel(x, y);
                    sumR += Color.red(px);
                    sumG += Color.green(px);
                    sumB += Color.blue(px);
                    count++;
                }
            }
            if (count == 0) return fallbackRgb;
            int r = (int) (sumR / count);
            int g = (int) (sumG / count);
            int b = (int) (sumB / count);
            // Softly harmonize toward luminous mist (28% blend with soft warm-white) while preserving photo's exact hue
            int mr = Math.min(255, Math.round(r * 0.72f + 248f * 0.28f));
            int mg = Math.min(255, Math.round(g * 0.72f + 248f * 0.28f));
            int mb = Math.min(255, Math.round(b * 0.72f + 250f * 0.28f));
            return Color.rgb(mr, mg, mb);
        } catch (Exception e) {
            return fallbackRgb;
        }
    }

    public static void renderWallpaperFrame(Context context, Canvas canvas, int w, int h) {
        renderWallpaperFrame(context, canvas, w, h, true, 0f);
    }

    public static void renderWallpaperFrame(Context context, Canvas canvas, int w, int h, boolean allowDockFromConfig) {
        renderWallpaperFrame(context, canvas, w, h, allowDockFromConfig, 0f);
    }

    public static void renderWallpaperFrame(Context context, Canvas canvas, int w, int h, boolean allowDockFromConfig, float extraMarginRatio) {
        StyleConfig cfg = StyleConfig.load(context);

        // 0. Bright clean pastel base (zero dark shadow anywhere)
        canvas.drawColor(cfg.baseBgColor());

        Bitmap src = WallpaperStore.loadSharpWallpaperBitmap(context, w, h);
        if (src != null) {
            Paint smoothPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
            smoothPaint.setDither(true);

            // Auto-sample harmonious top & bottom mist colors directly from the uploaded photo
            int autoTop = sampleAdaptiveMistColor(src, true, cfg.veilTopRgb());
            int autoBot = sampleAdaptiveMistColor(src, false, cfg.veilBottomRgb());

            // 0. Fill entire canvas with seamless adaptive photo-matched base gradient (zero hard gaps if panned/zoomed)
            Paint baseGrad = new Paint();
            baseGrad.setShader(new LinearGradient(0, 0, 0, h, autoTop, autoBot, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, baseGrad);

            // 1. Draw sharp user photo FIRST (always UNDERNEATH the adaptive top & bottom mist veil)
            int photoTop = Math.round(h * 0.12f);
            int photoH = Math.max(1, Math.round(h * 0.70f));

            Bitmap photoLayer = Bitmap.createBitmap(w, photoH, Bitmap.Config.ARGB_8888);
            Canvas pCanvas = new Canvas(photoLayer);

            float zoom = Math.max(0.6f, Math.min(2.5f, cfg.wpZoom / 100f));
            float baseScale = Math.max((float) w / src.getWidth(), (float) photoH / src.getHeight());
            float scale = baseScale * zoom;
            float sw = src.getWidth() * scale;
            float sh = src.getHeight() * scale;
            float pLeft = (w - sw) / 2f + (w * cfg.wpOffX / 100f);
            float pTop = (photoH - sh) * 0.55f + (photoH * cfg.wpOffY / 100f);
            pCanvas.drawBitmap(src, null, new RectF(pLeft, pTop, pLeft + sw, pTop + sh), smoothPaint);
            src.recycle();

            // Feather top & bottom of the actual photo rectangle inside photoLayer so edges dissolve invisibly
            float visTop = Math.max(0f, pTop);
            float visBot = Math.min(photoH, pTop + sh);
            float visH = Math.max(1f, visBot - visTop);
            float fadeT = Math.min(visH * 0.24f, photoH * 0.22f);
            float fadeB = Math.min(visH * 0.22f, photoH * 0.20f);
            Paint maskPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            maskPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            maskPaint.setShader(new LinearGradient(
                0, visTop, 0, visBot,
                new int[]{
                    Color.argb(0,   0, 0, 0),
                    Color.argb(140, 0, 0, 0),
                    Color.argb(255, 0, 0, 0),
                    Color.argb(255, 0, 0, 0),
                    Color.argb(140, 0, 0, 0),
                    Color.argb(0,   0, 0, 0)
                },
                new float[]{
                    0f,
                    Math.min(0.14f, (fadeT * 0.5f) / visH),
                    Math.min(0.28f, fadeT / visH),
                    Math.max(0.72f, 1f - fadeB / visH),
                    Math.max(0.86f, 1f - (fadeB * 0.5f) / visH),
                    1f
                },
                Shader.TileMode.CLAMP
            ));
            pCanvas.drawRect(0, 0, w, photoH, maskPaint);

            // Also softly feather left/right edges ONLY if user panned/zoomed photo inward past screen edges
            if (pLeft > 2f) {
                Paint leftMask = new Paint(Paint.ANTI_ALIAS_FLAG);
                leftMask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
                leftMask.setShader(new LinearGradient(
                    pLeft, 0, pLeft + Math.min(sw * 0.14f, w * 0.10f), 0,
                    Color.argb(0, 0, 0, 0), Color.argb(255, 0, 0, 0), Shader.TileMode.CLAMP));
                pCanvas.drawRect(0, 0, w, photoH, leftMask);
            }
            if (pLeft + sw < w - 2f) {
                float rEdge = pLeft + sw;
                Paint rightMask = new Paint(Paint.ANTI_ALIAS_FLAG);
                rightMask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
                rightMask.setShader(new LinearGradient(
                    rEdge - Math.min(sw * 0.14f, w * 0.10f), 0, rEdge, 0,
                    Color.argb(255, 0, 0, 0), Color.argb(0, 0, 0, 0), Shader.TileMode.CLAMP));
                pCanvas.drawRect(0, 0, w, photoH, rightMask);
            }

            canvas.drawBitmap(photoLayer, 0, photoTop, smoothPaint);
            photoLayer.recycle();

            // 2. Draw adaptive photo-matched mist veil ALWAYS ON TOP OF the photo so top & bottom edges never peek out
            Paint veilPaint = new Paint();
            veilPaint.setShader(new LinearGradient(
                0, 0, 0, h,
                new int[]{
                    Color.argb(255, Color.red(autoTop), Color.green(autoTop), Color.blue(autoTop)),
                    Color.argb(250, Color.red(autoTop), Color.green(autoTop), Color.blue(autoTop)),
                    Color.argb(180, Color.red(autoTop), Color.green(autoTop), Color.blue(autoTop)),
                    Color.argb(0,   Color.red(autoTop), Color.green(autoTop), Color.blue(autoTop)),
                    Color.argb(0,   Color.red(autoBot), Color.green(autoBot), Color.blue(autoBot)),
                    Color.argb(150, Color.red(autoBot), Color.green(autoBot), Color.blue(autoBot)),
                    Color.argb(248, Color.red(autoBot), Color.green(autoBot), Color.blue(autoBot)),
                    Color.argb(255, Color.red(autoBot), Color.green(autoBot), Color.blue(autoBot))
                },
                new float[]{0f, 0.20f, 0.30f, 0.41f, 0.68f, 0.79f, 0.89f, 1f},
                Shader.TileMode.CLAMP
            ));
            canvas.drawRect(0, 0, w, h, veilPaint);
        } else {
            // Clean neutral luxury silk gradient when no custom photo is set
            Paint silkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            silkPaint.setShader(new LinearGradient(
                0, 0, w * 0.35f, h,
                new int[]{0xFF231320, 0xFF3A182D, 0xFF2A1424, 0xFF190E18},
                new float[]{0f, 0.38f, 0.72f, 1f},
                Shader.TileMode.CLAMP
            ));
            canvas.drawRect(0, 0, w, h, silkPaint);
        }

        // 4. Clean bottom dock cradle with ZERO dark drop shadow
        if (allowDockFromConfig && !"none".equals(cfg.dockStyle)) {
            RectF dockRect = new RectF(w * 0.055f, h * 0.848f, w * 0.945f, h * 0.936f);
            Paint dockFill = new Paint(Paint.ANTI_ALIAS_FLAG);
            int cTop, cBot;
            if ("cream".equals(cfg.dockStyle)) {
                cTop = Color.argb(190, 255, 250, 240);
                cBot = Color.argb(165, 253, 243, 228);
            } else if ("blush".equals(cfg.dockStyle)) {
                cTop = Color.argb(178, 255, 240, 246);
                cBot = Color.argb(150, 252, 228, 238);
            } else {
                // glass
                cTop = Color.argb(155, 255, 255, 255);
                cBot = Color.argb(120, 255, 251, 247);
            }
            dockFill.setShader(new LinearGradient(0, dockRect.top, 0, dockRect.bottom, cTop, cBot, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(dockRect, w * 0.085f, w * 0.085f, dockFill);

            Paint dockBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
            dockBorder.setStyle(Paint.Style.STROKE);
            dockBorder.setStrokeWidth(Math.max(1.5f, w * 0.0025f));
            dockBorder.setColor(Color.argb(195, 255, 255, 255));
            canvas.drawRoundRect(dockRect, w * 0.085f, w * 0.085f, dockBorder);
        }

        // 5. Auto-responsive Lịch Bloc card matching in-app margins across small & large screens (with optional zoom compensation)
        float safeExtra = Math.max(0f, Math.min(0.032f, extraMarginRatio));
        float marginX = w * (0.031f + safeExtra);
        float cardW = Math.min(w - marginX * 2f, h * 0.60f);
        float cardLeft = (w - cardW) * 0.5f;
        float cardTop = Math.max(h * 0.056f, Math.min(h * 0.068f, w * 0.128f));
        float cardH = Math.min(h * 0.375f, Math.max(h * 0.305f, cardW * 0.77f));
        BlocRenderer.drawBlocCard(context, canvas, cardLeft, cardTop, cardW, cardH, true);

        // 6. Subtle top status-bar scrim so One UI white icons (time, signal, battery) stay crisp & legible
        Paint statusScrim = new Paint();
        statusScrim.setShader(new LinearGradient(
            0, 0, 0, h * 0.056f,
            new int[]{Color.argb(115, 30, 28, 28), Color.argb(55, 30, 28, 28), Color.argb(0, 30, 28, 28)},
            new float[]{0f, 0.62f, 1f},
            Shader.TileMode.CLAMP
        ));
        canvas.drawRect(0, 0, w, h * 0.056f, statusScrim);
    }

    @Override
    public Engine onCreateEngine() {
        return new FamilyCalendarEngine();
    }

    private class FamilyCalendarEngine extends Engine {
        private long lastWeatherFetchMs = 0L;
        private float currentZoom = 0f;
        private SharedPreferences.OnSharedPreferenceChangeListener prefListener;
        private BroadcastReceiver dateTickReceiver;
        private float downX = -1f, downY = -1f;
        private long downTimeMs = 0L;
        private final RectF lastWeatherTapRect = new RectF();

        @Override
        public void onTouchEvent(MotionEvent event) {
            super.onTouchEvent(event);
            if (event == null) return;
            int act = event.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN) {
                downX = event.getX();
                downY = event.getY();
                downTimeMs = System.currentTimeMillis();
            } else if (act == MotionEvent.ACTION_UP) {
                float dx = Math.abs(event.getX() - downX);
                float dy = Math.abs(event.getY() - downY);
                long dt = System.currentTimeMillis() - downTimeMs;
                if (dx < 40f && dy < 40f && dt < 450L && lastWeatherTapRect.contains(event.getX(), event.getY())) {
                    try {
                        Intent i = new Intent(LichWallpaperService.this, MainActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                        i.putExtra("open_tab", "weather");
                        startActivity(i);
                    } catch (Exception ignored) {}
                }
            }
        }

        @Override
        public void onZoomChanged(float zoom) {
            super.onZoomChanged(zoom);
            if (Math.abs(zoom - currentZoom) > 0.01f) {
                currentZoom = Math.max(0f, Math.min(1f, zoom));
                drawFrame();
            }
        }

        @Override
        public void onCreate(SurfaceHolder surfaceHolder) {
            super.onCreate(surfaceHolder);
            setTouchEventsEnabled(true);
            prefListener = (sp, key) -> drawFrame();
            getSharedPreferences("lich_prefs", MODE_PRIVATE).registerOnSharedPreferenceChangeListener(prefListener);

            dateTickReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context ctx, Intent intent) {
                    drawFrame();
                    refreshWeatherIfNeeded();
                }
            };
            IntentFilter f = new IntentFilter();
            f.addAction(Intent.ACTION_DATE_CHANGED);
            f.addAction(Intent.ACTION_TIME_CHANGED);
            f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
            f.addAction(Intent.ACTION_USER_PRESENT);
            f.addAction(Intent.ACTION_SCREEN_ON);
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                registerReceiver(dateTickReceiver, f, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(dateTickReceiver, f);
            }
            WallpaperAutoUpdateReceiver.scheduleNextUpdates(LichWallpaperService.this);
        }

        @Override
        public void onDestroy() {
            if (prefListener != null) {
                getSharedPreferences("lich_prefs", MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(prefListener);
            }
            if (dateTickReceiver != null) {
                try { unregisterReceiver(dateTickReceiver); } catch (Exception ignored) {}
                dateTickReceiver = null;
            }
            super.onDestroy();
        }

        @Override
        public void onSurfaceCreated(SurfaceHolder holder) {
            super.onSurfaceCreated(holder);
            drawFrame();
            refreshWeatherIfNeeded();
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            drawFrame();
        }

        @Override
        public void onVisibilityChanged(boolean visible) {
            super.onVisibilityChanged(visible);
            if (visible) {
                drawFrame();
                refreshWeatherIfNeeded();
            }
        }

        private void refreshWeatherIfNeeded() {
            long now = System.currentTimeMillis();
            long intervalMs = Math.max(15, getSharedPreferences("lich_prefs", MODE_PRIVATE).getInt("weather_interval_min", 30)) * 60L * 1000L;
            if (now - lastWeatherFetchMs > intervalMs) {
                lastWeatherFetchMs = now;
                Executors.newSingleThreadExecutor().execute(() -> {
                    WeatherHelper.fetchAndCache(LichWallpaperService.this);
                    drawFrame();
                });
            }
        }

        private void drawFrame() {
            SurfaceHolder holder = getSurfaceHolder();
            Canvas canvas = null;
            try {
                canvas = holder.lockCanvas();
                if (canvas != null) {
                    int cw = canvas.getWidth();
                    int ch = canvas.getHeight();
                    float extra = Math.max(0f, Math.min(0.032f, currentZoom * 0.018f));
                    float mX = cw * (0.031f + extra);
                    float cW = Math.min(cw - mX * 2f, ch * 0.60f);
                    float cL = (cw - cW) * 0.5f;
                    float cT = Math.max(ch * 0.056f, Math.min(ch * 0.068f, cw * 0.128f));
                    float cH = Math.min(ch * 0.375f, Math.max(ch * 0.305f, cW * 0.77f));
                    lastWeatherTapRect.set(cL, cT + cH * 0.70f, cL + cW, cT + cH * 1.02f);
                    renderWallpaperFrame(LichWallpaperService.this, canvas, cw, ch, true, currentZoom * 0.018f);
                }
            } finally {
                if (canvas != null) {
                    holder.unlockCanvasAndPost(canvas);
                }
            }
        }
    }
}
