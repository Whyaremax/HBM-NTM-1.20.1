package com.hbm_m.blockentity.machines;

import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** Aimed legacy reflector: heat is delivered only to its explicitly linked boiler. */
public class MachineSolarMirrorsBlockEntity extends BaseMachineBlockEntity {
    public static final int MAX_DISTANCE = 100;
    public static final int MAX_HEAT = 4;
    private @Nullable BlockPos target;
    private boolean skyAccess;
    private int heatContribution;

    public MachineSolarMirrorsBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SOLAR_MIRRORS_BE.get(), pos, state, 0, 0L, 0L);
    }
    public static boolean canAimAt(BlockPos source, BlockPos aimPoint) {
        long dx = (long) source.getX() - aimPoint.getX(), dy = (long) aimPoint.getY() - source.getY(), dz = (long) source.getZ() - aimPoint.getZ();
        // Bound differences before multiplication, including malicious saved coordinates.
        if (dy <= 0 || dy > MAX_DISTANCE || Math.abs(dx) > MAX_DISTANCE || Math.abs(dz) > MAX_DISTANCE) return false;
        return dx * dx + dz * dz <= dy * dy && dx * dx + dy * dy + dz * dz <= MAX_DISTANCE * MAX_DISTANCE;
    }
    public boolean setTargetBoiler(BlockPos controller) { return setTarget(controller.above()); }
    public boolean setTarget(BlockPos aimPoint) {
        if (level == null || level.isClientSide || !canAimAt(worldPosition, aimPoint) || !level.hasChunkAt(aimPoint.below())
                || !(level.getBlockEntity(aimPoint.below()) instanceof MachineSolarBoilerBlockEntity)) return false;
        target = aimPoint.immutable(); heatContribution = 0; setChanged(); sendUpdateToClient(); return true;
    }
    public void clearTarget() { target = null; heatContribution = 0; setChanged(); sendUpdateToClient(); }
    public static void tick(Level level, BlockPos pos, BlockState state, MachineSolarMirrorsBlockEntity be) {
        if (level.isClientSide) return;
        boolean oldSky = be.skyAccess; int oldHeat = be.heatContribution;
        be.skyAccess = level.dimensionType().hasSkyLight() && level.canSeeSky(pos.above());
        be.heatContribution = 0;
        if (be.target != null && canAimAt(pos, be.target) && be.skyAccess && level.isDay()
                && level.hasChunkAt(be.target.below()) && level.getBlockEntity(be.target.below()) instanceof MachineSolarBoilerBlockEntity boiler
                && boiler.facilityReady()) {
            int sunlight = Math.max(0, Math.min(4, level.getBrightness(LightLayer.SKY, pos.above()) - level.getSkyDarken() - 11));
            if (sunlight > 0) {
                be.heatContribution = sunlight;
                boiler.acceptMirrorHeat(pos, sunlight, level.getGameTime());
            }
        }
        if (oldHeat != be.heatContribution || oldSky != be.skyAccess) { be.setChanged(); be.sendUpdateToClient(); }
    }
    public @Nullable BlockPos getTargetPos() { return target; }
    public @Nullable BlockPos getBoilerPos() { return target == null ? null : target.below(); }
    public boolean hasTarget() { return target != null; }
    public boolean hasSkyAccess() { return skyAccess; }
    public int getHeatContribution() { return heatContribution; }
    public boolean isActive() { return heatContribution > 0; }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag); tag.putInt("solar_mirror_version", 1);
        if (target != null) tag.putLong("SolarAimPoint", target.asLong());
        tag.putBoolean("HasSkyAccess", skyAccess); tag.putInt("SolarHeat", heatContribution);
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag); target = tag.contains("SolarAimPoint") ? BlockPos.of(tag.getLong("SolarAimPoint")) : null;
        if (target != null && !canAimAt(worldPosition, target)) target = null;
        skyAccess = tag.getBoolean("HasSkyAccess"); heatContribution = Math.max(0, Math.min(4, tag.getInt("SolarHeat")));
    }
    @Override public boolean canConnectEnergy(net.minecraft.core.Direction side) { return false; }
    @Override public <T> net.minecraftforge.common.util.LazyOptional<T> getMachineCapability(net.minecraftforge.common.capabilities.Capability<T> cap, @Nullable net.minecraft.core.Direction side) { return net.minecraftforge.common.util.LazyOptional.empty(); }
    @Override public AABB getRenderBoundingBox() {
        AABB box = new AABB(worldPosition).inflate(1);
        return target != null && canAimAt(worldPosition, target) ? box.minmax(new AABB(target).inflate(1)) : box;
    }
    @Override public Component getDisplayName() { return getDefaultName(); }
    @Override protected Component getDefaultName() { return Component.translatable("container.hbm_m.solar_mirrors"); }
    @Override public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) { return null; }
    @Override protected boolean isItemValidForSlot(int slot, ItemStack stack) { return false; }
}
