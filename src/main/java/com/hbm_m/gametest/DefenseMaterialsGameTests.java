package com.hbm_m.gametest;

import com.hbm_m.block.DefenseMaterial;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.radiation.AmbientRadiationShield;
import com.hbm_m.radiation.ChunkRadiationManager;
import com.hbm_m.radiation.LocalRadiation;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_defense")
@PrefixGameTestTemplate(false)
public final class DefenseMaterialsGameTests {
    @GameTest(template = "empty", batch = "defense_materials")
    public static void actualCraftingAndStonecuttingReachDefenseMaterials(GameTestHelper h) {
        ItemLike concrete = ModBlocks.CONCRETE.get();
        ItemLike rough = ModBlocks.CONCRETE_REBAR.get();
        ItemLike steel = ModItems.PLATE_STEEL.get();
        ItemLike lead = ModItems.PLATE_LEAD.get();
        craft(h, "crafting/concrete_rebar", "CICIRICIC",
                Map.of('C', concrete, 'I', Blocks.IRON_BARS, 'R', ModBlocks.REBAR.get()), rough, 5);
        craft(h, "crafting/concrete_super", "RSRSOSRSR", Map.of('R', rough, 'S', steel, 'O', Blocks.OBSIDIAN),
                ModBlocks.CONCRETE_SUPER.get(), 4);
        craft(h, "crafting/glass_lead", "GLGLSLGLG", Map.of('G', ModBlocks.REINFORCED_GLASS.get(), 'L', lead, 'S', steel),
                ModBlocks.GLASS_LEAD.get(), 4);
        craft(h, "crafting/ducrete", "CLCLULCLC", Map.of('C', concrete, 'L', lead, 'U', ModItems.NUGGET_U238.get()),
                ModBlocks.DUCRETE.get(), 4);
        craft(h, "crafting/door_bunker", "SSSLLLSSS", Map.of('S', steel, 'L', lead), ModBlocks.DOOR_BUNKER.get(), 1);
        for (String shape : new String[]{"concrete_super_m0", "concrete_super_slab", "concrete_super_stairs",
                "concrete_super_m3_stairs", "concrete_super_broken_slab"}) {
            var recipe = h.getLevel().getRecipeManager().byKey(id("stonecutting/" + shape)).orElseThrow();
            h.assertTrue(recipe.getType() == RecipeType.STONECUTTING && !recipe.getResultItem(h.getLevel().registryAccess()).isEmpty(),
                    "Missing defensive stonecutting output: " + shape);
        }
        MainRegistry.LOGGER.info("HBM_DEFENSE_CRAFT_PASS");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "defense_materials", timeoutTicks = 120)
    public static void actualBlastKeepsHardenedBlocksButDestroysRubbleAndOrdinaryStone(GameTestHelper h) {
        var hardened = ModBlocks.CONCRETE_SUPER.get();
        var rubble = ModBlocks.CONCRETE_SUPER_BROKEN.get();
        var slab = ModBlocks.CONCRETE_SUPER_SLAB.get();
        h.assertTrue(hardened.getExplosionResistance() == 1000F && slab.getExplosionResistance() == 1000F
                        && rubble.getExplosionResistance() == 20F && DefenseMaterial.of(hardened) == DefenseMaterial.SUPER,
                "Block blast resistance is not the published rating");
        BlockPos center = new BlockPos(3, 210, 3);
        h.setBlock(center.north(), hardened);
        h.setBlock(center.south(), slab);
        h.setBlock(center.west(), rubble);
        h.setBlock(center.east(), Blocks.STONE);
        var level = h.getLevel();
        var explosions = ExplosionService.get(level.getServer());
        var job = explosions.enqueue(level, id("gametest/defense"), h.absolutePos(center), 8, false, false, false, 0, false);
        h.succeedWhen(() -> {
            h.assertTrue(explosions.find(job).isEmpty(), "Blast job is still running");
            h.assertBlockPresent(hardened, center.north());
            h.assertBlockPresent(slab, center.south());
            h.assertBlockNotPresent(rubble, center.west());
            h.assertBlockNotPresent(Blocks.STONE, center.east());
            MainRegistry.LOGGER.info("HBM_DEFENSE_BLAST_PASS");
        });
    }

    @GameTest(template = "empty", batch = "defense_materials", timeoutTicks = 140)
    public static void localSourceUsesActualWallsAndDealsDifferentDoseInsideOneChunk(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos origin = h.absolutePos(BlockPos.ZERO);
        BlockPos source = new BlockPos(8 - (origin.getX() & 15), 200, 8 - (origin.getZ() & 15));
        BlockPos shielded = source.east(2);
        BlockPos open = source.west(2);
        h.assertTrue(new net.minecraft.world.level.ChunkPos(h.absolutePos(shielded))
                        .equals(new net.minecraft.world.level.ChunkPos(h.absolutePos(open))),
                "Both radiation witnesses must actually be in the same chunk");
        Pig behindWall = witness(h, shielded);
        Pig unshielded = witness(h, open);
        h.setBlock(source.east(), ModBlocks.GLASS_LEAD.get());
        h.setBlock(source, ModBlocks.PLUTONIUM_BLOCK.get());
        h.assertTrue(ChunkRadiationManager.getRadiation(level, h.absolutePos(source).getX(), h.absolutePos(source).getY(),
                        h.absolutePos(source).getZ()) == 0F, "Placed source still writes coarse chunk radiation");
        h.runAtTickTime(40, () -> {
            float bare = LocalRadiation.doseRate(level, h.absolutePos(open));
            float screened = LocalRadiation.doseRate(level, h.absolutePos(shielded));
            h.assertTrue(bare > 0 && Math.abs(screened - bare * .2F) < .0001F,
                    "Same-range witnesses on opposite sides of the same source did not receive different rates");
            float outside = HbmLivingProps.getRadiation(unshielded);
            float inside = HbmLivingProps.getRadiation(behindWall);
            h.assertTrue(outside > 0F && inside > 0F && inside < outside * .30F,
                    "The positional sample did not reach actual entity dosing");
            h.setBlock(source.east(), Blocks.AIR);
        });
        h.runAtTickTime(55, () -> {
            float bare = LocalRadiation.doseRate(level, h.absolutePos(open));
            h.assertTrue(Math.abs(bare - LocalRadiation.doseRate(level, h.absolutePos(shielded))) < .0001F,
                    "Opening the wall did not restore exposure to the live source");
            h.setBlock(source, Blocks.AIR);
        });
        h.runAtTickTime(65, () -> {
            h.assertTrue(LocalRadiation.doseRate(level, h.absolutePos(open)) == 0F, "Removed emitter left a ghost source");
            MainRegistry.LOGGER.info("HBM_DEFENSE_LOCAL_RADIATION_PASS");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "defense_materials")
    public static void falloutRespectsSealedRoomsButNotPartialBlocksOrDiagonalHoles(GameTestHelper h) {
        var hardened = ModBlocks.CONCRETE_SUPER.get();
        BlockPos center = new BlockPos(4, 194, 4);
        BlockPos absolute = h.absolutePos(center);
        var level = h.getLevel();
        for (int dx = -2; dx <= 2; dx++) for (int dy = -2; dy <= 2; dy++) for (int dz = -2; dz <= 2; dz++) {
            if (Math.abs(dx) == 2 || Math.abs(dy) == 2 || Math.abs(dz) == 2)
                h.setBlock(center.offset(dx, dy, dz), hardened);
        }
        BlockPos offAxis = center.offset(2, 0, 1);
        var slab = ModBlocks.CONCRETE_SUPER_SLAB.get();
        h.setBlock(offAxis, slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE));
        h.runAtTickTime(10, () -> {
            h.assertTrue(Math.abs(AmbientRadiationShield.apply(level, absolute, 100F) - 10F) < .001F,
                    "Sealed Super Concrete room did not reduce fallout");
            h.setBlock(offAxis, slab);
        });
        h.runAtTickTime(20, () -> {
            h.assertTrue(AmbientRadiationShield.apply(level, absolute, 100F) == 100F,
                    "A half-block hole was counted as a sealed wall");
            h.setBlock(offAxis, ModBlocks.GLASS_LEAD.get());
        });
        h.runAtTickTime(30, () -> {
            h.assertTrue(Math.abs(AmbientRadiationShield.apply(level, absolute, 100F) - 20F) < .001F,
                    "A sealed room should use its weakest full shielding material");
            var door = ModBlocks.DOOR_BUNKER.get().defaultBlockState();
            level.setBlock(h.absolutePos(offAxis), door, 2);
            level.setBlock(h.absolutePos(offAxis.above()), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
        });
        h.runAtTickTime(40, () -> {
            h.assertTrue(Math.abs(AmbientRadiationShield.apply(level, absolute, 100F) - 10F) < .001F,
                    "A closed bunker door did not complete the shielding shell");
            var lower = h.getBlockState(offAxis).setValue(DoorBlock.OPEN, true);
            var upper = h.getBlockState(offAxis.above()).setValue(DoorBlock.OPEN, true);
            level.setBlock(h.absolutePos(offAxis), lower, 2);
            level.setBlock(h.absolutePos(offAxis.above()), upper, 2);
        });
        h.runAtTickTime(50, () -> {
            h.assertTrue(AmbientRadiationShield.apply(level, absolute, 100F) == 100F, "An open bunker door still counted as a shield");
            MainRegistry.LOGGER.info("HBM_DEFENSE_AMBIENT_PASS");
            h.succeed();
        });
    }

    private static Pig witness(GameTestHelper h, BlockPos pos) {
        var pig = EntityType.PIG.create(h.getLevel());
        pig.setNoAi(true);
        pig.setNoGravity(true);
        pig.moveTo(Vec3.atBottomCenterOf(h.absolutePos(pos)));
        h.getLevel().addFreshEntity(pig);
        return pig;
    }

    private static void craft(GameTestHelper h, String path, String pattern, Map<Character, ItemLike> keys, ItemLike result, int count) {
        var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 3, 3);
        for (int i = 0; i < pattern.length(); i++) grid.setItem(i, new ItemStack(keys.get(pattern.charAt(i))));
        var recipe = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow();
        var output = recipe.assemble(grid, h.getLevel().registryAccess());
        h.assertTrue(recipe.getId().equals(id(path)) && output.is(result.asItem()) && output.getCount() == count,
                "Ingredients matched an ambiguous or incorrect defense recipe for " + path);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("hbm_m", path);
    }
}
