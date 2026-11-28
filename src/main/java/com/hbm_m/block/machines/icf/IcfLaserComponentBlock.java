package com.hbm_m.block.machines.icf;

import com.hbm_m.block.ModBlocks;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/** The six original laser-component metadata identities, now stable block IDs. */
public final class IcfLaserComponentBlock extends Block {
    public enum Kind { CASING, PORT, CELL, EMITTER, CAPACITOR, TURBO }
    private final Kind kind;
    public IcfLaserComponentBlock(Properties properties,Kind kind){super(properties);this.kind=kind;}
    public Kind kind(){return kind;}
    public static @Nullable Kind kind(Block block){return block instanceof IcfLaserComponentBlock component?component.kind:null;}
    public static Block block(Kind kind){return switch(kind){
        case CASING->ModBlocks.ICF_LASER_CASING.get();case PORT->ModBlocks.ICF_LASER_PORT.get();
        case CELL->ModBlocks.ICF_LASER_CELL.get();case EMITTER->ModBlocks.ICF_LASER_EMITTER.get();
        case CAPACITOR->ModBlocks.ICF_LASER_CAPACITOR.get();case TURBO->ModBlocks.ICF_LASER_TURBOCHARGER.get();
    };}
}
