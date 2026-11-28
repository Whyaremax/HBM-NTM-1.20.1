package com.hbm_m.blockentity.machines.rbmk;

import com.hbm_m.advancement.ReactorPowerCredit;
import com.hbm_m.advancement.Milestones;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.handler.rbmk.RBMKDials;
import com.hbm_m.handler.rbmk.RBMKNeutronHandler.RBMKType;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.RBMKBoilerMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class RBMKBoilerBlockEntity extends RBMKColumnBlockEntity implements MenuProvider {

    public static final int WATER_CAPACITY = 10_000, STEAM_CAPACITY = 1_000_000;

    public final FluidTank waterTank;
    public final FluidTank steamTank;
    /** 0=STEAM, 1=HOTSTEAM, 2=SUPERHOTSTEAM, 3=ULTRAHOTSTEAM */
    public int steamGrade = 0;
    public int lastConsumption = 0;
    public int lastOutput      = 0;

    private net.minecraftforge.common.util.LazyOptional<net.minecraftforge.fluids.capability.IFluidHandler> fluids;
    private boolean capsLive = true;
    private int fluidGeneration;
    private CompoundTag quarantined;

    private static final double[] HEAT_THRESHOLD = { 100, 300, 450, 600 };
    private static final double[] STEAM_FACTOR   = { 1, 10, 100, 1000 };

    public RBMKBoilerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RBMK_BOILER_BE.get(), pos, state);
        waterTank = new FluidTank(net.minecraft.world.level.material.Fluids.WATER, WATER_CAPACITY);
        steamTank = new FluidTank(steamType(0), STEAM_CAPACITY);
        rebuildFluidView();
    }

    public static void tick(Level level, BlockPos pos, BlockState state, RBMKBoilerBlockEntity be) {
        if (level.isClientSide || !be.canUseFluids()) return;
        baseTick(level, pos, state, be);

        be.lastConsumption = 0;
        be.lastOutput      = 0;
        double heatAvail = be.heat - HEAT_THRESHOLD[be.steamGrade];

        if (heatAvail > 0 && be.waterTank.getFill() > 0) {
            double heatPerMb = RBMKDials.getBoilerHeatConsumption(level);
            if (!Double.isFinite(heatPerMb) || heatPerMb <= 0) return;
            double factor    = STEAM_FACTOR[be.steamGrade];
            // Integer batches conserve water at every compression grade and respect output backpressure.
            int waterPerBatch = be.steamGrade == 3 ? 10 : 1;
            int steamPerBatch = be.steamGrade == 3 ? 1 : (int) (100 / factor);
            int batches = (int) Math.min(heatAvail / (heatPerMb * waterPerBatch),
                    Math.min(be.waterTank.getFill() / waterPerBatch,
                            (be.steamTank.getMaxFill() - be.steamTank.getFill()) / steamPerBatch));
            int waterUsed = batches * waterPerBatch, steamProduced = batches * steamPerBatch;

            if (waterUsed > 0) {
                be.waterTank.setFill(be.waterTank.getFill() - waterUsed);
                int space = be.steamTank.getMaxFill() - be.steamTank.getFill();
                var credit = ReactorPowerCredit.fromReactor(be, ReactorPowerCredit.Family.RBMK);
                ReactorPowerCredit.fill(credit, () -> be.steamTank.fillMb(be.steamTank.getTankType(), Math.min(steamProduced, space)));
                be.heat -= waterUsed * heatPerMb;
                be.lastConsumption = waterUsed;
                be.lastOutput      = Math.min(steamProduced, space);
                be.setChanged();
            }
        }
    }

    public void cycleCompressor() {
        // Do not silently destroy steam or transmute a filled tank between grades.
        if (quarantined != null || steamTank.getFill() != 0) return;
        steamGrade = (steamGrade + 1) % 4;
        updateFluidTypes();
        setChanged();
    }

    private void updateFluidTypes() {
        waterTank.setTankType(net.minecraft.world.level.material.Fluids.WATER);
        steamTank.setTankType(steamType(steamGrade));
    }

    private static net.minecraft.world.level.material.Fluid steamType(int grade) {
        return switch (grade) {
            case 1 -> com.hbm_m.inventory.fluid.ModFluids.HOTSTEAM.getSource();
            case 2 -> com.hbm_m.inventory.fluid.ModFluids.SUPERHOTSTEAM.getSource();
            case 3 -> com.hbm_m.inventory.fluid.ModFluids.ULTRAHOTSTEAM.getSource();
            default -> com.hbm_m.inventory.fluid.ModFluids.STEAM.getSource();
        };
    }

    public boolean isStateQuarantined() { return quarantined != null; }
    private boolean live() {
        return capsLive && !isRemoved() && level != null && level.hasChunkAt(worldPosition)
                && level.getBlockEntity(worldPosition) == this;
    }
    private boolean canUseFluids() {
        return live() && quarantined == null && steamGrade >= 0 && steamGrade <= 3
                && waterTank.getMaxFill() == WATER_CAPACITY && steamTank.getMaxFill() == STEAM_CAPACITY
                && waterTank.getPressure() == 0 && steamTank.getPressure() == 0
                && com.hbm_m.api.fluids.VanillaFluidEquivalence.sameSubstance(waterTank.getTankType(), net.minecraft.world.level.material.Fluids.WATER)
                && steamTank.getTankType() == steamType(steamGrade);
    }
    public FluidTank[] steamCreditTanks() {
        return canUseFluids() ? new FluidTank[]{steamTank} : FluidTank.EMPTY_ARRAY;
    }

    private void rebuildFluidView() {
        int born = fluidGeneration;
        fluids = net.minecraftforge.common.util.LazyOptional.of(() -> new RBMKFluidHandler(waterTank, steamTank,
                this::setChanged, () -> born == fluidGeneration && canUseFluids(), () -> level != null && !level.isClientSide));
    }

    @Override public <T> net.minecraftforge.common.util.LazyOptional<T> getMachineCapability(net.minecraftforge.common.capabilities.Capability<T> cap, net.minecraft.core.Direction side) {
        if (cap == net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER)
            return canUseFluids() ? fluids.cast() : net.minecraftforge.common.util.LazyOptional.empty();
        return super.getMachineCapability(cap, side);
    }
    @Override public void invalidateCaps() { capsLive = false; fluidGeneration++; fluids.invalidate(); super.invalidateCaps(); }
    @Override public void reviveCaps() {
        super.reviveCaps();
        capsLive = true; fluidGeneration++; rebuildFluidView();
    }
    @Override public void onChunkUnloaded() { invalidateCaps(); super.onChunkUnloaded(); }

    @Override public Component getDisplayName() { return Component.translatable("block.hbm_m.rbmk_boiler"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        Milestones.rememberOperatorIfAbsent(this, player);
        return new RBMKBoilerMenu(id, inv, this);
    }
    @Override public RBMKType getRBMKType()      { return RBMKType.OTHER; }
    @Override public ColumnType getConsoleType() { return ColumnType.BOILER; }

    @Override
    public net.minecraft.nbt.CompoundTag getNBTForConsole() {
        net.minecraft.nbt.CompoundTag d = new net.minecraft.nbt.CompoundTag();
        d.putInt("water",    waterTank.getFill());
        d.putInt("maxWater", waterTank.getMaxFill());
        d.putInt("steam",    steamTank.getFill());
        d.putInt("maxSteam", steamTank.getMaxFill());
        d.putShort("steamGrade", (short) steamGrade);
        d.putBoolean("quarantined", quarantined != null);
        return d;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (quarantined != null) { tag.merge(quarantined.copy()); return; }
        tag.putInt("rbmkBoilerVersion", 1);
        waterTank.writeToNBT(tag, "water");
        steamTank.writeToNBT(tag, "steam");
        tag.putInt("steamGrade", steamGrade);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        fluidGeneration++; fluids.invalidate(); rebuildFluidView();
        lastConsumption = lastOutput = 0;
        int grade = tag.getInt("steamGrade");
        boolean valid = (!tag.contains("rbmkBoilerVersion") || tag.contains("rbmkBoilerVersion", Tag.TAG_INT) && tag.getInt("rbmkBoilerVersion") == 1)
                && (!tag.contains("steamGrade") || tag.contains("steamGrade", Tag.TAG_INT)) && grade >= 0 && grade <= 3
                && (!tag.contains("heat") || tag.contains("heat", Tag.TAG_DOUBLE)) && Double.isFinite(heat) && heat >= 0
                && RBMKFluidHandler.validSavedTank(tag, "water", WATER_CAPACITY, net.minecraft.world.level.material.Fluids.WATER)
                && RBMKFluidHandler.validSavedTank(tag, "steam", STEAM_CAPACITY, steamType(grade));
        quarantined = valid ? null : tag.copy();
        if (!valid) {
            waterTank.setFill(0); steamTank.setFill(0); heat = 20;
            if (level != null) com.hbm_m.handler.rbmk.NeutronNodeWorld.removeNode(level, worldPosition);
            return;
        }
        steamGrade = grade; heat = Math.max(20, heat);
        RBMKFluidHandler.restoreTank(waterTank, tag, "water", WATER_CAPACITY, net.minecraft.world.level.material.Fluids.WATER);
        RBMKFluidHandler.restoreTank(steamTank, tag, "steam", STEAM_CAPACITY, steamType(grade));
    }
}
