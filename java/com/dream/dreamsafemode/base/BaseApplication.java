package com.dream.dreamsafemode.base;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Application;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.ContentObserver;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;


import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.dream.dreamsafemode.CommonService;
import com.dream.dreamsafemode.SettingDataListener;

import java.util.ArrayList;
import java.util.List;

public class BaseApplication extends Application {

    private static final String TAG = "BaseApplication";
    private static BaseApplication mBaseApplication = null;
    private Context mContext;

    private final String KEY_OP_FORBID_ENABLED = "safemode_op_forbid_enabled";
    private final String KEY_OP_FORBID_SPEED = "safemode_op_forbid_speed";
    private final String KEY_TIRED_ALARM_ENABLED = "safemode_tired_alarm_enabled";
    private final String KEY_TIRED_ALARM_TIME = "safemode_tired_alarm_time";
    private final String KEY_SPEED_ALARM_ENABLED = "safemode_speed_alarm_enabled";
    private final String KEY_SPEED_ALARM_LIMIT = "safemode_speed_alarm_limit";

    private final String ENABLE_ACCESSABILITY_SERVICES = "com.dream.dreamsafemode/com.dream.dreamsafemode.KeyService";

    private String str_safemode_op_forbid_enabled = "content://settings/system/safemode_op_forbid_enabled";
    private String str_safemode_op_forbid_speed = "content://settings/system/safemode_op_forbid_speed";
    private String str_safemode_tired_alarm_enabled = "content://settings/system/safemode_tired_alarm_enabled";
    private String str_safemode_tired_alarm_time = "content://settings/system/safemode_tired_alarm_time";
    private String str_safemode_speed_alarm_enabled = "content://settings/system/safemode_speed_alarm_enabled";
    private String str_safemode_speed_alarm_limit = "content://settings/system/safemode_speed_alarm_limit";


    private int safemode_op_forbid_enabled = 0;
    private int safemode_tired_alarm_enabled = 0;
    private int safemode_speed_alarm_enabled = 0;


    List<SettingDataListener> mDataListeners = new ArrayList<>();


    public static BaseApplication getBaseApplicationInstance() {
        return mBaseApplication;
    }


    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "onCreate: -------------------> coming BaseApplication");
        mBaseApplication = this;
//        mContext=this;
        databaseResolver();

        String enableAbilityService = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (TextUtils.isEmpty(enableAbilityService)) {
            Settings.Secure.putString(getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                    ENABLE_ACCESSABILITY_SERVICES);
        } else if (!enableAbilityService.contains(ENABLE_ACCESSABILITY_SERVICES)) {
            Settings.Secure.putString(getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                    enableAbilityService + ":" + ENABLE_ACCESSABILITY_SERVICES);
        }


        Settings.Secure.putInt(getContentResolver(),
                Settings.Secure.ACCESSIBILITY_ENABLED, 1);

        Intent intent = new Intent(this, CommonService.class);
        startService(intent);


    }


    private void databaseResolver() {
        getContentResolver().registerContentObserver(Settings.System.getUriFor(KEY_OP_FORBID_ENABLED), true, mProhibitionContentObserver);
        getContentResolver().registerContentObserver(Settings.System.getUriFor(KEY_OP_FORBID_SPEED), true, mProhibitionContentObserver);
        Log.d(TAG, "onCreate: ------------>" + Settings.System.getUriFor(KEY_OP_FORBID_ENABLED).toString());

        getContentResolver().registerContentObserver(Settings.System.getUriFor(KEY_TIRED_ALARM_ENABLED), true, mProhibitionContentObserver);
        getContentResolver().registerContentObserver(Settings.System.getUriFor(KEY_TIRED_ALARM_TIME), true, mProhibitionContentObserver);

        getContentResolver().registerContentObserver(Settings.System.getUriFor(KEY_SPEED_ALARM_ENABLED), true, mProhibitionContentObserver);
        getContentResolver().registerContentObserver(Settings.System.getUriFor(KEY_SPEED_ALARM_LIMIT), true, mProhibitionContentObserver);
    }


    public void removeSettingDataListener(SettingDataListener listener) {

        if (mDataListeners.contains(listener)) {
            mDataListeners.remove(listener);
        }
    }

    public void addSettingDataListener(SettingDataListener listener) {

        if (!mDataListeners.contains(listener)) {
            mDataListeners.add(listener);
        }

    }

    private ContentObserver mProhibitionContentObserver = new ContentObserver(new Handler()) {
        @Override
        public void onChange(boolean selfChange, Uri uri) {

            /*safemode_op_forbid_enabled= Settings.System.getInt(getContentResolver(), KEY_OP_FORBID_ENABLED,1);
            safemode_tired_alarm_enabled=Settings.System.getInt(getContentResolver(), KEY_TIRED_ALARM_ENABLED,1);
            safemode_speed_alarm_enabled=Settings.System.getInt(getContentResolver(), KEY_SPEED_ALARM_ENABLED,1);*/
            Log.d(TAG, "onChange: -------------->uri.toString()" + uri.toString() + "---safemode_op_forbid_enabled= " + safemode_op_forbid_enabled + "----safemode_tired_alarm_enabled= " + safemode_tired_alarm_enabled + "-----safemode_speed_alarm_enabled= " + safemode_speed_alarm_enabled);
//            getInitSafeModeStatus();

            for (SettingDataListener listener : mDataListeners) {
                if (uri.toString().equals(str_safemode_op_forbid_enabled) || uri.toString().equals(str_safemode_op_forbid_speed)) {
                    listener.dataChanged(0, selfChange);
                } else if (uri.toString().equals(str_safemode_tired_alarm_enabled) || uri.toString().equals(str_safemode_tired_alarm_time)) {
                    listener.dataChanged(1, selfChange);
                } else if (uri.toString().equals(str_safemode_speed_alarm_enabled) || uri.toString().equals(str_safemode_speed_alarm_limit)) {
                    listener.dataChanged(2, selfChange);
                }
            }

        }

    };

}

