package com.hbm_m.block.generic;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.radiation.ChunkRadiationManager;
import com.hbm_m.util.ArmorUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.phys.Vec3;

/** Visible HBM-owned, removable toxic mud. Ordinary materials are harmless away from this spill. */
public final class WatzMudBlock extends LiquidBlock {
    public WatzMudBlock(Properties properties){super(()->(FlowingFluid)ModFluids.WATZ.getSource(),properties);}
    private void schedule(LevelAccessor level,BlockPos pos,BlockState state){level.scheduleTick(pos,state.getFluidState().getType(),15);}
    @Override public void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moving){schedule(level,pos,state);}
    @Override public void neighborChanged(BlockState state,Level level,BlockPos pos,Block changed,BlockPos from,boolean moving){schedule(level,pos,state);}
    @Override public BlockState updateShape(BlockState state,Direction direction,BlockState neighbor,LevelAccessor level,BlockPos pos,BlockPos other){schedule(level,pos,state);return state;}
    @Override public boolean isRandomlyTicking(BlockState state){return true;}
    @Override public void randomTick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){
        var config=ModClothConfig.get();
        if(config.enableRadiation&&config.enableNuclearRadiation){
            float existing=ChunkRadiationManager.getRadiation(level,pos.getX(),pos.getY(),pos.getZ());
            if(existing<25)ChunkRadiationManager.incrementRad(level,pos.getX(),pos.getY(),pos.getZ(),Math.min(.1F,25-existing));
        }
        if(!config.watzMudCorrosion)return;
        for(Direction direction:Direction.values()){
            BlockPos at=pos.relative(direction);if(!level.hasChunkAt(at))continue;
            BlockState target=level.getBlockState(at);var id=BuiltInRegistries.BLOCK.getKey(target.getBlock());
            // A deliberate local spill, never a tag-wide item hazard. Restrict
            // legacy material reactions to actual vanilla blocks, not guessed
            // third-party machines sharing a material/tag/sound category.
            if(!id.getNamespace().equals("minecraft")||target.isAir())continue;
            Block replacement=null;
            if(target.is(Blocks.STONE)||target.is(Blocks.STONE_BRICKS)||target.is(Blocks.STONE_BRICK_STAIRS)||target.is(Blocks.STONE_SLAB)){
                if(random.nextInt(20)==0)replacement=Blocks.COBBLESTONE;
            }else if(target.is(Blocks.COBBLESTONE)){
                if(random.nextInt(15)==0)replacement=Blocks.GRAVEL;
            }else if(target.is(Blocks.SANDSTONE)){
                if(random.nextInt(5)==0)replacement=Blocks.SAND;
            }else if(target.is(Blocks.TERRACOTTA)||target.is(BlockTags.TERRACOTTA)){
                if(random.nextInt(10)==0)replacement=Blocks.CLAY;
            }else if(target.is(BlockTags.LOGS)||target.is(BlockTags.PLANKS)||target.is(BlockTags.WOODEN_STAIRS)||target.is(BlockTags.WOODEN_SLABS)
                    ||target.is(BlockTags.LEAVES)||target.is(BlockTags.WOOL)||target.is(Blocks.CACTUS)||target.is(Blocks.CAKE)
                    ||target.is(Blocks.GLASS)||target.is(Blocks.GLASS_PANE)||target.getBlock() instanceof StainedGlassBlock
                    ||target.getBlock() instanceof StainedGlassPaneBlock||target.is(Blocks.ICE)||target.is(Blocks.PACKED_ICE)
                    ||target.is(Blocks.SNOW)||target.is(Blocks.SNOW_BLOCK)||target.is(Blocks.SPONGE)||target.is(Blocks.WET_SPONGE)
                    ||target.is(Blocks.VINE)||target.is(Blocks.COBWEB)||target.getBlock().getExplosionResistance()<1.2F){replacement=Blocks.AIR;}
            if(replacement!=null)level.setBlock(at,replacement.defaultBlockState(),3);
        }
    }
    @Override public void entityInside(BlockState state,Level level,BlockPos pos,Entity entity){
        entity.makeStuckInBlock(state,new Vec3(.25,.1,.25));
        if(!level.isClientSide&&level.getGameTime()%20==0&&ModClothConfig.get().enableToxicGasHazard
                &&entity instanceof LivingEntity living&&!(living instanceof Player player&&player.isCreative())&&!ArmorUtil.checkForHazmat(living))
            living.hurt(level.damageSources().magic(),8);
    }
}
