package com.dream.dreamsafemode.utils;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.dream.dreamsafemode.CommonService;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (("android.intent.action.BOOT_COMPLETED").equals(intent.getAction())) {
            //Intent toIntent =new Intent(context, CommonService.class);
            //context.startService(toIntent);
            Log.d("BootReceiver","Boot Complete");
        }
    }
}
