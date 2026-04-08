package com.dream.dreamsafemode.utils;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.GpsStatus;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.util.Log;

import androidx.core.app.ActivityCompat;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Formatter;
import java.util.List;
import java.util.Locale;

public class SpeedUtil {

    private static final String TAG = "SpeedUtil";
    private String mSpeed;

    private List<IGpsSpeedListener> IGpsSpeedList = new ArrayList<>();

    public String getStrCurrentSpeed() {
        return mStrCurrentSpeed;
    }

    private String mStrCurrentSpeed;

    public SpeedUtil(Context context) {
        LocationManager locationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {

            return;
        }
        locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, mLocationListener);
    }

    public void addGpsSpeedListener(IGpsSpeedListener listener) {
        IGpsSpeedList.add(listener);
    }

    public void removeGpsSpeedListener(IGpsSpeedListener listener) {

        if (IGpsSpeedList.contains(listener)) {
            IGpsSpeedList.remove(listener);
        }
    }

    private LocationListener mLocationListener = new LocationListener() {
        @Override
        public void onLocationChanged(Location location) {
            judgeLocation(location);
        }

        @Override
        public void onStatusChanged(String provider, int status, Bundle extras) {

        }

        @Override
        public void onProviderEnabled(String provider) {

        }

        @Override
        public void onProviderDisabled(String provider) {

        }
    };

    public void judgeLocation(Location location) {
        if (location != null) {
            CLocation myLocation = new CLocation(location, false);
            /*updateSpeed(myLocation);*/

            float nCurrentSpeed = 0;

            Log.d(TAG, "updateSpeed: --------->myLocation= " + myLocation);
            if (myLocation != null) {
                Log.d(TAG, "updateSpeed: -----> location.getSpeed= "+location.getSpeed());
                myLocation.setUseMetricunits(useMetricUnits());
                nCurrentSpeed = location.getSpeed()*3.6f;
                Log.d(TAG, "location.getSpeed--- nCurrentSpeed= "+nCurrentSpeed);
            }

//            Formatter fmt = new Formatter(new StringBuilder());
//            fmt.format(Locale.US, "%5.1f", nCurrentSpeed);
            mStrCurrentSpeed =Float.toString(nCurrentSpeed);
//            Log.d(TAG, "judgeLocation: -----mStrCurrentSpeed1= "+mStrCurrentSpeed);
//            mStrCurrentSpeed = BigDecimal.valueOf(Double.parseDouble(mStrCurrentSpeed)).stripTrailingZeros().toPlainString();
//            Log.d(TAG, "updateSpeed: ----------->strCurrentSpeed:" + mStrCurrentSpeed);

            for (IGpsSpeedListener gpsSpeedListener : IGpsSpeedList) {
                gpsSpeedListener.speed(mStrCurrentSpeed);
            }

        } /*else {
            //Todo 切换加速度计
            Log.d(TAG, "judgeLocation:判断location是否为空 ------->locaiton= " + location);
            for (IGpsSpeedListener gpsSpeedListener : IGpsSpeedList) {
                gpsSpeedListener.speed(mStrCurrentSpeed);
            }
        }*/
    }


    private GpsStatus.Listener mListene = new GpsStatus.Listener() {
        @Override
        public void onGpsStatusChanged(int event) {

        }
    };

    public void updateSpeed(CLocation location) {

        float nCurrentSpeed = 0;

        Log.d(TAG, "updateSpeed: --------->");
        if (location != null) {
            Log.d(TAG, "updateSpeed: -----> location != null");
            location.setUseMetricunits(this.useMetricUnits());
            nCurrentSpeed = location.getSpeed();
        }

        Formatter fmt = new Formatter(new StringBuilder());
        fmt.format(Locale.US, "%5.1f", nCurrentSpeed);
        String strCurrentSpeed = fmt.toString();
        strCurrentSpeed = BigDecimal.valueOf(Double.parseDouble(strCurrentSpeed)).stripTrailingZeros().toPlainString();

        Log.d(TAG, "updateSpeed: ----------->strCurrentSpeed:" + strCurrentSpeed);
        String strUnits = "miles/hour";
        {
            Log.d(TAG, "updateSpeed: --------------------> this.useMetricUnits()");
            strUnits = "km/hour";
        }


        mSpeed = strCurrentSpeed;

    }

    public String getSpeed() {

        return mSpeed;
    }

    private boolean useMetricUnits() {

        return true;
    }
}

