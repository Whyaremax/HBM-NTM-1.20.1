package com.hbm_m.satellite;

import com.hbm_m.lib.RefStrings;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Explicit legacy survey targets. Forge tags must not turn the lens into a general-purpose ore detector. */
public enum NeutrinoTarget {
    ALEXANDRITE(0x00FFFF, 1, "ore_alexandrite"),
    OIL(0xA0A0A0, 300, "ore_oil"),
    BEDROCK_OIL(0xA0A0A0, 300, "ore_bedrock_oil", "bedrock_oil"),
    COLTAN(0xA0A000, 5, "ore_coltan"),
    SCHIST(0x8080FF, 5000, "stone_gneiss"),
    AUSTRALIUM(0xFFFF00, 1000, "ore_australium"),
    END_PORTAL(0x40B080, 1, "minecraft:end_portal_frame"),
    VOLCANO(0xFF4000, 1, "volcano_core"),
    PINK_LOG(0xFF00FF, 1, "pink_log"),
    TREASURE(0xFF0000, 1, "bobblehead"),
    CRATE(0xA03939, 1, "deco_loot", "crate_ammo", "crate_can"),
    BEDROCK_ORE(0xFF0000, 1, "ore_bedrock_mineral");

    private final int rgb;
    private final int rarity;
    private final String[] blocks;

    NeutrinoTarget(int rgb, int rarity, String... blocks) {
        this.rgb = rgb;
        this.rarity = rarity;
        this.blocks = blocks;
    }

    private static final class Lookup {
        static final Map<Block, NeutrinoTarget> BLOCKS = new IdentityHashMap<>();
        static {
            for (NeutrinoTarget target : values()) for (String name : target.blocks) {
                var id = name.contains(":") ? ResourceLocation.tryParse(name) : RefStrings.resourceLocation(name);
                BuiltInRegistries.BLOCK.getOptional(id).ifPresent(block -> BLOCKS.put(block, target));
            }
        }
    }

    public static NeutrinoTarget of(BlockState state) { return Lookup.BLOCKS.get(state.getBlock()); }
    public int rgb() { return rgb; }
    public int rarity() { return rarity; }
    public String translationKey() { return "marker.hbm_m.neutrino." + name().toLowerCase(java.util.Locale.ROOT); }
}
