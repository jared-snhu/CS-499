/*
 * File:    UserDatabaseHelper.java
 * Author:  Jared Reiman
 * Date:    November 20, 2026
 * Version: 2.0
 * Purpose: Creates and manages the SQLite database for users and inventory items.
 */

package com.snhu.warehousetrack;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class UserDatabaseHelper extends SQLiteOpenHelper {

    // DB name and version
    private static final String DATABASE_NAME = "warehouse.db";
    private static final int DATABASE_VERSION = 3;

    // Users table
    public static final String TABLE_USERS = "users";
    public static final String COLUMN_USERNAME = "username";
    public static final String COLUMN_SALT = "salt";
    public static final String COLUMN_PASSWORD_HASH = "password_hash";

    // Inventory table
    public static final String TABLE_INVENTORY = "inventory";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_ITEM_NAME = "item_name";
    public static final String COLUMN_QUANTITY = "quantity";

    public UserDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // Create both tables when the DB is made
    @Override
    public void onCreate(SQLiteDatabase db) {
        // Create users table
        String createUsers = "CREATE TABLE IF NOT EXISTS " + TABLE_USERS + " (" +
                COLUMN_USERNAME + " TEXT PRIMARY KEY, " +
                COLUMN_SALT + " TEXT NOT NULL, " +
                COLUMN_PASSWORD_HASH + " TEXT NOT NULL)";
        db.execSQL(createUsers);

        // Create inventory table
        String createInventory = "CREATE TABLE IF NOT EXISTS " + TABLE_INVENTORY + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_ITEM_NAME + " TEXT NOT NULL, " +
                COLUMN_QUANTITY + " INTEGER NOT NULL)";
        db.execSQL(createInventory);
    }

    // Rebuild the users table for hashed passwords, but keep the inventory
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 3) {
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
            onCreate(db);
        }
    }

    // Check the typed password against the saved salt and hash
    public boolean checkLogin(String username, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS,
                new String[]{COLUMN_SALT, COLUMN_PASSWORD_HASH},
                COLUMN_USERNAME + "=?",
                new String[]{username},
                null, null, null);

        boolean valid = false;
        if (cursor.moveToFirst()) {
            String salt = cursor.getString(0);
            String savedHash = cursor.getString(1);
            valid = PasswordHasher.verifyPassword(password, salt, savedHash);
        }
        cursor.close();
        return valid;
    }

    // Check if a username already exists in the DB
    public boolean userExists(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS,
                null,
                COLUMN_USERNAME + "=?",
                new String[]{username},
                null, null, null);
        boolean found = cursor.getCount() > 0;
        cursor.close();
        return found;
    }

    // Add a new user with a hashed password, returns false if username is taken
    public boolean addUser(String username, String password) {
        if (userExists(username)) return false;
        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hashPassword(password, salt);

        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_USERNAME, username);
        values.put(COLUMN_SALT, salt);
        values.put(COLUMN_PASSWORD_HASH, hash);
        long result = db.insert(TABLE_USERS, null, values);
        return result != -1;
    }

    // Add new item to inventory
    public boolean addItem(String itemName, int quantity) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_ITEM_NAME, itemName);
        values.put(COLUMN_QUANTITY, quantity);
        long result = db.insert(TABLE_INVENTORY, null, values);
        return result != -1;
    }

    // Check if an item with this name already exists (not case-sensitive)
    public boolean itemExists(String itemName) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_INVENTORY,
                null,
                COLUMN_ITEM_NAME + "=? COLLATE NOCASE",
                new String[]{itemName},
                null, null, null);
        boolean found = cursor.getCount() > 0;
        cursor.close();
        return found;
    }

    // Check if a different item already uses this name (for editing)
    public boolean itemExists(String itemName, int ignoreId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_INVENTORY,
                null,
                COLUMN_ITEM_NAME + "=? COLLATE NOCASE AND " + COLUMN_ID + "!=?",
                new String[]{itemName, String.valueOf(ignoreId)},
                null, null, null);
        boolean found = cursor.getCount() > 0;
        cursor.close();
        return found;
    }

    // Change an item's name, returns true if it worked
    public boolean updateItemName(int id, String newName) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_ITEM_NAME, newName);
        int rows = db.update(TABLE_INVENTORY, values, COLUMN_ID + "=?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    // Delete an item from inventory by id
    public void deleteItem(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_INVENTORY, COLUMN_ID + "=?", new String[]{String.valueOf(id)});
    }

    // Update quantity of item by id
    public void updateQuantity(int id, int newQuantity) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_QUANTITY, newQuantity);
        db.update(TABLE_INVENTORY, values, COLUMN_ID + "=?", new String[]{String.valueOf(id)});
    }

    // Get items whose name contains the search text
    public Cursor searchItems(String searchText) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.query(TABLE_INVENTORY,
                null,
                COLUMN_ITEM_NAME + " LIKE ?",
                new String[]{"%" + searchText + "%"},
                null, null, null);
    }

    // Get all items from the inventory as a Cursor
    public Cursor getAllItems() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.query(TABLE_INVENTORY, null, null, null, null, null, null);
    }
}