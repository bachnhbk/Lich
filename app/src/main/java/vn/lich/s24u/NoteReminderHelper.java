package vn.lich.s24u;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;

public class NoteReminderHelper {
    public static final String CHANNEL_ID = "lich_note_reminders";
    public static final String ACTION_NOTE_ALARM = "vn.lich.s24u.ACTION_NOTE_ALARM";
    private static final String PREF_NOTES_JSON = "notes_json";
    private static final String PREF_ALARM_CODES = "scheduled_note_codes";

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel existing = nm.getNotificationChannel(CHANNEL_ID);
            if (existing != null) return;
            NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID,
                "Nhắc việc & Ghi chú Lịch",
                NotificationManager.IMPORTANCE_HIGH
            );
            ch.setDescription("Thông báo đúng giờ hẹn từ ứng dụng Lịch, hiển thị trên màn hình khóa");
            ch.enableLights(true);
            ch.enableVibration(true);
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(ch);
        }
    }

    public static int requestCodeForId(String id) {
        String safe = (id != null && !id.isEmpty()) ? id : "default";
        return 7000 + Math.abs(safe.hashCode() % 9000);
    }

    private static void cancelAllScheduled(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("lich_prefs", Context.MODE_PRIVATE);
        Set<String> oldCodes = prefs.getStringSet(PREF_ALARM_CODES, new HashSet<>());
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am != null && oldCodes != null) {
            for (String codeStr : oldCodes) {
                try {
                    int code = Integer.parseInt(codeStr);
                    Intent i = new Intent(context, NoteAlarmReceiver.class);
                    i.setAction(ACTION_NOTE_ALARM);
                    PendingIntent pi = PendingIntent.getBroadcast(
                        context, code, i, PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
                    );
                    if (pi != null) {
                        am.cancel(pi);
                        pi.cancel();
                    }
                } catch (Exception ignored) {}
            }
        }
        prefs.edit().remove(PREF_ALARM_CODES).apply();
    }

    public static void syncAndScheduleAll(Context context, String notesJson) {
        ensureChannel(context);
        SharedPreferences prefs = context.getSharedPreferences("lich_prefs", Context.MODE_PRIVATE);
        if (notesJson != null) {
            prefs.edit().putString(PREF_NOTES_JSON, notesJson).apply();
        } else {
            notesJson = prefs.getString(PREF_NOTES_JSON, "[]");
        }

        cancelAllScheduled(context);

        Set<String> newCodes = new HashSet<>();
        try {
            JSONArray arr = new JSONArray(notesJson);
            for (int idx = 0; idx < arr.length(); idx++) {
                JSONObject o = arr.optJSONObject(idx);
                if (o == null) continue;
                boolean active = o.optBoolean("active", true);
                if (!active) continue;
                String id = o.optString("id", "n-" + idx);
                String text = o.optString("text", "").trim();
                String tag = o.optString("tag", "📌");
                String time = o.optString("time", "").trim();
                if (text.isEmpty() || !time.matches("^\\d{1,2}:\\d{2}$")) continue;

                boolean scheduled = scheduleSingleNote(context, id, text, tag, time, false);
                if (scheduled) {
                    newCodes.add(String.valueOf(requestCodeForId(id)));
                }
            }
        } catch (Exception ignored) {}

        prefs.edit().putStringSet(PREF_ALARM_CODES, newCodes).apply();
    }

    public static boolean scheduleSingleNote(Context context, String id, String text, String tag, String time, boolean forceTomorrow) {
        try {
            String[] parts = time.split(":");
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);
            if (hour < 0 || hour > 23 || minute < 0 || minute > 59) return false;

            Calendar target = Calendar.getInstance();
            target.set(Calendar.HOUR_OF_DAY, hour);
            target.set(Calendar.MINUTE, minute);
            target.set(Calendar.SECOND, 0);
            target.set(Calendar.MILLISECOND, 0);

            long now = System.currentTimeMillis();
            if (forceTomorrow || target.getTimeInMillis() <= now + 5000L) {
                target.add(Calendar.DAY_OF_YEAR, 1);
            }

            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return false;

            int reqCode = requestCodeForId(id);
            Intent intent = new Intent(context, NoteAlarmReceiver.class);
            intent.setAction(ACTION_NOTE_ALARM);
            intent.putExtra("note_id", id);
            intent.putExtra("note_text", text);
            intent.putExtra("note_tag", tag != null ? tag : "📌");
            intent.putExtra("note_time", time);

            PendingIntent pi = PendingIntent.getBroadcast(
                context, reqCode, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            long triggerAt = target.getTimeInMillis();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (am.canScheduleExactAlarms()) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            }
            return true;
        } catch (SecurityException se) {
            try {
                AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
                if (am == null) return false;
                String[] parts = time.split(":");
                Calendar target = Calendar.getInstance();
                target.set(Calendar.HOUR_OF_DAY, Integer.parseInt(parts[0]));
                target.set(Calendar.MINUTE, Integer.parseInt(parts[1]));
                target.set(Calendar.SECOND, 0);
                target.set(Calendar.MILLISECOND, 0);
                if (forceTomorrow || target.getTimeInMillis() <= System.currentTimeMillis() + 5000L) {
                    target.add(Calendar.DAY_OF_YEAR, 1);
                }
                int reqCode = requestCodeForId(id);
                Intent intent = new Intent(context, NoteAlarmReceiver.class);
                intent.setAction(ACTION_NOTE_ALARM);
                intent.putExtra("note_id", id);
                intent.putExtra("note_text", text);
                intent.putExtra("note_tag", tag != null ? tag : "📌");
                intent.putExtra("note_time", time);
                PendingIntent pi = PendingIntent.getBroadcast(
                    context, reqCode, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.getTimeInMillis(), pi);
                return true;
            } catch (Exception ignored) {
                return false;
            }
        } catch (Exception ignored) {
            return false;
        }
    }

    public static void rescheduleAfterBoot(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("lich_prefs", Context.MODE_PRIVATE);
        String saved = prefs.getString(PREF_NOTES_JSON, "[]");
        syncAndScheduleAll(context, saved);
    }

    public static void showNotification(Context context, String id, String text, String tag, String time) {
        ensureChannel(context);
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentPi = PendingIntent.getActivity(
            context, requestCodeForId(id), openIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String safeTag = (tag != null && !tag.isEmpty()) ? tag : "📌";
        String title = safeTag + " Nhắc việc" + (time != null && !time.isEmpty() ? " • " + time : "");

        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(context, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(context);
            builder.setPriority(Notification.PRIORITY_HIGH);
        }

        builder.setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(new Notification.BigTextStyle().bigText(text))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setDefaults(Notification.DEFAULT_ALL)
            .setContentIntent(contentPi);

        int notifId = 8000 + Math.abs((id != null ? id : "n").hashCode() % 10000);
        try {
            nm.notify(notifId, builder.build());
        } catch (SecurityException ignored) {}
    }

    public static void rescheduleTomorrowIfStillActive(Context context, String id) {
        try {
            SharedPreferences prefs = context.getSharedPreferences("lich_prefs", Context.MODE_PRIVATE);
            String raw = prefs.getString(PREF_NOTES_JSON, "[]");
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                if (id.equals(o.optString("id", "")) && o.optBoolean("active", true)) {
                    String text = o.optString("text", "").trim();
                    String tag = o.optString("tag", "📌");
                    String time = o.optString("time", "").trim();
                    if (!text.isEmpty() && time.matches("^\\d{1,2}:\\d{2}$")) {
                        scheduleSingleNote(context, id, text, tag, time, true);
                    }
                    break;
                }
            }
        } catch (Exception ignored) {}
    }
}
