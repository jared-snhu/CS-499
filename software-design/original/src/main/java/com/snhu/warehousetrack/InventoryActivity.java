package com.snhu.warehousetrack;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CursorAdapter;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class InventoryActivity extends AppCompatActivity {

    private ListView listViewInventory;

    private UserDatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inventory);

        dbHelper = new UserDatabaseHelper(this);

        listViewInventory = findViewById(R.id.listViewInventory);
        Button buttonAddItem = findViewById(R.id.buttonAddItem);

        // Load inventory items from the DB
        loadInventory();

        buttonAddItem.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddItemActivity.class);
            startActivity(intent);
        });
    }

    // Reload inventory list when the screen comes back into view
    @Override
    protected void onResume() {
        super.onResume();
        loadInventory();
    }

    // Load all items from the DB and display them in the list
    private void loadInventory() {
        Cursor cursor = dbHelper.getAllItems();

        // Adapter to bind cursor data to each row layout
        CursorAdapter adapter = new CursorAdapter(this, cursor, 0) {

            @Override
            public View newView(android.content.Context context, Cursor cursor, ViewGroup parent) {
                return getLayoutInflater().inflate(R.layout.item_inventory_row, parent, false);
            }

            @Override
            public void bindView(View view, android.content.Context context, Cursor cursor) {
                TextView textItemName    = view.findViewById(R.id.textViewItemName);
                TextView textQuantity    = view.findViewById(R.id.textViewQuantity);
                Button buttonDelete      = view.findViewById(R.id.buttonDelete);
                Button buttonIncrement   = view.findViewById(R.id.buttonIncrement);
                Button buttonDecrement   = view.findViewById(R.id.buttonDecrement);

                // Get the data from the cursor
                String itemName = cursor.getString(cursor.getColumnIndexOrThrow(UserDatabaseHelper.COLUMN_ITEM_NAME));
                int quantity    = cursor.getInt(cursor.getColumnIndexOrThrow(UserDatabaseHelper.COLUMN_QUANTITY));
                int itemId      = cursor.getInt(cursor.getColumnIndexOrThrow(UserDatabaseHelper.COLUMN_ID));

                // Set the data to the views
                textItemName.setText(itemName);
                textQuantity.setText(String.valueOf(quantity));

                // Increase quantity when + is clicked
                buttonIncrement.setOnClickListener(v -> {
                    dbHelper.updateQuantity(itemId, quantity + 1);
                    loadInventory();
                });

                // Decrease quantity when - is clicked, but not below zero
                buttonDecrement.setOnClickListener(v -> {
                    if (quantity > 0) {
                        int newQuantity = quantity - 1;
                        dbHelper.updateQuantity(itemId, newQuantity);
                        // Send SMS alert if quantity has reached zero
                        if (newQuantity == 0) {
                            SmsActivity.sendLowStockSms(InventoryActivity.this, itemName);
                        }
                        loadInventory();
                    }
                });

                // Delete the item when the delete button is clicked
                buttonDelete.setOnClickListener(v -> {
                    dbHelper.deleteItem(itemId);
                    loadInventory();
                });
            }
        };

        listViewInventory.setAdapter(adapter);
    }
}