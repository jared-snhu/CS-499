/*
 * File:    PasswordHasherTest.java
 * Author:  Jared Reiman
 * Date:    November 20, 2026
 * Version: 2.0
 * Purpose: JUnit tests for the PasswordHasher class.
 */

package com.snhu.warehousetrack;

import static org.junit.Assert.*;

import org.junit.Test;

// Tests for the PasswordHasher class
public class PasswordHasherTest {

    @Test
    public void correctPasswordIsAccepted() {
        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hashPassword("password123", salt);
        assertTrue(PasswordHasher.verifyPassword("password123", salt, hash));
    }

    @Test
    public void wrongPasswordIsRejected() {
        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hashPassword("password123", salt);
        assertFalse(PasswordHasher.verifyPassword("wrongpass1", salt, hash));
    }

    @Test
    public void samePasswordAndSaltGiveSameHash() {
        String salt = PasswordHasher.generateSalt();
        assertEquals(PasswordHasher.hashPassword("password123", salt),
                PasswordHasher.hashPassword("password123", salt));
    }

    @Test
    public void differentSaltsGiveDifferentHashes() {
        String hash1 = PasswordHasher.hashPassword("password123", PasswordHasher.generateSalt());
        String hash2 = PasswordHasher.hashPassword("password123", PasswordHasher.generateSalt());
        assertNotEquals(hash1, hash2);
    }

    @Test
    public void hashIsNotThePlainPassword() {
        String salt = PasswordHasher.generateSalt();
        assertNotEquals("password123", PasswordHasher.hashPassword("password123", salt));
    }
}