package com.hbm_m.blockentity.machines.rbmk;

import com.hbm_m.blockentity.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Legacy temperature-response control, with bounded settings and a latched emergency shutdown. */
public class RBMKControlAutoBlockEntity extends RBMKControlBlockEntity {
    public static final int SCRAM = 0, RESUME = 1, NEXT_FUNCTION = 2;
    public static final int FIRST_SETTING_BUTTON = 10, LAST_SETTING_BUTTON = 17;
    public static final int FIRST_CURVE_BUTTON = 20;
    public static final double MIN_CONFIG_HEAT = 0, MAX_CONFIG_HEAT = 1500;

    public boolean moderated;
    public RBMKFunction function = RBMKFunction.LINEAR;
    // New columns remain inserted until deliberately configured. Percentages mean withdrawal.
    public double levelLower = 0, levelUpper = 0;
    public double heatLower = 100, heatUpper = 1200;
    private boolean automaticEnabled = true;

    public RBMKControlAutoBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RBMK_CONTROL_AUTO_BE.get(), pos, state);
        moderated = state.getBlock() instanceof com.hbm_m.block.machines.rbmk.RBMKControlAutoBlock block && block.moderated;
    }

    @Override public boolean isModerated() { return moderated; }
    @Override public String getRenderTexturePrefix() { return "rbmk_control_auto"; }
    @Override public Component getDisplayName() { return Component.translatable(getBlockState().getBlock().getDescriptionId()); }
    public boolean isAutomaticEnabled() { return automaticEnabled; }

    /** Console/manual commands suspend automatic adjustment; AZ-5 must not be undone next tick. */
    @Override public void setTarget(double target) {
        if (!Double.isFinite(target)) return;
        automaticEnabled = false;
        super.setTarget(target);
        syncSettings();
    }

    public void scram() {
        automaticEnabled = false;
        level = targetLevel = 0;
        syncSettings();
    }

    /** Reject rather than accepting NaN, infinities, inverted or singular temperature bounds. */
    public boolean configure(RBMKFunction response, double coldLevel, double hotLevel, double coldHeat, double hotHeat) {
        if (!validSettings(response, coldLevel, hotLevel, coldHeat, hotHeat)) return false;
        function = response;
        levelLower = coldLevel; levelUpper = hotLevel;
        heatLower = coldHeat; heatUpper = hotHeat;
        syncSettings();
        return true;
    }

    private static boolean validSettings(RBMKFunction response, double coldLevel, double hotLevel, double coldHeat, double hotHeat) {
        return response != null && Double.isFinite(coldLevel) && Double.isFinite(hotLevel)
                && Double.isFinite(coldHeat) && Double.isFinite(hotHeat)
                && coldLevel >= 0 && coldLevel <= 100 && hotLevel >= 0 && hotLevel <= 100
                && coldHeat >= MIN_CONFIG_HEAT && hotHeat <= MAX_CONFIG_HEAT && hotHeat > coldHeat;
    }

    /** Menu IDs contain no user-supplied floating point data and are checked server-side. */
    public boolean handleSettingButton(int button) {
        if (button == SCRAM) { scram(); return true; }
        if (button == RESUME) {
            if (!validSettings(function, levelLower, levelUpper, heatLower, heatUpper) || hasControlSignal()) return false;
            automaticEnabled = true;
            syncSettings();
            return true;
        }
        if (button == NEXT_FUNCTION && function != null)
            return configure(RBMKFunction.values()[(function.ordinal() + 1) % RBMKFunction.values().length],
                    levelLower, levelUpper, heatLower, heatUpper);
        if (button >= FIRST_CURVE_BUTTON && button < FIRST_CURVE_BUTTON + RBMKFunction.values().length)
            return configure(RBMKFunction.values()[button - FIRST_CURVE_BUTTON], levelLower, levelUpper, heatLower, heatUpper);
        if (button < FIRST_SETTING_BUTTON || button > LAST_SETTING_BUTTON) return false;
        int setting = (button - FIRST_SETTING_BUTTON) / 2;
        double direction = (button % 2 == 0) ? -1 : 1;
        return configure(function,
                setting == 0 ? Mth.clamp(levelLower + direction * 5, 0, 100) : levelLower,
                setting == 1 ? Mth.clamp(levelUpper + direction * 5, 0, 100) : levelUpper,
                setting == 2 ? Mth.clamp(heatLower + direction * 25, MIN_CONFIG_HEAT, heatUpper - 1) : heatLower,
                setting == 3 ? Mth.clamp(heatUpper + direction * 25, heatLower + 1, MAX_CONFIG_HEAT) : heatUpper);
    }

    public double targetForHeat(double temperature) {
        if (!Double.isFinite(temperature) || !validSettings(function, levelLower, levelUpper, heatLower, heatUpper)) return 0;
        double t = Mth.clamp((temperature - heatLower) / (heatUpper - heatLower), 0, 1);
        double interpolation = switch (function) {
            case LINEAR -> t;
            case QUAD_UP -> t * t;
            case QUAD_DOWN -> 1 - (1 - t) * (1 - t);
        };
        return Mth.clamp((levelLower + interpolation * (levelUpper - levelLower)) / 100, 0, 1);
    }

    @Override protected boolean hasControlSignal() {
        // Each of the four existing column blocks can carry the emergency signal.
        for (int y = 0; y < 4; y++) if (hasControlSignalAt(y)) return true;
        return false;
    }

    public static void tick(Level world, BlockPos pos, BlockState state, RBMKControlAutoBlockEntity be) {
        baseTick(world, pos, state, be); // Same cached, centralized heat exchange as other columns.
        if (world.isClientSide) return;
        be.lastLevel = be.level;
        if (be.hasControlSignal() || !Double.isFinite(be.heat)
                || !validSettings(be.function, be.levelLower, be.levelUpper, be.heatLower, be.heatUpper)) {
            if (be.automaticEnabled || be.level != 0 || be.targetLevel != 0) be.scram();
            if (!Double.isFinite(be.heat)) be.heat = 20;
            return;
        }
        if (be.automaticEnabled) be.targetLevel = be.targetForHeat(be.heat);
        be.moveLevelToTarget(world);
    }

    private void syncSettings() {
        setChanged();
        if (getLevel() != null && !getLevel().isClientSide)
            getLevel().sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    @Override public CompoundTag getNBTForConsole() {
        var tag = super.getNBTForConsole();
        tag.putBoolean("automatic", automaticEnabled);
        return tag;
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("auto_control_version", 1);
        tag.putBoolean("automatic", automaticEnabled);
        tag.putInt("function", function == null ? 0 : function.ordinal());
        tag.putDouble("levelLower", levelLower); tag.putDouble("levelUpper", levelUpper);
        tag.putDouble("heatLower", heatLower); tag.putDouble("heatUpper", heatUpper);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        function = RBMKFunction.values()[Mth.clamp(tag.getInt("function"), 0, RBMKFunction.values().length - 1)];
        levelLower = tag.getDouble("levelLower"); levelUpper = tag.getDouble("levelUpper");
        heatLower = tag.contains("heatLower") ? tag.getDouble("heatLower") : 100;
        heatUpper = tag.contains("heatUpper") ? tag.getDouble("heatUpper") : 1200;
        automaticEnabled = tag.contains("automatic") && tag.getBoolean("automatic");
        level = Double.isFinite(level) ? Mth.clamp(level, 0, 1) : 0;
        targetLevel = Double.isFinite(targetLevel) ? Mth.clamp(targetLevel, 0, 1) : 0;
        // Pre-port saves have no persisted run-mode/latch: preserve the curve but require explicit resume.
        if (!tag.contains("automatic")) level = targetLevel = 0;
        lastLevel = level;
        if (!validSettings(function, levelLower, levelUpper, heatLower, heatUpper) || !Double.isFinite(heat)) {
            function = RBMKFunction.LINEAR;
            levelLower = levelUpper = 0;
            heatLower = 100; heatUpper = 1200;
            level = targetLevel = lastLevel = 0;
            automaticEnabled = false;
            if (!Double.isFinite(heat)) heat = 20;
        }
    }

    public enum RBMKFunction { LINEAR, QUAD_UP, QUAD_DOWN }
}
