package vn.lich.s24u;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;

public class NoteAlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String id = intent.getStringExtra("note_id");
        String text = intent.getStringExtra("note_text");
        String tag = intent.getStringExtra("note_tag");
        String time = intent.getStringExtra("note_time");

        if (id == null) id = "note-default";
        if (text == null || text.trim().isEmpty()) return;

        PowerManager.WakeLock wl = null;
        try {
            PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            if (pm != null) {
                wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "lich:note_alarm");
                wl.acquire(4000L);
            }
        } catch (Exception ignored) {}

        try {
            NoteReminderHelper.showNotification(context, id, text, tag, time);
            NoteReminderHelper.rescheduleTomorrowIfStillActive(context, id);
        } finally {
            if (wl != null && wl.isHeld()) {
                try { wl.release(); } catch (Exception ignored) {}
            }
        }
    }
}
