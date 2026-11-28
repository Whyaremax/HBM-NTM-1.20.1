package com.hbm_m.gametest;

import com.hbm_m.armormod.item.ItemModServos;
import com.hbm_m.armormod.item.LiquidatorMedalItem;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKColumnBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKOutgasserBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKRodBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.handler.rbmk.RBMKNeutronHandler;
import com.hbm_m.hazard.HazardRegistry;
import com.hbm_m.hazard.HazardSystem;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.radiation.ChunkRadiationManager;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class ServoAndMedalGameTests {
    static List<Item> equipmentRecipes() {
        return List.of(ModItems.SERVO_SET.get(), ModItems.SERVO_SET_DESH.get(), ModItems.MEDAL_LIQUIDATOR.get());
    }

    @GameTest(template = "empty", batch = "ppe_servos")
    public static void servoRecipesFitOnlyTorsoAndLegsAndKeepOriginalBuffs(GameTestHelper h) {
        var normal = ProtectiveArmorModGameTests.craft(h, ModItems.SERVO_SET.get(),
                Map.of('M', ModItems.MOTOR.get(), 'B', ModItems.BOLT_STEEL.get(), 'P', ModItems.PLATE_IRON.get()),
                "MBM", "PBP", "MBM");
        var upgraded = ProtectiveArmorModGameTests.craft(h, ModItems.SERVO_SET_DESH.get(),
                Map.of('M', ModItems.MOTOR_DESH.get(), 'B', ModItems.BOLT_DURA.get(), 'P', ModItems.PLATE_DESH.get(),
                        'S', normal.getItem()), "MBM", "PSP", "MBM");
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        try {
            p.setGameMode(GameType.SURVIVAL);
            var table = new ArmorTableMenu(1, p.getInventory(), p.blockPosition());
            for (var armor : List.of(Items.IRON_HELMET, Items.IRON_BOOTS)) {
                table.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).set(new ItemStack(armor));
                h.assertFalse(table.getSlot(ArmorModificationHelper.servos).mayPlace(normal), "Servos fit an unsupported armor slot");
            }
            h.assertTrue(normal.is(ModItems.SERVO_SET.get()) && upgraded.is(ModItems.SERVO_SET_DESH.get()), "Wrong servo recipe outputs");
            for (var mod : List.of(normal, upgraded)) {
                boolean desh = mod.is(ModItems.SERVO_SET_DESH.get());
                var chest = fit(h, p, Items.IRON_CHESTPLATE, ArmorModificationHelper.servos, mod);
                var legs = fit(h, p, Items.IRON_LEGGINGS, ArmorModificationHelper.servos, mod);
                chest = ItemStack.of(chest.save(new CompoundTag()));
                legs = ItemStack.of(legs.save(new CompoundTag()));
                requireModifier(h, chest, EquipmentSlot.CHEST, Attributes.ATTACK_DAMAGE, desh ? 1.5D : .5D);
                requireModifier(h, legs, EquipmentSlot.LEGS, Attributes.MOVEMENT_SPEED, desh ? .5D : .25D);
                h.assertTrue(chest.getAttributeModifiers(EquipmentSlot.CHEST).get(Attributes.MOVEMENT_SPEED).isEmpty()
                        && legs.getAttributeModifiers(EquipmentSlot.LEGS).get(Attributes.ATTACK_DAMAGE).isEmpty()
                        && chest.getAttributeModifiers(EquipmentSlot.CHEST).get(Attributes.ARMOR).size() == 1,
                        "Wrong location bonus or vanilla armor lost");
                p.setItemSlot(EquipmentSlot.CHEST, chest);
                p.setItemSlot(EquipmentSlot.LEGS, legs);
                p.removeEffect(MobEffects.DIG_SPEED);
                p.removeEffect(MobEffects.JUMP);
                ItemModServos.tickEffects(p);
                h.assertTrue(p.getEffect(MobEffects.DIG_SPEED) != null && p.getEffect(MobEffects.DIG_SPEED).getAmplifier() == (desh ? 2 : 0)
                        && p.getEffect(MobEffects.JUMP) != null && p.getEffect(MobEffects.JUMP).getAmplifier() == (desh ? 2 : 1),
                        "Incorrect servo effect amplifier");
                p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 600, 4));
                ItemModServos.tickEffects(p);
                h.assertTrue(p.getEffect(MobEffects.DIG_SPEED).getAmplifier() == 4
                        && p.getEffect(MobEffects.DIG_SPEED).getDuration() == 600, "Servo overwrote a stronger external potion");
                var center = table.getSlot(ArmorTableMenu.SLOT_ARMOR_IN);
                center.set(chest.copy());
                var extracted = table.quickMoveStack(p, ArmorModificationHelper.servos);
                h.assertTrue(extracted.is(mod.getItem()), "Shift-click did not return the fitted servo");
                var returned = center.remove(1);
                h.assertTrue(ArmorModificationHelper.pryMod(returned, ArmorModificationHelper.servos).isEmpty()
                        && returned.getAttributeModifiers(EquipmentSlot.CHEST).get(Attributes.ATTACK_DAMAGE).isEmpty(),
                        "Removing the upgrade left a stale serialized strength modifier");
            }
        } finally { p.discard(); }
        MainRegistry.LOGGER.info("HBM_ARMOR_SERVOS_PASS originalRecipes=2 chestAndLegs=true distinctAttributes=true effects=true noDuplicateOnReload=true removingClears=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ppe_liquidator_medal")
    public static void makeMedalFromIrradiatedGoldAndRecoverableRbmkDebris(GameTestHelper h) {
        var level = h.getLevel();
        var rod = (RBMKRodBlockEntity) column(h, new BlockPos(1, 2, 1), ModBlocks.RBMK_ROD.get());
        var empty = (RBMKRodBlockEntity) column(h, new BlockPos(3, 2, 1), ModBlocks.RBMK_ROD.get());
        var irradiator = (RBMKOutgasserBlockEntity) column(h, new BlockPos(2, 2, 3), ModBlocks.RBMK_OUTGASSER.get());
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(2, 2, 2)));
        var config = ModClothConfig.get();
        boolean meltdowns = config.rbmkMeltdowns, radiation = config.enableRadiation;
        try {
            config.rbmkMeltdowns = config.enableRadiation = true;
            p.setGameMode(GameType.SURVIVAL);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RBMK_FUEL_LEU235.get()));
            var pos = rod.getBlockPos();
            rod.getBlockState().use(level, p, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
            h.assertTrue(p.getMainHandItem().isEmpty() && !rod.fuelSlot.isEmpty(), "RBMK did not consume the loaded rod");
            rod.heat = 10_000; // Start from a preheated failure fixture, then use the normal machine tick.
            RBMKRodBlockEntity.tick(level, pos, rod.getBlockState(), rod);
            var debris = ModItems.DEBRIS_FUEL.get();
            var area = new AABB(pos).inflate(4);
            var drops = level.getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(debris));
            h.assertTrue(level.getBlockState(pos).is(ModBlocks.RBMK_DEBRIS_RADIATING.get())
                    && rod.fuelSlot.isEmpty() && drops.size() == 1 && drops.get(0).getItem().getCount() == 1,
                    "Fueled RBMK failure did not leave exactly one recoverable fuel chunk");
            empty.onMelt(level, 1);
            h.assertTrue(level.getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(debris)).size() == 1,
                    "Empty channel produced a fuel chunk");
            var drop = drops.get(0);
            drop.setNoPickUpDelay();
            drop.playerTouch(p);
            h.assertTrue(p.getInventory().countItem(debris) == 1
                    && HazardSystem.getHazardLevelFromStack(new ItemStack(debris), HazardRegistry.RADIATION) == 500F
                    && HazardSystem.getHazardLevelFromStack(new ItemStack(debris), HazardRegistry.HOT) == 5F,
                    "Drop was uncollectible or lacked the legacy owned hazard profile");

            var handler = irradiator.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
            h.assertTrue(handler.insertItem(0, new ItemStack(Items.GOLD_INGOT), false).isEmpty(), "Irradiator rejected ordinary gold");
            var emitter = new RBMKNeutronHandler.RBMKNeutronNode(irradiator, irradiator.getRBMKType(), true);
            irradiator.receiveFlux(new RBMKNeutronHandler.RBMKNeutronStream(emitter, Vec3.ZERO, 10000, 0));
            RBMKOutgasserBlockEntity.tick(level, irradiator.getBlockPos(), irradiator.getBlockState(), irradiator);
            var ingot = handler.extractItem(1, 64, false);
            h.assertTrue(ingot.is(ModItems.getIngot(ModIngots.AU198).get()) && ingot.getCount() == 1, "No Gold-198 from irradiator");
            var nuggets = WatzProgressionGameTests.craft(h, "armor/au198_ingot_to_nuggets", List.of(ingot));
            var rejoined = WatzProgressionGameTests.craft(h, "armor/au198_nuggets_to_ingot", java.util.Collections.nCopies(9, nuggets));
            h.assertTrue(nuggets.is(ModItems.NUGGET_AU198.get()) && nuggets.getCount() == 9 && ItemStack.matches(rejoined, ingot),
                    "Gold-198 resizing loses or creates material");
            var medal = ProtectiveArmorModGameTests.craft(h, ModItems.MEDAL_LIQUIDATOR.get(),
                    Map.of('G', nuggets.getItem(), 'B', ModItems.getIngot(ModIngots.BORON).get(), 'F', debris), "GBG", "BFB", "GBG");
            h.assertTrue(medal.is(ModItems.MEDAL_LIQUIDATOR.get()), "Medal did not craft from the recovered inputs");
            var armor = fit(h, p, Items.IRON_CHESTPLATE, ArmorModificationHelper.plate_only, medal);
            armor = ItemStack.of(armor.save(new CompoundTag()));
            HbmLivingProps.setRadiation(p, 27F);
            LiquidatorMedalItem.tickDose(p);
            h.assertTrue(HbmLivingProps.getRadiation(p) == 27F, "A loose medal changed personal dose");
            p.setItemSlot(EquipmentSlot.CHEST, armor);
            BlockPos origin = p.blockPosition();
            float ambient = ChunkRadiationManager.getRadiation(level, origin.getX(), origin.getY(), origin.getZ());
            for (int i = 0; i < 20; i++) LiquidatorMedalItem.tickDose(p);
            h.assertTrue(HbmLivingProps.getRadiation(p) == 17F
                    && ChunkRadiationManager.getRadiation(level, origin.getX(), origin.getY(), origin.getZ()) == ambient,
                    "Worn medal did not clean exactly 10 RAD of personal dose while preserving the scene");
            for (int i = 0; i < 40; i++) LiquidatorMedalItem.tickDose(p);
            h.assertTrue(HbmLivingProps.getRadiation(p) == 0F, "Medal drove dose below zero");
            HbmLivingProps.setRadiation(p, 25F);
            config.enableRadiation = false;
            LiquidatorMedalItem.tickDose(p);
            config.enableRadiation = true;
            h.assertTrue(HbmLivingProps.getRadiation(p) == 25F, "Medal ran with radiation disabled");
            HbmLivingProps.setRadiation(p, 0F);
        } finally {
            config.rbmkMeltdowns = meltdowns;
            config.enableRadiation = radiation;
            p.discard();
        }
        MainRegistry.LOGGER.info("HBM_LIQUIDATOR_MEDAL_PASS fuelRecovered=true emptyNoDrop=true namedHazards=true reactorGold=true originalBill=true wornDose10=true ambientUntouched=true");
        h.succeed();
    }

    private static void requireModifier(GameTestHelper h, ItemStack stack, EquipmentSlot slot, Attribute attribute, double amount) {
        var mods = stack.getAttributeModifiers(slot).get(attribute);
        h.assertTrue(mods.size() == 1 && mods.iterator().next().getAmount() == amount
                && mods.iterator().next().getOperation() == AttributeModifier.Operation.MULTIPLY_TOTAL, "Wrong or duplicated servo attribute");
    }

    private static ItemStack fit(GameTestHelper h, ServerPlayer p, Item armor, int slot, ItemStack mod) {
        var table = new ArmorTableMenu(1, p.getInventory(), p.blockPosition());
        var center = table.getSlot(ArmorTableMenu.SLOT_ARMOR_IN);
        center.set(new ItemStack(armor));
        h.assertTrue(table.getSlot(slot).mayPlace(mod), "The intended upgrade doesn't fit the table slot: " + mod);
        table.getSlot(slot).set(mod.copy());
        var assembled = center.remove(1);
        h.assertTrue(ArmorModificationHelper.pryMod(assembled, slot).is(mod.getItem()), "Fitted mod did not save");
        return assembled;
    }

    private static RBMKColumnBlockEntity column(GameTestHelper h, BlockPos pos, Block block) {
        h.setBlock(pos, block);
        ((RBMKColumnBlock) block).setPlacedBy(h.getLevel(), h.absolutePos(pos), block.defaultBlockState(), null, new ItemStack(block));
        return (RBMKColumnBlockEntity) h.getBlockEntity(pos);
    }
}
