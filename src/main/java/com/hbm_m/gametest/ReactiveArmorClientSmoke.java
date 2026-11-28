package com.hbm_m.gametest;

import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.client.overlay.OverlayGeiger;
import com.hbm_m.effect.ModEffects;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ArmorTooltipHandler;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class ReactiveArmorClientSmoke {
    private static final BlockPos BENCH = new BlockPos(24, 249, -121);
    private static final BlockPos TABLE = BENCH.east(2);
    private static final int SPECIAL = ArmorModificationHelper.extra;
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.LEGS, EquipmentSlot.HEAD, EquipmentSlot.FEET};
    private static final int[] MENU_SLOTS = {ArmorTableMenu.SLOT_ARMOR_SIDE_LEGS,
            ArmorTableMenu.SLOT_ARMOR_SIDE_HELMET, ArmorTableMenu.SLOT_ARMOR_SIDE_BOOTS};
    private static final String[] HINT = {"10 RAD", "Resistance V", "harmful status effects"};
    private static final AtomicBoolean IMAGE = new AtomicBoolean();
    private static int phase, ticks;
    private static boolean capture;
    private static Vec3 returnPos;
    private static float yaw, pitch;

    private ReactiveArmorClientSmoke() {}

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || !capture) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, "hbm-reactive-armor-table.png", client.getMainRenderTarget(), message -> IMAGE.set(true));
            capture = false;
        });
    }

    static boolean verify(Minecraft mc) {
        if (phase == 18) return true;
        if (++ticks > 480) throw new AssertionError("Reactive upgrade client stalled at " + phase + ", dose=" + OverlayGeiger.clientPlayerRadiation);
        var player = mc.player;
        var server = mc.getSingleplayerServer();
        var uuid = player.getUUID();
        var upgrades = ReactiveArmorGameTests.items();
        var armor = List.of(Items.IRON_LEGGINGS, Items.IRON_HELMET, Items.IRON_BOOTS);
        if (phase == 0) {
            for (int i = 0; i < upgrades.size(); i++) {
                var stack = new ItemStack(upgrades.get(i));
                var hint = HINT[i];
                var text = stack.getTooltipLines(player, TooltipFlag.NORMAL);
                if (text.stream().noneMatch(line -> line.getString().contains(hint))
                        || text.stream().noneMatch(line -> line.getString().contains("Red Rooms"))
                        || mc.getItemRenderer().getModel(stack, mc.level, player, 0) == mc.getModelManager().getMissingModel()) {
                    throw new AssertionError("Missing original item model or localized effect/source: " + stack);
                }
            }
            returnPos = player.position();
            yaw = player.getYRot(); pitch = player.getXRot();
            mc.setScreen(null);
            server.execute(() -> {
                var wearer = server.getPlayerList().getPlayer(uuid);
                var level = wearer.serverLevel();
                for (int x = -2; x <= 3; x++) for (int z = -2; z <= 2; z++)
                    level.setBlockAndUpdate(BENCH.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                level.setBlockAndUpdate(TABLE, ModBlocks.ARMOR_TABLE.get().defaultBlockState());
                wearer.setGameMode(GameType.SURVIVAL);
                wearer.teleportTo(level, BENCH.getX() + .5, BENCH.getY(), BENCH.getZ() + .5, 0, 0);
                wearer.setDeltaMovement(Vec3.ZERO);
                wearer.removeAllEffects();
                wearer.getInventory().clearContent();
                for (int i = 0; i < armor.size(); i++) {
                    wearer.setItemSlot(SLOTS[i], new ItemStack(armor.get(i)));
                    wearer.getInventory().setItem(i + 1, new ItemStack(upgrades.get(i)));
                }
                wearer.inventoryMenu.broadcastFullState();
            });
        } else if (phase == 1) {
            if (player.distanceToSqr(Vec3.atCenterOf(BENCH)) >= .6 || !mc.level.getBlockState(TABLE).is(ModBlocks.ARMOR_TABLE.get())) return false;
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(TABLE).add(-.5, 0, 0), Direction.WEST, TABLE, false));
        } else if (phase >= 2 && phase <= 13) {
            if (!(player.containerMenu instanceof ArmorTableMenu menu)) return false;
            int index = (phase - 2) / 4;
            var upgrade = upgrades.get(index);
            var center = menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN);
            switch ((phase - 2) % 4) {
                case 0 -> {
                    if (!menu.getSlot(MENU_SLOTS[index]).getItem().is(armor.get(index))) return false;
                    click(mc, menu, MENU_SLOTS[index]);
                }
                case 1 -> {
                    if (!center.getItem().is(armor.get(index))) return false;
                    int slot = menu.slots.stream().filter(s -> s.container == player.getInventory() && s.getItem().is(upgrade))
                            .mapToInt(s -> s.index).findFirst().orElse(-1);
                    if (slot < 0) return false;
                    click(mc, menu, slot);
                }
                case 2 -> {
                    if (!menu.getSlot(SPECIAL).getItem().is(upgrade)) return false;
                    if (index == 2 && !IMAGE.get()) {
                        capture = true;
                        return false;
                    }
                    click(mc, menu, ArmorTableMenu.SLOT_ARMOR_IN);
                }
                case 3 -> {
                    var worn = player.getItemBySlot(SLOTS[index]);
                    if (!ArmorModificationHelper.pryMod(worn, SPECIAL).is(upgrade)) return false;
                    if (ArmorTooltipHandler.getModificationsTooltip(worn, true).stream().flatMap(List::stream)
                            .noneMatch(line -> line.getString().contains(HINT[index]))) throw new AssertionError("Missing fitted effect: " + upgrade);
                }
                default -> throw new AssertionError();
            }
        } else if (phase == 14) {
            player.closeContainer();
            mc.setScreen(null);
            server.execute(() -> {
                var wearer = server.getPlayerList().getPlayer(uuid);
                HbmLivingProps.setRadiation(wearer, 32F);
                wearer.addEffect(new MobEffectInstance(ModEffects.BERYLLIOSIS.get(), 199));
                wearer.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 199));
                wearer.addEffect(new MobEffectInstance(MobEffects.WITHER, 199));
                wearer.addEffect(new MobEffectInstance(MobEffects.POISON, 199));
            });
        } else if (phase == 15) {
            if (OverlayGeiger.clientPlayerRadiation < 30F || !player.hasEffect(ModEffects.BERYLLIOSIS.get())
                    || !player.hasEffect(MobEffects.DIG_SPEED) || player.hasEffect(MobEffects.WITHER)
                    || player.hasEffect(MobEffects.POISON)) return false;
            server.execute(() -> {
                var wearer = server.getPlayerList().getPlayer(uuid);
                wearer.invulnerableTime = 0;
                wearer.hurt(wearer.damageSources().generic(), 1F);
            });
        } else if (phase == 16) {
            if (OverlayGeiger.clientPlayerRadiation < 19F || OverlayGeiger.clientPlayerRadiation > 22.2F) return false;
            server.execute(() -> {
                var wearer = server.getPlayerList().getPlayer(uuid);
                wearer.getInventory().clearContent();
                wearer.removeAllEffects();
                HbmLivingProps.setRadiation(wearer, 0F);
                wearer.teleportTo(wearer.serverLevel(), returnPos.x, returnPos.y, returnPos.z, yaw, pitch);
            });
        } else if (phase == 17) {
            if (OverlayGeiger.clientPlayerRadiation != 0F) return false;
            MainRegistry.LOGGER.info("HBM_REACTIVE_ARMOR_CLIENT_PASS fittedThree=true quartzDoseSynced=true cleansedEffectsSynced=true sourceAndEffects=true jei={}",
                    ModList.get().isLoaded("jei"));
        }
        return ++phase == 18;
    }

    private static void click(Minecraft mc, ArmorTableMenu menu, int slot) {
        mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, mc.player);
    }
}
