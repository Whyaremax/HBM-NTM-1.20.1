package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineFluidTankBlockEntity;
import com.hbm_m.client.overlay.OverlayInfoToast;
import com.hbm_m.config.ModConfigKeybindHandler;
import com.hbm_m.inventory.menu.BarrelSteelMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.FluidFueledArmor;
import com.hbm_m.powerarmor.PowerArmorClientState;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import com.hbm_m.powerarmor.overlay.HbmThermalHandler;
import com.hbm_m.powerarmor.overlay.OverlayPowerArmor;
import com.hbm_m.powerarmor.overlay.VATSRenderHandler;
import com.hbm_m.powerarmor.render.AbstractArmorBakedModel;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

import java.util.concurrent.atomic.AtomicInteger;

final class DieselSuitClientSmoke {
    private static final AtomicInteger SCREENSHOTS = new AtomicInteger();
    private static int stage, ticks, hudBefore, vatsBefore, thermalBefore, toastBefore, thermalClick;
    private static BlockPos barrel;
    private static String capture;

    private DieselSuitClientSmoke() {}
    static void init() { MinecraftForge.EVENT_BUS.addListener(DieselSuitClientSmoke::afterRender); }

    static boolean verify(Minecraft client) {
        if (stage == 11) return true;
        if (++ticks > 550) throw new AssertionError("Diesel Suit client timed out at " + stage + " with " + client.screen);
        switch (stage) {
            case 0 -> {
                client.player.closeContainer();
                client.setScreen(null);
                var standing = new BlockPos(client.player.getBlockX(), 193, client.player.getBlockZ());
                barrel = standing.east(2).south(2);
                var server = client.getSingleplayerServer();
                var uuid = client.player.getUUID();
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    if (player == null) throw new AssertionError("Missing Diesel Suit fixture wearer");
                    var level = player.serverLevel();
                    for (var pos : BlockPos.betweenClosed(standing.offset(-3, -1, -3), standing.offset(4, -1, 6))) {
                        level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
                    }
                    level.setBlockAndUpdate(barrel, ModBlocks.BARREL_STEEL.get().defaultBlockState());
                    var tank = (MachineFluidTankBlockEntity) level.getBlockEntity(barrel);
                    int moved = tank.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new)
                            .fill(DieselSuitGameTests.cracked(2_759), FluidAction.EXECUTE);
                    if (moved != 2_759) throw new AssertionError("Diesel refueling fixture could not fill the barrel");
                    tank.getItemHandler().setStackInSlot(MachineFluidTankBlockEntity.SLOT_UNLOAD_IN, new ItemStack(ModItems.DIESELSUIT_BOOTS.get()));
                    DieselSuitGameTests.equip(player, 32_000);
                    var cow = EntityType.COW.create(level);
                    if (cow == null) throw new AssertionError("Missing target for Diesel Suit optics");
                    cow.setPos(Vec3.atBottomCenterOf(standing.south(4)));
                    cow.setNoAi(true);
                    level.addFreshEntity(cow);
                    player.teleportTo(level, standing.getX() + .5, standing.getY(), standing.getZ() + .5, 0, 7);
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    player.inventoryMenu.broadcastChanges();
                });
                stage++;
            }
            case 1 -> {
                if (!PowerArmorClientState.canUseThermal(client.player) || !PowerArmorClientState.canUseVats(client.player)
                        || !hasMobility(client)) return false;
                client.setScreen(new InventoryScreen(client.player));
                stage++;
            }
            case 2 -> {
                for (var item : DieselSuitGameTests.pieces()) {
                    if (!AbstractObjArmorLayer.smokeRenderedItems.contains(BuiltInRegistries.ITEM.getKey(item))) return false;
                    var model = client.getItemRenderer().getModel(new ItemStack(item), client.level, client.player, 0);
                    if (!(model instanceof AbstractArmorBakedModel)
                            || model.getQuads(null, null, RandomSource.create(42), ModelData.EMPTY, null).stream()
                                    .noneMatch(quad -> quad.getSprite().contents().name().getPath().startsWith("block/armor/dieselsuit_"))) {
                        throw new AssertionError("Diesel Suit item model missing original geometry or material: " + item);
                    }
                }
                capture = "hbm-dieselsuit-equipped.png";
            }
            case 3 -> {
                client.setScreen(null);
                hudBefore = OverlayPowerArmor.smokeDieselFrames;
                vatsBefore = VATSRenderHandler.smokeVatsFrames;
                KeyMapping.click(ModConfigKeybindHandler.POWER_ARMOR_VATS.getKey());
                stage++;
            }
            case 4 -> {
                if (OverlayPowerArmor.smokeDieselFrames <= hudBefore || VATSRenderHandler.smokeVatsFrames <= vatsBefore
                        || !PowerArmorClientState.isVATSActive()) return false;
                capture = "hbm-dieselsuit-vats.png";
            }
            case 5 -> {
                thermalBefore = HbmThermalHandler.smokeThermalFrames;
                toastBefore = OverlayInfoToast.smokeStackedOpticFrames;
                thermalClick = ticks;
                KeyMapping.click(ModConfigKeybindHandler.POWER_ARMOR_THERMAL.getKey());
                stage++;
            }
            case 6 -> {
                if (!PowerArmorClientState.isThermalActive()) {
                    if (ticks == thermalClick + 5) KeyMapping.click(ModConfigKeybindHandler.POWER_ARMOR_THERMAL.getKey());
                    return false;
                }
                if (HbmThermalHandler.smokeThermalFrames <= thermalBefore || OverlayInfoToast.smokeStackedOpticFrames <= toastBefore) return false;
                capture = "hbm-dieselsuit-thermal.png";
            }
            case 7 -> {
                var server = client.getSingleplayerServer();
                var uuid = client.player.getUUID();
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    if (player == null) throw new AssertionError("Missing Diesel Suit wearer during fuel loss");
                    player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.DIESELSUIT_BOOTS.get()));
                    player.inventoryMenu.broadcastChanges();
                });
                stage++;
            }
            case 8 -> {
                if (hasMobility(client) || PowerArmorClientState.isVATSActive() || PowerArmorClientState.isThermalActive()
                        || PowerArmorClientState.canUseVats(client.player) || PowerArmorClientState.canUseThermal(client.player)) return false;
                var hit = new BlockHitResult(Vec3.atLowerCornerWithOffset(barrel, .5, .6, .01), Direction.NORTH, barrel, false);
                if (!client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
                    throw new AssertionError("Could not open the Diesel Suit's refueling barrel");
                }
                stage++;
            }
            case 9 -> {
                if (!(client.player.containerMenu instanceof BarrelSteelMenu menu)) return false;
                var boots = menu.getSlot(MachineFluidTankBlockEntity.SLOT_UNLOAD_IN).getItem();
                if (!boots.is(ModItems.DIESELSUIT_BOOTS.get()) || FluidFueledArmor.getFuel(boots) != 2_759) return false;
                capture = "hbm-dieselsuit-refill.png";
            }
            default -> {
                if (SCREENSHOTS.get() != 4) return false;
                MainRegistry.LOGGER.info("HBM_DIESELSUIT_CLIENT_PASS sourceModels=true hud=true thermal=true vats=true stackedNotices=true fuelLoss=true syncedBarrel=true");
                stage = 11;
                return true;
            }
        }
        return false;
    }

    private static boolean hasMobility(Minecraft client) {
        var speed = client.player.getEffect(MobEffects.MOVEMENT_SPEED);
        var jump = client.player.getEffect(MobEffects.JUMP);
        return speed != null && speed.getAmplifier() == 2 && jump != null && jump.getAmplifier() == 2;
    }

    private static void afterRender(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || capture == null) return;
        var client = Minecraft.getInstance();
        Screenshot.grab(client.gameDirectory, capture, client.getMainRenderTarget(), message -> SCREENSHOTS.incrementAndGet());
        capture = null;
        stage++;
    }
}
