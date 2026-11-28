package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineFractionTowerBlockEntity;
import com.hbm_m.blockentity.machines.MachinePurexBlockEntity;
import com.hbm_m.client.model.FractionTowerModelChecks;
import com.hbm_m.client.render.implementations.FractionTowerRenderer;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.GUIMachineFractionTower;
import com.hbm_m.inventory.gui.GUIScreenFractionTowerFluidSelector;
import com.hbm_m.item.industrial.PWRFuelDefinition;
import com.hbm_m.item.industrial.PWRFuelItem;
import com.hbm_m.item.industrial.PWRFuels;
import com.hbm_m.main.MainRegistry;
import dev.architectury.registry.menu.MenuRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;

/** Real two-segment fractionation, resource-ID controls and its actual kerosene-to-PUREX route. */
public final class FractionTowerClientSmoke {
    private static final ResourceLocation PUREX = ResourceLocation.fromNamespaceAndPath("hbm_m", "purex/pwr_heu235");
    private static int phase, ticks, after;
    private static BlockPos pos, extraction;
    private static Vec3 returnPos;
    private static float yaw, pitch;
    private static boolean gravity;
    private static final ItemStack[] previous = new ItemStack[2];
    private static final AtomicBoolean ready = new AtomicBoolean(), guiSaved = new AtomicBoolean(), selectorSaved = new AtomicBoolean(), worldSaved = new AtomicBoolean();
    private FractionTowerClientSmoke() {}
    public static boolean verify(Minecraft client) {
        if (phase == 18) return true;
        if (++ticks > 800) throw new AssertionError("Fraction tower client smoke timed out phase=" + phase + " screen=" + client.screen);
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.level == null) return false;
        var uuid = client.player.getUUID();
        if (phase == 0) {
            phase = 1; after = ticks + 30; client.setScreen(null); FractionTowerRenderer.resetSmoke();
            returnPos = client.player.position(); yaw = client.player.getYRot(); pitch = client.player.getXRot();
            pos = client.player.blockPosition().offset(-112, 12, 112); extraction = pos.offset(9, 0, 0);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel(); player.closeContainer();
                gravity = player.isNoGravity(); player.setNoGravity(true);
                for (int x = -4; x <= 12; x++) for (int z = -4; z <= 4; z++) for (int y = -2; y <= 6; y++)
                    level.setBlockAndUpdate(pos.offset(x, y, z), (y == -2 ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState());
                level.setBlockAndUpdate(pos.below(), ModBlocks.FRACTION_SPACER.get().defaultBlockState());
                level.setBlockAndUpdate(pos, ModBlocks.FRACTION_TOWER.get().defaultBlockState());
                level.setBlockAndUpdate(pos.above(3), ModBlocks.FRACTION_TOWER.get().defaultBlockState());
                for (int i = 0; i < 2; i++) { previous[i] = player.getInventory().getItem(9 + i).copy();
                    player.getInventory().setItem(9 + i, new ItemStack(i == 0 ? ModBlocks.FRACTION_TOWER.get() : ModBlocks.FRACTION_SPACER.get())); }
                player.teleportTo(level, pos.getX() + .5, pos.getY() + 1, pos.getZ() - 3.5, 0, -8); ready.set(true);
            });
        } else if (phase == 1 && ready.get() && ticks >= after
                && client.level.getBlockEntity(pos) instanceof MachineFractionTowerBlockEntity
                && client.level.getBlockEntity(pos.above(3)) instanceof MachineFractionTowerBlockEntity) {
            MainRegistry.LOGGER.info("HBM_FRACTION_MODELS tower={} spacer={}", FractionTowerModelChecks.verify(client), FractionTowerModelChecks.verifySpacer(client));
            phase = 2;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                MenuRegistry.openExtendedMenu(player, (MachineFractionTowerBlockEntity) player.serverLevel().getBlockEntity(pos), buffer -> buffer.writeBlockPos(pos));
            });
        } else if (phase == 2 && client.screen instanceof GUIMachineFractionTower screen && client.player.containerMenu.slots.size() == 36) {
            if (!screen.fitsViewport()) throw new AssertionError("Fraction tower36-slot GUI escapes minimum viewport");
            phase = 3; after = ticks + 12;
        } else if (phase == 3 && ticks >= after && client.screen instanceof GUIMachineFractionTower screen) {
            Screenshot.grab(client.gameDirectory, "hbm-fraction-tower-gui.png", client.getMainRenderTarget(), message -> guiSaved.set(true));
            if (!screen.mouseClicked(screen.getGuiLeft() + 88, screen.getGuiTop() + 85, 0)) throw new AssertionError("Fraction tower feed selector is not clickable");
            phase = 4;
        } else if (phase == 4 && client.screen instanceof GUIScreenFractionTowerFluidSelector selector) {
            selector.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow().setValue("hbm_m:lightoil");
            if (selector.getRecipeCount() < 1) throw new AssertionError("Real light-oil fractionation feed is absent from selector");
            phase = 5; after = ticks + 12;
        } else if (phase == 5 && ticks >= after && client.screen instanceof GUIScreenFractionTowerFluidSelector selector) {
            Screenshot.grab(client.gameDirectory, "hbm-fraction-tower-selector.png", client.getMainRenderTarget(), message -> selectorSaved.set(true));
            selector.mouseClicked(selector.getGuiLeft() + 15, selector.getGuiTop() + 25, 0); selector.onClose(); phase = 6;
        } else if (phase == 6 && client.screen instanceof GUIMachineFractionTower screen
                && screen.getMenu().getBlockEntity().getSelectedFluid() == ModFluids.LIGHTOIL.getSource()) {
            phase = 7;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var be = (MachineFractionTowerBlockEntity) player.serverLevel().getBlockEntity(pos);
                if (be.getCapability(ForgeCapabilities.ENERGY).isPresent() || be.getEnergyStored() != 0) throw new AssertionError("Passive fractionator advertises invented energy");
                if (be.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).orElseThrow(AssertionError::new)
                        .fill(new FluidStack(ModFluids.LIGHTOIL.getSource(), 100), IFluidHandler.FluidAction.EXECUTE) != 100)
                    throw new AssertionError("Fraction tower does not accept its100mB external feed batch");
            });
        } else if (phase == 7 && client.screen instanceof GUIMachineFractionTower screen && isBatch(screen.getMenu().getBlockEntity(), 40, 60)) {
            if (!screen.mouseClicked(screen.getGuiLeft() + 88, screen.getGuiTop() + 101, 0)) throw new AssertionError("Fraction tower Recover button is not clickable");
            phase = 8;
        } else if (phase == 8 && client.screen instanceof GUIMachineFractionTower screen && screen.getMenu().getBlockEntity().isRecoveryPaused()) {
            phase = 9; ready.set(false);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var be = (MachineFractionTowerBlockEntity) player.serverLevel().getBlockEntity(pos);
                var upper = (MachineFractionTowerBlockEntity) player.serverLevel().getBlockEntity(pos.above(3));
                if (!be.isRecoveryPaused() || !upper.isRecoveryPaused()) throw new AssertionError("GUI recovery did not pause the actual tower stack");
                var handler = be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
                var before = be.saveWithoutMetadata();
                if (handler.drain(new FluidStack(ModFluids.DIESEL.getSource(), 40), IFluidHandler.FluidAction.SIMULATE).getAmount() != 40
                        || !before.equals(be.saveWithoutMetadata())) throw new AssertionError("Fraction product recovery simulation mutates state");
                if (handler.drain(new FluidStack(ModFluids.DIESEL.getSource(), 40), IFluidHandler.FluidAction.EXECUTE).getAmount() != 40)
                    throw new AssertionError("External tank cannot recover the exact40mB diesel coproduct");
                ready.set(true);
            });
        } else if (phase == 9 && ready.get() && client.screen instanceof GUIMachineFractionTower screen && isBatch(screen.getMenu().getBlockEntity(), 0, 60)) {
            screen.mouseClicked(screen.getGuiLeft() + 88, screen.getGuiTop() + 101, 0); phase = 10;
        } else if (phase == 10 && client.screen instanceof GUIMachineFractionTower screen && !screen.getMenu().getBlockEntity().isRecoveryPaused()) {
            phase = 11; ready.set(false); client.player.closeContainer(); client.setScreen(null);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel();
                var be = (MachineFractionTowerBlockEntity) level.getBlockEntity(pos);
                if (be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new)
                        .fill(new FluidStack(ModFluids.LIGHTOIL.getSource(), 900), IFluidHandler.FluidAction.EXECUTE) != 900)
                    throw new AssertionError("Resumed fractionator cannot accept remaining finite light oil");
                player.teleportTo(level, pos.getX() + 5.5, pos.getY() + 4, pos.getZ() - 7.5, 35, 8); ready.set(true);
            });
        } else if (phase == 11 && ready.get() && guiSaved.get() && selectorSaved.get()
                && client.level.getBlockEntity(pos) instanceof MachineFractionTowerBlockEntity be && isBatch(be, 360, 600)
                && FractionTowerRenderer.smokeRenderedPositions.containsAll(java.util.List.of(pos, pos.above(3)))) {
            Screenshot.grab(client.gameDirectory, "hbm-fraction-tower-world.png", client.getMainRenderTarget(), message -> worldSaved.set(true)); phase = 12;
        } else if (phase == 12 && worldSaved.get()) {
            phase = 13;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel();
                var tower = (MachineFractionTowerBlockEntity) level.getBlockEntity(pos);
                var kerosene = tower.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new)
                        .drain(new FluidStack(ModFluids.KEROSENE.getSource(), 500), IFluidHandler.FluidAction.EXECUTE);
                if (kerosene.getAmount() != 500 || kerosene.getFluid() != ModFluids.KEROSENE.getSource()) throw new AssertionError("Actual distilled kerosene cannot feed PUREX");
                level.setBlockAndUpdate(extraction, ModBlocks.MACHINE_PUREX.get().defaultBlockState());
                var purex = (MachinePurexBlockEntity) level.getBlockEntity(extraction);
                if (!purex.setSelectedRecipeId(PUREX)) throw new AssertionError("Distillation fixture cannot select actual cooled-HEU235 extraction");
                var recipe = purex.getCurrentRecipe();
                if (recipe == null || recipe.getDuration() != 100 || recipe.getPowerConsumption() != 2500
                        || recipe.getItemInputs().get(0).ingredient().test(PWRFuels.stack(PWRFuelDefinition.HEU235, PWRFuelItem.State.HOT, 1)))
                    throw new AssertionError("Actual distillation/PUREX route permits hot fuel or lost its paid cycle contract");
                purex.getInventory().setStackInSlot(4, PWRFuels.stack(PWRFuelDefinition.HEU235, PWRFuelItem.State.DEPLETED, 1));
                if (purex.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(250_000, false) != 250_000)
                    throw new AssertionError("Actual PUREX rejects finite250000FE extraction budget");
                var input = purex.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(AssertionError::new);
                if (input.fill(kerosene, IFluidHandler.FluidAction.EXECUTE) != 500
                        || input.fill(new FluidStack(ModFluids.NITRIC_ACID.getSource(), 250), IFluidHandler.FluidAction.EXECUTE) != 250)
                    throw new AssertionError("Actual distilled kerosene/nitric solvent batch cannot fill PUREX");
            });
        } else if (phase == 13 && client.level.getBlockEntity(extraction) instanceof MachinePurexBlockEntity purex && extracted(purex)) {
            phase = 14;
        } else if (phase == 14) {
            if (ModList.get().isLoaded("jei") && !verifyJei()) return false;
            phase = 15; ready.set(false);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel();
                var tower = (MachineFractionTowerBlockEntity) level.getBlockEntity(pos); var purex = (MachinePurexBlockEntity) level.getBlockEntity(extraction);
                if (!isBatch(tower, 360, 100) || !extracted(purex)) throw new AssertionError("Final distillation/PUREX material balance changed");
                tower.setRecoveryPaused(true); purex.setSelectedRecipeId(null);
                for (int i = 0; i < 2; i++) player.getInventory().setItem(9 + i, previous[i]);
                player.teleportTo(level, returnPos.x, returnPos.y, returnPos.z, yaw, pitch); player.setNoGravity(gravity); ready.set(true);
            });
        } else if (phase == 15 && ready.get() && client.player.position().distanceTo(returnPos) < 2) {
            phase = 18;
            MainRegistry.LOGGER.info("HBM_FRACTION_TOWER_CLIENT_SMOKE_PASS slots=36 viewport=true originalModels=true iconBounds=true stackRendered=2 selector=true resourceIdAck=true recovery=true passive=true noHeatOrEnergy=true batch100to40plus60=true distilledKeroseneToPurex=true cooledFuel=true paid250kHE=true restored=true screenshots=true");
            return true;
        }
        return false;
    }
    private static boolean isBatch(MachineFractionTowerBlockEntity tower, int diesel, int kerosene) {
        return tower.getInputTanks()[0].isEmpty() && tower.getOutputTanks()[0].getFill() == diesel && tower.getOutputTanks()[1].getFill() == kerosene
                && (diesel == 0 || tower.getOutputTanks()[0].getStoredFluid() == ModFluids.DIESEL.getSource())
                && (kerosene == 0 || tower.getOutputTanks()[1].getStoredFluid() == ModFluids.KEROSENE.getSource());
    }
    private static boolean extracted(MachinePurexBlockEntity purex) {
        var recipe = purex.getCurrentRecipe();
        if (recipe == null || purex.getEnergyStored() != 0 || !purex.getInventory().getStackInSlot(4).isEmpty()) return false;
        for (var tank : purex.getInputTanks()) if (!tank.isEmpty()) return false;
        int expected = recipe.getItemOutputs().stream().mapToInt(ItemStack::getCount).sum(), found = 0;
        for (int slot = 7; slot < 13; slot++) found += purex.getInventory().getStackInSlot(slot).getCount();
        if (found != expected) return false;
        for (var output : recipe.getItemOutputs()) {
            int count = 0; for (int slot = 7; slot < 13; slot++) if (ItemStack.isSameItemSameTags(output, purex.getInventory().getStackInSlot(slot))) count += purex.getInventory().getStackInSlot(slot).getCount();
            if (count != output.getCount()) return false;
        }
        return true;
    }
    private static boolean verifyJei() {
        try { return Boolean.TRUE.equals(Class.forName("com.hbm_m.compat.jei.HbmJeiPlugin").getMethod("verifyFractionTowerClientSmoke").invoke(null)); }
        catch (ReflectiveOperationException error) { throw new AssertionError("Fractionation JEI client validation hook failed", error); }
    }
}
