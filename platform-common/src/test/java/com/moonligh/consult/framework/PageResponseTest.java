package com.moonligh.consult.framework;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PageResponseTest {

    @Test
    void shouldComputeHasNext() {
        PageResponse<String> page = PageResponse.of(25, 2, 10, List.of("a", "b"));
        assertEquals(25, page.total());
        assertTrue(page.hasNext());
        assertFalse(PageResponse.of(20, 2, 10, List.of()).hasNext());
    }

    @Test
    void shouldRejectInvalidPage() {
        assertThrows(IllegalArgumentException.class, () -> PageResponse.of(1, 0, 10, List.of()));
    }
}
