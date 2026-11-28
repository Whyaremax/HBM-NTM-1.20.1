package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlManualBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKHeaterBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKRodBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.GUIRBMKHeater;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.item.rbmk.RBMKRodItem;
import com.hbm_m.main.MainRegistry;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

/** Actual source GUI, fresh nuclear fuel and finite water. No heat, work or epoch is injected. */
public final class RBMKHeaterClientSmoke {
    private static final IFluidHandler.FluidAction EXECUTE = IFluidHandler.FluidAction.EXECUTE;
    private static final int WATER = 512;
    private static volatile int phase;
    private static int ticks, phaseTick, captures, selected;
    private static BlockPos pos;
    private static ServerLevel level;
    private static Vec3 previous;
    private static float yaw, pitch, health, absorption, saturation, dose, radEnv, radBuf;
    private static int food, fire;
    private static boolean gravity, invulnerable;
    private static List<MobEffectInstance> effects;
    private static ItemStack offhand;
    private static final ItemStack[] inventory = new ItemStack[36];
    private static double initialYield;
    private static volatile int heldInput, heldOutput;
    private static volatile long heldEpoch;
    private static volatile String diagnostic = "not prepared";
    private static final AtomicBoolean prepared = new AtomicBoolean(), confirmed = new AtomicBoolean(), probing = new AtomicBoolean(), restored = new AtomicBoolean();
    private static final AtomicInteger saved = new AtomicInteger();
    private static final AtomicReference<Throwable> failure = new AtomicReference<>();
    private RBMKHeaterClientSmoke() { }

    public static boolean verify(Minecraft c) {
        if (phase == 99) return true;
        if (++ticks > 1600) throw new AssertionError("RBMK heater client exhausted1600ticks including restoration: phase=" + phase + " " + diagnostic, failure.get());
        var server = c.getSingleplayerServer();
        if (server == null || c.player == null || c.level == null) return false;
        var id = c.player.getUUID();
        if (phase < 90 && (failure.get() != null || ticks > 1400)) {
            failure.compareAndSet(null, new AssertionError("RBMK heater client work timeout: phase=" + phase + " " + diagnostic));
            beginRestore(c);
        }
        try {
            if (phase < 90 && prepared.get()) { c.player.setNoGravity(true); c.player.setDeltaMovement(Vec3.ZERO); }
            if (phase == 0) {
                if (c.screen != null) return false;
                previous = c.player.position(); yaw = c.player.getYRot(); pitch = c.player.getXRot();
                pos = c.player.blockPosition().offset(32, Math.min(230, c.player.getBlockY() + 8) - c.player.getBlockY(), -32);
                require(c.getItemRenderer().getModel(new ItemStack(ModBlocks.RBMK_HEATER.get()), c.level, c.player, 0)
                        != c.getModelManager().getMissingModel(), "Missing heater inventory model");
                require(net.minecraft.client.resources.language.I18n.exists("gui.hbm_m.rbmk_heater.recovery_help"), "Missing heater recovery translation");
                advance(1); server.execute(() -> guarded(() -> prepare(server.getPlayerList().getPlayer(id))));
            } else if (phase == 1 && prepared.get() && c.level.getBlockEntity(pos) instanceof RBMKHeaterBlockEntity
                    && c.player.position().distanceTo(new Vec3(pos.getX() + .5, pos.getY(), pos.getZ() - 2.5)) < .2) {
                select(c, 7);
                if (!c.player.getMainHandItem().isEmpty() || !c.player.getInventory().getItem(8).is(ModItems.FLUID_IDENTIFIER.get())) return false;
                var upper = pos.above();
                require(c.gameMode.useItemOn(c.player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(upper).add(0, 0, -.5), Direction.NORTH, upper, false)).consumesAction(),
                        "Actual upper-part heater right click failed");
                advance(2);
            } else if (phase == 2 && c.screen instanceof GUIRBMKHeater gui) {
                require(gui.fitsViewport() && gui.getMenu().slots.size() == 37, "Original176x186 heater GUI clipped or slot count changed");
                if (!gui.getMenu().getSlot(36).getItem().is(ModItems.FLUID_IDENTIFIER.get())) return false;
                c.gameMode.handleInventoryMouseClick(gui.getMenu().containerId, 36, 0, ClickType.QUICK_MOVE, c.player);
                advance(3);
            } else if (phase == 3 && c.screen instanceof GUIRBMKHeater gui
                    && gui.getMenu().getSlot(0).getItem().is(ModItems.FLUID_IDENTIFIER.get()) && gui.getMenu().getInputFluid() == Fluids.WATER) {
                advance(4); server.execute(() -> guarded(() -> {
                    require(port().fill(new FluidStack(Fluids.WATER, WATER), EXECUTE) == WATER, "Finite vanilla water rejected after real GUI identifier transfer");
                    control().setTarget(.1);
                }));
            } else if (phase == 4 && c.screen instanceof GUIRBMKHeater gui) {
                observe(c, () -> {
                    var b = heater(); diagnostic = "natural heat=" + b.heat + " steam=" + b.outputTank.getFill();
                    require(!b.isStateQuarantined() && b.inputTank.getFill() * 100 + b.outputTank.getFill() == WATER * 100, "Natural client water/steam mass changed");
                    return b.outputTank.getFill() > 0 && fuelYield() < initialYield;
                });
                if (confirmed.get() && gui.getMenu().getOutputAmount() > 0 && gui.getMenu().getOutputFluid() == ModFluids.STEAM.getSource()
                        && gui.getMenu().getHeat() > 20 && ticks - phaseTick >= 6) {
                    require(gui.fitsViewport(), "Running heater GUI escapes viewport"); capture(c, "hbm-rbmk-heater-gui.png");
                    require(gui.mouseClicked(gui.recoveryButtonX(), gui.recoveryButtonY(), 0), "Actual recovery button was not clickable");
                    gui.mouseReleased(gui.recoveryButtonX(), gui.recoveryButtonY(), 0); advance(5);
                }
            } else if (phase == 5 && c.screen instanceof GUIRBMKHeater gui && gui.getMenu().isRecoveryPaused()) {
                advance(6); server.execute(() -> guarded(() -> {
                    var b = heater(); require(b.isRecoveryPaused(), "Recovery button0 packet did not reach server");
                    scram(true); heldInput = b.inputTank.getFill(); heldOutput = b.outputTank.getFill(); heldEpoch = level.getGameTime();
                    require(heldInput > 0 && heldOutput > 0 && heldInput * 100 + heldOutput == WATER * 100, "Pause did not preserve finite paid mass");
                    require(!b.setSelectedFluid(ModFluids.COOLANT.getSource()), "Nonempty heater accepted unsafe retarget");
                }));
            } else if (phase == 6 && c.screen instanceof GUIRBMKHeater gui) {
                observe(c, () -> {
                    if (level.getGameTime() - heldEpoch < 8) return false;
                    var b = heater(); require(b.isRecoveryPaused() && b.getLastOperations() == 0 && b.inputTank.getFill() == heldInput
                            && b.outputTank.getFill() == heldOutput && control().level == 0, "Recovery/SCRAM did not hold actual world epochs"); return true;
                });
                if (confirmed.get() && gui.getMenu().isRecoveryPaused() && gui.getMenu().getInputAmount() == heldInput
                        && gui.getMenu().getOutputAmount() == heldOutput) {
                    capture(c, "hbm-rbmk-heater-paused.png"); advance(7);
                    server.execute(() -> guarded(() -> {
                        var p = server.getPlayerList().getPlayer(id); var b = heater();
                        var steam = port().drain(new FluidStack(ModFluids.STEAM.getSource(), heldOutput), EXECUTE);
                        var water = port().drain(new FluidStack(Fluids.WATER, heldInput), EXECUTE);
                        require(steam.getAmount() == heldOutput && water.getAmount() == heldInput, "Recovery did not drain both typed tanks");
                        p.getInventory().setItem(6, barrel(steam)); p.getInventory().setItem(8, barrel(water));
                        require(b.inputTank.isEmpty() && b.outputTank.isEmpty() && b.setSelectedFluid(ModFluids.COOLANT.getSource()), "Empty heater could not safely retarget");
                        p.containerMenu.broadcastChanges();
                    }));
                }
            } else if (phase == 7 && c.screen instanceof GUIRBMKHeater gui && gui.getMenu().getInputFluid() == ModFluids.COOLANT.getSource()
                    && gui.getMenu().getInputAmount() == 0 && gui.getMenu().getOutputAmount() == 0) {
                if (barrelAmount(c.player.getInventory().getItem(6)) != heldOutput || barrelAmount(c.player.getInventory().getItem(8)) != heldInput) return false;
                c.gameMode.handleInventoryMouseClick(gui.getMenu().containerId, 0, 0, ClickType.QUICK_MOVE, c.player); advance(8);
            } else if (phase == 8 && c.screen instanceof GUIRBMKHeater gui && gui.getMenu().getSlot(0).getItem().isEmpty()
                    && gui.getMenu().getSlot(35).getItem().is(ModItems.FLUID_IDENTIFIER.get())) {
                c.gameMode.handleInventoryMouseClick(gui.getMenu().containerId, 35, 0, ClickType.QUICK_MOVE, c.player); advance(9);
            } else if (phase == 9 && c.screen instanceof GUIRBMKHeater gui && gui.getMenu().getSlot(0).hasItem()) {
                require(gui.mouseClicked(gui.recoveryButtonX(), gui.recoveryButtonY(), 0), "Actual Run button was not clickable");
                gui.mouseReleased(gui.recoveryButtonX(), gui.recoveryButtonY(), 0); advance(10);
            } else if (phase == 10 && c.screen instanceof GUIRBMKHeater gui && !gui.getMenu().isRecoveryPaused() && gui.getMenu().getInputFluid() == Fluids.WATER) {
                advance(11); server.execute(() -> guarded(() -> {
                    var p = server.getPlayerList().getPlayer(id); var item = itemPort(p.getInventory().getItem(8));
                    var reused = item.drain(1, EXECUTE); require(reused.getFluid() == Fluids.WATER && reused.getAmount() == 1, "Cannot reuse actual recovered water");
                    require(port().fill(reused, EXECUTE) == 1, "Resumed heater rejected recovered water");
                    p.getInventory().setItem(8, item.getContainer().copy()); p.containerMenu.broadcastChanges();
                    scram(false); control().setTarget(.1);
                }));
            } else if (phase == 11 && c.screen instanceof GUIRBMKHeater gui && gui.getMenu().getInputAmount() == 0 && gui.getMenu().getOutputAmount() == 100) {
                advance(12); server.execute(() -> guarded(() -> {
                    var p = server.getPlayerList().getPlayer(id); var b = heater(); scram(true); require(b.setRecoveryPaused(true), "Cannot pause resumed heater");
                    var fresh = port().drain(new FluidStack(ModFluids.STEAM.getSource(), 100), EXECUTE);
                    require(fresh.getAmount() == 100, "Fresh natural steam cannot be recovered");
                    p.getInventory().setItem(5, barrel(fresh)); p.containerMenu.broadcastChanges();
                    require((heldOutput + 100) / 100 + heldInput - 1 == WATER && fuelYield() < initialYield, "Recovered nuclear output did not conserve finite feed/fuel");
                    p.closeContainer(); p.teleportTo(level, pos.getX() + 3.5, pos.getY() + 4, pos.getZ() + 7.5, 160, 27); confirmed.set(true);
                }));
            } else if (phase == 12 && confirmed.get() && c.screen == null && ticks - phaseTick >= 12
                    && c.player.position().distanceTo(new Vec3(pos.getX() + 3.5, pos.getY() + 4, pos.getZ() + 7.5)) < .3) {
                require(barrelAmount(c.player.getInventory().getItem(6)) == heldOutput && barrelAmount(c.player.getInventory().getItem(5)) == 100
                        && barrelAmount(c.player.getInventory().getItem(8)) == heldInput - 1,
                        "Actual paid steam/water barrel inventory did not synchronize");
                capture(c, "hbm-rbmk-heater-world.png");
                MainRegistry.LOGGER.info("HBM_RBMK_HEATER_CLIENT_INVOICE_PASS freshLeu2=true initial20C=true finiteVanillaWater512=true initialSteam={} remainingWater={} freshReusedWater1ToSteam100=true actualBarrels=true realUpperPartClick=true actual37SlotShiftClick=true actualRecoveryRunButton0Packets=true source176x186Art=true noHeatWorkEpochInjection=true", heldOutput, heldInput);
                beginRestore(c);
            } else if (phase == 90 && restored.get() && c.player.position().distanceTo(previous) < .3) {
                for (int i = 0; i < 36; i++) if (!ItemStack.matches(inventory[i], c.player.getInventory().getItem(i))) return false;
                if (!ItemStack.matches(offhand, c.player.getOffhandItem()) || saved.get() != captures) return false;
                c.player.getInventory().selected = selected; c.player.setNoGravity(gravity); c.player.setDeltaMovement(Vec3.ZERO);
                if (failure.get() != null) { phase = 98; throw new AssertionError("RBMK heater client failed; player state restored", failure.get()); }
                phase = 99; MainRegistry.LOGGER.info("HBM_RBMK_HEATER_CLIENT_PASS actualNaturalNuclearHeat=true finiteFeed=true typedRecovery=true emptyOnlyRetarget=true fullPlayerInventoryEffectsRadiationAndInvulnerabilityRestored=true captures={}", captures); return true;
            }
        } catch (Throwable error) {
            if (phase >= 90) throw error instanceof AssertionError assertion ? assertion : new AssertionError(error);
            failure.compareAndSet(null, error); beginRestore(c);
        }
        return false;
    }
    private static void prepare(ServerPlayer p) {
        level = p.serverLevel(); p.closeContainer(); selected = p.getInventory().selected;
        gravity = p.isNoGravity(); invulnerable = p.isInvulnerable(); health = p.getHealth(); absorption = p.getAbsorptionAmount();
        food = p.getFoodData().getFoodLevel(); saturation = p.getFoodData().getSaturationLevel(); fire = p.getRemainingFireTicks();
        dose = com.hbm_m.radiation.PlayerHandler.getPlayerRads(p); radEnv = com.hbm_m.extprop.HbmLivingProps.getRadEnv(p); radBuf = com.hbm_m.extprop.HbmLivingProps.getRadBuf(p);
        effects = p.getActiveEffects().stream().map(MobEffectInstance::new).toList(); offhand = p.getOffhandItem().copy();
        for (int i = 0; i < 36; i++) { inventory[i] = p.getInventory().getItem(i).copy(); p.getInventory().setItem(i, ItemStack.EMPTY); }
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY); p.setInvulnerable(true); p.setNoGravity(true);
        for (int x = -2; x <= 2; x++) for (int z = -3; z <= 4; z++) for (int y = -1; y <= 5; y++)
            level.setBlock(pos.offset(x, y, z), (y == -1 ? Blocks.SEA_LANTERN : Blocks.AIR).defaultBlockState(), 3);
        column(pos, ModBlocks.RBMK_HEATER.get()); column(pos.south(), ModBlocks.RBMK_CONTROL.get());
        column(pos.south().west(), ModBlocks.RBMK_ROD_MOD.get()); column(pos.south().east(), ModBlocks.RBMK_ROD_MOD.get());
        require(heater().heat == 20 && rod(false).heat == 20 && rod(true).heat == 20 && control().heat == 20, "Natural client fixture inherited heat");
        for (boolean east : new boolean[]{false, true}) { rod(east).load(new ItemStack(ModItems.RBMK_FUEL_LEU235.get())); rod(east).setLidState(1); }
        initialYield = fuelYield(); control().setTarget(0);
        var id = new ItemStack(ModItems.FLUID_IDENTIFIER.get()); FluidIdentifierItem.setType(id, Fluids.WATER, true);
        p.getInventory().setItem(8, id); p.getInventory().selected = 7;
        p.teleportTo(level, pos.getX() + .5, pos.getY(), pos.getZ() - 2.5, 0, 0);
        p.getInventory().setChanged(); p.inventoryMenu.broadcastChanges(); prepared.set(true);
    }
    private static void column(BlockPos at, net.minecraft.world.level.block.Block block) {
        level.setBlock(at, block.defaultBlockState(), 3); ((RBMKColumnBlock) block).setPlacedBy(level, at, block.defaultBlockState(), null, new ItemStack(block));
    }
    private static RBMKHeaterBlockEntity heater() { return (RBMKHeaterBlockEntity) level.getBlockEntity(pos); }
    private static RBMKControlManualBlockEntity control() { return (RBMKControlManualBlockEntity) level.getBlockEntity(pos.south()); }
    private static RBMKRodBlockEntity rod(boolean east) { return (RBMKRodBlockEntity) level.getBlockEntity(east ? pos.south().east() : pos.south().west()); }
    private static double fuelYield() { return RBMKRodItem.getYield(rod(false).fuelSlot) + RBMKRodItem.getYield(rod(true).fuelSlot); }
    private static void scram(boolean active) { level.setBlockAndUpdate(pos.south(2).above(3), (active ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState()); }
    private static IFluidHandler port() { return heater().getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(AssertionError::new); }
    private static IFluidHandlerItem itemPort(ItemStack item) { return item.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new); }
    private static ItemStack barrel(FluidStack fluid) { var item = itemPort(new ItemStack(ModItems.FLUID_BARREL.get())); require(item.fill(fluid, EXECUTE) == fluid.getAmount(), "Actual barrel rejected paid fluid"); return item.getContainer().copy(); }
    private static int barrelAmount(ItemStack item) { var fluid = item.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null); return fluid == null ? -1 : fluid.getFluidInTank(0).getAmount(); }
    private static void select(Minecraft c, int slot) { c.player.getInventory().selected = slot; c.player.connection.send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(slot)); }
    private static void advance(int next) { phase = next; phaseTick = ticks; confirmed.set(false); }
    private static void observe(Minecraft c, BooleanSupplier check) {
        if (confirmed.get() || !probing.compareAndSet(false, true)) return; int current = phase;
        c.getSingleplayerServer().execute(() -> { try { if (phase == current && check.getAsBoolean()) confirmed.set(true); } catch (Throwable error) { failure.compareAndSet(null, error); } finally { probing.set(false); } });
    }
    private static void guarded(Runnable action) { try { action.run(); } catch (Throwable error) { failure.compareAndSet(null, error); } }
    private static void capture(Minecraft c, String name) { captures++; org.lwjgl.glfw.GLFW.glfwSetCursorPos(c.getWindow().getWindow(), 4, 4); Screenshot.grab(c.gameDirectory, name, c.getMainRenderTarget(), ignored -> saved.incrementAndGet()); }
    private static void beginRestore(Minecraft c) {
        if (phase >= 90) return; c.player.closeContainer(); c.setScreen(null); advance(90); var id = c.player.getUUID();
        c.getSingleplayerServer().execute(() -> {
            try {
                var p = c.getSingleplayerServer().getPlayerList().getPlayer(id); p.closeContainer();
                if (level != null && pos != null) {
                    if (level.getBlockEntity(pos.south()) instanceof RBMKControlManualBlockEntity b) b.setTarget(0);
                    for (var at : List.of(pos.south().west(), pos.south().east(), pos.south(), pos)) {
                        if (level.getBlockEntity(at) instanceof RBMKRodBlockEntity b) b.unload();
                        level.destroyBlock(at, false);
                    }
                    scram(false);
                }
                if (effects != null) {
                    for (int i = 0; i < 36; i++) p.getInventory().setItem(i, inventory[i]); p.setItemInHand(InteractionHand.OFF_HAND, offhand); p.getInventory().selected = selected;
                    p.removeAllEffects(); for (var effect : effects) p.addEffect(new MobEffectInstance(effect));
                    p.setHealth(health); p.setAbsorptionAmount(absorption); p.getFoodData().setFoodLevel(food); p.getFoodData().setSaturation(saturation); p.setRemainingFireTicks(fire);
                    com.hbm_m.radiation.PlayerHandler.setPlayerRads(p, dose); com.hbm_m.extprop.HbmLivingProps.setRadEnv(p, radEnv); com.hbm_m.extprop.HbmLivingProps.setRadBuf(p, radBuf);
                    p.setNoGravity(gravity); p.setInvulnerable(invulnerable); p.setDeltaMovement(Vec3.ZERO); p.teleportTo(level, previous.x, previous.y, previous.z, yaw, pitch);
                }
                p.inventoryMenu.broadcastChanges(); restored.set(true);
            } catch (Throwable error) { failure.compareAndSet(null, error); MainRegistry.LOGGER.error("RBMK heater client restoration failed", error); }
        });
    }
    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
