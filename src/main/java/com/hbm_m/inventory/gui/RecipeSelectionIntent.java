package com.hbm_m.inventory.gui;

import java.util.Objects;
import java.util.function.Consumer;
import org.jetbrains.annotations.Nullable;

/** A displayed snapshot is not a write: only explicit user edits may be committed. */
public final class RecipeSelectionIntent<T> {
    private @Nullable T selected;
    private boolean edited;

    public RecipeSelectionIntent(@Nullable T initialSelection) {
        selected = initialSelection;
    }

    public @Nullable T selected() {
        return selected;
    }

    /** Explicit user selection or clear, even when equal to the initial stale snapshot. */
    public void select(@Nullable T selection) {
        selected = selection;
        edited = true;
    }

    public void toggle(T selection) {
        Objects.requireNonNull(selection, "A recipe entry must have an identity");
        select(Objects.equals(selected, selection) ? null : selection);
    }

    /** Consume intent before dispatch so repeated or reentrant closure cannot send twice. */
    public boolean commit(Consumer<? super T> sender) {
        Objects.requireNonNull(sender, "sender");
        if (!edited) return false;
        edited = false;
        sender.accept(selected);
        return true;
    }
}
