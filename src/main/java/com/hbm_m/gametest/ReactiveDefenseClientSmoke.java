package com.hbm_m.gametest;

import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineFluidTankBlockEntity;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.menu.MachineFluidTankMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.main.MainRegistry;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

final class ReactiveDefenseClientSmoke {
    private static final BlockPos BENCH = new BlockPos(24, 249, -113);
    private static final BlockPos TANK = BENCH.east(2);
    private static final BlockPos TABLE = BENCH.west(2);
    private static final int SPECIAL = ArmorModificationHelper.extra;
    private static final AtomicBoolean IMAGE = new AtomicBoolean();
    private static volatile int attackerId;
    private static volatile boolean attackerAffected;
    private static EntityDataAccessor<Integer> effectColor;
    private static int phase, ticks;
    private static boolean capture;
    private static Vec3 returnPos;
    private static float yaw, pitch;

    private ReactiveDefenseClientSmoke() {}

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || !capture) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, "hbm-mercury-bottle-tank.png", client.getMainRenderTarget(), message -> IMAGE.set(true));
            capture = false;
        });
    }

    static boolean verify(Minecraft mc) {
        if (phase == 13) return true;
        if (++ticks > 490) throw new AssertionError("Defensive upgrades client stalled at phase " + phase);
        var player = mc.player;
        var server = mc.getSingleplayerServer();
        var uuid = player.getUUID();
        var variant = ModItems.BATHWATER_MK2.get();
        var bottle = ModItems.BOTTLE_MERCURY.get();
        boolean jei = ModList.get().isLoaded("jei");
        if (phase == 0) {
            if (jei && !HbmJeiPlugin.verifyReactiveDefenseJei()) return false;
            var expected = List.of("10% chance", "Poison III", "Wither V");
            var upgrades = List.of(ModItems.INK.get(), ModItems.BATHWATER.get(), variant);
            for (int i = 0; i < upgrades.size(); i++) {
                var target = expected.get(i);
                if (new ItemStack(upgrades.get(i)).getTooltipLines(player, TooltipFlag.NORMAL).stream()
                        .noneMatch(line -> line.getString().contains(target))) throw new AssertionError("Missing localized " + target);
            }
            returnPos = player.position();
            yaw = player.getYRot(); pitch = player.getXRot();
            effectColor = effectColorAccessor();
            mc.setScreen(null);
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                for (int x = -3; x <= 3; x++) for (int z = -2; z <= 2; z++)
                    level.setBlockAndUpdate(BENCH.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                level.setBlockAndUpdate(TANK, ModBlocks.FLUID_TANK.get().defaultBlockState());
                level.setBlockAndUpdate(TABLE, ModBlocks.ARMOR_TABLE.get().defaultBlockState());
                var tank = (MachineFluidTankBlockEntity) level.getBlockEntity(TANK);
                var id = new ItemStack(ModItems.FLUID_IDENTIFIER.get());
                var mercury = ModFluids.MERCURY.getSource();
                FluidIdentifierItem.setType(id, mercury, true);
                tank.setFilterFromIdentifier(id);
                var handler = tank.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
                if (handler.fill(new FluidStack(mercury, 1000), FluidAction.EXECUTE) != 1000)
                    throw new AssertionError("Tank did not take the test volume");
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(level, BENCH.getX() + .5, BENCH.getY(), BENCH.getZ() + .5, 0, 0);
                p.setDeltaMovement(Vec3.ZERO);
                p.getInventory().clearContent();
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                p.getInventory().setItem(1, new ItemStack(Items.GLASS_BOTTLE));
                p.getInventory().setItem(2, new ItemStack(variant));
                p.inventoryMenu.broadcastFullState();
            });
        } else if (phase == 1) {
            if (player.distanceToSqr(Vec3.atCenterOf(BENCH)) >= .6 || !mc.level.getBlockState(TANK).is(ModBlocks.FLUID_TANK.get())) return false;
            open(mc, TANK, Direction.WEST);
        } else if (phase >= 2 && phase <= 5) {
            if (!(player.containerMenu instanceof MachineFluidTankMenu menu)) return false;
            int out = MachineFluidTankBlockEntity.SLOT_UNLOAD_OUT;
            if (phase == 2) {
                if (menu.getTankTypeFluid() != ModFluids.MERCURY.getSource() || !shiftFromPlayer(mc, menu, Items.GLASS_BOTTLE)) return false;
            } else if (phase == 3) {
                if (!menu.getSlot(out).getItem().is(bottle) || !menu.getFluid().isEmpty()) return false;
                capture = true;
            } else if (phase == 4) {
                if (!IMAGE.get()) return false;
                click(mc, menu, out);
            } else {
                if (player.getInventory().countItem(bottle) != 1) return false;
                player.closeContainer();
                mc.setScreen(null);
            }
        } else if (phase == 6) {
            open(mc, TABLE, Direction.EAST);
        } else if (phase >= 7 && phase <= 9) {
            if (!(player.containerMenu instanceof ArmorTableMenu menu)) return false;
            if (phase == 7) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_SIDE_HELMET).getItem().is(Items.IRON_HELMET)) return false;
                click(mc, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_HELMET);
            } else if (phase == 8) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).getItem().is(Items.IRON_HELMET) || !shiftFromPlayer(mc, menu, variant)) return false;
            } else {
                if (!menu.getSlot(SPECIAL).getItem().is(variant)) return false;
                click(mc, menu, ArmorTableMenu.SLOT_ARMOR_IN);
            }
        } else if (phase == 10) {
            if (!ArmorModificationHelper.pryMod(player.getItemBySlot(EquipmentSlot.HEAD), SPECIAL).is(variant)) return false;
            player.closeContainer();
            mc.setScreen(null);
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var attacker = EntityType.PIG.create(p.serverLevel());
                attacker.setNoAi(true);
                attacker.setInvulnerable(true);
                attacker.setPos(p.getX(), p.getY(), p.getZ() + 1.5);
                p.serverLevel().addFreshEntity(attacker);
                attackerId = attacker.getId();
            });
        } else if (phase == 11) {
            if (attackerId <= 0 || mc.level.getEntity(attackerId) == null) return false;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var attacker = (LivingEntity) p.serverLevel().getEntity(attackerId);
                p.invulnerableTime = 0;
                p.hurt(p.damageSources().mobAttack(attacker), 2F);
                var effect = attacker.getEffect(MobEffects.WITHER);
                attackerAffected = effect != null && effect.getAmplifier() == 4;
            });
        } else if (phase == 12) {
            // Vanilla syncs effect particle color to observers of a mob, not its entire effect list.
            int witherColor = PotionUtils.getColor(List.of(new MobEffectInstance(MobEffects.WITHER, 200, 4)));
            if (!attackerAffected || !(mc.level.getEntity(attackerId) instanceof LivingEntity attacker)
                    || attacker.getEntityData().get(effectColor) != witherColor || player.hasEffect(MobEffects.WITHER)) return false;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var mob = p.serverLevel().getEntity(attackerId);
                if (mob != null) mob.discard();
                p.getInventory().clearContent();
                p.teleportTo(p.serverLevel(), returnPos.x, returnPos.y, returnPos.z, yaw, pitch);
            });
            MainRegistry.LOGGER.info("HBM_REACTIVE_DEFENSE_CLIENT_PASS realTank=true outputSynced=true armorTable=true attackerWitherSynced=true recipeInfo={}", jei);
        }
        return ++phase == 13;
    }

    private static void open(Minecraft mc, BlockPos pos, Direction front) {
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).add(front.getStepX() * .5, 0, 0), front, pos, false));
    }

    private static boolean shiftFromPlayer(Minecraft mc, AbstractContainerMenu menu, Item item) {
        int slot = menu.slots.stream().filter(s -> s.container == mc.player.getInventory() && s.getItem().is(item))
                .mapToInt(s -> s.index).findFirst().orElse(-1);
        if (slot < 0) return false;
        click(mc, menu, slot);
        return true;
    }

    private static void click(Minecraft mc, AbstractContainerMenu menu, int slot) {
        mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, mc.player);
    }

    @SuppressWarnings("unchecked")
    private static EntityDataAccessor<Integer> effectColorAccessor() {
        try {
            return (EntityDataAccessor<Integer>) ObfuscationReflectionHelper.findField(LivingEntity.class, "f_20962_").get(null);
        } catch (IllegalAccessException error) {
            throw new AssertionError("Cannot read vanilla effect particle data key", error);
        }
    }
}
