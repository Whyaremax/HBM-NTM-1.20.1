package com.hbm_m.gametest;

import com.hbm_m.armormod.item.ArmorInsertItem;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.damagesource.ModDamageTypes;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.util.ArmorUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static com.hbm_m.gametest.LegacyMetalPpeGameTests.*;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class SecurityAndInsertsGameTests {
    private static final int INSERT = ArmorModificationHelper.kevlar;

    static List<Item> suit() { return List.of(ModItems.SECURITY_HELMET.get(), ModItems.SECURITY_CHESTPLATE.get(),
            ModItems.SECURITY_LEGGINGS.get(), ModItems.SECURITY_BOOTS.get()); }

    static List<Item> insertRecipes() { return List.of(ModItems.INSERT_KEVLAR.get(), ModItems.INSERT_SAPI.get(), ModItems.INSERT_ESAPI.get(),
            ModItems.INSERT_XSAPI.get(), ModItems.INSERT_STEEL.get(), ModItems.INSERT_DU.get(), ModItems.INSERT_POLONIUM.get(),
            ModItems.INSERT_GHIORSIUM.get(), ModItems.INSERT_ERA.get(), ModItems.INSERT_YHARONITE.get()); }

    @GameTest(template = "empty", batch = "security_recipes")
    public static void securityUsesChemicalKevlarAndOriginalArmorStats(GameTestHelper h) {
        var kevlar = makeKevlar(h);
        var rubber = metal(ModIngots.RUBBER);
        var polymer = metal(ModIngots.POLYMER);
        var steel = new ItemStack(ModItems.PLATE_STEEL.get());
        var tape = new ItemStack(ModItems.DUCTTAPE.get());
        var inputs = Map.of('S', steel, 'R', rubber, 'G', new ItemStack(Items.WHITE_STAINED_GLASS_PANE),
                'K', kevlar, 'I', polymer, 'W', new ItemStack(Items.RED_WOOL));
        var patterns = new String[][]{{"SSS", "RGR"}, {"KWK", "IKI", "WKW"}, {"IWI", "K K", "W W"}, {"S S", "R R"}};
        int[] defense = {3, 8, 6, 3}, wear = {1100, 1600, 1500, 1300};
        double[] shielding = {.165, .33, .2475, .0825};
        for (int i = 0; i < SLOTS.length; i++) {
            var bill = grid(patterns[i], inputs);
            var part = craft(h, suit().get(i), bill);
            kevlar.shrink((int) bill.stream().filter(s -> s.is(ModItems.PLATE_KEVLAR.get())).count());
            part.setDamageValue(37);
            var saved = ItemStack.of(part.save(new CompoundTag()));
            h.assertTrue(saved.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == SLOTS[i]
                            && armor.getDefense() == defense[i] && armor.getEnchantmentValue() == 15 && saved.getMaxDamage() == wear[i]
                            && saved.getDamageValue() == 37 && armor.isValidRepairItem(saved, new ItemStack(ModItems.PLATE_KEVLAR.get()))
                            && Math.abs(HazmatRegistry.getResistance(saved) - shielding[i]) < .0001,
                    "Wrong Security slot, original armor stats, Kevlar repair, saved wear or radiation weight");
        }
        var insert = craft(h, ModItems.INSERT_KEVLAR.get(), grid(new String[]{"KIK", "IDI", "KIK"}, Map.of('K', kevlar, 'I', rubber, 'D', tape)));
        h.assertTrue(kevlar.getCount() == 6 && insert.getMaxDamage() == 1500, "Nine-slot Kevlar insert lost its paid feedstock");
        MainRegistry.LOGGER.info("HBM_SECURITY_RECIPES_PASS paidKevlar=12 originalStats=true medicalCompatibilityReady=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "insert_recipes")
    public static void allTenSurvivalInsertsHaveLiveRecipesAndTrueInputs(GameTestHelper h) {
        var tape = new ItemStack(ModItems.DUCTTAPE.get());
        var iron = new ItemStack(ModItems.PLATE_IRON.get());
        var rubber = metal(ModIngots.RUBBER);
        var polymer = metal(ModIngots.POLYMER);
        var kevlar = craft(h, ModItems.INSERT_KEVLAR.get(), grid(new String[]{"KIK", "IDI", "KIK"}, Map.of(
                'K', new ItemStack(ModItems.PLATE_KEVLAR.get()), 'I', rubber, 'D', tape)));
        var sapi = craft(h, ModItems.INSERT_SAPI.get(), grid(new String[]{"PKP", "DPD", "PKP"}, Map.of('K', kevlar, 'P', polymer, 'D', tape)));
        var esapi = craft(h, ModItems.INSERT_ESAPI.get(), grid(new String[]{"PKP", "DSD", "PKP"}, Map.of(
                'K', sapi, 'P', polymer, 'D', tape, 'S', new ItemStack(ModItems.PLATE_GUNSTEEL.get()))));
        var xsapi = craft(h, ModItems.INSERT_XSAPI.get(), grid(new String[]{"PKP", "DSD", "PKP"}, Map.of(
                'K', esapi, 'P', metal(ModIngots.ASBESTOS), 'D', tape, 'S', new ItemStack(ModItems.PLATE_SATURNITE.get()))));
        var poBlock = craft(h, ModBlocks.POLONIUM210_BLOCK.get().asItem(), Collections.nCopies(9, metal(ModIngots.POLONIUM)));
        var ghIngot = craft(h, ModItems.INGOT_GH336.get(), Collections.nCopies(9, new ItemStack(ModItems.NUGGET_GH336.get())));
        h.assertTrue(WatzProgressionGameTests.craft(h, "armor/polonium_unpacked", List.of(poBlock)).getCount() == 9
                        && WatzProgressionGameTests.craft(h, "armor/ghiorsium_unpacked", List.of(ghIngot)).getCount() == 9,
                "Storage conversion lost material");
        var steel = panel(h, ModItems.INSERT_STEEL.get(), new ItemStack(ModBlocks.getIngotBlock(ModIngots.STEEL).get()), tape, iron);
        var du = panel(h, ModItems.INSERT_DU.get(), new ItemStack(ModBlocks.getIngotBlock(ModIngots.URANIUM238).get()), tape, iron);
        var po = panel(h, ModItems.INSERT_POLONIUM.get(), poBlock, tape, iron);
        var gh = panel(h, ModItems.INSERT_GHIORSIUM.get(), metal(ModIngots.URANIUM238), tape, ghIngot);
        var era = panel(h, ModItems.INSERT_ERA.get(), metal(ModIngots.C4), tape, iron);
        var yharonite = craft(h, ModItems.INSERT_YHARONITE.get(), grid(new String[]{"YIY", "IYI", "YIY"}, Map.of(
                'Y', new ItemStack(ModItems.BILLET_YHARONITE.get()), 'I', du)));
        var actual = List.of(kevlar, sapi, esapi, xsapi, steel, du, po, gh, era, yharonite);
        int[] durability = {1500, 1750, 2000, 2500, 1000, 1500, 500, 2000, 25, 9999};
        for (int i = 0; i < actual.size(); i++) h.assertTrue(actual.get(i).getMaxDamage() == durability[i], "Wrong insert endurance");
        h.assertTrue(h.getLevel().getRecipeManager().byKey(RefStrings.resourceLocation("armor/insert_doxium")).isEmpty()
                && ModItems.INSERT_DOXIUM.get() instanceof ArmorInsertItem, "Invented a Doxium survival shortcut or lost its original behavior");
        MainRegistry.LOGGER.info("HBM_ARMOR_INSERT_RECIPES_PASS tenSurvival=true paidCompression=true inheritedDoxium=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "security_armor_protection")
    public static void securitySetAndInsertWorkBeforeFirstAidAndBreakCleanly(GameTestHelper h) throws Exception {
        var player = player(h);
        var mob = h.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 4));
        mob.setNoAi(true);
        var firstAid = ModList.get().isLoaded("firstaid");
        try {
            wear(player, suit());
            wear(mob, suit());
            var punch = player.damageSources().mobAttack(mob);
            var blast = player.damageSources().explosion(mob, mob);
            var projectile = player.damageSources().arrow(new Arrow(h.getLevel(), mob), mob);
            expect(h, player, punch, 25, 10);
            expect(h, player, blast, 30, 21);
            expect(h, player, player.damageSources().magic(), 10, 10);
            expect(h, mob, mob.damageSources().playerAttack(player), 25, 10);
            close(h, HazmatRegistry.getResistance(player), .825F, "Full Security radiation resistance");
            h.assertTrue(!ArmorUtil.checkForHazmat(player), "Security set incorrectly formed a gas seal");
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            expect(h, player, blast, 30, 30);
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(suit().get(0)));

            var heavy = new ItemStack(ModItems.INSERT_STEEL.get());
            heavy.setDamageValue(heavy.getMaxDamage() - 2);
            var worn = install(h, player, heavy);
            player.setItemSlot(EquipmentSlot.CHEST, worn);
            h.assertTrue(speed(worn) == 1, "Heavy insert did not contribute exactly one movement modifier");
            var radType = h.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ModDamageTypes.RADIATION);
            expect(h, player, new DamageSource(radType), 10, 10);
            expect(h, player, player.damageSources().genericKill(), 12, 12);
            h.assertTrue(ArmorModificationHelper.pryMod(worn, INSERT).getDamageValue() == 998, "Bypassing damage spent an insert charge");
            expect(h, player, projectile, 25, (25 * .95F - 5) * .5F);
            var reloaded = ItemStack.of(worn.save(new CompoundTag()));
            h.assertTrue(ArmorModificationHelper.pryMod(reloaded, INSERT).getDamageValue() == 999 && speed(reloaded) == 1,
                    "Impact wear or movement modifier did not survive save/load");
            player.setItemSlot(EquipmentSlot.CHEST, reloaded);
            expect(h, player, blast, 30, (30 * .75F - 2) * .75F);
            h.assertTrue(ArmorModificationHelper.pryMod(reloaded, INSERT).isEmpty() && speed(reloaded) == 0,
                    "Broken insert or saved speed penalty remained attached");
            expect(h, player, blast, 30, 21);

            Object limbs = firstAid ? Class.forName("ichttt.mods.firstaid.common.util.CommonUtils")
                    .getMethod("getDamageModel", Player.class).invoke(null, player) : null;
            h.assertTrue(!firstAid || limbs != null, "No actual First Aid model in the test");
            float before = limbs == null ? player.getHealth() : ArmorGameTests.totalLimbHealth(limbs);
            player.hurt(punch, 5);
            close(h, limbs == null ? player.getHealth() : ArmorGameTests.totalLimbHealth(limbs), before, "Stopped hit reached the body");
            player.invulnerableTime = 0;
            player.hurt(punch, 13);
            h.assertTrue((limbs == null ? player.getHealth() : ArmorGameTests.totalLimbHealth(limbs)) < before,
                    "Physical damage did not reach the underlying health system");
        } finally {
            player.closeContainer();
            player.discard();
            mob.discard();
        }
        MainRegistry.LOGGER.info("HBM_SECURITY_INSERT_PROTECTION_PASS firstAid={} exactStacking=true savedWear=true speedRemoved=true noGasSeal=true", firstAid);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "internal_insert_hazards")
    public static void poloniumOnlyEmitsWhenInstalledAndEraDoesNotDamageTheWorld(GameTestHelper h) {
        var p = player(h);
        var pos = new BlockPos(3, 1, 3);
        h.setBlock(pos, net.minecraft.world.level.block.Blocks.GLASS);
        try {
            p.tickCount = 220;
            p.getInventory().setItem(0, new ItemStack(ModItems.INSERT_POLONIUM.get()));
            HbmLivingProps.setRadiation(p, 0);
            ArmorInsertItem.tickExposure(p);
            close(h, HbmLivingProps.getRadiation(p), 0, "Loose Polonium insert dose");
            p.setItemSlot(EquipmentSlot.CHEST, install(h, p, new ItemStack(ModItems.INSERT_POLONIUM.get())));
            ArmorInsertItem.tickExposure(p);
            var settings = ModClothConfig.get();
            boolean enabled = settings.enableRadiation;
            close(h, HbmLivingProps.getRadiation(p), enabled ? 100 : 0, "Worn internal dose with server toggle");
            try {
                settings.enableRadiation = false;
                ArmorInsertItem.tickExposure(p);
            } finally {
                settings.enableRadiation = enabled;
            }
            close(h, HbmLivingProps.getRadiation(p), enabled ? 100 : 0, "Disabled radiation silently added persistent dose");
            ArmorModificationHelper.applyMod(p.getItemBySlot(EquipmentSlot.CHEST), new ItemStack(ModItems.INSERT_ERA.get()));
            ArmorInsertItem.tickExposure(p);
            close(h, HbmLivingProps.getRadiation(p), enabled ? 100 : 0, "Polonium emitted after replacement");
            expect(h, p, p.damageSources().explosion(null, null), 16, 2);
            h.assertTrue(h.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.GLASS)
                    && ArmorModificationHelper.pryMod(p.getItemBySlot(EquipmentSlot.CHEST), INSERT).getDamageValue() == 1,
                    "ERA did not spend precisely one use or changed terrain");
            var gear = new ItemStack(suit().get(1));
            p.setItemSlot(EquipmentSlot.CHEST, gear);
            var profiles = new java.util.ArrayList<>(insertRecipes());
            profiles.add(ModItems.INSERT_DOXIUM.get());
            float[] arrows = {.90F,.85F,.76F,.675F,.95F,.765F,.90F,.60F,.5F,.01F,5F};
            float[] blasts = {1F,1F,.95F,.90F,.75F,.45F,.855F,.28F,.125F,.01F,5F};
            for (int i = 0; i < profiles.size(); i++) {
                var item = profiles.get(i);
                ArmorModificationHelper.applyMod(gear, new ItemStack(item));
                expect(h, p, p.damageSources().arrow(new Arrow(h.getLevel(), p), p), 20, 20 * arrows[i]);
                expect(h, p, p.damageSources().explosion(null, null), 20, 20 * blasts[i]);
                h.assertTrue(ArmorModificationHelper.pryMod(gear, INSERT).getDamageValue() == 2, "Bad use count for " + item);
            }
        } finally { p.closeContainer(); p.discard(); }
        MainRegistry.LOGGER.info("HBM_INSERT_HAZARDS_PASS wornOnly=true serverToggle=true harmlessEraCue=true");
        h.succeed();
    }

    private static ServerPlayer player(GameTestHelper h) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        player.setGameMode(GameType.SURVIVAL);
        CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(player);
        return player;
    }

    private static ItemStack install(GameTestHelper h, ServerPlayer player, ItemStack insert) {
        var expected = insert.getItem();
        int expectedWear = insert.getDamageValue();
        var table = ProtectiveEquipmentGameTests.openTable(h, player);
        ProtectiveEquipmentGameTests.place(h, player, table, ArmorTableMenu.SLOT_ARMOR_IN, new ItemStack(suit().get(0)));
        h.assertTrue(!table.getSlot(INSERT).mayPlace(insert), "Insert fits the helmet");
        table.clicked(ArmorTableMenu.SLOT_ARMOR_IN, 0, ClickType.PICKUP, player);
        table.setCarried(ItemStack.EMPTY);
        ProtectiveEquipmentGameTests.place(h, player, table, ArmorTableMenu.SLOT_ARMOR_IN, new ItemStack(suit().get(1)));
        ProtectiveEquipmentGameTests.place(h, player, table, INSERT, insert);
        table.clicked(ArmorTableMenu.SLOT_ARMOR_IN, 0, ClickType.PICKUP, player);
        var chest = table.getCarried();
        table.setCarried(ItemStack.EMPTY);
        player.closeContainer();
        var installed = ArmorModificationHelper.pryMod(chest, INSERT);
        h.assertTrue(installed.is(expected) && installed.getDamageValue() == expectedWear, "Insert did not attach via table: " + installed);
        return chest;
    }

    private static long speed(ItemStack stack) {
        return stack.getAttributeModifiers(EquipmentSlot.CHEST).get(Attributes.MOVEMENT_SPEED).stream()
                .filter(mod -> mod.getName().equals("HBM armor insert speed")).count();
    }

    private static ItemStack metal(ModIngots metal) { return new ItemStack(ModItems.getIngot(metal).get()); }
    private static ItemStack panel(GameTestHelper h, Item out, ItemStack core, ItemStack tape, ItemStack plates) {
        return craft(h, out, grid(new String[]{"DPD", "PSP", "DPD"}, Map.of('D', tape, 'P', plates, 'S', core)));
    }
    private static ItemStack craft(GameTestHelper h, Item output, List<ItemStack> bill) {
        var stack = WatzProgressionGameTests.craft(h, "armor/" + BuiltInRegistries.ITEM.getKey(output).getPath(), bill);
        h.assertTrue(stack.is(output), "Wrong armor recipe output: " + output);
        return stack;
    }
    private static ItemStack makeKevlar(GameTestHelper h) {
        var pos = new BlockPos(4, 2, 4);
        h.setBlock(pos, ModBlocks.CHEMICAL_PLANT.get());
        var plant = (MachineChemicalPlantBlockEntity) h.getBlockEntity(pos);
        var key = RefStrings.resourceLocation("chemplant/chem_kevlar");
        var recipe = (ChemicalPlantRecipe) h.getLevel().getRecipeManager().byKey(key).orElseThrow();
        h.assertTrue(plant.trySetSelectedRecipe(key), "Chemical Plant did not select Kevlar");
        var fluids = plant.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var power = plant.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for (var input : recipe.getFluidInputs()) {
            var stack = new FluidStack(BuiltInRegistries.FLUID.get(input.fluidId()), 3 * input.amount());
            h.assertTrue(fluids.fill(stack, IFluidHandler.FluidAction.EXECUTE) == stack.getAmount(), "Chemical Plant refused Kevlar feed");
        }
        for (int i = 0; i < 3 * recipe.getDuration(); i++) {
            h.assertTrue(power.receiveEnergy(recipe.getPowerConsumption(), false) == recipe.getPowerConsumption(), "Kevlar run refused FE");
            MachineChemicalPlantBlockEntity.tick(h.getLevel(), plant.getBlockPos(), plant.getBlockState(), plant);
        }
        var result = plant.getInventory().extractItem(7, 12, false);
        h.assertTrue(result.is(ModItems.PLATE_KEVLAR.get()) && result.getCount() == 12 && plant.getEnergyStored() == 0,
                "Powered Kevlar run did not produce twelve paid plates");
        for (var input : plant.getInputTanks()) h.assertTrue(input.getFill() == 0, "Kevlar fluid invoice was not fully consumed");
        return result;
    }
}
