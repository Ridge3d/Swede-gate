package com.apillc.swedegate;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import com.apillc.swedegate.core.Rules;
import com.google.android.gms.location.*;
import com.google.android.gms.tasks.Task;

final class Arrival {
    static final String PREF = "gate_settings";
    static final String CHANNEL = "gate_arrival";
    static final String ACTION = "com.apillc.swedegate.ARRIVAL";
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREF, 0); }
    static boolean locationAllowed(Context c) {
        return c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED &&
            c.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }
    static boolean notificationsAllowed(Context c) {
        NotificationManager n = c.getSystemService(NotificationManager.class);
        n.createNotificationChannel(new NotificationChannel(CHANNEL, "Gate arrival and watch requests", NotificationManager.IMPORTANCE_HIGH));
        NotificationChannel ch = n.getNotificationChannel(CHANNEL);
        return n.areNotificationsEnabled() && ch.getImportance() != NotificationManager.IMPORTANCE_NONE &&
            (Build.VERSION.SDK_INT < 33 || c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED);
    }
    static Intent gateIntent(Context c) {
        return c.getPackageManager().getLaunchIntentForPackage(Rules.GATEWISE_PACKAGE);
    }
    static PendingIntent fenceIntent(Context c) {
        return PendingIntent.getBroadcast(c, 10,
            new Intent(c, ArrivalReceiver.class).setAction(ACTION),
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
    }
    @android.annotation.SuppressLint("MissingPermission")
    static Task<Void> register(Context c, double lat, double lng, int feet) {
        if (!Rules.valid(lat, lng, feet) || !locationAllowed(c)) throw new IllegalStateException("Enable precise and background location first.");
        Geofence f = new Geofence.Builder().setRequestId("home_gate")
            .setCircularRegion(lat, lng, Rules.meters(feet))
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
            .setExpirationDuration(Geofence.NEVER_EXPIRE).setNotificationResponsiveness(10000).build();
        GeofencingRequest r = new GeofencingRequest.Builder().setInitialTrigger(0).addGeofence(f).build();
        return LocationServices.getGeofencingClient(c).addGeofences(r, fenceIntent(c));
    }
    static Task<Void> remove(Context c) { return LocationServices.getGeofencingClient(c).removeGeofences(fenceIntent(c)); }
    static String notifyUser(Context c, boolean arrival) {
        Intent gate = gateIntent(c);
        if (gate == null) return "Gatewise is not installed on the phone.";
        if (!notificationsAllowed(c)) return "Enable phone notifications for Swede Gate.";
        PendingIntent launch = PendingIntent.getActivity(c, 11, gate, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification alert = new Notification.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.gate_icon)
            .setContentTitle(arrival ? "Approaching your gate" : "Gatewise ready on your phone")
            .setContentText("When safely stopped, tap to open Gatewise. No gate command sent.")
            .setStyle(new Notification.BigTextStyle().bigText("When safely stopped, tap on your phone to open Gatewise and confirm access. No gate command sent."))
            .setContentIntent(launch).setAutoCancel(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(c, R.drawable.gate_icon), "Open Gatewise on phone", launch).build())
            .build();
        c.getSystemService(NotificationManager.class).notify(arrival ? 101 : 102, alert);
        return "Phone notification ready. Open Gatewise when safely stopped.";
    }
}
