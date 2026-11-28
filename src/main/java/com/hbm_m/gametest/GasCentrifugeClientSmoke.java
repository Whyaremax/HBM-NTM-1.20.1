package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineGasCentrifugeBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.GUIMachineGasCentrifuge;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.main.MainRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.architectury.registry.menu.MenuRegistry;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.joml.Vector4f;

/** Opt-in client fixture: actual GUI button packets, Forge tank transfer, baked icon and screenshot. */
public final class GasCentrifugeClientSmoke {
    private static int phase, ticks, after;
    private static BlockPos pos;
    private static Vec3 returnPos;
    private static float yaw, pitch;
    private static boolean oldGravity;
    private static ItemStack previous;
    private static final Map<BlockPos, BlockState> states = new LinkedHashMap<>();
    private static final AtomicBoolean ready = new AtomicBoolean(), saved = new AtomicBoolean();

    private GasCentrifugeClientSmoke() {}

    public static boolean verify(Minecraft client) {
        if (phase == 8) return true;
        if (++ticks > 400) throw new AssertionError("Gas centrifuge client smoke timed out phase=" + phase + " screen=" + client.screen);
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.level == null) return false;
        var uuid = client.player.getUUID();
        if (phase == 0) {
            phase = 1; client.setScreen(null);
            returnPos = client.player.position(); yaw = client.player.getYRot(); pitch = client.player.getXRot();
            pos = client.player.blockPosition().offset(128, 16, 128);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel(); player.closeContainer();
                oldGravity = player.isNoGravity(); player.setNoGravity(true);
                for (int y = -1; y < 3; y++) { var p = pos.above(y); states.put(p, level.getBlockState(p)); level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState()); }
                level.setBlockAndUpdate(pos.below(), Blocks.STONE_BRICKS.defaultBlockState());
                level.setBlockAndUpdate(pos, ModBlocks.GAS_CENTRIFUGE.get().defaultBlockState());
                var be = (MachineGasCentrifugeBlockEntity) level.getBlockEntity(pos);
                var identifier = new ItemStack(ModItems.FLUID_IDENTIFIER.get());
                FluidIdentifierItem.setType(identifier, ModFluids.UF6.getSource(), true); be.getInventory().setStackInSlot(5, identifier);
                be.getTank().conform(ModFluids.UF6.getSource());
                var raw = be.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(AssertionError::new);
                if (raw.fill(new FluidStack(ModFluids.UF6.getSource(), 1200), IFluidHandler.FluidAction.EXECUTE) != 1200
                        || !raw.drain(1200, IFluidHandler.FluidAction.EXECUTE).isEmpty() || !be.setRawFluidRecovery(true))
                    throw new AssertionError("Client fixture cannot fill UF6 through protected Forge input and pause for recovery");
                previous = player.getInventory().getItem(9).copy(); player.getInventory().setItem(9, new ItemStack(ModItems.GAS_CENTRIFUGE.get()));
                player.teleportTo(level, pos.getX() + .5, pos.getY() + 1, pos.getZ() - 2.5, 0, 0);
                ready.set(true);
            });
        } else if (phase == 1 && ready.get() && client.level.getBlockEntity(pos) instanceof MachineGasCentrifugeBlockEntity) {
            phase = 9;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                MenuRegistry.openExtendedMenu(player, (MachineGasCentrifugeBlockEntity) player.serverLevel().getBlockEntity(pos), b -> b.writeBlockPos(pos));
            });
        } else if (phase == 9 && client.screen instanceof GUIMachineGasCentrifuge screen
                && client.player.containerMenu.slots.size() == 43 && screen.getMenu().getBlockEntity().isRawFluidRecovery()
                && screen.getMenu().getBlockEntity().getTank().getFill() == 1200) {
            if (!screen.fitsViewport()) throw new AssertionError("Gas centrifuge recovery GUI clips the viewport");
            MainRegistry.LOGGER.info("HBM_GAS_CENTRIFUGE_ICON_BOUNDS {}", verifyIcon(client));
            phase = 2; after = ticks + 12;
        } else if (phase == 2 && ticks >= after && client.screen instanceof GUIMachineGasCentrifuge) {
            Screenshot.grab(client.gameDirectory, "hbm-gas-centrifuge-gui.png", client.getMainRenderTarget(), m -> saved.set(true));
            phase = 3;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var be = (MachineGasCentrifugeBlockEntity) player.serverLevel().getBlockEntity(pos);
                var raw = be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
                var result = raw.drain(1200, IFluidHandler.FluidAction.EXECUTE);
                if (result.getFluid() != ModFluids.UF6.getSource() || result.getAmount() != 1200 || !be.getTank().isEmpty())
                    throw new AssertionError("Client fixture Forge recovery lost or converted unprocessed UF6");
            });
        } else if (phase == 3 && client.screen instanceof GUIMachineGasCentrifuge screen
                && screen.getMenu().getBlockEntity().getTank().isEmpty() && screen.getMenu().getBlockEntity().isRawFluidRecovery()) {
            if (!screen.mouseClicked(screen.getGuiLeft() + 90, screen.getGuiTop() + 101, 0)) throw new AssertionError("Gas centrifuge Resume button cannot be clicked");
            phase = 4;
        } else if (phase == 4 && client.screen instanceof GUIMachineGasCentrifuge screen
                && !screen.getMenu().getBlockEntity().isRawFluidRecovery()) {
            if (!screen.mouseClicked(screen.getGuiLeft() + 90, screen.getGuiTop() + 101, 0)) throw new AssertionError("Gas centrifuge Recover gas button cannot be clicked");
            phase = 5;
        } else if (phase == 5 && saved.get() && client.screen instanceof GUIMachineGasCentrifuge screen
                && screen.getMenu().getBlockEntity().isRawFluidRecovery()) {
            phase = 6; ready.set(false); client.player.closeContainer(); client.setScreen(null);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel();
                var be = (MachineGasCentrifugeBlockEntity) level.getBlockEntity(pos);
                if (!be.isRawFluidRecovery() || !be.getTank().isEmpty()) throw new AssertionError("Recovery GUI did not receive a real server acknowledgement");
                for (int slot = 0; slot < be.getInventory().getSlots(); slot++) be.getInventory().setStackInSlot(slot, ItemStack.EMPTY);
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                states.forEach(level::setBlockAndUpdate); states.clear();
                player.getInventory().setItem(9, previous);
                player.teleportTo(level, returnPos.x, returnPos.y, returnPos.z, yaw, pitch); player.setNoGravity(oldGravity); ready.set(true);
            });
        } else if (phase == 6 && ready.get() && client.player.position().distanceTo(returnPos) < 2) {
            phase = 8;
            MainRegistry.LOGGER.info("HBM_GAS_CENTRIFUGE_CLIENT_SMOKE_PASS slots=43 viewport=true recoveryToggle=true forgeFill=true forgeRecovery=true inputProtected=true texturedIcon=true iconBounds=true screenshot=true restored=true");
            return true;
        }
        return false;
    }

    private static String verifyIcon(Minecraft client) {
        var stack = new ItemStack(ModItems.GAS_CENTRIFUGE.get());
        var model = client.getItemRenderer().getModel(stack, client.level, client.player, 0);
        if (model == client.getModelManager().getMissingModel()) throw new AssertionError("Gas centrifuge item model is missing");
        PoseStack pose = new PoseStack(); pose.translate(8, 8, 0); pose.scale(16, -16, 16);
        model = model.applyTransform(ItemDisplayContext.GUI, pose, false); pose.translate(-.5, -.5, -.5);
        float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY, maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
        int vertices = 0;
        for (int side = -1; side < 6; side++) for (var quad : model.getQuads(null, side < 0 ? null : Direction.values()[side], RandomSource.create(42), ModelData.EMPTY, null)) {
            if (quad.getSprite().contents().name().equals(MissingTextureAtlasSprite.getLocation())) throw new AssertionError("Gas centrifuge item has untextured geometry");
            var data = quad.getVertices(); int stride = data.length / 4;
            for (int vertex = 0; vertex < 4; vertex++) {
                int offset = vertex * stride;
                var point = new Vector4f(Float.intBitsToFloat(data[offset]), Float.intBitsToFloat(data[offset + 1]), Float.intBitsToFloat(data[offset + 2]), 1).mul(pose.last().pose());
                if (!Float.isFinite(point.x()) || !Float.isFinite(point.y())) throw new AssertionError("Nonfinite gas centrifuge icon geometry");
                minX = Math.min(minX, point.x()); minY = Math.min(minY, point.y()); maxX = Math.max(maxX, point.x()); maxY = Math.max(maxY, point.y()); vertices++;
            }
        }
        if (vertices == 0 || minX < 0 || minY < 0 || maxX > 16 || maxY > 16)
            throw new AssertionError("Gas centrifuge item escapes its slot: " + minX + "," + minY + ".." + maxX + "," + maxY + " vertices=" + vertices);
        return minX + "," + minY + ".." + maxX + "," + maxY + " vertices=" + vertices;
    }
}
