package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.item.ModItems;
import com.hbm_m.worldgen.DepthDepositConfiguration;
import com.hbm_m.worldgen.DepthDepositFeature;
import com.hbm_m.worldgen.ModWorldGen;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class DepthDepositGameTests {
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("hbm_m",path); }
    private static DepthDepositConfiguration config() { return new DepthDepositConfiguration(ModBlocks.DEPTH_BORAX.get().defaultBlockState(),ModBlocks.STONE_DEPTH.get().defaultBlockState(),5,.8D); }
    private static BlockPos fill(GameTestHelper h) {
        var level=h.getLevel();var at=h.absolutePos(new BlockPos(12,0,12)).atY(level.getMinBuildHeight()+2);
        // Explicit disposable fixture generation, not production forced loading.
        for(int x=-6;x<=6;x++)for(int z=-6;z<=6;z++){
            level.getChunkAt(at.offset(x,0,z));
            for(int y=level.getMinBuildHeight();y<=level.getMinBuildHeight()+8;y++)
                level.setBlock(new BlockPos(at.getX()+x,y,at.getZ()+z),(y<=level.getMinBuildHeight()+4?Blocks.BEDROCK:Blocks.DEEPSLATE).defaultBlockState(),2);
        }return at;
    }
    private static int count(GameTestHelper h,BlockPos center,Block block){int result=0;for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++)for(int y=h.getLevel().getMinBuildHeight();y<=center.getY()+5;y++)
        if(h.getLevel().getBlockState(new BlockPos(center.getX()+x,y,center.getZ()+z)).is(block))result++;return result;}

    @GameTest(template="solar_facility",batch="depth_deposit")
    public static void registeredBoraxFeatureActuallyGeneratesMineableCoreAndProtectsBottomAndForeignBlocks(GameTestHelper h){
        var level=h.getLevel();var center=fill(h);var chest=center.east();var air=center.west();var existingOre=center.north();
        level.setBlock(chest,Blocks.CHEST.defaultBlockState(),2);level.setBlock(air,Blocks.AIR.defaultBlockState(),2);level.setBlock(existingOre,Blocks.IRON_ORE.defaultBlockState(),2);
        boolean previous=ModClothConfig.get().enableDepthDeposits;
        try{
            ModClothConfig.get().enableDepthDeposits=true;
            var registered=level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(id("depth_borax"));
            h.assertTrue(registered!=null&&registered.feature()==ModWorldGen.DEPTH_DEPOSIT.get()&&registered.config() instanceof DepthDepositConfiguration,"Borax is not a real registered configured feature");
            var source=(DepthDepositConfiguration)registered.config();
            h.assertTrue(source.radius()==5&&source.fill()==.8D&&source.ore().is(ModBlocks.DEPTH_BORAX.get())&&source.filler().is(ModBlocks.STONE_DEPTH.get()),"Borax lost its source radius/fill/host-shell definition");
            h.assertTrue(new DepthDepositFeature().place(source,level,level.getChunkSource().getGenerator(),RandomSource.create(2026),center),"Original deposit geometry placed no actual ore");
            h.assertTrue(count(h,center,ModBlocks.DEPTH_BORAX.get())>0&&count(h,center,ModBlocks.STONE_DEPTH.get())>0,"Generated deposit omitted ore or its depth-stone shell");
            for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++)h.assertTrue(level.getBlockState(new BlockPos(center.getX()+x,level.getMinBuildHeight(),center.getZ()+z)).is(Blocks.BEDROCK),"Depth generation punctured the sealed dimension floor");
            h.assertTrue(level.getBlockState(chest).is(Blocks.CHEST)&&level.getBlockEntity(chest)!=null&&level.getBlockState(air).isAir()&&level.getBlockState(existingOre).is(Blocks.IRON_ORE),"Deposit overwrote structures, air or another resource");
            var drops=Block.getDrops(source.ore(),level,center,null,null,new ItemStack(Items.DIAMOND_PICKAXE));
            int borax=drops.stream().filter(stack->stack.is(ModItems.BORAX.get())).mapToInt(ItemStack::getCount).sum();
            h.assertTrue(borax>=3&&borax<=5,"Actually generated ore did not have its real survival borax loot");h.succeed();
        }finally{ModClothConfig.get().enableDepthDeposits=previous;}
    }
    @GameTest(template="solar_facility",batch="depth_deposit")
    public static void worldgenToggleStopsOnlyNewDepositWritesAndLeavesRecipesAvailable(GameTestHelper h){
        var level=h.getLevel();var center=fill(h);boolean previous=ModClothConfig.get().enableDepthDeposits;
        try{
            ModClothConfig.get().enableDepthDeposits=false;
            h.assertTrue(!new DepthDepositFeature().place(config(),level,level.getChunkSource().getGenerator(),RandomSource.create(2026),center)
                    &&count(h,center,ModBlocks.DEPTH_BORAX.get())==0&&count(h,center,ModBlocks.STONE_DEPTH.get())==0,"Disabled depth generation still wrote a deposit");
            h.assertTrue(level.getRecipeManager().byKey(id("chemplant/resource_borax_refining")).isPresent(),"Disabling generation removed borax progression recipes");h.succeed();
        }finally{ModClothConfig.get().enableDepthDeposits=previous;}
    }
    @GameTest(template="empty",batch="depth_deposit")
    public static void defaultOverworldBiomeReallyIncludesBoraxPlacementAndInvalidDefinitionsFailClosed(GameTestHelper h){
        var plains=h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).get(Biomes.PLAINS);
        h.assertTrue(plains!=null&&plains.getGenerationSettings().features().stream().flatMap(set->set.stream())
                .anyMatch(holder->holder.unwrapKey().map(key->key.location().equals(id("depth_borax_placed"))).orElse(false)),"Configured borax feature is inert: not actually attached to the default Overworld biome");
        for(double invalid:new double[]{Double.NaN,Double.POSITIVE_INFINITY,0,2}){
            try{new DepthDepositConfiguration(config().ore(),config().filler(),5,invalid);throw new AssertionError("Invalid deposit fill accepted");}catch(IllegalArgumentException expected){}
        }
        try{new DepthDepositConfiguration(config().ore(),config().filler(),9,.8);throw new AssertionError("Unbounded radius accepted");}catch(IllegalArgumentException expected){}
        h.succeed();
    }
}
