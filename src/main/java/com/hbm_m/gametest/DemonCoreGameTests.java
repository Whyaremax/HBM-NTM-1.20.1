package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.AnvilBlockEntity;
import com.hbm_m.hazard.HazardRegistry;
import com.hbm_m.hazard.HazardSystem;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class DemonCoreGameTests {
    private static final ResourceLocation RECIPE = ResourceLocation.fromNamespaceAndPath("hbm_m", "anvil/oil/craft_demon_core_open");
    private static final BlockPos FLOOR = new BlockPos(2, 1, 2);

    private DemonCoreGameTests() {}

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "demon_core", timeoutTicks = 200)
    public static void anvilToWorldLandingToFauChest(GameTestHelper h) {
        buildFloor(h);
        var position = new BlockPos(1, 1, 1);
        var wearer = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(position.above()));
        var open = ModItems.DEMON_CORE_OPEN.get();
        var inputCore = ModItems.MAN_CORE.get();
        var ingot = ModItems.getIngot(ModIngots.BERYLLIUM).get();
        var screwdriver = ModItems.SCREWDRIVER.get();
        ItemStack crafted;
        try {
            var inv = wearer.getInventory();
            inv.setItem(0, new ItemStack(inputCore, 2));
            inv.setItem(1, new ItemStack(ingot, 7));
            inv.setItem(2, new ItemStack(screwdriver));
            h.setBlock(position, ModBlocks.ANVIL_STEEL.get());
            var steel = (AnvilBlockEntity) h.getBlockEntity(position);
            steel.setSelectedRecipeId(RECIPE);
            ListTag snapshot = inv.save(new ListTag());
            h.assertTrue(!steel.craft(wearer, true) && snapshot.equals(inv.save(new ListTag())), "Tier-two anvil paid a tier-three invoice");

            h.setBlock(position, Blocks.AIR);
            h.setBlock(position, ModBlocks.ANVIL_DESH.get());
            var desh = (AnvilBlockEntity) h.getBlockEntity(position);
            desh.setSelectedRecipeId(RECIPE);
            h.assertTrue(desh.craft(wearer, true), "The minimum supported anvil tier did not craft the suspended core");
            h.assertTrue(count(inv.items, inputCore) == 1 && count(inv.items, ingot) == 3
                    && count(inv.items, screwdriver) == 0 && count(inv.items, open) == 1, "Anvil did not debit the exact legacy invoice");
            crafted = inv.items.stream().filter(s -> s.is(open)).findFirst().orElseThrow().copy();
        } finally {
            wearer.discard();
        }
        var falling = drop(h, crafted, 6);
        h.runAtTickTime(4, () -> h.assertTrue(falling.getItem().is(open)
                && count(items(h), screwdriver) == 0, "The suspended component transformed in midair"));
        h.runAtTickTime(75, () -> {
            var closed = ModItems.DEMON_CORE_CLOSED.get();
            var drops = items(h);
            h.assertTrue(falling.getItem().is(closed) && count(drops, closed) == 1 && count(drops, screwdriver) == 1
                    && count(drops, open) == 0, "A real landing did not settle the core and refund exactly one screwdriver");
            var hotItem = falling.getItem();
            h.assertTrue(HazardSystem.getHazardLevelFromStack(hotItem, HazardRegistry.RADIATION)
                    > HazardSystem.getHazardLevelFromStack(crafted, HazardRegistry.RADIATION), "Closed core lost its stronger HBM exposure");
            var p = new ItemStack(ModItems.PLATE_ARMOR_FAU.get());
            var m = new ItemStack(ModItems.MOTOR_DESH.get());
            var chest = WatzProgressionGameTests.craft(h, "armor/fau_plate", List.of(
                    m, hotItem.copy(), m, p, new ItemStack(ModItems.STARMETAL_CHESTPLATE.get()), p,
                    p, new ItemStack(ModBlocks.ANCIENT_SCRAP.get()), p));
            h.assertTrue(chest.is(FauGameTests.pieces().get(1)), "Settled core did not match the real FAU chest recipe");
            MainRegistry.LOGGER.info("HBM_DEMON_CORE_FAU_PASS originalTier=true exactDebit=true realLanding=true toolRefund=true chest=true");
            h.succeed();
        });
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "demon_core_reload", timeoutTicks = 160)
    public static void savedCoreStackLandsWithoutDuplication(GameTestHelper h) {
        buildFloor(h);
        var open = new ItemStack(ModItems.DEMON_CORE_OPEN.get(), 3);
        open.setHoverName(Component.literal("PPE fixture"));
        var falling = drop(h, open, 4);
        var snapshot = falling.saveWithoutId(new CompoundTag());
        snapshot.remove("UUID");
        falling.discard();
        var restored = EntityType.ITEM.create(h.getLevel());
        if (restored == null) throw new AssertionError("Cannot create restored item entity");
        restored.load(snapshot);
        h.assertTrue(h.getLevel().addFreshEntity(restored), "Cannot place the restored dropped stack");
        h.runAtTickTime(100, () -> {
            var drops = items(h);
            var closed = ModItems.DEMON_CORE_CLOSED.get();
            h.assertTrue(count(drops, closed) == 3 && count(drops, ModItems.SCREWDRIVER.get()) == 3 && count(drops, open.getItem()) == 0,
                    "Saved stack did not settle exactly once per item: " + drops);
            h.assertTrue(drops.stream().filter(s -> s.is(closed)).allMatch(s -> s.hasCustomHoverName()
                    && s.getHoverName().getString().equals("PPE fixture")), "Settling changed the saved item name");
            MainRegistry.LOGGER.info("HBM_DEMON_CORE_SAVE_PASS itemEntityReload=true threeCores=true threeToolRefunds=true customName=true");
            h.succeed();
        });
    }

    private static void buildFloor(GameTestHelper h) {
        for (int x = 0; x <= 5; x++) for (int z = 0; z <= 5; z++) h.setBlock(new BlockPos(x, FLOOR.getY(), z), Blocks.STONE);
        // Keep ejected screwdrivers in this fixture's ticking landing bay, not
        // in the neighboring world's void or outside the test's observation box.
        for (int x = 0; x <= 5; x++) for (int z = 0; z <= 5; z++) {
            if (x == 0 || x == 5 || z == 0 || z == 5) {
                h.setBlock(new BlockPos(x, FLOOR.getY() + 1, z), Blocks.GLASS);
                h.setBlock(new BlockPos(x, FLOOR.getY() + 2, z), Blocks.GLASS);
            }
        }
    }

    private static ItemEntity drop(GameTestHelper h, ItemStack stack, int height) {
        var pos = Vec3.atBottomCenterOf(h.absolutePos(FLOOR.above(height)));
        var entity = new ItemEntity(h.getLevel(), pos.x(), pos.y(), pos.z(), stack, 0, 0, 0);
        entity.setDefaultPickUpDelay();
        h.assertTrue(h.getLevel().addFreshEntity(entity), "Cannot drop the suspended component in the test world");
        return entity;
    }

    private static List<ItemStack> items(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(FLOOR)).inflate(4, 10, 4))
                .stream().map(ItemEntity::getItem).toList();
    }

    private static int count(List<ItemStack> items, Item item) {
        return items.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }
}
