package com.snhu.warehousetrack;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private EditText editUsername, editPassword, editConfirmPassword;
    private TextView textError;

    private UserDatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new UserDatabaseHelper(this);

        // Connect UI elements to their IDs in the layout
        editUsername        = findViewById(R.id.editTextUsername);
        editPassword        = findViewById(R.id.editTextPassword);
        editConfirmPassword = findViewById(R.id.editTextConfirmPassword);
        textError           = findViewById(R.id.textViewError);

        Button buttonLogin  = findViewById(R.id.buttonLogin);
        Button buttonCreate = findViewById(R.id.buttonCreateAccount);

        // Click listeners for both buttons
        buttonLogin.setOnClickListener(v -> handleLogin());
        buttonCreate.setOnClickListener(v -> handleCreateAccount());
    }

    // Handle login button click
    private void handleLogin() {
        String username = editUsername.getText().toString().trim();
        String password = editPassword.getText().toString().trim();

        if (username.isEmpty() || password.isEmpty()) {
            showError("Please enter your username and password.");
            return;
        }

        // Check login against the DB
        if (dbHelper.checkLogin(username, password)) {
            Intent intent = new Intent(this, SmsActivity.class);
            startActivity(intent);
            finish();
        } else {
            showError("Incorrect username or password.");
        }
    }

    // Create account button click
    private void handleCreateAccount() {
        String username = editUsername.getText().toString().trim();
        String password = editPassword.getText().toString().trim();
        String confirm = editConfirmPassword.getText().toString().trim();

        if (username.isEmpty() || password.isEmpty() || confirm.isEmpty()) {
            showError("Please fill in all fields to create an account.");
            return;
        }

        // Check password match
        if (!password.equals(confirm)) {
            showError("Passwords do not match.");
            return;
        }

        // Add user to DB
        if (dbHelper.addUser(username, password)) {
            Intent intent = new Intent(this, SmsActivity.class);
            startActivity(intent);
            finish();
        } else {
            showError("Username already taken. Please choose another.");
        }
    }

    // Display error message
    private void showError(String message) {
        textError.setText(message);
        textError.setVisibility(View.VISIBLE);
    }
}
