package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachinePurexBlockEntity;
import com.hbm_m.client.model.MachinePurexModelChecks;
import com.hbm_m.client.render.implementations.MachinePurexRenderer;
import com.hbm_m.inventory.gui.GUIMachinePurex;
import com.hbm_m.inventory.gui.GUIScreenPurexRecipeSelector;
import com.hbm_m.item.industrial.PWRFuelDefinition;
import com.hbm_m.item.industrial.PWRFuelItem;
import com.hbm_m.item.industrial.PWRFuels;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.PurexRecipe;
import com.hbm_m.sound.ClientSoundManager;
import dev.architectury.registry.menu.MenuRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.EditBox;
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

/** Opt-in real client: legacy assets, menu packets, selectors, paid HEU235 reprocessing and JEI. */
public final class PurexClientSmoke {
    private static final ResourceLocation RECIPE = ResourceLocation.fromNamespaceAndPath("hbm_m", "purex/pwr_heu235");
    private static int phase, ticks, after;
    private static BlockPos pos;
    private static Vec3 returnPos;
    private static float yaw, pitch;
    private static boolean gravity;
    private static ItemStack previous;
    private static final AtomicBoolean ready = new AtomicBoolean(), guiSaved = new AtomicBoolean(), selectorSaved = new AtomicBoolean(), worldSaved = new AtomicBoolean();
    private PurexClientSmoke() {}

    public static boolean verify(Minecraft client) {
        if (phase == 15) return true;
        if (++ticks > 800) throw new AssertionError("PUREX client smoke timed out phase=" + phase + " screen=" + client.screen);
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.level == null) return false;
        var uuid = client.player.getUUID();
        if (phase == 0) {
            phase = 1; after = ticks + 30; client.setScreen(null); MachinePurexRenderer.resetSmoke();
            returnPos = client.player.position(); yaw = client.player.getYRot(); pitch = client.player.getXRot();
            pos = client.player.blockPosition().offset(96, 12, -96);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel(); player.closeContainer();
                gravity = player.isNoGravity(); player.setNoGravity(true);
                for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) for (int y = -1; y <= 5; y++)
                    level.setBlockAndUpdate(pos.offset(x, y, z), (y == -1 ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState());
                level.setBlockAndUpdate(pos, ModBlocks.MACHINE_PUREX.get().defaultBlockState());
                level.setBlockAndUpdate(pos.above(5), Blocks.STONE_BRICKS.defaultBlockState());
                var be = (MachinePurexBlockEntity) level.getBlockEntity(pos); be.setEnergyStored(123_456);
                previous = player.getInventory().getItem(9).copy(); player.getInventory().setItem(9, new ItemStack(ModBlocks.MACHINE_PUREX.get()));
                player.teleportTo(level, pos.getX() + .5, pos.getY() + 1, pos.getZ() - 3.5, 0, -8); ready.set(true);
            });
        } else if (phase == 1 && ready.get() && ticks >= after && client.level.getBlockEntity(pos) instanceof MachinePurexBlockEntity) {
            MainRegistry.LOGGER.info("HBM_PUREX_MODELS {}", MachinePurexModelChecks.verify(client));
            verifyResearchWasteModels(client); phase = 2;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                MenuRegistry.openExtendedMenu(player, (MachinePurexBlockEntity) player.serverLevel().getBlockEntity(pos), b -> b.writeBlockPos(pos));
            });
        } else if (phase == 2 && client.screen instanceof GUIMachinePurex screen && client.player.containerMenu.slots.size() == 49
                && screen.getMenu().getEnergyStored() == 123_456) {
            if (!screen.fitsViewport()) throw new AssertionError("PUREX original GUI/49 slots clip the viewport");
            phase = 3; after = ticks + 12;
        } else if (phase == 3 && ticks >= after && client.screen instanceof GUIMachinePurex screen) {
            Screenshot.grab(client.gameDirectory, "hbm-purex-gui.png", client.getMainRenderTarget(), m -> guiSaved.set(true));
            if (!screen.mouseClicked(screen.getGuiLeft() + 15, screen.getGuiTop() + 134, 0)) throw new AssertionError("PUREX selector cannot be opened by its actual GUI hit target");
            phase = 4; after = ticks + 12;
        } else if (phase == 4 && ticks >= after && client.screen instanceof GUIScreenPurexRecipeSelector selector) {
            var search = selector.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
            search.setValue("purex/pwr_heu235");
            if (selector.getRecipeCount() != 1) throw new AssertionError("PUREX search did not find its actual HEU235 recipe");
            phase = 16; after = ticks + 12;
        } else if (phase == 16 && ticks >= after && client.screen instanceof GUIScreenPurexRecipeSelector selector) {
            Screenshot.grab(client.gameDirectory, "hbm-purex-selector.png", client.getMainRenderTarget(), m -> selectorSaved.set(true));
            selector.mouseClicked(selector.getGuiLeft() + 15, selector.getGuiTop() + 25, 0); selector.onClose(); phase = 5;
        } else if (phase == 5 && client.screen instanceof GUIMachinePurex screen && RECIPE.equals(screen.getMenu().getBlockEntity().getSelectedRecipeId())) {
            screen.mouseClicked(screen.getGuiLeft() + 15, screen.getGuiTop() + 134, 0); phase = 6;
        } else if (phase == 6 && client.screen instanceof GUIScreenPurexRecipeSelector selector) {
            selector.mouseClicked(selector.getGuiLeft() + 160, selector.getGuiTop() + 62, 0); phase = 7;
        } else if (phase == 7 && client.screen instanceof GUIScreenPurexRecipeSelector selector
                && client.level.getBlockEntity(pos) instanceof MachinePurexBlockEntity be && be.isRecoveryPaused() && be.getSelectedRecipeId() == null) {
            // Real clear packet paused the server. Select again through the UI, not a direct setter.
            var search = selector.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
            search.setValue("purex/pwr_heu235"); selector.mouseClicked(selector.getGuiLeft() + 15, selector.getGuiTop() + 25, 0); selector.onClose(); phase = 8;
        } else if (phase == 8 && client.screen instanceof GUIMachinePurex screen
                && RECIPE.equals(screen.getMenu().getBlockEntity().getSelectedRecipeId()) && !screen.getMenu().getBlockEntity().isRecoveryPaused()) {
            client.player.closeContainer(); client.setScreen(null); phase = 9; ready.set(false); after = ticks + 20;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel();
                var be = (MachinePurexBlockEntity) level.getBlockEntity(pos);
                var recipe = (PurexRecipe) level.getRecipeManager().byKey(RECIPE).orElseThrow();
                if (recipe.getDuration() != 100 || recipe.getPowerConsumption() != 2500 || recipe.getFluidInputs().size() != 2
                        || recipe.getFluidInputs().get(0).amount() != 500 || recipe.getFluidInputs().get(1).amount() != 250
                        || recipe.getItemInputs().size() != 1 || !recipe.getItemInputs().get(0).ingredient().test(PWRFuels.stack(PWRFuelDefinition.HEU235, PWRFuelItem.State.DEPLETED, 1))
                        || recipe.getItemInputs().get(0).ingredient().test(PWRFuels.stack(PWRFuelDefinition.HEU235, PWRFuelItem.State.HOT, 1)))
                    throw new AssertionError("PUREX client fixture lost the100t/2500HE HEU235 extraction recipe");
                be.setEnergyStored(0);
                var energy = be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
                if (energy.receiveEnergy(250_000, false) != 250_000) throw new AssertionError("PUREX rejects the finite paid Forge Energy batch");
                for (int input = 0; input < recipe.getItemInputs().size(); input++) {
                    var ingredient = recipe.getItemInputs().get(input);
                    be.getInventory().setStackInSlot(4 + input, ingredient.ingredient().getItems()[0].copyWithCount(ingredient.count()));
                }
                var fluids = be.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(AssertionError::new);
                for (var input : recipe.getFluidInputs()) if (fluids.fill(new FluidStack(BuiltInRegistries.FLUID.get(input.fluidId()), input.amount()),
                        IFluidHandler.FluidAction.EXECUTE) != input.amount()) throw new AssertionError("PUREX rejects compatible external solvent tanks");
                player.teleportTo(level, pos.getX() + 5.5, pos.getY() + 2.5, pos.getZ() - 6.5, 37, 10); ready.set(true);
            });
        } else if (phase == 9 && ready.get() && ticks >= after && guiSaved.get() && selectorSaved.get()
                && MachinePurexRenderer.smokeDrawnParts.containsAll(java.util.List.of("Base", "Frame", "Fan", "Pump"))
                && MachinePurexRenderer.smokeFanMoved && MachinePurexRenderer.smokePumpMoved && ClientSoundManager.isSoundActive(pos, "machine")) {
            Screenshot.grab(client.gameDirectory, "hbm-purex-world.png", client.getMainRenderTarget(), m -> worldSaved.set(true)); phase = 10;
        } else if (phase == 10 && worldSaved.get() && client.level.getBlockEntity(pos) instanceof MachinePurexBlockEntity be
                && be.getEnergyStored() == 0 && hasOutputs(be)) {
            phase = 11; ready.set(false);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var machine = (MachinePurexBlockEntity) player.serverLevel().getBlockEntity(pos);
                if (machine.getEnergyStored() != 0 || !hasOutputs(machine) || !machine.getInventory().getStackInSlot(4).isEmpty())
                    throw new AssertionError("PUREX client fixture did not consume its250kHE/cooled assembly exactly once");
                for (var tank : machine.getInputTanks()) if (!tank.isEmpty()) throw new AssertionError("PUREX did not consume its exact solvent batch");
                ready.set(true);
            });
        } else if (phase == 11 && ready.get()) {
            if (ModList.get().isLoaded("jei") && !verifyJei()) return false;
            phase = 12; ready.set(false);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var be = (MachinePurexBlockEntity) player.serverLevel().getBlockEntity(pos);
                be.setSelectedRecipeId(null); player.getInventory().setItem(9, previous);
                player.teleportTo(player.serverLevel(), returnPos.x, returnPos.y, returnPos.z, yaw, pitch); player.setNoGravity(gravity); ready.set(true);
            });
        } else if (phase == 12 && ready.get() && client.player.position().distanceTo(returnPos) < 2) {
            phase = 15;
            MainRegistry.LOGGER.info("HBM_PUREX_CLIENT_SMOKE_PASS slots=49 viewport=true energy16=true selector=true search=true recoveryPause=true reselect=true parts=4 fan=true pump=true sound=true cooledHeu235=true paid250kHE=true solvents=true outputs=true screenshots=true jei={}", ModList.get().isLoaded("jei"));
            return true;
        }
        return false;
    }
    private static void verifyResearchWasteModels(Minecraft client) {
        int count = 0;
        for (var kind : com.hbm_m.item.industrial.ResearchFuelPlateItem.Kind.values()) {
            var fresh = (com.hbm_m.item.industrial.ResearchFuelPlateItem) BuiltInRegistries.ITEM.get(
                    ResourceLocation.fromNamespaceAndPath("hbm_m", "plate_fuel_" + kind.name().toLowerCase(java.util.Locale.ROOT)));
            for (var stack : java.util.List.of(fresh.cooledDepleted(), new ItemStack(com.hbm_m.item.industrial.ResearchSpentFuel.getHot(kind)))) {
                var model = client.getItemRenderer().getModel(stack, client.level, client.player, 0);
                var quads = model.getQuads(null, null, net.minecraft.util.RandomSource.create(42));
                if (model == client.getModelManager().getMissingModel() || quads.isEmpty() || quads.stream().anyMatch(quad ->
                        quad.getSprite().contents().name().equals(net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation())))
                    throw new AssertionError("Missing textured research spent-fuel model: " + stack);
                count++;
            }
        }
        MainRegistry.LOGGER.info("HBM_PUREX_RESEARCH_MODELS textured={}", count);
    }

    private static boolean hasOutputs(MachinePurexBlockEntity be) {
        var recipe = be.getCurrentRecipe();
        if (recipe == null) return false;
        int expected = recipe.getItemOutputs().stream().mapToInt(ItemStack::getCount).sum(), found = 0;
        for (int slot = 7; slot < 13; slot++) found += be.getInventory().getStackInSlot(slot).getCount();
        if (found != expected) return false;
        for (var output : recipe.getItemOutputs()) {
            int count = 0;
            for (int slot = 7; slot < 13; slot++) {
                var stack = be.getInventory().getStackInSlot(slot);
                if (ItemStack.isSameItemSameTags(stack, output)) count += stack.getCount();
            }
            if (count != output.getCount()) return false;
        }
        return true;
    }
    private static boolean verifyJei() {
        try {
            return Boolean.TRUE.equals(Class.forName("com.hbm_m.compat.jei.HbmJeiPlugin").getMethod("verifyPurexClientSmoke").invoke(null));
        } catch (ReflectiveOperationException e) { throw new AssertionError("PUREX JEI client validation hook failed", e); }
    }
}
