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

        // Convert quantity to an integer
        int quantity = Integer.parseInt(qtyString);

        // Add item to DB, go back to inventory
        dbHelper.addItem(itemName, quantity);
        finish();
    }

    // Display error message
    private void showError(String message) {
        textError.setText(message);
        textError.setVisibility(View.VISIBLE);
    }
}