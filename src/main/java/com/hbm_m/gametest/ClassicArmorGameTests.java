package com.hbm_m.gametest;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.AnvilBlockEntity;
import com.hbm_m.damagesource.ModDamageSources;
import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.RespiratorFilterItem.Protection;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ClassicPowerArmor;
import com.hbm_m.powerarmor.ModArmorFSB;
import com.hbm_m.powerarmor.PowerArmorHandlers;
import com.hbm_m.powerarmor.resist.DamageResistanceHandler;
import com.hbm_m.recipe.ModRecipes;
import com.hbm_m.util.ArmorUtil;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class ClassicArmorGameTests {
    static final List<String> SETS = List.of("t51", "ajr", "ajro");
    static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final List<String> PARTS = List.of("helmet", "chestplate", "leggings", "boots");
    private static final String[][] BILLS = {{"PPC", "PBP", "IXI"}, {"MPM", "TBT", "PPP"},
            {"MPM", "PBP", "P P"}, {"P P", "PBP"}};

    static List<Item> pieces(String set) {
        return PARTS.stream().map(part -> BuiltInRegistries.ITEM.get(RefStrings.resourceLocation(set + "_" + part))).toList();
    }

    private static ItemStack charge(ItemStack stack, long charge) {
        ((ClassicPowerArmor) stack.getItem()).setCharge(stack, charge);
        return stack;
    }

    @GameTest(template = "empty", batch = "classic_armor_recipes")
    public static void sourcePlatingAndAllClassicRecipes(GameTestHelper h) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        var inventory = player.getInventory();
        var spot = new BlockPos(1, 1, 1);
        var tiPlate = ModItems.PLATE_ARMOR_TITANIUM.get();
        var ajrPlate = ModItems.PLATE_ARMOR_AJR.get();
        try {
            inventory.setItem(0, new ItemStack(ModItems.PLATE_TITANIUM.get(), 52));
            inventory.setItem(1, new ItemStack(ingot(ModIngots.STEEL), 26));
            for (int i = 0; i < 2; i++) inventory.setItem(2 + i, new ItemStack(ModItems.BOLT_STEEL.get(), i == 0 ? 64 : 40));
            assertTierRejection(h, spot, ModBlocks.ANVIL_IRON.get(), "plate_armor_titanium", player);
            var anvil = selectAnvil(h, spot, ModBlocks.ANVIL_STEEL.get(), "plate_armor_titanium");
            h.assertTrue(anvil.craft(player, true) && inventory.countItem(tiPlate) == 26,
                    "Tier two did not produce the exact paid titanium plate count");
            h.assertTrue(inventory.countItem(ModItems.PLATE_TITANIUM.get()) == 0 && inventory.countItem(ingot(ModIngots.STEEL)) == 0
                    && inventory.countItem(ModItems.BOLT_STEEL.get()) == 0, "Titanium plate construction did not consume its materials");
            inventory.setItem(1, new ItemStack(ModItems.PLATE_IRON.get(), 54));
            inventory.setItem(2, new ItemStack(ingot(ModIngots.NIOBIUM), 9));
            assertTierRejection(h, spot, ModBlocks.ANVIL_STEEL.get(), "plate_armor_ajr", player);
            anvil = selectAnvil(h, spot, ModBlocks.ANVIL_DESH.get(), "plate_armor_ajr");
            h.assertTrue(anvil.craft(player, true) && inventory.countItem(ajrPlate) == 18 && inventory.countItem(tiPlate) == 17
                    && inventory.countItem(ModItems.PLATE_IRON.get()) == 0 && inventory.countItem(ingot(ModIngots.NIOBIUM)) == 0,
                    "Tier three did not consume titanium, iron and niobium for two AJR plates per run");

            var titanium = pieces("titanium");
            for (int i = 0; i < SLOTS.length; i++) {
                String part = PARTS.get(i);
                var t51 = makePiece(h, "t51", i, tiPlate, titanium.get(i), ModItems.MOTOR.get(), ingot(ModIngots.RUBBER));
                var ajr = makePiece(h, "ajr", i, ajrPlate, titanium.get(i), ModItems.MOTOR_DESH.get(), ingot(ModIngots.POLYMER));
                h.assertTrue(t51.is(pieces("t51").get(i)) && ajr.is(pieces("ajr").get(i)), "Unexpected classic recipe output " + part);
                for (var blank : List.of(t51, ajr)) {
                    var cap = blank.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
                    h.assertTrue(cap.getEnergyStored() == 0 && cap.receiveEnergy(20_000, true) == 10_000 && !blank.hasTag(),
                            "Fresh armor must be chargeable, empty and clean");
                }
                if (i == 0) h.assertTrue(makePiece(h, "ajr", i, ajrPlate, titanium.get(i),
                        ModItems.MOTOR_DESH.get(), ingot(ModIngots.BAKELITE)).is(ajr.getItem()), "AJR rejected the original alternate Bakelite liner");
                charge(ajr, 82_500);
                ajr.setHoverName(Component.literal("Tested " + part));
                ajr.enchant(Enchantments.UNBREAKING, 2);
                if (i == 1) ArmorModificationHelper.applyMod(ajr, new ItemStack(ModItems.BOTTLED_CLOUD.get()));
                var before = ajr.save(new CompoundTag());
                var id = RefStrings.resourceLocation("armor/ajro_" + part);
                var result = WatzProgressionGameTests.craft(h, id.getPath(),
                        List.of(new ItemStack(Items.BLACK_DYE), ajr, new ItemStack(Items.RED_DYE)));
                h.assertTrue(result.is(pieces("ajro").get(i)) && before.equals(ajr.save(new CompoundTag()))
                        && before.getCompound("tag").equals(result.getTag())
                        && ((ClassicPowerArmor) result.getItem()).getCharge(result) == 82_500,
                        "Repaint did not preserve the paid armor data: " + part);
                if (i == 1) h.assertTrue(ArmorModificationHelper.getModsFromArmor(result).stream()
                        .anyMatch(stack -> stack.is(ModItems.BOTTLED_CLOUD.get())), "AJRO lost the installed modification");

                var serializer = ModRecipes.AJRO_RECOLOR_SERIALIZER.get();
                var recipe = (ShapelessRecipe) h.getLevel().getRecipeManager().byKey(id).orElseThrow();
                var network = new FriendlyByteBuf(Unpooled.buffer());
                try {
                    serializer.toNetwork(network, recipe);
                    var decoded = serializer.fromNetwork(id, network);
                    var grid = WatzProgressionGameTests.grid();
                    grid.setItem(0, ajr); grid.setItem(4, new ItemStack(Items.RED_DYE)); grid.setItem(7, new ItemStack(Items.BLACK_DYE));
                    h.assertTrue(decoded != null && decoded.matches(grid, h.getLevel())
                            && ItemStack.matches(decoded.assemble(grid, h.getLevel().registryAccess()), result), "Client repaint recipe lost armor data");
                    grid.setItem(0, t51);
                    h.assertTrue(!decoded.matches(grid, h.getLevel()), "A T-51 piece was accepted as Steel Ranger");
                } finally { network.release(); }
            }
        } finally { player.discard(); }
        MainRegistry.LOGGER.info("HBM_CLASSIC_ARMOR_RECIPES_PASS armor=12 anvilTiers=2,3 tagLiners=true paidPlating=true repaintPreservesState=true network=true");
        h.succeed();
    }

    private static AnvilBlockEntity selectAnvil(GameTestHelper h, BlockPos pos, Block block, String recipe) {
        h.setBlock(pos, block);
        var anvil = (AnvilBlockEntity) h.getBlockEntity(pos);
        anvil.setSelectedRecipeId(RefStrings.resourceLocation("armor/" + recipe));
        return anvil;
    }

    private static void assertTierRejection(GameTestHelper h, BlockPos pos, Block block, String recipe,
            net.minecraft.server.level.ServerPlayer player) {
        var anvil = selectAnvil(h, pos, block, recipe);
        var before = player.getInventory().save(new ListTag());
        h.assertTrue(!anvil.craft(player, false) && before.equals(player.getInventory().save(new ListTag())),
                "Anvil below the required tier accepted " + recipe);
    }

    private static Item ingot(ModIngots material) { return ModItems.getIngot(material).get(); }

    private static ItemStack makePiece(GameTestHelper h, String set, int i, Item plate, Item base, Item motor, Item liner) {
        var bill = Map.of('P', plate, 'C', ModItems.ANALOG_CIRCUIT.get(), 'B', base, 'I', liner,
                'X', ModItems.GAS_MASK_M65.get(), 'M', motor, 'T', ModItems.GAS_EMPTY.get());
        var inputs = new ArrayList<ItemStack>();
        for (String row : BILLS[i]) for (int j = 0; j < row.length(); j++) {
            var item = bill.get(row.charAt(j));
            inputs.add(item == null ? ItemStack.EMPTY : new ItemStack(item));
        }
        return WatzProgressionGameTests.craft(h, "armor/" + set + "_" + PARTS.get(i), inputs);
    }

    @GameTest(template = "empty", batch = "classic_armor_protection")
    public static void originalProtectionAndPoweredBonuses(GameTestHelper h) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        var attacker = h.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        var arrow = new Arrow(h.getLevel(), attacker);
        try {
            player.setGameMode(GameType.SURVIVAL);
            for (String set : SETS) {
                boolean ranger = !set.equals("t51");
                for (int i = 0; i < SLOTS.length; i++) {
                    var stack = new ItemStack(pieces(set).get(i));
                    var armor = (ClassicPowerArmor) stack.getItem();
                    h.assertTrue(armor.getDefense() == new int[]{3, 8, 6, 3}[i]
                            && armor.getMaterial().getDurabilityForType(armor.getType()) == new int[]{1650, 2400, 2250, 1950}[i]
                            && !armor.isDamageable(stack) && armor.getMaxDamage(stack) == 0
                            && armor.getMaxCharge(stack) == (ranger ? 2_500_000 : 1_000_000)
                            && armor.getChargeRate(stack) == 10_000, "Wrong classic armor slot profile for " + stack);
                    player.setItemSlot(SLOTS[i], stack);
                }
                for (Protection hazard : Protection.values()) h.assertTrue(RespiratorItem.blockExposure(player, hazard),
                        "Unpowered " + set + " helmet lost " + hazard);
                h.assertTrue(RespiratorItem.ashHazeLimit(player) == .75F && RespiratorItem.blockGlare(player) == ranger
                        && !ArmorUtil.checkForHaz2(player) && !ModArmorFSB.hasFSBArmor(player)
                        && Math.abs(HazmatRegistry.getResistance(player) - (ranger ? 1.3F : 1F)) < .001F,
                        "Unpowered passive protection or non-sealed behavior changed in " + set);

                for (var slot : SLOTS) charge(player.getItemBySlot(slot), 100_000);
                player.removeEffect(MobEffects.DAMAGE_BOOST);
                player.removeEffect(MobEffects.JUMP);
                player.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                var chest = player.getItemBySlot(EquipmentSlot.CHEST);
                var armor = (ClassicPowerArmor) chest.getItem();
                armor.onArmorTick(chest, h.getLevel(), player);
                h.assertTrue(ModArmorFSB.hasFSBArmor(player) && player.getEffect(MobEffects.DAMAGE_BOOST) != null
                        && player.getEffect(MobEffects.DAMAGE_BOOST).getAmplifier() == 0
                        && player.hasEffect(MobEffects.JUMP) == ranger && !player.hasEffect(MobEffects.DAMAGE_RESISTANCE)
                        && armor.getCharge(chest) == (ranger ? 99_975 : 99_995), "Wrong powered buffs or idle draw for " + set);
                if (ranger) h.assertTrue(player.getEffect(MobEffects.JUMP).getAmplifier() == 0, "Wrong Jump Boost amplifier");
                var sources = player.damageSources();
                assertDamage(h, player, sources.mobAttack(attacker), ranger ? 5.1F : 6.8F);
                h.assertTrue(armor.getCharge(chest) == (ranger ? 93_975 : 96_995), "Hit did not debit powered armor");
                assertDamage(h, player, sources.onFire(), 6.175F);
                assertDamage(h, player, sources.explosion(attacker, attacker), ranger ? 1.875F : 3.75F);
                assertDamage(h, player, ModDamageSources.radiation(h.getLevel()), 10F);
                h.assertFalse(DamageResistanceHandler.shouldDeflectProjectile(player, sources.arrow(arrow, attacker)),
                        "Legacy armor did not bounce arrows");
                var fall = new LivingFallEvent(player, 12, 1);
                PowerArmorHandlers.onLivingFall(fall);
                h.assertTrue(fall.isCanceled(), "Powered " + set + " did not stop a fall");
                if (ranger) {
                    var alternate = pieces(set.equals("ajr") ? "ajro" : "ajr").get(3);
                    player.setItemSlot(EquipmentSlot.FEET, charge(new ItemStack(alternate), 10_000));
                    h.assertTrue(ModArmorFSB.hasFSBArmor(player), "Painting one Ranger piece disabled the suit mode");
                    // Legacy suit mode checks chassis material, but the resistance table looks for four exact pieces.
                    assertDamage(h, player, sources.mobAttack(attacker), 10F);
                }
                player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                h.assertFalse(ModArmorFSB.hasFSBArmor(player), "Unrelated boots activated suit");
                assertDamage(h, player, sources.mobAttack(attacker), 10F);
            }
        } finally { attacker.discard(); arrow.discard(); player.discard(); }
        MainRegistry.LOGGER.info("HBM_CLASSIC_ARMOR_PPE_PASS helmets=3 filterWithoutCharge=true rangerGlare=true damageProfiles=true fallProtection=true chargeAndMixedSets=true");
        h.succeed();
    }

    private static void assertDamage(GameTestHelper h, net.minecraft.server.level.ServerPlayer player, DamageSource source, float expected) {
        var event = new LivingHurtEvent(player, source, 10F);
        PowerArmorHandlers.onLivingHurt(event);
        h.assertTrue(Math.abs(event.getAmount() - expected) < .001F,
                "Unexpected " + source.getMsgId() + " damage: " + event.getAmount() + " not " + expected);
    }
}
