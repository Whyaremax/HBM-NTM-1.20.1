package com.hbm_m.gametest;

import java.util.concurrent.atomic.AtomicInteger;

import com.hbm_m.client.EnvironmentSuitOptics;
import com.hbm_m.client.model.AbstractMultipartBakedModel;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.EnvironmentSuitArmor;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import com.hbm_m.powerarmor.render.AbstractArmorBakedModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** Uses a real equipped player in a flooded tank to verify client optics, movement and exact worn geometry. */
final class EnvironmentSuitClientSmoke {
    private static final AtomicInteger SCREENSHOTS = new AtomicInteger();
    private static int stage, ticks, litBefore, unlitBefore;
    private static String capture;

    private EnvironmentSuitClientSmoke() {}

    static void init() {
        MinecraftForge.EVENT_BUS.addListener(EnvironmentSuitClientSmoke::afterRender);
    }

    static boolean verify(Minecraft client) {
        if (stage == 7) return true;
        if (++ticks > 600) throw new AssertionError("M1TTY client timed out at stage " + stage
                + ", eyewater=" + EnvironmentSuitArmor.underwaterOptics(client.player)
                + ", lit frames=" + EnvironmentSuitOptics.smokeLitUpdates);
        var server = client.getSingleplayerServer();
        var uuid = client.player.getUUID();
        switch (stage) {
            case 0 -> {
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    if (player == null) return;
                    EnvironmentSuitGameTests.equip(player, 60_000);
                    player.inventoryMenu.broadcastChanges();
                });
                client.setScreen(new InventoryScreen(client.player));
                stage = 1;
            }
            case 1 -> {
                if (!EnvironmentSuitArmor.isEnabled(client.player)) return false;
                for (var item : EnvironmentSuitGameTests.pieces()) {
                    if (!AbstractObjArmorLayer.smokeRenderedItems.contains(BuiltInRegistries.ITEM.getKey(item))) return false;
                    var model = client.getItemRenderer().getModel(new ItemStack(item), client.level, client.player, 0);
                    if (!(model instanceof AbstractArmorBakedModel) || model.getQuads(null, null, RandomSource.create(42),
                            ModelData.EMPTY, null).isEmpty()) throw new AssertionError("M1TTY item model did not render: " + item);
                    if (item == EnvironmentSuitGameTests.pieces().get(0)) {
                        var lamps = ((AbstractMultipartBakedModel) model).getPart("Lamps");
                        if (lamps == null || lamps.getQuads(null, null, RandomSource.create(42), ModelData.EMPTY, null).isEmpty())
                            throw new AssertionError("The legacy lamp segment did not bake");
                    }
                }
                capture = "hbm-envsuit-equipped.png";
            }
            case 2 -> {
                client.setScreen(null);
                litBefore = EnvironmentSuitOptics.smokeLitUpdates;
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    if (player == null) return;
                    var world = player.serverLevel();
                    var start = new BlockPos(player.getBlockX() - 3, 140, player.getBlockZ() - 3);
                    for (var cursor : BlockPos.betweenClosed(start, start.offset(6, 5, 6))) {
                        boolean edge = cursor.getX() == start.getX() || cursor.getX() == start.getX() + 6
                                || cursor.getZ() == start.getZ() || cursor.getZ() == start.getZ() + 6
                                || cursor.getY() == start.getY() || cursor.getY() == start.getY() + 5;
                        world.setBlockAndUpdate(cursor, (edge ? Blocks.DEEPSLATE_BRICKS : Blocks.WATER).defaultBlockState());
                    }
                    world.setBlockAndUpdate(start.offset(3, 2, 6), Blocks.BROWN_WOOL.defaultBlockState());
                    world.setBlockAndUpdate(start.offset(2, 2, 6), Blocks.CYAN_WOOL.defaultBlockState());
                    world.setBlockAndUpdate(start.offset(4, 2, 6), Blocks.GREEN_WOOL.defaultBlockState());
                    player.setAirSupply(8);
                    player.teleportTo(world, start.getX() + 3.5, start.getY() + 1.02, start.getZ() + 2, 0, 1);
                });
                stage = 3;
            }
            case 3 -> {
                if (!EnvironmentSuitArmor.underwaterOptics(client.player)
                        || EnvironmentSuitOptics.smokeLitUpdates <= litBefore
                        || client.player.getAirSupply() < 290
                        || !swim(client, 1.75)) return false;
                if (client.player.hasEffect(MobEffects.NIGHT_VISION))
                    throw new AssertionError("Suit inserted a potion effect");
                capture = "hbm-envsuit-powered-dive.png";
            }
            case 4 -> {
                unlitBefore = EnvironmentSuitOptics.smokeUnlitUpdates;
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    if (player == null) return;
                    var stack = player.getItemBySlot(EquipmentSlot.FEET);
                    ((EnvironmentSuitArmor) stack.getItem()).setCharge(stack, 0);
                    player.setAirSupply(100);
                    player.inventoryMenu.broadcastChanges();
                });
                stage = 5;
            }
            case 5 -> {
                if (!client.player.isInWater() || EnvironmentSuitArmor.isEnabled(client.player)
                        || EnvironmentSuitOptics.smokeUnlitUpdates <= unlitBefore
                        || !swim(client, 1.0) || client.player.getAirSupply() >= 100) return false;
                capture = "hbm-envsuit-unpowered-dive.png";
            }
            default -> {
                if (SCREENSHOTS.get() != 3) return false;
                MainRegistry.LOGGER.info("HBM_ENVIRONMENT_CLIENT_PASS fourWornModels=true lampGeometry=true underwaterLightmap=true airAndSwimSynced=true powerLossRestoresVanilla=true");
                stage = 7;
                return true;
            }
        }
        return false;
    }

    private static boolean swim(Minecraft client, double expectedMultiplier) {
        var swim = client.player.getAttribute(ForgeMod.SWIM_SPEED.get());
        return swim != null && Math.abs(swim.getValue() - swim.getBaseValue() * expectedMultiplier) < .0001;
    }

    private static void afterRender(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || capture == null) return;
        var client = Minecraft.getInstance();
        Screenshot.grab(client.gameDirectory, capture, client.getMainRenderTarget(), message -> SCREENSHOTS.incrementAndGet());
        capture = null;
        stage++;
    }
}
