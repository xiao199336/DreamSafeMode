package com.dream.dreamsafemode;

import android.accessibilityservice.AccessibilityService;
import android.app.Service;
import android.content.Intent;
import android.os.CountDownTimer;
import android.os.IBinder;
import android.util.Log;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

public class KeyService extends AccessibilityService {

    private static final String TAG = "KeyService";
    private final int KEYCODE_F4=134;

    private CountDownTimer p1CountDownTimer;
    private static final long P1_MAX_TIME = 3* 1000;
    private long p1CurTime=0;
    private boolean isP1Pause=false;


    public void initP1CountDownTime(long millisInFuture){
        p1CountDownTimer=new CountDownTimer(millisInFuture, 100) {
            @Override
            public void onTick(long millisUntilFinished) {
                p1CurTime=millisUntilFinished;
                isP1Pause=false;
            }

            @Override
            public void onFinish() {
                Log.d(TAG, "onFinish: ----计时完成");
                String p1="p1";
                Intent intent=new Intent("com.dreamsafemode.p1");
                intent.putExtra("p1",p1);
                sendBroadcast(intent);
            }

        };
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {

    }

    @Override
    public void onInterrupt() {

    }

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "onCreate: ----------");
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {

        Log.d(TAG, "onKeyEvent: -----"+event.getKeyCode());
        int key = event.getKeyCode();
        switch (key) {
            case KEYCODE_F4:
                if (event.getAction()== KeyEvent.ACTION_DOWN) {
                    Log.d(TAG, "onKeyEvent: down");
                    initP1CountDownTime(P1_MAX_TIME);
                    p1CountDownTimer.start();
                }

                if (event.getAction()== KeyEvent.ACTION_UP) {
                    Log.d(TAG, "onKeyEvent: up");
                    if (p1CountDownTimer != null) {
                        p1CurTime=0;
                        isP1Pause=false;
                        p1CountDownTimer.cancel();
                    }
                }

                break;

            default:
                break;
        }

        return super.onKeyEvent(event);

    }




}