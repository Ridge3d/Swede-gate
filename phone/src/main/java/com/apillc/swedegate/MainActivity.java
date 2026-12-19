package com.apillc.swedegate;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.*;
import android.net.Uri;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import com.apillc.swedegate.core.Rules;
import com.google.android.gms.location.*;
import com.google.android.gms.tasks.CancellationTokenSource;

public class MainActivity extends Activity {
    EditText lat, lng, feet;
    TextView status;
    Button arm, disarm, locate;
    boolean busy;
    final int red = Color.rgb(183, 28, 28);
    SharedPreferences p;
    CancellationTokenSource locationToken;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        p = Arrival.prefs(this);
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(24), dp(24), dp(24));
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets sys = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(dp(24)+sys.left, dp(24)+sys.top, dp(24)+sys.right, dp(24)+sys.bottom);
            return insets;
        });
        scroll.addView(root);
        setContentView(scroll);
        TextView brand = text(root, "SWEDE GATE", 12, 0xffff7772);
        brand.setLetterSpacing(.16f);
        text(root, "Your gate, within reach.", 29, Color.WHITE);
        text(root, "When you arrive, get a wrist notification. Gatewise still handles authentication and opening.", 16, 0xffc9c9cc);
        status = text(root, "", 17, 0xfff8f8fa);
        label(root, "Entrance latitude"); lat = input(root, p.getString("lat", ""), true);
        label(root, "Entrance longitude"); lng = input(root, p.getString("lng", ""), true);
        locate = button(root, "Use current location (while parked)", false, v -> getLocation());
        label(root, "Arrival radius (350–2000 feet)"); feet = input(root, ""+p.getInt("feet", Rules.DEFAULT_FEET), false);
        text(root, "GPS alerts may arrive late or not at all. Keep your normal gate access available.", 14, 0xffbbbbbf);
        button(root, "Grant location permissions", false, v -> grantLocation());
        button(root, "Allow notifications", false, v -> grantNotifications());
        arm = button(root, "Enable arrival alerts", true, v -> enable());
        disarm = button(root, "Disable arrival alerts", false, v -> disable());
        button(root, "Test notification", false, v -> show(Arrival.notifyUser(this, true)));
        button(root, "Open Gatewise", false, v -> {
            Intent i = Arrival.gateIntent(this);
            if (i == null) show("Install the official Gatewise app first."); else startActivity(i);
        });
        text(root, "WATCH SETUP", 13, 0xffff7772);
        text(root, "Install the companion watch app. Enable Swede Gate notifications in Galaxy Wearable. Set Settings → Advanced features → Customize buttons → Home key double press to Swede Gate.", 15, 0xffdddddf);
        text(root, "© 2026 API LLC · Private test build", 12, 0xff99999c);
        refresh();
    }
    int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    TextView text(LinearLayout r, String value, int size, int color) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2);
        lp.bottomMargin=dp(12); r.addView(t, lp); return t;
    }
    void label(LinearLayout r,String value) { text(r,value,14,0xffdddddf); }
    EditText input(LinearLayout r, String value, boolean decimal) {
        EditText e = new EditText(this); e.setSingleLine(true);
        e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | (decimal ? android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED : 0));
        e.setText(value); e.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=dp(12); r.addView(e,lp); return e;
    }
    Button button(LinearLayout r,String s,boolean primary, View.OnClickListener handler) {
        Button b = new Button(this); b.setText(s); b.setAllCaps(false); b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(primary ? red : 0xff303035)); b.setOnClickListener(handler);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=dp(8); r.addView(b,lp); return b;
    }
    void show(String s) { status.setText(s); }
    void refresh() {
        boolean enabled=p.getBoolean("enabled",false);
        boolean permitted=Arrival.locationAllowed(this) && Arrival.notificationsAllowed(this);
        show(enabled ? (permitted ? "Arrival alerts enabled" : "Alerts need permission") : "Arrival alerts off");
        arm.setEnabled(!busy); disarm.setEnabled(!busy && enabled); locate.setEnabled(!busy && locationToken==null);
    }
    @Override protected void onResume(){ super.onResume(); if(status!=null)refresh(); }
    void grantLocation() {
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},20);
        } else if(checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION)!=PackageManager.PERMISSION_GRANTED) {
            new android.app.AlertDialog.Builder(this)
                .setTitle("Arrival alerts while app is closed")
                .setMessage("Swede Gate uses your saved entrance and background location only to notify you near the gate. Coordinates stay in app storage. Select Allow all the time in app permissions, or leave alerts off.")
                .setPositiveButton("Open settings",(d,w)->openSettings()).setNegativeButton("Cancel",null).show();
        } else show("Precise and background location allowed.");
    }
    void openSettings(){ startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:"+getPackageName()))); }
    void grantNotifications(){
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},21);
        else if(!Arrival.notificationsAllowed(this)) startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
        else show("Notifications allowed.");
    }
    @android.annotation.SuppressLint("MissingPermission")
    void getLocation() {
        if(locationToken!=null)return;
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED) {grantLocation();return;}
        locate.setEnabled(false); show("Finding current location…");
        locationToken=new CancellationTokenSource();
        CurrentLocationRequest req = new CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY).setMaxUpdateAgeMillis(0).setDurationMillis(20000).build();
        try {
            LocationServices.getFusedLocationProviderClient(this).getCurrentLocation(req,locationToken.getToken()).addOnCompleteListener(this,t->{
                locationToken=null; locate.setEnabled(!busy);
                android.location.Location l=t.isSuccessful()?t.getResult():null;
                if(l==null || !l.hasAccuracy() || l.getAccuracy()>50){show("No sufficiently accurate fix. Try again outside or enter coordinates.");return;}
                lat.setText(Double.toString(l.getLatitude()));lng.setText(Double.toString(l.getLongitude()));
                show("Location found. Check that you are at the entrance, then enable alerts.");
            });
        } catch(SecurityException e){locationToken=null;locate.setEnabled(true);show("Location permission required.");}
    }
    void enable(){
        double a,b; int f;
        try {a=Double.parseDouble(lat.getText().toString());b=Double.parseDouble(lng.getText().toString());f=Integer.parseInt(feet.getText().toString());}
        catch(NumberFormatException e){show("Enter valid entrance coordinates and radius.");return;}
        if(!Rules.valid(a,b,f)){show("Check coordinates and enter 350–2000 feet.");return;}
        if(!Arrival.locationAllowed(this)){show("Allow precise and background location first.");return;}
        if(!Arrival.notificationsAllowed(this)){show("Enable notifications first.");return;}
        if(Arrival.gateIntent(this)==null){show("Install Gatewise first.");return;}
        busy=true;refresh(); show("Registering arrival alert…");
        try{
            Arrival.register(this,a,b,f).addOnCompleteListener(t->{
                busy=false;
                if(t.isSuccessful()) {
                    p.edit().putString("lat",Double.toString(a)).putString("lng",Double.toString(b)).putInt("feet",f).putBoolean("enabled",true).remove("last").apply();
                    refresh();show("Arrival alerts enabled. Leave and re-enter the zone to test.");
                }else{refresh();show("Registration failed. Previous settings were not changed.");}
            });
        }catch(RuntimeException e){busy=false;refresh();show("Could not register arrival alert.");}
    }
    void disable(){
        p.edit().putBoolean("enabled",false).remove("last").apply();
        busy=true;refresh();Arrival.remove(this).addOnCompleteListener(t->{busy=false;refresh();show(t.isSuccessful()?"Arrival alerts off":"Alerts disabled locally; geofence cleanup could not be confirmed.");});
    }
    @Override protected void onDestroy(){if(locationToken!=null)locationToken.cancel();super.onDestroy();}
}
