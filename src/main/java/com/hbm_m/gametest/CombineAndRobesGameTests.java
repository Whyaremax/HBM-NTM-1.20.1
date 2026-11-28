package com.hbm_m.gametest;

import com.hbm_m.armormod.item.DigammaInjectorItem;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineCrucibleBlockEntity;
import com.hbm_m.blockentity.machines.MachineFoundryBasinBlockEntity;
import com.hbm_m.effect.ModEffects;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.CombineSteelArmorItem;
import com.hbm_m.item.protection.EnteramineItem;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.item.protection.RespiratorFilterItem.Protection;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.PowerArmorHandlers;
import com.hbm_m.util.ArmorUtil;
import com.hbm_m.util.ContaminationUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class CombineAndRobesGameTests {
    private static final EquipmentSlot[] SLOTS = LegacyMetalPpeGameTests.SLOTS;
    private static final String[][] GRID = {{"MMM", "M M"}, {"M M", "MMM", "MMM"}, {"MMM", "M M", "M M"}, {"M M", "M M"}};
    static List<Item> combine() { return List.of(ModItems.CMB_HELMET.get(), ModItems.CMB_PLATE.get(), ModItems.CMB_LEGS.get(), ModItems.CMB_BOOTS.get()); }
    static List<Item> robes() { return List.of(ModItems.ROBES_HELMET.get(), ModItems.ROBES_PLATE.get(), ModItems.ROBES_LEGS.get(), ModItems.ROBES_BOOTS.get()); }

    @GameTest(template = "empty", batch = "combine_robes")
    public static void forgeAndCraftBothSetsWithOriginalStats(GameTestHelper h) {
        // This fixture advances real smelting work in one server tick. The
        // original CMB alloy reaction only runs every third world tick.
        long untilAlloyTick = (3L - h.getLevel().getGameTime() % 3L) % 3L;
        if (untilAlloyTick != 0) {
            h.runAfterDelay(untilAlloyTick, () -> forgeAndCraftBothSetsWithOriginalStats(h));
            return;
        }
        var combineMetal = castCombine(h);
        var rag = WatzProgressionGameTests.craft(h, "armor/rag", List.of(new ItemStack(Items.STRING), new ItemStack(Items.WHITE_WOOL),
                ItemStack.EMPTY, new ItemStack(Items.BLUE_WOOL), new ItemStack(Items.STRING)));
        h.assertTrue(rag.is(ModItems.RAG.get()) && rag.getCount() == 4, "Unused rag placeholder cannot supply robes");
        int[] combineDefense = {3,8,6,3}, robeDefense = {2,5,4,1}, durability = {11,16,15,13};
        var materials = Map.of('M', rag, 'R', new ItemStack(ModItems.getIngot(ModIngots.RUBBER).get()));
        for (int i = 0; i < 4; i++) {
            var bill = grids(GRID[i], Map.of('M', combineMetal));
            combineMetal.shrink((int) bill.stream().filter(s -> !s.isEmpty()).count());
            verifyPiece(h, craft(h, combine().get(i), bill), SLOTS[i], combineDefense[i], durability[i] * 60, 50,
                    ModItems.getIngot(ModIngots.COMBINE_STEEL).get(), new double[]{.26,.52,.39,.13}[i]);
            verifyPiece(h, craft(h, robes().get(i), grids(i != 3 ? GRID[i] : new String[]{"M M","R R"}, materials)),
                    SLOTS[i], robeDefense[i], durability[i] * 15, 12, Items.IRON_INGOT, 0);
        }
        h.assertTrue(combineMetal.isEmpty(), "The suit did not use all 24 original ingots");
        MainRegistry.LOGGER.info("HBM_COMBINE_ROBES_CRAFT_PASS cast24=true originalGrids=8 originalStats=true savedWear=true");
        h.succeed();
    }

    private static ItemStack castCombine(GameTestHelper h) {
        var at = new BlockPos(4, 2, 3);
        var basinAt = at.west(2);
        var level = h.getLevel();
        h.setBlock(at, ModBlocks.CRUCIBLE.get());
        var crucible = (MachineCrucibleBlockEntity) h.getBlockEntity(at);
        var power = crucible.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        var inputs = crucible.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        var ingot = ModItems.getIngot(ModIngots.COMBINE_STEEL).get();
        var output = new ItemStack(ingot, 0);
        for (int batch = 0; batch < 2; batch++) {
            h.setBlock(basinAt, Blocks.AIR);
            h.assertTrue(inputs.insertItem(0, new ItemStack(ModItems.getIngot(ModIngots.MAGNETIZED_TUNGSTEN).get(), 8), false).isEmpty()
                    && inputs.insertItem(1, new ItemStack(ModItems.getIngot(ModIngots.MUD).get(), 4), false).isEmpty(),
                    "Crucible refused original alloy feedstocks");
            for (int tick = 0; tick < 12 * MachineCrucibleBlockEntity.PROCESS_TIME + 40; tick++) {
                if (tick < 12 * MachineCrucibleBlockEntity.PROCESS_TIME)
                    h.assertTrue(power.receiveEnergy(3, false) == 3, "Crucible rejected paid heat");
                MachineCrucibleBlockEntity.serverTick(level, crucible.getBlockPos(), crucible.getBlockState(), crucible);
            }
            h.assertTrue(crucible.getMaterialNinths(MaterialType.CMB) == 108000, "8:4 alloy bill did not make 12 CMB ingots");
            h.setBlock(basinAt, ModBlocks.FOUNDRY_BASIN.get());
            var basin = (MachineFoundryBasinBlockEntity) h.getBlockEntity(basinAt);
            h.assertTrue(basin.insertMold(new ItemStack(ModItems.MOLD_INGOT.get())), "Basin rejected original ingot mold");
            for (int i = 0; i < 12; i++) {
                for (int tick = 0; tick < 6; tick++)
                    MachineCrucibleBlockEntity.serverTick(level, crucible.getBlockPos(), crucible.getBlockState(), crucible);
                for (int tick = 0; tick < MachineFoundryBasinBlockEntity.COOLOFF_TIME; tick++)
                    MachineFoundryBasinBlockEntity.tick(level, basin.getBlockPos(), basin.getBlockState(), basin);
                var cast = basin.takeOutput();
                h.assertTrue(cast.is(ingot) && cast.getCount() == 1, "Missing genuine CMB casting output: " + i);
                output.grow(cast.getCount());
            }
            h.assertTrue(crucible.getMaterialNinths(MaterialType.CMB) == 0, "Casting lost or duplicated molten material");
        }
        return output;
    }

    private static void verifyPiece(GameTestHelper h, ItemStack stack, EquipmentSlot slot, int defense, int durability,
                                    int enchant, Item repair, double shielding) {
        stack.setDamageValue(13);
        var restored = ItemStack.of(stack.save(new CompoundTag()));
        h.assertTrue(restored.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == slot
                && armor.getDefense() == defense && armor.getEnchantmentValue() == enchant && restored.getMaxDamage() == durability
                && restored.getDamageValue() == 13 && armor.isValidRepairItem(restored, new ItemStack(repair))
                && Math.abs(HazmatRegistry.getResistance(restored) - shielding) < .0001, "Bad slot, stats, repair, dose weight or saved wear: " + stack);
    }

    @GameTest(template = "empty", batch = "combine_robes_protection")
    public static void combineOnSurvivalPlayerAndMobUsesOriginalDtDrAndBuffs(GameTestHelper h) throws Exception {
        var level = h.getLevel();
        var wearer = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        wearer.setGameMode(GameType.SURVIVAL);
        CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(wearer);
        var mob = h.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 4));
        mob.setNoAi(true);
        try {
            for (int i = 0; i < 4; i++) {
                wearer.setItemSlot(SLOTS[i], new ItemStack(combine().get(i)));
                mob.setItemSlot(SLOTS[i], new ItemStack(combine().get(i)));
            }
            var physical = wearer.damageSources().mobAttack(mob);
            var hit = new LivingHurtEvent(wearer, physical, 25);
            PowerArmorHandlers.onLivingHurt(hit);
            h.assertTrue(hit.getAmount() == 10F, "Original Combine physical DT/DR did not apply");
            var magic = new LivingHurtEvent(mob, mob.damageSources().magic(), 9);
            PowerArmorHandlers.onLivingHurt(magic);
            h.assertTrue(magic.getAmount() == 3F, "Unpowered protection did not apply to a matching mob set");
            h.assertTrue(Math.abs(ContaminationUtil.calculateRadiationMod(wearer) - Math.pow(10, -1.3)) < .0001
                            && !ArmorUtil.checkForHazmat(wearer)
                            && !RespiratorItem.blockExposure(wearer, Protection.LUNG_GAS),
                    "Combine lacks its radiation resistance or gained a gas seal");
            var firstAid = ModList.get().isLoaded("firstaid");
            Object limbs = firstAid ? Class.forName("ichttt.mods.firstaid.common.util.CommonUtils")
                    .getMethod("getDamageModel", net.minecraft.world.entity.player.Player.class).invoke(null, wearer) : null;
            h.assertTrue(!firstAid || limbs != null, "No real First Aid damage model");
            float before = limbs == null ? wearer.getHealth() : ArmorGameTests.totalLimbHealth(limbs);
            wearer.hurt(physical, 5);
            h.assertTrue((limbs == null ? wearer.getHealth() : ArmorGameTests.totalLimbHealth(limbs)) == before,
                    "A below-threshold hit reached vanilla health or First Aid limbs");
            wearer.invulnerableTime = 0;
            // First Aid can assign one unlucky hit to a vital limb. This is
            // meant to verify nonzero damage without killing the next fixture.
            wearer.hurt(physical, 13);
            h.assertTrue((limbs == null ? wearer.getHealth() : ArmorGameTests.totalLimbHealth(limbs)) < before,
                    "A heavy hit did not reach vanilla health or First Aid limbs");
            wearer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 4));
            var stack = wearer.getItemBySlot(EquipmentSlot.CHEST);
            var cmb = (CombineSteelArmorItem) stack.getItem();
            cmb.onArmorTick(stack, level, wearer);
            h.assertTrue(wearer.getEffect(MobEffects.MOVEMENT_SPEED).getAmplifier() == 4
                    && wearer.getEffect(MobEffects.DIG_SPEED).getAmplifier() == 2
                    && wearer.getEffect(MobEffects.DAMAGE_BOOST).getAmplifier() == 4
                    && !wearer.hasEffect(MobEffects.JUMP), "Original effects are wrong or overwrite stronger potions");
            wearer.removeEffect(MobEffects.DIG_SPEED);
            wearer.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            cmb.onArmorTick(stack, level, wearer);
            hit = new LivingHurtEvent(wearer, physical, 25);
            PowerArmorHandlers.onLivingHurt(hit);
            h.assertTrue(!wearer.hasEffect(MobEffects.DIG_SPEED) && hit.getAmount() == 25, "Mixed set kept the full-set bonus");
            MainRegistry.LOGGER.info("HBM_COMBINE_PROTECTION_PASS firstAid={} originalDtDr=true originalBuffs=true noGasSeal=true", firstAid);
        } finally {
            wearer.discard();
            mob.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "combine_robes_protection")
    public static void robesUseActualTreatmentAndTableWithoutGrantingAFreeShield(GameTestHelper h) {
        var level = h.getLevel();
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 1, 1)));
        player.setGameMode(GameType.SURVIVAL);
        player.tickCount = 201;
        var empty = ItemStack.EMPTY;
        var flask = craft(h, ModItems.CANTEEN_VODKA.get(), List.of(new ItemStack(Items.POTATO), empty, empty,
                new ItemStack(ModItems.PLATE_STEEL.get())));
        var pills = craft(h, ModItems.FIVE_HTP.get(), List.of(item("coal_powder"),
                new ItemStack(ModItems.getPowder(ModIngots.EUPHEMIUM).get()), flask));
        var auto = craft(h, ModItems.INJECTOR_5HTP.get(), List.of(pills, item("silicon_circuit"), new ItemStack(ModItems.PLATE_SATURNITE.get())));
        var blade = craft(h, ModItems.INJECTOR_KNIFE.get(), List.of(auto, new ItemStack(Items.IRON_SWORD)));
        var iron = craft(h, ModItems.IRON_CLADDING.get(), grids(new String[]{"III", "PDP", "III"}, Map.of(
                'I', new ItemStack(ModItems.PLATE_IRON.get()), 'P', new ItemStack(ModItems.PLATE_POLYMER.get()),
                'D', new ItemStack(ModItems.DUCTTAPE.get()))));
        try {
            for (int i = 0; i < 4; i++) player.setItemSlot(SLOTS[i], new ItemStack(robes().get(i)));
            h.assertTrue(!ArmorUtil.checkForDigamma2(player) && !ArmorUtil.checkForHazmat(player), "Unfinished robes gave a free shield");
            var treatment = pills.copy();
            HbmLivingProps.setDigamma(player, 8);
            treatment.finishUsingItem(level, player);
            h.assertTrue(treatment.isEmpty() && HbmLivingProps.getDigamma(player) == 0
                    && player.getEffect(ModEffects.STABILITY.get()).getDuration() == EnteramineItem.DURATION
                    && !ArmorUtil.checkForDigamma2(player), "Proper Enteramine medicine or normal health gate failed");
            ContaminationUtil.applyDigammaData(player, 1);
            h.assertTrue(HbmLivingProps.getDigamma(player) == 0, "Stability failed against the live inventory-exposure path");
            var table = ProtectiveEquipmentGameTests.openTable(h, player);
            ProtectiveEquipmentGameTests.place(h, player, table, ArmorTableMenu.SLOT_ARMOR_IN, new ItemStack(ModItems.ROBES_PLATE.get()));
            ProtectiveEquipmentGameTests.place(h, player, table, ArmorModificationHelper.cladding, iron);
            ProtectiveEquipmentGameTests.place(h, player, table, ArmorModificationHelper.extra, blade);
            table.clicked(ArmorTableMenu.SLOT_ARMOR_IN, 0, ClickType.PICKUP, player);
            var chest = ItemStack.of(table.getCarried().save(new CompoundTag()));
            table.setCarried(empty);
            player.closeContainer();
            h.assertTrue(chest.getAttributeModifiers(EquipmentSlot.CHEST).get(Attributes.KNOCKBACK_RESISTANCE)
                    .stream().anyMatch(mod -> mod.getAmount() == .5), "Real Iron Cladding did not add knockback resistance");
            player.setItemSlot(EquipmentSlot.CHEST, chest);
            for (int step = 1; step <= 9; step++) {
                player.tickCount = 200 + 50 * step;
                DigammaInjectorItem.tickPlayer(player);
            }
            h.assertTrue(Math.abs(player.getMaxHealth() - 2) < .0001 && ArmorUtil.checkForDigamma2(player)
                            && !ContaminationUtil.contaminate(player, ContaminationUtil.HazardType.DIGAMMA,
                            ContaminationUtil.ContaminationType.DIGAMMA2, 10) && HbmLivingProps.getDigamma(player) == 0,
                    "Original special Digamma path did not recognize the valid outfit");
            var wrong = chest.copy();
            ArmorModificationHelper.applyMod(wrong, new ItemStack(ModItems.LEAD_CLADDING.get()));
            player.setItemSlot(EquipmentSlot.CHEST, wrong);
            h.assertTrue(!ArmorUtil.checkForDigamma2(player), "A different cladding counted as iron");
            player.setItemSlot(EquipmentSlot.CHEST, chest);
            player.removeEffect(ModEffects.STABILITY.get());
            h.assertTrue(!ArmorUtil.checkForDigamma2(player), "The shield ignored expired Stability");
            player.addEffect(new MobEffectInstance(ModEffects.STABILITY.get(), 200));
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            h.assertTrue(!ArmorUtil.checkForDigamma2(player), "Mixed robes retained special shielding");
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.ROBES_PLATE.get()));
            DigammaInjectorItem.tickPlayer(player);
            h.assertTrue(player.getMaxHealth() == 20, "Removing the device left a permanent max-health penalty");
            verifyAutoInjector(h, player, auto);
            MainRegistry.LOGGER.info("HBM_ROBES_DIGAMMA_PASS actualCraftedTreatment=true actualTable=true oneHeart=true savedMods=true restoredCapacity=true");
        } finally { player.closeContainer(); player.discard(); }
        h.succeed();
    }

    private static void verifyAutoInjector(GameTestHelper h, net.minecraft.server.level.ServerPlayer player, ItemStack auto) {
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        ArmorModificationHelper.applyMod(chest, auto);
        HbmLivingProps.setDigamma(player, 6);
        DigammaInjectorItem.tickPlayer(player);
        h.assertTrue(ArmorModificationHelper.pryMod(chest, ArmorModificationHelper.extra).isEmpty()
                        && HbmLivingProps.getDigamma(player) == 1 && player.getEffect(ModEffects.STABILITY.get()).getDuration() == 1200,
                "Single-use automatic injection did not pay from the installed mod");
    }
    private static ItemStack item(String path) { return new ItemStack(BuiltInRegistries.ITEM.get(RefStrings.resourceLocation(path))); }
    private static ItemStack craft(GameTestHelper h, Item output, List<ItemStack> grid) {
        var produced = WatzProgressionGameTests.craft(h, "armor/" + BuiltInRegistries.ITEM.getKey(output).getPath(), grid);
        h.assertTrue(produced.is(output), "Wrong result for " + output);
        return produced;
    }
    private static List<ItemStack> grids(String[] pattern, Map<Character, ItemStack> inputs) {
        var grid = new ArrayList<ItemStack>();
        for (String row : pattern) for (int x = 0; x < 3; x++)
            grid.add(x < row.length() ? inputs.getOrDefault(row.charAt(x), ItemStack.EMPTY).copy() : ItemStack.EMPTY);
        return grid;
    }
}
