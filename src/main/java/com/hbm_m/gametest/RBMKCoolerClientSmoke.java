package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKCoolerBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.GUIRBMKCooler;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Actual upper-column interaction, natural coolant processing, real menu packets and output recovery. */
public final class RBMKCoolerClientSmoke {
    private static int phase, ticks, after;
    private static final AtomicInteger screenshots = new AtomicInteger();
    private static BlockPos pos;
    private static Vec3 returnPos;
    private static float returnYaw, returnPitch;
    private static int selected;
    private static ItemStack savedSlot;
    private static boolean invulnerable;
    private static final AtomicBoolean ready = new AtomicBoolean();
    private static final AtomicReference<Throwable> failure = new AtomicReference<>();
    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
    private static RBMKCoolerBlockEntity cooler(Minecraft client) {
        return (RBMKCoolerBlockEntity) client.getSingleplayerServer().overworld().getBlockEntity(pos);
    }
    private static void server(Minecraft client, Runnable action) {
        client.getSingleplayerServer().execute(() -> { try { action.run(); } catch (Throwable error) { failure.set(error); } });
    }
    private static void capture(Minecraft client, String name) {
        Screenshot.grab(client.gameDirectory, name, client.getMainRenderTarget(), message -> screenshots.incrementAndGet());
    }
    public static boolean verify(Minecraft client) {
        if (phase == 9) return true;
        if (client.player == null || client.level == null || client.getSingleplayerServer() == null) return false;
        var uuid = client.player.getUUID();
        if (++ticks > 500 && failure.get() == null) failure.set(new AssertionError("RBMK Cooler client timed out at phase " + phase));
        if (failure.get() != null && phase < 8) { phase = 7; }
        if (phase == 0) {
            phase = 1; client.setScreen(null);
            for (var item : java.util.List.of(ModBlocks.RBMK_COOLER.get().asItem(), ModBlocks.STEEL_GRATE.get().asItem(), ModItems.STEEL_BEAM.get())) {
                var stack = new ItemStack(item);
                require(client.getItemRenderer().getModel(stack, client.level, client.player, 0)
                        != client.getModelManager().getMissingModel(), "Missing cooler/construction inventory model: " + item);
            }
            require(net.minecraft.client.resources.language.I18n.exists("gui.hbm_m.rbmk_cooler.amount")
                    && net.minecraft.client.resources.language.I18n.exists("block.hbm_m.steel_grate"), "Cooler construction or GUI translation is missing");
            MainRegistry.LOGGER.info("HBM_RBMK_COOLER_ASSET_PASS actualThreeBakedInventoryModels=true translatedGaugeAndConstruction=true");
            returnPos = client.player.position(); returnYaw = client.player.getYRot(); returnPitch = client.player.getXRot();
            pos = client.player.blockPosition().offset(24, 8, -24);
            server(client, () -> {
                var player = client.getSingleplayerServer().getPlayerList().getPlayer(uuid);
                var level = player.serverLevel(); player.closeContainer();
                selected = player.getInventory().selected; savedSlot = player.getInventory().getItem(8).copy();
                invulnerable = player.isInvulnerable(); player.setInvulnerable(true);
                player.getInventory().selected = 8; player.getInventory().setItem(8, ItemStack.EMPTY);
                for (int x = -2; x <= 2; x++) for (int z = -2; z <= 3; z++) for (int y = -1; y <= 4; y++)
                    level.setBlock(pos.offset(x, y, z), (y == -1 ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState(), 3);
                var block = (RBMKColumnBlock) ModBlocks.RBMK_COOLER.get();
                level.setBlock(pos, block.defaultBlockState(), 3);
                block.setPlacedBy(level, pos, block.defaultBlockState(), player, new ItemStack(block));
                var be = cooler(client);
                require(be.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.DOWN).orElseThrow(AssertionError::new)
                        .fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(), 4000), IFluidHandler.FluidAction.EXECUTE) == 4000,
                        "Client fixture rejected finite real coolant");
                player.teleportTo(level, pos.getX() + .5, pos.getY(), pos.getZ() + 2.5, 180, 0);
                player.getInventory().setChanged(); player.inventoryMenu.broadcastChanges(); ready.set(true);
            });
        } else if (phase == 1 && ready.get() && client.level.getBlockEntity(pos) instanceof RBMKCoolerBlockEntity
                && client.player.position().distanceTo(new Vec3(pos.getX() + .5, pos.getY(), pos.getZ() + 2.5)) < .5) {
            client.player.getInventory().selected = 8;
            if (!client.player.getMainHandItem().isEmpty()) return false;
            var upper = pos.above();
            require(client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(upper).add(0, 0, .5), Direction.SOUTH, upper, false)).consumesAction(),
                    "Actual upper-column right click did not open cooler");
            phase = 2; after = ticks + 6;
        } else if (phase == 2 && ticks >= after && client.screen instanceof GUIRBMKCooler screen) {
            require(screen.fitsViewport() && client.player.containerMenu.slots.size() == 36, "Cooler screen clipped or invented machine slots");
            if (screen.getMenu().getColdAmount() == 0 && screen.getMenu().getWarmAmount() == 0) return false;
            require(screen.getMenu().getColdAmount() + screen.getMenu().getWarmAmount() == 4000,
                    "Actual synchronized menu lost finite coolant mass");
            require(screen.getMenu().getWarmAmount() > 0 && screen.getMenu().getHeat() >= 20, "Cooler did not process/synchronize naturally");
            capture(client, "hbm-rbmk-cooler-gui.png"); phase = 3;
        } else if (phase == 3 && client.screen instanceof GUIRBMKCooler screen && screen.getMenu().getWarmAmount() == 4000) {
            phase = 4; ready.set(false);
            server(client, () -> {
                var be = cooler(client);
                require(be.coldTank.isEmpty() && be.hotTank.getFill() == 4000, "Actual source50mB cooling mass mismatch");
                require(be.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.DOWN).orElseThrow(AssertionError::new)
                        .fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(), 100), IFluidHandler.FluidAction.EXECUTE) == 100,
                        "Cannot queue coolant behind blocked output");
                ready.set(true);
            });
        } else if (phase == 4 && ready.get() && client.screen instanceof GUIRBMKCooler screen
                && screen.getMenu().getColdAmount() == 100 && screen.getMenu().getWarmAmount() == 4000) {
            after = ticks + 12; phase = 5;
        } else if (phase == 5 && ticks >= after && client.screen instanceof GUIRBMKCooler screen) {
            require(screen.getMenu().getColdAmount() == 100 && screen.getMenu().getWarmAmount() == 4000,
                    "Full-output cooler spent queued coolant");
            capture(client, "hbm-rbmk-cooler-blocked.png"); phase = 6; ready.set(false);
            server(client, () -> {
                var be = cooler(client);
                var fluid = be.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(AssertionError::new);
                var output = fluid.drain(4000, IFluidHandler.FluidAction.EXECUTE);
                var item = new ItemStack(ModItems.FLUID_BARREL.get());
                var container = item.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
                require(output.getFluid() == ModFluids.PERFLUOROMETHYL.getSource() && output.getAmount() == 4000
                        && container.fill(output, IFluidHandler.FluidAction.EXECUTE) == 4000, "Paid warm coolant cannot be recovered in actual barrel");
                var player = client.getSingleplayerServer().getPlayerList().getPlayer(uuid);
                player.getInventory().setItem(8, container.getContainer()); player.inventoryMenu.broadcastChanges(); ready.set(true);
            });
        } else if (phase == 6 && ready.get() && client.screen instanceof GUIRBMKCooler screen
                && screen.getMenu().getColdAmount() == 0 && screen.getMenu().getWarmAmount() == 100 && screenshots.get() == 2) {
            var container = client.player.getInventory().getItem(8).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
            if (container == null || container.getFluidInTank(0).getAmount() != 4000) return false;
            MainRegistry.LOGGER.info("HBM_RBMK_COOLER_CLIENT_INVOICE_PASS finite4100Cold=true actualWorldTicks=true warm4000BarrelPlus100Tank=true fullOutputHeld=true realUpperPartClick=true synchronizedSixDataWords=true viewport=true");
            phase = 7;
        }
        if (phase == 7) {
            phase = 8; ready.set(false); client.player.closeContainer(); client.setScreen(null);
            server(client, () -> {
                var player = client.getSingleplayerServer().getPlayerList().getPlayer(uuid);
                if (savedSlot != null) { player.getInventory().setItem(8, savedSlot); player.getInventory().selected = selected; player.setInvulnerable(invulnerable); }
                player.teleportTo(player.serverLevel(), returnPos.x, returnPos.y, returnPos.z, returnYaw, returnPitch);
                player.inventoryMenu.broadcastChanges(); ready.set(true);
            });
        } else if (phase == 8 && ready.get() && client.player.position().distanceTo(returnPos) < 1) {
            client.player.getInventory().selected = selected;
            if (failure.get() != null) throw new AssertionError("RBMK Cooler client failed; player restored", failure.get());
            phase = 9; MainRegistry.LOGGER.info("HBM_RBMK_COOLER_CLIENT_PASS actualMenu=true realCoolant=true backpressure=true outputRecovery=true playerRestored=true");
            return true;
        }
        return false;
    }
}
