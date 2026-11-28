package com.hbm_m.gametest;

import java.util.List;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.AnvilBlockEntity;
import com.hbm_m.blockentity.machines.BlastFurnaceBlockEntity;
import com.hbm_m.inventory.menu.AnvilMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.special.HotMeteoriteIngot;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.main.MainRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class MeteoriteMetallurgyGameTests {
    private MeteoriteMetallurgyGameTests() {}

    private static ItemStack ingot(ModIngots kind, int count) {
        return new ItemStack(ModItems.getIngot(kind).get(), count);
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "meteorite_metallurgy")
    public static void meteoriteBlendPaysForBothAlloyBranches(GameTestHelper h) {
        var s = ItemStack.EMPTY;
        var powder = WatzProgressionGameTests.craft(h, "meteorite/blend", List.of(
                new ItemStack(ModItems.getPowders(ModPowders.IRON).get()),
                new ItemStack(ModItems.COPPER_POWDER.get()),
                new ItemStack(ModItems.LITHIUM_POWDER.get()),
                new ItemStack(ModItems.QUARTZ_POWDER.get()), s, s, s, s, s));
        h.assertTrue(powder.is(ModItems.getPowder(ModIngots.METEORITE).get()) && powder.getCount() == 4,
                "Original four-powder blend is not loaded");
        var manager = h.getLevel().getRecipeManager();
        var furnace = new net.minecraft.world.SimpleContainer(powder.copyWithCount(1));
        h.assertTrue(manager.getRecipeFor(RecipeType.SMELTING, furnace, h.getLevel()).isEmpty()
                        && manager.getRecipeFor(RecipeType.BLASTING, furnace, h.getLevel()).isEmpty(),
                "Vanilla cooking still bypasses the cobalt invoice");

        var alloying = new BlockPos(2, 1, 2);
        h.setBlock(alloying, ModBlocks.BLAST_FURNACE.get());
        var machine = (BlastFurnaceBlockEntity) h.getBlockEntity(alloying);
        var storage = machine.getInventory();
        storage.setStackInSlot(0, new ItemStack(Items.COAL_BLOCK, 2));
        storage.setStackInSlot(1, ingot(ModIngots.COBALT, 4));
        storage.setStackInSlot(2, powder);
        for (int i = 0; i < 2_400; i++) machine.tick(h.getLevel(), machine.getBlockPos(), machine.getBlockState());
        var meteorite = storage.getStackInSlot(3);
        h.assertTrue(meteorite.is(ModItems.getIngot(ModIngots.METEORITE).get()) && meteorite.getCount() == 4
                        && storage.getStackInSlot(1).isEmpty() && storage.getStackInSlot(2).isEmpty(),
                "Blast Furnace did not consume one cobalt and one blend per ingot: " + meteorite);
        var parent = meteorite.split(2);
        storage.setStackInSlot(3, ItemStack.EMPTY);
        storage.setStackInSlot(1, ingot(ModIngots.SATURNITE, 2));
        storage.setStackInSlot(2, parent);
        for (int i = 0; i < 2_400; i++) machine.tick(h.getLevel(), machine.getBlockPos(), machine.getBlockState());
        var starmetal = storage.getStackInSlot(3);
        h.assertTrue(starmetal.is(ModItems.getIngot(ModIngots.STARMETAL).get()) && starmetal.getCount() == 4
                        && storage.getStackInSlot(1).isEmpty() && storage.getStackInSlot(2).isEmpty(),
                "Blast Furnace did not consume one Saturnite and one meteorite per two Starmetal: " + starmetal);

        var reheat = new BlockPos(4, 1, 2);
        h.setBlock(reheat, Blocks.FURNACE);
        var heater = (FurnaceBlockEntity) h.getBlockEntity(reheat);
        heater.setItem(0, meteorite);
        heater.setItem(1, new ItemStack(Items.COAL));
        for (int i = 0; i < 500; i++) FurnaceBlockEntity.serverTick(h.getLevel(),
                heater.getBlockPos(), heater.getBlockState(), heater);
        var hot = heater.getItem(2);
        h.assertTrue(hot.is(ModItems.getIngot(ModIngots.METEORITE_HOT).get()) && hot.getCount() == 2
                        && HotMeteoriteIngot.heat(hot) == 200 && heater.getItem(0).isEmpty(),
                "Ordinary furnace did not reheat both genuine meteorite outputs");
        var hammer = new BlockPos(3, 1, 3);
        h.setBlock(hammer, ModBlocks.ANVIL_DESH.get());
        var anvil = (AnvilBlockEntity) h.getBlockEntity(hammer);
        Player wearer = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(hammer.above()));
        try {
            var one = heater.removeItem(2, 1);
            var other = heater.removeItem(2, 1);
            anvil.getItemHandler().setStackInSlot(0, one);
            anvil.getItemHandler().setStackInSlot(1, other);
            var menu = new AnvilMenu(1, wearer.getInventory(), anvil);
            menu.clicked(38, 0, ClickType.PICKUP, wearer);
            var forged = menu.getCarried();
            h.assertTrue(forged.is(ModItems.getIngot(ModIngots.METEORITE_FORGED_HOT).get()) && forged.getCount() == 1
                            && anvil.getItemHandler().getStackInSlot(0).isEmpty()
                            && anvil.getItemHandler().getStackInSlot(1).isEmpty(),
                    "Taking the actual smithing output did not consume both source ingots");
            wearer.getInventory().setItem(0, forged);
            advance(wearer, 200);
            h.assertTrue(wearer.getInventory().getItem(0).is(ModItems.getIngot(ModIngots.METEORITE_FORGED).get()),
                    "Carried forged ingot did not cool into the FAU ingredient");
        } finally {
            wearer.discard();
        }
        MainRegistry.LOGGER.info("HBM_METEORITE_METALLURGY_PASS blended=true cobaltPaid=true starmetalPaid=true actualFurnace=true actualAnvilTake=true cooledFauInput=true");
        h.succeed();
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "meteorite_heat")
    public static void meteoriteHeatSurvivesSaveAndSetsAnvilEligibility(GameTestHelper h) {
        var pos = new BlockPos(2, 1, 2);
        var wearer = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(pos.above()));
        try {
            var inv = wearer.getInventory();
            inv.setItem(0, ingot(ModIngots.METEORITE_HOT, 1));
            advance(wearer, 100);
            var half = ItemStack.of(inv.getItem(0).save(new CompoundTag()));
            h.assertTrue(HotMeteoriteIngot.heat(half) == 100 && HotMeteoriteIngot.canForge(half), "Half heat lost in persistence");
            advance(wearer, 1);
            var tooCold = inv.getItem(0).copy();
            h.assertTrue(HotMeteoriteIngot.heat(tooCold) == 99, "Inventory cooling did not advance");
            var fresh = ingot(ModIngots.METEORITE_HOT, 1);
            h.setBlock(pos, ModBlocks.ANVIL_STEEL.get());
            var anvil = (AnvilBlockEntity) h.getBlockEntity(pos);
            anvil.getItemHandler().setStackInSlot(0, half.copy());
            anvil.getItemHandler().setStackInSlot(1, fresh.copy());
            h.assertTrue(anvil.getItemHandler().getStackInSlot(2).isEmpty(), "Tier-two anvil accepted tier-three forging");
            h.setBlock(pos, Blocks.AIR);
            h.setBlock(pos, ModBlocks.ANVIL_DESH.get());
            anvil = (AnvilBlockEntity) h.getBlockEntity(pos);
            anvil.getItemHandler().setStackInSlot(1, fresh);
            anvil.getItemHandler().setStackInSlot(0, tooCold);
            h.assertTrue(anvil.getItemHandler().getStackInSlot(2).isEmpty(), "A 49% hot ingot bypassed the minimum heat");
            anvil.getItemHandler().setStackInSlot(0, ingot(ModIngots.METEORITE, 1));
            h.assertTrue(anvil.getItemHandler().getStackInSlot(2).isEmpty(), "A cold ingot bypassed the reheat step");
            anvil.getItemHandler().setStackInSlot(0, half);
            var preview = anvil.getItemHandler().getStackInSlot(2).copy();
            h.assertTrue(HotMeteoriteIngot.heat(preview) == 150,
                    "Anvil failed to inherit the mean heat: " + preview + ", heat=" + HotMeteoriteIngot.heat(preview));
            var menu = new AnvilMenu(1, inv, anvil);
            menu.clicked(38, 0, ClickType.PICKUP, wearer);
            h.assertTrue(HotMeteoriteIngot.heat(menu.getCarried()) == 150, "Actual take changed the previewed heat");
            var named = ingot(ModIngots.METEORITE_HOT, 3);
            named.setHoverName(Component.literal("Stack provenance"));
            inv.setItem(InventoryIndex.OFF_HAND, named);
            advance(wearer, 200);
            var cooled = inv.getItem(InventoryIndex.OFF_HAND);
            h.assertTrue(cooled.is(ModItems.getIngot(ModIngots.METEORITE).get()) && cooled.getCount() == 3
                            && cooled.getHoverName().getString().equals("Stack provenance"),
                    "Cooling lost count/provenance or ignored the offhand");
        } finally {
            wearer.discard();
        }
        MainRegistry.LOGGER.info("HBM_METEORITE_HEAT_PASS tierGate=true coldRejected=true boundary50=true inherited150=true save=true offhandAndStack=true");
        h.succeed();
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "meteorite_preview")
    public static void anvilPreviewIsNeverAnInventoryItemOrBlockDrop(GameTestHelper h) {
        var at = new BlockPos(2, 1, 2);
        h.setBlock(at, ModBlocks.ANVIL_DESH.get());
        var anvil = (AnvilBlockEntity) h.getBlockEntity(at);
        var handler = anvil.getItemHandler();
        handler.setStackInSlot(0, ingot(ModIngots.METEORITE_HOT, 1));
        handler.setStackInSlot(1, ingot(ModIngots.METEORITE_HOT, 1));
        h.assertTrue(handler.getStackInSlot(2).is(ModItems.getIngot(ModIngots.METEORITE_FORGED_HOT).get()), "Fixture needs one unpaid preview");
        var saved = anvil.saveWithoutMetadata();
        h.assertTrue(saved.getCompound("inventory").getList("Items", net.minecraft.nbt.Tag.TAG_COMPOUND).size() == 2,
                "The result preview was serialized as an owned item");
        var legacy = saved.copy();
        var fakeOldPreview = handler.getStackInSlot(2).save(new CompoundTag());
        fakeOldPreview.putInt("Slot", 2);
        legacy.getCompound("inventory").getList("Items", net.minecraft.nbt.Tag.TAG_COMPOUND).add(fakeOldPreview);
        anvil.load(legacy);
        h.assertTrue(handler.getStackInSlot(2).isEmpty(), "A saved preview became an actual item on reload");
        anvil.updateCrafting();
        h.assertTrue(!handler.getStackInSlot(2).isEmpty(), "Legitimate preview did not rebuild from the two inputs");
        var bounds = new net.minecraft.world.phys.AABB(h.absolutePos(at)).inflate(1);
        var earlierDrops = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, bounds)
                .stream().map(net.minecraft.world.entity.item.ItemEntity::getUUID)
                .collect(java.util.stream.Collectors.toSet());
        h.setBlock(at, Blocks.AIR);
        var drops = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, bounds,
                entity -> !earlierDrops.contains(entity.getUUID()));
        h.assertTrue(drops.stream().map(net.minecraft.world.entity.item.ItemEntity::getItem)
                        .filter(s -> s.is(ModItems.getIngot(ModIngots.METEORITE_HOT).get())).mapToInt(ItemStack::getCount).sum() == 2
                        && drops.stream().noneMatch(drop -> drop.getItem().is(ModItems.getIngot(ModIngots.METEORITE_FORGED_HOT).get())),
                "Breaking the anvil produced unexpected drops: " + drops.stream()
                        .map(net.minecraft.world.entity.item.ItemEntity::getItem).toList());
        MainRegistry.LOGGER.info("HBM_METEORITE_PREVIEW_PASS notSaved=true migratedOldOutput=true noFreeBlockDrop=true");
        h.succeed();
    }

    private static void advance(Player player, int ticks) {
        for (int i = 0; i < ticks; i++) player.getInventory().tick();
    }

    private static final class InventoryIndex {
        private static final int OFF_HAND = 40;
    }
}
