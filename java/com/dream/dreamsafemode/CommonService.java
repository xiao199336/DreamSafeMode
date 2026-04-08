package com.dream.dreamsafemode;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.dream.dreamsafemode.base.BaseApplication;
import com.dream.dreamsafemode.utils.IGpsSpeedListener;
import com.dream.dreamsafemode.utils.SpeedUtil;
import com.dream.dreamsafemode.view.CustomDialog;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class CommonService extends Service {

    private static final String TAG = "CommonService";

    private final String KEY_OP_FORBID_ENABLED = "safemode_op_forbid_enabled";
    private final String KEY_OP_FORBID_SPEED = "safemode_op_forbid_speed";

    private final String KEY_TIRED_ALARM_ENABLED = "safemode_tired_alarm_enabled";
    private final String KEY_TIRED_ALARM_TIME = "safemode_tired_alarm_time";


    private final String KEY_SPEED_ALARM_ENABLED = "safemode_speed_alarm_enabled";
    private final String KEY_SPEED_ALARM_LIMIT = "safemode_speed_alarm_limit";

    private int mSafemode_op_forbid_enabled = 0;
    private int mSafemode_op_forbid_speed = 0;
    private int mSafemode_tired_alarm_enabled = 0;
    private int mSafemode_tired_alarm_time = 0;
    private int mSafemode_speed_alarm_enabled = 0;
    private int mSafemode_speed_alarm_limit = 0;

    private int mSafemode_speed = 0;
    private int mSafemode_tired_time = 0;
    private int mSafemode_speed_limit = 0;

    private long FATIGUE_MAX_TIME = 60 * 1000 * 60 * 4;


    private NotificationManager mManager, mManager1;
    private Notification mNotification, mNotification1;

    private SpeedUtil mSpeedUtil;

    private MyReceiver mMyReceiver;
    private IntentFilter mFilter;
    private static final String test_speed = "com.dream.test.drive.speed.action";
    private static final String key_disabled = "com.dream.key.disabled.action";
    private static final String fatigue_time = "com.dream.test.drive.fatiguetime.action";
    private static final String p1_listener = "com.dreamsafemode.p1";

//    private MyContentObserver mMyContentObserver;

    boolean flag_prohibition = false;
    private long prohibitionCurTime = 0;
    private long prohibitionCloseCurTime = 0;

    private CountDownTimer mCountDownVoice = null;
    private static final long VOICE_TIME = 3000;
    private long curVoiceTime = 0;
    private boolean isVoicePause = false;

    private long SPEEDING_MAX_TIME = 60 * 1000;
    private boolean speedingPause = false;
    private CountDownTimer speedingTimer = null;
    private long speedingCurTime = 0;//超速倒计时

    private CountDownTimer prohibitionTimer = null;
    private static final long PROHIBITION_MAX_TIME = 60 * 1000;

    private boolean prohibitionPause = false;

    private boolean prohibitionClosePause = false;

    private CountDownTimer prohibitionCloseTimer = null;


    private CountDownTimer fatigueTimer = null;
    private long fatigueCurTime = 0;//疲劳驾驶剩余时间
    private boolean fatiguePause = false;

    private boolean fatigueReleasePause = false;
    private long fatigueReleaseCurTime = 0;//休息剩余时间
    private CountDownTimer fatigueReleaseTimer = null;//休息释放计时器

    public long FATIGUE_RELEASE_MAX_TIME = mSafemode_tired_time * 1000 * 60;

    boolean flag_fatigue = false;
    boolean flag_over_speed = false;//是否超速
    boolean flag_fatigue_release = false;

    private CountDownTimer stopReceiverSpeedTime = null;
    private static final long STOP_RECEIVER_SPEED = 10 * 60 * 1000;
    private long stopReceiverTimeCurTime = 0;
    private boolean stopReceiverTimePause = false;

    private CountDownTimer GpsTimer=null;
    private long gpsReleaseTime=0;
    private SensorManager accelerometer=null;
    private float xpre=0,ypre=0,zpre=0;
    private boolean gps_unreachable_flag=false;
    private boolean first_in=false;
    private final float abs=1;
    private final long GpsCountDowntime=30*1000;



    public void initCountStopReceiverTimer(long millisInFuture) {
        stopReceiverSpeedTime = new CountDownTimer(millisInFuture, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                stopReceiverTimeCurTime = millisUntilFinished;
                stopReceiverTimePause = false;
            }

            @Override
            public void onFinish() {
                fatigueReleasePause = false;
                if (fatigueReleaseTimer != null) {
                    fatigueReleaseTimer.cancel();
                }
                fatigueReleaseCurTime = 0;

                fatiguePause = false;
                if (fatigueTimer != null) {
                    fatigueTimer.cancel();
                }
                fatigueCurTime = 0;

                if (mLinearLayout_fatigue.getVisibility() == 0x00000000) {
                    mLinearLayout_fatigue.setVisibility(View.GONE);
                }

                if (mLinearLayout_release.getVisibility() == 0x00000000) {
                    mLinearLayout_release.setVisibility(View.GONE);
                }

                if (mManager1 != null) {
                    mManager1.cancel(2);
                }
            }
        };
    }

    public void initCountVoiceTimer(long millsInfuture) {
        mCountDownVoice = new CountDownTimer(millsInfuture, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                curVoiceTime = millisUntilFinished;
            }

            @Override
            public void onFinish() {
                mLinearLayout_exhibition.setVisibility(View.GONE);
            }
        };
    }


    private WindowManager mWindowManager;
    private WindowManager.LayoutParams mLayoutParams;
    private LinearLayout mLinearLayout_over_speed;
    private LinearLayout mLinearLayout_fatigue;
    private LinearLayout mLinearLayout_exhibition;
    private LinearLayout mLinearLayout_release;

    private TextView mTextView, mTextViewTime;

    private MediaPlayer mMMediaPlayer;
    private Uri mMediaUri;
    private View mFloatView;

    private PowerManager mPowerManager;
    private PowerManager.WakeLock mWakeLock = null;


  /*  public static WindowManager manager;
    public static P1listener p1listener;*/


    public CommonService() {
    }

    @Override
    public void onCreate() {
        super.onCreate();
        floatView();
//        showP1Listener();
        initSensor();
        mMyReceiver = new MyReceiver();
        mFilter = new IntentFilter();
        mFilter.addAction(test_speed);
        mFilter.addAction(key_disabled);
        mFilter.addAction(fatigue_time);
        mFilter.addAction(p1_listener);
        registerReceiver(mMyReceiver, mFilter);

        mPowerManager = (PowerManager) this.getSystemService(Context.POWER_SERVICE);
        mWakeLock = mPowerManager.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK |
                PowerManager.ACQUIRE_CAUSES_WAKEUP, TAG);


//        mMediaUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        mMMediaPlayer = MediaPlayer.create(CommonService.this,
                R.raw.error);
        try {
            mSafemode_op_forbid_enabled = Settings.System.getInt(getContentResolver(), KEY_OP_FORBID_ENABLED, 0);
            mSafemode_op_forbid_speed = Settings.System.getInt(getContentResolver(), KEY_OP_FORBID_SPEED, 3);

            mSafemode_speed_alarm_enabled = Settings.System.getInt(getContentResolver(), KEY_SPEED_ALARM_ENABLED, 0);
            mSafemode_speed_alarm_limit = Settings.System.getInt(getContentResolver(), KEY_SPEED_ALARM_LIMIT, 6);

            mSafemode_tired_alarm_enabled = Settings.System.getInt(getContentResolver(), KEY_TIRED_ALARM_ENABLED, 0);
            mSafemode_tired_alarm_time = Settings.System.getInt(getContentResolver(), KEY_TIRED_ALARM_TIME, 1);


        } catch (Exception e) {
            e.printStackTrace();
        }
        /**
         * 行车禁止模式打开，开机的时候就会
         * 开机打开行车禁止开关，会弹出一次这个开关
         */
        Log.d(TAG, "onCreate: -----mSafemode_op_forbid_enabled=" + mSafemode_op_forbid_enabled + "-mSafemode_speed_alarm_enabled=" + mSafemode_speed_alarm_enabled + "-mSafemode_tired_alarm_enabled=" + mSafemode_tired_alarm_enabled);
        if (mSafemode_op_forbid_enabled > 0) {
//            showDialog();
//            new Handler(Looper.getMainLooper()).postDelayed(() -> showDialog(), 500);
            Intent intent = new Intent(this, DialogActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
        }
        prohibitionSwitchSpeed();
        fatigueSwitchTime();
        speedingSwitchSpeed();
        BaseApplication.getBaseApplicationInstance().addSettingDataListener(mSettingDataListener);

        mSpeedUtil = new SpeedUtil(this);
        mSpeedUtil.addGpsSpeedListener(mGpsSpeedListener);
    }

   /* private void showP1Listener() {
        if (manager == null) {

            manager = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
            p1listener = new P1listener(CommonService.this);
        }

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                1, 1, //Must be at least 1x1
                WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT);

        //8.0+,不设置这个flag可能会报错
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            params.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        } else {

            params.type = WindowManager.LayoutParams.TYPE_PHONE;
        }
        params.format = PixelFormat.RGBA_4444;//设置背景图片

        manager.addView(p1listener, params);
    }*/

    @Override
    public IBinder onBind(Intent intent) {
        // TODO: Return the communication channel to the service.
        throw new UnsupportedOperationException("Not yet implemented");
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {

        super.onConfigurationChanged(newConfig);

//        TextView viewById = mFloatView.findViewById(R.id.btn_not_full_touch_disable3);
//        Locale locale = getResources().getConfiguration().locale;
        String country = getResources().getConfiguration().locale.getCountry();
        Log.d(TAG, "onConfigurationChanged: 228-----" + "newConfig=" + newConfig.fontScale + "textSize=" + "country= " + country);
        mWindowManager.removeView(mFloatView);
        mFloatView = null;
        mLayoutParams = null;


        floatView();

//        Log.d(TAG, "onConfigurationChanged:  mLinearLayout_over_speed:"+ mLinearLayout_over_speed.getVisibility());
//        Log.d(TAG, "onConfigurationChanged: mLinearLayout_fatigue:"+mLinearLayout_fatigue.getVisibility());
        if (speedingCurTime == 0 && flag_over_speed) {
            Log.d(TAG, "onConfigurationChanged: speedingCurTime: "+speedingCurTime);
            mLinearLayout_over_speed.setVisibility(View.VISIBLE);
        }else {
            mLinearLayout_over_speed.setVisibility(View.GONE);
        }
        if(fatigueReleaseCurTime!=0&&flag_fatigue&&!flag_fatigue_release){
            Log.d(TAG, "onConfigurationChanged: fatigueReleaseCurTime/60000= " + (fatigueReleaseCurTime * 1.0 / (long) 60000));
            mTextViewTime.setText(String.valueOf((int) Math.ceil(fatigueReleaseCurTime * 1.0 / (long) 60000)));
            mLinearLayout_fatigue.setVisibility(View.VISIBLE);
        }

    }

    /*@Override
    public Resources getResources() {
        Resources res=super.getResources();
        res.
        return super.getResources();
    }*/

    @Override
    public void onStart(Intent intent, int startId) {
        super.onStart(intent, startId);
    }

    @Override
    public void onDestroy() {

        super.onDestroy();
        if (mSpeedUtil != null) {
            mSpeedUtil.removeGpsSpeedListener(mGpsSpeedListener);
            BaseApplication.getBaseApplicationInstance().removeSettingDataListener(mSettingDataListener);
        }
        if (mMyReceiver != null) {
            unregisterReceiver(mMyReceiver);
        }
        if(accelerometer!=null){
            accelerometer.unregisterListener(sensorEventListener);
        }

    }


    private void getInitSafeModeStatus() {

        mSafemode_op_forbid_enabled = Settings.System.getInt(getContentResolver(), KEY_OP_FORBID_ENABLED, 0);
        mSafemode_tired_alarm_enabled = Settings.System.getInt(getContentResolver(), KEY_TIRED_ALARM_ENABLED, 0);
        mSafemode_speed_alarm_enabled = Settings.System.getInt(getContentResolver(), KEY_SPEED_ALARM_ENABLED, 0);

        if (mSafemode_op_forbid_enabled > 0 || mSafemode_tired_alarm_enabled > 0 || mSafemode_speed_alarm_enabled > 0) {
            Log.d(TAG, "getInitSafeModeStatus: ------------->");
            initGPS();
        }
    }

    private void initGPS() {
        LocationManager locationManager = (LocationManager) this
                .getSystemService(Context.LOCATION_SERVICE);
        // 判断GPS模块是否开启，如果没有则跳转至设置开启界面，设置完毕后返回到首页
        if (!locationManager.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER)) {
            Log.d(TAG, "initGPS: --------------->进入了弹框");

            final CustomDialog gps_dialog = new CustomDialog(this, R.style.CustomDialog, R.layout.gps_dialog);
            gps_dialog.getWindow().setType((WindowManager.LayoutParams.TYPE_SYSTEM_ALERT));
            gps_dialog.show();
            TextView tvOk = gps_dialog.findViewById(R.id.gps_ok);
            tvOk.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    gps_dialog.dismiss();
                    Intent intent = new Intent(
                            Settings.ACTION_LOCATION_SOURCE_SETTINGS);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
//                            startActivityForResult(intent, 0); // 设置完成后返回到原来的界面
                    try {
                        startActivity(intent);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            });
            TextView tvCancel = gps_dialog.findViewById(R.id.gps_cancel);
            tvCancel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Settings.System.getInt(getContentResolver(), KEY_OP_FORBID_ENABLED, 1);
                    gps_dialog.dismiss();
                }
            });

        } else {

        }
    }

    private void floatView() {
//        Log.d(TAG, "floatView: ---------mLinearLayout_over_speed"+mLinearLayout_over_speed.getVisibility());
        mWindowManager = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        mLayoutParams = new WindowManager.LayoutParams();
        mLayoutParams.type = WindowManager.LayoutParams.TYPE_PHONE;
        mLayoutParams.format = PixelFormat.RGBA_8888;
        mLayoutParams.flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        mLayoutParams.width = WindowManager.LayoutParams.WRAP_CONTENT;
        mLayoutParams.height = WindowManager.LayoutParams.WRAP_CONTENT;
        mLayoutParams.gravity = Gravity.RIGHT | Gravity.BOTTOM;
        LayoutInflater inflater = LayoutInflater.from(this);
        mFloatView = inflater.inflate(R.layout.activity_float_view, null);

        mLinearLayout_over_speed = mFloatView.findViewById(R.id.over_speed_pl);
        mLinearLayout_fatigue = mFloatView.findViewById(R.id.fatigue_pl);
        mLinearLayout_exhibition = mFloatView.findViewById(R.id.exhibition_p1);
        mLinearLayout_release = mFloatView.findViewById(R.id.exhibition_release_p1);
        mTextView = mFloatView.findViewById(R.id.btn_not_full_touch_disable);
        mTextViewTime = mFloatView.findViewById(R.id.release_time);

        mWindowManager.addView(mFloatView, mLayoutParams);
    }


    private boolean isScreenInteractive() {
        return mPowerManager.isInteractive();
    }

    private void acquireWakeLock() {
        Log.d(TAG, "acquireWakeLock");

        if (mWakeLock != null) {
            mWakeLock.acquire();
        }
    }

    private void releaseWakeLock() {
        Log.d(TAG, "releaseWakeLock");

        if (mWakeLock != null && mWakeLock.isHeld()) {
            mWakeLock.release();
        }
    }


    private SettingDataListener mSettingDataListener = new SettingDataListener() {
        @Override
        public void dataChanged(int id, boolean selfChange) {
            getInitSafeModeStatus();
            if (id == 0) {
                prohibitionSwitchSpeed();
            } else if (id == 1) {
                fatigueSwitchTime();
            } else if (id == 2) {
                speedingSwitchSpeed();
            }

        }
    };

    private void speedingSwitchSpeed() {
        try {
            mSafemode_speed_alarm_enabled = Settings.System.getInt(getContentResolver(), KEY_SPEED_ALARM_ENABLED, 0);
            if (mSafemode_speed_alarm_enabled > 0) {
                mSafemode_speed_alarm_limit = Settings.System.getInt(getContentResolver(), KEY_SPEED_ALARM_LIMIT, 6);
                switch (mSafemode_speed_alarm_limit) {
                    case 0:
                        mSafemode_speed_limit = 60;
                        break;
                    case 1:
                        mSafemode_speed_limit = 70;
                        break;
                    case 2:
                        mSafemode_speed_limit = 80;
                        break;
                    case 3:
                        mSafemode_speed_limit = 90;
                        break;
                    case 4:
                        mSafemode_speed_limit = 100;
                        break;
                    case 5:
                        mSafemode_speed_limit = 110;
                        break;
                    //默认速度为120km/h
                    case 6:
                        mSafemode_speed_limit = 120;
                        break;
                    case 7:
                        mSafemode_speed_limit = 130;
                        break;
                    case 8:
                        mSafemode_speed_limit = 140;
                        break;
                    default:
                        break;
                }
            } else {
                if (mLinearLayout_over_speed.getVisibility() == 0x00000000) {
                    mLinearLayout_over_speed.setVisibility(View.GONE);
                }

                if (speedingCurTime > 0 && speedingCurTime < SPEEDING_MAX_TIME) {
                    if (speedingTimer != null) {
                        speedingTimer.cancel();
                    }

                }
                speedingCurTime = 0;
                speedingPause = false;
                flag_over_speed = false;
                if (mManager != null) {
                    mManager.cancel(1);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        Log.d(TAG, "onChange: ---------->=" + mSafemode_speed_alarm_enabled + "-------------+=" + mSafemode_speed_alarm_limit + "speed:" + mSafemode_speed_limit);
    }

    private void fatigueSwitchTime() {
        try {
            mSafemode_tired_alarm_enabled = Settings.System.getInt(getContentResolver(), KEY_TIRED_ALARM_ENABLED, 0);
            if (mSafemode_tired_alarm_enabled > 0) {
                mSafemode_tired_alarm_time = Settings.System.getInt(getContentResolver(), KEY_TIRED_ALARM_TIME, 1);
                switch (mSafemode_tired_alarm_time) {
                    case 0:
                        mSafemode_tired_time = 10;
                        break;

                    //默认休息时间为20min
                    case 1:
                        mSafemode_tired_time = 20;
                        break;
                    case 2:
                        mSafemode_tired_time = 30;
                        break;
                    case 3:
                        mSafemode_tired_time = 40;
                        break;
                    case 4:
                        mSafemode_tired_time = 50;
                        break;
                    case 5:
                        mSafemode_tired_time = 60;
                        break;
                    default:
                        break;
                }
            } else {
                if (mLinearLayout_fatigue.getVisibility() == 0x00000000) {
                    mLinearLayout_fatigue.setVisibility(View.GONE);
                }
                if (mManager1 != null) {
                    mManager1.cancel(2);
                }

                if (fatigueTimer != null) {
                    fatigueTimer.cancel();
                }

                if (fatigueReleaseTimer != null) {
                    fatigueReleaseTimer.cancel();
                }

                fatigueCurTime = 0;
                fatigueReleaseCurTime = 0;
                flag_fatigue = false;
                flag_fatigue_release = false;
                if (mLinearLayout_release.getVisibility() == 0x00000000) {
                    mLinearLayout_release.setVisibility(View.GONE);
                }

            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        Log.d(TAG, "onChange: ---------->=" + mSafemode_tired_alarm_enabled + "-------------+=" + mSafemode_tired_alarm_time + "speed:" + mSafemode_tired_time);
    }

    /**
     * 开机行车禁止弹框
     * 10s自动关闭
     */
    private void showDialog() {

        final CustomDialog dialog = new CustomDialog(this, R.style.CustomDialog, R.layout.dialog);
        dialog.getWindow().setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY); // Android 8+ 推荐
        dialog.setCancelable(false);
        dialog.show();
        TextView tvOk = dialog.findViewById(R.id.ok);
        tvOk.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                dialog.dismiss();
            }
        }, 1000 * 10);
    }

    private void prohibitionSwitchSpeed() {
        try {
            mSafemode_op_forbid_enabled = Settings.System.getInt(getContentResolver(), KEY_OP_FORBID_ENABLED, 0);
            if (mSafemode_op_forbid_enabled > 0) {

                mSafemode_op_forbid_speed = Settings.System.getInt(getContentResolver(), KEY_OP_FORBID_SPEED, 3);
                switch (mSafemode_op_forbid_speed) {
                    case 0:
                        mSafemode_speed = 30;
                        break;
                    case 1:
                        mSafemode_speed = 20;
                        break;
                    case 2:

                        mSafemode_speed = 15;
                        break;
                    case 3:
                        //启动默认速度为10km/h
                        mSafemode_speed = 10;
                        break;
                    case 4:
                        mSafemode_speed = 5;
                        break;
                    case 5:
                        mSafemode_speed = 3;
                        break;
                    default:
                        break;
                }
            } else {

                Intent intent = new Intent();
                intent.setAction("com.dream.modesafely");
                intent.putExtra("CAR_MODE_OPERATION", 0);
                sendBroadcast(intent);

                if (prohibitionTimer != null) {
                    prohibitionTimer.cancel();
                }
                if (prohibitionCloseTimer != null) {
                    prohibitionCloseTimer.cancel();
                }
                flag_prohibition = false;
                prohibitionCurTime = 0;
                prohibitionCloseCurTime = 0;

            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        Log.d(TAG, "onChange: ---------->=" + mSafemode_op_forbid_enabled + "-------------+=" + mSafemode_op_forbid_speed + "speed:" + mSafemode_speed);
    }

    private final IGpsSpeedListener mGpsSpeedListener = new IGpsSpeedListener() {
        float speed1 = 0.0f;

        @Override
        public void speed(String speed) {
            if(GpsTimer!=null){//获取到gps信号取消计时
                GpsTimer.cancel();
                gps_unreachable_flag=false;
            }
            GPSTimer(GpsCountDowntime);
            GpsTimer.start();
            speed1 = Float.valueOf(speed).floatValue();

            Log.d(TAG, "speed1:" + speed1 + "-mSafemode_op_forbid_enabled=" + mSafemode_op_forbid_enabled + "-" +
                    "mSafemode_op_forbid_speed=" + mSafemode_op_forbid_speed + "-mSafemode_speed_alarm_enabled=" + mSafemode_speed_alarm_enabled + "" +
                    "-mSafemode_speed_alarm_limit=" + mSafemode_speed_alarm_limit + "-mSafemode_tired_alarm_enabled=" + mSafemode_tired_alarm_enabled + "-" +
                    "mSafemode_tired_alarm_time=" + mSafemode_tired_alarm_time);

            /**
             *condition1:安全模式开关全打开
             */
            if (mSafemode_op_forbid_enabled > 0 && mSafemode_tired_alarm_enabled > 0 && mSafemode_speed_alarm_enabled > 0) {
                if (speed1 >= 3) {

                    Log.d(TAG, "enterFatigueMode:  " + "--FATIGUE_RELEASE_MAX_TIME=" + FATIGUE_RELEASE_MAX_TIME + "--FATIGUE_MAX_TIME=" + FATIGUE_MAX_TIME + "---mSafemode_tired_time=" + mSafemode_tired_time * 60 * 1000);
                    enterFatigueMode();
                    prohibitionMode(speed1);
                    speedingMode(speed1);

                } else {
                    speedBelowZero();

                }
            } else if (mSafemode_op_forbid_enabled > 0 && mSafemode_tired_alarm_enabled > 0 && mSafemode_speed_alarm_enabled <= 0) {
                if (speed1 >= 3) {
                    Log.d(TAG, "speed: ------FATIGUE_MAX_TIME:" + FATIGUE_MAX_TIME);
                    enterFatigueMode();
                    prohibitionMode(speed1);
                } else {
                    speedBelowZero();
                }
            } else if (mSafemode_op_forbid_enabled > 0 && mSafemode_tired_alarm_enabled <= 0 && mSafemode_speed_alarm_enabled > 0) {
                if (speed1 >= 3) {
                    Log.d(TAG, "speed: ------FATIGUE_MAX_TIME:" + FATIGUE_MAX_TIME);
                    prohibitionMode(speed1);
                    speedingMode(speed1);
                } else {
                    speedBelowZero();
                }
            } else if (mSafemode_op_forbid_enabled <= 0 && mSafemode_tired_alarm_enabled > 0 && mSafemode_speed_alarm_enabled > 0) {
                if (speed1 >= 3) {
                    Log.d(TAG, "speed: ------FATIGUE_MAX_TIME:" + FATIGUE_MAX_TIME);
                    enterFatigueMode();
                    speedingMode(speed1);
                } else {
                    speedBelowZero();
                }
            } else if (mSafemode_op_forbid_enabled > 0 && mSafemode_tired_alarm_enabled <= 0 && mSafemode_speed_alarm_enabled <= 0) {
                if (speed1 >= 3) {
                    Log.d(TAG, "speed: ------FATIGUE_MAX_TIME:" + FATIGUE_MAX_TIME);
                    prohibitionMode(speed1);
                } else {
                    speedBelowZero();
                }
            } else if (mSafemode_op_forbid_enabled <= 0 && mSafemode_tired_alarm_enabled > 0 && mSafemode_speed_alarm_enabled <= 0) {
                if (speed1 >= 3) {
                    enterFatigueMode();
                } else {
                    speedBelowZero();
                }
            } else if (mSafemode_op_forbid_enabled <= 0 && mSafemode_tired_alarm_enabled <= 0 && mSafemode_speed_alarm_enabled > 0) {
                if (speed1 >= 3) {
                    speedingMode(speed1);
                } else {
                    speedingMode(speed1);
                }

            }
        }

    };

    private void speedBelowZero() {
        if (mLinearLayout_fatigue.getVisibility() == 0x00000000) {
            mLinearLayout_fatigue.setVisibility(View.GONE);
//                mLinearLayout_release.setVisibility(View.VISIBLE);
        }
        if (mManager != null) {
            mManager.cancel(1);
        }

        if (mManager1 != null) {
            mManager1.cancel(2);
        }
        Log.d(TAG, "speedBelowZero: --------------------flag_fatigue=" + flag_fatigue + "---fatigueReleaseCurTime=" + fatigueReleaseCurTime);
        Log.d(TAG, "speedBelowZero:  flag_fatigue= " + flag_fatigue + "---flag_fatigue_release= " + flag_fatigue_release + "--fatigueCurTime= " + fatigueCurTime + "---fatigueReleaseCurTime= " + fatigueReleaseCurTime + "--mSafemode_tired_time*60*1000=" + mSafemode_tired_time * 60 * 1000 + "--FATIGUE_MAX_TIME=" + FATIGUE_MAX_TIME);


        if (!flag_fatigue && fatigueCurTime < FATIGUE_MAX_TIME && fatigueCurTime > (FATIGUE_MAX_TIME - 20000)) {
            fatigueCurTime = 0;
            if (fatigueTimer != null) {
                fatigueTimer.cancel();
            }

            fatiguePause = false;

        }

        if (flag_fatigue) {
            mLinearLayout_release.setVisibility(View.VISIBLE);

              /*  if (fatigueReleaseCurTime > 0) {
                    Log.d(TAG, "speedBelowZero: fatigueReleaseCurTime/60000= " + (fatigueReleaseCurTime * 1.0 / (long) 60000));
                    mTextViewTime.setText(String.valueOf((int) Math.ceil(fatigueReleaseCurTime * 1.0 / (long) 60000)));
                }*//*else if (fatigueReleaseCurTime==0){
                    mLinearLayout_release.setVisibility(View.GONE);
                }*/

            /**
             * 大循环完成
             */
            if (fatigueReleaseCurTime == 0 && !flag_fatigue_release) {
                /**
                 * 小循环开始
                 */

                Log.d(TAG, "speedBelowZero: --------->fatigueReleaseCurTime= " + fatigueReleaseCurTime + "mSafemode_tired_time*60*1000=" + mSafemode_tired_time * 60 * 1000);
                fatigueDownReleaseTimer(mSafemode_tired_time * 60 * 1000);
                fatigueReleaseTimer.start();
            }


        }


        if (!flag_prohibition && prohibitionCurTime > 0) {
            prohibitionPause = false;
            if (prohibitionTimer != null) {
                prohibitionTimer.cancel();
            }

            prohibitionCurTime = 0;
        }

        if (flag_prohibition) {
            exitProhibition();
        }


        if (mLinearLayout_over_speed.getVisibility() == 0x00000000) {
            mLinearLayout_over_speed.setVisibility(View.GONE);
        }

        if (speedingCurTime > 0 && speedingCurTime < SPEEDING_MAX_TIME) {
            if (speedingTimer != null) {
                speedingTimer.cancel();
            }

        }
        speedingCurTime = 0;
        speedingPause = false;
    }


    /**
     * 进入疲劳驾驶
     */
    private void enterFatigueMode() {

        Log.d(TAG, "enterFatigueMode: flag_fatigue= " + flag_fatigue + "---flag_fatigue_release= " + flag_fatigue_release + "--fatigueCurTime= " + fatigueCurTime + "---fatigueReleaseCurTime= " + fatigueReleaseCurTime + "--mSafemode_tired_time*60*1000=" + mSafemode_tired_time * 60 * 1000 + "--FATIGUE_MAX_TIME=" + FATIGUE_MAX_TIME);
        if (/*fatigueReleaseTimer!=null*/fatigueReleaseCurTime > 0 /*&& fatigueReleaseCurTime<mSafemode_tired_time*1000*60*/) {
            fatigueReleasePause = false;
            if (fatigueReleaseTimer != null) {
                fatigueReleaseTimer.cancel();
            }

            flag_fatigue_release = false;
            fatigueReleaseCurTime = 0;
        }

        if (!flag_fatigue) {
            Log.d(TAG, "enterFatigueMode:-----fatigueCurTime:" + fatigueCurTime + "fatigueTimer:");
            if (fatigueCurTime == 0) {//开始倒计时倒计时结束进入疲劳模式
                fatigueDownTimer(FATIGUE_MAX_TIME);
                fatigueTimer.start();
            }

            /**
             * 为规避GPS室内无故产生速度从而造成误触发疲劳驾驶模式，根据马彭康要求：当接收不到GPS数据10分钟后，取消此前积累的疲劳驾驶计时器从头开始计时。
             */
               /* if (fatigueCurTime>0) {
                    if (stopReceiverTimeCurTime>0) {
                        stopReceiverTimePause=false;
                        stopReceiverSpeedTime.cancel();
                        stopReceiverTimeCurTime=0;
                    }
                    initCountStopReceiverTimer(STOP_RECEIVER_SPEED);
                    stopReceiverSpeedTime.start();
                }*/

        } else if (flag_fatigue) {

            fatigueFuction();
        }

    }

    private void prohibitionMode(float speed1) {
        if (mSafemode_speed == 3) {

            if (speed1 >= mSafemode_speed) {
                /**
                 * 倒计时进入禁止模式
                 */
                if (!flag_prohibition) {

                    if (prohibitionCurTime == 0) {
                        prohibitionCountDownTimer(PROHIBITION_MAX_TIME);
                        prohibitionTimer.start();
                    }

                    if (/*prohibitionCloseTimer != null*/ prohibitionCloseCurTime > 0/*&&prohibitionCloseCurTime<PROHIBITION_MAX_TIME*/) {
                        prohibitionClosePause = false;
                        if (prohibitionCloseTimer != null) {
                            prohibitionCloseTimer.cancel();
                        }

                    }

                }
            } else if (speed1 < mSafemode_speed) {
                if (flag_prohibition) {
                    exitProhibition();
                    prohibitionClosePause = false;
                    if (prohibitionCloseTimer != null) {
                        prohibitionCloseTimer.cancel();
                    }

                    prohibitionPause = false;
                    if (prohibitionTimer != null) {
                        prohibitionTimer.cancel();
                    }

                }
                if (!flag_prohibition && prohibitionCurTime > 0 && prohibitionCurTime < 60) {
                    prohibitionPause = false;
                    if (prohibitionTimer != null) {
                        prohibitionTimer.cancel();
                    }

                    prohibitionCurTime = 0;

                }
            }

        } else if (mSafemode_speed == 5) {

            if (speed1 >= mSafemode_speed) {
                /**
                 * 倒计时进入禁止模式
                 */
                if (!flag_prohibition) {

                    if (prohibitionCurTime == 0) {
                        prohibitionCountDownTimer(PROHIBITION_MAX_TIME);
                        prohibitionTimer.start();
                    }

                    if (/*prohibitionCloseTimer != null*/ prohibitionCloseCurTime > 0 && prohibitionCloseCurTime < PROHIBITION_MAX_TIME) {
                        prohibitionClosePause = false;
                        if (prohibitionCloseTimer != null) {
                            prohibitionCloseTimer.cancel();
                        }

                        prohibitionCloseCurTime = 0;
                    }
                }
            } /*else if (speed1 <= 3) {

                        if (flag_prohibition) {
                            exitProhibition();
                            prohibitionClosePause = false;
                            prohibitionCloseTimer.cancel();
                            prohibitionPause = false;
                            prohibitionTimer.cancel();
                        }
                        if (!flag_prohibition && prohibitionCurTime>0 && prohibitionCurTime<60){
                            prohibitionPause = false;
                            prohibitionTimer.cancel();
                            prohibitionCurTime=0;

                        }
                    }*/ else if (speed1 < mSafemode_speed && speed1 > 3) {

                if (flag_prohibition) {
                    if (/*prohibitionCloseTimer==null*/prohibitionCloseCurTime == 0) {
                        prohibitionCloseCountDownTimer(PROHIBITION_MAX_TIME);
                        prohibitionCloseTimer.start();
                    }

                }

            }


        } else if (mSafemode_speed == 10) {
            Log.d(TAG, "prohibitionMode: mSafemode_speed= " + mSafemode_speed + "-flag_prohibition= " + flag_prohibition + "-speed1=" + speed1);
            if (speed1 >= mSafemode_speed) {
                /**
                 * 倒计时进入禁止模式
                 */
                if (!flag_prohibition) {

                    if (prohibitionCurTime == 0) {
                        prohibitionCountDownTimer(PROHIBITION_MAX_TIME);
                        prohibitionTimer.start();
                    }

                    if (/*prohibitionCloseTimer != null*/ prohibitionCloseCurTime > 0/*&&prohibitionCloseCurTime<PROHIBITION_MAX_TIME*/) {
                        prohibitionClosePause = false;
                        if (prohibitionCloseTimer != null) {
                            prohibitionCloseTimer.cancel();
                        }

                        prohibitionCloseCurTime = 0;
                    }
                }
            }/*else if (speed1 <= 3 ) {
                        if (flag_prohibition) {
                            exitProhibition();
                            prohibitionClosePause = false;
                            prohibitionCloseTimer.cancel();
                            prohibitionPause = false;
                            prohibitionTimer.cancel();
                        }
                        if (!flag_prohibition && prohibitionCurTime>0 && prohibitionCurTime<60){
                            prohibitionPause = false;
                            prohibitionTimer.cancel();
                            prohibitionCurTime=0;

                        }
                    } */ else if (speed1 < mSafemode_speed && speed1 > 3) {
                if (flag_prohibition) {
                    if (/*prohibitionCloseTimer==null*/prohibitionCloseCurTime == 0) {
                        prohibitionCloseCountDownTimer(PROHIBITION_MAX_TIME);
                        prohibitionCloseTimer.start();
                    }

                }
            }

        } else if (mSafemode_speed == 15) {
            if (speed1 >= mSafemode_speed) {
                /**
                 * 倒计时进入禁止模式
                 */
                if (!flag_prohibition) {

                    if (prohibitionCurTime == 0) {
                        prohibitionCountDownTimer(PROHIBITION_MAX_TIME);
                        prohibitionTimer.start();
                    }
                    if (/*prohibitionCloseTimer != null*/ prohibitionCloseCurTime > 0/*&&prohibitionCloseCurTime<PROHIBITION_MAX_TIME*/) {
                        prohibitionClosePause = false;
                        if (prohibitionCloseTimer != null) {
                            prohibitionCloseTimer.cancel();
                        }

                        prohibitionCloseCurTime = 0;
                    }
                }
            } /*else if (speed1 <= 3) {
                        if (flag_prohibition) {
                            exitProhibition();
                            prohibitionClosePause = false;
                            prohibitionCloseTimer.cancel();
                            prohibitionPause = false;
                            prohibitionTimer.cancel();
                        }
                        if (!flag_prohibition && prohibitionCurTime>0 && prohibitionCurTime<60){
                            prohibitionPause = false;
                            prohibitionTimer.cancel();
                            prohibitionCurTime=0;

                        }
                    } */ else if (speed1 < mSafemode_speed && speed1 > 3) {
                if (flag_prohibition) {
                    if (/*prohibitionCloseTimer==null*/prohibitionCloseCurTime == 0) {
                        prohibitionCloseCountDownTimer(PROHIBITION_MAX_TIME);
                        prohibitionCloseTimer.start();
                    }

                }
            }

        } else if (mSafemode_speed == 20) {

            if (speed1 >= mSafemode_speed) {
                /**
                 * 倒计时进入禁止模式
                 */
                if (!flag_prohibition) {

                    if (prohibitionCurTime == 0) {
                        prohibitionCountDownTimer(PROHIBITION_MAX_TIME);
                        prohibitionTimer.start();
                    }
                    if (/*prohibitionCloseTimer != null*/ prohibitionCloseCurTime > 0/*&&prohibitionCloseCurTime<PROHIBITION_MAX_TIME*/) {
                        prohibitionClosePause = false;
                        if (prohibitionCloseTimer != null) {
                            prohibitionCloseTimer.cancel();
                        }

                        prohibitionCloseCurTime = 0;
                    }
                }
            }/*else if (speed1 <= 3) {
                        if (flag_prohibition) {
                            exitProhibition();
                            prohibitionClosePause = false;
                            prohibitionCloseTimer.cancel();
                            prohibitionPause = false;
                            prohibitionTimer.cancel();
                        }
                        if (!flag_prohibition && prohibitionCurTime>0 && prohibitionCurTime<60){
                            prohibitionPause = false;
                            prohibitionTimer.cancel();
                            prohibitionCurTime=0;

                        }
                    } */ else if (speed1 < mSafemode_speed && speed1 > 3) {
                if (flag_prohibition) {
                    if (/*prohibitionCloseTimer==null*/prohibitionCloseCurTime == 0) {
                        prohibitionCloseCountDownTimer(PROHIBITION_MAX_TIME);
                        prohibitionCloseTimer.start();
                    }

                }
            }

        } else if (mSafemode_speed == 30) {

            if (speed1 >= mSafemode_speed) {
                /**
                 * 倒计时进入禁止模式
                 */
                if (!flag_prohibition) {

                    if (prohibitionCurTime == 0) {
                        prohibitionCountDownTimer(PROHIBITION_MAX_TIME);
                        prohibitionTimer.start();
                    }
                    if (/*prohibitionCloseTimer != null*/ prohibitionCloseCurTime > 0/*&&prohibitionCloseCurTime<PROHIBITION_MAX_TIME*/) {
                        prohibitionClosePause = false;
                        if (prohibitionCloseTimer != null) {
                            prohibitionCloseTimer.cancel();
                        }

                        prohibitionCloseCurTime = 0;
                    }
                }
            }/*else if (speed1 <= 3) {
                        if (flag_prohibition) {
                            exitProhibition();
                            prohibitionClosePause = false;
                            prohibitionCloseTimer.cancel();
                            prohibitionPause = false;
                            prohibitionTimer.cancel();
                        }
                        if (!flag_prohibition && prohibitionCurTime>0 && prohibitionCurTime<60){
                            prohibitionPause = false;
                            prohibitionTimer.cancel();
                            prohibitionCurTime=0;

                        }
                    } */ else if (speed1 < mSafemode_speed && speed1 > 3) {
                if (flag_prohibition) {
                    if (/*prohibitionCloseTimer==null*/prohibitionCloseCurTime == 0) {
                        prohibitionCloseCountDownTimer(PROHIBITION_MAX_TIME);
                        prohibitionCloseTimer.start();
                    }

                }
            }

        }
    }

    private void speedingMode(float speed1) {
        Log.d(TAG, "speedingMode: speed1:" + speed1 + "------mSafemode_speed_limit:" + mSafemode_speed_limit);
        if (speed1 >= mSafemode_speed_limit) {
            if (!flag_over_speed) {
                if (speedingCurTime == 0) {
                    speedingDownTimer(SPEEDING_MAX_TIME);
                    speedingTimer.start();
                }
            }

        } else if (speed1 < mSafemode_speed_limit) {
            flag_over_speed = false;
            mLinearLayout_over_speed.setVisibility(View.GONE);
            if (/*speedingTimer != null*/speedingCurTime > 0 /*&& speedingCurTime<SPEEDING_MAX_TIME*/) {
                speedingPause = false;
                if (speedingTimer != null) {
                    speedingTimer.cancel();
                }

                speedingCurTime = 0;
            }
            if (mManager != null) {
                mManager.cancel(1);
            }
        }

    }

    private void prohibitionCountDownTimer(long maxTime) {
        prohibitionTimer = new CountDownTimer(maxTime, 1000) {
            @Override
            public void onTick(long maxTimeFinished) {
                prohibitionCurTime = maxTimeFinished;
                prohibitionPause = false;
            }

            @Override
            public void onFinish() {

                enterProhibition();

            }
        };
    }

    private void enterProhibition() {
        /**
         * 进入行车禁止模式
         * 1.通知状态栏显示行车禁止图标
         * 2.弹出行车禁止模式维持3s &&
         * 3.禁止按键:提示行车禁止&错误提示音-操作无效
         */
        Log.d(TAG, "onFinish: ---------->coming prohibitionCountDownTimer");
        flag_prohibition = true;
        prohibitionCurTime = 0;
        prohibitionCloseCurTime = 0;
        Intent intent = new Intent();
        intent.setAction("com.dream.modesafely");
        intent.putExtra("CAR_MODE_OPERATION", 1);
        sendBroadcast(intent);

        SystemProperties.set("sys.dream.key.disabled", "1");
        //Todo 2:
        mTextView.setText(R.string.operation_disabled_mode);
        mTextView.setTextSize(14.0f);
        mLinearLayout_exhibition.setVisibility(View.VISIBLE);

        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                mLinearLayout_exhibition.setVisibility(View.GONE);
            }
        }, 3000);
    }


    private void exitProhibition() {

        flag_prohibition = false;
        prohibitionCurTime = 0;
        prohibitionCloseCurTime = 0;

        Intent intent = new Intent();
        intent.setAction("com.dream.modesafely");
        intent.putExtra("CAR_MODE_OPERATION", 0);
        sendBroadcast(intent);

        SystemProperties.set("sys.dream.key.disabled", "0");
        mLinearLayout_exhibition.setVisibility(View.GONE);

            /*if (prohibitionTimer != null) {
                prohibitionPause = false;
                prohibitionTimer.cancel();
            }*/
    }

    private void prohibitionCloseCountDownTimer(long maxTime) {
        prohibitionCloseTimer = new CountDownTimer(maxTime, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                prohibitionCloseCurTime = millisUntilFinished;
                prohibitionClosePause = false;
            }

            @Override
            public void onFinish() {
                exitProhibition();

            }
        };
    }


    private void fatigueDownTimer(long maxTime) {
        fatigueTimer = new CountDownTimer(maxTime, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                fatigueCurTime = millisUntilFinished;
                fatiguePause = false;
            }

            @Override
            public void onFinish() {
                /**
                 * 进入疲劳驾驶模式
                 * 1.UI持续显示红色疲劳驾驶
                 * 2.LED灯变亮
                 *
                 */
                fatigueCurTime = 0;
                Log.d(TAG, "onFinish: ----------3333333");
                flag_fatigue_release = false;
                flag_fatigue = true;
                //Todo 1:疲劳驾驶
                fatigueFuction();

            }
        };
    }

    private void fatigueFuction() {

        if (!isScreenInteractive()) {
            acquireWakeLock();
            releaseWakeLock();
        }
        mLinearLayout_fatigue.setVisibility(View.VISIBLE);
        mLinearLayout_fatigue.setKeepScreenOn(true);

        mLinearLayout_release.setVisibility(View.GONE);
        //Todo 2:LED
        mManager1 = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        mNotification1 = new Notification(R.drawable.ic_launcher_foreground, "111111", System.currentTimeMillis());
        mNotification1.ledARGB = Color.RED;
        mNotification1.ledOnMS = 100;
        mNotification1.ledOffMS = 100;
        mNotification1.flags = Notification.FLAG_SHOW_LIGHTS;
        mManager1.notify(2, mNotification1);
    }

    private void fatigueDownReleaseTimer(long maxTime) {
        fatigueReleaseTimer = new CountDownTimer(maxTime, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                fatigueReleaseCurTime = millisUntilFinished;
                fatigueReleasePause = false;
                if (fatigueReleaseCurTime > 0) {
                    Log.d(TAG, "speedBelowZero: fatigueReleaseCurTime/60000= " + (fatigueReleaseCurTime * 1.0 / (long) 60000));
                    mTextViewTime.setText(String.valueOf((int) Math.ceil(fatigueReleaseCurTime * 1.0 / (long) 60000)));
                }
            }

            @Override
            public void onFinish() {
                /**
                 * 大的计时需要清零停止
                 * 对应弹框&led需要关闭
                 */

                fatigueCurTime = 0;
                fatigueReleaseCurTime = 0;
                flag_fatigue = false;
                flag_fatigue_release = true;
                if (mLinearLayout_fatigue.getVisibility() == 0x00000000) {
                    mLinearLayout_fatigue.setVisibility(View.GONE);
                }

                mLinearLayout_release.setVisibility(View.GONE);

                if (mManager1 != null) {
                    mManager1.cancel(2);
                }

            }
        };
    }

    private void speedingDownTimer(long maxTime) {
        speedingTimer = new CountDownTimer(maxTime, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                speedingCurTime = millisUntilFinished;
                speedingPause = false;
            }

            @Override
            public void onFinish() {
                Log.d(TAG, "onFinish: ------------->speedingCurTime");
                speedingCurTime = 0;
                flag_over_speed = true;
                /**
                 * 进入超速模式
                 *
                 * 1.LED灯
                 * 2.UI显示
                 * 3.屏幕保持常亮
                 */

                if (!isScreenInteractive()) {
                    acquireWakeLock();
                    releaseWakeLock();
                }

                mLinearLayout_over_speed.setVisibility(View.VISIBLE);
                mLinearLayout_over_speed.setKeepScreenOn(true);
                //Todo 2:LED
                mManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                mNotification = new Notification(R.drawable.ic_launcher_foreground, "111111", System.currentTimeMillis());
                mNotification.ledARGB = Color.RED;
                mNotification.ledOnMS = 100;
                mNotification.ledOffMS = 100;
                mNotification.flags = Notification.FLAG_SHOW_LIGHTS;
                mManager.notify(1, mNotification);

            }
        };
    }

    private class MyReceiver extends BroadcastReceiver {

        @Override
        public void onReceive(Context context, Intent intent) {

            String action = intent.getAction();
            Log.d(TAG, "onReceive: --------->action= " + action);
            if (action.equals(test_speed)) {
                Location mlocation = intent.getParcelableExtra("testspeed");
                Log.d(TAG, "onReceive: ----------->intent.getAction()= " + intent.getAction());
                Log.d(TAG, "onReceive: mlocation.getSpeed= " + mlocation.getSpeed());
                if (mlocation != null) {
                    mSpeedUtil.judgeLocation(mlocation);
                }
            } else if (action.equals(key_disabled)) {
                /**
                 * 进入按键禁止模式，再操作的时候，会有提示音&悬浮窗
                 */
                Log.d(TAG, "onReceive: ---------key_disabled receive from platform");
                mTextView.setText(R.string.operetion_disabled);
                mTextView.setTextSize(16.0f);
                if (mLinearLayout_exhibition.getVisibility() == 0x00000000) {
                    mLinearLayout_exhibition.setVisibility(View.GONE);
                    if (mCountDownVoice != null) {
                        mCountDownVoice.cancel();
                    }

                }
                mLinearLayout_exhibition.setVisibility(View.VISIBLE);
                initCountVoiceTimer(3000);
                mCountDownVoice.start();

                if (mMMediaPlayer != null) {
                    mMMediaPlayer.setLooping(false);
                    mMMediaPlayer.start();
                }

            } else if (action.equals(fatigue_time)) {
                Log.d(TAG, "onReceive: 214-----intent.getAction()=" + intent.getAction());
                FATIGUE_MAX_TIME = intent.getLongExtra("fatiguetime", 14400000);
                Log.d(TAG, "onReceive: -------fatigue--receive ----FATIGUE_MAX_TIME:" + FATIGUE_MAX_TIME);
            } else if (action.equals(p1_listener)) {

                Log.d(TAG, "onReceive: ------:" + intent.getStringExtra("p1"));
                if (intent.getStringExtra("p1").equals("p1") && mLinearLayout_fatigue.getVisibility() == 0x00000000) {
                    mLinearLayout_fatigue.setVisibility(View.GONE);
                    if (mManager1 != null) {
                        mManager1.cancel(2);

                    }
                    flag_fatigue=false;
                    fatiguePause = false;
                    if (fatigueTimer != null) {
                        fatigueTimer.cancel();
                    }
                    fatigueCurTime = 0;

                    fatigueReleasePause = false;
                    if (fatigueReleaseTimer != null) {
                        fatigueReleaseTimer.cancel();
                    }
                    fatigueReleaseCurTime = 0;



                }
            }

        }
    }

    public void GPSTimer(long time){
        GpsTimer=new CountDownTimer(time,1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                gpsReleaseTime=millisUntilFinished;
            }

            @Override
            public void onFinish() {
                Log.d(TAG, "GpsTimer onFinish: not receive GPS signal over 30s");
                gpsReleaseTime=0;
                gps_unreachable_flag=true;
                first_in=true;
            }
        };

    }

    public void initSensor(){
        accelerometer = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        accelerometer.registerListener(sensorEventListener, accelerometer.getDefaultSensor(Sensor.TYPE_ACCELEROMETER), SensorManager.SENSOR_DELAY_UI);
    }

    SensorEventListener sensorEventListener=new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            int sensorType = event.sensor.getType();
            if(sensorType==Sensor.TYPE_ACCELEROMETER){
                float[] values=event.values;

                if((Math.abs(xpre-values[0])>=abs || Math.abs(ypre-values[1])>=abs || Math.abs(zpre-values[2])>=abs)
                        &&gps_unreachable_flag &&gpsReleaseTime==0&&!first_in){//倒计时完毕,抖动大于x，并且不是第一次进入
                    /**
                     *condition1:安全模式开关全打开
                     */
                    if (mSafemode_op_forbid_enabled > 0 && mSafemode_tired_alarm_enabled > 0 && mSafemode_speed_alarm_enabled > 0) {

                            Log.d(TAG, "enterFatigueMode:  " + "--FATIGUE_RELEASE_MAX_TIME=" + FATIGUE_RELEASE_MAX_TIME + "--FATIGUE_MAX_TIME=" + FATIGUE_MAX_TIME + "---mSafemode_tired_time=" + mSafemode_tired_time * 60 * 1000);
                            enterFatigueMode();
                            prohibitionMode(10);//无gps信号并且在运动默认低速行驶
                            speedingMode(10);

                    } else if (mSafemode_op_forbid_enabled > 0 && mSafemode_tired_alarm_enabled > 0 && mSafemode_speed_alarm_enabled <= 0) {

                            Log.d(TAG, "speed: ------FATIGUE_MAX_TIME:" + FATIGUE_MAX_TIME);
                            enterFatigueMode();
                            prohibitionMode(10);

                    } else if (mSafemode_op_forbid_enabled > 0 && mSafemode_tired_alarm_enabled <= 0 && mSafemode_speed_alarm_enabled > 0) {

                            Log.d(TAG, "speed: ------FATIGUE_MAX_TIME:" + FATIGUE_MAX_TIME);
                            prohibitionMode(10);
                            speedingMode(10);

                    } else if (mSafemode_op_forbid_enabled <= 0 && mSafemode_tired_alarm_enabled > 0 && mSafemode_speed_alarm_enabled > 0) {

                            Log.d(TAG, "speed: ------FATIGUE_MAX_TIME:" + FATIGUE_MAX_TIME);
                            enterFatigueMode();
                            speedingMode(10);

                    } else if (mSafemode_op_forbid_enabled > 0 && mSafemode_tired_alarm_enabled <= 0 && mSafemode_speed_alarm_enabled <= 0) {

                            Log.d(TAG, "speed: ------FATIGUE_MAX_TIME:" + FATIGUE_MAX_TIME);
                            prohibitionMode(10);

                    } else if (mSafemode_op_forbid_enabled <= 0 && mSafemode_tired_alarm_enabled > 0 && mSafemode_speed_alarm_enabled <= 0) {

                            enterFatigueMode();

                    } else if (mSafemode_op_forbid_enabled <= 0 && mSafemode_tired_alarm_enabled <= 0 && mSafemode_speed_alarm_enabled > 0) {

                            speedingMode(10);

                    }
                }else if(gps_unreachable_flag&&gpsReleaseTime==0&&first_in){//倒计时完毕，第一次进入
                    first_in=false;
                }else if(gps_unreachable_flag&&gpsReleaseTime==0&&!first_in){//倒计时完毕，非第一次进入，并且抖动小于x
                    speedBelowZero();
                    if (mSafemode_op_forbid_enabled <= 0 && mSafemode_tired_alarm_enabled <= 0 && mSafemode_speed_alarm_enabled > 0){
                        speedingMode(10);
                    }
                }
                xpre=values[0];
                ypre=values[1];
                zpre=values[2];
            }
        }

        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {

        }
    };


}