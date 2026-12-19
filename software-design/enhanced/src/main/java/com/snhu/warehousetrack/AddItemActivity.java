/*
 * File:    AddItemActivity.java
 * Author:  Jared Reiman
 * Date:    November 20, 2026
 * Version: 2.0
 * Purpose: Screen for adding a new item. Checks the name and quantity before saving.
 */

package com.snhu.warehousetrack;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class AddItemActivity extends AppCompatActivity {

    // UI
    private EditText editItemName, editQuantity;
    private TextView textError;

    // DB helper
    private UserDatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_item);

        dbHelper = new UserDatabaseHelper(this);

        editItemName = findViewById(R.id.editTextItemName);
        editQuantity = findViewById(R.id.editTextQuantity);
        textError    = findViewById(R.id.textViewError);

        Button buttonSave   = findViewById(R.id.buttonSave);
        Button buttonCancel = findViewById(R.id.buttonCancel);

        // Save item to DB when save is clicked
        buttonSave.setOnClickListener(v -> handleSave());

        // Go back to inventory screen without saving
        buttonCancel.setOnClickListener(v -> finish());
    }

    // Save button click
    private void handleSave() {
        String itemName  = editItemName.getText().toString().trim();
        String qtyString = editQuantity.getText().toString().trim();

        // Check if fields are empty
        if (itemName.isEmpty() || qtyString.isEmpty()) {
            showError("Please fill in all fields.");
            return;
        }

        // Check the item name
        if (!InputValidator.isValidItemName(itemName)) {
            showError("Item name must be " + InputValidator.MAX_ITEM_NAME_LENGTH + " characters or less.");
            return;
        }

        // Check the quantity
        int quantity = InputValidator.parseQuantity(qtyString);
        if (quantity == -1) {
            showError("Quantity must be a number from 0 to " + InputValidator.MAX_QUANTITY + ".");
            return;
        }

        // Don't allow duplicate item names
        if (dbHelper.itemExists(itemName)) {
            showError("An item with that name already exists.");
            return;
        }

        // Save the item and tell the user if it failed
        if (dbHelper.addItem(itemName, quantity)) {
            finish();
        } else {
            showError("Could not save the item. Please try again.");
        }
    }

    // Close the database when the screen is closed
    @Override
    protected void onDestroy() {
        dbHelper.close();
        super.onDestroy();
    }

    // Display error message
    private void showError(String message) {
        textError.setText(message);
        textError.setVisibility(View.VISIBLE);
    }
}