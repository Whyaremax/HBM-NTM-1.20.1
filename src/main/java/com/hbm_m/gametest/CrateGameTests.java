package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.compat.TaczCrateLoot;
import com.hbm_m.item.ModItems;
import com.mojang.authlib.GameProfile;
import dev.architectury.event.events.common.InteractionEvent;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_crates")
@PrefixGameTestTemplate(false)
public final class CrateGameTests {
    @GameTest(template = "empty")
    public static void cratesGiveLootOnceAndTaczCanRollCustomPacks(GameTestHelper h) throws Exception {
        for (Block block : new Block[]{ModBlocks.CRATE_CONSERVE.get(), ModBlocks.CRATE_CAN.get()}) {
            var loot = open(h, block);
            h.assertTrue(loot.stream().filter(ItemStack::isEdible).mapToInt(ItemStack::getCount).sum() >= 2,
                    "A canned-goods crate did not give food");
        }
        var loot = open(h, ModBlocks.CRATE_WEAPON.get());
        boolean tacz = ModList.get().isLoaded("tacz");
        h.assertTrue(!Boolean.getBoolean("hbm_m.expectTacz") || tacz, "TaCZ fixture not loaded");
        if (!tacz) {
            h.assertTrue(loot.stream().anyMatch(stack -> stack.is(Items.CROSSBOW))
                    && loot.stream().anyMatch(stack -> stack.is(Items.ARROW)), "No usable weapon fallback");
        } else {
            var gun = Class.forName("com.tacz.guns.api.item.IGun");
            var gunId = gun.getMethod("getGunId", ItemStack.class);
            h.assertTrue(loot.stream().anyMatch(stack -> gun.isInstance(stack.getItem())), "Weapon crate did not spawn a TaCZ weapon");
            var custom = ResourceLocation.tryParse(System.getProperty("hbm_m.expectTaczGun", ""));
            if (custom != null && !custom.getPath().isEmpty()) {
                var random = RandomSource.create(42);
                boolean found = false;
                for (int i = 0; i < 2048 && !found; i++) {
                    var stack = TaczCrateLoot.roll(random);
                    found = gun.isInstance(stack.getItem()) && custom.equals(gunId.invoke(stack.getItem(), stack));
                }
                h.assertTrue(found, "TaCZ loot never produced the installed custom-pack gun " + custom);
            }
        }
        h.succeed();
    }

    private static java.util.List<ItemStack> open(GameTestHelper h, Block crate) {
        var pos = new BlockPos(2, 2, 2);
        var at = h.absolutePos(pos);
        var level = h.getLevel();
        var player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "[hbm-crate-test]"));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CROWBAR.get()));
        h.setBlock(pos, crate);
        InteractionEvent.RIGHT_CLICK_BLOCK.invoker().click(player, InteractionHand.MAIN_HAND, at, Direction.UP);
        h.assertTrue(level.isEmptyBlock(at), "Crowbar did not consume the crate");
        var bounds = new AABB(at).inflate(1);
        var entities = level.getEntitiesOfClass(ItemEntity.class, bounds);
        InteractionEvent.RIGHT_CLICK_BLOCK.invoker().click(player, InteractionHand.MAIN_HAND, at, Direction.UP);
        h.assertTrue(level.getEntitiesOfClass(ItemEntity.class, bounds).size() == entities.size(), "Opening the same crate twice duplicated loot");
        var loot = entities.stream().map(ItemEntity::getItem).map(ItemStack::copy).toList();
        entities.forEach(ItemEntity::discard);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return loot;
    }
}
