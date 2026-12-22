package vn.lich.s24u;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

public class StyleConfig {
    public String theme = "rose";       // rose, amber, sky, emerald, slate
    public String bgTone = "cream";     // cream, blush, sky, sage, warm
    public String dockStyle = "none";   // none, glass, cream, blush
    public int glassOpacity = 94;       // 20..100
    public boolean showCanChi = true;
    public int wpOffX = 0;              // -60..60 (% of width)
    public int wpOffY = 0;              // -60..60 (% of height)
    public int wpZoom = 100;            // 60..250 (%)

    public static StyleConfig load(Context context) {
        SharedPreferences p = context.getSharedPreferences("lich_prefs", Context.MODE_PRIVATE);
        StyleConfig c = new StyleConfig();
        c.theme = p.getString("cfg_theme", "rose");
        c.bgTone = p.getString("cfg_bg_tone", "cream");
        c.dockStyle = p.getString("cfg_dock_style", "none");
        c.glassOpacity = Math.max(20, Math.min(100, p.getInt("cfg_glass_opacity", 94)));
        c.showCanChi = p.getBoolean("cfg_show_canchi", true);
        c.wpOffX = Math.max(-60, Math.min(60, p.getInt("cfg_wp_off_x", 0)));
        c.wpOffY = Math.max(-60, Math.min(60, p.getInt("cfg_wp_off_y", 0)));
        c.wpZoom = Math.max(60, Math.min(250, p.getInt("cfg_wp_zoom", 100)));
        return c;
    }

    public static void save(Context context, String theme, String bgTone, String dockStyle, int glassOpacity, boolean showCanChi) {
        SharedPreferences.Editor ed = context.getSharedPreferences("lich_prefs", Context.MODE_PRIVATE).edit();
        ed.putString("cfg_theme", theme != null ? theme : "rose");
        ed.putString("cfg_bg_tone", bgTone != null ? bgTone : "cream");
        ed.putString("cfg_dock_style", dockStyle != null ? dockStyle : "none");
        ed.putInt("cfg_glass_opacity", Math.max(20, Math.min(100, glassOpacity)));
        ed.putBoolean("cfg_show_canchi", showCanChi);
        ed.putLong("cfg_updated_at", System.currentTimeMillis());
        ed.apply();
    }

    public static void saveWallpaperPosition(Context context, int offX, int offY, int zoom) {
        SharedPreferences.Editor ed = context.getSharedPreferences("lich_prefs", Context.MODE_PRIVATE).edit();
        ed.putInt("cfg_wp_off_x", Math.max(-60, Math.min(60, offX)));
        ed.putInt("cfg_wp_off_y", Math.max(-60, Math.min(60, offY)));
        ed.putInt("cfg_wp_zoom", Math.max(60, Math.min(250, zoom)));
        ed.putLong("cfg_updated_at", System.currentTimeMillis());
        ed.apply();
    }

    public int headerStartColor() {
        switch (theme) {
            case "amber":   return Color.rgb(245, 158, 11);
            case "sky":     return Color.rgb(14, 165, 233);
            case "emerald": return Color.rgb(16, 185, 129);
            case "slate":   return Color.rgb(71, 85, 105);
            default:        return Color.rgb(236, 72, 153);
        }
    }

    public int headerEndColor() {
        switch (theme) {
            case "amber":   return Color.rgb(180, 83, 9);
            case "sky":     return Color.rgb(3, 105, 161);
            case "emerald": return Color.rgb(4, 120, 87);
            case "slate":   return Color.rgb(30, 41, 59);
            default:        return Color.rgb(157, 23, 77);
        }
    }

    public int accentColor() {
        switch (theme) {
            case "amber":   return Color.parseColor("#D97706");
            case "sky":     return Color.parseColor("#0284C7");
            case "emerald": return Color.parseColor("#059669");
            case "slate":   return Color.parseColor("#334155");
            default:        return Color.parseColor("#DB2777");
        }
    }

    public int baseBgColor() {
        switch (bgTone) {
            case "blush": return Color.parseColor("#FDF2F6");
            case "sky":   return Color.parseColor("#F0F8FF");
            case "sage":  return Color.parseColor("#F2F9F4");
            case "warm":  return Color.parseColor("#FFF8ED");
            default:      return Color.parseColor("#FDF8F5");
        }
    }

    public int veilTopRgb() {
        switch (bgTone) {
            case "blush": return Color.rgb(255, 238, 245);
            case "sky":   return Color.rgb(235, 246, 255);
            case "sage":  return Color.rgb(236, 249, 240);
            case "warm":  return Color.rgb(255, 246, 228);
            default:      return Color.rgb(255, 248, 251);
        }
    }

    public int veilBottomRgb() {
        switch (bgTone) {
            case "blush": return Color.rgb(254, 242, 247);
            case "sky":   return Color.rgb(240, 248, 255);
            case "sage":  return Color.rgb(242, 250, 244);
            case "warm":  return Color.rgb(255, 248, 235);
            default:      return Color.rgb(253, 248, 244);
        }
    }
}
