package com.example.librarymanagement.domain;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.example.librarymanagement.data.local.model.User;

import org.junit.Test;

public class PasswordHasherTest {
    @Test
    public void hashesWithUniqueSaltAndVerifiesWithoutPlaintext() throws Exception {
        PasswordHasher hasher = new PasswordHasher();
        char[] password = "Secure123".toCharArray();
        PasswordHasher.PasswordData first = hasher.hash(password);
        PasswordHasher.PasswordData second = hasher.hash(password);

        assertNotEquals(first.salt, second.salt);
        assertNotEquals(first.hash, second.hash);
        assertFalse(first.hash.contains("Secure123"));
        assertFalse(first.salt.contains("Secure123"));

        User user = new User(1, "reader@example.com", "Reader", first.hash, first.salt,
                first.iterations, "USER", false, 1);
        assertTrue(hasher.verify("Secure123".toCharArray(), user));
        assertFalse(hasher.verify("Wrong123".toCharArray(), user));
    }
}
