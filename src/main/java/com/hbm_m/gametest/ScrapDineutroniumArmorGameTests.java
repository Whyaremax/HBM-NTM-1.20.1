package com.hbm_m.gametest;

import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.RespiratorFilterItem.Protection;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tools_and_armor.ModArmorMaterials;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.DNTArmor;
import com.hbm_m.util.ArmorUtil;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe_transplant")
@PrefixGameTestTemplate(false)
public final class ScrapDineutroniumArmorGameTests {
    @GameTest(template = "empty", batch = "scrap_dineutronium_armor")
    public static void originalScrapDineutroniumSetCraftsEquipsAndStaysSeparateFromNano(GameTestHelper h) {
        var pieces = List.of(ModItems.DNT_SCRAP_HELMET.get(), ModItems.DNT_SCRAP_CHESTPLATE.get(),
                ModItems.DNT_SCRAP_LEGGINGS.get(), ModItems.DNT_SCRAP_BOOTS.get());
        var nanos = List.of(ModItems.DNT_HELMET.get(), ModItems.DNT_CHESTPLATE.get(),
                ModItems.DNT_LEGGINGS.get(), ModItems.DNT_BOOTS.get());
        var slots = LegacyMetalPpeGameTests.SLOTS;
        String[][] shapes = {{"DDD", "DD "}, {"DD ", "DDD", "DDD"},
                {"DD ", "DDD", "D D"}, {"  D", "D  ", "D D"}};
        int[] bills = {5, 8, 7, 4}, durability = {33, 48, 45, 39};
        var ingot = new ItemStack(ModItems.getIngot(ModIngots.DINEUTRONIUM).get());
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        player.setGameMode(GameType.SURVIVAL);
        try {
            for (int i = 0; i < pieces.size(); i++) {
                var item = pieces.get(i);
                var nano = nanos.get(i);
                var path = "armor/" + BuiltInRegistries.ITEM.getKey(item).getPath();
                var inputs = LegacyMetalPpeGameTests.grid(shapes[i], Map.of('D', ingot));
                h.assertTrue(inputs.stream().filter(stack -> !stack.isEmpty()).count() == bills[i], "Legacy material count changed");

                var crafted = WatzProgressionGameTests.craft(h, path, inputs);
                var recipe = (CraftingRecipe) h.getLevel().getRecipeManager()
                        .byKey(ResourceLocation.fromNamespaceAndPath("hbm_m", path)).orElseThrow();
                var shortGrid = WatzProgressionGameTests.grid();
                for (int slot = 0; slot < inputs.size(); slot++) shortGrid.setItem(slot, inputs.get(slot).copy());
                for (int slot = 0; slot < shortGrid.getContainerSize(); slot++) {
                    if (!shortGrid.getItem(slot).isEmpty()) {
                        shortGrid.setItem(slot, ItemStack.EMPTY);
                        break;
                    }
                }
                h.assertTrue(!recipe.matches(shortGrid, h.getLevel()), "The recipe accepted a short bill for " + item);
                h.assertTrue(crafted.is(item) && crafted.getCount() == 1 && item instanceof ArmorItem armor
                                && armor.getMaterial() == ModArmorMaterials.DNT_SCRAP
                                && armor.getEquipmentSlot() == slots[i] && armor.getDefense() == 1
                                && crafted.getMaxDamage() == durability[i] && armor.getEnchantmentValue() == 0
                                && armor.isValidRepairItem(crafted, ingot),
                        "Legacy material, armor stats, slot or repair changed for " + item);
                h.assertTrue(nano instanceof DNTArmor && new ItemStack(nano).getCapability(ForgeCapabilities.ENERGY).isPresent()
                                && !crafted.getCapability(ForgeCapabilities.ENERGY).isPresent(),
                        "The scrap and powered Nano suits share behavior");

                crafted.setDamageValue(13);
                var restored = ItemStack.of(crafted.save(new CompoundTag()));
                h.assertTrue(restored.is(item) && restored.getDamageValue() == 13 && HazmatRegistry.getResistance(restored) == 0,
                        "Save/reload changed the scrap identity, wear or absence of shielding");
                player.setItemInHand(InteractionHand.MAIN_HAND, restored);
                var use = item.use(h.getLevel(), player, InteractionHand.MAIN_HAND);
                player.setItemInHand(InteractionHand.MAIN_HAND, use.getObject());
                h.assertTrue(use.getResult().consumesAction() && player.getItemBySlot(slots[i]).is(item),
                        "Right-click failed to equip " + item);
            }
            h.assertTrue(!ArmorUtil.checkForHazmat(player) && !ArmorUtil.checkForHaz2(player)
                            && !ArmorUtil.checkForDigamma(player) && !RespiratorItem.blockExposure(player, Protection.LUNG_GAS),
                    "The novelty set enabled a Nano Suit protection effect");
        } finally {
            player.discard();
        }
        MainRegistry.LOGGER.info("HBM_SCRAP_DINEUTRONIUM_PASS originalBills=5/8/7/4 paidCrafts=4 durability=true save=true equips=true nanoDistinct=true");
        h.succeed();
    }
}
