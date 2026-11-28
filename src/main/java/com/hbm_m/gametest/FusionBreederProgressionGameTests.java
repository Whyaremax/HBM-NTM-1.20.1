package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineCrucibleBlockEntity;
import com.hbm_m.blockentity.machines.MachineFoundryBasinBlockEntity;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class FusionBreederProgressionGameTests {
    @GameTest(template="solar_facility",batch="fusion_breeder_progression",timeoutTicks=400)
    public static void actualBreederAndMhdBillsPayAllNormalizedMetalAndSplitCopperStacks(GameTestHelper h){
        for(boolean cadmium:new boolean[]{false,true}){
            var resistantCast=cadmium?ModItems.PLATE_CAST_CDALLOY.get():ModItems.PLATE_CAST_TCALLOY.get();
            var resistantWeld=cadmium?ModItems.PLATE_WELDED_CDALLOY.get():ModItems.PLATE_WELDED_TCALLOY.get();
            var breeder=WatzProgressionGameTests.assemble(h,"fusionbreeder",List.of(new ItemStack(resistantCast,6),new ItemStack(ModItems.PIPE_STEEL.get(),12),
                    new ItemStack(ModItems.getIngot(ModIngots.BORON).get(),16),new ItemStack(ModItems.getIngot(ModIngots.PVC).get(),16)));
            h.assertTrue(breeder.is(ModBlocks.BREEDER_FUSION.get().asItem()),"Actual paid breeder assembly lost its published working identity");
            for(var bronze:List.of(ModItems.PLATE_CAST_BBRONZE.get(),ModItems.PLATE_CAST_ABRONZE.get())){
                var mhd=WatzProgressionGameTests.assemble(h,"fusionmhdt",List.of(new ItemStack(resistantWeld,24),new ItemStack(ModItems.PLATE_WELDED_COPPER.get(),64),
                        new ItemStack(ModItems.PLATE_WELDED_COPPER.get(),32),new ItemStack(bronze,24),new ItemStack(ModItems.WIRE_DENSE_SCHRABIDATE.get(),64),new ItemStack(ModItems.QUANTUM_CIRCUIT.get(),4)));
                h.assertTrue(mhd.is(ModBlocks.MHDT.get().asItem()),"Actual paid MHD construction lost source96modernCu-weld/Schrabidate wire identity");
            }
        }h.succeed();
    }
    @GameTest(template="solar_facility",batch="fusion_breeder_progression",timeoutTicks=400)
    public static void actualSchrabidateIngotCastsSourceDenseWireInsteadOfReusingSchrabidium(GameTestHelper h){
        var pos=new BlockPos(15,1,8);var basinPos=pos.west(2);h.setBlock(basinPos,Blocks.AIR);h.setBlock(pos,ModBlocks.CRUCIBLE.get());
        var crucible=(MachineCrucibleBlockEntity)h.getBlockEntity(pos);var items=crucible.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(items.insertItem(0,new ItemStack(ModItems.getIngot(ModIngots.SCHRABIDATE).get()),false).isEmpty(),"Real crucible rejected existing Schrabidate source ingot");
        var heat=crucible.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int i=0;i<MachineCrucibleBlockEntity.PROCESS_TIME;i++){h.assertTrue(heat.receiveEnergy(3,false)==3,"Real Schrabidate melting rejected finite heat payment");MachineCrucibleBlockEntity.serverTick(h.getLevel(),crucible.getBlockPos(),crucible.getBlockState(),crucible);}
        h.assertTrue(crucible.getMaterialNinths(MaterialType.SCHRABIDATE)==9000&&crucible.getMaterialNinths(MaterialType.SCHRABIDIUM)==0,"Distinct Schrabidate source material became Schrabidium");
        h.setBlock(basinPos,ModBlocks.FOUNDRY_BASIN.get());var basin=(MachineFoundryBasinBlockEntity)h.getBlockEntity(basinPos);h.assertTrue(basin.insertMold(new ItemStack(ModItems.MOLD_WIRE_DENSE.get())),"Real basin rejected source dense-wire mold");
        for(int i=0;i<4;i++)MachineCrucibleBlockEntity.serverTick(h.getLevel(),crucible.getBlockPos(),crucible.getBlockState(),crucible);
        for(int i=0;i<MachineFoundryBasinBlockEntity.COOLOFF_TIME;i++)MachineFoundryBasinBlockEntity.tick(h.getLevel(),basin.getBlockPos(),basin.getBlockState(),basin);
        var wire=basin.takeOutput();h.assertTrue(wire.is(ModItems.WIRE_DENSE_SCHRABIDATE.get())&&wire.getCount()==1&&crucible.getMaterialNinths(MaterialType.SCHRABIDATE)==0,"Actual one-ingot Schrabidate source could not become one MHD dense wire");h.succeed();
    }
}
