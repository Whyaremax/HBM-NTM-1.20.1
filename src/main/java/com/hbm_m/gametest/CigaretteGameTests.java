package com.hbm_m.gametest;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.item.ModItems;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_consumables")
@PrefixGameTestTemplate(false)
public final class CigaretteGameTests {
    @GameTest(template = "empty", batch = "consumables")
    public static void cigaretteUseConsumesOneAndRespectsRadiationToggle(GameTestHelper h) {
        var level = h.getLevel();
        var player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "[hbm-cigarette-test]"));
        var item = ModItems.CIGARETTE.get();
        var stack = new ItemStack(item, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        item.use(level, player, InteractionHand.MAIN_HAND);
        h.assertTrue(player.isUsingItem() && player.getUseItemRemainingTicks() == 30 && stack.getCount() == 2,
                "Right-click did not start the full cigarette use");
        player.stopUsingItem();
        h.assertTrue(stack.getCount() == 2 && HbmLivingProps.getRadiation(player) == 0, "Canceled use paid or irradiated");
        var witness = EntityType.ZOMBIE.create(level);
        var cfg = ModClothConfig.get();
        boolean original = cfg.enableRadiation;
        try {
            cfg.enableRadiation = true;
            HbmLivingProps.setRadiation(witness, 0);
            item.finishUsingItem(stack, level, witness);
            h.assertTrue(stack.getCount() == 1 && HbmLivingProps.getRadiation(witness) == 100
                    && HbmLivingProps.getAsbestos(witness) == 0, "Completed use lost its dose or added lung exposure");
            cfg.enableRadiation = false;
            item.finishUsingItem(stack, level, witness);
            cfg.enableRadiation = true;
            h.assertTrue(stack.isEmpty() && HbmLivingProps.getRadiation(witness) == 100, "Radiation-off still added a dose");
        } finally {
            cfg.enableRadiation = original;
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
        h.succeed();
    }
}
