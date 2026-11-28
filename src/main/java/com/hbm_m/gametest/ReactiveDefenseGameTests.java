package com.hbm_m.gametest;

import com.hbm_m.armormod.item.ReactiveDefenseItem;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.generic.RedRoomLockBlock;
import com.hbm_m.blockentity.machines.MachineFluidTankBlockEntity;
import com.hbm_m.handler.MedicalArmorLoot;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.menu.MachineFluidTankMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.PowerArmorHandlers;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class ReactiveDefenseGameTests {
    @GameTest(template = "empty", batch = "ppe_defense_crafting")
    public static void soapyWaterAndInkHaveRealLootAndExactRecipes(GameTestHelper h) {
        var level = h.getLevel();
        var tables = level.getServer().getLootData();
        var context = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(BlockPos.ZERO)))
                .create(LootContextParamSets.CHEST);
        var base = ModItems.BATHWATER.get();
        var ink = ModItems.INK.get();
        for (var site : List.of(BuiltInLootTables.ABANDONED_MINESHAFT, BuiltInLootTables.VILLAGE_WEAPONSMITH)) {
            var table = tables.getLootTable(site);
            h.assertTrue(table.getPool(MedicalArmorLoot.SOAPY_WATER_POOL) != null && finds(table, context, base),
                    "Missing loot-only Toxic Soapy Water at " + site);
        }
        h.assertTrue(finds(tables.getLootTable(RedRoomLockBlock.LOOT), context, ink), "Missing Red Room Ink");
        var polish = ModItems.ARMOR_POLISH.get();
        for (var flower : ReactiveDefenseItem.legacyFlowers()) {
            var result = ProtectiveArmorModGameTests.craft(h, ink, Map.of('F', flower, 'P', polish, 'I', Items.BLACK_DYE), "FPF", "PIP", "FPF");
            h.assertTrue(result.is(ink), "Original red-flower variant did not produce Ink");
        }
        var mercury = ModItems.NUGGET_MERCURY.get();
        var bottle = ModItems.BOTTLE_MERCURY.get();
        var bottled = ProtectiveArmorModGameTests.craft(h, bottle, Map.of('M', mercury, 'B', Items.GLASS_BOTTLE), "MMM", "MBM", "MMM");
        h.assertTrue(bottled.is(bottle) && bottled.getCount() == 1, "Eight full mercury drops did not make one bottle");
        var unpack = WatzProgressionGameTests.craft(h, "armor/mercury_bottle_unpack", List.of(bottled));
        h.assertTrue(unpack.is(mercury) && unpack.getCount() == 8
                        && filledGlassRemainders(h, "mercury_bottle_unpack", List.of(bottled)) == 1,
                "Unpacking mercury bottle lost or created contents or glass");

        var upgraded = ModItems.BATHWATER_MK2.get();
        var grid = LegacyMetalPpeGameTests.grid(new String[]{"MWM", "WBW", "MWM"},
                Map.of('M', new ItemStack(bottle), 'W', new ItemStack(ModItems.NUCLEAR_WASTE.get()), 'B', new ItemStack(base)));
        h.assertTrue(WatzProgressionGameTests.craft(h, "armor/bathwater_mk2", grid).is(upgraded)
                        && filledGlassRemainders(h, "bathwater_mk2", grid) == 4,
                "Horse Scented upgrade did not consume the original bill and return four glass bottles");
        h.assertFalse(level.getRecipeManager().getRecipes().stream().anyMatch(r -> r.getResultItem(level.registryAccess()).is(base)),
                "Base Toxic Soapy Water gained a nonlegacy craft");
        MainRegistry.LOGGER.info("HBM_DEFENSE_CRAFT_LOOT_PASS inkFlowers=9 paidBottles=true fourReturned=true baseLoot=true redRoomInk=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ppe_mercury_bottling")
    public static void mercuryTankBottlesExactlyOneBucketAndDrainsBack(GameTestHelper h) {
        var offset = new BlockPos(1, 2, 1);
        h.setBlock(offset, ModBlocks.FLUID_TANK.get());
        var level = h.getLevel();
        var pos = h.absolutePos(offset);
        var tank = (MachineFluidTankBlockEntity) h.getBlockEntity(offset);
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, pos.above());
        var mercury = ModFluids.MERCURY.getSource();
        var bottle = ModItems.BOTTLE_MERCURY.get();
        try {
            var filter = new ItemStack(ModItems.FLUID_IDENTIFIER.get());
            FluidIdentifierItem.setType(filter, mercury, true);
            tank.setFilterFromIdentifier(filter);
            var handler = tank.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
            var fluid = tank.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
            var menu = (MachineFluidTankMenu) tank.createMenu(1, p.getInventory(), p);
            int in = MachineFluidTankBlockEntity.SLOT_UNLOAD_IN, out = MachineFluidTankBlockEntity.SLOT_UNLOAD_OUT;
            h.assertFalse(new ItemStack(Items.GLASS_BOTTLE).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent(),
                    "Plain glass was modified globally");
            h.assertTrue(fluid.fill(new FluidStack(mercury, 999), FluidAction.EXECUTE) == 999, "Tank didn't receive the measured fill");
            p.getInventory().setItem(0, new ItemStack(Items.GLASS_BOTTLE, 2));
            int playerSlot = menu.slots.stream().filter(s -> s.container == p.getInventory() && s.getItem().is(Items.GLASS_BOTTLE))
                    .mapToInt(s -> s.index).findFirst().orElseThrow();
            menu.quickMoveStack(p, playerSlot);
            MachineFluidTankBlockEntity.tick(level, pos, tank.getBlockState(), tank);
            h.assertTrue(handler.getStackInSlot(in).getCount() == 2 && handler.getStackInSlot(out).isEmpty()
                            && fluid.getFluidInTank(0).getAmount() == 999, "Underfilled output consumed fluid or glass");
            menu.getSlot(out).set(new ItemStack(Items.DIRT));
            h.assertTrue(fluid.fill(new FluidStack(mercury, 401), FluidAction.EXECUTE) == 401, "Tank didn't accept the remaining fluid");
            MachineFluidTankBlockEntity.tick(level, pos, tank.getBlockState(), tank);
            h.assertTrue(fluid.getFluidInTank(0).getAmount() == 1400 && handler.getStackInSlot(in).getCount() == 2
                            && handler.getStackInSlot(out).is(Items.DIRT), "Blocked output paid for a bottle");
            menu.getSlot(out).set(ItemStack.EMPTY);
            MachineFluidTankBlockEntity.tick(level, pos, tank.getBlockState(), tank);
            h.assertTrue(fluid.getFluidInTank(0).getAmount() == 400 && handler.getStackInSlot(in).getCount() == 1
                            && handler.getStackInSlot(out).is(bottle) && handler.getStackInSlot(out).getCount() == 1,
                    "A normal tank tick didn't pay exactly one glass and 1,000 mB");
            var filled = handler.extractItem(out, 1, false);
            var cell = filled.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
            h.assertTrue(cell.getFluidInTank(0).getAmount() == 1000 && cell.getFluidInTank(0).getFluid() == mercury
                            && cell.drain(999, FluidAction.EXECUTE).isEmpty(), "Fixed bottle lost a partial volume");
            handler.extractItem(in, 1, false);
            var load = MachineFluidTankBlockEntity.SLOT_LOAD_IN;
            h.assertTrue(handler.insertItem(load, filled, false).isEmpty(), "Tank input refused a filled bottle");
            MachineFluidTankBlockEntity.tick(level, pos, tank.getBlockState(), tank);
            h.assertTrue(fluid.getFluidInTank(0).getAmount() == 1400
                            && handler.getStackInSlot(MachineFluidTankBlockEntity.SLOT_LOAD_OUT).is(Items.GLASS_BOTTLE),
                    "Tank drain lost mercury or didn't return glass");
            FluidIdentifierItem.setType(filter, Fluids.WATER, true);
            tank.setFilterFromIdentifier(filter);
            h.assertFalse(menu.getSlot(in).mayPlace(new ItemStack(Items.GLASS_BOTTLE)), "Water tank advertised the mercury bottle route");
        } finally { p.discard(); }
        MainRegistry.LOGGER.info("HBM_MERCURY_BOTTLE_PASS realTank=true menuShift=true conserved=1000 blockedSafe=true noGlobalCapability=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ppe_defense_impact")
    public static void reactiveDefenseProtectsOnHitAndAttributesRangedDamage(GameTestHelper h) {
        var position = h.absolutePos(new BlockPos(1, 2, 1));
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, position);
        var pig = EntityType.PIG.create(h.getLevel());
        var arrow = EntityType.ARROW.create(h.getLevel());
        var direct = p.damageSources().mobAttack(pig);
        var ranged = p.damageSources().arrow(arrow, pig);
        try {
            p.setGameMode(GameType.SURVIVAL);
            CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(p);
            var base = ModItems.BATHWATER.get();
            p.getInventory().add(new ItemStack(base));
            PowerArmorHandlers.onLivingHurt(new LivingHurtEvent(p, direct, 2));
            h.assertFalse(pig.hasEffect(MobEffects.POISON), "Carried armor upgrade retaliated");
            p.setItemSlot(EquipmentSlot.FEET, MedicalArmorGameTests.fit(h, p, Items.IRON_BOOTS, base));
            p.hurt(direct, 2);
            requireEffect(h, pig.getEffect(MobEffects.POISON), 2);
            h.assertFalse(p.hasEffect(MobEffects.POISON), "Defending wearer received the attacker's debuff");
            var mk2 = ModItems.BATHWATER_MK2.get();
            p.setItemSlot(EquipmentSlot.FEET, MedicalArmorGameTests.fit(h, p, Items.IRON_BOOTS, mk2));
            pig.removeAllEffects();
            p.invulnerableTime = 0;
            p.hurt(ranged, 2);
            requireEffect(h, pig.getEffect(MobEffects.WITHER), 4);
            h.assertFalse(pig.hasEffect(MobEffects.POISON), "Horse Scented variant applied basic poison");
            pig.removeAllEffects();
            PowerArmorHandlers.onLivingHurt(new LivingHurtEvent(p, p.damageSources().fall(), 4));
            h.assertTrue(pig.getActiveEffects().isEmpty(), "Environmental damage retaliated against a stale attacker");

            p.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            p.setItemSlot(EquipmentSlot.CHEST, MedicalArmorGameTests.fit(h, p, Items.IRON_CHESTPLATE, ModItems.INK.get()));
            p.getRandom().setSeed(MedicalArmorGameTests.seed(10, 1));
            var misses = new LivingHurtEvent(p, direct, 4);
            PowerArmorHandlers.onLivingHurt(misses);
            h.assertTrue(misses.getAmount() == 4, "Ink canceled a missed roll");
            p.getRandom().setSeed(MedicalArmorGameTests.seed(10, 0));
            var bypass = new LivingHurtEvent(p, p.damageSources().fellOutOfWorld(), 4);
            PowerArmorHandlers.onLivingHurt(bypass);
            h.assertTrue(bypass.getAmount() == 4, "Ink stopped bypass-invulnerability damage");
            long winning = 0;
            for (; winning < 100_000; winning++) {
                var random = RandomSource.create(winning);
                if (random.nextInt(10) == 0 && random.nextInt(10) == 0) break;
            }
            float before = ArmorGameTests.measuredHealth(p);
            // Otherwise a just-spawned drop may not be queryable until the
            // GameTest's chunk finishes transitioning to entity-ticking.
            var drops = new ArrayList<ItemEntity>();
            var previousCapture = p.captureDrops(drops);
            try { h.assertTrue(DamageRollFixture.hurt(p, direct, 6, winning), "Ink witness never reached the real damage event"); }
            finally { p.captureDrops(previousCapture); }
            float after = ArmorGameTests.measuredHealth(p);
            h.assertTrue(after == before
                            && drops.stream().filter(e -> ReactiveDefenseItem.legacyFlowers().contains(e.getItem().getItem())).count() == 1
                            && drops.stream().filter(e -> e.getItem().is(Items.DANDELION)).count() == 1,
                    "Ink hit and flowers: health " + before + " -> " + after + ", drops "
                            + drops.stream().map(ItemEntity::getItem).toList());
        } finally { p.discard(); pig.discard(); arrow.discard(); }
        MainRegistry.LOGGER.info("HBM_DEFENSE_IMPACT_PASS firstAid={} inkHitAndFlowers=true poisonIII=true rangedWitherV=true noStaleAttacker=true",
                ModList.get().isLoaded("firstaid"));
        h.succeed();
    }

    private static void requireEffect(GameTestHelper h, MobEffectInstance effect, int amplifier) {
        h.assertTrue(effect != null && effect.getDuration() == 200 && effect.getAmplifier() == amplifier, "Wrong attacker effect");
    }

    private static boolean finds(LootTable table, LootParams context, Item item) {
        return java.util.stream.IntStream.rangeClosed(1, 256).anyMatch(seed ->
                table.getRandomItems(context, seed).stream().anyMatch(s -> s.is(item)));
    }

    private static long filledGlassRemainders(GameTestHelper h, String recipe, List<ItemStack> stacks) {
        var grid = WatzProgressionGameTests.grid();
        for (int i = 0; i < stacks.size(); i++) grid.setItem(i, stacks.get(i).copy());
        var crafting = (CraftingRecipe) h.getLevel().getRecipeManager().byKey(RefStrings.resourceLocation("armor/" + recipe)).orElseThrow();
        return crafting.getRemainingItems(grid).stream().filter(s -> s.is(Items.GLASS_BOTTLE)).mapToInt(ItemStack::getCount).sum();
    }
}
