package com.hbm_m.gametest;

import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.client.overlay.OverlayGeiger;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ArmorTooltipHandler;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class ServoAndMedalClientSmoke {
    private static final BlockPos BENCH = new BlockPos(24, 249, -133);
    private static final BlockPos TABLE = BENCH.east(2);
    private static final int SERVO = ArmorModificationHelper.servos;
    private static final int MEDAL = ArmorModificationHelper.plate_only;
    private static final AtomicBoolean IMAGE = new AtomicBoolean();
    private static volatile double serverAttack, baseAttack;
    private static int phase, ticks;
    private static boolean capture, sawDose;
    private static double baseSpeed;
    private static Vec3 returnPos;
    private static float yaw, pitch;

    private ServoAndMedalClientSmoke() {}

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || !capture) return;
            var mc = Minecraft.getInstance();
            Screenshot.grab(mc.gameDirectory, "hbm-servos-and-medal-table.png", mc.getMainRenderTarget(), result -> IMAGE.set(true));
            capture = false;
        });
    }

    static boolean verify(Minecraft mc) {
        if (phase == 13) return true;
        if (++ticks > 600) throw new AssertionError("Servos and medal stalled at phase " + phase
                + ", dose=" + OverlayGeiger.clientPlayerRadiation + ", server attack=" + serverAttack);
        var player = mc.player;
        var server = mc.getSingleplayerServer();
        var uuid = player.getUUID();
        boolean jei = ModList.get().isLoaded("jei");
        if (phase == 0) {
            if (jei && !HbmJeiPlugin.verifyArmorRecipes(ServoAndMedalGameTests.equipmentRecipes(), "armor")) return false;
            returnPos = player.position();
            yaw = player.getYRot(); pitch = player.getXRot();
            mc.setScreen(null);
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                for (int x = -2; x <= 3; x++) for (int z = -2; z <= 2; z++)
                    level.setBlockAndUpdate(BENCH.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                level.setBlockAndUpdate(TABLE, ModBlocks.ARMOR_TABLE.get().defaultBlockState());
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(level, BENCH.getX() + .5, BENCH.getY(), BENCH.getZ() + .5, 0, 0);
                p.setDeltaMovement(Vec3.ZERO);
                p.removeAllEffects();
                p.getInventory().clearContent();
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                p.getInventory().selected = 0;
                baseAttack = p.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
                p.getInventory().setItem(1, new ItemStack(ModItems.SERVO_SET.get()));
                p.getInventory().setItem(2, new ItemStack(ModItems.SERVO_SET_DESH.get()));
                p.getInventory().setItem(3, new ItemStack(ModItems.MEDAL_LIQUIDATOR.get()));
                HbmLivingProps.setRadiation(p, 0);
                p.inventoryMenu.broadcastFullState();
            });
            phase++;
        } else if (phase == 1 && player.distanceToSqr(Vec3.atCenterOf(BENCH)) < .6
                && player.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE)
                && mc.level.getBlockState(TABLE).is(ModBlocks.ARMOR_TABLE.get())) {
            baseSpeed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(TABLE).add(-.5, 0, 0), Direction.WEST, TABLE, false));
            phase++;
        } else if (phase >= 2 && phase <= 9 && player.containerMenu instanceof ArmorTableMenu menu) {
            var center = menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN);
            switch (phase) {
                case 2 -> {
                    if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST).getItem().is(Items.IRON_CHESTPLATE)) return false;
                    click(mc, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST);
                }
                case 3 -> {
                    if (!center.getItem().is(Items.IRON_CHESTPLATE) || !fit(mc, menu, ModItems.SERVO_SET.get())) return false;
                }
                case 4 -> {
                    if (!menu.getSlot(SERVO).getItem().is(ModItems.SERVO_SET.get()) || !fit(mc, menu, ModItems.MEDAL_LIQUIDATOR.get())) return false;
                }
                case 5 -> {
                    if (!menu.getSlot(MEDAL).getItem().is(ModItems.MEDAL_LIQUIDATOR.get())) return false;
                    capture = true;
                }
                case 6 -> {
                    if (!IMAGE.get()) return false;
                    click(mc, menu, ArmorTableMenu.SLOT_ARMOR_IN);
                }
                case 7 -> {
                    if (!ArmorModificationHelper.pryMod(player.getItemBySlot(EquipmentSlot.CHEST), MEDAL).is(ModItems.MEDAL_LIQUIDATOR.get())) return false;
                    click(mc, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_LEGS);
                }
                case 8 -> {
                    if (!center.getItem().is(Items.IRON_LEGGINGS) || !fit(mc, menu, ModItems.SERVO_SET_DESH.get())) return false;
                }
                case 9 -> {
                    if (!menu.getSlot(SERVO).getItem().is(ModItems.SERVO_SET_DESH.get())) return false;
                    click(mc, menu, ArmorTableMenu.SLOT_ARMOR_IN);
                }
                default -> throw new AssertionError("Unexpected test phase");
            }
            phase++;
        } else if (phase == 10) {
            // Vanilla does not sync the attack damage attribute; read it on the server.
            server.execute(() -> serverAttack = server.getPlayerList().getPlayer(uuid).getAttributeValue(Attributes.ATTACK_DAMAGE));
            var legs = player.getItemBySlot(EquipmentSlot.LEGS);
            if (!ArmorModificationHelper.pryMod(legs, SERVO).is(ModItems.SERVO_SET_DESH.get())
                    || !close(serverAttack, baseAttack * 1.5)
                    || !close(player.getAttributeValue(Attributes.MOVEMENT_SPEED), baseSpeed * 1.5)
                    || !player.hasEffect(MobEffects.DIG_SPEED) || player.getEffect(MobEffects.DIG_SPEED).getAmplifier() != 0
                    || !player.hasEffect(MobEffects.JUMP) || player.getEffect(MobEffects.JUMP).getAmplifier() != 2) return false;
            var chest = player.getItemBySlot(EquipmentSlot.CHEST);
            if (!hasHint(chest, "Haste I") || !hasHint(chest, "10 RAD/s") || hasHint(chest, "Jump Boost")
                    || !hasHint(legs, "Jump Boost III") || hasHint(legs, "Haste")) throw new AssertionError("Installed tooltip shows the wrong slot bonus");
            player.closeContainer();
            mc.setScreen(null);
            server.execute(() -> HbmLivingProps.setRadiation(server.getPlayerList().getPlayer(uuid), 45F));
            phase++;
        } else if (phase == 11) {
            float dose = OverlayGeiger.clientPlayerRadiation;
            if (dose >= 40F) sawDose = true;
            if (!sawDose || dose <= 0F || dose > 35.2F) return false;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                p.getInventory().clearContent();
                p.inventoryMenu.broadcastFullState();
            });
            phase++;
        } else if (phase == 12) {
            server.execute(() -> serverAttack = server.getPlayerList().getPlayer(uuid).getAttributeValue(Attributes.ATTACK_DAMAGE));
            if (!player.getItemBySlot(EquipmentSlot.CHEST).isEmpty() || !player.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
                    || !close(player.getAttributeValue(Attributes.MOVEMENT_SPEED), baseSpeed) || !close(serverAttack, baseAttack)
                    || player.hasEffect(MobEffects.DIG_SPEED) || player.hasEffect(MobEffects.JUMP)) return false;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                HbmLivingProps.setRadiation(p, 0);
                p.teleportTo(p.serverLevel(), returnPos.x, returnPos.y, returnPos.z, yaw, pitch);
                p.setDeltaMovement(Vec3.ZERO);
            });
            phase++;
            MainRegistry.LOGGER.info("HBM_SERVO_MEDAL_CLIENT_PASS tableClicks=true wornBonusesSynced=true hudDoseSynced=true removalClears=true jei={}", jei);
        }
        return phase == 13;
    }

    private static boolean hasHint(ItemStack stack, String token) {
        return ArmorTooltipHandler.getModificationsTooltip(stack, true).stream().flatMap(List::stream)
                .anyMatch(line -> line.getString().contains(token));
    }

    private static boolean close(double actual, double expected) { return Math.abs(actual - expected) < .0001; }

    private static boolean fit(Minecraft mc, ArmorTableMenu menu, Item item) {
        int slot = menu.slots.stream().filter(s -> s.container == mc.player.getInventory() && s.getItem().is(item))
                .mapToInt(s -> s.index).findFirst().orElse(-1);
        if (slot < 0) return false;
        click(mc, menu, slot);
        return true;
    }

    private static void click(Minecraft mc, ArmorTableMenu menu, int slot) {
        mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, mc.player);
    }
}
