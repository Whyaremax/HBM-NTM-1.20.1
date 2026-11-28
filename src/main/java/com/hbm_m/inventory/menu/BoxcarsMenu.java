package com.hbm_m.inventory.menu;

import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.BoxcarsRecipe;
import com.hbm_m.recipe.ModRecipes;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ForgeEventFactory;

import java.util.Optional;

public final class BoxcarsMenu extends AbstractContainerMenu {
    private static final int MAIN_START = 5, HOTBAR_START = 32, INVENTORY_END = 41;
    private final Player owner;
    private final CraftingContainer grid = new TransientCraftingContainer(this, 2, 2);
    private final ResultContainer result = new ResultContainer();
    private boolean consuming;

    public BoxcarsMenu(int id, Inventory inventory) {
        super(ModMenuTypes.BOXCARS_MENU.get(), id);
        owner = inventory.player;
        addSlot(new Slot(result, 0, 124, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) {
                return owner.level().isClientSide() || matchingRecipe()
                        .map(recipe -> ItemStack.matches(getItem(), recipe.assemble(grid, owner.level().registryAccess())))
                        .orElse(false);
            }
            @Override public void onTake(Player player, ItemStack stack) {
                if (!owner.level().isClientSide()) matchingRecipe().ifPresent(recipe -> craft(recipe, stack));
                super.onTake(player, stack);
            }
        });
        for (int i = 0; i < 4; i++) {
            addSlot(new Slot(grid, i, 30 + i % 2 * 36, 17 + i / 2 * 36));
        }
        for (int i = 0; i < 27; i++) addSlot(new Slot(inventory, i + 9, 8 + i % 9 * 18, 84 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inventory, i, 8 + i * 18, 142));
    }

    @Override
    public boolean stillValid(Player player) {
        return player == owner && player.isAlive() && player.getInventory().contains(new ItemStack(ModItems.BOOK_OF_.get()));
    }

    private Optional<BoxcarsRecipe> matchingRecipe() {
        if (!stillValid(owner) || grid.isEmpty()) return Optional.empty();
        var level = owner.level();
        return level.getRecipeManager().getRecipeFor(ModRecipes.BOXCARS_TYPE.get(), grid, level);
    }

    private void refreshResult() {
        if (owner.level().isClientSide() || consuming) return;
        ItemStack preview = matchingRecipe().map(recipe -> recipe.assemble(grid, owner.level().registryAccess()))
                .orElse(ItemStack.EMPTY);
        if (!ItemStack.matches(preview, result.getItem(0))) result.setItem(0, preview);
    }

    @Override
    public void slotsChanged(Container container) {
        refreshResult();
        super.slotsChanged(container);
    }

    @Override
    public void broadcastChanges() {
        // Also clear old previews when a datapack is reloaded with the screen open.
        refreshResult();
        super.broadcastChanges();
    }

    private void craft(BoxcarsRecipe recipe, ItemStack taken) {
        consuming = true;
        try {
            var remaining = recipe.getRemainingItems(grid);
            ForgeEventFactory.firePlayerCraftingEvent(owner, taken, grid);
            taken.onCraftedBy(owner.level(), owner, taken.getCount());
            for (int i = 0; i < grid.getContainerSize(); i++) {
                grid.removeItem(i, 1);
                ItemStack remainder = remaining.get(i);
                if (remainder.isEmpty()) continue;
                if (grid.getItem(i).isEmpty()) grid.setItem(i, remainder);
                else if (!owner.getInventory().add(remainder)) owner.drop(remainder, false);
            }
        } finally {
            consuming = false;
            refreshResult();
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !stillValid(player)) return ItemStack.EMPTY;
        Slot slot = getSlot(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < MAIN_START ? moveItemStackTo(stack, MAIN_START, INVENTORY_END, index == 0)
                : index < HOTBAR_START ? moveItemStackTo(stack, HOTBAR_START, INVENTORY_END, false)
                : moveItemStackTo(stack, MAIN_START, HOTBAR_START, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, index == 0 ? before : stack);
        return before;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != result && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide()) {
            consuming = true;
            clearContainer(player, grid);
            result.clearContent();
        }
    }
}
