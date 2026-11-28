package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.AnvilBlockEntity;
import com.hbm_m.blockentity.machines.BlastFurnaceBlockEntity;
import com.hbm_m.blockentity.machines.MachineBatteryBlockEntity;
import com.hbm_m.damagesource.ModDamageSources;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.ModItemAliases;
import com.hbm_m.item.protection.PaABattleHazmat;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.item.protection.RespiratorFilterItem.Protection;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.CreativeModeTabEventHandler;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ModArmorFSB;
import com.hbm_m.powerarmor.HEVArmor;
import com.hbm_m.powerarmor.ModPowerArmorItem;
import com.hbm_m.powerarmor.PowerArmorHandlers;
import com.hbm_m.powerarmor.resist.DamageResistanceHandler;
import com.hbm_m.util.ContaminationUtil;
import com.hbm_m.util.ContaminationUtil.ContaminationType;
import com.hbm_m.util.ContaminationUtil.HazardType;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class ArmorGameTests {
    private static final List<String> POWERED_SETS = List.of("t51", "ajr", "ajro", "dnt");
    private static final String[] PARTS = {"helmet", "chestplate", "leggings", "boots"};
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int[] PAA_DEFENSE = {3, 8, 6, 3};
    private static final int[] PAA_DURABILITY = {825, 1200, 1125, 975};
    private static final double[] PAA_SHIELDING = {.34, .68, .51, .17};

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "armor_progression")
    public static void redEnergyCellCraftsWithoutFreeCharge(GameTestHelper h) {
        ItemStack cell = craft(h, "battery_red_cell", Map.of('C', Items.COPPER_INGOT, 'R', Items.REDSTONE,
                'L', ModItems.PLATE_LEAD.get(), 'S', ModItems.SULFUR.get()), "CRC", "LSL", "CRC");
        h.assertTrue(cell.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).getEnergyStored() == 0,
                "New cells must not create free energy");
        h.succeed();
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "armor_progression")
    public static void completePaAAndHazmatUpgradesCraftAndEquip(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, ModBlocks.BLAST_FURNACE.get());
        var furnace = (BlastFurnaceBlockEntity) h.getBlockEntity(pos);
        var inventory = furnace.getInventory();
        int battleSuitPlateCount = 23;
        inventory.setStackInSlot(0, new ItemStack(Items.LAVA_BUCKET));
        inventory.setStackInSlot(1, new ItemStack(Items.GOLD_INGOT, battleSuitPlateCount));
        inventory.setStackInSlot(2, new ItemStack(ModItems.PLATE_MIXED.get(), battleSuitPlateCount));
        for (int tick = 0; tick < 400 * battleSuitPlateCount; tick++) {
            furnace.tick(h.getLevel(), furnace.getBlockPos(), furnace.getBlockState());
        }
        var plates = inventory.getStackInSlot(3);
        h.assertTrue(plates.is(ModItems.PLATE_PAA.get()) && plates.getCount() == battleSuitPlateCount
                        && inventory.getStackInSlot(1).isEmpty() && inventory.getStackInSlot(2).isEmpty(),
                "The blast furnace did not consume both materials and make enough PaA plate for the full suit");

        var rubber = ModItems.getIngot(ModIngots.RUBBER).get();
        var cladding = craft(h, "cladding_lead", Map.of('L', ModItems.PLATE_LEAD.get(), 'T', ModItems.DUCTTAPE.get(),
                'R', rubber), " L ", "TRT", " L ");
        var tank = craft(h, "gas_empty", Map.of('C', ModItems.PIPE_COPPER.get(), 'S', ModItems.PLATE_STEEL.get()),
                " C ", "S S", "SSS");
        var redCloth = craft(h, "hazmat_cloth_red", Map.of('C', ModItems.HAZMAT_CLOTH.get(), 'R', Items.REDSTONE), "C", "R", "C");
        var greyCloth = craft(h, "hazmat_cloth_grey", Map.of('I', ModItems.PLATE_IRON.get(), 'L', ModItems.PLATE_LEAD.get(),
                'R', rubber, 'C', redCloth.getItem()), " I ", "RCR", " L ");
        String[][] paaPatterns = {{"PPP", "GPG", " I "}, {"P P", "PPP", "PPP"}, {"PPP", "P P", "P P"}, {"P P", "P P"}};
        String[][] hazmatPatterns = {{"PPP", "GPG", "PIP"}, {"P P", "PPP", "PPP"}, {"PPP", "P P", "P P"}, {"P P", "P P"}};
        String[] hazmatParts = {"helmet", "plate", "legs", "boots"};
        String[][] liquidatorPatterns = {{"RRR", "CHC", "RRR"}, {"RCR", "THT", "RCR"}, {"RRR", "CHC", "R R"}, {"RCR", "RHR"}};
        var wearer = player(h);
        try {
            for (int i = 0; i < PARTS.length; i++) {
                var piece = craft(h, "paa_" + PARTS[i], Map.of('P', plates.getItem(), 'G', Items.GLASS_PANE,
                        'I', ModItems.PLATE_IRON.get()), paaPatterns[i]);
                checkAndEquip(h, wearer, piece, SLOTS[i]);
                verifyPaAPiece(h, piece, plates.getItem(), i);
            }
            h.assertTrue(Math.abs(HazmatRegistry.getResistance(wearer) - 1.7F) < 0.0001F,
                    "Crafted full PaA suit did not grant radiation resistance");
            h.assertTrue(com.hbm_m.util.ArmorUtil.checkForHazmat(wearer), "PaA Battle Hazmat must count as PPE");
            h.assertTrue(com.hbm_m.util.ArmorUtil.checkForHaz2(wearer), "Full PaA Battle Hazmat lost its chemical protection");
            verifyBattlePaAExposure(h, wearer);
            h.assertTrue(ModItemAliases.entries().get(id("hazmat_paa_helmet")) == ModItems.PAA_HELMET
                            && ModItemAliases.entries().get(id("hazmat_paa_plate")) == ModItems.PAA_CHESTPLATE
                            && ModItemAliases.entries().get(id("hazmat_paa_legs")) == ModItems.PAA_LEGGINGS
                            && ModItemAliases.entries().get(id("hazmat_paa_boots")) == ModItems.PAA_BOOTS
                            && ModItemAliases.entries().get(id("paa_plate")) == ModItems.PAA_CHESTPLATE
                            && ModItemAliases.entries().get(id("paa_legs")) == ModItems.PAA_LEGGINGS,
                    "Previously published PaA IDs no longer resolve to Battle Hazmat");
            verifyMiningPaA(h, wearer, plates.getItem());
            for (var cloth : List.of(redCloth, greyCloth)) {
                boolean grey = cloth.is(ModItems.HAZMAT_CLOTH_GREY.get());
                for (int i = 0; i < PARTS.length; i++) {
                    var piece = craft(h, "hazmat_" + hazmatParts[i] + (grey ? "_grey" : "_red"),
                            Map.of('P', cloth.getItem(), 'G', Items.GLASS_PANE, 'I', ModItems.PLATE_IRON.get()), hazmatPatterns[i]);
                    checkAndEquip(h, wearer, piece, SLOTS[i]);
                }
                h.assertTrue(Math.abs(com.hbm_m.handler.HazmatRegistry.getResistance(wearer) - (grey ? 2.0F : 1.0F)) < 0.0001F,
                        "Crafted advanced Hazmat suit did not grant the expected radiation resistance");
                h.assertTrue(com.hbm_m.util.ArmorUtil.checkForHazmat(wearer), "Advanced Hazmat isn't recognized as proper PPE");
            }
            for (int i = 0; i < PARTS.length; i++) {
                var base = wearer.getItemBySlot(SLOTS[i]).getItem();
                var piece = craft(h, "liquidator_" + PARTS[i], Map.of('R', rubber, 'C', cladding.getItem(),
                        'H', base, 'T', tank.getItem()), liquidatorPatterns[i]);
                checkAndEquip(h, wearer, piece, SLOTS[i]);
            }
            h.assertTrue(Math.abs(com.hbm_m.handler.HazmatRegistry.getResistance(wearer) - 2.4F) < 0.0001F,
                    "Crafted full Liquidator suit did not grant radiation resistance");
        } finally { wearer.discard(); }
        MainRegistry.LOGGER.info("HBM_PAA_SETS_PASS battlePieces=4 miningPieces=3 furnacePlates=23 matchingSeal=true legacyDefense=true legacyDurability=true miningShielding=true");
        h.succeed();
    }

    private static void verifyBattlePaAExposure(GameTestHelper h, ServerPlayer wearer) {
        h.assertTrue(PaABattleHazmat.missingPieces(wearer).isEmpty(), "Completed Battle Hazmat reported missing armor");
        for (int i = 0; i < SLOTS.length; i++) {
            var piece = wearer.getItemBySlot(SLOTS[i]);
            wearer.setItemSlot(SLOTS[i], ItemStack.EMPTY);
            h.assertTrue(PaABattleHazmat.missingPieces(wearer).equals(List.of(PaABattleHazmat.Piece.values()[i]))
                            && !com.hbm_m.util.ArmorUtil.checkForHaz2(wearer),
                    "Battle Hazmat did not identify missing " + SLOTS[i] + " or left the seal active");
            wearer.setItemSlot(SLOTS[i], piece);
        }
        int previousTicks = wearer.tickCount;
        wearer.tickCount = 200; // Test outside the normal join grace period, with a survival-mode player.
        var boots = wearer.getItemBySlot(EquipmentSlot.FEET);
        float initialDose = HbmLivingProps.getRadiation(wearer);
        h.assertFalse(ContaminationUtil.contaminate(wearer, HazardType.RADIATION, ContaminationType.HAZMAT2, 10),
                "A completed Battle Hazmat set did not stop severe contamination");
        h.assertTrue(HbmLivingProps.getRadiation(wearer) == initialDose, "Completed suit took a dose through the seal");
        wearer.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        h.assertTrue(ContaminationUtil.contaminate(wearer, HazardType.RADIATION, ContaminationType.HAZMAT2, 10),
                "Removing Battle Hazmat boots did not break the seal");
        wearer.setItemSlot(EquipmentSlot.FEET, boots);
        HbmLivingProps.setRadiation(wearer, initialDose);
        HbmLivingProps.setRadEnv(wearer, 0F);
        wearer.tickCount = previousTicks;
    }

    private static void verifyPaAPiece(GameTestHelper h, ItemStack piece, Item plate, int index) {
        var armor = (ArmorItem) piece.getItem();
        h.assertTrue(armor.getDefense() == PAA_DEFENSE[index] && piece.getMaxDamage() == PAA_DURABILITY[index],
                "Wrong legacy PaA defense or durability in " + SLOTS[index]);
        h.assertTrue(Math.abs(HazmatRegistry.getResistance(piece) - PAA_SHIELDING[index]) < 0.0001,
                "Missing per-piece PaA radiation shielding in " + SLOTS[index]);
        h.assertTrue(armor.isValidRepairItem(piece, new ItemStack(plate)), "PaA armor cannot be repaired with PaA plate");
    }

    private static void verifyMiningPaA(GameTestHelper h, ServerPlayer wearer, Item plate) {
        String[][] miningPatterns = {{"P P", "RPR", "PRP"}, {"PPP", "R R", "P P"}, {"P P", "R R"}};
        var creativeEntries = new ArrayList<Item>();
        CreativeModeTabEventHandler.populateCombatTab((stack, visibility) -> creativeEntries.add(stack.getItem()));
        for (String part : PARTS) {
            var battleItem = BuiltInRegistries.ITEM.get(id("paa_" + part));
            h.assertTrue(creativeEntries.stream().filter(battleItem::equals).count() == 1,
                    "Battle Hazmat piece missing or duplicated in Combat: " + part);
        }
        for (int i = 0; i < miningPatterns.length; i++) {
            var piece = craft(h, "paa_mining_" + PARTS[i + 1],
                    Map.of('P', plate, 'R', ModItems.NEUTRON_REFLECTOR.get()), miningPatterns[i]);
            h.assertTrue(creativeEntries.stream().filter(piece.getItem()::equals).count() == 1,
                    "Mining PaA piece missing or duplicated in Combat: " + piece);
            checkAndEquip(h, wearer, piece, SLOTS[i + 1]);
            verifyPaAPiece(h, piece, plate, i + 1);
        }
        h.assertFalse(com.hbm_m.util.ArmorUtil.checkForHazmat(wearer),
                "Mining armor was incorrectly counted as a suit even with a Battle Hazmat helmet");
        h.assertFalse(com.hbm_m.util.ArmorUtil.checkForHaz2(wearer), "A mixed PaA set gained a chemical seal");
        h.assertTrue(PaABattleHazmat.missingPieces(wearer).equals(List.of(PaABattleHazmat.Piece.CHESTPLATE,
                        PaABattleHazmat.Piece.LEGGINGS, PaABattleHazmat.Piece.BOOTS)),
                "Mining pieces incorrectly counted toward the Battle Hazmat seal");
        wearer.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        h.assertTrue(Math.abs(HazmatRegistry.getResistance(wearer) - 1.36F) < 0.0001F,
                "The helmetless PaA mining set lost its passive radiation shielding");
        var boots = wearer.getItemBySlot(EquipmentSlot.FEET);
        var chest = wearer.getItemBySlot(EquipmentSlot.CHEST);
        wearer.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.PAA_BOOTS.get()));
        ((ArmorItem) chest.getItem()).onArmorTick(chest, h.getLevel(), wearer);
        h.assertFalse(wearer.hasEffect(MobEffects.DIG_SPEED), "A mixed PaA set grants mining Haste");
        wearer.setItemSlot(EquipmentSlot.FEET, boots);
        ((ArmorItem) chest.getItem()).onArmorTick(chest, h.getLevel(), wearer);
        var haste = wearer.getEffect(MobEffects.DIG_SPEED);
        h.assertTrue(haste != null && haste.getAmplifier() == 0, "Helmetless PaA set does not grant Haste I");
        wearer.removeEffect(MobEffects.DIG_SPEED);
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "armor_progression")
    public static void liquidatorWeightAndKnockbackArePerWornPiece(GameTestHelper h) {
        var pieces = List.of(ModItems.LIQUIDATOR_HELMET.get(), ModItems.LIQUIDATOR_CHESTPLATE.get(),
                ModItems.LIQUIDATOR_LEGGINGS.get(), ModItems.LIQUIDATOR_BOOTS.get());
        var ids = new java.util.HashSet<java.util.UUID>();
        for (int i = 0; i < pieces.size(); i++) {
            var stack = new ItemStack(pieces.get(i));
            var worn = stack.getAttributeModifiers(SLOTS[i]);
            var weight = worn.get(Attributes.MOVEMENT_SPEED);
            h.assertTrue(weight.size() == 1 && weight.iterator().next().getAmount() == -.10
                            && weight.iterator().next().getOperation() == AttributeModifier.Operation.MULTIPLY_BASE
                            && ids.add(weight.iterator().next().getId()),
                    "Missing or overlapping Liquidator weight modifier in " + SLOTS[i]);
            h.assertTrue(worn.get(Attributes.KNOCKBACK_RESISTANCE).stream().mapToDouble(AttributeModifier::getAmount).sum() == 1.0
                            && worn.get(Attributes.ARMOR).size() == 1 && stack.getMaxDamage() >= 8_250,
                    "Liquidator lost its original bracing, physical armor or durability");
            h.assertTrue(stack.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.MOVEMENT_SPEED).isEmpty(),
                    "A carried Liquidator piece slowed the player");
        }
        MainRegistry.LOGGER.info("HBM_LIQUIDATOR_ATTRIBUTES_PASS wornOnly=true weightPerPiece=true bracing=true");
        h.succeed();
    }

    private static void checkAndEquip(GameTestHelper h, Player player, ItemStack stack, EquipmentSlot slot) {
        h.assertTrue(stack.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == slot,
                "Crafted " + stack + " is not wearable in " + slot);
        player.setItemSlot(slot, stack);
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "armor_progression")
    public static void hevUsesActualAnvilAndCraftingAndPaysForPower(GameTestHelper h) {
        var wearer = player(h);
        var recipes = List.of("hev_helmet", "hev_plate", "hev_legs", "hev_boots");
        var base = List.of(ModItems.TITANIUM_HELMET.get(), ModItems.TITANIUM_CHESTPLATE.get(),
                ModItems.TITANIUM_LEGGINGS.get(), ModItems.TITANIUM_BOOTS.get());
        String[][] patterns = {{"PPC", "PBP", "IFI"}, {"MPM", "IBI", "PPP"},
                {"MPM", "IBI", "P P"}, {"P P", "PBP"}};
        try {
            var inventory = wearer.getInventory();
            inventory.setItem(0, new ItemStack(ModItems.PLATE_DURA_STEEL.get(), 60));
            inventory.setItem(1, new ItemStack(ModItems.PLATE_ARMOR_TITANIUM.get(), 15));
            inventory.setItem(2, new ItemStack(ModItems.WIRE_TUNGSTEN.get(), 64));
            inventory.setItem(3, new ItemStack(ModItems.WIRE_TUNGSTEN.get(), 56));
            var at = new BlockPos(2, 1, 1);
            h.setBlock(at, ModBlocks.ANVIL_DESH.get());
            var low = (AnvilBlockEntity) h.getBlockEntity(at);
            var id = id("anvil/nuclear/craft_plate_armor_hev");
            low.setSelectedRecipeId(id);
            var billBefore = inventory.save(new net.minecraft.nbt.ListTag());
            h.assertTrue(!low.craft(wearer, true) && billBefore.equals(inventory.save(new net.minecraft.nbt.ListTag())),
                    "Tier-three anvil consumed HEV inputs or produced tier-four plating");
            h.setBlock(at, Blocks.AIR);
            h.setBlock(at, ModBlocks.ANVIL_SATURNITE.get());
            var anvil = (AnvilBlockEntity) h.getBlockEntity(at);
            anvil.setSelectedRecipeId(id);
            h.assertTrue(anvil.craft(wearer, true), "Higher-tier anvil rejected the counted HEV bill");
            int plates = 0;
            for (var stack : inventory.items) {
                if (stack.is(ModItems.PLATE_ARMOR_HEV.get())) plates += stack.getCount();
                else h.assertTrue(stack.isEmpty(), "Anvil did not consume the full construction bill");
            }
            h.assertTrue(plates == 15, "Anvil gave the wrong number of HEV plates");
            var polymer = ModItems.getIngot(ModIngots.POLYMER).get();
            for (int i = 0; i < recipes.size(); i++) {
                var stack = craft(h, recipes.get(i), Map.of('P', ModItems.PLATE_ARMOR_HEV.get(), 'B', base.get(i),
                        'I', polymer, 'C', ModItems.ANALOG_CIRCUIT.get(), 'F', ModItems.GAS_MASK_FILTER.get(),
                        'M', ModItems.MOTOR_DESH.get()), patterns[i]);
                var armor = (HEVArmor) stack.getItem();
                h.assertTrue(stack.getMaxStackSize() == 1 && armor.getDefense() > 0
                                && armor.getCharge(stack) == 0 && armor.getMaxCharge(stack) == 1_000_000,
                        "Crafted armor is stackable, powerless, or creates charge");
                var fe = stack.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
                h.assertTrue(fe.receiveEnergy(40_000, true) == 10_000 && armor.getCharge(stack) == 0
                                && fe.receiveEnergy(40_000, false) == 10_000 && !fe.canExtract(),
                        "HEV FE rate, simulation, or extraction is wrong");
                var loaded = ItemStack.of(stack.save(new CompoundTag()));
                h.assertTrue(armor.getCharge(loaded) == 10_000, "HEV lost charge on save");
                checkAndEquip(h, wearer, loaded, SLOTS[i]);
            }
            h.assertTrue(HEVArmor.hasPoweredSeal(wearer) && HEVArmor.wearsFullSuit(wearer)
                            && Math.abs(com.hbm_m.handler.HazmatRegistry.getResistance(wearer) - 2.3f) < 0.001f
                            && RespiratorItem.blockExposure(wearer, Protection.LUNG_GAS)
                            && RespiratorItem.blockGlare(wearer),
                    "Charged suit lacks legacy PPE protection");
            ItemStack chest = wearer.getItemBySlot(EquipmentSlot.CHEST);
            var armor = (HEVArmor) chest.getItem();
            armor.onArmorTick(chest, h.getLevel(), wearer);
            h.assertTrue(wearer.getEffect(MobEffects.MOVEMENT_SPEED) != null
                            && wearer.getEffect(MobEffects.MOVEMENT_SPEED).getAmplifier() == 1
                            && wearer.hasEffect(MobEffects.JUMP) && armor.getCharge(chest) == 10_000,
                    "Legacy powered movement bonus missing or drains while idle");
            PowerArmorHandlers.onLivingHurt(new LivingHurtEvent(wearer, wearer.damageSources().mobAttack(wearer), 4));
            h.assertTrue(armor.getCharge(chest) == 7500, "A four-point hit did not cost 2500 HE");
            ItemStack boots = wearer.getItemBySlot(EquipmentSlot.FEET);
            ((HEVArmor) boots.getItem()).setCharge(boots, 0);
            h.assertTrue(HEVArmor.wearsFullSuit(wearer) && !HEVArmor.hasPoweredSeal(wearer)
                            && !RespiratorItem.blockExposure(wearer, Protection.LUNG_GAS),
                    "Empty cell did not disable the seal");
            var batteryAt = new BlockPos(2, 1, 2);
            h.setBlock(batteryAt, ModBlocks.MACHINE_BATTERY.get());
            var battery = (MachineBatteryBlockEntity) h.getBlockEntity(batteryAt);
            battery.setEnergyStored(20_000);
            wearer.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            battery.getInventory().setStackInSlot(1, boots);
            MachineBatteryBlockEntity.tick(h.getLevel(), battery.getBlockPos(), battery.getBlockState(), battery);
            var charged = battery.getInventory().getStackInSlot(1);
            battery.getInventory().setStackInSlot(1, ItemStack.EMPTY);
            var fromMachine = ((HEVArmor) charged.getItem()).getCharge(charged);
            wearer.setItemSlot(EquipmentSlot.FEET, charged);
            h.assertTrue(fromMachine > 0 && fromMachine + battery.getEnergyStored() == 20_000
                            && HEVArmor.hasPoweredSeal(wearer), "HBM battery did not charge boots and restore the seal");
        } finally {
            wearer.discard();
        }
        MainRegistry.LOGGER.info("HBM_HEV_PROGRESSION_PASS anvil=true actualFourRecipes=true powerSave=true seal=true actualCharger=true");
        h.succeed();
    }

    private static ItemStack craft(GameTestHelper h, String output, Map<Character, ? extends ItemLike> keys, String... pattern) {
        var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 3, 3);
        for (int y = 0; y < pattern.length; y++) for (int x = 0; x < pattern[y].length(); x++) {
            char key = pattern[y].charAt(x);
            if (key != ' ') grid.setItem(y * 3 + x, new ItemStack(keys.get(key)));
        }
        var level = h.getLevel();
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow(
                () -> new AssertionError("No crafting table match for " + output));
        h.assertTrue(recipe.getId().equals(id("armor/" + output)), "Grid matched the wrong recipe: " + recipe.getId());
        var result = recipe.assemble(grid, level.registryAccess());
        h.assertTrue(result.is(BuiltInRegistries.ITEM.get(id(output))) && !result.isEmpty(), "Wrong output: " + output);
        return result;
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void powerArmorRecipesChargeAndSavesAreUsable(GameTestHelper helper) {
        for (String set : POWERED_SETS) for (String part : PARTS) {
            var id = id(set + "_" + part);
            ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(id));
            var armor = (ModPowerArmorItem) stack.getItem();
            var recipe = helper.getLevel().getRecipeManager().byKey(id("armor/" + id.getPath())).orElseThrow();
            helper.assertFalse(recipe.isIncomplete(), "Armor recipe has missing ingredients: " + id);
            helper.assertTrue(recipe.getResultItem(helper.getLevel().registryAccess()).is(stack.getItem()), "Wrong armor recipe output");
            var energy = stack.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            helper.assertTrue(energy.getEnergyStored() == 0, "New armor created free energy: " + id);
            CompoundTag before = stack.save(new CompoundTag());
            helper.assertTrue(energy.receiveEnergy(1000, true) == 1000, "Armor cannot simulate FE charging");
            helper.assertTrue(before.equals(stack.save(new CompoundTag())), "FE simulation mutated armor NBT");
            helper.assertTrue(energy.receiveEnergy(1000, false) == 1000 && armor.getCharge(stack) == 1000, "FE and armor charge disagree");
            helper.assertTrue(!energy.canExtract() && energy.extractEnergy(1000, false) == 0, "Armor acts as a free battery source");
            ItemStack restored = ItemStack.of(stack.save(new CompoundTag()));
            helper.assertTrue(armor.getCharge(restored) == 1000, "Armor charge lost on save/reload");
            armor.chargeBattery(stack, Long.MAX_VALUE);
            helper.assertTrue(armor.getCharge(stack) == armor.getMaxCharge(stack), "Charge overflow");
            armor.dischargeBattery(stack, -10);
            helper.assertTrue(armor.getCharge(stack) == armor.getMaxCharge(stack), "Negative extraction minted energy");
            armor.setCharge(stack, -1);
            helper.assertTrue(armor.getCharge(stack) == 0, "Negative saved charge");
            helper.assertTrue(armor.getDefense() > 0, "Physical armor is misreported as zero defense");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100, batch = "armor_charging")
    public static void powerArmorChargesInRealHbmBattery(GameTestHelper helper) {
        // Isolated batch: other tests intentionally explode/EMP the test grid.
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.MACHINE_BATTERY.get());
        var battery = (MachineBatteryBlockEntity) helper.getBlockEntity(pos);
        ItemStack chest = new ItemStack(ModItems.T51_CHESTPLATE.get());
        battery.setEnergyStored(100_000);
        // Slot 0 charges the battery block FROM an item; slot 1 charges the item.
        battery.getInventory().setStackInSlot(1, chest);
        helper.succeedWhen(() -> {
            helper.assertTrue(((ModPowerArmorItem) chest.getItem()).getCharge(chest) > 0,
                    "HBM charger did not charge power armor: energy=" + battery.getEnergyStored()
                            + ", capacity=" + battery.getMaxEnergyStored() + ", rate=" + battery.getProvideSpeed()
                            + ", sameBE=" + (helper.getBlockEntity(pos) == battery)
                            + ", inventory=" + battery.getInventory().getStackInSlot(1));
            helper.assertTrue(battery.getEnergyStored() < 100_000, "Charging duplicated energy");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void allPowerSetsRequireMatchingChargedPiecesImmediately(GameTestHelper helper) {
        var player = player(helper);
        try {
            for (String set : POWERED_SETS) {
                equip(player, set, 100_000);
                helper.assertTrue(ModArmorFSB.hasFSBArmor(player), "Charged full set is disabled: " + set);
                helper.assertTrue(DamageResistanceHandler.calculateDamage(player, player.damageSources().generic(), 20, 0, 0) < 20,
                        "Missing registered resistance: " + set);
                var boots = player.getItemBySlot(EquipmentSlot.FEET);
                ((ModPowerArmorItem) boots.getItem()).setCharge(boots, 0);
                helper.assertFalse(ModArmorFSB.hasFSBArmor(player), "Discharged set kept cached protection: " + set);
                helper.assertTrue(DamageResistanceHandler.calculateDamage(player, player.damageSources().generic(), 20, 0, 0) == 20,
                        "Discharged set kept powered resistance");
            }
            equip(player, "ajr", 100_000);
            ItemStack otherChassis = new ItemStack(ModItems.T51_BOOTS.get());
            ((ModPowerArmorItem) otherChassis.getItem()).setCharge(otherChassis, 100_000);
            player.setItemSlot(EquipmentSlot.FEET, otherChassis);
            helper.assertFalse(ModArmorFSB.hasFSBArmor(player), "Mismatched powered chassis activated bonuses");
        } finally { player.discard(); }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void armorDamageIsHitLocalAndHonorsBypassingSources(GameTestHelper helper) {
        var player = player(helper);
        var attacker = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        try {
            equip(player, "t51", 100_000);
            var event = new LivingHurtEvent(player, player.damageSources().mobAttack(attacker), 10);
            PowerArmorHandlers.onLivingHurt(event);
            helper.assertTrue(Math.abs(event.getAmount() - 6.8F) < 0.001, "Armor ignored this hit's actual amount");
            var chest = player.getItemBySlot(EquipmentSlot.CHEST);
            helper.assertTrue(((ModPowerArmorItem) chest.getItem()).getCharge(chest) == 97_000, "Impact energy was not charged once");
            var radiation = new LivingHurtEvent(player, ModDamageSources.radiation(helper.getLevel()), 3);
            PowerArmorHandlers.onLivingHurt(radiation);
            helper.assertTrue(radiation.getAmount() == 3, "Armor reused previous damage or blocked accumulated radiation dose");
            helper.assertTrue(((ModPowerArmorItem) chest.getItem()).getCharge(chest) == 97_000, "Bypassing damage drained shields");
        } finally { attacker.discard(); player.discard(); }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void poweredFallProtectionAndAllRadiationPlatingArePresent(GameTestHelper helper) {
        var player = player(helper);
        try {
            for (String set : POWERED_SETS) {
                equip(player, set, 100_000);
                helper.assertTrue(com.hbm_m.handler.HazmatRegistry.getResistance(player) >= 1,
                        "Power armor radiation plating missing: " + set);
                var fall = new LivingFallEvent(player, 8, 1);
                PowerArmorHandlers.onLivingFall(fall);
                helper.assertTrue(fall.isCanceled(), "Charged set lost powered fall protection: " + set);
                var boots = player.getItemBySlot(EquipmentSlot.FEET);
                ((ModPowerArmorItem) boots.getItem()).setCharge(boots, 0);
                var emptyFall = new LivingFallEvent(player, 8, 1);
                PowerArmorHandlers.onLivingFall(emptyFall);
                helper.assertFalse(emptyFall.isCanceled(), "Empty set provided free powered fall immunity: " + set);
            }
        } finally { player.discard(); }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void firstAidDistributesOnlyTheReducedHitToActualLimbModel(GameTestHelper helper) {
        if (!Boolean.getBoolean("hbm_m.expectFirstAid")) { helper.succeed(); return; }
        helper.assertTrue(ModList.get().isLoaded("firstaid"), "Requested First Aid runtime missing");
        var player = player(helper);
        var attacker = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        try {
            Object model = Class.forName("ichttt.mods.firstaid.common.util.CommonUtils")
                    .getMethod("getDamageModel", net.minecraft.world.entity.player.Player.class).invoke(null, player);
            helper.assertTrue(model != null, "First Aid did not attach a real limb model");
            float before = totalLimbHealth(model);
            equip(player, "t51", 100_000);
            var blocked = new LivingHurtEvent(player, player.damageSources().mobAttack(attacker), 2);
            MinecraftForge.EVENT_BUS.post(blocked);
            helper.assertTrue(blocked.isCanceled(), "First Aid did not consume the damage event");
            helper.assertTrue(totalLimbHealth(model) == before, "First Aid saw damage before HBM's protection");
            for (EquipmentSlot slot : SLOTS) player.setItemSlot(slot, ItemStack.EMPTY);
            var bare = new LivingHurtEvent(player, player.damageSources().mobAttack(attacker), 1);
            MinecraftForge.EVENT_BUS.post(bare);
            helper.assertTrue(totalLimbHealth(model) < before, "First Aid limb damage was disabled or stale armor protection leaked");
            helper.assertTrue(player.isAlive(), "Nonlethal compatibility test killed the player");
        } catch (ReflectiveOperationException error) {
            throw new AssertionError("Installed First Aid API could not be exercised", error);
        } finally { attacker.discard(); player.discard(); }
        helper.succeed();
    }

    static float totalLimbHealth(Object model) throws ReflectiveOperationException {
        float total = 0;
        for (String part : List.of("HEAD", "BODY", "LEFT_ARM", "RIGHT_ARM", "LEFT_LEG", "RIGHT_LEG", "LEFT_FOOT", "RIGHT_FOOT")) {
            Object limb = model.getClass().getField(part).get(model);
            total += limb.getClass().getField("currentHealth").getFloat(limb);
        }
        return total;
    }

    /** First Aid's vanilla health bar is derived and can be rescaled without injuring a limb. */
    static float measuredHealth(ServerPlayer player) {
        if (!ModList.get().isLoaded("firstaid")) return player.getHealth();
        try {
            var model = Class.forName("ichttt.mods.firstaid.common.util.CommonUtils")
                    .getMethod("getDamageModel", Player.class).invoke(null, player);
            if (model == null) throw new AssertionError("First Aid is loaded but the fixture has no limb model");
            return totalLimbHealth(model);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError("Could not inspect First Aid limb health", error);
        }
    }

    static void assertFirstAidVitalPartsAlive(GameTestHelper helper, ServerPlayer player) {
        try {
            Object model = Class.forName("ichttt.mods.firstaid.common.util.CommonUtils")
                    .getMethod("getDamageModel", net.minecraft.world.entity.player.Player.class).invoke(null, player);
            for (String part : List.of("HEAD", "BODY")) {
                Object limb = model.getClass().getField(part).get(model);
                helper.assertTrue(limb.getClass().getField("currentHealth").getFloat(limb) > 0,
                        "First Aid totem revival left a vital limb dead: " + part);
            }
        } catch (ReflectiveOperationException error) {
            throw new AssertionError("Cannot inspect First Aid revival state", error);
        }
    }

    private static ServerPlayer player(GameTestHelper helper) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(helper, helper.absolutePos(new BlockPos(1, 2, 1)));
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    private static void equip(ServerPlayer player, String set, long charge) {
        for (int i = 0; i < PARTS.length; i++) {
            var stack = new ItemStack(BuiltInRegistries.ITEM.get(id(set + "_" + PARTS[i])));
            ((ModPowerArmorItem) stack.getItem()).setCharge(stack, charge);
            player.setItemSlot(SLOTS[i], stack);
        }
    }

    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("hbm_m", path); }
}
