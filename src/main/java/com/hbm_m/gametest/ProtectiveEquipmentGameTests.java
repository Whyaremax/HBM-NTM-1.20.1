package com.hbm_m.gametest;

import java.util.List;

import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.FilterCarrier;
import com.hbm_m.item.protection.HazmatKitItem;
import com.hbm_m.item.protection.RespiratorFilterItem.Protection;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.radiation.PlayerHandler;
import com.hbm_m.util.ContaminationUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class ProtectiveEquipmentGameTests {
    private static final int CENTER = ArmorTableMenu.SLOT_ARMOR_IN;
    private static final int MASK = ArmorModificationHelper.helmet_only;
    private static final int LINER = ArmorModificationHelper.cladding;
    private static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "ppe_table")
    public static void tableCladdingReducesActualDoseAndCanBeRemoved(GameTestHelper h) {
        var player = player(h);
        try {
            var table = openTable(h, player);
            ItemStack chest = new ItemStack(Items.IRON_CHESTPLATE);
            double base = HazmatRegistry.getResistance(chest);
            place(h, player, table, CENTER, chest);
            for (ItemStack liner : List.of(new ItemStack(ModItems.PAINT_CLADDING.get()), new ItemStack(ModItems.RUBBER_CLADDING.get()),
                    new ItemStack(ModItems.LEAD_CLADDING.get()), new ItemStack(ModItems.DESH_CLADDING.get()),
                    new ItemStack(ModItems.GHIORSIUM_CLADDING.get()))) {
                var linerItem = liner.getItem();
                var recipe = h.getLevel().getRecipeManager().byKey(id("armor/" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(linerItem).getPath()));
                h.assertTrue(recipe.isPresent() && !recipe.get().isIncomplete(), "Missing cladding recipe: " + liner);
                place(h, player, table, LINER, liner);
                double value = ((com.hbm_m.armormod.item.ItemModRadProtection) linerItem).getProtectionValue();
                h.assertTrue(Math.abs(HazmatRegistry.getResistance(table.getSlot(CENTER).getItem()) - base - value) < 0.0001,
                        "Installed " + liner + " does not affect gameplay resistance");
                if (linerItem == ModItems.LEAD_CLADDING.get()) {
                    var worn = ItemStack.of(table.getSlot(CENTER).getItem().save(new CompoundTag()));
                    player.setItemSlot(EquipmentSlot.CHEST, worn);
                    takeDose(player, ContaminationUtil.ContaminationType.CREATIVE);
                    float expected = Math.round(500 * Math.pow(10, -base - value)) / 10.0F;
                    h.assertTrue(Math.abs(PlayerHandler.getPlayerRads(player) - expected) < 0.001,
                            "Player got " + PlayerHandler.getPlayerRads(player) + " RAD; expected " + expected);
                    h.assertTrue(Math.abs(ArmorModificationHelper.getTotalAbsoluteRadProtection(worn) - base - value) < 0.0001,
                            "Tooltip and dose calculation disagree or double-count the liner");
                    takeDose(player, ContaminationUtil.ContaminationType.RAD_BYPASS);
                    h.assertTrue(PlayerHandler.getPlayerRads(player) == 50F, "Cladding improperly stopped bypass radiation");
                    player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                }
                table.clicked(LINER, 0, ClickType.PICKUP, player);
                h.assertTrue(table.getCarried().is(linerItem) && table.getSlot(LINER).getItem().isEmpty()
                        && HazmatRegistry.getCladding(table.getSlot(CENTER).getItem()) == 0, "Liner removal left protection behind");
                table.setCarried(ItemStack.EMPTY);
            }
            table.clicked(CENTER, 0, ClickType.PICKUP, player);
            var removed = table.getCarried();
            removed.getOrCreateTag().putFloat("hfr_cladding", 10.0F);
            h.assertTrue(HazmatRegistry.getResistance(removed) == base, "An unchecked numeric tag acted like installed cladding");
            table.setCarried(ItemStack.EMPTY);
        } finally { cleanup(h, player); }
        MainRegistry.LOGGER.info("HBM_PPE_CLADDING_PASS actualTable=true wearAndDose=true bypassUnchanged=true");
        h.succeed();
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "ppe_table")
    public static void mountedRespiratorSurvivesHotbarSwapAndKeepsFilterWear(GameTestHelper h) {
        var player = player(h);
        try {
            var table = openTable(h, player);
            place(h, player, table, CENTER, new ItemStack(Items.IRON_CHESTPLATE));
            var standard = new ItemStack(ModItems.ATTACHMENT_MASK.get());
            h.assertFalse(table.getSlot(MASK).mayPlace(standard), "Mount fits non-helmet armor");
            table.clicked(CENTER, 0, ClickType.PICKUP, player);
            table.setCarried(ItemStack.EMPTY);
            place(h, player, table, CENTER, new ItemStack(ModItems.HAZMAT_HELMET.get()));
            h.assertFalse(table.getSlot(MASK).mayPlace(standard), "Mount shadowed a built-in port");
            table.clicked(CENTER, 0, ClickType.PICKUP, player);
            table.setCarried(ItemStack.EMPTY);
            place(h, player, table, CENTER, new ItemStack(Items.IRON_HELMET));
            place(h, player, table, MASK, standard);
            player.getInventory().setItem(1, new ItemStack(ModItems.ATTACHMENT_MASK_MONO.get()));
            table.clicked(MASK, 1, ClickType.SWAP, player);
            h.assertTrue(FilterCarrier.getMountedMask(table.getSlot(CENTER).getItem()).is(ModItems.ATTACHMENT_MASK_MONO.get())
                            && player.getInventory().getItem(1).is(ModItems.ATTACHMENT_MASK.get()), "Number-key swap lost a mount or kept the old one");

            var inbound = new ItemStack(Items.GOLDEN_HELMET);
            ArmorModificationHelper.applyMod(inbound, new ItemStack(ModItems.ATTACHMENT_MASK.get()));
            player.getInventory().setItem(1, inbound);
            table.clicked(CENTER, 1, ClickType.SWAP, player);
            h.assertTrue(table.getSlot(MASK).getItem().is(ModItems.ATTACHMENT_MASK.get())
                            && FilterCarrier.getMountedMask(player.getInventory().getItem(1)).is(ModItems.ATTACHMENT_MASK_MONO.get()),
                    "Number-key helmet swap cleared the incoming mount or transferred the outgoing one");
            table.clicked(CENTER, 0, ClickType.QUICK_MOVE, player);
            h.assertTrue(table.getSlot(MASK).getItem().isEmpty(), "A copied attachment stayed in the menu when the helmet was taken");
            var equipped = player.getItemBySlot(EquipmentSlot.HEAD);
            h.assertTrue(equipped.is(Items.GOLDEN_HELMET), "Shift-click did not return the upgraded helmet to the player");
            player.closeContainer();

            var filter = new ItemStack(ModItems.GAS_MASK_FILTER.get());
            filter.setDamageValue(filter.getMaxDamage() - 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, filter);
            player.gameMode.useItem(player, h.getLevel(), filter, InteractionHand.MAIN_HAND);
            h.assertTrue(player.getMainHandItem().isEmpty(), "Mounted helmet did not accept exactly one cartridge");
            h.assertTrue(RespiratorItem.blockExposure(player, Protection.LUNG_GAS), "Mounted filter failed to block HBM gas");
            var loaded = ItemStack.of(equipped.save(new CompoundTag()));
            var restoredFilter = FilterCarrier.getFilter(FilterCarrier.getMountedMask(loaded));
            h.assertTrue(restoredFilter.getDamageValue() == restoredFilter.getMaxDamage() - 1,
                    "Wear was lost when the nested attachment was serialized");
            player.setItemSlot(EquipmentSlot.HEAD, loaded);
            h.assertTrue(RespiratorItem.blockExposure(player, Protection.LUNG_GAS)
                            && !RespiratorItem.blockExposure(player, Protection.LUNG_GAS), "Mounted filter did not pay for its final use");
            h.assertTrue(FilterCarrier.getMountedMask(loaded).is(ModItems.ATTACHMENT_MASK.get()), "Exhaustion removed the helmet mount itself");
        } finally { cleanup(h, player); }
        MainRegistry.LOGGER.info("HBM_PPE_MOUNT_PASS actualTable=true swapsSafe=true nestedCartridgeWear=true");
        h.succeed();
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "ppe_kits")
    public static void hazmatKitsPackCleanSuitsAndReturnOldArmor(GameTestHelper h) {
        var player = player(h);
        try {
            for (var item : List.of(ModItems.HAZMAT_KIT.get(), ModItems.HAZMAT_RED_KIT.get(), ModItems.HAZMAT_GREY_KIT.get())) {
                var kit = (HazmatKitItem) item;
                var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
                    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
                    @Override public boolean stillValid(Player player) { return true; }
                }, 3, 3);
                var pieces = kit.unpackedPieces();
                for (int i = 0; i < pieces.size(); i++) grid.setItem(i, pieces.get(i));
                grid.setItem(4, new ItemStack(Items.PAPER));
                var level = h.getLevel();
                var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow();
                var loaded = recipe.assemble(grid, level.registryAccess());
                h.assertTrue(loaded.is(kit), "Wrong kit from a clean matching set");
                grid.getItem(0).enchant(Enchantments.BINDING_CURSE, 1);
                h.assertFalse(recipe.matches(grid, level), "Packing accepted an enchanted helmet and would lose its tag");

                var previous = new ItemStack(Items.DIAMOND_HELMET);
                previous.enchant(Enchantments.BINDING_CURSE, 1);
                player.setItemSlot(EquipmentSlot.HEAD, previous);
                player.setItemInHand(InteractionHand.MAIN_HAND, loaded);
                h.assertFalse(player.gameMode.useItem(player, level, loaded, InteractionHand.MAIN_HAND).consumesAction(),
                        "Hazmat kit bypassed Curse of Binding");
                previous.removeTagKey("Enchantments");
                previous.setDamageValue(14);
                // Fill storage to exercise the owned drop fallback when old armor has nowhere to go.
                for (int i = 1; i < player.getInventory().items.size(); i++) player.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
                player.gameMode.useItem(player, level, loaded, InteractionHand.MAIN_HAND);
                h.assertTrue(player.getMainHandItem().isEmpty(), "Hazmat kit was not consumed");
                for (int i = 0; i < ARMOR.size(); i++) h.assertTrue(player.getItemBySlot(ARMOR.get(i)).is(pieces.get(i).getItem()),
                        "Hazmat kit omitted equipment slot " + ARMOR.get(i));
                var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(player.blockPosition()).inflate(3),
                        drop -> drop.getItem().is(Items.DIAMOND_HELMET) && drop.getItem().getDamageValue() == 14);
                h.assertTrue(drops.size() == 1, "Old helmet was lost, repaired, or duplicated on equip");
                drops.get(0).discard();
            }
        } finally { cleanup(h, player); }
        MainRegistry.LOGGER.info("HBM_PPE_HAZMAT_KIT_PASS allThreeSets=true actualCraft=true bindingAndInventoryPreserved=true");
        h.succeed();
    }

    private static ServerPlayer player(GameTestHelper h) {
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 1, 1)));
        p.setGameMode(GameType.SURVIVAL);
        p.tickCount = 201;
        return p;
    }

    static ArmorTableMenu openTable(GameTestHelper h, ServerPlayer player) {
        BlockPos local = new BlockPos(1, 1, 0);
        h.setBlock(local, ModBlocks.ARMOR_TABLE.get());
        BlockPos pos = h.absolutePos(local);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        h.getLevel().getBlockState(pos).use(h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        if (!(player.containerMenu instanceof ArmorTableMenu table)) throw new AssertionError("Placement did not open the real armor table");
        return table;
    }

    static void place(GameTestHelper h, ServerPlayer player, ArmorTableMenu menu, int slot, ItemStack item) {
        h.assertTrue(menu.getSlot(slot).mayPlace(item), "Unexpected rejection from real armor table slot " + slot + ": " + item);
        menu.setCarried(item);
        menu.clicked(slot, 0, ClickType.PICKUP, player);
        h.assertTrue(menu.getCarried().isEmpty() && menu.getSlot(slot).hasItem(), "Armor table did not take the item");
    }

    private static void takeDose(ServerPlayer player, ContaminationUtil.ContaminationType type) {
        PlayerHandler.setPlayerRads(player, 0F);
        ContaminationUtil.contaminate(player, ContaminationUtil.HazardType.RADIATION, type, 50F);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("hbm_m", path);
    }

    private static void cleanup(GameTestHelper h, ServerPlayer player) {
        player.closeContainer();
        PlayerHandler.setPlayerRads(player, 0F);
        h.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
    }
}
