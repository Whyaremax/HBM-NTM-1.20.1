package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineSolderingStationBlockEntity;
import com.hbm_m.datagen.recipes.FusionCircuitRecipes;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.recipes.SolderingRecipes;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.AssemblerRecipe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class FusionCircuitProgressionGameTests {
    private static Item ingot(ModIngots material) { return ModItems.getIngot(material).get(); }
    private static ItemStack stack(Item item, int count) { return new ItemStack(item, count); }
    private static AssemblerRecipe recipe(GameTestHelper h, String path) {
        return (AssemblerRecipe) h.getLevel().getRecipeManager().byKey(
                ResourceLocation.fromNamespaceAndPath("hbm_m", path)).orElseThrow();
    }
    private static List<ItemStack> chipBill(Item plastic) {
        return List.of(stack(plastic,2), stack(ModItems.WIRE_DENSE_BSCCO.get(),1),
                stack(ModItems.PELLET_CHARGED.get(),1), stack(ModItems.WIRE_GOLD.get(),8));
    }
    private static List<ItemStack> clockBill(GameTestHelper h, Item plastic) {
        var source = recipe(h,FusionCircuitRecipes.ATOMIC_CLOCK_RECIPE).getInputDisplaySlots().get(2);
        var strontium = java.util.Arrays.stream(source.ingredient().getItems())
                .filter(s -> !s.isEmpty() && !s.is(Items.BARRIER)).findFirst().orElseThrow();
        return List.of(stack(plastic,2), stack(ModItems.MICROCHIP.get(),3),strontium.copyWithCount(1));
    }

    @GameTest(template="solar_facility", batch="fusion_circuit_progression", timeoutTicks=400)
    public static void originalNormalModeChipsAndClocksPayExactBillsAndAcceptBothPlastics(GameTestHelper h) {
        var chip = recipe(h,FusionCircuitRecipes.QUANTUM_CHIP_RECIPE);
        var clock = recipe(h,FusionCircuitRecipes.ATOMIC_CLOCK_RECIPE);
        h.assertTrue(chip.getDuration()==200 && chip.getPowerConsumption()==15_000
                && clock.getDuration()==300 && clock.getPowerConsumption()==1_000,
                "Normal-mode circuit recipes lost their original paid work/energy bills");
        for(var plastic: List.of(ingot(ModIngots.PVC),ingot(ModIngots.POLYMER_COMPOSITE))) {
            var output = WatzProgressionGameTests.assemble(h,FusionCircuitRecipes.QUANTUM_CHIP_RECIPE,chipBill(plastic));
            h.assertTrue(output.is(ModItems.QUANTUM_CHIP.get()) && output.getCount()==1,
                    "Actual paid assembler lost quantum-chip identity or hard-plastic alternative");
        }
        for(var plastic: List.of(ingot(ModIngots.POLYMER),ingot(ModIngots.BAKELITE))) {
            var output = WatzProgressionGameTests.assemble(h,FusionCircuitRecipes.ATOMIC_CLOCK_RECIPE,clockBill(h,plastic));
            h.assertTrue(output.is(ModItems.ATOMIC_CLOCK.get()) && output.getCount()==1,
                    "Actual paid assembler lost atomic-clock identity or ordinary-plastic alternative");
        }
        h.succeed();
    }

    @GameTest(template="solar_facility", batch="fusion_circuit_progression", timeoutTicks=400)
    public static void actualAssembledComponentsSolderFourQuantumCircuitsAndConstructMhd(GameTestHelper h) {
        var circuits = ItemStack.EMPTY;
        for(int cycle=0; cycle<4; cycle++) {
            var chips = ItemStack.EMPTY;
            var clocks = ItemStack.EMPTY;
            for(int i=0; i<4; i++) {
                var chip = WatzProgressionGameTests.assemble(h,FusionCircuitRecipes.QUANTUM_CHIP_RECIPE,
                        chipBill(ingot(ModIngots.POLYMER_COMPOSITE)));
                var clock = WatzProgressionGameTests.assemble(h,FusionCircuitRecipes.ATOMIC_CLOCK_RECIPE,
                        clockBill(h,ingot(ModIngots.POLYMER)));
                if(chips.isEmpty()) chips=chip; else chips.grow(chip.getCount());
                if(clocks.isEmpty()) clocks=clock; else clocks.grow(clock.getCount());
            }
            var circuit = solder(h,chips,clocks);
            if(circuits.isEmpty()) circuits=circuit; else circuits.grow(circuit.getCount());
        }
        h.assertTrue(circuits.is(ModItems.QUANTUM_CIRCUIT.get()) && circuits.getCount()==4,
                "Actual paid circuit chain did not retain four earned MHD components");
        var mhd = WatzProgressionGameTests.assemble(h,"fusionmhdt",List.of(
                stack(ModItems.PLATE_WELDED_TCALLOY.get(),24), stack(ModItems.PLATE_WELDED_COPPER.get(),64),
                stack(ModItems.PLATE_WELDED_COPPER.get(),32), stack(ModItems.PLATE_CAST_BBRONZE.get(),24),
                stack(ModItems.WIRE_DENSE_SCHRABIDATE.get(),64),circuits));
        h.assertTrue(mhd.is(ModBlocks.MHDT.get().asItem()) && mhd.getCount()==1,
                "Earned quantum circuits could not complete the actual paid MHD construction bill");
        h.succeed();
    }

    private static ItemStack solder(GameTestHelper h, ItemStack chips, ItemStack clocks) {
        var pos = new BlockPos(14,1,8);
        h.setBlock(pos,Blocks.AIR);
        h.setBlock(pos,ModBlocks.SOLDERING_STATION.get());
        var machine=(MachineSolderingStationBlockEntity)h.getBlockEntity(pos);
        var source=SolderingRecipes.recipes.stream().filter(r -> r.output.is(ModItems.QUANTUM_CIRCUIT.get()))
                .findFirst().orElseThrow();
        h.assertTrue(source.duration==400 && source.consumption==100_000 && source.fluid!=null
                && source.fluid.amount()==1_000, "Existing quantum soldering bill was replaced with a shortcut");
        // Populate the real positional recipe, retaining earned inputs rather than minting replacements.
        var inputs = new ArrayList<ItemStack>();
        for(var group:List.of(source.toppings,source.pcb,source.solder)) for(var requirement:group) {
            var material=java.util.Arrays.stream(requirement.ingredient().getItems())
                    .filter(s -> !s.isEmpty() && !s.is(Items.BARRIER)).findFirst().orElseThrow();
            if(requirement.ingredient().test(chips)) material=chips;
            else if(requirement.ingredient().test(clocks)) material=clocks;
            inputs.add(material.copyWithCount(requirement.count()));
        }
        for(int i=0;i<inputs.size();i++) machine.getItemHandler().setStackInSlot(i,inputs.get(i));
        MachineSolderingStationBlockEntity.tick(h.getLevel(),machine.getBlockPos(),machine.getBlockState(),machine);
        h.assertTrue(machine.getProgress()==0 && machine.getItemHandler().getStackInSlot(6).isEmpty(),
                "Quantum soldering processed without paid energy or helium");
        h.assertTrue(machine.tank.fillNativeMb(ModFluids.HELIUM4.getSource(),0,1_000)==1_000,
                "Actual solderer tank cannot accept its required1000mB helium4");
        // The source recipe uses the full100k buffer per tick. Use a real, finite, chargeable
        // high-transfer battery; do not bypass the machine's2000HE/call external input limit.
        var battery=new ItemStack(ModItems.BATTERY_SPARK.get());
        var charging=battery.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        long remaining=source.duration*source.consumption;
        while(remaining>0) {
            int paid=charging.receiveEnergy((int)Math.min(Integer.MAX_VALUE,remaining),false);
            h.assertTrue(paid>0,"Existing finite battery cannot receive the quantum solderer's paid energy");
            remaining-=paid;
        }
        machine.getItemHandler().setStackInSlot(MachineSolderingStationBlockEntity.SLOT_BAT,battery);
        for(int tick=0;tick<source.duration;tick++) {
            var stored=(long)charging.getEnergyStored()+machine.getEnergyStored();
            MachineSolderingStationBlockEntity.tick(h.getLevel(),machine.getBlockPos(),machine.getBlockState(),machine);
            h.assertTrue(stored-charging.getEnergyStored()-machine.getEnergyStored()==100_000,
                    "Quantum solderer bypassed source100000HE/t or retained unaccounted power at tick"+tick);
            if(tick+1<source.duration) h.assertTrue(machine.getItemHandler().getStackInSlot(6).isEmpty(),
                    "Quantum circuit appeared before all400 paid ticks");
        }
        h.assertTrue(charging.getEnergyStored()==0 && machine.getEnergyStored()==0 && machine.tank.getFill()==0,
                "Quantum circuit did not consume exactly40MHE and1000mB helium4");
        for(int i=0;i<6;i++) h.assertTrue(machine.getItemHandler().getStackInSlot(i).isEmpty(),
                "Quantum soldering duplicated one of its real positional inputs");
        var result=machine.getItemHandler().extractItem(6,64,false);
        h.assertTrue(result.is(ModItems.QUANTUM_CIRCUIT.get()) && result.getCount()==1,
                "Actual powered solderer failed to produce one quantum circuit");
        return result;
    }
}
