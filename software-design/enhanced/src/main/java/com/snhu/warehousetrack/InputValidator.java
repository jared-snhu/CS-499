/*
 * File:    InputValidator.java
 * Author:  Jared Reiman
 * Date:    November 20, 2026
 * Version: 2.0
 * Purpose: Rules for checking passwords, item names, and quantities.
 */

package com.snhu.warehousetrack;

// Rules for checking user input
public class InputValidator {

    public static final int MIN_PASSWORD_LENGTH = 8;
    public static final int MAX_ITEM_NAME_LENGTH = 50;
    public static final int MAX_QUANTITY = 10000;

    // Password must be at least 8 characters
    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= MIN_PASSWORD_LENGTH;
    }

    // Item name can't be blank or too long
    public static boolean isValidItemName(String name) {
        if (name == null) return false;
        String trimmed = name.trim();
        return !trimmed.isEmpty() && trimmed.length() <= MAX_ITEM_NAME_LENGTH;
    }

    // Turn text into a quantity, returns -1 if it isn't valid
    public static int parseQuantity(String text) {
        if (text == null) return -1;
        try {
            int quantity = Integer.parseInt(text.trim());
            if (quantity < 0 || quantity > MAX_QUANTITY) return -1;
            return quantity;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // Add one, but don't go over the max
    public static int increase(int quantity) {
        return Math.min(quantity + 1, MAX_QUANTITY);
    }

    // Subtract one, but don't go below zero
    public static int decrease(int quantity) {
        return Math.max(quantity - 1, 0);
    }
}