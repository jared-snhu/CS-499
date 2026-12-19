/*
 * File:    InputValidatorTest.java
 * Author:  Jared Reiman
 * Date:    November 20, 2026
 * Version: 2.0
 * Purpose: JUnit tests for the InputValidator class.
 */

package com.snhu.warehousetrack;

import static org.junit.Assert.*;

import org.junit.Test;

// Tests for the InputValidator class
public class InputValidatorTest {

    // Password tests
    @Test
    public void shortPasswordIsRejected() {
        assertFalse(InputValidator.isValidPassword("abc"));
    }

    @Test
    public void longEnoughPasswordIsAccepted() {
        assertTrue(InputValidator.isValidPassword("password1"));
    }

    @Test
    public void nullPasswordIsRejected() {
        assertFalse(InputValidator.isValidPassword(null));
    }

    // Item name tests
    @Test
    public void blankItemNameIsRejected() {
        assertFalse(InputValidator.isValidItemName("   "));
    }

    @Test
    public void normalItemNameIsAccepted() {
        assertTrue(InputValidator.isValidItemName("Box Cutter"));
    }

    @Test
    public void tooLongItemNameIsRejected() {
        String longName = "a".repeat(InputValidator.MAX_ITEM_NAME_LENGTH + 1);
        assertFalse(InputValidator.isValidItemName(longName));
    }

    // Quantity tests
    @Test
    public void validQuantityIsParsed() {
        assertEquals(25, InputValidator.parseQuantity("25"));
    }

    @Test
    public void hugeNumberDoesNotCrash() {
        assertEquals(-1, InputValidator.parseQuantity("99999999999"));
    }

    @Test
    public void textQuantityIsRejected() {
        assertEquals(-1, InputValidator.parseQuantity("abc"));
    }

    @Test
    public void negativeQuantityIsRejected() {
        assertEquals(-1, InputValidator.parseQuantity("-5"));
    }

    @Test
    public void quantityOverMaxIsRejected() {
        assertEquals(-1, InputValidator.parseQuantity(String.valueOf(InputValidator.MAX_QUANTITY + 1)));
    }

    // + and - button tests
    @Test
    public void decreaseStopsAtZero() {
        assertEquals(0, InputValidator.decrease(0));
    }

    @Test
    public void decreaseSubtractsOne() {
        assertEquals(4, InputValidator.decrease(5));
    }

    @Test
    public void increaseStopsAtMax() {
        assertEquals(InputValidator.MAX_QUANTITY, InputValidator.increase(InputValidator.MAX_QUANTITY));
    }

    @Test
    public void increaseAddsOne() {
        assertEquals(6, InputValidator.increase(5));
    }
}