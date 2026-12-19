package com.apillc.swedegate;
import android.content.*;
import com.apillc.swedegate.core.Rules;
import com.google.android.gms.location.*;

public class ArrivalReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent intent) {
        if (!Arrival.ACTION.equals(intent.getAction())) return;
        SharedPreferences p = Arrival.prefs(c);
        if (!p.getBoolean("enabled", false)) return;
        GeofencingEvent e = GeofencingEvent.fromIntent(intent);
        if (e == null || e.hasError() || e.getGeofenceTransition() != Geofence.GEOFENCE_TRANSITION_ENTER ||
           e.getTriggeringGeofences() == null || e.getTriggeringGeofences().stream().noneMatch(g -> g.getRequestId().equals("home_gate"))) return;
        long now = System.currentTimeMillis();
        if (!Rules.canNotify(now, p.getLong("last", 0))) return;
        if (Arrival.gateIntent(c) == null || !Arrival.notificationsAllowed(c)) return;
        Arrival.notifyUser(c, true);
        p.edit().putLong("last", now).apply();
    }
}
