package vn.lich.s24u;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import java.util.Calendar;

public class DayIconUpdater {
    public static void updateTodayIcon(Context context) {
        try {
            int today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH);
            PackageManager pm = context.getPackageManager();
            String pkg = context.getPackageName();
            for (int d = 1; d <= 31; d++) {
                ComponentName cn = new ComponentName(pkg, pkg + ".Day" + d);
                int targetState = (d == today)
                        ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                        : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
                if (pm.getComponentEnabledSetting(cn) != targetState) {
                    pm.setComponentEnabledSetting(cn, targetState, PackageManager.DONT_KILL_APP);
                }
            }
        } catch (Exception ignored) {
        }
    }
}
