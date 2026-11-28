package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineCentrifugeBlockEntity;
import com.hbm_m.blockentity.machines.MachineCrystallizerBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import java.lang.reflect.Proxy;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_nuclear_repair")
@PrefixGameTestTemplate(false)
public final class NuclearMachineRepairGameTests {
    private static final BlockPos CORE = new BlockPos(2, 2, 2);

    private static ItemStack barrel(int amount) {
        var stack = new ItemStack(ModItems.FLUID_BARREL.get());
        var tank = stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
        if (tank.fill(new FluidStack(ModFluids.SULFURIC_ACID.getSource(), amount), FluidAction.EXECUTE) != amount)
            throw new AssertionError("Fixture could not fill a real HBM fluid barrel");
        return tank.getContainer();
    }

    private static int contents(ItemStack stack) {
        return stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM)
                .map(handler -> handler.getFluidInTank(0).getAmount()).orElse(0);
    }

    @GameTest(template = "empty", batch = "nuclear_machine_repair")
    public static void acidizerReturnBackpressureCannotDuplicateARealBarrel(GameTestHelper h) {
        h.setBlock(CORE, ModBlocks.CRYSTALLIZER.get());
        var machine = (MachineCrystallizerBlockEntity) h.getBlockEntity(CORE);
        var slots = machine.getInventory();
        var acid = ModFluids.SULFURIC_ACID.getSource();
        machine.getTank().conform(acid);
        slots.setStackInSlot(3, barrel(1000));
        slots.setStackInSlot(4, new ItemStack(Items.BUCKET));
        for (int i = 0; i < 9; i++) tick(machine);
        h.assertTrue(machine.getTank().isEmpty() && contents(slots.getStackInSlot(3)) == 1000,
                "Blocked return duplicated acid: tank=" + machine.getTank().getFill() + " barrel=" + contents(slots.getStackInSlot(3)));

        // Partial transfer can still proceed while the return is blocked, but
        // the remaining contents must be written back to the input barrel.
        h.assertTrue(machine.getTank().fillMb(acid, 7500) == 7500, "Could not stage a finite partially filled tank");
        tick(machine);
        h.assertTrue(machine.getTank().getFill() == 8000 && contents(slots.getStackInSlot(3)) == 500,
                "Partial transfer did not move exactly 500 mB");
        machine.getTank().drainMb(1000);
        tick(machine);
        h.assertTrue(machine.getTank().getFill() == 7000 && contents(slots.getStackInSlot(3)) == 500,
                "Final drain did not wait for the return slot");
        slots.setStackInSlot(4, ItemStack.EMPTY);
        tick(machine);
        h.assertTrue(machine.getTank().getFill() == 7500 && slots.getStackInSlot(3).isEmpty()
                && slots.getStackInSlot(4).is(ModItems.FLUID_BARREL.get()) && contents(slots.getStackInSlot(4)) == 0,
                "Input and empty barrel were not accounted exactly once after unblocking");
        MainRegistry.LOGGER.info("HBM_ACIDIZER_BARREL_REPAIR_PASS");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nuclear_machine_repair")
    public static void acidizerCanQueueFeedBeforeAcid(GameTestHelper h) {
        h.setBlock(CORE, ModBlocks.CRYSTALLIZER.get());
        var machine = (MachineCrystallizerBlockEntity) h.getBlockEntity(CORE);
        var itemPort = machine.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        var power = machine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        h.assertTrue(itemPort.insertItem(0, new ItemStack(Items.DIRT), false).is(Items.DIRT), "Invalid feed was accepted");
        h.assertTrue(itemPort.insertItem(0, new ItemStack(ModItems.getIngot(ModIngots.PLUTONIUM).get(), 4), false).isEmpty(),
                "Valid automation feed was rejected because its acid had not arrived yet");
        h.assertTrue(power.receiveEnergy(1000, false) == 1000, "Acidizer refused standby FE");
        tick(machine);
        h.assertTrue(machine.getEnergyStored() == 1000 && machine.getContainerData().get(0) == 0,
                "Queued recipe processed without acid");
        var fluidPort = h.getBlockEntity(CORE.north()).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH)
                .orElseThrow(AssertionError::new);
        var acid = new FluidStack(ModFluids.SULFURIC_ACID.getSource(), 500);
        h.assertTrue(fluidPort.fill(acid, FluidAction.EXECUTE) == 500, "Real base port refused acid");
        tick(machine);
        for (int i = 1; i < 600; i++) {
            h.assertTrue(power.receiveEnergy(1000, false) == 1000, "Acidizer refused its finite FE bill");
            tick(machine);
        }
        h.assertTrue(itemPort.getStackInSlot(0).isEmpty() && itemPort.getStackInSlot(2).is(ModItems.CRYSTAL_PLUTONIUM.get())
                && itemPort.getStackInSlot(2).getCount() == 1 && machine.getTank().isEmpty() && machine.getEnergyStored() == 0,
                "The queued recipe did not consume four ingots, 500 mB and 600,000 FE");
        MainRegistry.LOGGER.info("HBM_ACIDIZER_QUEUED_FEED_PASS");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nuclear_machine_repair")
    public static void acidizerFluidCapabilityRevivesWithoutKeepingStaleAccess(GameTestHelper h) {
        h.setBlock(CORE, ModBlocks.CRYSTALLIZER.get());
        var machine = (MachineCrystallizerBlockEntity) h.getBlockEntity(CORE);
        var oldCapability = machine.getCapability(ForgeCapabilities.FLUID_HANDLER);
        var stale = oldCapability.orElseThrow(AssertionError::new);
        var acid = new FluidStack(ModFluids.SULFURIC_ACID.getSource(), 250);
        h.assertTrue(stale.fill(acid, FluidAction.EXECUTE) == 250, "Initial capability did not accept acid");
        machine.invalidateCaps();
        h.assertTrue(!oldCapability.isPresent() && stale.fill(acid, FluidAction.EXECUTE) == 0
                && stale.drain(250, FluidAction.EXECUTE).isEmpty(), "Invalidated capability can still mutate its former tank");
        machine.reviveCaps();
        var fresh = machine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(fresh.fill(acid, FluidAction.EXECUTE) == 250 && machine.getTank().getFill() == 500
                && stale.fill(acid, FluidAction.EXECUTE) == 0, "Capability revival lost fluid or reactivated a stale reference");
        machine.getInventory().setStackInSlot(3, barrel(500));
        tick(machine);
        h.assertTrue(machine.getTank().getFill() == 1000 && contents(machine.getInventory().getStackInSlot(4)) == 0,
                "Container transfer stopped working after capability revival");
        MainRegistry.LOGGER.info("HBM_ACIDIZER_FLUID_REVIVE_PASS");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nuclear_machine_repair")
    public static void centrifugeKeepsPaidWorkButDoesNotTransferItToAnotherFeed(GameTestHelper h) {
        h.setBlock(CORE, ModBlocks.CENTRIFUGE.get());
        var machine = (MachineCentrifugeBlockEntity) h.getBlockEntity(CORE);
        var slots = machine.getInventory();
        var power = machine.getCapability(ForgeCapabilities.ENERGY, Direction.DOWN).orElseThrow(AssertionError::new);
        var uranium = new ItemStack(ModItems.getIngot(ModIngots.URANIUM).get());
        slots.setStackInSlot(1, uranium.copy());
        for (int i = 0; i < 60; i++) {
            h.assertTrue(power.receiveEnergy(25, false) == 25, "Centrifuge refused FE input");
            tick(machine);
        }
        for (int i = 0; i < 5; i++) tick(machine);
        h.assertTrue(machine.getContainerData().get(0) == 60, "Centrifuge lost paid work during a power dip");
        machine.load(machine.saveWithFullMetadata());
        h.assertTrue(machine.getContainerData().get(0) == 60, "Centrifuge lost paid work on save/reload");
        slots.setStackInSlot(2, new ItemStack(Items.COBBLESTONE));
        h.assertTrue(power.receiveEnergy(25, false) == 25, "Centrifuge refused FE while output was blocked");
        tick(machine);
        h.assertTrue(machine.getContainerData().get(0) == 60 && machine.getEnergyStored() == 25,
                "Blocked output lost paid progress or charged an extra tick");
        slots.setStackInSlot(2, ItemStack.EMPTY);
        tick(machine);
        for (int i = 0; i < 84; i++) {
            h.assertTrue(power.receiveEnergy(25, false) == 25, "Centrifuge refused FE during recovery");
            tick(machine);
        }
        h.assertTrue(machine.getEnergyStored() == 0 && slots.getStackInSlot(1).isEmpty()
                && slots.getStackInSlot(2).is(ModItems.NUGGET_U238.get())
                && slots.getStackInSlot(3).is(ModItems.NUGGET_U235.get()),
                "Recovery did not finish one isotope batch for exactly 3625 FE");

        for (int slot = 2; slot <= 5; slot++) slots.setStackInSlot(slot, ItemStack.EMPTY);
        slots.setStackInSlot(1, uranium.copy());
        power.receiveEnergy(25, false);
        tick(machine);
        slots.setStackInSlot(1, new ItemStack(ModItems.getIngot(ModIngots.PLUTONIUM).get()));
        power.receiveEnergy(25, false);
        tick(machine);
        h.assertTrue(machine.getContainerData().get(0) == 1, "Changing the feed inherited uranium work");
        MainRegistry.LOGGER.info("HBM_CENTRIFUGE_PAID_REPAIR_PASS");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nuclear_machine_repair")
    public static void projectEPricesTheRealPlutoniumConcentrateRoute(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE")) { h.succeed(); return; }
        var crystal = new ItemStack(ModItems.CRYSTAL_PLUTONIUM.get());
        var policy = ModClothConfig.get().projectEPolicy;
        long crystalValue = price(crystal);
        if (policy == ModClothConfig.ProjectEPolicy.PERMISSIVE) {
            long feedValue = price(new ItemStack(ModItems.getIngot(ModIngots.PLUTONIUM).get()));
            long powderValue = price(new ItemStack(ModItems.getPowder(ModIngots.PLUTONIUM).get()));
            h.assertTrue(feedValue > 0 && powderValue > 0 && crystalValue > 0,
                    "Missing ProjectE value: ingot=" + feedValue + " powder=" + powderValue + " concentrate=" + crystalValue);
            h.assertTrue(4 * powderValue <= crystalValue && crystalValue <= 4 * feedValue + 500,
                    "Live EMC prices do not conserve the paid four-ingot Acidizer/Centrifuge route");
        } else {
            h.assertTrue(crystalValue == 0, "Plutonium concentrate escaped policy " + policy);
        }
        MainRegistry.LOGGER.info("HBM_ACIDIZER_LIVE_EMC_PASS policy={} concentrate={}", policy, crystalValue);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nuclear_machine_repair")
    public static void phosphorusCrystalSplitsIntoAllFourOriginalOutputs(GameTestHelper h) {
        h.setBlock(CORE, ModBlocks.CENTRIFUGE.get());
        var machine = (MachineCentrifugeBlockEntity) h.getBlockEntity(CORE);
        var slots = machine.getInventory();
        slots.setStackInSlot(1, new ItemStack(ModItems.CRYSTAL_PHOSPHORUS.get()));
        var power = machine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for (int i = 0; i < 145; i++) {
            h.assertTrue(power.receiveEnergy(25, false) == 25, "Centrifuge refused the phosphorus FE bill");
            tick(machine);
        }
        var outputs = new ItemStack[] { new ItemStack(ModItems.POWDER_FIRE.get(), 3), new ItemStack(ModItems.POWDER_FIRE.get(), 3),
                new ItemStack(ModItems.getIngot(ModIngots.PHOSPHORUS).get(), 2), new ItemStack(Items.BLAZE_POWDER, 2) };
        for (int i = 0; i < outputs.length; i++) h.assertTrue(ItemStack.matches(slots.getStackInSlot(i + 2), outputs[i]),
                "Missing original phosphorus coproduct " + i);
        h.assertTrue(slots.getStackInSlot(1).isEmpty() && machine.getEnergyStored() == 0,
                "Phosphorus centrifuging did not pay its complete input bill");
        MainRegistry.LOGGER.info("HBM_PHOSPHORUS_CENTRIFUGE_PASS");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nuclear_machine_repair")
    public static void acidizerMapperUsesRealFluidAndCountsAndSkipsProbabilisticOutputs(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE")) { h.succeed(); return; }
        var config = ModClothConfig.get();
        var previous = config.projectEPolicy;
        var type = Class.forName("com.hbm_m.compat.projecte.HbmAcidizerEMCMapper");
        var mapper = type.getConstructor().newInstance();
        var api = Class.forName("moze_intel.projecte.api.mapper.collector.IMappingCollector");
        var item = Class.forName("moze_intel.projecte.api.nss.NSSItem").getMethod("createItem", ResourceLocation.class);
        var fluid = Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid", ResourceLocation.class);
        var acid = fluid.invoke(null, BuiltInRegistries.FLUID.getKey(ModFluids.SULFURIC_ACID.getSource()));
        var concentrate = item.invoke(null, BuiltInRegistries.ITEM.getKey(ModItems.CRYSTAL_PLUTONIUM.get()));
        var ingot = item.invoke(null, BuiltInRegistries.ITEM.getKey(ModItems.getIngot(ModIngots.PLUTONIUM).get()));
        var randomOutput = item.invoke(null, BuiltInRegistries.ITEM.getKey(ModItems.CRYSTAL_PHOSPHORUS.get()));
        try {
            for (var policy : ModClothConfig.ProjectEPolicy.values()) {
                config.projectEPolicy = policy;
                int[] counts = new int[2];
                Object recorder = Proxy.newProxyInstance(api.getClassLoader(), new Class<?>[]{api}, (proxy, method, args) -> {
                    if (!method.getName().equals("addConversion")) throw new AssertionError("Unexpected mapper call: " + method);
                    counts[0]++;
                    h.assertFalse(randomOutput.equals(args[1]), "ProjectE mapped an EFFECT-productivity row");
                    if (concentrate.equals(args[1]) && Map.of(ingot, 4, acid, 500).equals(args[2]) && (int) args[0] == 1) counts[1]++;
                    return null;
                });
                type.getMethod("addMappings", api, com.electronwill.nightconfig.core.file.CommentedFileConfig.class,
                        ReloadableServerResources.class, RegistryAccess.class, ResourceManager.class)
                        .invoke(mapper, recorder, null, null, null, null);
                h.assertTrue((counts[0] == 0) == (policy == ModClothConfig.ProjectEPolicy.OFF), "Acidizer respected neither OFF nor the active policies");
                h.assertTrue(counts[1] == (policy == ModClothConfig.ProjectEPolicy.PERMISSIVE ? 1 : 0),
                        "Expected one exact owned concentrate invoice under PERMISSIVE only: " + policy);
            }
        } finally {
            config.projectEPolicy = previous;
        }
        MainRegistry.LOGGER.info("HBM_ACIDIZER_EMC_INVOICE_PASS");
        h.succeed();
    }

    private static long price(ItemStack stack) throws Exception {
        var proxy = Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);
        return ((Number) Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue", ItemStack.class)
                .invoke(proxy, stack)).longValue();
    }

    private static void tick(MachineCrystallizerBlockEntity machine) {
        MachineCrystallizerBlockEntity.tick(machine.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
    }

    private static void tick(MachineCentrifugeBlockEntity machine) {
        MachineCentrifugeBlockEntity.tick(machine.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
    }
}
