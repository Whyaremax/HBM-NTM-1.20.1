package com.hbm_m.inventory.fluid;

import dev.architectury.core.fluid.ArchitecturyFlowingFluid;
import dev.architectury.core.fluid.ArchitecturyFluidAttributes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;

/** Viscous legacy mud with bounded neighbor access, not an inert aftermath placeholder. */
public final class WatzMudFluid {
    private WatzMudFluid() {}
    public static boolean surroundingsLoaded(Level level,BlockPos pos){
        // slopeFindDistance2 plus its next-cell probe stays within this margin.
        for(int x:new int[]{-3,3})for(int z:new int[]{-3,3})if(!level.hasChunkAt(pos.offset(x,0,z)))return false;
        return true;
    }
    public static final class Source extends ArchitecturyFlowingFluid.Source {
        public Source(ArchitecturyFluidAttributes attributes){super(attributes);}
        @Override public void tick(Level level,BlockPos pos,FluidState state){
            if(!surroundingsLoaded(level,pos)){level.scheduleTick(pos,this,15);return;}
            super.tick(level,pos,state);
        }
    }
    public static final class Flowing extends ArchitecturyFlowingFluid.Flowing {
        public Flowing(ArchitecturyFluidAttributes attributes){super(attributes);}
        @Override public void tick(Level level,BlockPos pos,FluidState state){
            if(!surroundingsLoaded(level,pos)){level.scheduleTick(pos,this,15);return;}
            super.tick(level,pos,state);
        }
    }
}
