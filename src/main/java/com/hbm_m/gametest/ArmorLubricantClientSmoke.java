package com.hbm_m.gametest;

import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.mob.CyberCrabEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class ArmorLubricantClientSmoke {
    private static final BlockPos BENCH = new BlockPos(24, 249, -71);
    private static final BlockPos TABLE = BENCH.east(2);
    private static final BlockPos CRAB = BENCH.south(3);
    private static final AtomicBoolean CAPTURED = new AtomicBoolean();
    private static volatile int crabId;
    private static boolean renderedCrab;
    private static int step, ticks;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((RenderLivingEvent.Post<?, ?> event) -> {
            if (step == 8 && event.getEntity() instanceof CyberCrabEntity crab && crab.getId() == crabId) renderedCrab = true;
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || !renderedCrab || step != 8) return;
            var mc = Minecraft.getInstance();
            if (mc.screen != null) return;
            Screenshot.grab(mc.gameDirectory, "hbm-cyber-crab-and-vt40.png", mc.getMainRenderTarget(), m -> CAPTURED.set(true));
            renderedCrab = false;
            step = 9;
        });
    }

    static boolean verify(Minecraft mc) {
        if (step == 10) return true;
        if (++ticks > 460) throw new AssertionError("VT-40 client stalled at step " + step);
        var player = mc.player;
        var server = mc.getSingleplayerServer();
        var uuid = player.getUUID();
        var lubricant = ModItems.WD40.get();
        boolean jei = ModList.get().isLoaded("jei");
        if (step == 0) {
            if (jei && !HbmJeiPlugin.verifyLubricantJei()) return false;
            var lines = new ItemStack(lubricant).getTooltipLines(player, TooltipFlag.NORMAL);
            for (String term : new String[]{"+2 hearts", "80%"})
                if (lines.stream().noneMatch(line -> line.getString().contains(term))) throw new AssertionError("VT-40 missing tooltip " + term);
            mc.setScreen(null);
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                for (int x = -2; x <= 3; x++) for (int z = -2; z <= 5; z++)
                    level.setBlockAndUpdate(BENCH.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                level.setBlockAndUpdate(TABLE, ModBlocks.ARMOR_TABLE.get().defaultBlockState());
                level.setBlockAndUpdate(CRAB, ModBlocks.METEOR_POLISHED.get().defaultBlockState());
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(level, BENCH.getX() + .5, BENCH.getY(), BENCH.getZ() + .5, 0, 12);
                p.setDeltaMovement(Vec3.ZERO);
                p.getInventory().clearContent();
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                p.getInventory().setItem(1, new ItemStack(lubricant));
                p.inventoryMenu.broadcastFullState();
            });
        } else if (step == 1) {
            if (player.distanceToSqr(Vec3.atCenterOf(BENCH)) >= .6 || !mc.level.getBlockState(TABLE).is(ModBlocks.ARMOR_TABLE.get())) return false;
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(TABLE).add(-.5, 0, 0), Direction.WEST, TABLE, false));
        } else if (step >= 2 && step <= 4) {
            if (!(player.containerMenu instanceof ArmorTableMenu menu)) return false;
            if (step == 2) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_SIDE_HELMET).getItem().is(Items.IRON_HELMET)) return false;
                click(mc, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_HELMET);
            } else if (step == 3) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).getItem().is(Items.IRON_HELMET)) return false;
                var oil = menu.slots.stream().filter(s -> s.container == player.getInventory() && s.getItem().is(lubricant)).findFirst();
                if (oil.isEmpty()) return false;
                click(mc, menu, oil.get().index);
            } else {
                if (!menu.getSlot(ArmorModificationHelper.extra).getItem().is(lubricant)) return false;
                click(mc, menu, ArmorTableMenu.SLOT_ARMOR_IN);
            }
        } else if (step == 5) {
            if (!ArmorModificationHelper.pryMod(player.getItemBySlot(EquipmentSlot.HEAD), ArmorModificationHelper.extra).is(lubricant)
                    || player.getAttributeValue(Attributes.MAX_HEALTH) != 24D) return false;
            player.closeContainer();
            mc.setScreen(null);
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var helmet = p.getItemBySlot(EquipmentSlot.HEAD);
                helmet.setDamageValue(5);
                p.getRandom().setSeed(MedicalArmorGameTests.seed(5, 1));
                helmet.hurtAndBreak(2, p, l -> {});
                p.inventoryMenu.broadcastChanges();
                var level = p.serverLevel();
                var crab = ModEntities.CYBER_CRAB.get().create(level);
                crab.setNoAi(true);
                crab.setInvulnerable(true);
                crab.moveTo(CRAB.getX() + .5, CRAB.getY() + 1, CRAB.getZ() + .5, 155, 0);
                if (!level.addFreshEntity(crab)) throw new AssertionError("Crab scene failed to add the real entity");
                crabId = crab.getId();
            });
        } else if (step == 6) {
            if (player.getItemBySlot(EquipmentSlot.HEAD).getDamageValue() != 6) return false;
        } else if (step == 7) {
            if (!(mc.level.getEntity(crabId) instanceof CyberCrabEntity)) return false;
        } else if (step == 8) {
            return false; // wait for actual mob rendering and fresh framebuffer capture
        } else if (step == 9) {
            if (!CAPTURED.get()) return false;
            MainRegistry.LOGGER.info("HBM_VT40_CLIENT_PASS tableClicks=true extraHealthSynced=true wearSynced=true crabRendered=true jei={}", jei);
        }
        return ++step == 10;
    }

    private static void click(Minecraft mc, ArmorTableMenu menu, int slot) {
        mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, mc.player);
    }
}
