package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineCrucibleBlockEntity;
import com.hbm_m.blockentity.machines.MachineFoundryBasinBlockEntity;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.material.ItemCastMold;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.FusionRecipes;
import com.hbm_m.recipe.MoldCastingRecipes;
import com.hbm_m.recipe.MoltenAlloyRecipes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Real source bills, not registry-presence acceptance for the much larger fusion facility. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class FusionProgressionGameTests {
    private static ItemStack stack(Item item,int count){return new ItemStack(item,count);}
    private static ItemStack ingot(ModIngots material,int count){return stack(ModItems.getIngot(material).get(),count);}
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    @GameTest(template="solar_facility",batch="fusion_progression",timeoutTicks=400)
    public static void sourceConstructionReallyConsumesMassCorrectMetalsPlasticsCircuitsAndSuperconductors(GameTestHelper h){
        h.assertTrue(MoldCastingRecipes.getCost(ItemCastMold.MoldType.PLATE_CAST)==2000
                &&MoldCastingRecipes.getCost(ItemCastMold.MoldType.SHELL)==1000&&MoldCastingRecipes.getCost(ItemCastMold.MoldType.PIPE)==1000,
                "Fusion construction normalization no longer agrees with the actual modern foundry form masses");
        for(boolean cadmium:new boolean[]{false,true}){
            Item cast=cadmium?ModItems.PLATE_CAST_CDALLOY.get():ModItems.PLATE_CAST_TCALLOY.get();
            Item weld=cadmium?ModItems.PLATE_WELDED_CDALLOY.get():ModItems.PLATE_WELDED_TCALLOY.get();
            var core=WatzProgressionGameTests.assemble(h,"fusioncore",List.of(stack(weld,12),ingot(ModIngots.PVC,32),stack(ModItems.BISMOID_CIRCUIT.get(),8)));
            var coil=WatzProgressionGameTests.assemble(h,"fusionbscco",List.of(stack(ModItems.WIRE_DENSE_BSCCO.get(),1),stack(ModItems.PIPE_COPPER.get(),3),
                    ingot(cadmium?ModIngots.CDALLOY:ModIngots.TCALLOY,1),ingot(ModIngots.POLYMER,4)));
            var klystron=WatzProgressionGameTests.assemble(h,"fusionklystron",List.of(stack(ModItems.PLATE_WELDED_TUNGSTEN.get(),6),stack(cast,24),stack(ModItems.PLATE_COPPER.get(),32),
                    ingot(ModIngots.POLYMER_COMPOSITE,16),stack(ModItems.WIRE_DENSE_BSCCO.get(),8),stack(ModItems.BISMOID_CIRCUIT.get(),2)));
            var collector=WatzProgressionGameTests.assemble(h,"fusioncollector",List.of(stack(cast,6),stack(ModItems.PLATE_STEEL.get(),16),ingot(ModIngots.GRAPHITE,16),ingot(ModIngots.PVC,4)));
            var boiler=WatzProgressionGameTests.assemble(h,"fusionboiler",List.of(stack(cast,24),stack(ModItems.SHELL_COPPER.get(),64),stack(ModItems.PIPE_STEEL.get(),24),ingot(ModIngots.PVC,16)));
            var coupler=WatzProgressionGameTests.assemble(h,"fusioncoupler",List.of(stack(weld,6),stack(ModItems.PLATE_COPPER.get(),32),stack(ModItems.WIRE_DENSE_BSCCO.get(),16),stack(ModItems.BISMOID_CIRCUIT.get(),4)));
            h.assertTrue(core.is(ModBlocks.STRUCT_TORUS_CORE.get().asItem())&&coil.is(ModBlocks.FUSION_COMPONENT.get().asItem())&&coil.getCount()==2
                    &&klystron.is(ModBlocks.KLYSTRON.get().asItem())&&collector.is(ModBlocks.COLLECTOR.get().asItem())&&boiler.is(ModBlocks.BOILER_FUSION.get().asItem())&&coupler.is(ModBlocks.COUPLER.get().asItem()),
                    "Mass-normalized source bill produced an unrelated or duplicate modern fusion identity");
        }
        var blanket=WatzProgressionGameTests.assemble(h,"fusionblanket",List.of(stack(ModItems.PLATE_WELDED_TUNGSTEN.get(),3),stack(ModItems.PLATE_WELDED_STEEL.get(),6),ingot(ModIngots.BERYLLIUM,8)));
        var pipes=WatzProgressionGameTests.assemble(h,"fusionpipes",List.of(ingot(ModIngots.PVC,4),stack(ModItems.PIPE_COPPER.get(),6),stack(ModItems.MOTOR.get(),2),stack(ModItems.INTEGRATED_CIRCUIT.get(),1)));
        h.assertTrue(blanket.is(ModBlocks.FUSION_COMPONENT_BLANKET.get().asItem())&&blanket.getCount()==8&&pipes.is(ModBlocks.FUSION_COMPONENT_MOTOR.get().asItem())&&pipes.getCount()==4,
                "Blanket exact double-batch or ordinary BASIC-circuit pipe construction did not work");
        // ToolRecipes145-146 are genuine empty tools; fuel is not minted by crafting.
        var empty=ItemStack.EMPTY;
        var blowtorch=WatzProgressionGameTests.craft(h,"fusion/blowtorch",List.of(stack(ModItems.PLATE_COPPER.get(),1),stack(ModItems.PLATE_COPPER.get(),1),empty,
                empty,stack(net.minecraft.world.item.Items.IRON_INGOT,1),empty,stack(ModItems.PLATE_COPPER.get(),1),stack(ModItems.PLATE_COPPER.get(),1),stack(ModItems.PLATE_COPPER.get(),1)));
        var acetylene=WatzProgressionGameTests.craft(h,"fusion/acetylene_torch",List.of(stack(ModItems.PLATE_STEEL.get(),1),stack(ModItems.PLATE_STEEL.get(),1),empty,
                empty,ingot(ModIngots.POLYMER,1),stack(ModItems.PLATE_STEEL.get(),1),empty,stack(ModItems.TANK_STEEL.get(),1),empty));
        h.assertTrue(blowtorch.is(ModItems.BLOWTORCH.get())&&acetylene.is(ModItems.ACETYLENE_TORCH.get())&&!blowtorch.hasTag()&&!acetylene.hasTag(),"Crafting minted fuel/weld credit instead of empty refillable tools");
        h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="fusion_progression")
    public static void allTenPhasesPreservePerTickFuelAndIgnitionButOnlyPerCycleCoproducts(GameTestHelper h){
        String[] names={"dd","do","dt","tcl","h3","th4","cl","dhc","bf","stellar"};
        long[] ignition={750000,250000,750000,2500000,500000,875000,3750000,10000000,1000000,10000000};
        long[] heat={1000000,1250000,3750000,6250000,3750000,4000000,10000000,25000000,12500000,50000000};
        double[] flux={50,50,100,500,0,500,1000,2000,2000,10000};
        String[][] fuels={{"deuterium"},{"deuterium","oxygen"},{"deuterium","tritium"},{"tritium","chlorine"},{"helium3"},{"tritium","helium4"},{"chlorine"},{"dhc"},{"balefire","amat"},{"stellar_flux"}};
        int[][] amounts={{20},{10,10},{10,10},{10,10},{20},{10,10},{20},{20},{15,5},{10}};
        h.assertTrue(FusionRecipes.all().size()==10,"Original fusion phase count changed");
        for(int i=0;i<names.length;i++){
            var phase=FusionRecipes.get(id("fusion/"+names[i]));
            h.assertTrue(phase!=null&&phase.ignitionEnergy()==ignition[i]&&phase.thermalOutput()==heat[i]&&phase.neutronFlux()==flux[i]
                    &&phase.magnetPower()==25000&&phase.duration()==100&&phase.inputs().size()==fuels[i].length,"Original fusion ignition/output/flux or cycle cost changed: "+names[i]);
            for(int j=0;j<fuels[i].length;j++)h.assertTrue(BuiltInRegistries.FLUID.getKey(phase.inputs().get(j).fluid()).equals(id(fuels[i][j]))&&phase.inputs().get(j).amount()==amounts[i][j],"Fusion fuel was incorrectly scaled by its hundred-tick coproduct cycle");
            if(i==0||i==2||i==4){var first=phase.fluidOutputs().get(0);h.assertTrue(first.getAmount()==1000&&BuiltInRegistries.FLUID.getKey(first.getFluid()).equals(id("helium4")),"Helium fusion coproduct did not retain exact source batch");first.setAmount(1);h.assertTrue(phase.fluidOutputs().get(0).getAmount()==1000,"External output access mutated shared fusion definitions");}
            else{var first=phase.itemOutputs().get(0);h.assertTrue(first.getCount()==1,"Fusion solid coproduct count changed");first.setCount(64);h.assertTrue(phase.itemOutputs().get(0).getCount()==1,"External output access mutated shared fusion definitions");}
        }
        h.assertTrue(MoldCastingRecipes.getOutput(ItemCastMold.MoldType.WIRE_DENSE,MaterialType.BSCCO).is(ModItems.WIRE_DENSE_BSCCO.get()),"Actual BSCCO molten material has no functional dense-wire casting");
        h.succeed();
    }
    @GameTest(template="solar_facility",batch="fusion_progression",timeoutTicks=400)
    public static void exactOriginalNineNuggetMixtureReallyMeltsAlloysAndCastsOneBsccoDenseWire(GameTestHelper h){
        // Manual processing below is a bounded paid batch probe. Schedule its
        // global tick to match the real original three-tick alloy cadence.
        long delay=Math.floorMod(-h.getLevel().getGameTime(),3);
        if(delay==0)delay=3;
        h.runAfterDelay(delay,()->{
            var alloy=MoltenAlloyRecipes.getRecipes().stream().filter(recipe->recipe.name.equals("crucible.bscco")).findFirst().orElseThrow();
            h.assertTrue(alloy.frequency==3&&alloy.inputNinths().get(MaterialType.BISMUTH)==2000
                    &&alloy.inputNinths().get(MaterialType.STRONTIUM)==2000&&alloy.inputNinths().get(MaterialType.CALCIUM)==2000
                    &&alloy.inputNinths().get(MaterialType.COPPER)==3000&&alloy.outputNinths().get(MaterialType.BSCCO)==9000,
                    "BSCCO alloy rounded away its original2Bi+2Sr+2Ca+3Cu nugget equivalents");
            var copper=WatzProgressionGameTests.craft(h,"fusion/copper_nuggets",List.of(new ItemStack(net.minecraft.world.item.Items.COPPER_INGOT)));
            var calcium=WatzProgressionGameTests.craft(h,"fusion/calcium_nuggets",List.of(ingot(ModIngots.CALCIUM,1)));
            var strontium=WatzProgressionGameTests.craft(h,"fusion/strontium_nuggets",List.of(ingot(ModIngots.STRONTIUM,1)));
            h.assertTrue(copper.getCount()==9&&calcium.getCount()==9&&strontium.getCount()==9,"Functional source nugget packing did not preserve ingot mass");
            var pos=new BlockPos(15,1,8);h.setBlock(pos,Blocks.AIR);h.setBlock(pos,ModBlocks.CRUCIBLE.get());
            var crucible=(MachineCrucibleBlockEntity)h.getBlockEntity(pos);var items=crucible.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
            var bill=List.of(stack(ModItems.NUGGET_BISMUTH.get(),2),strontium.copyWithCount(2),calcium.copyWithCount(2),copper.copyWithCount(3));
            for(int slot=0;slot<bill.size();slot++)h.assertTrue(items.insertItem(slot,bill.get(slot),false).isEmpty(),"Actual crucible refused an original BSCCO feed material");
            var heat=crucible.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            for(int tick=0;tick<9*MachineCrucibleBlockEntity.PROCESS_TIME;tick++){
                h.assertTrue(heat.receiveEnergy(3,false)==3,"Finite real crucible heating bill was rejected");
                MachineCrucibleBlockEntity.serverTick(h.getLevel(),crucible.getBlockPos(),crucible.getBlockState(),crucible);
            }
            for(int slot=0;slot<bill.size();slot++)h.assertTrue(items.getStackInSlot(slot).isEmpty(),"BSCCO did not consume all nine original material quanta");
            for(var material:MaterialType.values())h.assertTrue(crucible.getMaterialNinths(material)==(material==MaterialType.BSCCO?9000:0),"BSCCO exact single-ingot alloy lost mass or produced another alloy: "+material+"="+crucible.getMaterialNinths(material));
            var basinPos=pos.west(2);h.setBlock(basinPos,Blocks.AIR);h.setBlock(basinPos,ModBlocks.FOUNDRY_BASIN.get());
            var basin=(MachineFoundryBasinBlockEntity)h.getBlockEntity(basinPos);
            h.assertTrue(basin.insertMold(new ItemStack(ModItems.MOLD_WIRE_DENSE.get())),"Real basin rejected the authentic BSCCO dense-wire mold");
            for(int tick=0;tick<4;tick++)MachineCrucibleBlockEntity.serverTick(h.getLevel(),crucible.getBlockPos(),crucible.getBlockState(),crucible);
            for(int tick=0;tick<MachineFoundryBasinBlockEntity.COOLOFF_TIME;tick++)MachineFoundryBasinBlockEntity.tick(h.getLevel(),basin.getBlockPos(),basin.getBlockState(),basin);
            var wire=basin.takeOutput();h.assertTrue(wire.is(ModItems.WIRE_DENSE_BSCCO.get())&&wire.getCount()==1&&crucible.getMaterialNinths(MaterialType.BSCCO)==0,
                    "One exact original BSCCO alloy quantum could not become one usable dense wire");
            h.succeed();
        });
    }
    @GameTest(template="solar_facility",batch="fusion_progression",timeoutTicks=400)
    public static void actualNineNuggetMoldBatchRemeltsToExactlyItsOriginalOneIngotWithoutFractionProfit(GameTestHelper h){
        var pos=new BlockPos(15,1,8);h.setBlock(pos,Blocks.AIR);h.setBlock(pos,ModBlocks.CRUCIBLE.get());
        var crucible=(MachineCrucibleBlockEntity)h.getBlockEntity(pos);var items=crucible.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        var heat=crucible.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        h.assertTrue(items.insertItem(0,new ItemStack(net.minecraft.world.item.Items.COPPER_INGOT),false).isEmpty(),"Real crucible refused the one-ingot copper source");
        for(int tick=0;tick<MachineCrucibleBlockEntity.PROCESS_TIME;tick++){h.assertTrue(heat.receiveEnergy(3,false)==3,"Finite copper melting heat was rejected");MachineCrucibleBlockEntity.serverTick(h.getLevel(),crucible.getBlockPos(),crucible.getBlockState(),crucible);}
        h.assertTrue(crucible.getMaterialNinths(MaterialType.COPPER)==9000&&MoldCastingRecipes.getCost(ItemCastMold.MoldType.NUGGET)==1000,"Nugget mold retained the rounded111mB material loophole");
        var basinPos=pos.west(2);h.setBlock(basinPos,Blocks.AIR);h.setBlock(basinPos,ModBlocks.FOUNDRY_BASIN.get());var basin=(MachineFoundryBasinBlockEntity)h.getBlockEntity(basinPos);
        h.assertTrue(basin.insertMold(new ItemStack(ModItems.MOLD_NUGGET.get())),"Real basin rejected the actual nugget mold");
        for(int tick=0;tick<4;tick++)MachineCrucibleBlockEntity.serverTick(h.getLevel(),crucible.getBlockPos(),crucible.getBlockState(),crucible);
        for(int tick=0;tick<MachineFoundryBasinBlockEntity.COOLOFF_TIME;tick++)MachineFoundryBasinBlockEntity.tick(h.getLevel(),basin.getBlockPos(),basin.getBlockState(),basin);
        var nuggets=basin.takeOutput();h.assertTrue(nuggets.getCount()==9&&nuggets.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","nuggets/copper")))
                &&crucible.getMaterialNinths(MaterialType.COPPER)==0,"One ingot did not produce exactly nine genuine copper nuggets");
        h.assertTrue(items.insertItem(0,nuggets,false).isEmpty(),"Actual crucible refused its own genuine cast nuggets");
        // Remove the basin: remelting must be measured in the crucible, not poured back out during this probe.
        h.setBlock(basinPos,Blocks.AIR);
        for(int tick=0;tick<9*MachineCrucibleBlockEntity.PROCESS_TIME;tick++){h.assertTrue(heat.receiveEnergy(3,false)==3,"Finite nugget-remelting heat was rejected");MachineCrucibleBlockEntity.serverTick(h.getLevel(),crucible.getBlockPos(),crucible.getBlockState(),crucible);}
        h.assertTrue(items.getStackInSlot(0).isEmpty()&&crucible.getMaterialNinths(MaterialType.COPPER)==9000,"Actual repeated casting/remelting created or destroyed fractional copper");
        h.succeed();
    }
}
