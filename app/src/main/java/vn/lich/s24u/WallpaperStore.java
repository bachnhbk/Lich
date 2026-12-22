package vn.lich.s24u;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.Base64;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class WallpaperStore {
    private static final String FILE_NAME = "custom_wallpaper_orig";
    private static final String PREF_KEY_TS = "custom_wp_ts";

    public static File getCustomFile(Context context) {
        return new File(context.getFilesDir(), FILE_NAME);
    }

    public static boolean hasCustomWallpaper(Context context) {
        File f = getCustomFile(context);
        return f.exists() && f.length() > 0;
    }

    public static String getCustomWallpaperUriString(Context context) {
        if (!hasCustomWallpaper(context)) return "";
        long ts = context.getSharedPreferences("lich_prefs", Context.MODE_PRIVATE).getLong(PREF_KEY_TS, 0L);
        return Uri.fromFile(getCustomFile(context)).toString() + "?t=" + ts;
    }

    public static boolean saveOriginalFromUri(Context context, Uri uri) {
        if (uri == null) return false;
        File tmp = new File(context.getFilesDir(), FILE_NAME + ".tmp");
        File target = getCustomFile(context);
        try (InputStream in = context.getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(tmp)) {
            if (in == null) return false;
            byte[] buf = new byte[16384];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
            out.flush();
        } catch (Exception e) {
            if (tmp.exists()) tmp.delete();
            return false;
        }

        if (tmp.length() == 0) {
            tmp.delete();
            return false;
        }
        if (target.exists()) target.delete();
        boolean ok = tmp.renameTo(target);
        if (ok) {
            SharedPreferences.Editor ed = context.getSharedPreferences("lich_prefs", Context.MODE_PRIVATE).edit();
            ed.putLong(PREF_KEY_TS, System.currentTimeMillis());
            ed.apply();
        }
        return ok;
    }

    public static void clearCustomWallpaper(Context context) {
        File f = getCustomFile(context);
        if (f.exists()) f.delete();
        SharedPreferences.Editor ed = context.getSharedPreferences("lich_prefs", Context.MODE_PRIVATE).edit();
        ed.putLong(PREF_KEY_TS, 0L);
        ed.apply();
    }

    private static int calculateInSampleSize(int rawW, int rawH, int reqW, int reqH) {
        int maxAllowed = Math.max(3200, Math.max(reqW, reqH) * 2);
        int inSampleSize = 1;
        while ((rawW / inSampleSize) > maxAllowed || (rawH / inSampleSize) > maxAllowed) {
            inSampleSize *= 2;
        }
        return Math.max(1, inSampleSize);
    }

    private static Bitmap applyExifOrientation(Bitmap src, File file) {
        try {
            ExifInterface exif = new ExifInterface(file.getAbsolutePath());
            int orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            Matrix m = new Matrix();
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    m.postRotate(90f);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    m.postRotate(180f);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    m.postRotate(270f);
                    break;
                case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                    m.preScale(-1f, 1f);
                    break;
                case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                    m.preScale(1f, -1f);
                    break;
                case ExifInterface.ORIENTATION_TRANSPOSE:
                    m.postRotate(90f);
                    m.preScale(-1f, 1f);
                    break;
                case ExifInterface.ORIENTATION_TRANSVERSE:
                    m.postRotate(270f);
                    m.preScale(-1f, 1f);
                    break;
                default:
                    return src;
            }
            Bitmap rotated = Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), m, true);
            if (rotated != src) src.recycle();
            return rotated;
        } catch (Exception ignored) {
            return src;
        }
    }

    public static Bitmap loadSharpWallpaperBitmap(Context context, int targetW, int targetH) {
        File custom = getCustomFile(context);
        if (custom.exists() && custom.length() > 0) {
            try {
                BitmapFactory.Options bounds = new BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(custom.getAbsolutePath(), bounds);

                BitmapFactory.Options opts = new BitmapFactory.Options();
                opts.inScaled = false;
                opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
                opts.inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, targetW, targetH);

                Bitmap bm = BitmapFactory.decodeFile(custom.getAbsolutePath(), opts);
                if (bm != null) {
                    return applyExifOrientation(bm, custom);
                }
            } catch (OutOfMemoryError | Exception ignored) {
            }
        }

        // No default family photo: return null so LichWallpaperService renders a clean neutral silk backdrop
        return null;
    }

    public static String getCustomWallpaperPreviewDataUri(Context context) {
        if (!hasCustomWallpaper(context)) return "";
        try {
            Bitmap bmp = loadSharpWallpaperBitmap(context, 1080, 1920);
            if (bmp == null) return "";
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.JPEG, 86, baos);
            bmp.recycle();
            String b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);
            return "data:image/jpeg;base64," + b64;
        } catch (Exception e) {
            return "";
        }
    }
}
