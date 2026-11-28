package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.hazard.HazardRegistry;
import com.hbm_m.hazard.HazardSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Real gravity, entity persistence and self-loot; no polluted-mining penalty or tag hazard. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class OilSandGameTests {
    @GameTest(template="chimney_facility",batch="oil_sand",timeoutTicks=120)
    public static void actualOilSandFallsSurvivesEntityReloadAndDropsExactlyOneOriginalResource(GameTestHelper h){
        var floor=new BlockPos(10,1,10);var start=floor.above(10);h.setBlock(floor,Blocks.STONE);h.setBlock(start,ModBlocks.OIL_SAND.get());
        var area=new AABB(h.absolutePos(floor)).inflate(3,13,3);
        h.runAfterDelay(6,()->{
            var falling=h.getLevel().getEntitiesOfClass(FallingBlockEntity.class,area,entity->entity.getBlockState().is(ModBlocks.OIL_SAND.get()));
            h.assertTrue(falling.size()==1,"Oil sand did not create exactly one actual falling entity");
            var saved=falling.get(0).saveWithoutId(new CompoundTag());falling.get(0).discard();
            h.runAfterDelay(1,()->{
                var restored=EntityType.FALLING_BLOCK.create(h.getLevel());h.assertTrue(restored!=null,"Could not reconstruct vanilla falling entity");restored.load(saved);
                h.assertTrue(restored.getBlockState().is(ModBlocks.OIL_SAND.get())&&h.getLevel().addFreshEntity(restored),"Actual falling oil-sand save lost its block identity or duplicate guard");
            });
        });
        h.runAfterDelay(55,()->{
            var landed=h.absolutePos(floor.above());h.assertTrue(h.getLevel().getBlockState(landed).is(ModBlocks.OIL_SAND.get())&&h.getBlockState(start).isAir(),"Oil sand did not land on its real support");
            h.assertTrue(h.getLevel().getEntitiesOfClass(FallingBlockEntity.class,area,entity->entity.getBlockState().is(ModBlocks.OIL_SAND.get())).isEmpty(),"Oil-sand reload left duplicate falling entities");
            h.getLevel().destroyBlock(landed,true);
            var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,area,entity->entity.getItem().is(ModBlocks.OIL_SAND.get().asItem()));
            h.assertTrue(drops.stream().mapToInt(entity->entity.getItem().getCount()).sum()==1,"Oil-sand mining failed exact self-loot");
            var stack=new ItemStack(ModBlocks.OIL_SAND.get());h.assertTrue(HazardSystem.getHazardLevelFromStack(stack,HazardRegistry.RADIATION)==0,"Ordinary oil sand gained an unrelated radiation/mining hazard");
            for(var item:drops)item.discard();h.succeed();
        });
    }
}
