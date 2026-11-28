package com.hbm_m.gametest;

import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.PowerArmorHandlers;
import com.hbm_m.util.ArmorUtil;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class FireProximityGameTests {
    static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    static List<Item> pieces() {
        return List.of(ModItems.ASBESTOS_HELMET.get(), ModItems.ASBESTOS_CHESTPLATE.get(),
                ModItems.ASBESTOS_LEGGINGS.get(), ModItems.ASBESTOS_BOOTS.get());
    }

    @GameTest(template = "silex_beam", batch = "fire_proximity_crafting")
    public static void sourceClothAndAllFourArmorPiecesCraftWithLegacyStats(GameTestHelper h) {
        var feed = ModItems.getIngot(ModIngots.ASBESTOS).get();
        var cloth = ModItems.ASBESTOS_CLOTH.get();
        int paidCloth = 0;
        for (int batch = 0; batch < 6; batch++) {
            var output = WatzProgressionGameTests.assemble(h, "firecloth", List.of(new ItemStack(feed), new ItemStack(Items.STRING, 8)));
            h.assertTrue(output.is(cloth) && output.getCount() == 4, "The paid Assembler cloth recipe did not conserve the original yield");
            paidCloth += output.getCount();
        }
        var f = new ItemStack(cloth);
        var g = new ItemStack(ModItems.PLATE_GOLD.get());
        var e = ItemStack.EMPTY;
        var suffixes = List.of("helmet", "chestplate", "leggings", "boots");
        var bills = List.of(List.of(f,f,f,f,g,f), List.of(f,e,f,f,f,f,f,f,f),
                List.of(f,f,f,f,e,f,f,e,f), List.of(f,e,f,f,e,f));
        var armor = pieces();
        int[] defense = {1, 4, 3, 1}, durability = {220, 320, 300, 260};
        for (int index = 0; index < armor.size(); index++) {
            String path = "crafting/asbestos_" + suffixes.get(index);
            var bill = bills.get(index);
            var built = ItemStack.of(WatzProgressionGameTests.craft(h, path, bill).save(new CompoundTag()));
            h.assertTrue(built.is(armor.get(index)) && built.getItem() instanceof ArmorItem piece
                            && piece.getEquipmentSlot() == SLOTS[index] && piece.getDefense() == defense[index]
                            && piece.getEnchantmentValue() == 5 && built.getMaxDamage() == durability[index]
                            && piece.isValidRepairItem(built, f) && !piece.isValidRepairItem(built, new ItemStack(ModItems.PLATE_STEEL.get())),
                    "Wrong item, stats, durability, or repair after save for " + path);
            paidCloth -= (int) bill.stream().filter(stack -> stack.is(cloth)).count();
        }
        h.assertTrue(paidCloth == 0, "Full set did not use the original exact 24 cloth");
        MainRegistry.LOGGER.info("HBM_FIRE_PROXIMITY_CRAFT_PASS paidCloth=24 fourRecipes=true originalStats=true repairCloth=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "fire_proximity_damage")
    public static void fullSuitBlocksSmallFireHitsButNotOtherDamageOrMixedSets(GameTestHelper h) throws Exception {
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        player.setGameMode(GameType.SURVIVAL);
        CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(player);
        var pig = h.spawn(EntityType.PIG, new BlockPos(3, 1, 1));
        pig.setNoAi(true);
        try {
            boolean firstAid = ModList.get().isLoaded("firstaid");
            Object limbs = firstAid ? Class.forName("ichttt.mods.firstaid.common.util.CommonUtils")
                    .getMethod("getDamageModel", net.minecraft.world.entity.player.Player.class).invoke(null, player) : null;
            h.assertTrue(!firstAid || limbs != null, "Real First Aid limb model missing");
            wear(player);
            h.assertTrue(RespiratorItem.blockGlare(player) && ArmorUtil.checkAsbestosChestProtection(player)
                            && !ArmorUtil.checkForHaz2(player) && !ArmorUtil.checkForHazmat(player),
                    "Fire gear lost its glare/dust protection or gained an unintended chemical seal");
            var fire = player.damageSources().onFire();
            var leakage = new LivingHurtEvent(player, fire, 15);
            PowerArmorHandlers.onLivingHurt(leakage);
            h.assertTrue(Math.abs(leakage.getAmount() - .5F) < 1e-5, "Fire did not subtract 10 and reduce the remainder by 90%");
            var magic = new LivingHurtEvent(player, player.damageSources().magic(), 15);
            PowerArmorHandlers.onLivingHurt(magic);
            h.assertTrue(magic.getAmount() == 15, "Fire gear reduced unrelated damage");
            float before = health(player, limbs);
            player.hurt(fire, 9);
            h.assertTrue(health(player, limbs) == before, "Small fire hit escaped into real health or limbs");
            player.invulnerableTime = 0;
            player.hurt(fire, 15);
            h.assertTrue(health(player, limbs) < before, "Strong fire hit was canceled completely instead of reduced");
            before = health(player, limbs);
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            h.assertTrue(ArmorUtil.checkAsbestosChestProtection(player), "Chestplate alone no longer blocks airborne asbestos");
            player.invulnerableTime = 0;
            player.hurt(fire, 3);
            h.assertTrue(health(player, limbs) < before, "Mixed armor kept fire resistance");

            wear(pig);
            float animalHealth = pig.getHealth();
            pig.hurt(pig.damageSources().lava(), 4);
            h.assertTrue(pig.getHealth() == animalHealth, "Full set did not protect a non-player wearer");
            pig.invulnerableTime = 0;
            pig.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            pig.hurt(pig.damageSources().lava(), 4);
            h.assertTrue(pig.getHealth() < animalHealth, "Mob without the complete set retained resistance");
            MainRegistry.LOGGER.info("HBM_FIRE_PROXIMITY_DAMAGE_PASS firstAid={} threshold=true leakage=true mixedRejected=true mobWearer=true", firstAid);
        } finally {
            player.discard();
            pig.discard();
        }
        h.succeed();
    }

    private static void wear(LivingEntity entity) {
        var armor = pieces();
        for (int index = 0; index < armor.size(); index++) entity.setItemSlot(SLOTS[index], new ItemStack(armor.get(index)));
    }

    private static float health(net.minecraft.world.entity.player.Player player, Object limbs) throws Exception {
        return limbs == null ? player.getHealth() : ArmorGameTests.totalLimbHealth(limbs);
    }
}
