package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineStorageDrumBlockEntity;
import com.hbm_m.client.model.StorageDrumModelChecks;
import com.hbm_m.client.render.implementations.StorageDrumRenderer;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.GUIStorageDrum;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.TypedNuclearWaste;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.StorageDrumDecay;
import dev.architectury.registry.menu.MenuRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;

/** Finishes a valid pre-aged save fixture in real ticks; does not pretend to wait the full15minutes. */
public final class StorageDrumClientSmoke {
    private static int phase, ticks, after;
    private static BlockPos pos;
    private static Vec3 returnPos;
    private static float yaw, pitch;
    private static boolean gravity;
    private static final ItemStack[] previous = new ItemStack[36];
    private static final AtomicInteger initialLongCount = new AtomicInteger(), initialProgress = new AtomicInteger();
    private static final AtomicBoolean ready = new AtomicBoolean(), worldSaved = new AtomicBoolean(), guiSaved = new AtomicBoolean();
    private StorageDrumClientSmoke() {}
    private static ItemStack source(boolean depleted, boolean longLived) {
        return TypedNuclearWaste.stack(longLived ? TypedNuclearWaste.Family.LONG : TypedNuclearWaste.Family.SHORT,
                TypedNuclearWaste.Isotope.NP237, depleted, false, 1);
    }
    public static boolean verify(Minecraft client) {
        if (phase == 10) return true;
        if (++ticks > 600) throw new AssertionError("Storage-drum client smoke timed out phase=" + phase + " screen=" + client.screen);
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.level == null) return false;
        var uuid = client.player.getUUID();
        if (phase == 0) {
            phase = 1; after = ticks + 30; client.setScreen(null); StorageDrumRenderer.smokeRendered = false;
            returnPos = client.player.position(); yaw = client.player.getYRot(); pitch = client.player.getXRot(); pos = client.player.blockPosition().offset(80, 10, -112);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel(); player.closeContainer();
                gravity = player.isNoGravity(); player.setNoGravity(true);
                for (int i = 0; i < 36; i++) previous[i] = player.getInventory().getItem(i).copy();
                player.getInventory().setItem(9, new ItemStack(ModBlocks.MACHINE_STORAGE_DRUM.get()));
                player.getInventory().setItem(35, ItemStack.EMPTY); initialLongCount.set(countPlayer(player, source(false, true)));
                // Include the camera and sight line, not only the block's
                // footprint: a forest canopy otherwise hides the actual
                // rendered drum behind leaves while the BER flag still passes.
                for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) for (int y = -1; y <= 4; y++)
                    level.setBlockAndUpdate(pos.offset(x, y, z), (y == -1 ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState());
                level.setBlockAndUpdate(pos, ModBlocks.MACHINE_STORAGE_DRUM.get().defaultBlockState());
                var drum = (MachineStorageDrumBlockEntity) level.getBlockEntity(pos);
                var shortRule = StorageDrumDecay.find(source(false, false)); var longRule = StorageDrumDecay.find(source(false, true));
                if (shortRule == null || longRule == null || shortRule.durationTicks() <= 100 || longRule.durationTicks() <= 1000)
                    throw new AssertionError("Default-profile drum visual fixture requires its real configured aging rules");
                drum.getInventory().setStackInSlot(0, shortRule.input()); drum.getInventory().setStackInSlot(1, longRule.input());
                var saved = drum.saveWithoutMetadata(); int[] progress = new int[24]; progress[0] = shortRule.durationTicks() - 100;
                progress[1] = Math.min(70_000, longRule.durationTicks() - 1000); initialProgress.set(progress[1]); saved.putIntArray("decayProgress", progress); drum.load(saved);
                if (drum.getProgress(0) != progress[0] || drum.getProgress(1) != progress[1] || drum.getCapability(ForgeCapabilities.ENERGY).isPresent())
                    throw new AssertionError("Drum did not restore its valid pre-aged source state or advertised invented power");
                var construction = level.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm_m", "machine_storage_drum")).orElseThrow();
                if (!(construction instanceof net.minecraft.world.item.crafting.ShapedRecipe shaped) || shaped.getWidth() != 3 || shaped.getHeight() != 3
                        || !construction.getResultItem(level.registryAccess()).is(ModBlocks.MACHINE_STORAGE_DRUM.get().asItem())
                        || !construction.getIngredients().get(4).test(new ItemStack(ModItems.TANK_STEEL.get()))) throw new AssertionError("Original lead-plate/steel-tank drum construction recipe is missing");
                player.teleportTo(level, pos.getX() + 2.5, pos.getY(), pos.getZ() - 3.5, 26, 8); ready.set(true);
            });
        } else if (phase == 1 && ready.get() && ticks >= after && StorageDrumRenderer.smokeRendered
                && client.level.getBlockEntity(pos) instanceof MachineStorageDrumBlockEntity) {
            MainRegistry.LOGGER.info("HBM_STORAGE_DRUM_MODEL {}", StorageDrumModelChecks.verify(client));
            Screenshot.grab(client.gameDirectory, "hbm-storage-drum-world.png", client.getMainRenderTarget(), message -> worldSaved.set(true)); phase = 2;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                MenuRegistry.openExtendedMenu(player, (MachineStorageDrumBlockEntity) player.serverLevel().getBlockEntity(pos), buffer -> buffer.writeBlockPos(pos));
            });
        } else if (phase == 2 && client.screen instanceof GUIStorageDrum screen && client.player.containerMenu.slots.size() == 60
                && screen.getMenu().getProgress(1) >= initialProgress.get()) {
            if (!screen.fitsViewport()) throw new AssertionError("Original234px/60-slot storage drum panel clips minimum viewport");
            if (initialProgress.get() > 65535 && screen.getMenu().getProgress(1) <= 65535) throw new AssertionError("Drum progress lost its high16-bit word"); phase = 3;
        } else if (phase == 3 && client.screen instanceof GUIStorageDrum screen && screen.getMenu().getSlot(0).getItem().is(source(true, false).getItem())
                && screen.getMenu().getBlockEntity().getOutputTanks()[0].getFill() == 150 && screen.getMenu().getBlockEntity().getOutputTanks()[1].getFill() == 500) {
            phase = 4; after = ticks + 12; ready.set(false);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var drum = (MachineStorageDrumBlockEntity) player.serverLevel().getBlockEntity(pos);
                var items = drum.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
                if (!items.extractItem(1, 1, false).isEmpty() || items.getSlotLimit(1) != 1) throw new AssertionError("Automation removed active aging material or lost single-item slot limits"); ready.set(true);
            });
        } else if (phase == 4 && ready.get() && ticks >= after && worldSaved.get() && client.screen instanceof GUIStorageDrum screen) {
            Screenshot.grab(client.gameDirectory, "hbm-storage-drum-gui.png", client.getMainRenderTarget(), message -> guiSaved.set(true));
            if (client.gameMode == null) throw new AssertionError("Missing actual client inventory interaction");
            client.gameMode.handleInventoryMouseClick(screen.getMenu().containerId, 1, 0, ClickType.QUICK_MOVE, client.player); phase = 5;
        } else if (phase == 5 && guiSaved.get() && client.screen instanceof GUIStorageDrum screen && screen.getMenu().getSlot(1).getItem().isEmpty()
                && countPlayer(client.player, source(false, true)) == initialLongCount.get() + 1) {
            phase = 6; ready.set(false);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var drum = (MachineStorageDrumBlockEntity) player.serverLevel().getBlockEntity(pos);
                if (drum.getProgress(1) != 0) throw new AssertionError("Manual GUI recovery retained stale aging progress");
                var items = drum.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new); var completed = items.extractItem(0, 1, false);
                if (!ItemStack.isSameItemSameTags(completed, source(true, false)) || completed.getCount() != 1) throw new AssertionError("Drum automation did not return exactly the completed same-isotope item");
                var fluids = drum.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new); var before = drum.saveWithoutMetadata();
                if (fluids.drain(new FluidStack(ModFluids.WASTEFLUID.getSource(), 150), IFluidHandler.FluidAction.SIMULATE).getAmount() != 150 || !before.equals(drum.saveWithoutMetadata()))
                    throw new AssertionError("Drum fluid simulation changes persistent state");
                var liquid = fluids.drain(new FluidStack(ModFluids.WASTEFLUID.getSource(), 150), IFluidHandler.FluidAction.EXECUTE);
                var gas = fluids.drain(new FluidStack(ModFluids.WASTEGAS.getSource(), 500), IFluidHandler.FluidAction.EXECUTE);
                if (liquid.getAmount() != 150 || gas.getAmount() != 500 || !drum.getOutputTanks()[0].isEmpty() || !drum.getOutputTanks()[1].isEmpty())
                    throw new AssertionError("Actual drum coproduct recovery lost/duplicated fluid");
                var saved = drum.saveWithoutMetadata(); drum.load(saved);
                if (drum.getProgress(0) != 0 || drum.getProgress(1) != 0) throw new AssertionError("Emptied drum reload replayed completed aging");
                for (int slot = 0; slot < drum.getInventory().getSlots(); slot++) if (!drum.getInventory().getStackInSlot(slot).isEmpty()) throw new AssertionError("Emptied drum reload restored consumed items"); ready.set(true);
            });
        } else if (phase == 6 && ready.get()) {
            client.player.closeContainer(); client.setScreen(null); phase = 7;
        } else if (phase == 7) {
            if (ModList.get().isLoaded("jei") && !verifyJei()) return false;
            phase = 8; ready.set(false);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); for (int i = 0; i < 36; i++) player.getInventory().setItem(i, previous[i]);
                player.teleportTo(player.serverLevel(), returnPos.x, returnPos.y, returnPos.z, yaw, pitch); player.setNoGravity(gravity); ready.set(true);
            });
        } else if (phase == 8 && ready.get() && client.player.position().distanceTo(returnPos) < 2) {
            phase = 10;
            MainRegistry.LOGGER.info("HBM_STORAGE_DRUM_CLIENT_SMOKE_PASS slots=60 viewport=true progress32=true originalModel=true itemBounds=true restoredAgingFinalTicks=true sameIsotope=true manualRecovery=true automationCompletedOnly=true fluid150gas500=true simulationReadOnly=true saveReload=true construction=true noPower=true screenshots=true restored=true"); return true;
        }
        return false;
    }
    private static int countPlayer(net.minecraft.world.entity.player.Player player, ItemStack target) {
        int count = 0; for (int slot = 0; slot < 36; slot++) { var stack = player.getInventory().getItem(slot); if (ItemStack.isSameItemSameTags(stack, target)) count += stack.getCount(); } return count;
    }
    private static boolean verifyJei() {
        try { return Boolean.TRUE.equals(Class.forName("com.hbm_m.compat.jei.HbmJeiPlugin").getMethod("verifyStorageDrumClientSmoke").invoke(null)); }
        catch (ReflectiveOperationException error) { throw new AssertionError("Storage drum JEI client hook failed", error); }
    }
}
