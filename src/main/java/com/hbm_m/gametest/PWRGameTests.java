package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.pwr.PWRControllerBlock;
import com.hbm_m.blockentity.machines.MachineAssemblerBlockEntity;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.blockentity.machines.MachineIndustrialBoilerBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamTurbineBlockEntity;
import com.hbm_m.blockentity.machines.pwr.PWRControllerBlockEntity;
import com.hbm_m.blockentity.machines.pwr.PWRMeltdownSavedData;
import com.hbm_m.blockentity.machines.pwr.PWRPartBlockEntity;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.menu.PWRMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemAssemblyTemplate;
import com.hbm_m.item.industrial.PWRFuelDefinition;
import com.hbm_m.item.industrial.PWRFuelItem;
import com.hbm_m.item.industrial.PWRFuels;
import com.hbm_m.radiation.ChunkRadiationManager;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.ShredderRecipe;
import java.util.List;
import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Enclosed-vessel physics, conservation and real machine processing; not registry-only acceptance. */
@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class PWRGameTests {
    private static final BlockPos POS = new BlockPos(3, 2, 1);
    private static ResourceLocation id(String name) { return ResourceLocation.fromNamespaceAndPath("hbm_m", "pwr/" + name); }
    public static BlockPos offset(BlockPos controller, Direction facing, int x, int y, int depth) {
        return controller.relative(facing.getClockWise(), x).relative(facing.getOpposite(), depth).above(y);
    }
    /** Safe baseline: one controlled fuel pair, no uncontrolled reflector connections. */
    public static PWRControllerBlockEntity buildVessel(ServerLevel level, BlockPos controller, Direction facing) {
        for (int x = -2; x <= 2; x++) for (int y = -2; y <= 2; y++) for (int z = 0; z <= 4; z++)
            level.setBlockAndUpdate(offset(controller, facing, x, y, z),
                    (Math.abs(x) == 2 || Math.abs(y) == 2 || z == 0 || z == 4 ? ModBlocks.PWR_CASING : ModBlocks.PWR_CHANNEL).get().defaultBlockState());
        for (int x : new int[]{-1, 1}) level.setBlockAndUpdate(offset(controller, facing, x, 0, 2), ModBlocks.PWR_FUEL.get().defaultBlockState());
        level.setBlockAndUpdate(offset(controller, facing, 0, 0, 2), ModBlocks.PWR_CONTROL.get().defaultBlockState());
        level.setBlockAndUpdate(offset(controller, facing, 0, -1, 2), ModBlocks.PWR_NEUTRON_SOURCE.get().defaultBlockState());
        level.setBlockAndUpdate(offset(controller, facing, 0, 1, 2), ModBlocks.PWR_HEATEX.get().defaultBlockState());
        level.setBlockAndUpdate(offset(controller, facing, 0, 0, 4), ModBlocks.PWR_PORT.get().defaultBlockState());
        level.setBlockAndUpdate(controller, ModBlocks.PWR_CONTROLLER.get().defaultBlockState().setValue(PWRControllerBlock.FACING, facing));
        return (PWRControllerBlockEntity) level.getBlockEntity(controller);
    }
    /** Only disposable QA fixture setup may discard a previous failed run at this exact core. */
    public static void resetFixturePending(ServerLevel level, BlockPos controller) {
        var queue = PWRMeltdownSavedData.getIfPresent(level);
        if (queue == null) return;
        // Snapshot first: cancellation removes queue indexes. Never cancel a
        // different controller merely because its terrain or chunks overlap.
        for (var leftover : queue.pendingViews().stream().filter(view -> view.controller().equals(controller)).toList()) {
            boolean cancelled = queue.cancel(leftover.id());
            boolean blast = ExplosionService.get(level.getServer()).cancel(leftover.id());
            com.hbm_m.main.MainRegistry.LOGGER.warn("HBM_PWR_FIXTURE_PENDING_RESET dimension={} controller={} reaction={} pendingCancelled={} blastCancelled={}",
                    level.dimension().location(), controller, leftover.id(), cancelled, blast);
        }
    }
    static void cleanupOwnReaction(ServerLevel level, UUID id) {
        if (id == null) return;
        var queue = PWRMeltdownSavedData.getIfPresent(level);
        if (queue != null) queue.cancel(id);
        ExplosionService.get(level.getServer()).cancel(id);
    }
    private static PWRControllerBlockEntity place(GameTestHelper h) {
        resetFixturePending(h.getLevel(), h.absolutePos(POS));
        var be = buildVessel(h.getLevel(), h.absolutePos(POS), Direction.NORTH);
        h.assertTrue(be.assemble(), "Enclosed PWR failed assembly: " + be.getAssemblyError());
        return be;
    }
    private static void tick(PWRControllerBlockEntity be, int ticks) {
        for (int i = 0; i < ticks; i++) PWRControllerBlockEntity.tick(be.getLevel(), be.getBlockPos(), be.getBlockState(), be);
    }
    private static ItemStack fresh(PWRFuelDefinition definition, int count) { return PWRFuels.stack(definition, PWRFuelItem.State.FRESH, count); }
    private static void start(PWRControllerBlockEntity be) {
        be.inventory.setItem(0, fresh(PWRFuelDefinition.HEU235, 2));
        be.getTanks()[0].fillMb(ModFluids.COOLANT.getSource(), 128000); be.setRodTarget(0);
    }

    private static int transfer(IFluidHandler source, IFluidHandler target, net.minecraft.world.level.material.Fluid type, int limit) {
        var offered = source.drain(new FluidStack(type, limit), IFluidHandler.FluidAction.SIMULATE);
        int accepted = target.fill(offered, IFluidHandler.FluidAction.SIMULATE);
        if (accepted <= 0) return 0;
        var extracted = source.drain(new FluidStack(type, accepted), IFluidHandler.FluidAction.EXECUTE);
        if (extracted.getAmount() != accepted || target.fill(extracted, IFluidHandler.FluidAction.EXECUTE) != accepted)
            throw new AssertionError("Atomic test-fixture fluid transfer lost material");
        return accepted;
    }

    @GameTest(template = "pwr_facility", batch = "pwr_power", timeoutTicks = 400)
    public static void realFreshPwrFuelDrivesClosedPrimaryLoopAndExportableSecondaryTurbinePower(GameTestHelper h) {
        var reactor = place(h); start(reactor);
        var heaterPos = new BlockPos(10, 1, 3);
        h.setBlock(heaterPos, ModBlocks.HEATEX.get());
        var heater = (HeatExBlockEntity) h.getBlockEntity(heaterPos);
        h.setBlock(heaterPos.above(), ModBlocks.INDUSTRIAL_BOILER.get());
        var boiler = (MachineIndustrialBoilerBlockEntity) h.getBlockEntity(heaterPos.above());
        h.setBlock(new BlockPos(15, 1, 3), ModBlocks.STEAM_TURBINE.get());
        var turbine = (MachineSteamTurbineBlockEntity) h.getBlockEntity(new BlockPos(15, 1, 3));
        var primary = (PWRPartBlockEntity) h.getLevel().getBlockEntity(reactor.getBlockPos().south(4));
        var reactorPort = primary.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var heaterPort = heater.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var waterPort = boiler.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).orElseThrow(AssertionError::new);
        var steamPort = boiler.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(AssertionError::new);
        var turbinePort = turbine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var electrical = turbine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        h.assertTrue(waterPort.fill(new FluidStack(Fluids.WATER, 32000), IFluidHandler.FluidAction.EXECUTE) == 32000
                && reactor.coreHeat == 0 && reactor.hullHeat == 0 && heater.getHeatStored() == 0
                && boiler.getThermalUnits() == 0 && boiler.getEnergyStored() == 0 && turbine.getEnergyStored() == 0,
                "PWR power fixture started with artificial heat, steam or FE");
        long exported = 0, heatedMoved = 0, returned = 0, steamMoved = 0, spent = 0;
        for (int step = 0; step < 3000; step++) {
            tick(reactor, 1);
            heatedMoved += transfer(reactorPort, heaterPort, ModFluids.COOLANT_HOT.getSource(), 1000);
            HeatExBlockEntity.tick(h.getLevel(), heater.getBlockPos(), heater.getBlockState(), heater);
            var cold = heaterPort.drain(new FluidStack(ModFluids.COOLANT.getSource(), 1000), IFluidHandler.FluidAction.SIMULATE);
            if (!cold.isEmpty()) {
                long remaining = primary.transferFluid(cold.getFluid(), 0, cold.getAmount());
                int sent = cold.getAmount() - (int) remaining;
                h.assertTrue(heaterPort.drain(new FluidStack(cold.getFluid(), sent), IFluidHandler.FluidAction.EXECUTE).getAmount() == sent,
                        "Native primary return lost cold coolant");
                returned += sent;
            }
            MachineIndustrialBoilerBlockEntity.tick(h.getLevel(), boiler.getBlockPos(), boiler.getBlockState(), boiler);
            steamMoved += transfer(steamPort, turbinePort, ModFluids.STEAM.getSource(), 1000);
            MachineSteamTurbineBlockEntity.tick(h.getLevel(), turbine.getBlockPos(), turbine.getBlockState(), turbine);
            exported += electrical.extractEnergy(100000, false);
            spent += turbinePort.drain(new FluidStack(ModFluids.SPENTSTEAM.getSource(), 1000), IFluidHandler.FluidAction.EXECUTE).getAmount();
        }
        long primaryTotal = reactor.getTanks()[0].getFill() + reactor.getTanks()[1].getFill() + heater.getTanks()[0].getFill() + heater.getTanks()[1].getFill();
        h.assertTrue(reactor.isOperational() && reactor.progress > 0 && reactor.amountLoaded == 2 && reactor.coreHeat > 0
                && heatedMoved > 0 && returned > 0 && steamMoved > 0 && spent > 0 && exported > 0
                && primaryTotal == 128000 && heater.getEnergyStored() == 0 && boiler.getEnergyStored() == 0
                && boiler.getWaterAmount() < 32000,
                "Fresh-fuel primary/secondary loop failed: hot=" + heatedMoved + ", returned=" + returned + ", steam=" + steamMoved + ", spent=" + spent + ", FE=" + exported + ", coolant=" + primaryTotal);
        com.hbm_m.main.MainRegistry.LOGGER.info("HBM_PWR_POWER_LOOP_PASS freshFuel=true hotCoolant={} returned={} steam={} spent={} exportedFE={} primaryMb={}",
                heatedMoved, returned, steamMoved, spent, exported, primaryTotal);
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "pwr")
    public static void allFifteenFuelRecipesSelectRealDistinctAssemblyItems(GameTestHelper h) {
        var permissive = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("hbm_m", "projecte_permissive_emc"));
        var noEmc = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("hbm_m", "projecte_no_emc"));
        for (var definition : PWRFuelDefinition.values()) {
            var recipe = (ShapedRecipe) h.getLevel().getRecipeManager().byKey(id("fuel_" + definition.id())).orElseThrow();
            var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
                @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
                @Override public boolean stillValid(Player player) { return true; }
            }, 3, 3);
            for (int y = 0; y < recipe.getHeight(); y++) for (int x = 0; x < recipe.getWidth(); x++) {
                var ingredient = recipe.getIngredients().get(y * recipe.getWidth() + x);
                h.assertTrue(ingredient.getItems().length > 0, "PWR fuel has an empty ingredient: " + definition);
                grid.setItem(y * 3 + x, ingredient.getItems()[0].copy());
            }
            var selected = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow();
            h.assertTrue(ItemStack.matches(selected.assemble(grid, h.getLevel().registryAccess()), fresh(definition, 1)), "Another recipe shadows PWR fuel " + definition);
            h.assertTrue(fresh(definition, 1).is(permissive), "Fresh PWR fuel is missing its explicit permissive policy tag");
            for (var state : PWRFuelItem.State.values()) {
                var stack = PWRFuels.stack(definition, state, 1);
                h.assertTrue(stack.getItem() instanceof PWRFuelItem item && item.definition() == definition && item.state() == state
                        && BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals(PWRFuels.path(definition, state)), "PWR assembly registry/state mismatch");
                if (state != PWRFuelItem.State.FRESH) h.assertTrue(stack.is(noEmc) && !stack.is(permissive), "Spent/hot PWR assembly is transmutable");
            }
        }
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "pwr")
    public static void actualAssemblerBuildsEveryFacilityComponentWithoutEmptyTags(GameTestHelper h) {
        var pos = new BlockPos(2, 1, 2); h.setBlock(pos, ModBlocks.MACHINE_ASSEMBLER.get());
        var assembler = (MachineAssemblerBlockEntity) h.getBlockEntity(pos);
        for (var name : List.of("fuel", "control", "channel", "heatex", "heatsink", "reflector", "casing", "controller", "port", "neutron_source", "heat_exchanger", "industrial_boiler")) {
            var recipe = (AssemblerRecipe) h.getLevel().getRecipeManager().byKey(id(name.equals("heat_exchanger") || name.equals("industrial_boiler") ? name : "component_" + name)).orElseThrow();
            for (int slot = 0; slot < assembler.getInventory().getSlots(); slot++) assembler.getInventory().setStackInSlot(slot, ItemStack.EMPTY);
            var result = recipe.getResultItem(h.getLevel().registryAccess());
            var template = new ItemStack(ModItems.ASSEMBLY_TEMPLATE.get()); ItemAssemblyTemplate.writeRecipeOutput(template, result);
            assembler.getInventory().setStackInSlot(4, template);
            int slot = 6;
            for (var input : recipe.getInputDisplaySlots()) {
                h.assertTrue(input.ingredient().getItems().length > 0 && input.count() > 0 && input.count() <= 64 && slot < 18, "Impossible facility recipe input: " + name);
                assembler.getInventory().setStackInSlot(slot++, input.ingredient().getItems()[0].copyWithCount(input.count()));
            }
            assembler.setEnergyStored(0);
            var fe = assembler.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            for (int t = 0; t < recipe.getDuration(); t++) {
                h.assertTrue(fe.receiveEnergy(recipe.getPowerConsumption(), false) == recipe.getPowerConsumption(), "Facility assembly rejects FE input");
                MachineAssemblerBlockEntity.tick(h.getLevel(), assembler.getBlockPos(), assembler.getBlockState(), assembler);
            }
            h.assertTrue(ItemStack.matches(assembler.getInventory().getStackInSlot(5), result) && assembler.getEnergyStored() == 0,
                    "Actual powered assembly failed or consumed wrong energy: " + name + "; selected=" + assembler.getCurrentRecipeId()
                            + "; expected=" + recipe.getId() + "; result=" + assembler.getInventory().getStackInSlot(5)
                            + "; energy=" + assembler.getEnergyStored() + "; progress=" + assembler.saveWithoutMetadata().getInt("progress"));
            for (int input = 6; input < 18; input++) h.assertTrue(assembler.getInventory().getStackInSlot(input).isEmpty(), "Assembly did not consume exact components: " + name);
        }
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "pwr")
    public static void arbitraryVesselAssemblyAndConnectionCountsRespectAllFourFacings(GameTestHelper h) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var center = h.absolutePos(new BlockPos(3, 2, 3));
            var be = buildVessel(h.getLevel(), center.relative(facing, 2), facing);
            h.assertTrue(be.assemble() && be.getPartCount() == 81 && be.rodCount == 2 && be.connections == 0 && be.connectionsControlled == 1
                    && be.channelCount == 22 && be.heatexCount == 1 && be.sourceCount == 1, "PWR flood topology or directional connection count changed: " + facing + ": " + be.getAssemblyError());
            h.assertTrue(!be.getCapability(ForgeCapabilities.ENERGY).isPresent() && !be.getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent(), "PWR controller claims direct free power or bypasses its ports");
            var port = (PWRPartBlockEntity) h.getLevel().getBlockEntity(offset(be.getBlockPos(), facing, 0, 0, 4));
            h.assertTrue(port.getController() == be && port.getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent(), "Rotated port lost ownership");
            var casing = h.getLevel().getBlockEntity(offset(be.getBlockPos(), facing, 1, 0, 0));
            h.assertTrue(!casing.getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent(), "Ordinary casing became a hidden fluid port");
        }
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "pwr")
    public static void openVesselRejectsAssemblyAndBrokenPortsRetainLoadedFuel(GameTestHelper h) {
        var be = buildVessel(h.getLevel(), h.absolutePos(POS), Direction.NORTH);
        var port = offset(be.getBlockPos(), Direction.NORTH, 0, 0, 4);
        h.getLevel().setBlockAndUpdate(port, Blocks.AIR.defaultBlockState());
        h.assertTrue(!be.assemble() && !be.assembled && !be.getAssemblyError().isEmpty(), "Open PWR was accepted");
        var fuel = (PWRPartBlockEntity) h.getLevel().getBlockEntity(offset(be.getBlockPos(), Direction.NORTH, 1, 0, 2));
        h.assertTrue(fuel.getControllerPos() == null, "Failed assembly partially claimed vessel components");
        h.getLevel().setBlockAndUpdate(port, ModBlocks.PWR_PORT.get().defaultBlockState());
        h.assertTrue(be.assemble(), "Repaired enclosure cannot assemble");
        be.inventory.setItem(0, fresh(PWRFuelDefinition.HEU235, 2)); tick(be, 2);
        h.getLevel().setBlockAndUpdate(port, Blocks.AIR.defaultBlockState());
        h.assertTrue(!be.assembled && be.scramLatched && be.amountLoaded == 2 && be.getLoadedFuel() == PWRFuelDefinition.HEU235, "Casing failure erased loaded fuel or failed to SCRAM");
        h.getLevel().setBlockAndUpdate(port, ModBlocks.PWR_PORT.get().defaultBlockState());
        h.assertTrue(be.assemble() && be.scramLatched, "Repair reset the emergency latch");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "pwr")
    public static void controlledColdStartMakesHotCoolantAndRedstoneScramStaysLatched(GameTestHelper h) {
        var be = place(h); start(be); tick(be, 700);
        h.assertTrue(be.isOperational() && be.amountLoaded == 2 && be.progress > 0 && be.flux > 20 && be.coreHeat > 0
                && be.coreHeat < be.coreHeatCapacity && be.getTanks()[1].getFill() > 0, "Cooled PWR did not cold-start and produce useful hot coolant");
        int coolant = be.getTanks()[0].getFill() + be.getTanks()[1].getFill();
        h.assertTrue(coolant == 128000, "PWR created or deleted primary coolant");
        h.getLevel().setBlockAndUpdate(be.getBlockPos().north(), Blocks.REDSTONE_BLOCK.defaultBlockState()); tick(be, 1);
        double progress = be.progress;
        h.assertTrue(be.scramLatched && be.rodLevel == 100 && be.rodTarget == 100, "Redstone did not fully insert and latch rods");
        h.getLevel().setBlockAndUpdate(be.getBlockPos().north(), Blocks.AIR.defaultBlockState());
        be.setRodTarget(0); tick(be, 100);
        h.assertTrue(be.scramLatched && be.rodTarget == 100 && be.progress == progress, "Removing redstone or GUI withdrawal silently cleared SCRAM");
        be.clearScram(); be.setRodTarget(0); tick(be, 110);
        h.assertTrue(!be.scramLatched && be.rodLevel == 0 && be.progress > progress, "Explicitly reset controlled reactor cannot restart");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "pwr")
    public static void uncontrolledReflectorPathsStillReactWithInsertedControlRods(GameTestHelper h) {
        var be = buildVessel(h.getLevel(), h.absolutePos(POS), Direction.NORTH);
        for (int x : new int[]{-2, 2}) h.getLevel().setBlockAndUpdate(offset(be.getBlockPos(), Direction.NORTH, x, 0, 2), ModBlocks.PWR_REFLECTOR.get().defaultBlockState());
        h.assertTrue(be.assemble() && be.connections == 2 && be.connectionsControlled == 1, "Reflector topology was not distinguished from controlled paths");
        be.inventory.setItem(0, fresh(PWRFuelDefinition.HEU235, 2)); be.getTanks()[0].fillMb(ModFluids.COOLANT.getSource(), 128000);
        be.scram(); tick(be, 150);
        h.assertTrue(be.scramLatched && be.rodLevel == 100 && be.progress > 0 && be.coreHeat > 0,
                "SCRAM magically disabled uncontrolled reflector connections instead of preserving layout-dependent legacy behavior");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "pwr")
    public static void primaryCoolingConservesHeatAndFluidAndRespectsOutputBackpressure(GameTestHelper h) {
        var be = place(h); be.scram(); be.hullHeat = 100000;
        be.getTanks()[0].fillMb(ModFluids.COOLANT.getSource(), 4000); tick(be, 1);
        int heated = be.getTanks()[1].getFill(); long remainingHeat = be.coreHeat + be.hullHeat;
        h.assertTrue(heated > 0 && be.getTanks()[0].getFill() + heated == 4000 && remainingHeat <= 100000 - heated * 300L
                && remainingHeat >= 100000 - heated * 300L - 110, "PWR cooling failed 300 TU/mB conservation apart from bounded passive decay");
        be.getTanks()[0].drainMb(128000); be.getTanks()[1].drainMb(128000);
        be.getTanks()[0].fillMb(ModFluids.COOLANT.getSource(), 4000); be.getTanks()[1].fillMb(ModFluids.COOLANT_HOT.getSource(), 128000);
        be.hullHeat = 100000; be.coreHeat = 0; tick(be, 1);
        h.assertTrue(be.getTanks()[0].getFill() == 4000 && be.getTanks()[1].getFill() == 128000, "Blocked hot output consumed coolant");
        be.getTanks()[1].drainMb(1000); tick(be, 1);
        h.assertTrue(be.getTanks()[0].getFill() < 4000 && be.getTanks()[1].getFill() > 127000, "Draining backpressure did not resume primary cooling");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "pwr")
    public static void fuelLoadingDepletionAndBlockedHotOutputNeverVoidOrMixAssemblies(GameTestHelper h) {
        var be = place(h); start(be); tick(be, 120);
        h.assertTrue(be.amountLoaded == 2 && be.getLoadedFuel() == PWRFuelDefinition.HEU235, "Fuel assemblies failed to load");
        be.inventory.setItem(0, fresh(PWRFuelDefinition.MEU, 1));
        be.progress = PWRFuelDefinition.HEU235.yield() - 1;
        be.inventory.setItem(1, new ItemStack(Items.DIRT, 64));
        be.getTanks()[0].drainMb(128000); long heatBefore = be.coreHeat + be.hullHeat;
        tick(be, 5);
        h.assertTrue(be.amountLoaded == 1 && be.getPendingHotCount() == 1 && be.getPendingHotCount(PWRFuelDefinition.HEU235) == 1
                && be.progress > 0 && be.coreHeat + be.hullHeat > heatBefore && be.inventory.getItem(0).getCount() == 1
                && be.inventory.getItem(1).is(Items.DIRT) && be.inventory.getItem(1).getCount() == 64,
                "Blocking hot output became a free SCRAM, erased depleted fuel, or mixed the next fuel kind");
        be.progress = PWRFuelDefinition.HEU235.yield() - 1; tick(be, 1);
        h.assertTrue(be.amountLoaded == 0 && be.getPendingHotCount() == 2 && be.inventory.getItem(0).getCount() == 1,
                "Final depleted assembly was lost or pending hot products did not block further fuel loading");
        var restored = new PWRControllerBlockEntity(be.getBlockPos(), be.getBlockState()); restored.setLevel(h.getLevel()); restored.load(be.saveWithoutMetadata());
        h.assertTrue(restored.amountLoaded == 0 && restored.getLoadedFuel() == null && restored.getPendingHotCount() == 2
                && restored.getPendingHotCount(PWRFuelDefinition.HEU235) == 2, "Last-fuel depletion buffer did not survive save/reload");
        tick(restored, 5);
        h.assertTrue(restored.amountLoaded == 0 && restored.getPendingHotCount() == 2 && restored.inventory.getItem(0).getCount() == 1,
                "Reload bypassed blocked hot-product backpressure and loaded new fuel");
        restored.inventory.setItem(1, ItemStack.EMPTY); tick(restored, 1);
        h.assertTrue(restored.getPendingHotCount() == 0 && restored.inventory.getItem(1).getItem() instanceof PWRFuelItem item
                && item.definition() == PWRFuelDefinition.HEU235 && item.state() == PWRFuelItem.State.HOT && restored.inventory.getItem(1).getCount() == 2,
                "Unclogging did not flush exactly two retained hot assemblies");
        tick(restored, 3);
        h.assertTrue(restored.amountLoaded == 1 && restored.getLoadedFuel() == PWRFuelDefinition.MEU && restored.inventory.getItem(0).isEmpty()
                && restored.getPendingHotCount() == 0 && restored.inventory.getItem(1).getCount() == 2, "Hot-buffer recovery duplicated products or permanently blocked the next fuel kind");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "pwr")
    public static void runningFuelCoolantAndTopologyResumeAfterVersionedReload(GameTestHelper h) {
        var be = place(h); start(be); tick(be, 240);
        var tag = be.saveWithoutMetadata(); var restored = new PWRControllerBlockEntity(be.getBlockPos(), be.getBlockState());
        restored.setLevel(h.getLevel()); restored.load(tag);
        h.assertTrue(tag.getInt("pwr_version") == 1 && restored.coreHeat == be.coreHeat && restored.hullHeat == be.hullHeat
                && restored.progress == be.progress && restored.amountLoaded == be.amountLoaded
                && restored.getLoadedFuel() == be.getLoadedFuel() && restored.getTanks()[1].getFill() == be.getTanks()[1].getFill()
                && !restored.isOperational(), "Reload lost operating state or trusted an unvalidated vessel");
        double before = restored.progress; tick(restored, 3);
        h.assertTrue(restored.isOperational() && restored.progress > before && restored.rodTarget == 0, "Cached topology did not revalidate and resume after restart");
        tag.putDouble("flux", Double.NaN); tag.putDouble("progress", Double.POSITIVE_INFINITY); tag.putDouble("rod_target", Double.NaN);
        restored.load(tag);
        h.assertTrue(Double.isFinite(restored.flux) && Double.isFinite(restored.progress) && Double.isFinite(restored.rodTarget), "Corrupt nonfinite reactor state reached the simulation");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "pwr")
    public static void nativeAndForgePortsAreConservativeAndOldCapabilityObjectsStayDead(GameTestHelper h) {
        var be = place(h); var port = (PWRPartBlockEntity) h.getLevel().getBlockEntity(be.getBlockPos().south(4));
        var lazy = port.getCapability(ForgeCapabilities.FLUID_HANDLER); var fluids = lazy.orElseThrow(AssertionError::new);
        h.assertTrue(fluids.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 0
                && fluids.fill(new FluidStack(ModFluids.COOLANT.getSource(), 1000), IFluidHandler.FluidAction.SIMULATE) == 1000
                && be.getTanks()[0].isEmpty(), "Port accepted wrong fluid or simulation filled real coolant");
        h.assertTrue(port.transferFluid(ModFluids.COOLANT.getSource(), 1, 500) == 500
                && port.transferFluid(ModFluids.COOLANT.getSource(), 0, 500) == 0, "Native port ignored pressure or rejected selected coolant");
        h.assertTrue(fluids.fill(new FluidStack(ModFluids.COOLANT.getSource(), 500), IFluidHandler.FluidAction.EXECUTE) == 500 && be.getTanks()[0].getFill() == 1000, "Forge/native port paths disagree");
        var items = port.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(items.insertItem(0, fresh(PWRFuelDefinition.HEU235, 1), false).isEmpty()
                && items.insertItem(1, new ItemStack(Items.DIRT), false).getCount() == 1
                && items.insertItem(0, PWRFuels.stack(PWRFuelDefinition.HEU235, PWRFuelItem.State.HOT, 1), false).getCount() == 1, "Port item slots accept output or non-fresh fuel");
        be.setRodTarget(0);
        h.assertTrue(items.extractItem(0, 1, false).isEmpty() && fluids.drain(new FluidStack(ModFluids.COOLANT.getSource(), 1000), IFluidHandler.FluidAction.EXECUTE).isEmpty(), "Operating core input was extractable");
        port.invalidateCaps(); h.assertTrue(!lazy.isPresent(), "Port optional survived invalidation"); port.reviveCaps();
        int before = be.getTanks()[0].getFill();
        h.assertTrue(fluids.fill(new FluidStack(ModFluids.COOLANT.getSource(), 1000), IFluidHandler.FluidAction.EXECUTE) == 0
                && items.extractItem(0, 1, true).isEmpty() && be.getTanks()[0].getFill() == before,
                "Captured old port capability revived and mutated the reactor");
        h.assertTrue(port.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new)
                .fill(new FluidStack(ModFluids.COOLANT.getSource(), 100), IFluidHandler.FluidAction.EXECUTE) == 100, "New port capability did not revive");
        var controllerItems = be.getItemHandler(); be.invalidateCaps(); be.reviveCaps();
        h.assertTrue(controllerItems.insertItem(0, fresh(PWRFuelDefinition.HEU235, 1), false).getCount() == 1, "Captured old controller item capability revived");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "pwr")
    public static void coolantSelectionNeverRetypesBufferedMaterialAndCanRecoverWhenCold(GameTestHelper h) {
        var be = place(h);
        h.assertTrue(be.setCoolant(ModFluids.HEAVYWATER.getSource()), "PWR rejected supported heavy-water moderator");
        var fluids = be.getFluidHandler(); fluids.fill(new FluidStack(ModFluids.HEAVYWATER.getSource(), 1000), IFluidHandler.FluidAction.EXECUTE);
        h.assertTrue(!be.setCoolant(ModFluids.COOLANT.getSource()) && be.getTanks()[0].getStoredFluid() == ModFluids.HEAVYWATER.getSource() && be.getTanks()[0].getFill() == 1000, "Changing coolant voided buffered moderator");
        h.assertTrue(fluids.drain(new FluidStack(ModFluids.HEAVYWATER.getSource(), 1000), IFluidHandler.FluidAction.EXECUTE).isEmpty()
                && be.setMaintenanceDrain(true), "Cold coolant was unprotected without deliberate maintenance mode");
        h.assertTrue(fluids.drain(new FluidStack(ModFluids.HEAVYWATER.getSource(), 1000), IFluidHandler.FluidAction.EXECUTE).getAmount() == 1000
                && be.setCoolant(ModFluids.COOLANT.getSource()) && !be.setCoolant(Fluids.LAVA), "Cold coolant recovery failed or accepted unsupported fluid");
        be.setRodTarget(0); h.assertTrue(!be.isMaintenanceDrainEnabled(), "Withdrawal did not revoke maintenance extraction");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "pwr")
    public static void manualFuelUnloadingRemainsAvailableForPlayersAndDoesNotInstantlyReload(GameTestHelper h) {
        var be = place(h); be.inventory.setItem(0, fresh(PWRFuelDefinition.HEU235, 2)); tick(be, 2);
        h.assertTrue(be.canUnloadFuel() && be.unloadFuel() && be.amountLoaded == 0 && be.inventory.getItem(0).getCount() == 2,
                "Cold inserted reactor did not return its pristine fuel");
        tick(be, 5);
        h.assertTrue(be.amountLoaded == 0 && be.inventory.getItem(0).getCount() == 2 && be.isMaintenanceDrainEnabled(),
                "Manual unload immediately swallowed fuel before the player could extract it");
        var extracted = be.getItemHandler().extractItem(0, 2, false);
        h.assertTrue(ItemStack.matches(extracted, fresh(PWRFuelDefinition.HEU235, 2)) && be.inventory.getItem(0).isEmpty(), "Unloaded pristine assemblies were not recoverable");
        be.inventory.setItem(0, fresh(PWRFuelDefinition.HEU235, 1)); be.setRodTarget(0); tick(be, 1);
        h.assertTrue(be.amountLoaded == 1 && !be.isMaintenanceDrainEnabled(), "Explicit rod withdrawal did not resume normal fuel loading");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "pwr")
    public static void liveMenuRejectsDistantOrUnownedControlPackets(GameTestHelper h) {
        var be = place(h); var player = CompatibilityGameTests.makeHeadlessPlayer(h, be.getBlockPos().north());
        try {
            var menu = new PWRMenu(1, player.getInventory(), be); player.containerMenu = menu;
            h.assertTrue(menu.slots.size() == 39 && menu.stillValid(player) && menu.clickMenuButton(player, 10) && be.rodTarget == 0, "PWR menu lacks live slots or valid rod controls");
            menu.getSlot(0).set(fresh(PWRFuelDefinition.HEU235, 2));
            h.assertTrue(be.inventory.getItem(0).getCount() == 2 && !menu.getSlot(1).mayPlace(new ItemStack(Items.DIRT)), "PWR menu inventory is a copy or output accepts input");
            h.assertTrue(menu.clickMenuButton(player, 1) && be.scramLatched && !menu.clickMenuButton(player, 127), "SCRAM or invalid-button validation failed");
            player.containerMenu = player.inventoryMenu;
            h.assertTrue(!menu.clickMenuButton(player, 2) && be.scramLatched, "Unowned menu reset emergency state");
            player.containerMenu = menu; player.setPos(be.getBlockPos().getX() + 100, be.getBlockPos().getY(), be.getBlockPos().getZ());
            h.assertTrue(!menu.stillValid(player) && !menu.clickMenuButton(player, 2) && be.scramLatched, "Remote menu changed reactor state");
        } finally { player.containerMenu = player.inventoryMenu; player.discard(); }
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "pwr")
    public static void dryMeltdownUsesOnePersistentJobAndDoesNotDropLiveFuel(GameTestHelper h) {
        var be = place(h); be.inventory.setItem(0, fresh(PWRFuelDefinition.HEU235, 2)); tick(be, 2);
        be.scram(); be.coreHeat = be.coreHeatCapacity * 4; tick(be, 1);
        var jobId = be.getMeltdownJob(); var service = ExplosionService.get(h.getLevel().getServer());
        try {
            h.assertTrue(be.melted && be.isRemoved() && be.amountLoaded == 0 && be.inventory.isEmpty() && jobId != null
                    && service.find(jobId).isPresent(), "PWR failure did not safely consume installed fuel into one shared explosion job");
            h.assertBlockPresent(ModBlocks.CORIUM_BLOCK.get(), POS);
            h.assertBlockPresent(ModBlocks.CORIUM_BLOCK.get(), new BlockPos(2, 2, 3));
            var state = be.saveWithoutMetadata(); float dose = ChunkRadiationManager.getRadiation(h.getLevel(), be.getBlockPos().getX(), be.getBlockPos().getY(), be.getBlockPos().getZ());
            var restored = new PWRControllerBlockEntity(be.getBlockPos(), ModBlocks.PWR_CONTROLLER.get().defaultBlockState()); restored.setLevel(h.getLevel()); restored.load(state);
            long before = service.jobs().stream().filter(job -> job.id().equals(jobId)).count(); tick(restored, 2);
            h.assertTrue(before == 1 && service.jobs().stream().filter(job -> job.id().equals(jobId)).count() == 1
                    && ChunkRadiationManager.getRadiation(h.getLevel(), be.getBlockPos().getX(), be.getBlockPos().getY(), be.getBlockPos().getZ()) == dose,
                    "Restart replay duplicated meltdown jobs or immediate radiation");
        } finally { cleanupOwnReaction(h.getLevel(), jobId); }
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "pwr_natural_failure", timeoutTicks = 400)
    public static void dryUncontrolledFreshFuelNaturallyOverheatsDespiteInsertedRods(GameTestHelper h) {
        var be = buildVessel(h.getLevel(), h.absolutePos(POS), Direction.NORTH);
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = 1; z <= 3; z++)
            h.getLevel().setBlockAndUpdate(offset(be.getBlockPos(), Direction.NORTH, x, y, z), ModBlocks.PWR_FUEL.get().defaultBlockState());
        h.getLevel().setBlockAndUpdate(offset(be.getBlockPos(), Direction.NORTH, 0, -1, 2), ModBlocks.PWR_NEUTRON_SOURCE.get().defaultBlockState());
        h.assertTrue(be.assemble() && be.rodCount == 26 && be.heatexCount == 0 && be.channelCount == 0
                && be.connections > 0 && be.connectionsControlled == 0, "Natural failure fixture was not an uncontrolled dry fuel lattice");
        be.inventory.setItem(0, fresh(PWRFuelDefinition.HEU235, 64)); be.scram();
        h.assertTrue(be.coreHeat == 0 && be.hullHeat == 0 && be.flux == 0, "Natural failure fixture was primed with artificial heat or flux");
        int steps = 0, peakLoaded = 0; long peakHeat = 0; double peakFlux = 0;
        while (!be.melted && steps++ < 10000) {
            tick(be, 1); peakHeat = Math.max(peakHeat, be.coreHeat); peakFlux = Math.max(peakFlux, be.flux); peakLoaded = Math.max(peakLoaded, be.amountLoaded);
        }
        var service = ExplosionService.get(h.getLevel().getServer()); var job = be.getMeltdownJob();
        try {
            h.assertTrue(be.melted && job != null && service.find(job).isPresent() && peakHeat > 0 && peakLoaded > 0
                    && peakFlux > 20 && steps < 10000 && be.rodLevel == 100 && be.scramLatched,
                    "Dry uncontrolled fuel failed to melt naturally: ticks=" + steps + ", heat=" + peakHeat + ", flux=" + peakFlux + ", loaded=" + peakLoaded);
            h.assertTrue(service.jobs().stream().filter(entry -> entry.id().equals(job)).count() == 1, "Natural meltdown queued duplicate blast jobs");
            com.hbm_m.main.MainRegistry.LOGGER.info("HBM_PWR_NATURAL_MELTDOWN_PASS freshFuel=true primedHeat=false ticks={} peakHeat={} peakFlux={} peakLoaded={}", steps, peakHeat, peakFlux, peakLoaded);
        } finally { cleanupOwnReaction(h.getLevel(), job); }
        h.succeed();
    }

    @GameTest(template = "pwr_large", batch = "pwr_queue_budget", timeoutTicks = 400)
    public static void meltdownProductWritesAreTickBudgetedAndCursorAndTerminalStateSurviveReload(GameTestHelper h) {
        var rods = new ArrayList<BlockPos>();
        for (int x = 2; x < 12; x++) for (int z = 2; z < 12; z++) {
            var local = new BlockPos(x, 1, z); h.setBlock(local, ModBlocks.PWR_FUEL.get()); rods.add(h.absolutePos(local));
        }
        var controller = h.absolutePos(new BlockPos(1, 1, 1)); var center = h.absolutePos(new BlockPos(6, 1, 6));
        var reaction = new PWRMeltdownSavedData.Pending(UUID.randomUUID(), center, controller, rods, List.of(controller));
        // Isolated saved-data instance exercises a single level queue's shared
        // budgets without borrowing another test's per-tick allowance.
        var queue = new PWRMeltdownSavedData();
        h.assertTrue(queue.register(reaction) && !queue.register(reaction), "Pending queue accepted the same reaction twice");
        var service = ExplosionService.get(h.getLevel().getServer());
        try {
            queue.tryFinishNow(h.getLevel(), reaction.id());
            for (int call = 0; call < 100; call++) queue.process(h.getLevel());
            long converted = rods.stream().filter(pos -> h.getLevel().getBlockState(pos).is(ModBlocks.CORIUM_BLOCK.get())).count();
            h.assertTrue(converted == PWRMeltdownSavedData.WRITE_BUDGET && queue.isPending(reaction.id())
                    && service.find(reaction.id()).isPresent(), "Repeated same-tick queue calls escaped the shared64-cell write budget: " + converted);
            var saved = queue.save(new CompoundTag());
            h.assertTrue(saved.getList("pending", CompoundTag.TAG_COMPOUND).getCompound(0).getInt("material_cursor") == converted, "Partial corium conversion cursor was not saved");
            var restored = PWRMeltdownSavedData.load(saved);
            restored.tryFinishNow(h.getLevel(), reaction.id());
            h.assertTrue(restored.isFinished(reaction.id()) && !restored.isPending(reaction.id())
                    && rods.stream().allMatch(pos -> h.getLevel().getBlockState(pos).is(ModBlocks.CORIUM_BLOCK.get())), "Reload restarted completed material cells or failed to finish the remaining bounded batch");
            h.assertTrue(service.jobs().stream().filter(job -> job.id().equals(reaction.id())).count() == 1, "Reload duplicated the already-submitted explosion");
            service.cancel(reaction.id());
            var terminal = PWRMeltdownSavedData.load(restored.save(new CompoundTag()));
            h.assertTrue(terminal.isFinished(reaction.id()) && !terminal.register(reaction), "Terminal saved state accepted a stale reaction after its blast job finished");
            terminal.tryFinishNow(h.getLevel(), reaction.id());
            h.assertTrue(service.find(reaction.id()).isEmpty(), "Terminal replay recreated a completed blast");
            var corrupt = saved.copy(); corrupt.putInt("version", 99);
            boolean rejected = false;
            try { PWRMeltdownSavedData.load(corrupt); } catch (IllegalArgumentException expected) { rejected = true; }
            h.assertTrue(rejected, "Unknown meltdown queue versions were accepted silently");
            corrupt = saved.copy(); corrupt.getList("pending", CompoundTag.TAG_COMPOUND).getCompound(0).putInt("material_cursor", -1); rejected = false;
            try { PWRMeltdownSavedData.load(corrupt); } catch (IllegalArgumentException expected) { rejected = true; }
            h.assertTrue(rejected, "Malformed negative corium commit cursor was accepted");
        } finally { service.cancel(reaction.id()); }
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "pwr")
    public static void pendingMeltdownDefersAcrossUnloadedBoundaryWithoutLosingFuelOrReleasingOwnership(GameTestHelper h) throws Exception {
        var be = place(h); be.inventory.setItem(0, fresh(PWRFuelDefinition.HEU235, 2)); tick(be, 2);
        var missing = new BlockPos(20_000_000, 100, 20_000_000);
        h.assertTrue(!h.getLevel().hasChunkAt(missing), "Boundary probe unexpectedly starts with a loaded far chunk");
        // Narrow cache-boundary probe: exercise the unloaded-member branch without
        // making the reactor load any far-away terrain. The test driver itself
        // later requests this one chunk to simulate a player arriving there.
        var field = PWRControllerBlockEntity.class.getDeclaredField("chunkChecks"); field.setAccessible(true);
        field.set(be, List.of(missing));
        be.coreHeat = be.coreHeatCapacity * 4; tick(be, 2);
        var service = ExplosionService.get(h.getLevel().getServer()); var job = be.getMeltdownJob();
        try {
            h.assertTrue(be.melted && !be.isRemoved() && be.amountLoaded == 2 && be.getLoadedFuel() == PWRFuelDefinition.HEU235
                    && job != null && service.find(job).isEmpty() && !h.getLevel().hasChunkAt(missing),
                    "Pending failure forced an absent chunk, queued too early, or erased installed fuel");
            var saved = be.saveWithoutMetadata();
            var queue = PWRMeltdownSavedData.get(h.getLevel()); queue.process(h.getLevel());
            h.assertTrue(queue.isPending(job) && queue.hasPendingController(be.getBlockPos()) && !h.getLevel().hasChunkAt(missing),
                    "World queue lost the pending controller or forced its absent boundary chunk");
            var restoredQueue = PWRMeltdownSavedData.load(queue.save(new CompoundTag()));
            h.getLevel().getDataStorage().set("hbm_pwr_meltdowns", restoredQueue);
            h.assertTrue(PWRMeltdownSavedData.get(h.getLevel()) == restoredQueue && restoredQueue.isPending(job)
                    && restoredQueue.hasPendingController(be.getBlockPos())
                    && restoredQueue.getPending(job).orElseThrow().requiredChunks().stream().anyMatch(pos -> (pos.getX() >> 4) == (missing.getX() >> 4) && (pos.getZ() >> 4) == (missing.getZ() >> 4)),
                    "Saved world queue lost pending geometry or controller ownership on reload");
            h.getLevel().setBlockAndUpdate(be.getBlockPos(), Blocks.AIR.defaultBlockState());
            restoredQueue.process(h.getLevel());
            h.assertTrue(restoredQueue.isPending(job) && restoredQueue.hasPendingController(be.getBlockPos())
                    && service.find(job).isEmpty() && !h.getLevel().hasChunkAt(missing),
                    "Removing the control panel cancelled failure or caused a forced chunk load");
            h.assertTrue(h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(be.getBlockPos()).inflate(5)).stream()
                    .noneMatch(entity -> entity.getItem().getItem() instanceof PWRFuelItem fuel && fuel.state() == PWRFuelItem.State.FRESH),
                    "Removing a failed panel dropped fresh copies of installed fuel");
            // Close the old panel opening before trying an otherwise valid
            // opposite controller: ownership must come from saved data now.
            h.getLevel().setBlockAndUpdate(be.getBlockPos(), ModBlocks.PWR_CASING.get().defaultBlockState());
            var otherPos = be.getBlockPos().south(4);
            h.getLevel().setBlockAndUpdate(otherPos, ModBlocks.PWR_CONTROLLER.get().defaultBlockState().setValue(PWRControllerBlock.FACING, Direction.SOUTH));
            var other = (PWRControllerBlockEntity) h.getLevel().getBlockEntity(otherPos);
            h.assertTrue(!other.assemble() && other.getAssemblyError().toLowerCase(java.util.Locale.ROOT).contains("pending"),
                    "A second controller stole pending-meltdown components after the original panel was removed");
            h.getLevel().setBlockAndUpdate(otherPos, ModBlocks.PWR_PORT.get().defaultBlockState());
            h.getLevel().setBlockAndUpdate(be.getBlockPos(), Blocks.AIR.defaultBlockState());
            // Explicit disposable-world TEST-HARNESS load, not a reactor ticket
            // or production-code chunk request. This models external arrival.
            h.getLevel().getChunkAt(missing);
            restoredQueue.tryFinishNow(h.getLevel(), job);
            h.assertTrue(restoredQueue.isFinished(job) && !restoredQueue.isPending(job)
                    && !restoredQueue.hasPendingController(be.getBlockPos()) && service.find(job).isPresent(),
                    "External boundary arrival did not finish the panel-independent saved reaction");
            h.assertBlockPresent(ModBlocks.CORIUM_BLOCK.get(), POS);
            h.assertBlockPresent(ModBlocks.CORIUM_BLOCK.get(), new BlockPos(2, 2, 3));
            float dose = ChunkRadiationManager.getRadiation(h.getLevel(), be.getMeltdownCenter().getX(), be.getMeltdownCenter().getY(), be.getMeltdownCenter().getZ());
            service.cancel(job);
            var stale = new PWRControllerBlockEntity(be.getBlockPos(), ModBlocks.PWR_CONTROLLER.get().defaultBlockState()); stale.setLevel(h.getLevel()); stale.load(saved); tick(stale, 2);
            h.assertTrue(stale.amountLoaded == 0 && service.find(job).isEmpty()
                    && ChunkRadiationManager.getRadiation(h.getLevel(), be.getMeltdownCenter().getX(), be.getMeltdownCenter().getY(), be.getMeltdownCenter().getZ()) == dose,
                    "Stale pending controller NBT recreated a finished explosion, fuel or radiation");
        } finally { cleanupOwnReaction(h.getLevel(), job); }
        h.succeed();
    }

    @GameTest(template = "pwr_large", batch = "pwr_large", timeoutTicks = 400)
    public static void largeVesselsAreBoundedAndHeatSinksCannotOverflowCapacity(GameTestHelper h) {
        for (int x = 1; x <= 17; x++) for (int y = 1; y <= 17; y++) for (int z = 1; z <= 17; z++)
            h.setBlock(new BlockPos(x, y, z), x == 1 || x == 17 || y == 1 || y == 17 || z == 1 || z == 17 ? ModBlocks.PWR_CASING.get() : ModBlocks.PWR_CHANNEL.get());
        var core = new BlockPos(9, 9, 1); h.setBlock(core, ModBlocks.PWR_CONTROLLER.get().defaultBlockState().setValue(PWRControllerBlock.FACING, Direction.NORTH));
        h.setBlock(new BlockPos(9, 9, 9), ModBlocks.PWR_FUEL.get()); h.setBlock(new BlockPos(9, 8, 9), ModBlocks.PWR_NEUTRON_SOURCE.get());
        var be = (PWRControllerBlockEntity) h.getBlockEntity(core);
        h.assertTrue(!be.assemble() && be.getAssemblyError().contains("4096"), "Oversized PWR escaped its bounded flood fill");
        // Shrink one boundary face in each dimension: 16^3 envelope, fewer than4096 reachable members.
        for (int x = 1; x <= 16; x++) for (int y = 1; y <= 16; y++) for (int z = 1; z <= 16; z++)
            if (x == 16 || y == 16 || z == 16) h.setBlock(new BlockPos(x, y, z), ModBlocks.PWR_CASING.get());
        int sinks = 0;
        for (int x = 2; x < 16 && sinks < 100; x++) for (int y = 2; y < 16 && sinks < 100; y++) {
            h.setBlock(new BlockPos(x, y, 2), ModBlocks.PWR_HEATSINK.get()); sinks++;
        }
        h.assertTrue(be.assemble() && be.getPartCount() <= 4096 && be.heatsinkCount == 80 && be.coreHeatCapacity == 50_000_000L,
                "Valid variable-size vessel failed or heat sinks exceeded their legacy80 cap");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "pwr_recipes", timeoutTicks = 200)
    public static void chemicalPlantMakesCoolantAndActuallyCoolsSpentAssemblies(GameTestHelper h) {
        var pos = new BlockPos(3, 1, 3); h.setBlock(pos, ModBlocks.CHEMICAL_PLANT.get());
        var plant = (MachineChemicalPlantBlockEntity) h.getBlockEntity(pos);
        var coolant = (ChemicalPlantRecipe) h.getLevel().getRecipeManager().byKey(id("coolant")).orElseThrow();
        for (var recipe : List.of(coolant, (ChemicalPlantRecipe) h.getLevel().getRecipeManager().byKey(id("cool_heu235")).orElseThrow())) {
            plant.setSelectedRecipe(recipe.getId());
            for (int input = 0; input < recipe.getItemInputs().size(); input++) {
                var ingredient = recipe.getItemInputs().get(input); plant.getInventory().setStackInSlot(4 + input, ingredient.ingredient().getItems()[0].copyWithCount(ingredient.count()));
            }
            for (int input = 0; input < recipe.getFluidInputs().size(); input++) {
                var fluid = recipe.getFluidInputs().get(input); h.assertTrue(plant.getInputTanks()[input].fillMb(BuiltInRegistries.FLUID.get(fluid.fluidId()), fluid.amount()) == fluid.amount(), "PWR recipe fluid batch does not fit the working plant");
            }
            plant.setEnergyStored((long) recipe.getDuration() * recipe.getPowerConsumption());
            for (int t = 0; t < recipe.getDuration(); t++) MachineChemicalPlantBlockEntity.tick(h.getLevel(), plant.getBlockPos(), plant.getBlockState(), plant);
            h.assertTrue(plant.getInventory().getStackInSlot(4).isEmpty() && plant.getEnergyStored() == 0, "PWR chemical bridge failed exact input/power consumption: " + recipe.getId());
            if (recipe == coolant) h.assertTrue(plant.getOutputTanks()[0].getFill() == 2000, "Saltpeter/water did not make2000mB primary coolant");
            else h.assertTrue(plant.getInventory().getStackInSlot(7).is(PWRFuels.stack(PWRFuelDefinition.HEU235, PWRFuelItem.State.DEPLETED, 1).getItem())
                    && plant.getOutputTanks()[0].getFill() == 1000, "Hot assembly did not become depleted with1000mBsteam");
            for (var tank : plant.getOutputTanks()) tank.drainMb(24000);
        }
        for (var definition : PWRFuelDefinition.values()) {
            var recycled = (ShredderRecipe) h.getLevel().getRecipeManager().byKey(id("recycle_" + definition.id())).orElseThrow();
            h.assertTrue(recycled.getInput().test(PWRFuels.stack(definition, PWRFuelItem.State.DEPLETED, 1))
                    && recycled.getResultItem(h.getLevel().registryAccess()).is(ModItems.NUCLEAR_WASTE_TINY.get())
                    && recycled.getResultItem(h.getLevel().registryAccess()).getCount() == (definition.id().startsWith("bfb") ? 18 : 12), "Spent assembly recovery does not preserve its fuel-material amount");
        }
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "pwr_recipes", timeoutTicks = 400)
    public static void pricedFreshFuelCannotCreateEMCThroughActualSpentWasteRecovery(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE") || com.hbm_m.config.ModClothConfig.get().projectEPolicy
                != com.hbm_m.config.ModClothConfig.ProjectEPolicy.PERMISSIVE) { h.succeed(); return; }
        var proxy = Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);
        var value = Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue", ItemStack.class);
        h.succeedWhen(() -> {
            try {
                long wasteUnit = ((Number) value.invoke(proxy, new ItemStack(ModItems.NUCLEAR_WASTE_TINY.get()))).longValue();
                for (var definition : PWRFuelDefinition.values()) {
                    long freshValue = ((Number) value.invoke(proxy, fresh(definition, 1))).longValue();
                    long hotValue = ((Number) value.invoke(proxy, PWRFuels.stack(definition, PWRFuelItem.State.HOT, 1))).longValue();
                    long spentValue = ((Number) value.invoke(proxy, PWRFuels.stack(definition, PWRFuelItem.State.DEPLETED, 1))).longValue();
                    h.assertTrue(hotValue == 0 && spentValue == 0, "A stateful PWR reactor product became directly transmutable");
                    if (freshValue > 0) h.assertTrue(freshValue >= wasteUnit * (definition.id().startsWith("bfb") ? 18 : 12), "PWR depletion/recovery creates EMC: " + definition + ": fresh=" + freshValue + ", tiny waste=" + wasteUnit);
                }
                for (var definition : new PWRFuelDefinition[]{PWRFuelDefinition.MEU, PWRFuelDefinition.HEU233, PWRFuelDefinition.HEU235, PWRFuelDefinition.HEP239}) {
                    if (((Number) value.invoke(proxy, fresh(definition, 1))).longValue() <= 0) {
                        var diagnostic = new StringBuilder("Baseline PWR assembly lost its recipe-derived EMC: ").append(definition).append("; components:");
                        for (String path : List.of("yellowcake_powder", "billet_uranium", "uranium_ingot", "uranium_powder", "nugget_uranium",
                                "nugget_u238", "nugget_uranium_fuel", "uranium_fuel_ingot", "billet_uranium_fuel", "sulfur", "fluorite", "plate_polymer")) {
                            var itemId = ResourceLocation.fromNamespaceAndPath("hbm_m", path);
                            diagnostic.append(' ').append(path).append('=');
                            if (!BuiltInRegistries.ITEM.containsKey(itemId)) diagnostic.append("[unregistered]");
                            else diagnostic.append(value.invoke(proxy, new ItemStack(BuiltInRegistries.ITEM.get(itemId))));
                        }
                        h.assertTrue(false, diagnostic.toString());
                    }
                }
            } catch (ReflectiveOperationException error) { throw new AssertionError("Cannot inspect PWR fuel EMC", error); }
        });
    }
}
