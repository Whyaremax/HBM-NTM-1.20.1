package com.hbm_m.block;

import com.hbm_m.item.tags_and_tiers.ModIngots;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Explicit construction materials; blast resistance and ambient shielding are separate ratings. */
public enum DefenseMaterial {
    SUPER(15, 1000, .90F), SUPER_M0(12, 800, .85F), SUPER_M1(11, 600, .75F),
    SUPER_M2(10, 400, .65F), SUPER_M3(9, 240, .50F), RUBBLE(6, 20, 0),
    REBAR(8, 240, .40F), STONE(6, 100, 0), GLASS(4, 25, 0),
    BRICK(8, 300, 0), COMPOUND(9, 400, 0), OBSIDIAN_BRICK(8, 120, 0),
    DUCRETE(10, 500, .90F), DUCRETE_BRICK(10, 750, .95F), DUCRETE_REINFORCED(12, 1000, .98F),
    LAMINATE(6, 300, .85F), LEAD_GLASS(3, 25, .80F), LEAD(5, 50, .99F),
    BUNKER_DOOR(10, 1200, .95F);

    private final float hardness;
    private final float resistance;
    private final float shielding;

    DefenseMaterial(float hardness, float resistance, float shielding) {
        this.hardness = hardness;
        this.resistance = resistance;
        this.shielding = shielding;
    }

    public float resistance() { return resistance; }
    public float shielding() { return shielding; }

    public BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.copy(Blocks.STONE).strength(hardness, resistance).requiresCorrectToolForDrops();
    }

    public BlockBehaviour.Properties glass() {
        return BlockBehaviour.Properties.copy(Blocks.GLASS).strength(hardness, resistance);
    }

    public BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(hardness, resistance).requiresCorrectToolForDrops();
    }

    public static DefenseMaterial of(BlockState state) {
        return of(state.getBlock());
    }

    public static DefenseMaterial of(Block block) {
        return Lookup.MATERIALS.get(block);
    }

    public static boolean closedBunkerDoor(BlockGetter level, BlockPos pos, BlockState state) {
        if (state.getValue(DoorBlock.OPEN)) return false;
        boolean bottom = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
        BlockState mate = level.getBlockState(bottom ? pos.above() : pos.below());
        return mate.is(state.getBlock()) && !mate.getValue(DoorBlock.OPEN)
                && mate.getValue(DoorBlock.HALF) != state.getValue(DoorBlock.HALF)
                && mate.getValue(DoorBlock.FACING) == state.getValue(DoorBlock.FACING)
                && mate.getValue(DoorBlock.HINGE) == state.getValue(DoorBlock.HINGE);
    }

    // Registration runs before this lookup is needed, including on dedicated servers.
    private static final class Lookup {
        private static final Map<Block, DefenseMaterial> MATERIALS = build();

        private static Map<Block, DefenseMaterial> build() {
            var materials = new IdentityHashMap<Block, DefenseMaterial>();
            add(materials, SUPER, ModBlocks.CONCRETE_SUPER, ModBlocks.CONCRETE_SUPER_SLAB, ModBlocks.CONCRETE_SUPER_STAIRS);
            add(materials, SUPER_M0, ModBlocks.CONCRETE_SUPER_M0, ModBlocks.CONCRETE_SUPER_M0_SLAB, ModBlocks.CONCRETE_SUPER_M0_STAIRS);
            add(materials, SUPER_M1, ModBlocks.CONCRETE_SUPER_M1, ModBlocks.CONCRETE_SUPER_M1_SLAB, ModBlocks.CONCRETE_SUPER_M1_STAIRS);
            add(materials, SUPER_M2, ModBlocks.CONCRETE_SUPER_M2, ModBlocks.CONCRETE_SUPER_M2_SLAB, ModBlocks.CONCRETE_SUPER_M2_STAIRS);
            add(materials, SUPER_M3, ModBlocks.CONCRETE_SUPER_M3, ModBlocks.CONCRETE_SUPER_M3_SLAB, ModBlocks.CONCRETE_SUPER_M3_STAIRS);
            add(materials, RUBBLE, ModBlocks.CONCRETE_SUPER_BROKEN, ModBlocks.CONCRETE_SUPER_BROKEN_SLAB, ModBlocks.CONCRETE_SUPER_BROKEN_STAIRS);
            add(materials, REBAR, ModBlocks.CONCRETE_REBAR, ModBlocks.CONCRETE_REBAR_ALT, ModBlocks.CONCRETE_REBAR_SLAB, ModBlocks.CONCRETE_REBAR_STAIRS);
            add(materials, STONE, ModBlocks.REINFORCED_STONE, ModBlocks.REINFORCED_STONE_SLAB, ModBlocks.REINFORCED_STONE_STAIRS);
            add(materials, GLASS, ModBlocks.REINFORCED_GLASS, ModBlocks.REINFORCED_GLASS_PANE);
            add(materials, BRICK, ModBlocks.REINFORCED_BRICK);
            add(materials, COMPOUND, ModBlocks.BRICK_COMPOUND);
            add(materials, OBSIDIAN_BRICK, ModBlocks.BRICK_OBSIDIAN, ModBlocks.BRICK_OBSIDIAN_SLAB, ModBlocks.BRICK_OBSIDIAN_STAIRS);
            add(materials, DUCRETE, ModBlocks.DUCRETE);
            add(materials, DUCRETE_BRICK, ModBlocks.BRICK_DUCRETE, ModBlocks.BRICK_DUCRETE_SLAB, ModBlocks.BRICK_DUCRETE_STAIRS);
            add(materials, DUCRETE_REINFORCED, ModBlocks.REINFORCED_DUCRETE);
            add(materials, LAMINATE, ModBlocks.REINFORCED_LAMINATE, ModBlocks.REINFORCED_LAMINATE_PANE);
            add(materials, LEAD_GLASS, ModBlocks.GLASS_LEAD);
            add(materials, LEAD, ModBlocks.getIngotBlock(ModIngots.LEAD));
            add(materials, BUNKER_DOOR, ModBlocks.DOOR_BUNKER);
            return materials;
        }

        @SafeVarargs
        private static void add(Map<Block, DefenseMaterial> materials, DefenseMaterial material, RegistrySupplier<Block>... blocks) {
            for (var block : blocks) materials.put(block.get(), material);
        }
    }
}
