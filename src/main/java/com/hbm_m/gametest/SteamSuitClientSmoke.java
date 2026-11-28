package com.hbm_m.gametest;

import java.util.concurrent.atomic.AtomicInteger;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineFluidTankBlockEntity;
import com.hbm_m.inventory.menu.BarrelSteelMenu;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ModArmorFSB;
import com.hbm_m.powerarmor.SteamSuitArmor;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import com.hbm_m.powerarmor.overlay.OverlayPowerArmor;
import com.hbm_m.powerarmor.render.AbstractArmorBakedModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

final class SteamSuitClientSmoke {
    private static final AtomicInteger SCREENSHOTS = new AtomicInteger();
    private static int stage, ticks, hudFrames;
    private static BlockPos barrel;
    private static String capture;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener(SteamSuitClientSmoke::afterRender);
    }

    static boolean verify(Minecraft client) {
        if (stage == 8) return true;
        if (++ticks > 550) throw new AssertionError("Steamsuit client timed out at stage " + stage
                + " with screen " + client.screen);
        switch (stage) {
            case 0 -> {
                barrel = new BlockPos(client.player.getBlockX(), 149, client.player.getBlockZ());
                var server = client.getSingleplayerServer();
                var uuid = client.player.getUUID();
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    if (player == null) return;
                    var level = player.serverLevel();
                    for (var pos : BlockPos.betweenClosed(barrel.offset(-3, -1, -4), barrel.offset(3, -1, 3))) {
                        level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
                    }
                    level.setBlockAndUpdate(barrel, ModBlocks.BARREL_STEEL.get().defaultBlockState());
                    var tank = (MachineFluidTankBlockEntity) level.getBlockEntity(barrel);
                    int moved = tank.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new)
                            .fill(SteamSuitGameTests.steam(2_500), FluidAction.EXECUTE);
                    if (moved != 2_500) throw new AssertionError("Steamsuit client fixture could not fill its barrel");
                    var input = new ItemStack(SteamSuitGameTests.pieces().get(0));
                    tank.getItemHandler().setStackInSlot(MachineFluidTankBlockEntity.SLOT_UNLOAD_IN, input);
                    SteamSuitGameTests.equip(player, 23_500);
                    player.setGameMode(GameType.SURVIVAL);
                    player.setAirSupply(player.getMaxAirSupply());
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    player.teleportTo(level, barrel.getX() + .5, barrel.getY(), barrel.getZ() - 2.15, 0, 18);
                    player.inventoryMenu.broadcastChanges();
                });
                stage = 1;
            }
            case 1 -> {
                if (!fueled(client) || client.player.getY() < 148.5 || client.player.isInWater()) return false;
                client.setScreen(new InventoryScreen(client.player));
                stage = 2;
            }
            case 2 -> {
                for (var item : SteamSuitGameTests.pieces()) {
                    if (!AbstractObjArmorLayer.smokeRenderedItems.contains(BuiltInRegistries.ITEM.getKey(item))) return false;
                    var model = client.getItemRenderer().getModel(new ItemStack(item), client.level, client.player, 0);
                    if (!(model instanceof AbstractArmorBakedModel)
                            || model.getQuads(null, null, RandomSource.create(42), ModelData.EMPTY, null).isEmpty()) {
                        throw new AssertionError("Steamsuit's item model is empty: " + item);
                    }
                }
                capture = "hbm-steamsuit-equipped.png";
            }
            case 3 -> {
                client.setScreen(null);
                hudFrames = OverlayPowerArmor.smokeSteamFrames;
                stage = 4;
            }
            case 4 -> {
                if (OverlayPowerArmor.smokeSteamFrames <= hudFrames) return false;
                capture = "hbm-steamsuit-hud.png";
            }
            case 5 -> {
                if (!client.level.getBlockState(barrel).is(ModBlocks.BARREL_STEEL.get())) return false;
                var hit = new BlockHitResult(Vec3.atLowerCornerWithOffset(barrel, .5, .6, .5), Direction.NORTH, barrel, false);
                if (!client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit).consumesAction())
                    throw new AssertionError("Could not right-click the steel barrel");
                stage = 6;
            }
            case 6 -> {
                if (!(client.player.containerMenu instanceof BarrelSteelMenu menu)
                        || !(client.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>)) return false;
                var stack = menu.getSlot(MachineFluidTankBlockEntity.SLOT_UNLOAD_IN).getItem();
                if (SteamSuitArmor.getSteam(stack) != 2_500) return false;
                capture = "hbm-steamsuit-refill.png";
            }
            default -> {
                if (SCREENSHOTS.get() != 3) return false;
                MainRegistry.LOGGER.info("HBM_STEAMSUIT_CLIENT_PASS fourWornModels=true steamHud=true syncedFuel=true realBarrelGui=true");
                stage = 8;
                return true;
            }
        }
        return false;
    }

    private static boolean fueled(Minecraft client) {
        var haste = client.player.getEffect(MobEffects.DIG_SPEED);
        return SteamSuitArmor.wearsFullSuit(client.player) && ModArmorFSB.hasFSBArmor(client.player)
                && haste != null && haste.getAmplifier() == 4;
    }

    private static void afterRender(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || capture == null) return;
        var client = Minecraft.getInstance();
        Screenshot.grab(client.gameDirectory, capture, client.getMainRenderTarget(), message -> SCREENSHOTS.incrementAndGet());
        capture = null;
        stage++;
    }
}
