package com.hbm_m.gametest;

import com.hbm_m.armormod.item.BottledCloudItem;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.AnvilBlockEntity;
import com.hbm_m.blockentity.machines.MachineAssemblerBlockEntity;
import com.hbm_m.damagesource.ModDamageSources;
import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemAssemblyTemplate;
import com.hbm_m.item.material.ItemCastMold;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.BismuthArmor;
import com.hbm_m.powerarmor.PowerArmorHandlers;
import com.hbm_m.powerarmor.SuitDash;
import com.hbm_m.recipe.MoldCastingRecipes;
import com.hbm_m.util.ArmorUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class BismuthArmorGameTests {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] RECIPES = {"bismuth_helmet", "bismuth_chestplate", "bismuth_leggings", "bismuth_boots"};
    private static final String[][] PATTERNS = {{"GPP","P  ","FPP"}, {"RWR","PCP","SFS"}, {"FSF","   ","FSF"}, {"W W","P P"}};

    static List<Item> pieces() {
        return List.of(ModItems.BISMUTH_HELMET.get(), ModItems.BISMUTH_CHESTPLATE.get(),
                ModItems.BISMUTH_LEGGINGS.get(), ModItems.BISMUTH_BOOTS.get());
    }

    static void equip(Player player) {
        for (int index = 0; index < SLOTS.length; index++) player.setItemSlot(SLOTS[index], new ItemStack(pieces().get(index)));
    }

    @GameTest(template = "empty", batch = "bismuth_armor_materials")
    public static void paidCompositePlateAndOriginalFourRecipes(GameTestHelper h) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        var billet = ModItems.BILLET_U238.get();
        var bismuth = ModItems.NUGGET_BISMUTH.get();
        var niobium = ModItems.getPowder(ModIngots.NIOBIUM).get();
        var expected = new ItemStack(ModItems.PLATE_BISMUTH.get());
        try {
            var level = h.getLevel();
            var inventory = player.getInventory();
            inventory.setItem(0, new ItemStack(bismuth, 2));
            inventory.setItem(1, new ItemStack(billet, 2));
            inventory.setItem(2, new ItemStack(niobium));
            var spot = new BlockPos(1, 1, 1);
            var id = RefStrings.resourceLocation("anvil/nuclear/craft_plate_bismuth_composite");
            h.setBlock(spot, ModBlocks.ANVIL_DESH.get());
            var anvil = (AnvilBlockEntity) h.getBlockEntity(spot);
            anvil.setSelectedRecipeId(id);
            var original = inventory.save(new ListTag());
            h.assertTrue(!anvil.craft(player, false) && original.equals(inventory.save(new ListTag())), "Tier-three anvil accepted the composite");
            h.setBlock(spot, ModBlocks.ANVIL_FERROURANIUM.get());
            anvil = (AnvilBlockEntity) h.getBlockEntity(spot);
            anvil.setSelectedRecipeId(id);
            h.assertTrue(anvil.craft(player, false), "Tier-four anvil did not produce the composite plate");
            h.assertTrue(inventory.items.stream().noneMatch(s -> s.is(bismuth) || s.is(billet) || s.is(niobium)),
                    "Anvil did not consume its bill");
            var produced = inventory.items.stream().filter(s -> ItemStack.matches(s, expected)).findFirst().orElseThrow();

            h.setBlock(spot.above(6), ModBlocks.MACHINE_ASSEMBLER.get());
            var assembler = (MachineAssemblerBlockEntity) h.getBlockEntity(spot.above(6));
            var items = assembler.getInventory();
            var template = new ItemStack(ModItems.ASSEMBLY_TEMPLATE.get());
            ItemAssemblyTemplate.writeRecipeOutput(template, expected);
            items.setStackInSlot(4, template);
            items.setStackInSlot(6, new ItemStack(bismuth, 2));
            items.setStackInSlot(7, new ItemStack(billet, 2));
            items.setStackInSlot(8, new ItemStack(niobium));
            var energy = assembler.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            for (int t = 0; t < 200; t++) {
                h.assertTrue(energy.receiveEnergy(100, false) == 100, "Assembler rejected the 100 FE input");
                MachineAssemblerBlockEntity.tick(level, assembler.getBlockPos(), assembler.getBlockState(), assembler);
            }
            h.assertTrue(ItemStack.matches(items.getStackInSlot(5), expected) && assembler.getEnergyStored() == 0
                    && items.getStackInSlot(6).isEmpty() && items.getStackInSlot(7).isEmpty() && items.getStackInSlot(8).isEmpty(),
                    "Assembler did not use the source 20,000 FE recipe");
            for (var type : List.of(ItemCastMold.MoldType.PLATE, ItemCastMold.MoldType.PLATES))
                h.assertTrue(MoldCastingRecipes.getOutput(type, MaterialType.BISMUTH).isEmpty(),
                        "A one-ingot mold bypassed the composite or two-ingot cast recipe");
            h.assertTrue(MoldCastingRecipes.getCost(ItemCastMold.MoldType.PLATE_CAST) == 2000
                    && MoldCastingRecipes.getOutput(ItemCastMold.MoldType.PLATE_CAST, MaterialType.BISMUTH)
                    .is(ModItems.PLATE_CAST_BISMUTH.get()), "Raw cast bismuth lost its own conserved casting route");

            var ingot = ModItems.getIngot(ModIngots.STARMETAL).get();
            var ring = craft(h, "ring_starmetal", Map.of('S', ingot), " S ","S S"," S ");
            h.assertTrue(ring.is(ModItems.RING_STARMETAL.get()), "Original four-ingot ring did not craft");
            var ingredients = Map.of('P', produced.getItem(), 'S', ring.getItem(), 'G', Items.GOLD_INGOT, 'F', ModItems.RAG.get(),
                    'R', ModItems.CRYSTAL_RARE.get(), 'C', ModItems.LASER_CRYSTAL_BISMUTH.get(), 'W', ModItems.WIRE_GOLD.get());
            int[] durability = {1100,1600,1500,1300}, defense = {3,8,6,3};
            for (int i = 0; i < SLOTS.length; i++) {
                var piece = craft(h, RECIPES[i], ingredients, PATTERNS[i]);
                h.assertTrue(piece.getItem() instanceof BismuthArmor armor && piece.is(pieces().get(i))
                        && armor.getDefense() == defense[i] && armor.isValidRepairItem(piece, produced)
                        && piece.getMaxDamage() == durability[i] && !piece.getCapability(ForgeCapabilities.ENERGY).isPresent(),
                        "Incorrect slot, original durability, repair material or unpowered identity: " + SLOTS[i]);
            }
        } finally { player.discard(); }
        MainRegistry.LOGGER.info("HBM_BISMUTH_RECIPES_PASS assembled20k=true tierFour=true compositeNotCast=true originalPieces=4 noEnergy=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bismuth_armor_protection")
    public static void matchingUnpoweredArmorProvidesLegacyBuffsAndResistances(GameTestHelper h) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        var attacker = h.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        try {
            player.setGameMode(GameType.SURVIVAL);
            equip(player);
            var chest = player.getItemBySlot(EquipmentSlot.CHEST);
            var armor = (BismuthArmor) chest.getItem();
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0));
            armor.onArmorTick(chest, h.getLevel(), player);
            h.assertTrue(player.getEffect(MobEffects.MOVEMENT_SPEED).getAmplifier() == 6
                    && player.getEffect(MobEffects.JUMP).getAmplifier() == 6
                    && player.getEffect(MobEffects.REGENERATION).getAmplifier() == 1
                    && player.getEffect(MobEffects.NIGHT_VISION).getDuration() == 600, "Wrong matching-set potion strengths or overwritten external potion");
            var sources = player.damageSources();
            checkDamage(h, player, sources.mobAttack(attacker), 6.8F);
            checkDamage(h, player, sources.onFire(), 2.5F);
            checkDamage(h, player, sources.explosion(attacker, attacker), 3.75F);
            checkDamage(h, player, ModDamageSources.radiation(h.getLevel()), 10F);
            h.assertTrue(!ArmorUtil.checkForHazmat(player) && HazmatRegistry.getResistance(player) == 0,
                    "Bismuth is not a sealed hazmat suit or a source of radiation shielding");
            var fall = new LivingFallEvent(player, 12, 1);
            MinecraftForge.EVENT_BUS.post(fall);
            h.assertTrue(fall.isCanceled(), "Full Bismuth did not cancel fall damage");
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            player.removeEffect(MobEffects.MOVEMENT_SPEED);
            armor.onArmorTick(chest, h.getLevel(), player);
            checkDamage(h, player, sources.onFire(), 10F);
            h.assertTrue(SuitDash.charges(player) == 0 && !player.hasEffect(MobEffects.MOVEMENT_SPEED), "Mixed armor retained set benefits");
        } finally { attacker.discard(); player.discard(); }
        MainRegistry.LOGGER.info("HBM_BISMUTH_PPE_PASS unpowered=true originalBuffs=true fall=true fire=true noInventedSeal=true mixedRejected=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "suit_dash")
    public static void bottledCloudAndArmorHaveThreeEachWithServerRecovery(GameTestHelper h) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        try {
            player.setGameMode(GameType.SURVIVAL);
            player.setYRot(0); player.setXRot(0);
            equip(player);
            h.assertTrue(SuitDash.charges(player) == 3 && !SuitDash.tryDash(player, 1, 0), "Inherited full/infinite stamina");
            for (int tick = 0; tick < 90; tick++) SuitDash.tick(player);
            h.assertFalse(SuitDash.tryDash(player, 2, 0), "Non-direction network value accepted");
            player.setDeltaMovement(0, -.6, 0);
            player.fallDistance = 8;
            h.assertTrue(SuitDash.tryDash(player, 0, 0) && player.getDeltaMovement().z > .99
                    && player.getDeltaMovement().y == 0 && player.fallDistance == 0
                    && SuitDash.stamina(player) == 60, "Default forward dash failed or did not debit one charge");
            h.assertFalse(SuitDash.tryDash(player, 1, 0), "Cooldown allowed an immediate replay");
            for (int tick = 0; tick < 5; tick++) SuitDash.tick(player);
            player.setDeltaMovement(Vec3.ZERO);
            h.assertTrue(SuitDash.tryDash(player, 0, 1) && player.getDeltaMovement().x > .99, "Strafe dash did not use server yaw");
            for (int tick = 0; tick < 5; tick++) SuitDash.tick(player);
            player.setDeltaMovement(Vec3.ZERO);
            h.assertTrue(SuitDash.tryDash(player, -1, 0) && player.getDeltaMovement().z < -.99, "Backwards dash failed");
            for (int tick = 0; tick < 5; tick++) SuitDash.tick(player);
            h.assertTrue(!SuitDash.tryDash(player, 1, 0) && SuitDash.stamina(player) == 15, "A fourth dash ignored recovery");

            var tablePos = new BlockPos(1, 1, 1);
            h.setBlock(tablePos, ModBlocks.ARMOR_TABLE.get());
            var menu = new ArmorTableMenu(1, player.getInventory(), h.absolutePos(tablePos));
            var bottle = new ItemStack(ModItems.BOTTLED_CLOUD.get());
            var chest = player.getItemBySlot(EquipmentSlot.CHEST);
            h.assertFalse(ArmorModificationHelper.isApplicable(player.getItemBySlot(EquipmentSlot.HEAD), bottle), "Cloud installed in a helmet");
            menu.getSlot(9).set(chest.copy());
            h.assertTrue(menu.getSlot(1).mayPlace(bottle), "The chest modification slot rejected the real bottled cloud");
            menu.getSlot(1).set(bottle);
            var modified = ItemStack.of(menu.getSlot(9).remove(1).save(new CompoundTag()));
            player.setItemSlot(EquipmentSlot.CHEST, modified);
            h.assertTrue(BottledCloudItem.isInstalled(player) && SuitDash.charges(player) == 6
                    && modified.getAttributeModifiers(EquipmentSlot.CHEST).get(Attributes.MOVEMENT_SPEED).stream()
                            .anyMatch(a -> a.getAmount() == .125D), "Installed and saved cloud lost its speed or stackable dash capacity");
            for (int tick = 0; tick < 180; tick++) SuitDash.tick(player);
            h.assertTrue(SuitDash.stamina(player) == 180, "Six charges cannot recover");
            player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            SuitDash.tick(player);
            h.assertTrue(SuitDash.charges(player) == 3 && SuitDash.stamina(player) == 90, "Cloud-only capacity was not clamped");
            player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            SuitDash.tick(player);
            h.assertTrue(SuitDash.stamina(player) == 0 && !SuitDash.tryDash(player, 1, 0), "Unequipped cloud left a stale dash");
        } finally { player.discard(); }
        MainRegistry.LOGGER.info("HBM_SUIT_DASH_PASS direction=3 cooldown=true threeCharges=true installedCloud=true sixCharges=true unequipClears=true");
        h.succeed();
    }

    private static void checkDamage(GameTestHelper h, Player player, DamageSource source, float amount) {
        var event = new LivingHurtEvent(player, source, 10F);
        PowerArmorHandlers.onLivingHurt(event);
        h.assertTrue(Math.abs(event.getAmount() - amount) < .001F, "Wrong source-specific damage: " + source.getMsgId() + " -> " + event.getAmount());
    }

    private static ItemStack craft(GameTestHelper h, String id, Map<Character, Item> items, String... pattern) {
        var input = new ArrayList<ItemStack>();
        for (String row : pattern) for (char c : row.toCharArray())
            input.add(c == ' ' ? ItemStack.EMPTY : new ItemStack(items.get(c)));
        return WatzProgressionGameTests.craft(h, "armor/" + id, input);
    }
}
