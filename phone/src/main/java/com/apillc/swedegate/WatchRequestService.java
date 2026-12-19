package com.apillc.swedegate;
import com.google.android.gms.wearable.*;
import com.apillc.swedegate.core.Rules;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class WatchRequestService extends WearableListenerService {
    @Override public void onMessageReceived(MessageEvent event) {
        if (!Rules.REQUEST.equals(event.getPath()) || event.getData().length > 64) return;
        String id = new String(event.getData(), StandardCharsets.UTF_8);
        try { UUID.fromString(id); } catch (IllegalArgumentException e) { return; }
        String status = Arrival.notifyUser(this, false);
        Wearable.getMessageClient(this).sendMessage(event.getSourceNodeId(), Rules.REPLY + id, status.getBytes(StandardCharsets.UTF_8));
    }
}
