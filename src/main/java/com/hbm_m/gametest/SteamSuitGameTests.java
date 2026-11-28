package com.hbm_m.gametest;

import java.util.List;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineFluidTankBlockEntity;
import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.RespiratorFilterItem.Protection;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ModArmorFSB;
import com.hbm_m.powerarmor.SteamSuitArmor;
import com.hbm_m.util.ArmorUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class SteamSuitGameTests {
    private SteamSuitGameTests() {}

    static List<Item> pieces() {
        return List.of(ModItems.STEAMSUIT_HELMET.get(), ModItems.STEAMSUIT_PLATE.get(),
                ModItems.STEAMSUIT_LEGS.get(), ModItems.STEAMSUIT_BOOTS.get());
    }

    static IFluidHandlerItem cell(ItemStack stack) {
        return stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
    }

    static void equip(Player wearer, int amount) {
        var items = pieces();
        for (int i = 0; i < items.size(); i++) {
            var stack = new ItemStack(items.get(i));
            for (int remaining = amount; remaining > 0; remaining -= SteamSuitArmor.FILL_RATE) {
                cell(stack).fill(steam(remaining), FluidAction.EXECUTE);
            }
            wearer.setItemSlot(EnvironmentSuitGameTests.SLOTS[i], stack);
        }
    }

    static FluidStack steam(int amount) { return new FluidStack(ModFluids.STEAM.getSource(), amount); }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "armor_progression")
    public static void steamSuitCraftsEveryPieceAndSavesItsOwnSteam(GameTestHelper h) {
        var d = new ItemStack(ModItems.getIngot(ModIngots.DESH).get());
        var c = new ItemStack(ModItems.PLATE_COPPER.get());
        var e = ItemStack.EMPTY;
        var patterns = List.of(
                List.of(d, c, d, c, new ItemStack(ModItems.STEEL_HELMET.get()), c, e, new ItemStack(ModItems.GAS_MASK_FILTER.get()), e),
                List.of(c, e, c, d, new ItemStack(ModItems.STEEL_CHESTPLATE.get()), d, c, new ItemStack(ModItems.TANK_STEEL.get()), c),
                List.of(c, c, c, d, new ItemStack(ModItems.STEEL_LEGGINGS.get()), d, c, e, c),
                List.of(c, e, c, d, new ItemStack(ModItems.STEEL_BOOTS.get()), d, e, e, e));
        var suffixes = List.of("helmet", "plate", "legs", "boots");
        for (int i = 0; i < suffixes.size(); i++) {
            var stack = WatzProgressionGameTests.craft(h, "armor/steamsuit_" + suffixes.get(i), patterns.get(i));
            h.assertTrue(stack.is(pieces().get(i)) && stack.getItem() instanceof SteamSuitArmor suit
                            && suit.getEquipmentSlot() == EnvironmentSuitGameTests.SLOTS[i] && stack.getCount() == 1,
                    "Wrong Steamsuit item or armor slot: " + suffixes.get(i));
            var cell = cell(stack);
            h.assertTrue(SteamSuitArmor.getSteam(stack) == 0 && cell.getTankCapacity(0) == 64_000
                            && !stack.getCapability(ForgeCapabilities.ENERGY).isPresent()
                            && cell.fill(steam(1_000), FluidAction.SIMULATE) == 500 && !stack.hasTag(),
                    "Crafted suit didn't start empty or simulated fill mutated it");
            h.assertTrue(cell.fill(new FluidStack(Fluids.WATER, 700), FluidAction.EXECUTE) == 0
                            && cell.fill(new FluidStack(ModFluids.HOTSTEAM.getSource(), 700), FluidAction.EXECUTE) == 0
                            && cell.fill(steam(700), FluidAction.EXECUTE) == 500
                            && cell.drain(500, FluidAction.EXECUTE).isEmpty(),
                    "Fluid restrictions or the transfer rate are wrong");
            var reloaded = ItemStack.of(stack.save(new CompoundTag()));
            h.assertTrue(cell(reloaded).getFluidInTank(0).getAmount() == 500, "Saved item lost its fuel");
            for (int remaining = 63_500; remaining > 0; remaining -= 500) cell(reloaded).fill(steam(500), FluidAction.EXECUTE);
            h.assertTrue(SteamSuitArmor.getSteam(reloaded) == 64_000 && cell(reloaded).fill(steam(500), FluidAction.EXECUTE) == 0
                            && SteamSuitArmor.getSteam(stack) == 500,
                    "Capacity or copy isolation is wrong");
        }
        MainRegistry.LOGGER.info("HBM_STEAMSUIT_CRAFT_PASS fourPieces=true pureSimulation=true savedSteam=true noFE=true inputOnly=true");
        h.succeed();
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "steamsuit_tank", timeoutTicks = 80)
    public static void steamSuitRefillsInAnActualFiniteSteelBarrel(GameTestHelper h) {
        var pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, ModBlocks.BARREL_STEEL.get());
        var barrel = (MachineFluidTankBlockEntity) h.getBlockEntity(pos);
        var tank = barrel.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(tank.fill(steam(1_251), FluidAction.EXECUTE) == 1_251, "The steel barrel rejected steam");
        var stack = new ItemStack(ModItems.STEAMSUIT_HELMET.get());
        int input = MachineFluidTankBlockEntity.SLOT_UNLOAD_IN;
        barrel.getItemHandler().setStackInSlot(input, stack);
        h.succeedWhen(() -> {
            var present = barrel.getItemHandler().getStackInSlot(input);
            h.assertTrue(tank.getFluidInTank(0).isEmpty() && SteamSuitArmor.getSteam(present) == 1_251
                            && present.getCount() == 1 && barrel.getItemHandler()
                                    .getStackInSlot(MachineFluidTankBlockEntity.SLOT_UNLOAD_OUT).isEmpty(),
                    "Finite gas wasn't moved exactly once per mB into the in-place suit cell");
            MainRegistry.LOGGER.info("HBM_STEAMSUIT_BARREL_PASS finite=true inPlace=true transferred=1251");
        });
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "steamsuit_protection", timeoutTicks = 100)
    public static void steamSuitSealAndFallProtectionNeedAllFourCells(GameTestHelper h) {
        var wearer = CompatibilityGameTests.makeTickedHeadlessPlayer(h, h.absolutePos(new BlockPos(2, 2, 2)));
        wearer.setGameMode(GameType.SURVIVAL);
        equip(wearer, 2_000);
        h.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        h.runAfterDelay(13, () -> {
            for (var stack : wearer.getArmorSlots()) {
                h.assertTrue(SteamSuitArmor.getSteam(stack) < 2_000 && SteamSuitArmor.getSteam(stack) >= 1_998,
                        "Idle consumption is not one mB per cell every ten ticks");
            }
            var speed = wearer.getAttribute(Attributes.MOVEMENT_SPEED);
            var haste = wearer.getEffect(MobEffects.DIG_SPEED);
            h.assertTrue(haste != null && haste.getAmplifier() == 4 && ArmorUtil.checkForHazmat(wearer)
                            && ArmorUtil.checkAsbestosChestProtection(wearer)
                            && RespiratorItem.blockExposure(wearer, Protection.MONOXIDE)
                            && Math.abs(HazmatRegistry.getResistance(wearer) - 1.3) < 0.001
                            && Math.abs(speed.getValue() - speed.getBaseValue() * 0.9) < 0.0001,
                    "Haste V, passive shielding, weight or charged seal didn't apply");
            var boots = wearer.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET);
            int steamBefore = SteamSuitArmor.getSteam(boots);
            CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(wearer);
            // A difficulty-scaled mob attack may be zero in a GameTest world.
            boolean hurt = wearer.hurt(h.getLevel().damageSources().cactus(), 8);
            h.assertTrue(hurt && SteamSuitArmor.getSteam(boots) == steamBefore - 100,
                    "Eight incoming damage didn't debit two armor-wear units (hurt=" + hurt
                            + ", health=" + wearer.getHealth() + ", active=" + ModArmorFSB.hasFSBArmor(wearer)
                            + ", fuel=" + steamBefore + "->" + SteamSuitArmor.getSteam(boots) + ")");
            var fall = new net.minecraftforge.event.entity.living.LivingFallEvent(wearer, 20, 1);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(fall);
            h.assertTrue(fall.isCanceled() && SteamSuitArmor.getSteam(boots) < steamBefore - 100,
                    "A fueled suit failed to pay for fall protection");
            wearer.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new ItemStack(ModItems.STEAMSUIT_BOOTS.get()));
            var unpowered = new net.minecraftforge.event.entity.living.LivingFallEvent(wearer, 20, 1);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(unpowered);
            h.assertTrue(SteamSuitArmor.wearsFullSuit(wearer) && !ModArmorFSB.hasFSBArmor(wearer) && !unpowered.isCanceled()
                            && !ArmorUtil.checkForHazmat(wearer) && !RespiratorItem.blockExposure(wearer, Protection.MONOXIDE)
                            && Math.abs(HazmatRegistry.getResistance(wearer) - 1.3) < 0.001,
                    "An empty cell didn't break the powered seal, or passive shielding changed");
            h.runAfterDelay(22, () -> {
                h.assertFalse(wearer.hasEffect(MobEffects.DIG_SPEED), "Haste V was refreshed after a cell went flat");
                wearer.discard();
                MainRegistry.LOGGER.info("HBM_STEAMSUIT_PPE_PASS idleDrain=true impactDrain=true hasteV=true fallShield=true sealNeedsFour=true passiveRad=true");
                h.succeed();
            });
        });
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "steamsuit_landing", timeoutTicks = 160)
    public static void steamSuitHardLandingLaunchesNearbyMob(GameTestHelper h) {
        // Keep ambient damage from neighboring PPE fixtures out of a real fall measurement.
        int platformY = 180;
        for (var floor : BlockPos.betweenClosed(new BlockPos(1, platformY, 1), new BlockPos(5, platformY, 5))) {
            h.setBlock(floor, Blocks.STONE);
        }
        var target = h.spawn(EntityType.COW, new BlockPos(3, platformY + 1, 2));
        target.setNoAi(true);
        float targetHealth = target.getHealth();
        var wearer = CompatibilityGameTests.makeTickedHeadlessPlayer(h, h.absolutePos(new BlockPos(2, platformY + 20, 2)));
        wearer.setGameMode(GameType.SURVIVAL);
        CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(wearer);
        equip(wearer, 4_000);
        float wearerHealth = ArmorGameTests.measuredHealth(wearer);
        // The normal server player tracks falls from movement packets. Drive
        // the same collision and fall hooks explicitly for the headless player.
        for (int tick = 1; tick <= 40; tick++) {
            long at = tick;
            h.runAtTickTime(at, () -> {
                if (h.getTick() != at || !wearer.isAlive() || wearer.onGround()) return;
                Vec3 old = wearer.position();
                wearer.move(MoverType.SELF, new Vec3(0, -1.25, 0));
                Vec3 moved = wearer.position().subtract(old);
                wearer.doCheckFallDamage(moved.x, moved.y, moved.z, wearer.onGround());
            });
        }
        h.startSequence().thenWaitUntil(() -> {
            h.assertTrue(wearer.onGround() && ArmorGameTests.measuredHealth(wearer) == wearerHealth
                            && (!target.isAlive() || target.getHealth() < targetHealth),
                    "Real hard landing must protect the wearer and affect the nearby mob (wearer=" + wearer.position()
                            + ", ground=" + wearer.onGround() + ", health=" + wearer.getHealth() + ", target="
                            + target.position() + ", targetHealth=" + target.getHealth() + ", state="
                            + com.hbm_m.platform.PlayerPersistentData.get(wearer) + ")");
        }).thenExecute(() -> {
            wearer.discard();
            MainRegistry.LOGGER.info("HBM_STEAMSUIT_LANDING_PASS realFall=true nearbyMobHit=true tick={}", h.getTick());
        }).thenSucceed();
    }
}
