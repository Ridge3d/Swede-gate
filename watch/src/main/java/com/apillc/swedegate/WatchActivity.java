package com.apillc.swedegate;

import android.app.Activity;
import android.os.*;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
import android.content.res.ColorStateList;
import com.apillc.swedegate.core.Rules;
import com.google.android.gms.wearable.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class WatchActivity extends Activity implements MessageClient.OnMessageReceivedListener {
    private final Handler handler=new Handler(Looper.getMainLooper());
    TextView status;
    Button action;
    String pending, target;
    boolean active;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout content=new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER);
        int width=getResources().getDisplayMetrics().widthPixels;
        content.setPadding((int)(width*.13),dp(19),(int)(width*.13),dp(19));
        TextView title=new TextView(this);
        title.setText("SWEDE GATE");title.setTextColor(0xffff8a80);title.setTextSize(13);title.setGravity(Gravity.CENTER);
        content.addView(title);
        action=new Button(this);
        action.setText("PREPARE GATE");action.setAllCaps(false);action.setTextSize(16);action.setTextColor(Color.WHITE);
        action.setBackgroundTintList(ColorStateList.valueOf(0xffb71c1c));
        LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,dp(60));ap.topMargin=dp(8);ap.bottomMargin=dp(8);content.addView(action,ap);
        action.setOnClickListener(v->send());
        status=new TextView(this);status.setTextSize(13);status.setGravity(Gravity.CENTER);status.setTextColor(0xffeeeeee);
        status.setText("Tap when stopped. Opens a phone notification, not the gate.");
        content.addView(status,new LinearLayout.LayoutParams(-1,-2));
        scroll.addView(content);setContentView(scroll);
    }
    int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    @Override protected void onStart(){super.onStart();active=true;action.setEnabled(false);
        Wearable.getMessageClient(this).addListener(this).addOnCompleteListener(t->{if(active){action.setEnabled(t.isSuccessful());if(!t.isSuccessful())status.setText("Watch communication unavailable.");}});
    }
    @Override protected void onStop(){active=false;pending=null;target=null;handler.removeCallbacksAndMessages(null);Wearable.getMessageClient(this).removeListener(this);super.onStop();}
    void send(){
        if(!active || pending!=null)return;
        final String id=UUID.randomUUID().toString();pending=id;action.setEnabled(false);status.setText("Contacting phone…");
        handler.postDelayed(()->{if(id.equals(pending))finishRequest("No phone response. Check connection and app.");},12000);
        Wearable.getNodeClient(this).getConnectedNodes().addOnCompleteListener(t->{
            if(!id.equals(pending))return;
            if(!t.isSuccessful() || t.getResult().isEmpty()){finishRequest("Phone not connected.");return;}
            Node node=t.getResult().stream().filter(Node::isNearby).findFirst().orElse(null);
            if(node==null){finishRequest("No nearby phone. Check Bluetooth.");return;}
            target=node.getId();
            Wearable.getMessageClient(this).sendMessage(target,Rules.REQUEST,id.getBytes(StandardCharsets.UTF_8)).addOnCompleteListener(send->{
                if(id.equals(pending)&&!send.isSuccessful())finishRequest("Request not delivered.");
            });
        });
    }
    @Override public void onMessageReceived(MessageEvent e){
        runOnUiThread(()->{
            if(active && pending!=null && e.getSourceNodeId().equals(target) && (Rules.REPLY+pending).equals(e.getPath()))
                finishRequest(new String(e.getData(),StandardCharsets.UTF_8));
        });
    }
    void finishRequest(String message){pending=null;target=null;handler.removeCallbacksAndMessages(null);status.setText(message);action.setEnabled(active);}
}
