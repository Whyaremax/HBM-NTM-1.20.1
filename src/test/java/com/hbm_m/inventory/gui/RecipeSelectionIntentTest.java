package com.hbm_m.inventory.gui;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

final class RecipeSelectionIntentTest {
    @Test void untouchedNullOrOtherSnapshotsNeverSubmitWrites() {
        for (String snapshot : new String[]{null, "stale-recipe"}) {
            var selection = new RecipeSelectionIntent<>(snapshot);
            var sent = new ArrayList<String>();
            assertEquals(snapshot, selection.selected());
            assertFalse(selection.commit(sent::add));
            assertFalse(selection.commit(sent::add));
            assertTrue(sent.isEmpty());
        }
    }

    @Test void selectingAnEntryCommitsOnceAndRepeatedClosureIsInert() {
        var selection = new RecipeSelectionIntent<String>(null);
        var sent = new ArrayList<String>();
        selection.toggle("recipe-a");
        assertEquals("recipe-a", selection.selected());
        assertTrue(selection.commit(sent::add));
        assertFalse(selection.commit(sent::add));
        assertEquals(List.of("recipe-a"), sent);
    }

    @Test void togglingTheSelectedEntryAndExplicitClearBothSubmitNull() {
        for (boolean useToggle : new boolean[]{false, true}) {
            var selection = new RecipeSelectionIntent<>("recipe-a");
            var sent = new ArrayList<String>();
            if (useToggle) selection.toggle("recipe-a"); else selection.select(null);
            assertTrue(selection.commit(sent::add));
            assertEquals(1, sent.size());
            assertNull(sent.get(0));
            assertFalse(selection.commit(sent::add));
        }
    }

    @Test void returningToInitialSnapshotIsStillExplicitIntent() {
        var selection = new RecipeSelectionIntent<>("recipe-a");
        var sent = new ArrayList<String>();
        selection.toggle("recipe-a");
        selection.toggle("recipe-a");
        assertTrue(selection.commit(sent::add));
        assertEquals(List.of("recipe-a"), sent);
    }

    @Test void reentrantDispatchCannotReplayItsConsumedIntent() {
        var selection = new RecipeSelectionIntent<>("recipe-a");
        selection.select("recipe-b");
        var sent = new ArrayList<String>();
        assertTrue(selection.commit(id -> {
            sent.add(id);
            assertFalse(selection.commit(sent::add));
        }));
        assertEquals(List.of("recipe-b"), sent);
    }

    @Test void failedDispatchDoesNotReplayOnAnUnrelatedLaterClose() {
        var selection = new RecipeSelectionIntent<>("recipe-a");
        selection.select(null);
        assertThrows(IllegalStateException.class, () -> selection.commit(id -> { throw new IllegalStateException("test"); }));
        assertFalse(selection.commit(id -> fail("An already-consumed clear was replayed")));
        selection.select("recipe-c");
        var sent = new ArrayList<String>();
        assertTrue(selection.commit(sent::add));
        assertEquals(List.of("recipe-c"), sent);
    }
}
