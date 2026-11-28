package com.hbm_m.gametest;

import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.RespiratorFilterItem.Protection;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.util.ArmorUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;

import static com.hbm_m.gametest.LegacyMetalPpeGameTests.*;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class StandaloneArmorGameTests {
    static List<Item> standalone() { return List.of(ModItems.JACKT.get(), ModItems.JACKT2.get(), ModItems.ZIRCONIUM_LEGS.get()); }
    static List<List<Item>> sets() {
        return List.of(List.of(ModItems.STEEL_HELMET.get(), ModItems.STEEL_CHESTPLATE.get(), ModItems.STEEL_LEGGINGS.get(), ModItems.STEEL_BOOTS.get()),
                List.of(ModItems.TITANIUM_HELMET.get(), ModItems.TITANIUM_CHESTPLATE.get(), ModItems.TITANIUM_LEGGINGS.get(), ModItems.TITANIUM_BOOTS.get()),
                List.of(ModItems.ALLOY_HELMET.get(), ModItems.ALLOY_CHESTPLATE.get(), ModItems.ALLOY_LEGGINGS.get(), ModItems.ALLOY_BOOTS.get()));
    }

    @GameTest(template = "empty", batch = "standalone_armor")
    public static void paidStandaloneAndEarlyArmorRecipesUseOriginalStats(GameTestHelper h) {
        var steel = ModItems.getIngot(ModIngots.STEEL).get();
        var zirconium = ModItems.getIngot(ModIngots.ZIRCONIUM).get();
        var pieces = standalone();
        var jacketInputs = Map.of('S', new ItemStack(ModItems.PLATE_STEEL.get()), 'L', new ItemStack(Items.LEATHER),
                'I', new ItemStack(ModItems.getIngot(ModIngots.RUBBER).get()));
        for (int index = 0; index < 2; index++) {
            var jacket = pieces.get(index);
            verify(h, craft(h, "armor", jacket, grid(new String[]{"S S", "LIL", index == 0 ? "LIL" : "III"}, jacketInputs)),
                    jacket, EquipmentSlot.CHEST, 8, 480, 5, steel, .1);
        }
        var pants = pieces.get(2);
        verify(h, craft(h, "armor", pants, grid(new String[]{"ZZZ", "Z Z", "Z Z"}, Map.of('Z', new ItemStack(zirconium)))),
                pants, EquipmentSlot.LEGS, 3, 15000, 1000, zirconium, 0);

        var sets = sets();
        var ingots = List.of(steel, ModItems.getIngot(ModIngots.TITANIUM).get(), ModItems.getIngot(ModIngots.ADVANCED_ALLOY).get());
        var shapes = new String[][]{{"MMM", "M M"}, {"M M", "MMM", "MMM"}, {"MMM", "M M", "M M"}, {"M M", "M M"}};
        int[] defense = {3, 8, 6, 3}, durability = {11, 16, 15, 13}, multipliers = {30, 25, 40}, enchant = {5, 9, 12};
        double[] weights = {.2, .4, .3, .1};
        for (int tier = 0; tier < sets.size(); tier++) {
            var metal = ingots.get(tier);
            for (int slot = 0; slot < SLOTS.length; slot++) {
                var output = sets.get(tier).get(slot);
                verify(h, craft(h, "crafting", output, grid(shapes[slot], Map.of('M', new ItemStack(metal)))),
                        output, SLOTS[slot], defense[slot], durability[slot] * multipliers[tier], enchant[tier], metal,
                        weights[slot] * (tier == 2 ? .07 : .045));
            }
        }
        MainRegistry.LOGGER.info("HBM_STANDALONE_ARMOR_RECIPES_PASS paidCrafts=15 originals=true savedWear=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "standalone_armor")
    public static void jacketsAndPantsEquipAndUseDistinctPassiveRules(GameTestHelper h) throws Exception {
        var level = h.getLevel();
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        player.setGameMode(GameType.SURVIVAL);
        CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(player);
        var mob = h.spawn(EntityType.ZOMBIE, new BlockPos(4, 1, 4));
        mob.setNoAi(true);
        boolean firstAid = ModList.get().isLoaded("firstaid");
        try {
            var sources = player.damageSources();
            var punch = sources.mobAttack(mob);
            var kit = standalone();
            equip(h, player, kit.get(0), EquipmentSlot.CHEST);
            equip(h, player, kit.get(2), EquipmentSlot.LEGS);
            expect(h, player, punch, 16, 12);
            expect(h, player, sources.magic(), 8, 8);
            expect(h, player, sources.explosion(mob, mob), 8, 8);
            expect(h, player, sources.genericKill(), 25, 25);
            h.assertTrue(!ArmorUtil.checkForHazmat(player) && !RespiratorItem.blockExposure(player, Protection.LUNG_GAS),
                    "Jackets and pants incorrectly became a gas seal");

            // Standalone jacket must still protect an unpowered, mixed outfit.
            equip(h, player, kit.get(1), EquipmentSlot.CHEST);
            expect(h, player, punch, 16, 10.5F);
            mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(kit.get(1)));
            expect(h, mob, mob.damageSources().playerAttack(player), 16, 10.5F);
            mob.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(kit.get(1)));
            expect(h, mob, mob.damageSources().playerAttack(player), 16, 16);

            Object limbs = firstAid ? Class.forName("ichttt.mods.firstaid.common.util.CommonUtils")
                    .getMethod("getDamageModel", Player.class).invoke(null, player) : null;
            h.assertTrue(!firstAid || limbs != null, "Missing actual First Aid damage model");
            float before = health(player, limbs);
            player.hurt(punch, 2);
            close(h, health(player, limbs), before, "Threshold hit should not reach health or limbs");
            player.invulnerableTime = 0;
            player.hurt(punch, 16);
            h.assertTrue(health(player, limbs) < before, "A stronger hit failed to damage health or limbs");

            var sets = sets();
            for (int tier = 0; tier < sets.size(); tier++) {
                wear(player, sets.get(tier));
                expect(h, player, punch, 20, tier == 1 ? 15.3F : 16.2F);
                expect(h, player, sources.magic(), 10, 10);
                player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(kit.get(2)));
                expect(h, player, punch, 20, 20);
            }
        } finally {
            player.discard();
            mob.discard();
        }
        MainRegistry.LOGGER.info("HBM_STANDALONE_ARMOR_PROTECTION_PASS firstAid={} individualJackets=true matchedMetals=3 mixedSafe=true", firstAid);
        h.succeed();
    }

    private static float health(Player player, Object limbs) throws Exception {
        return limbs == null ? player.getHealth() : ArmorGameTests.totalLimbHealth(limbs);
    }

    private static void equip(GameTestHelper h, Player player, Item item, EquipmentSlot slot) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        var response = item.use(h.getLevel(), player, InteractionHand.MAIN_HAND);
        player.setItemInHand(InteractionHand.MAIN_HAND, response.getObject());
        h.assertTrue(response.getResult().consumesAction() && player.getItemBySlot(slot).is(item), "Right-click did not equip " + item);
    }

    private static ItemStack craft(GameTestHelper h, String folder, Item output, List<ItemStack> grid) {
        return WatzProgressionGameTests.craft(h, folder + '/' + BuiltInRegistries.ITEM.getKey(output).getPath(), grid);
    }

    private static void verify(GameTestHelper h, ItemStack stack, Item expected, EquipmentSlot slot, int defense, int lifetime,
                               int enchantment, Item repair, double shielding) {
        stack.setDamageValue(13);
        var restored = ItemStack.of(stack.save(new CompoundTag()));
        h.assertTrue(restored.is(expected) && restored.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == slot
                        && armor.getDefense() == defense && restored.getMaxDamage() == lifetime && armor.getEnchantmentValue() == enchantment
                        && restored.getDamageValue() == 13 && armor.isValidRepairItem(restored, new ItemStack(repair))
                        && Math.abs(HazmatRegistry.getResistance(restored) - shielding) < .0001,
                "Wrong material, equipment slot, repair, defense, shielding or saved wear: " + expected);
    }
}
