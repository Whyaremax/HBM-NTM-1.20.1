package com.hbm_m.gametest;

import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.compat.jei.HbmJeiPlugin;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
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

final class MedicalArmorClientSmoke {
    private static final BlockPos BENCH = new BlockPos(24, 249, -127);
    private static final BlockPos TABLE = BENCH.east(2);
    private static final int EXTRA = ArmorModificationHelper.extra;
    private static final AtomicBoolean IMAGE = new AtomicBoolean();
    private static int phase, ticks;
    private static boolean capture;
    private static Vec3 returnPos;
    private static float yaw, pitch;

    private MedicalArmorClientSmoke() {}

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || !capture) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, "hbm-medical-armor-table.png", client.getMainRenderTarget(), result -> IMAGE.set(true));
            capture = false;
        });
    }

    static boolean verify(Minecraft mc) {
        if (phase == 11) return true;
        if (++ticks > 450) throw new AssertionError("Medical armor client stalled at phase " + phase);
        var player = mc.player;
        var server = mc.getSingleplayerServer();
        var uuid = player.getUUID();
        var serum = ModItems.SERUM.get();
        var bandaid = ModItems.BANDAID.get();
        boolean jei = ModList.get().isLoaded("jei");
        if (phase == 0) {
            if (jei && !HbmJeiPlugin.verifyMedicalArmorJei()) return false;
            verifyTooltip(mc, bandaid, "3% chance", "Red Rooms");
            verifyTooltip(mc, serum, "Strength V", "mineshafts");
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
                wearer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                wearer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                wearer.getInventory().setItem(1, new ItemStack(serum));
                wearer.getInventory().setItem(2, new ItemStack(bandaid));
                wearer.inventoryMenu.broadcastFullState();
            });
        } else if (phase == 1) {
            if (player.distanceToSqr(Vec3.atCenterOf(BENCH)) >= .6 || !mc.level.getBlockState(TABLE).is(ModBlocks.ARMOR_TABLE.get())) return false;
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(TABLE).add(-.5, 0, 0), Direction.WEST, TABLE, false));
        } else if (phase >= 2 && phase <= 8) {
            if (!(player.containerMenu instanceof ArmorTableMenu menu)) return false;
            var center = menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN);
            switch (phase) {
                case 2 -> {
                    if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST).getItem().is(Items.IRON_CHESTPLATE)) return false;
                    click(mc, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST);
                }
                case 3 -> {
                    if (!center.getItem().is(Items.IRON_CHESTPLATE) || !fit(mc, menu, serum)) return false;
                }
                case 4 -> {
                    if (!menu.getSlot(EXTRA).getItem().is(serum)) return false;
                    capture = true;
                }
                case 5 -> {
                    if (!IMAGE.get()) return false;
                    click(mc, menu, ArmorTableMenu.SLOT_ARMOR_IN);
                }
                case 6 -> {
                    if (!ArmorModificationHelper.pryMod(player.getItemBySlot(EquipmentSlot.CHEST), EXTRA).is(serum)) return false;
                    click(mc, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_HELMET);
                }
                case 7 -> {
                    if (!center.getItem().is(Items.IRON_HELMET) || !fit(mc, menu, bandaid)) return false;
                }
                case 8 -> {
                    if (!menu.getSlot(EXTRA).getItem().is(bandaid)) return false;
                    click(mc, menu, ArmorTableMenu.SLOT_ARMOR_IN);
                    server.execute(() -> server.getPlayerList().getPlayer(uuid).addEffect(new MobEffectInstance(MobEffects.POISON, 199)));
                }
                default -> throw new AssertionError("Unexpected medical armor phase");
            }
        } else if (phase == 9) {
            var chest = player.getItemBySlot(EquipmentSlot.CHEST);
            var head = player.getItemBySlot(EquipmentSlot.HEAD);
            var effect = player.getEffect(MobEffects.DAMAGE_BOOST);
            if (!ArmorModificationHelper.pryMod(head, EXTRA).is(bandaid) || effect == null
                    || effect.getAmplifier() != 4 || player.hasEffect(MobEffects.POISON)) return false;
            requireFittedHint(chest, "Strength V");
            requireFittedHint(head, "3% chance");
            player.closeContainer();
            mc.setScreen(null);
            server.execute(() -> {
                var wearer = server.getPlayerList().getPlayer(uuid);
                wearer.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                wearer.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                wearer.removeAllEffects();
                wearer.addEffect(new MobEffectInstance(MobEffects.POISON, 199));
            });
        } else if (phase == 10) {
            if (!player.getItemBySlot(EquipmentSlot.CHEST).isEmpty() || !player.hasEffect(MobEffects.POISON)
                    || player.hasEffect(MobEffects.DAMAGE_BOOST)) return false;
            server.execute(() -> {
                var wearer = server.getPlayerList().getPlayer(uuid);
                wearer.removeAllEffects();
                wearer.teleportTo(wearer.serverLevel(), returnPos.x, returnPos.y, returnPos.z, yaw, pitch);
                wearer.setDeltaMovement(Vec3.ZERO);
            });
            MainRegistry.LOGGER.info("HBM_MEDICAL_ARMOR_CLIENT_PASS tableClicks=true poisonAndStrengthSynced=true removedStops=true tooltipModels=true jei={}", jei);
        }
        return ++phase == 11;
    }

    private static void verifyTooltip(Minecraft mc, Item item, String effect, String source) {
        var stack = new ItemStack(item);
        var hints = stack.getTooltipLines(mc.player, TooltipFlag.NORMAL);
        if (hints.stream().noneMatch(line -> line.getString().contains(effect))
                || hints.stream().noneMatch(line -> line.getString().contains(source))
                || mc.getItemRenderer().getModel(stack, mc.level, mc.player, 0) == mc.getModelManager().getMissingModel())
            throw new AssertionError("Missing medical armor icon or tooltip: " + item);
    }

    private static void requireFittedHint(ItemStack stack, String text) {
        if (ArmorTooltipHandler.getModificationsTooltip(stack, true).stream().flatMap(List::stream)
                .noneMatch(line -> line.getString().contains(text))) throw new AssertionError("Missing installed medical hint: " + text);
    }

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
