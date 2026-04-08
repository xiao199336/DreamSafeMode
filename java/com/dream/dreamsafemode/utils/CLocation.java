package com.dream.dreamsafemode.utils;

import android.location.Location;
import android.util.Log;

public class CLocation extends Location {

    private static final String TAG = "CLocation";
    private boolean bUseMetricUnits = false;

    public CLocation(Location location) {
        this(location, true);
    }

    public CLocation(Location location, boolean bUseMetricUnits) {

        super(location);
        this.bUseMetricUnits = bUseMetricUnits;
    }


    public boolean getUseMetricUnits() {
        return this.bUseMetricUnits;
    }

    public void setUseMetricunits(boolean bUseMetricUntis) {
        this.bUseMetricUnits = bUseMetricUntis;
    }

    @Override
    public float distanceTo(Location dest) {

        float nDistance = super.distanceTo(dest);
        if (!this.getUseMetricUnits()) {
            Log.d(TAG, "distanceTo: -------------->!this.getUseMetricUnits()");
            //Convert meters to feet
            nDistance = nDistance * 3.28083989501312f;
        }
        return nDistance;
    }

    @Override
    public float getAccuracy() {

        float nAccuracy = super.getAccuracy();
        Log.d(TAG, "getAccuracy: ---------");
        if (!this.getUseMetricUnits()) {
            Log.d(TAG, "getAccuracy: ---------");
            //Convert meters to feet
            nAccuracy = nAccuracy * 3.28083989501312f;
        }
        return nAccuracy;
    }

    @Override
    public double getAltitude() {

        double nAltitude = super.getAltitude();
        Log.d(TAG, "getAltitude: -------->");
        if (!this.getUseMetricUnits()) {

            Log.d(TAG, "getAltitude: -------->");
            //Convert meters to feet
            nAltitude = nAltitude * 3.28083989501312d;
        }
        return nAltitude;
    }

    @Override
    public float getSpeed() {

        Log.d(TAG, "getSpeed: -------->");
        float nSpeed = super.getSpeed() * 3.6f;
        return nSpeed;
    }


}