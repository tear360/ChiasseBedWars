package fr.chiasse.bedwars.auth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    @Test
    void hashAndVerify() {
        PasswordHasher.Hashed hashed = PasswordHasher.hash("motdepasse", 10_000);
        assertTrue(PasswordHasher.verify("motdepasse", hashed.salt(), hashed.hash(), hashed.iterations()));
        assertFalse(PasswordHasher.verify("motdepassf", hashed.salt(), hashed.hash(), hashed.iterations()));
    }

    @Test
    void saltIsUnique() {
        PasswordHasher.Hashed first = PasswordHasher.hash("same", 10_000);
        PasswordHasher.Hashed second = PasswordHasher.hash("same", 10_000);
        assertNotEquals(first.salt(), second.salt());
        assertNotEquals(first.hash(), second.hash());
        assertTrue(PasswordHasher.verify("same", first.salt(), first.hash(), first.iterations()));
        assertTrue(PasswordHasher.verify("same", second.salt(), second.hash(), second.iterations()));
    }

    @Test
    void invalidInputsAreRejected() {
        assertFalse(PasswordHasher.verify(null, "salt", "hash", 10_000));
        assertFalse(PasswordHasher.verify("mdp", null, null, 10_000));
        assertFalse(PasswordHasher.verify("mdp", "pas-du-base64!", "nope", 10_000));
        assertFalse(PasswordHasher.verify("mdp", "", "", 10_000));
    }
}
