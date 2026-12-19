/*
 * File:    InventoryActivity.java
 * Author:  Jared Reiman
 * Date:    November 20, 2026
 * Version: 2.0
 * Purpose: Shows the inventory list with search, edit, +/- buttons, and delete confirmation.
 */

package com.snhu.warehousetrack;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CursorAdapter;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.Toast;

public class InventoryActivity extends AppCompatActivity {

    private UserDatabaseHelper dbHelper;
    private CursorAdapter adapter;
    private EditText editSearch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inventory);

        dbHelper = new UserDatabaseHelper(this);

        ListView listViewInventory = findViewById(R.id.listViewInventory);
        Button buttonAddItem = findViewById(R.id.buttonAddItem);

        // Create the adapter once and reuse it
        adapter = createAdapter();
        listViewInventory.setAdapter(adapter);

        // Filter the list as the user types
        editSearch = findViewById(R.id.editTextSearch);
        editSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                loadInventory();
            }
        });

        buttonAddItem.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddItemActivity.class);
            startActivity(intent);
        });
    }

    // Reload the list when the screen comes back into view
    @Override
    protected void onResume() {
        super.onResume();
        loadInventory();
    }

    // Close the cursor and database when the screen is closed
    @Override
    protected void onDestroy() {
        adapter.changeCursor(null);
        dbHelper.close();
        super.onDestroy();
    }

    // Load items (filtered if there is search text), changeCursor closes the old cursor
    private void loadInventory() {
        String searchText = editSearch.getText().toString().trim();
        if (searchText.isEmpty()) {
            adapter.changeCursor(dbHelper.getAllItems());
        } else {
            adapter.changeCursor(dbHelper.searchItems(searchText));
        }
    }

    // Build the adapter that fills in each row of the list
    private CursorAdapter createAdapter() {
        return new CursorAdapter(this, null, 0) {

            @Override
            public View newView(Context context, Cursor cursor, ViewGroup parent) {
                return getLayoutInflater().inflate(R.layout.item_inventory_row, parent, false);
            }

            @Override
            public void bindView(View view, Context context, Cursor cursor) {
                TextView textItemName  = view.findViewById(R.id.textViewItemName);
                TextView textQuantity  = view.findViewById(R.id.textViewQuantity);
                Button buttonDelete    = view.findViewById(R.id.buttonDelete);
                Button buttonIncrement = view.findViewById(R.id.buttonIncrement);
                Button buttonDecrement = view.findViewById(R.id.buttonDecrement);

                // Get the data from the cursor
                String itemName = cursor.getString(cursor.getColumnIndexOrThrow(UserDatabaseHelper.COLUMN_ITEM_NAME));
                int quantity    = cursor.getInt(cursor.getColumnIndexOrThrow(UserDatabaseHelper.COLUMN_QUANTITY));
                int itemId      = cursor.getInt(cursor.getColumnIndexOrThrow(UserDatabaseHelper.COLUMN_ID));

                textItemName.setText(itemName);
                textQuantity.setText(String.valueOf(quantity));

                // Tap the name to edit it
                textItemName.setOnClickListener(v -> showEditDialog(itemId, itemName));

                // Add one, up to the max
                buttonIncrement.setOnClickListener(v -> {
                    dbHelper.updateQuantity(itemId, InputValidator.increase(quantity));
                    loadInventory();
                });

                // Subtract one, and send an SMS if it hits zero
                buttonDecrement.setOnClickListener(v -> {
                    if (quantity > 0) {
                        int newQuantity = InputValidator.decrease(quantity);
                        dbHelper.updateQuantity(itemId, newQuantity);
                        if (newQuantity == 0) {
                            boolean sent = SmsNotifier.sendLowStockAlert(InventoryActivity.this, itemName);
                            if (!sent) {
                                showMessage(itemName + " is out of stock.");
                            }
                        }
                        loadInventory();
                    }
                });

                // Ask before deleting
                buttonDelete.setOnClickListener(v -> confirmDelete(itemId, itemName));
            }
        };
    }

    // Show an "Are you sure?" message before deleting an item
    private void confirmDelete(int itemId, String itemName) {
        new AlertDialog.Builder(this)
                .setTitle("Delete item")
                .setMessage("Are you sure you want to delete \"" + itemName + "\"?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    dbHelper.deleteItem(itemId);
                    loadInventory();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // Show a box to change an item's name
    private void showEditDialog(int itemId, String currentName) {
        EditText input = new EditText(this);
        input.setText(currentName);
        input.setSelection(currentName.length());

        new AlertDialog.Builder(this)
                .setTitle("Edit item name")
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {
                    String newName = input.getText().toString().trim();
                    if (!InputValidator.isValidItemName(newName)) {
                        showMessage("Item name must be 1 to " + InputValidator.MAX_ITEM_NAME_LENGTH + " characters.");
                    } else if (dbHelper.itemExists(newName, itemId)) {
                        showMessage("An item with that name already exists.");
                    } else if (dbHelper.updateItemName(itemId, newName)) {
                        loadInventory();
                    } else {
                        showMessage("Could not save the change. Please try again.");
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // Show a short pop-up message at the bottom of the screen
    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}