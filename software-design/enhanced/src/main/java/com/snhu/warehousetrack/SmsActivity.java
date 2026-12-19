/*
 * File:    SmsActivity.java
 * Author:  Jared Reiman
 * Date:    November 20, 2026
 * Version: 2.0
 * Purpose: Asks the user for permission to send low-stock text alerts.
 */

package com.snhu.warehousetrack;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class SmsActivity extends AppCompatActivity {

    // Request for SMS permission
    private static final int SMS_PERMISSION_CODE = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sms);

        Button buttonAllow = findViewById(R.id.buttonAllowSms);
        Button buttonDeny  = findViewById(R.id.buttonDenySms);

        // Request SMS when allow is clicked
        buttonAllow.setOnClickListener(v -> requestSmsPermission());

        // Continue without SMS when deny is clicked
        buttonDeny.setOnClickListener(v -> {
            Toast.makeText(this,
                    "SMS notifications disabled. App will continue without them.",
                    Toast.LENGTH_LONG).show();
            goToInventory();
        });
    }

    // Request the SEND_SMS permission from the user
    private void requestSmsPermission() {
        // Check if permission has already been granted
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                == PackageManager.PERMISSION_GRANTED) {
            // Permission granted, go to inventory
            Toast.makeText(this, "SMS notifications enabled.", Toast.LENGTH_SHORT).show();
            goToInventory();
        } else {
            // Ask user for permission
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.SEND_SMS},
                    SMS_PERMISSION_CODE);
        }
    }

    // User's response to permission request
    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == SMS_PERMISSION_CODE) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // User granted permission
                Toast.makeText(this, "SMS notifications enabled.", Toast.LENGTH_SHORT).show();
            } else {
                // User denied permission, app continues without SMS
                Toast.makeText(this,
                        "SMS notifications disabled. App will continue without them.",
                        Toast.LENGTH_LONG).show();
            }
            // Go to inventory either way
            goToInventory();
        }
    }

    // Inventory screen
    private void goToInventory() {
        Intent intent = new Intent(this, InventoryActivity.class);
        startActivity(intent);
        finish();
    }
}