package com.hbm_m.blockentity.machines;

import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.MachineArcWelderMenu;
import com.hbm_m.inventory.recipes.ArcWelderRecipes;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

public class MachineArcWelderBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2 {

    // ─── Slot map ─────────────────────────────────────────────────────────────
    public static final int SLOTS      = 8;
    public static final int SLOT_IN1   = 0, SLOT_IN2 = 1, SLOT_IN3 = 2;
    public static final int SLOT_OUT   = 3;
    public static final int SLOT_BAT   = 4;
    public static final int SLOT_FLUID = 5;   // Fluid-ID item (identifies accepted fluid)
    public static final int SLOT_UPG1  = 6, SLOT_UPG2 = 7;

    // ─── Energy constants ─────────────────────────────────────────────────────
    public static final long MAX_ENERGY  = 10_000_000L;
    public static final long MAX_RECEIVE = 1_000_000L;
    public static final long CONSUMPTION =   2_000L; // HE per tick while active

    // ─── Processing state ─────────────────────────────────────────────────────
    public int  progress    = 0;
    public int  processTime = 200;      // default; will be set by recipe
    public long consumption = CONSUMPTION;
    private ArcWelderRecipes.ArcWelderRecipe activeRecipe;
    private String savedRecipeKey = "";
    private LazyOptional<IFluidHandler> fluidHandler = LazyOptional.empty();

    // ─── Fluid tank ───────────────────────────────────────────────────────────
    /** Welding fluid (e.g. water, coolant). Capacity 24,000 mb as in the original. */
    public final FluidTank tank = new FluidTank(24_000) {
        @Override public void onContentsChanged() { MachineArcWelderBlockEntity.this.setChanged(); }
    };

    // ─── Constructor ──────────────────────────────────────────────────────────

    public MachineArcWelderBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARC_WELDER_BE.get(), pos, state, SLOTS, MAX_ENERGY, MAX_RECEIVE);
    }

    /** Exposes the machine inventory for SlotItemHandler in the menu. */
    public com.hbm_m.platform.ModItemStackHandler getItemHandler() { return inventory; }

    // ─── Tick ─────────────────────────────────────────────────────────────────

    public static void tick(Level level, BlockPos pos, BlockState state, MachineArcWelderBlockEntity be) {
        if (level.isClientSide) return;

        be.chargeFromBatterySlot(SLOT_BAT);
        if (level.getGameTime() % 10 == 0) {
            be.updateEnergyDelta(be.energy);
        }

        var recipe = ArcWelderRecipes.getRecipe(
                be.inventory.getStackInSlot(SLOT_IN1),
                be.inventory.getStackInSlot(SLOT_IN2),
                be.inventory.getStackInSlot(SLOT_IN3));
        if (recipe != null) {
            be.processTime  = recipe.duration;
            be.consumption  = recipe.consumption;
        }
        // Never carry paid progress into a different recipe after input replacement/reload.
        if (recipe != be.activeRecipe) {
            String key = recipeKey(recipe);
            if (!key.equals(be.savedRecipeKey)) be.progress = 0;
            be.activeRecipe = recipe;
            be.savedRecipeKey = key;
            be.setChanged();
        }
        boolean hasRecipe = recipe != null && !recipe.output.isEmpty() && recipe.duration > 0 && recipe.consumption >= 0
                && (recipe.fluid == null || recipe.fluid.satisfiedBy(be.tank));
        boolean canProcess = hasRecipe && be.energy >= be.consumption && be.canOutput(recipe);

        if (canProcess) {
            be.progress++;
            be.energy = Math.max(0, be.energy - be.consumption);

            if (be.progress >= be.processTime) {
                be.progress = 0;
                var slots = ArcWelderRecipes.matchSlots(recipe, new ItemStack[] {
                        be.inventory.getStackInSlot(0), be.inventory.getStackInSlot(1), be.inventory.getStackInSlot(2)});
                if (slots == null) throw new IllegalStateException("Welder inputs changed during server tick");
                for (int i = 0; i < slots.length; i++) {
                    be.inventory.extractItem(slots[i], recipe.ingredients[i].count(), false);
                }
                if (recipe.fluid != null) recipe.fluid.consume(be.tank);
                var output = be.inventory.getStackInSlot(SLOT_OUT);
                if (output.isEmpty()) be.inventory.setStackInSlot(SLOT_OUT, recipe.output.copy());
                else be.inventory.setStackInSlot(SLOT_OUT, output.copyWithCount(output.getCount() + recipe.output.getCount()));
            }
            be.setChanged();
        }
        // Power loss/blocked output pauses this same job without consuming its inputs.
        if (level.getGameTime() % 10 == 0) be.sendUpdateToClient();
    }

    public boolean canOutput() {
        var recipe = ArcWelderRecipes.getRecipe(inventory.getStackInSlot(0), inventory.getStackInSlot(1), inventory.getStackInSlot(2));
        return recipe != null && canOutput(recipe);
    }

    private boolean canOutput(ArcWelderRecipes.ArcWelderRecipe recipe) {
        var out = inventory.getStackInSlot(SLOT_OUT);
        int limit = Math.min(inventory.getSlotLimit(SLOT_OUT), recipe.output.getMaxStackSize());
        return recipe.output.getCount() <= limit && (out.isEmpty()
                || ItemStack.isSameItemSameTags(out, recipe.output) && out.getCount() + recipe.output.getCount() <= limit);
    }

    private static String recipeKey(@Nullable ArcWelderRecipes.ArcWelderRecipe recipe) {
        if (recipe == null) return "";
        var inputs = java.util.Arrays.stream(recipe.ingredients)
                .map(required -> required.ingredient().toJson() + "*" + required.count()).sorted().toList();
        return inputs + ":" + recipe.output.save(new CompoundTag()) + ":" + recipe.duration + ":" + recipe.consumption
                + ":" + (recipe.fluid == null ? "dry" : net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(recipe.fluid.type().getFluid()) + "*" + recipe.fluid.amount());
    }

    @Override public FluidTank[] getReceivingTanks() { return new FluidTank[] { tank }; }
    @Override public FluidTank[] getSendingTanks() { return new FluidTank[0]; }
    @Override public FluidTank[] getAllTanks() { return getReceivingTanks(); }
    @Override public boolean isLoaded() { return level != null && !isRemoved() && level.isLoaded(worldPosition); }
    @Override protected void setupFluidCapability() { fluidHandler = LazyOptional.of(() -> tank.getCapability().orElseThrow(IllegalStateException::new)); }
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> capability, @Nullable Direction side) {
        return capability == ForgeCapabilities.FLUID_HANDLER ? fluidHandler.cast() : super.getMachineCapability(capability, side);
    }
    @Override public void invalidateCaps() { super.invalidateCaps(); fluidHandler.invalidate(); }
    @Override public void reviveCaps() { super.reviveCaps(); setupFluidCapability(); }

    // ─── Progress helpers (for GUI) ───────────────────────────────────────────

    public int getProgressScaled(int scale) {
        return processTime > 0 ? progress * scale / processTime : 0;
    }

    public int getProgress()    { return progress;    }
    public int getMaxProgress() { return processTime; }

    // ─── Slot validation ──────────────────────────────────────────────────────

    @Override
    protected boolean isItemValidForSlot(int slot, ItemStack stack) {
        return switch (slot) {
            case SLOT_IN1, SLOT_IN2, SLOT_IN3 -> true;
            case SLOT_BAT -> isEnergyProviderItem(stack);
            case SLOT_FLUID -> stack.getItem() instanceof com.hbm_m.interfaces.IItemFluidIdentifier;
            case SLOT_UPG1, SLOT_UPG2 -> stack.getItem() instanceof com.hbm_m.item.industrial.ItemMachineUpgrade;
            default -> false; // output is extraction-only
        };
    }

    // ─── MenuProvider ─────────────────────────────────────────────────────────

    @Override
    protected Component getDefaultName() { return Component.translatable("block.hbm_m.arc_welder"); }
    @Override
    public Component getDisplayName()    { return getDefaultName(); }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return MachineArcWelderMenu.create(id, inv, this);
    }

    // ─── NBT ──────────────────────────────────────────────────────────────────

    @Override
    public void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("progress",    progress);
        tag.putInt("processTime", processTime);
        tag.putString("welderRecipeKey", savedRecipeKey);
        tank.writeToNBT(tag, "tank");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        progress    = tag.getInt("progress");
        processTime = tag.getInt("processTime");
        if (processTime <= 0) processTime = 200;
        setEnergyCapacity(MAX_ENERGY); // upgrade already-placed machines too
        savedRecipeKey = tag.getString("welderRecipeKey");
        activeRecipe = null;
        tank.readFromNBT(tag, "tank");
    }
}
