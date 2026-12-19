/*
 * File:    SmsNotifier.java
 * Author:  Jared Reiman
 * Date:    November 20, 2026
 * Version: 2.0
 * Purpose: Sends low-stock text message alerts.
 */

package com.snhu.warehousetrack;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.telephony.SmsManager;
import android.util.Log;
import androidx.core.content.ContextCompat;

// Sends low-stock text message alerts
public class SmsNotifier {

    private static final String TAG = "SmsNotifier";

    // Phone number that gets the alerts (test number)
    public static final String ALERT_PHONE_NUMBER = "5551234567";

    // Send an alert if SMS is allowed, returns true if it was sent
    public static boolean sendLowStockAlert(Context context, String itemName) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        try {
            SmsManager smsManager = getSmsManager(context);
            smsManager.sendTextMessage(ALERT_PHONE_NUMBER, null,
                    "Low stock alert: " + itemName + " has reached zero.", null, null);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Could not send SMS", e);
            return false;
        }
    }

    // Newer phones use a different way to get the SmsManager
    private static SmsManager getSmsManager(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return context.getSystemService(SmsManager.class);
        }
        return SmsManager.getDefault();
    }
}