package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachinePressBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.menu.BoxcarsMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.ModRecipes;
import com.hbm_m.worldgen.MeteorVaultStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class BoxcarsGameTests {
    private BoxcarsGameTests() {}

    @GameTest(template = "empty", batch = "boxcars")
    public static void vaultRegistersGeneratesReloadsAndHasOriginalLoot(GameTestHelper h) {
        var level = h.getLevel();
        var registries = level.registryAccess();
        var key = MeteorVaultStructure.KEY;
        var set = registries.registryOrThrow(Registries.STRUCTURE_SET)
                .getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, key.location()));
        var structure = registries.registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(key).value();
        var biomeRegistry = registries.registryOrThrow(Registries.BIOME);
        var plains = biomeRegistry.getHolderOrThrow(Biomes.PLAINS);
        var flat = new FlatLevelGeneratorSettings(Optional.of(HolderSet.direct(set)), plains, List.of());
        flat.getLayersInfo().add(new FlatLayerInfo(131, Blocks.STONE));
        flat.updateLayers();
        var generator = new FlatLevelSource(flat);
        var randomState = level.getChunkSource().randomState();
        var templates = level.getStructureManager();
        long seed = level.getSeed();
        h.assertTrue(set.value().structures().stream().anyMatch(row -> row.weight() > 0 && row.structure().is(key)),
                "The vault has no natural placement row");
        var placement = (RandomSpreadStructurePlacement) set.value().placement();
        var chunk = placement.getPotentialStructureChunk(seed, 40, -40);
        var config = ModClothConfig.get();
        boolean installed = config.enableMeteorVaults;
        try {
            config.enableMeteorVaults = false;
            h.assertFalse(structure.generate(registries, generator, generator.getBiomeSource(), randomState, templates,
                    seed, chunk, 0, level, structure.biomes()::contains).isValid(), "Disabled vault still generated");
            config.enableMeteorVaults = true;
            var start = structure.generate(registries, generator, generator.getBiomeSource(), randomState, templates,
                    seed, chunk, 0, level, structure.biomes()::contains);
            h.assertTrue(start.isValid(), "Vault could not start in Overworld plains");
            var ctx = StructurePieceSerializationContext.fromLevel(level);
            var reloaded = StructureStart.loadStaticStart(ctx, start.createTag(ctx, chunk), seed);
            h.assertTrue(reloaded != null && reloaded.isValid(), "Vault structure did not reload");
            var piece = (MeteorVaultStructure.VaultPiece) reloaded.getPieces().get(0);
            var clip = new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(),
                    chunk.getMaxBlockX(), level.getMaxBuildHeight() - 1, chunk.getMaxBlockZ());
            level.getChunk(chunk.x, chunk.z);
            reloaded.placeInChunk(level, level.structureManager(), generator, RandomSource.create(11), clip, chunk);
            var chest = (ChestBlockEntity) level.getBlockEntity(piece.lootPos());
            h.assertTrue(chest != null && MeteorVaultStructure.LOOT.toString().equals(chest.saveWithoutMetadata().getString("LootTable")),
                    "Vault did not attach the loot to its actual chest");
            int surface = piece.getBoundingBox().maxY() - 3;
            int floor = piece.lootPos().getY() - 1;
            var wallBlock = level.getBlockState(piece.lootPos().below());
            var polished = com.hbm_m.block.ModBlocks.METEOR_POLISHED.get();
            var appropriateTool = new ItemStack(Items.IRON_PICKAXE);
            h.assertTrue(wallBlock.is(polished) && appropriateTool.isCorrectToolForDrops(wallBlock)
                            && net.minecraft.world.level.block.Block.getDrops(wallBlock, level, piece.lootPos().below(),
                                null, null, appropriateTool).stream().anyMatch(drop -> drop.is(polished.asItem())),
                    "A natural vault's polished meteor cannot be harvested for the Meteor Battery");
            for (int y = floor + 1; y <= surface + 1; y++) {
                var ladderPos = new BlockPos(chunk.getMiddleBlockX(), y, chunk.getMiddleBlockZ() + 1);
                var ladder = level.getBlockState(ladderPos);
                h.assertTrue(ladder.is(Blocks.LADDER) && ladder.canSurvive(level, ladderPos), "Ladder disconnected at " + ladderPos);
            }
            h.assertTrue(level.isEmptyBlock(piece.lootPos().offset(0, 0, 2))
                    && level.isEmptyBlock(piece.lootPos().offset(0, 1, 2)), "Ladder does not open into the vault");
            h.assertTrue(level.getBlockState(piece.crabAssemblerPos()).is(com.hbm_m.block.ModBlocks.METEOR_SPAWNER.get())
                    && level.isEmptyBlock(piece.crabAssemblerPos().above())
                    && level.getBlockState(piece.lootPos().east(2)).is(com.hbm_m.block.ModBlocks.METEOR_BRICK_CHISELED.get())
                    && level.getBlockTicks().hasScheduledTick(piece.crabAssemblerPos(), com.hbm_m.block.ModBlocks.METEOR_SPAWNER.get()),
                    "New Meteor Vault lost its sealed, scheduled Cyber Crab bay on structure reload");
            CompoundTag packed = chest.saveWithoutMetadata();
            var chestReloaded = new ChestBlockEntity(piece.lootPos(), chest.getBlockState());
            chestReloaded.setLevel(level);
            chestReloaded.load(packed);
            chestReloaded.unpackLootTable(null);
            List<ItemStack> loot = new ArrayList<>();
            for (int i = 0; i < chestReloaded.getContainerSize(); i++) {
                if (!chestReloaded.getItem(i).isEmpty()) loot.add(chestReloaded.getItem(i));
            }
            h.assertTrue(loot.size() >= 2 && loot.size() <= 3, "Vault did not pay the original two or three treasure rolls");
            chest.unpackLootTable(null);
            CompoundTag looted = chest.saveWithoutMetadata();
            reloaded.placeInChunk(level, level.structureManager(), generator, RandomSource.create(19), clip, chunk);
            h.assertTrue(!looted.contains("LootTable") && looted.equals(chest.saveWithoutMetadata()),
                    "Second chunk placement refilled a looted chest");
            h.assertTrue(reachableLoot(level, piece.lootPos()).size() == 9, "Book or one of the eight stamps is absent from the live table");
        } finally {
            config.enableMeteorVaults = installed;
        }
        MainRegistry.LOGGER.info("HBM_BOXCARS_VAULT_PASS naturalPlacement=true originalLoot=true ladder=true reload=true noRefill=true");
        h.succeed();
    }

    static java.util.Set<Item> reachableLoot(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        var expected = new HashSet<Item>();
        expected.add(ModItems.BOOK_OF_.get());
        ModItems.BOXCAR_STAMPS.forEach(stamp -> expected.add(stamp.get()));
        var table = level.getServer().getLootData().getLootTable(MeteorVaultStructure.LOOT);
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .create(LootContextParamSets.CHEST);
        var seen = new HashSet<Item>();
        for (long salt = 1; salt <= 256 && seen.size() < expected.size(); salt++) {
            table.getRandomItems(params, salt).forEach(stack -> { if (expected.contains(stack.getItem())) seen.add(stack.getItem()); });
        }
        return seen;
    }

    @GameTest(template = "empty", batch = "boxcars")
    public static void printedBookUsesOriginalOrderedBillAndSafelyReturnsInputs(GameTestHelper h) {
        var level = h.getLevel();
        var at = new BlockPos(2, 2, 2);
        h.setBlock(at, ModBlocks.PRESS.get());
        var press = (MachinePressBlockEntity) h.getBlockEntity(at);
        var inv = press.getInventory();
        inv.setStackInSlot(0, new ItemStack(Items.CHARCOAL, 2));
        var pages = new ArrayList<ItemStack>();
        for (int i = 0; i < 8; i++) {
            var stamp = ModItems.BOXCAR_STAMPS.get(i).get();
            inv.setStackInSlot(1, new ItemStack(stamp));
            inv.setStackInSlot(2, new ItemStack(Items.PAPER));
            for (int tick = 0; tick < 600 && inv.getStackInSlot(3).isEmpty(); tick++) {
                MachinePressBlockEntity.tick(level, press.getBlockPos(), press.getBlockState(), press);
            }
            var page = inv.extractItem(3, 1, false);
            h.assertTrue(page.is(ModItems.BOXCAR_PAGES.get(i).get()) && page.getCount() == 1
                    && inv.getStackInSlot(2).isEmpty() && inv.getStackInSlot(1).is(stamp)
                    && inv.getStackInSlot(1).getDamageValue() == 0, "Printing stroke had wrong page or consumed the stamp");
            pages.add(page);
        }
        pages.add(new ItemStack(ModItems.EGG_BALEFIRE.get()));
        var book = WatzProgressionGameTests.craft(h, "crafting/book_of_boxcars", pages);
        h.assertTrue(book.is(ModItems.BOOK_OF_.get()) && book.getMaxStackSize() == 1, "Original book bill did not assemble");

        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(at));
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.OFF_HAND, book);
        book.use(level, player, InteractionHand.OFF_HAND);
        h.assertTrue(player.containerMenu instanceof BoxcarsMenu, "Offhand use did not open a server Book of Boxcars");
        var menu = (BoxcarsMenu) player.containerMenu;
        var pellet = ModItems.PELLET_CHARGED.get();
        var dineutronium = ModItems.getIngot(ModIngots.DINEUTRONIUM).get();
        var electronium = ModItems.getIngot(ModIngots.ELECTRONIUM).get();
        h.assertTrue(level.getRecipeManager().getAllRecipesFor(ModRecipes.BOXCARS_TYPE.get()).stream()
                .anyMatch(recipe -> recipe.getResultItem(level.registryAccess()).is(electronium)), "No live Boxcars recipe");
        menu.getSlot(1).set(new ItemStack(dineutronium, 2));
        menu.getSlot(2).set(new ItemStack(pellet, 2));
        menu.getSlot(3).set(new ItemStack(dineutronium, 2));
        menu.getSlot(4).set(new ItemStack(pellet, 2));
        h.assertTrue(menu.getSlot(0).getItem().isEmpty(), "Unordered ingredients crafted Electronium");
        menu.getSlot(1).set(new ItemStack(pellet, 2));
        menu.getSlot(4).set(new ItemStack(dineutronium, 2));
        h.assertTrue(menu.getSlot(0).getItem().is(electronium) && !menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT)),
                "Correct ordered ingredients did not preview a read-only output");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        h.assertTrue(menu.getCarried().is(electronium) && menu.getCarried().getCount() == 1,
                "Ordinary pick-up did not return exactly one ingot");
        for (int i = 1; i <= 4; i++) h.assertTrue(menu.getSlot(i).getItem().getCount() == 1, "Wrong input cost");

        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        h.assertTrue(!menu.stillValid(player) && !menu.getSlot(0).mayPickup(player) && menu.quickMoveStack(player, 0).isEmpty(),
                "Removing the Book did not revoke the preview");
        player.closeContainer();
        h.assertTrue(player.getInventory().countItem(pellet) == 2 && player.getInventory().countItem(dineutronium) == 2
                && player.getInventory().countItem(electronium) == 1, "Closing did not return the four remaining inputs");
        player.setItemInHand(InteractionHand.MAIN_HAND, book);
        book.use(level, player, InteractionHand.MAIN_HAND);
        menu = (BoxcarsMenu) player.containerMenu;
        for (int i = 1; i <= 4; i++) menu.getSlot(i).set(new ItemStack(i <= 2 ? pellet : dineutronium));
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            if (i != player.getInventory().selected) player.getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        }
        h.assertTrue(menu.quickMoveStack(player, 0).isEmpty() && menu.getSlot(0).getItem().is(electronium),
                "Full inventory paid for a shift-click it couldn't accept");
        player.getInventory().setItem(9, ItemStack.EMPTY);
        h.assertTrue(menu.quickMoveStack(player, 0).is(electronium) && menu.getSlot(0).getItem().isEmpty()
                && menu.quickMoveStack(player, 0).isEmpty() && player.getInventory().countItem(electronium) == 1,
                "Shift-click consumed or paid more than once");
        for (int i = 1; i <= 4; i++) h.assertTrue(menu.getSlot(i).getItem().isEmpty(), "Shift-click did not pay the complete bill");
        player.closeContainer();
        player.discard();
        MainRegistry.LOGGER.info("HBM_BOXCARS_PRINT_CRAFT_PASS pages=8 durableStamps=true orderedBill=true offhand=true fullInventory=true noDup=true");
        h.succeed();
    }
}
