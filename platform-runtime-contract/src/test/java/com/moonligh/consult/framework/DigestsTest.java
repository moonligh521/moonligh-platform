package com.moonligh.consult.framework;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class DigestsTest {

    @Test
    void sha256HexRejectsNullBytes() {
        assertThrows(NullPointerException.class, () -> Digests.sha256Hex((byte[]) null));
    }

    @Test
    void nullDelimitedDistinguishesAdjacentEmptyParts() {
        String a = Digests.sha256HexNullDelimited("x", "", "y");
        String b = Digests.sha256HexNullDelimited("x", "y");
        assertNotEquals(a, b);
        assertEquals(64, a.length());
    }

    @Test
    void nullDelimitedTreatsNullPartAsEmpty() {
        assertEquals(Digests.sha256HexNullDelimited(""), Digests.sha256HexNullDelimited((String) null));
    }
}
