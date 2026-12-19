package com.apillc.swedegate;
import android.content.*;
public class RestoreReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()) && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction())) return;
        SharedPreferences p = Arrival.prefs(c);
        if (!p.getBoolean("enabled", false)) return;
        if (!Arrival.locationAllowed(c)) { p.edit().putBoolean("enabled", false).apply(); return; }
        final PendingResult result = goAsync();
        try {
            Arrival.register(c, Double.parseDouble(p.getString("lat", "")), Double.parseDouble(p.getString("lng", "")), p.getInt("feet", 500))
                .addOnCompleteListener(t -> { if (!t.isSuccessful()) p.edit().putBoolean("enabled", false).apply(); result.finish(); });
        } catch (RuntimeException e) { p.edit().putBoolean("enabled", false).apply(); result.finish(); }
    }
}
