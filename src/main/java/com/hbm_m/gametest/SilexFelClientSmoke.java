package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineFelBlock;
import com.hbm_m.block.machines.MachineSilexBlock;
import com.hbm_m.blockentity.machines.MachineFelBlockEntity;
import com.hbm_m.blockentity.machines.MachineSilexBlockEntity;
import com.hbm_m.client.model.SilexFelModelChecks;
import com.hbm_m.client.render.implementations.FelRenderer;
import com.hbm_m.client.render.implementations.SilexRenderer;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.GUIMachineFel;
import com.hbm_m.inventory.gui.GUIMachineSilex;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.SilexRecipe;
import com.hbm_m.recipe.SilexWavelength;
import com.hbm_m.sound.ClientSoundManager;
import dev.architectury.registry.menu.MenuRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;

/** Real external paid laser pulses, persisted dissolved solution, safe GUI controls and original assets. */
public final class SilexFelClientSmoke {
    private static final ResourceLocation RECIPE = ResourceLocation.fromNamespaceAndPath("hbm_m", "silex/pellet_hep239_4");
    private static final ResourceLocation FEED = ResourceLocation.fromNamespaceAndPath("hbm_m", "rbmk_spent_pellet_hep239_4");
    private static int phase, ticks, after;
    private static BlockPos felPos, silexPos;
    private static Vec3 returnPos;
    private static float yaw, pitch;
    private static boolean gravity;
    private static final ItemStack[] previous = new ItemStack[2];
    private static final AtomicBoolean ready = new AtomicBoolean(), silexSaved = new AtomicBoolean(), felSaved = new AtomicBoolean(), worldSaved = new AtomicBoolean(), persistedSaved = new AtomicBoolean();
    private SilexFelClientSmoke() {}
    public static boolean verify(Minecraft client) {
        if (phase == 23) return true;
        if (++ticks > 1000) throw new AssertionError("SILEX/FEL client smoke timed out phase=" + phase + " screen=" + client.screen + " state=" + state(client));
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.level == null) return false;
        var uuid = client.player.getUUID();
        if (phase == 0) {
            phase = 1; after = ticks + 35; client.setScreen(null); FelRenderer.resetSmoke();
            returnPos = client.player.position(); yaw = client.player.getYRot(); pitch = client.player.getXRot();
            felPos = client.player.blockPosition().offset(112, 12, 112); silexPos = felPos.east(8);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel(); player.closeContainer();
                gravity = player.isNoGravity(); player.setNoGravity(true);
                for (int x = -6; x <= 25; x++) for (int z = -4; z <= 4; z++) for (int y = -1; y <= 4; y++)
                    level.setBlockAndUpdate(felPos.offset(x, y, z), (y == -1 ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState());
                level.setBlockAndUpdate(felPos, ModBlocks.FEL.get().defaultBlockState().setValue(MachineFelBlock.FACING, Direction.EAST));
                level.setBlockAndUpdate(silexPos, ModBlocks.SILEX.get().defaultBlockState().setValue(MachineSilexBlock.FACING, Direction.WEST));
                var fel = (MachineFelBlockEntity) level.getBlockEntity(felPos); var chamber = (MachineSilexBlockEntity) level.getBlockEntity(silexPos);
                var recipe = (SilexRecipe) level.getRecipeManager().byKey(RECIPE).orElseThrow();
                var feed = new ItemStack(BuiltInRegistries.ITEM.get(FEED));
                if (recipe.getWavelength() != SilexWavelength.IR || recipe.getDissolvedAmount() != 600 || recipe.getConsumedAmount() != 100
                        || !recipe.getItemInput().test(feed)) throw new AssertionError("Client fixture lacks original600mB spent-HEP239 SILEX recipe");
                if (chamber.getCapability(ForgeCapabilities.ENERGY).isPresent()) throw new AssertionError("SILEX has fake internal electrical power");
                chamber.getInventory().setStackInSlot(0, feed); fel.getInventory().setStackInSlot(1, new ItemStack(ModItems.LASER_CRYSTAL_CO2.get()));
                if (chamber.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).orElseThrow(AssertionError::new)
                        .fill(new FluidStack(ModFluids.PEROXIDE.getSource(), 1000), IFluidHandler.FluidAction.EXECUTE) != 1000)
                    throw new AssertionError("SILEX cannot intake its real external peroxide solvent batch");
                if (fel.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(375_000, false) != 375_000)
                    throw new AssertionError("FEL cannot intake exactly100paid IR laser pulses");
                for (int i = 0; i < 2; i++) { previous[i] = player.getInventory().getItem(9 + i).copy();
                    player.getInventory().setItem(9 + i, new ItemStack(i == 0 ? ModBlocks.FEL.get() : ModBlocks.SILEX.get())); }
                player.teleportTo(level, silexPos.getX() + .5, silexPos.getY() + 1, silexPos.getZ() - 3.5, 0, -8); ready.set(true);
            });
        } else if (phase == 1 && ready.get() && ticks >= after && client.level.getBlockEntity(silexPos) instanceof MachineSilexBlockEntity chamber
                && chamber.getCurrentFill() == 600 && chamber.getTank().getFill() == 400) {
            MainRegistry.LOGGER.info("HBM_SILEX_FEL_MODELS {}", SilexFelModelChecks.verify(client)); phase = 2;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                MenuRegistry.openExtendedMenu(player, (MachineSilexBlockEntity) player.serverLevel().getBlockEntity(silexPos), buffer -> buffer.writeBlockPos(silexPos));
            });
        } else if (phase == 2 && client.screen instanceof GUIMachineSilex screen && client.player.containerMenu.slots.size() == 47
                && screen.getMenu().getCurrentFill() == 600) {
            if (!screen.fitsViewport()) throw new AssertionError("Original222px SILEX47-slot panel clips the minimum viewport");
            phase = 3; after = ticks + 12;
        } else if (phase == 3 && ticks >= after && client.screen instanceof GUIMachineSilex screen) {
            Screenshot.grab(client.gameDirectory, "hbm-silex-gui.png", client.getMainRenderTarget(), message -> silexSaved.set(true));
            if (!screen.mouseClicked(screen.getGuiLeft() + 15, screen.getGuiTop() + 98, 0)) throw new AssertionError("SILEX safe-recovery control is not clickable"); phase = 4;
        } else if (phase == 4 && client.screen instanceof GUIMachineSilex screen && screen.getMenu().isRecoveryPaused()) {
            phase = 5; ready.set(false);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var chamber = (MachineSilexBlockEntity) player.serverLevel().getBlockEntity(silexPos);
                var handler = chamber.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new); var before = chamber.saveWithoutMetadata();
                if (handler.drain(400, IFluidHandler.FluidAction.SIMULATE).getAmount() != 400 || !before.equals(chamber.saveWithoutMetadata())) throw new AssertionError("SILEX recovery simulation mutates solution");
                var recovered = handler.drain(400, IFluidHandler.FluidAction.EXECUTE);
                if (recovered.getAmount() != 400 || recovered.getFluid() != ModFluids.PEROXIDE.getSource()) throw new AssertionError("SILEX raw solvent recovery changed the stored fluid");
                var saved = chamber.saveWithoutMetadata(); chamber.load(saved);
                if (chamber.getCurrentFill() != 600 || !RECIPE.equals(chamber.getSolutionRecipeId()) || !chamber.isRecoveryPaused() || chamber.getSolutionIcon().isEmpty())
                    throw new AssertionError("SILEX recovery erased dissolved material/identity across reload"); ready.set(true);
            });
        } else if (phase == 5 && ready.get() && client.screen instanceof GUIMachineSilex screen && screen.getMenu().getBlockEntity().getTank().isEmpty()) {
            screen.mouseClicked(screen.getGuiLeft() + 15, screen.getGuiTop() + 98, 0); phase = 6;
        } else if (phase == 6 && client.screen instanceof GUIMachineSilex screen && !screen.getMenu().isRecoveryPaused()) {
            client.player.closeContainer(); client.setScreen(null); phase = 7;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel();
                player.teleportTo(level, felPos.getX() + .5, felPos.getY() + 1, felPos.getZ() - 3.5, 0, -8);
                MenuRegistry.openExtendedMenu(player, (MachineFelBlockEntity) level.getBlockEntity(felPos), buffer -> buffer.writeBlockPos(felPos));
            });
        } else if (phase == 7 && client.screen instanceof GUIMachineFel screen && client.player.containerMenu.slots.size() == 38
                && screen.getMenu().getEnergyStored() == 375_000 && screen.getMenu().getMaxEnergyStored() == 20_000_000 && !screen.getMenu().isOn()) {
            if (!screen.fitsViewport()) throw new AssertionError("Original FEL203px38-slot panel clips the minimum viewport");
            if (!screen.mouseClicked(screen.getGuiLeft() + 155, screen.getGuiTop() + 49, 0)) throw new AssertionError("FEL power switch is not clickable"); phase = 8;
        } else if (phase == 8 && client.screen instanceof GUIMachineFel screen && screen.getMenu().isOn()
                && screen.getMenu().getMode() == SilexWavelength.IR && !screen.getMenu().isMissingValidSilex() && FelRenderer.smokeBeamRendered) {
            phase = 9; after = ticks + 12;
        } else if (phase == 9 && ticks >= after && client.screen instanceof GUIMachineFel && ClientSoundManager.isSoundActive(felPos, "machine")) {
            Screenshot.grab(client.gameDirectory, "hbm-fel-gui.png", client.getMainRenderTarget(), message -> felSaved.set(true));
            client.player.closeContainer(); client.setScreen(null); phase = 10; after = ticks + 12;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                player.teleportTo(player.serverLevel(), felPos.getX() + 5, felPos.getY() + 3.5, felPos.getZ() - 10, 0, 8);
            });
        } else if (phase == 10 && ticks >= after && felSaved.get() && silexSaved.get() && FelRenderer.smokeRendered && SilexRenderer.smokeRendered && FelRenderer.smokeBeamRendered
                && client.level.getBlockEntity(felPos) instanceof MachineFelBlockEntity fel && fel.isActive() && ClientSoundManager.isSoundActive(felPos, "machine")) {
            Screenshot.grab(client.gameDirectory, "hbm-silex-fel-world.png", client.getMainRenderTarget(), message -> worldSaved.set(true)); phase = 11;
        } else if (phase == 11 && worldSaved.get() && client.level.getBlockEntity(felPos) instanceof MachineFelBlockEntity fel && fel.getEnergyStored() == 0
                && client.level.getBlockEntity(silexPos) instanceof MachineSilexBlockEntity chamber && chamber.getCurrentFill() == 500 && outputCount(chamber) == 1) {
            phase = 12; ready.set(false);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel();
                var serverChamber = (MachineSilexBlockEntity) level.getBlockEntity(silexPos); var recipe = serverChamber.getCurrentRecipe();
                if (recipe == null || serverChamber.getCurrentFill() != 500 || serverChamber.getRecipeIndex() != 137 || outputCount(serverChamber) != 1
                        || !hasOutput(serverChamber, recipe.outputAt(0))) throw new AssertionError("Real100paid FEL pulses did not produce exactly one deterministic isotope draw");
                var saved = serverChamber.saveWithoutMetadata(); serverChamber.load(saved);
                if (serverChamber.getCurrentFill() != 500 || !RECIPE.equals(serverChamber.getSolutionRecipeId()) || serverChamber.getRecipeIndex() != 137)
                    throw new AssertionError("Partially separated solution lost its remaining500mB or isotope cursor on reload");
                player.teleportTo(level, felPos.getX() + .5, felPos.getY() + 1, felPos.getZ() - 3.5, 0, -8);
                MenuRegistry.openExtendedMenu(player, (MachineFelBlockEntity) level.getBlockEntity(felPos), buffer -> buffer.writeBlockPos(felPos)); ready.set(true);
            });
        } else if (phase == 12 && ready.get() && client.screen instanceof GUIMachineFel screen && screen.getMenu().isOn()) {
            screen.mouseClicked(screen.getGuiLeft() + 155, screen.getGuiTop() + 49, 0); phase = 13;
        } else if (phase == 13 && client.screen instanceof GUIMachineFel screen && !screen.getMenu().isOn()) {
            client.player.closeContainer(); client.setScreen(null); phase = 14;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel();
                player.teleportTo(level, silexPos.getX() + .5, silexPos.getY() + 1, silexPos.getZ() - 3.5, 0, -8);
                MenuRegistry.openExtendedMenu(player, (MachineSilexBlockEntity) level.getBlockEntity(silexPos), buffer -> buffer.writeBlockPos(silexPos));
            });
        } else if (phase == 14 && client.screen instanceof GUIMachineSilex screen && screen.getMenu().getCurrentFill() == 500
                && RECIPE.equals(screen.getMenu().getBlockEntity().getSolutionRecipeId()) && !screen.getMenu().getBlockEntity().getSolutionIcon().isEmpty()) {
            phase = 15; after = ticks + 12;
        } else if (phase == 15 && ticks >= after && client.screen instanceof GUIMachineSilex) {
            Screenshot.grab(client.gameDirectory, "hbm-silex-persisted.png", client.getMainRenderTarget(), message -> persistedSaved.set(true));
            client.player.closeContainer(); client.setScreen(null); phase = 16;
        } else if (phase == 16 && persistedSaved.get()) {
            if (ModList.get().isLoaded("jei") && !verifyJei()) return false;
            phase = 17; ready.set(false);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel();
                ((MachineSilexBlockEntity) level.getBlockEntity(silexPos)).setRecoveryPaused(true);
                if (((MachineFelBlockEntity) level.getBlockEntity(felPos)).isOn()) throw new AssertionError("Real FEL off packet did not reach its server");
                for (int i = 0; i < 2; i++) player.getInventory().setItem(9 + i, previous[i]);
                player.teleportTo(level, returnPos.x, returnPos.y, returnPos.z, yaw, pitch); player.setNoGravity(gravity); ready.set(true);
            });
        } else if (phase == 17 && ready.get() && client.player.position().distanceTo(returnPos) < 2) {
            phase = 23;
            MainRegistry.LOGGER.info("HBM_SILEX_FEL_CLIENT_SMOKE_PASS silexSlots=47 felSlots=38 viewport=true energy16=true capacity20M=true originalModels=true itemBounds=true toggleOnOff=true externalBeam=true loopSound=true passiveSilex=true recovery=true solutionReload=true paid375kHE=true exactlyOneDraw=true remaining500=true deterministicCursor=true restored=true screenshots=true");
            return true;
        }
        return false;
    }
    private static int outputCount(MachineSilexBlockEntity chamber) { int count = 0; for (int slot = 4; slot < 11; slot++) count += chamber.getInventory().getStackInSlot(slot).getCount(); return count; }
    private static boolean hasOutput(MachineSilexBlockEntity chamber, ItemStack expected) {
        for (int slot = 4; slot < 11; slot++) { var stack = chamber.getInventory().getStackInSlot(slot); if (ItemStack.isSameItemSameTags(stack, expected) && stack.getCount() == expected.getCount()) return true; } return false;
    }
    private static String state(Minecraft client) {
        if (client.level == null || felPos == null || silexPos == null) return "uninitialized";
        var a = client.level.getBlockEntity(felPos); var b = client.level.getBlockEntity(silexPos);
        return (a instanceof MachineFelBlockEntity fel ? "fel=" + fel.isOn() + "/" + fel.isActive() + "/" + fel.getEnergyStored() + "/" + fel.getDistance() : "fel missing")
                + (b instanceof MachineSilexBlockEntity chamber ? " silex=" + chamber.getCurrentFill() + "/" + chamber.getProgress() + "/" + chamber.isRecoveryPaused() + "/" + chamber.getSolutionRecipeId() : " silex missing")
                + " beam=" + FelRenderer.smokeBeamRendered + " bodies=" + FelRenderer.smokeRendered + "/" + SilexRenderer.smokeRendered;
    }
    private static boolean verifyJei() {
        try { return Boolean.TRUE.equals(Class.forName("com.hbm_m.compat.jei.HbmJeiPlugin").getMethod("verifySilexClientSmoke").invoke(null)); }
        catch (ReflectiveOperationException error) { throw new AssertionError("SILEX JEI client validation hook failed", error); }
    }
}
