package com.willay.spacewartuner;

import android.content.*;

/** Called by the module's service.sh after boot. */
public class StatusReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Status.show(context, intent.getStringExtra("mode"));
    }
}
