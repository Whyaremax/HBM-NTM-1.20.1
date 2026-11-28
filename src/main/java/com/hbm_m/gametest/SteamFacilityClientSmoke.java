package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineIndustrialTurbineBlock;
import com.hbm_m.block.machines.MachinePoweredCondenserBlock;
import com.hbm_m.blockentity.machines.MachineIndustrialTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachinePoweredCondenserBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamCondenserBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachineTurbineBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.client.model.SteamFacilityModelChecks;
import com.hbm_m.client.overlay.SteamFacilityLookOverlay;
import com.hbm_m.client.render.implementations.IndustrialTurbineRenderer;
import com.hbm_m.client.render.implementations.PoweredCondenserRenderer;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.GUIMachineSteamTurbine;
import com.hbm_m.inventory.gui.GUIMachineTurbine;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.SteamTurbineProcess;
import com.hbm_m.sound.ClientSoundManager;
import dev.architectury.registry.menu.MenuRegistry;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;

/** Real paid steam conversion, both original menus, animated no-GUI facilities and JEI. */
public final class SteamFacilityClientSmoke {
    private static final int MENU_STEAM = 20_000, INDUSTRIAL_POOL = 100_000, CONDENSER_POOL = 600;
    private static final long BASELINE = 123_456;
    private static int phase, ticks, after;
    private static BlockPos small, regular, industrial, condenser, passive;
    private static Vec3 returnPos;
    private static float yaw, pitch;
    private static boolean gravity;
    private static final ItemStack[] previous = new ItemStack[5];
    private static final AtomicBoolean ready = new AtomicBoolean(), smallSaved = new AtomicBoolean(), regularSaved = new AtomicBoolean(), worldSaved = new AtomicBoolean(), hudSaved = new AtomicBoolean();
    private static final AtomicInteger industrialFed = new AtomicInteger(), condenserFed = new AtomicInteger();
    private SteamFacilityClientSmoke() {}
    public static boolean verify(Minecraft client) {
        if (phase == 12) return true;
        if (++ticks > 700) throw new AssertionError("Steam-facility client smoke timed out phase=" + phase + " screen=" + client.screen + " industrialFed=" + industrialFed + " condenserFed=" + condenserFed + " hit=" + client.hitResult + " overlay=" + SteamFacilityLookOverlay.smokeRendered);
        var server = client.getSingleplayerServer(); if (server == null || client.player == null || client.level == null) return false;
        var uuid = client.player.getUUID();
        if (phase == 0) {
            phase = 1; after = ticks + 35; client.setScreen(null); IndustrialTurbineRenderer.resetSmoke(); PoweredCondenserRenderer.resetSmoke(); SteamFacilityLookOverlay.smokeRendered = false;
            returnPos = client.player.position(); yaw = client.player.getYRot(); pitch = client.player.getXRot(); var origin = client.player.blockPosition().offset(112, 12, -160);
            small = origin.offset(-6, 0, -7); regular = origin.offset(-6, 0, 0); industrial = origin.offset(3, 0, -6); condenser = origin.offset(3, 0, 4); passive = origin.offset(-6, 0, 5);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel(); player.closeContainer(); gravity = player.isNoGravity(); player.setNoGravity(true);
                for (int x = -10; x <= 9; x++) for (int z = -11; z <= 8; z++) for (int y = -1; y <= 7; y++) level.setBlockAndUpdate(origin.offset(x, y, z), (y == -1 ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState());
                var blocks = java.util.List.of(ModBlocks.STEAM_TURBINE.get(), ModBlocks.TURBINE.get(), ModBlocks.INDUSTRIAL_TURBINE.get(), ModBlocks.CONDENSER_POWERED.get(), ModBlocks.STEAM_CONDENSER.get());
                var positions = java.util.List.of(small, regular, industrial, condenser, passive);
                for (int i = 0; i < blocks.size(); i++) { level.setBlockAndUpdate(positions.get(i), blocks.get(i).defaultBlockState()); previous[i] = player.getInventory().getItem(9 + i).copy(); player.getInventory().setItem(9 + i, new ItemStack(blocks.get(i))); }
                for (var pos : java.util.List.of(small, regular)) {
                    var be = (MachineSteamTurbineBlockEntity) level.getBlockEntity(pos); be.setEnergyStored(BASELINE);
                    var port = be.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST).orElseThrow(AssertionError::new);
                    var saved = be.saveWithoutMetadata(); if (port.fill(new FluidStack(ModFluids.STEAM.getSource(), MENU_STEAM), IFluidHandler.FluidAction.SIMULATE) != MENU_STEAM || !saved.equals(be.saveWithoutMetadata())) throw new AssertionError("Turbine fill simulation mutated machine state");
                    if (port.fill(new FluidStack(ModFluids.STEAM.getSource(), MENU_STEAM), IFluidHandler.FluidAction.EXECUTE) != MENU_STEAM || be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).canReceive()) throw new AssertionError("Turbine did not accept real steam or invented generator input power");
                }
                var activeCondenser = (MachinePoweredCondenserBlockEntity) level.getBlockEntity(condenser);
                if (activeCondenser.getCapability(ForgeCapabilities.ENERGY, Direction.EAST).orElseThrow(AssertionError::new).receiveEnergy(100 * activeCondenser.getPowerPerMb(), false) != 100 * activeCondenser.getPowerPerMb()
                        || !activeCondenser.getTanks()[0].isEmpty() || !activeCondenser.getTanks()[1].isEmpty()) throw new AssertionError("Idle powered condenser cannot accept its real1000FE charge without steam");
                var passiveBe = (MachineSteamCondenserBlockEntity) level.getBlockEntity(passive);
                if (passiveBe.getCapability(ForgeCapabilities.ENERGY).isPresent() || passiveBe.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(new FluidStack(ModFluids.SPENTSTEAM.getSource(), 100), IFluidHandler.FluidAction.EXECUTE) != 100) throw new AssertionError("Passive condenser lost its actual no-power fluid contract");
                player.teleportTo(level, small.getX() + .5, small.getY(), small.getZ() - 3.5, 0, 15); ready.set(true);
            });
        } else if (phase == 1 && ready.get() && ticks >= after && client.level.getBlockEntity(small) instanceof MachineSteamTurbineBlockEntity be && be.getInputTanks()[0].isEmpty()
                && client.level.getBlockEntity(condenser) instanceof MachinePoweredCondenserBlockEntity idleCondenser
                && idleCondenser.getEnergyStored() == 1000 && idleCondenser.getTanks()[0].isEmpty() && idleCondenser.getTanks()[1].isEmpty()) {
            var rule = SteamTurbineProcess.resolve(ModFluids.STEAM.getSource(), MachineSteamTurbineBlockEntity.SMALL_EFFICIENCY);
            if (be.getOutputTanks()[0].getFill() != MENU_STEAM / rule.inputAmount() * rule.outputAmount()) throw new AssertionError("Small turbine lost real steam coproducts");
            verifyNames(client);
            for (var block : java.util.List.of(ModBlocks.STEAM_TURBINE.get(), ModBlocks.TURBINE.get(), ModBlocks.STEAM_CONDENSER.get())) MainRegistry.LOGGER.info("HBM_STEAM_FACILITY_MODEL {} {}", block, SteamFacilityModelChecks.verify(client, block, Set.of()));
            MainRegistry.LOGGER.info("HBM_STEAM_FACILITY_MODEL industrial {}", SteamFacilityModelChecks.verify(client, ModBlocks.INDUSTRIAL_TURBINE.get(), Set.of("Turbine", "Gauge", "Flywheel")));
            MainRegistry.LOGGER.info("HBM_STEAM_FACILITY_MODEL condenser {}", SteamFacilityModelChecks.verify(client, ModBlocks.CONDENSER_POWERED.get(), Set.of("Condenser", "Fan1", "Fan2")));
            MainRegistry.LOGGER.info("HBM_STEAM_IDLE_CONDENSER_SYNC_PASS energy=1000 steam=0 water=0");
            phase = 2; server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var powered = (MachinePoweredCondenserBlockEntity) player.serverLevel().getBlockEntity(condenser);
                if (powered.getEnergyStored() != 1000 || powered.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST).orElseThrow(AssertionError::new).fill(new FluidStack(ModFluids.SPENTSTEAM.getSource(), 100), IFluidHandler.FluidAction.EXECUTE) != 100)
                    throw new AssertionError("Initial synchronized idle charge did not accept its later100mB batch");
                MenuRegistry.openExtendedMenu(player, (MachineSteamTurbineBlockEntity) player.serverLevel().getBlockEntity(small), buffer -> buffer.writeBlockPos(small));
            });
        } else if (phase == 2 && client.screen instanceof GUIMachineSteamTurbine screen) {
            verifyMenuTitle(screen.getTitle(), "container.hbm_m.steam_turbine");
            var rule = SteamTurbineProcess.resolve(ModFluids.STEAM.getSource(), MachineSteamTurbineBlockEntity.SMALL_EFFICIENCY);
            if (screen.getMenu().getEnergyStored() != BASELINE + rule.energyForOperations(MENU_STEAM / rule.inputAmount())) return false;
            if (!screen.fitsViewport() || screen.getMenu().slots.size() != 43 || screen.getMenu().getMaxEnergyStored() != 1_000_000L) throw new AssertionError("Original small turbine menu clips or corrupts its64-bit telemetry");
            phase = 3; after = ticks + 12;
        } else if (phase == 3 && ticks >= after && client.screen instanceof GUIMachineSteamTurbine) {
            Screenshot.grab(client.gameDirectory, "hbm-small-turbine-gui.png", client.getMainRenderTarget(), message -> smallSaved.set(true)); phase = 4;
            server.execute(() -> { var player = server.getPlayerList().getPlayer(uuid); player.closeContainer(); player.teleportTo(player.serverLevel(), regular.getX() + .5, regular.getY(), regular.getZ() - 3.5, 0, 15); MenuRegistry.openExtendedMenu(player, (MachineTurbineBlockEntity) player.serverLevel().getBlockEntity(regular), buffer -> buffer.writeBlockPos(regular)); });
        } else if (phase == 4 && client.screen instanceof GUIMachineTurbine screen) {
            verifyMenuTitle(screen.getTitle(), "container.hbm_m.turbine");
            var rule = SteamTurbineProcess.resolve(ModFluids.STEAM.getSource(), MachineTurbineBlockEntity.REGULAR_EFFICIENCY);
            if (screen.getMenu().getEnergyStored() != BASELINE + rule.energyForOperations(MENU_STEAM / rule.inputAmount())) return false;
            if (!screen.fitsViewport() || screen.getMenu().slots.size() != 43 || screen.getMenu().getMaxEnergyStored() != 1_000_000L) throw new AssertionError("Original regular turbine menu clips or corrupts its64-bit telemetry");
            phase = 5; after = ticks + 12;
        } else if (phase == 5 && ticks >= after && client.screen instanceof GUIMachineTurbine) {
            Screenshot.grab(client.gameDirectory, "hbm-regular-turbine-gui.png", client.getMainRenderTarget(), message -> regularSaved.set(true)); client.player.closeContainer(); client.setScreen(null); phase = 6; after = ticks + 35; ready.set(false);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel(); player.closeContainer();
                var powered = (MachinePoweredCondenserBlockEntity) level.getBlockEntity(condenser); var natural = (MachineSteamCondenserBlockEntity) level.getBlockEntity(passive);
                if (powered.getEnergyStored() != 0 || powered.getTanks()[1].getFill() != 100 || powered.getTanks()[1].getStoredFluid() != Fluids.WATER || natural.getTanks()[1].getFill() != 100 || natural.getTanks()[1].getStoredFluid() != Fluids.WATER) throw new AssertionError("Condenser did not yield exactly paid/passive100mB vanilla water");
                player.teleportTo(level, industrial.getX() - 11, industrial.getY() + 5, industrial.getZ() - 12, -42, 18); ready.set(true);
            });
        } else if (phase == 6 && ready.get() && ticks >= after && smallSaved.get() && regularSaved.get() && IndustrialTurbineRenderer.smokeMoved && PoweredCondenserRenderer.smokeMoved
                && IndustrialTurbineRenderer.smokeParts.containsAll(Set.of("Turbine", "Gauge", "Flywheel")) && PoweredCondenserRenderer.smokeParts.containsAll(Set.of("Condenser", "Fan1", "Fan2")) && ClientSoundManager.isSoundActive(industrial, "machine")) {
            Screenshot.grab(client.gameDirectory, "hbm-steam-facility-world.png", client.getMainRenderTarget(), message -> worldSaved.set(true)); phase = 7;
        } else if (phase == 7 && worldSaved.get() && industrialFed.get() == INDUSTRIAL_POOL && condenserFed.get() == CONDENSER_POOL
                && client.level.getBlockEntity(condenser) instanceof MachinePoweredCondenserBlockEntity finishedCondenser
                && finishedCondenser.getTanks()[0].isEmpty() && finishedCondenser.getEnergyStored() == 0 && finishedCondenser.getTanks()[1].getFill() == 100 + CONDENSER_POOL) {
            phase = 8; after = ticks + 10; ready.set(false); SteamFacilityLookOverlay.smokeRendered = false;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel(); var be = (MachineIndustrialTurbineBlockEntity) level.getBlockEntity(industrial);
                var rule = SteamTurbineProcess.resolve(ModFluids.STEAM.getSource(), MachineIndustrialTurbineBlockEntity.INDUSTRIAL_EFFICIENCY);
                long retained = be.getEnergyStored() + be.getFlywheelEnergy() + rule.energyForOperations(be.getInputTanks()[0].getFill() / rule.inputAmount());
                if (retained != rule.energyForOperations(INDUSTRIAL_POOL / rule.inputAmount()) || be.getOutputTanks()[0].getFill() != (INDUSTRIAL_POOL - be.getInputTanks()[0].getFill()) / rule.inputAmount() * rule.outputAmount()) throw new AssertionError("Industrial steam, flywheel, electricity and exhaust are not conserved");
                var energy = be.getCapability(ForgeCapabilities.ENERGY, Direction.SOUTH).orElseThrow(AssertionError::new); long before = be.getEnergyStored();
                if (energy.extractEnergy(1000, true) != 1000 || be.getEnergyStored() != before || energy.extractEnergy(1000, false) != 1000 || be.getEnergyStored() != before - 1000) throw new AssertionError("Industrial generator cannot supply realFE safely");
                var powered = (MachinePoweredCondenserBlockEntity) level.getBlockEntity(condenser); if (!powered.getTanks()[0].isEmpty() || powered.getEnergyStored() != 0 || powered.getTanks()[1].getFill() != 100 + CONDENSER_POOL) throw new AssertionError("Finite powered-condenser fixture left unpaid/residual material");
                var saved = be.saveWithoutMetadata(); long flywheel = be.getFlywheelEnergy(); be.load(saved); if (be.getFlywheelEnergy() != flywheel || !saved.equals(be.saveWithoutMetadata())) throw new AssertionError("Industrial flywheel and tanks did not survive save/reload");
                // Aim the real player camera at the top-front physical body part,
                // within normal picking range. Do not fabricate a hit or invoke the HUD directly.
                player.teleportTo(level, condenser.getX() + .5, condenser.getY() + 3.5, condenser.getZ() - 3.5, 0, 45);
                ready.set(true);
            });
        } else if (phase == 8 && ready.get() && ticks >= after && SteamFacilityLookOverlay.smokeRendered
                && client.hitResult instanceof BlockHitResult hit && client.level.getBlockEntity(hit.getBlockPos()) instanceof UniversalMachinePartBlockEntity part
                && condenser.equals(part.getControllerPos())) {
            Screenshot.grab(client.gameDirectory, "hbm-steam-facility-hud.png", client.getMainRenderTarget(), message -> hudSaved.set(true));
            MainRegistry.LOGGER.info("HBM_STEAM_FACILITY_HUD_SMOKE_PASS actualPart={} controller={}", hit.getBlockPos(), part.getControllerPos()); phase = 11;
        } else if (phase == 11 && hudSaved.get()) {
            phase = 9;
        } else if (phase == 9) {
            if (ModList.get().isLoaded("jei") && !verifyJei()) return false;
            phase = 10; ready.set(false); server.execute(() -> { var player = server.getPlayerList().getPlayer(uuid); for (int i = 0; i < 5; i++) player.getInventory().setItem(9 + i, previous[i]); player.teleportTo(player.serverLevel(), returnPos.x, returnPos.y, returnPos.z, yaw, pitch); player.setNoGravity(gravity); ready.set(true); });
        } else if (phase == 10 && ready.get() && client.player.position().distanceTo(returnPos) < 2) {
            phase = 12; MainRegistry.LOGGER.info("HBM_STEAM_FACILITY_CLIENT_SMOKE_PASS menus43=true viewport=true energy64=true idleChargeSync=true actualPartHUD=true namesResolved=true canonicalEnRu=true stages=true originalModels=true itemBounds=true flywheel=true condenserFans=true turbineLoop=true vanillaWater=true paidCondenser=true passiveCondenser=true materialEnergyConservation=true realFE=true saveReload=true screenshots=true restored=true"); return true;
        }
        if (phase == 6 || phase == 7) server.execute(() -> {
            var player = server.getPlayerList().getPlayer(uuid); if (player == null) return; var level = player.serverLevel();
            if (industrialFed.get() < INDUSTRIAL_POOL) industrialFed.addAndGet(((MachineIndustrialTurbineBlockEntity) level.getBlockEntity(industrial)).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST).orElseThrow(AssertionError::new).fill(new FluidStack(ModFluids.STEAM.getSource(), Math.min(2000, INDUSTRIAL_POOL - industrialFed.get())), IFluidHandler.FluidAction.EXECUTE));
            if (condenserFed.get() < CONDENSER_POOL) {
                var be = (MachinePoweredCondenserBlockEntity) level.getBlockEntity(condenser); int amount = Math.min(10, CONDENSER_POOL - condenserFed.get());
                if (be.getCapability(ForgeCapabilities.ENERGY, Direction.EAST).orElseThrow(AssertionError::new).receiveEnergy(amount * be.getPowerPerMb(), false) != amount * be.getPowerPerMb()
                        || be.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST).orElseThrow(AssertionError::new).fill(new FluidStack(ModFluids.SPENTSTEAM.getSource(), amount), IFluidHandler.FluidAction.EXECUTE) != amount) throw new AssertionError("Condenser finite paidfeed was rejected"); condenserFed.addAndGet(amount);
            }
        });
        return false;
    }
    private static void verifyMenuTitle(net.minecraft.network.chat.Component title, String key) {
        String actual = title.getString();
        if (!net.minecraft.client.resources.language.I18n.exists(key) || actual.isBlank() || actual.equals(key)
                || actual.startsWith("container.") || actual.contains("WIP"))
            throw new AssertionError("Actual turbine screen has an unresolved/stale menu title: " + key + " = " + actual);
    }

    private static void verifyNames(Minecraft client) {
        var blocks = java.util.List.of(ModBlocks.STEAM_TURBINE.get(), ModBlocks.TURBINE.get(), ModBlocks.INDUSTRIAL_TURBINE.get(), ModBlocks.STEAM_CONDENSER.get(), ModBlocks.CONDENSER_POWERED.get());
        for (var block : blocks) {
            var stack = new ItemStack(block); var blockName = block.getName().getString(); var itemName = stack.getHoverName().getString();
            if (!net.minecraft.client.resources.language.I18n.exists(block.getDescriptionId()) || blockName.equals(block.getDescriptionId())
                    || itemName.equals(stack.getDescriptionId()) || blockName.contains("WIP") || itemName.contains("WIP"))
                throw new AssertionError("Supported steam facility has an unresolved/stale block or item name: " + block + " block=" + blockName + " item=" + itemName);
        }
        for (var locale : java.util.List.of("en_us", "ru_ru")) {
            var location = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("hbm_m", "lang/" + locale + ".json");
            try (var reader = client.getResourceManager().getResource(location).orElseThrow(() -> new AssertionError("Missing canonical steam-facility locale: " + locale)).openAsReader()) {
                var translations = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                for (var block : blocks) {
                    var key = block.getDescriptionId(); var entry = translations.get(key);
                    if (entry == null || entry.getAsString().isBlank() || entry.getAsString().equals(key) || entry.getAsString().contains("WIP"))
                        throw new AssertionError("Canonical steam-facility translation is missing/stale: " + locale + " " + key);
                }
                for (var key : java.util.List.of("container.hbm_m.steam_turbine", "container.hbm_m.turbine")) {
                    var entry = translations.get(key);
                    if (entry == null || entry.getAsString().isBlank() || entry.getAsString().equals(key) || entry.getAsString().contains("WIP"))
                        throw new AssertionError("Canonical turbine menu title is missing/stale: " + locale + " " + key);
                }
            } catch (java.io.IOException error) { throw new AssertionError("Cannot inspect canonical steam-facility translations: " + locale, error); }
        }
        MainRegistry.LOGGER.info("HBM_STEAM_FACILITY_NAMES_PASS blocks=5 items=5 canonicalLocales=en_us,ru_ru");
    }

    private static boolean verifyJei() {
        try { return Boolean.TRUE.equals(Class.forName("com.hbm_m.compat.jei.HbmJeiPlugin").getMethod("verifySteamFacilityClientSmoke").invoke(null)); }
        catch (ReflectiveOperationException error) { throw new AssertionError("Steam facility JEI client hook failed", error); }
    }
}
