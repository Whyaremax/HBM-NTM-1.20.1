package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.FluidDuctBlock;
import com.hbm_m.block.machines.MachineCompressorBlock;
import com.hbm_m.block.machines.MachineIntakeBlock;
import com.hbm_m.block.machines.MachineLargeTurbineBlock;
import com.hbm_m.block.machines.fusion.FusionAttachmentBlock;
import com.hbm_m.blockentity.machines.BarrelSteelBlockEntity;
import com.hbm_m.blockentity.machines.FluidDuctBlockEntity;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.blockentity.machines.MachineCompressorBlockEntity;
import com.hbm_m.blockentity.machines.MachineFluidTankBlockEntity;
import com.hbm_m.blockentity.machines.MachineIntakeBlockEntity;
import com.hbm_m.blockentity.machines.MachineLargeTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamCondenserBlockEntity;
import com.hbm_m.blockentity.machines.fusion.MachineFusionBoilerBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidDuctItem;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.mojang.authlib.GameProfile;
import java.util.LinkedHashSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
import static net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;

@GameTestHolder("hbm_m_fusion")
@PrefixGameTestTemplate(false)
public final class FusionSurvivalGameTests {
    private static IFluidHandler fluids(BlockEntity block, Direction side) {
        return block.getCapability(ForgeCapabilities.FLUID_HANDLER, side).orElseThrow(AssertionError::new);
    }

    private static IEnergyStorage power(BlockEntity block, Direction side) {
        return block.getCapability(ForgeCapabilities.ENERGY, side).orElseThrow(AssertionError::new);
    }

    private static int move(IFluidHandler from, IFluidHandler to, Fluid type, int limit) {
        var offered = from.drain(new FluidStack(type, limit), SIMULATE);
        if (offered.isEmpty()) return 0;
        int amount = to.fill(offered, SIMULATE);
        if (amount == 0) return 0;
        var paid = from.drain(new FluidStack(type, amount), EXECUTE);
        if (paid.getFluid() != type || paid.getAmount() != amount || to.fill(paid, EXECUTE) != amount)
            throw new AssertionError("Simulated fluid exchange diverged for " + type);
        return amount;
    }

    private static void ducts(GameTestHelper h, Fluid type, BlockPos... positions) {
        for (BlockPos relative : positions) {
            h.setBlock(relative, ModBlocks.FLUID_DUCT.get());
            ((FluidDuctBlockEntity) h.getBlockEntity(relative)).setFluidType(type);
        }
        var duct = (FluidDuctBlock) ModBlocks.FLUID_DUCT.get();
        for (BlockPos relative : positions) {
            var at = h.absolutePos(relative);
            h.getLevel().setBlockAndUpdate(at, duct.getConnectionState(h.getLevel(), at));
        }
    }

    private static void overheadDuct(GameTestHelper h, Fluid type, int height, BlockPos source, BlockPos... sinks) {
        var path = new LinkedHashSet<BlockPos>();
        for (int y = source.getY(); y <= height; y++) path.add(source.atY(y));
        for (BlockPos sink : sinks) {
            for (int y = sink.getY(); y <= height; y++) path.add(sink.atY(y));
            for (int x = Math.min(source.getX(), sink.getX()); x <= Math.max(source.getX(), sink.getX()); x++)
                path.add(new BlockPos(x, height, source.getZ()));
            for (int z = Math.min(source.getZ(), sink.getZ()); z <= Math.max(source.getZ(), sink.getZ()); z++)
                path.add(new BlockPos(sink.getX(), height, z));
        }
        for (var pos : path) h.assertTrue(h.getBlockState(pos).isAir(), "Fixture duct overlaps another block at " + pos);
        ducts(h, type, path.toArray(BlockPos[]::new));
    }

    private static ItemStack craft(GameTestHelper h, String path, ItemStack... stacks) {
        var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 3, 3);
        for (int i = 0; i < stacks.length; i++) grid.setItem(i, stacks[i].copy());
        var recipe = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow();
        h.assertTrue(recipe.getId().equals(ResourceLocation.fromNamespaceAndPath("hbm_m", "crafting/" + path)),
                "Unexpected crafting route for " + path + ": " + recipe.getId());
        return recipe.assemble(grid, h.getLevel().registryAccess());
    }

    @GameTest(template = "fusion_facility", batch = "fusion_survival")
    public static void nativePressureInfrastructureCraftsAndCanBeConfiguredInSurvival(GameTestHelper h) {
        var steel = new ItemStack(ModItems.PLATE_STEEL.get());
        var aluminum = new ItemStack(ModItems.PLATE_ALUMINUM.get());
        var ingot = new ItemStack(ModItems.getIngot(ModIngots.STEEL).get());
        var empty = ItemStack.EMPTY;
        var duct = craft(h, "fluid_duct", steel, aluminum, steel, empty, empty, empty, steel, aluminum, steel);
        var identifier = craft(h, "fluid_identifier", new ItemStack(Items.BLUE_DYE), empty, empty,
                new ItemStack(ModItems.VACUUM_TUBE.get()), empty, empty, new ItemStack(ModItems.PLATE_IRON.get()));
        var barrel = craft(h, "barrel_steel", steel, ingot, steel, steel, empty, steel, steel, ingot, steel);
        h.assertTrue(duct.is(ModItems.FLUID_DUCT.get()) && duct.getCount() == 8 && FluidDuctItem.getFluidType(duct).isEmpty()
                && identifier.is(ModItems.FLUID_IDENTIFIER.get()) && barrel.is(ModBlocks.BARREL_STEEL.get().asItem()),
                "Native plumbing recipes didn't produce the working item IDs");
        var player = FakePlayerFactory.get(h.getLevel(), new GameProfile(
                UUID.fromString("51750638-1168-4029-abe8-7275e82a8824"), "[hbm-fusion-pipe]"));
        var clicked = new BlockPos(12, 1, 12);
        h.setBlock(clicked, Blocks.STONE);
        var playerPos = Vec3.atCenterOf(h.absolutePos(clicked.south(2)));
        player.moveTo(playerPos.x, playerPos.y, playerPos.z);
        player.setGameMode(GameType.SURVIVAL);
        var hand = InteractionHand.MAIN_HAND;
        try {
            player.setItemInHand(hand, duct);
            var anchor = h.absolutePos(clicked);
            var ductPos = anchor.above();
            h.assertTrue(duct.getItem().useOn(new UseOnContext(player, hand,
                            new BlockHitResult(Vec3.atCenterOf(anchor), Direction.UP, anchor, false))).consumesAction()
                            && duct.getCount() == 7, "Crafted duct did not place or cost one item in Survival");
            var warm = ModFluids.PERFLUOROMETHYL.getSource();
            // Select the same reusable identifier setting the GUI writes to the item.
            FluidIdentifierItem.setType(identifier, warm, true);
            player.setItemInHand(hand, identifier);
            player.setShiftKeyDown(true);
            h.assertTrue(identifier.getItem().useOn(new UseOnContext(player, hand,
                            new BlockHitResult(Vec3.atCenterOf(ductPos), Direction.UP, ductPos, false))).consumesAction()
                    && ((FluidDuctBlockEntity) h.getLevel().getBlockEntity(ductPos)).getFluidType() == warm
                    && identifier.getCount() == 1, "Crafted identifier failed to configure the native duct");
        } finally {
            player.setShiftKeyDown(false);
            player.setItemInHand(hand, ItemStack.EMPTY);
        }
        MainRegistry.LOGGER.info("HBM_FUSION_PLUMBING_CRAFT_PASS ducts=8 reusableIdentifier=true steelBarrel=true");
        h.succeed();
    }

    @GameTest(template = "fusion_facility", batch = "fusion_survival", timeoutTicks = 125)
    public static void nativeBottomPortAcceptsAndExportsFiniteCoolant(GameTestHelper h) {
        var core = FusionFacilityGameTests.CORE.above(2);
        var torus = FusionFacilityGameTests.buildTorus(h, core);
        var duct = core.below();
        var barrelPos = duct.west();
        var cold = ModFluids.PERFLUOROMETHYL_COLD.getSource();
        var warm = ModFluids.PERFLUOROMETHYL.getSource();
        h.setBlock(barrelPos, ModBlocks.BARREL_STEEL.get());
        var barrel = (BarrelSteelBlockEntity) h.getBlockEntity(barrelPos);
        var barrelPort = fluids(barrel, null);
        h.assertTrue(barrelPort.fill(new FluidStack(cold, 300), EXECUTE) == 300, "Cold PFC seed rejected");
        while (barrel.getMode() != 0) barrel.handleModeButton();
        ducts(h, cold, duct);
        h.runAfterDelay(50, () -> {
            h.assertTrue(barrel.getFluidTank().isEmpty() && torus.getCoolantTanks()[0].isEmpty()
                    && torus.getCoolantTanks()[1].getFill() == 300, "Native duct didn't charge the bottom port");
            barrel.getFluidTank().setTankType(warm);
            while (barrel.getMode() != 2) barrel.handleModeButton();
            h.setBlock(duct, Blocks.AIR);
            ducts(h, warm, duct);
        });
        h.runAfterDelay(100, () -> {
            h.assertTrue(barrel.getFluidTank().getStoredFluid() == warm && barrel.getFluidTank().getFill() == 300
                    && torus.getCoolantTanks()[1].isEmpty(), "Native duct didn't return every mB from the same port");
            MainRegistry.LOGGER.info("HBM_FUSION_BOTTOM_DUCT_PASS finiteCoolantMb=300");
            h.succeed();
        });
    }

    private static MachineCompressorBlockEntity compressor(GameTestHelper h, BlockPos at, int pressure) {
        h.setBlock(at, ModBlocks.COMPRESSOR.get().defaultBlockState().setValue(MachineCompressorBlock.FACING, Direction.NORTH));
        var block = (MachineCompressorBlockEntity) h.getBlockEntity(at);
        h.assertTrue(block.isFacilityReady() && block.setInputPressure(pressure)
                && block.setSelectedFluid(ModFluids.PERFLUOROMETHYL.getSource()), "Cryogen stage did not form");
        return block;
    }

    private static MachineChemicalPlantBlockEntity chemicalPlant(GameTestHelper h, BlockPos at, String path) {
        h.setBlock(at, ModBlocks.CHEMICAL_PLANT.get());
        var plant = (MachineChemicalPlantBlockEntity) h.getBlockEntity(at);
        h.assertTrue(plant.trySetSelectedRecipe(ResourceLocation.fromNamespaceAndPath("hbm_m", "chemplant/" + path)),
                "Chemical Plant could not select " + path);
        return plant;
    }

    private static ItemStack waterSource(GameTestHelper h) {
        var alu = new ItemStack(ModItems.PLATE_ALUMINUM.get());
        var bucket = new ItemStack(Items.WATER_BUCKET);
        var basic = craft(h, "inf_water", alu, alu, alu, bucket, new ItemStack(Items.DIAMOND), bucket, alu, alu, alu);
        var pipe = new ItemStack(ModItems.PIPE_STEEL.get());
        var mk2 = craft(h, "inf_water_mk2", basic, pipe, basic, pipe, new ItemStack(ModItems.SHELL_STEEL.get()),
                pipe, basic, pipe, basic);
        var port = mk2.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
        h.assertTrue(basic.is(ModItems.INFINITE_WATER_500.get()) && mk2.is(ModItems.INFINITE_WATER_5000.get())
                && port.drain(10_000, SIMULATE).getFluid() == Fluids.WATER
                && port.drain(10_000, SIMULATE).getAmount() == 5000
                && port.drain(new FluidStack(Fluids.LAVA, 1000), EXECUTE).isEmpty(), "Water recipe leaked a universal fluid source");
        return mk2;
    }

    @GameTest(template = "fusion_facility", batch = "fusion_survival_feeds", timeoutTicks = 660)
    public static void chemicalPlantsMakeStarterFuelFromFiniteWaterAndIntakeAir(GameTestHelper h) {
        var heavyPlant = chemicalPlant(h, new BlockPos(10, 1, 16), "bomb_heavy_water_extraction");
        var deuteriumPlant = chemicalPlant(h, new BlockPos(23, 1, 16), "chem_deuterium");
        var oxygenPlant = chemicalPlant(h, new BlockPos(36, 1, 16), "chem_oxygen");
        var intakePos = new BlockPos(47, 1, 16);
        h.setBlock(intakePos, ModBlocks.INTAKE.get().defaultBlockState().setValue(MachineIntakeBlock.FACING, Direction.NORTH));
        var intake = h.getBlockEntity(intakePos);
        var loads = new IEnergyStorage[]{power(heavyPlant, null), power(deuteriumPlant, null),
                power(oxygenPlant, null), power(intake, Direction.WEST)};
        int[] energy = {800_000, 100_000, 8_000, 800};
        var heavy = fluids(heavyPlant, null);
        var deuteriumOut = fluids(deuteriumPlant, null);
        var oxygenOut = fluids(oxygenPlant, null);
        var airOut = fluids(intake, Direction.NORTH);
        var waterPos = new BlockPos(10, 1, 28);
        h.setBlock(waterPos, ModBlocks.BARREL_STEEL.get());
        var waterBarrel = (BarrelSteelBlockEntity) h.getBlockEntity(waterPos);
        var identifier = new ItemStack(ModItems.FLUID_IDENTIFIER.get());
        FluidIdentifierItem.setType(identifier, Fluids.WATER, true);
        var itemPort = waterBarrel.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(itemPort.insertItem(MachineFluidTankBlockEntity.SLOT_ID_IN, identifier, false).isEmpty()
                && itemPort.insertItem(MachineFluidTankBlockEntity.SLOT_LOAD_IN, waterSource(h), false).isEmpty(),
                "Steel Barrel rejected its water filter or source item");
        var waterOut = fluids(waterBarrel, Direction.NORTH);
        int[] water = {100_000}, heavyTransferred = {0}, airTransferred = {0};
        var d = new FluidStack(ModFluids.DEUTERIUM.getSource(), 500);
        var o = new FluidStack(ModFluids.OXYGEN.getSource(), 500);
        long[] last = {Long.MIN_VALUE};
        h.runAfterDelay(650, () -> h.fail("Starter gas production stalled: remaining water=" + water[0]
                + " source tank=" + waterBarrel.getFluidTank().getTankType() + "/" + waterBarrel.getFluidTank().getFill()
                + " heavy input=" + sum(heavyPlant.getInputTanks()) + " heavy produced=" + heavyTransferred[0]
                + " air produced=" + airTransferred[0]
                + " deuterium=" + deuteriumOut.drain(d, SIMULATE).getAmount()
                + " oxygen=" + oxygenOut.drain(o, SIMULATE).getAmount()));
        h.onEachTick(() -> {
            long epoch = h.getLevel().getGameTime();
            if (last[0] == epoch) return;
            last[0] = epoch;
            for (int i = 0; i < loads.length; i++) energy[i] -= loads[i].receiveEnergy(energy[i], false);
            water[0] -= move(waterOut, heavy, Fluids.WATER, water[0]);
            heavyTransferred[0] += move(heavy, deuteriumOut, ModFluids.HEAVYWATER.getSource(), 2000);
            airTransferred[0] += move(airOut, oxygenOut, ModFluids.AIR.getSource(), 8000);
            if (deuteriumOut.drain(d, SIMULATE).getAmount() != 500 || oxygenOut.drain(o, SIMULATE).getAmount() != 500)
                return;
            h.assertTrue(water[0] == 0 && heavyTransferred[0] == 2000 && airTransferred[0] == 8000
                    && sum(heavyPlant.getInputTanks()) == 0 && sum(deuteriumPlant.getInputTanks()) == 0
                    && sum(oxygenPlant.getInputTanks()) == 0, "Starter gases didn't pay their finite material costs");
            for (int i = 0; i < loads.length; i++)
                h.assertTrue(energy[i] == 0 && loads[i].getEnergyStored() == 0, "Unexpected energy bill for fuel stage " + i);
            h.assertTrue(deuteriumOut.drain(d, EXECUTE).getAmount() == 500 && oxygenOut.drain(o, EXECUTE).getAmount() == 500,
                    "Starter gas outputs weren't extractable");
            MainRegistry.LOGGER.info("HBM_FUSION_SURVIVAL_FEEDS_PASS craftedWaterMk2=true deuteriumMb=500 oxygenMb=500 waterMb=100000 airMb=8000 paidFE=908800");
            h.succeed();
        });
    }

    private record Turbine(MachineLargeTurbineBlockEntity block, IEnergyStorage energy) {
        private long waterUnits(int inputUnits, int outputUnits) {
            return (long) inputUnits * block.getTanks()[0].getFill() + (long) outputUnits * block.getTanks()[1].getFill();
        }
    }

    private static Turbine turbine(GameTestHelper h, BlockPos at, Fluid input) {
        h.setBlock(at, ModBlocks.MACHINE_LARGE_TURBINE.get().defaultBlockState()
                .setValue(MachineLargeTurbineBlock.FACING, Direction.NORTH));
        var block = (MachineLargeTurbineBlockEntity) h.getBlockEntity(at);
        h.assertTrue(block.isFacilityReady() && block.configureInput(input), "Turbine stage did not form");
        return new Turbine(block, power(h.getBlockEntity(at.south(3)), Direction.SOUTH));
    }

    /** Test-side metered bus: no energy is injected after commissioning. */
    private static final class Meter {
        private long reserve = 40_000_000L;
        private long gross;

        void collect(IEnergyStorage producer) {
            int generated = producer.extractEnergy(Integer.MAX_VALUE, false);
            reserve += generated;
            gross += generated;
        }

        int charge(IEnergyStorage load, int target) {
            int wanted = Math.max(0, target - load.getEnergyStored());
            int accepted = load.receiveEnergy((int) Math.min(reserve, wanted), false);
            reserve -= accepted;
            return accepted;
        }
    }

    @GameTest(template = "fusion_facility", batch = "fusion_survival_budget", timeoutTicks = 550)
    public static void coldStartAndSustainStarterFusionWithPositiveMeteredOutput(GameTestHelper h) {
        var core = FusionFacilityGameTests.CORE;
        var torus = FusionFacilityGameTests.buildTorus(h, core);
        var klystron = FusionFacilityGameTests.buildKlystron(h, FusionFacilityGameTests.KLY, Direction.NORTH);
        var torusFluid = fluids(torus, Direction.DOWN);
        var solenoid = power(torus, Direction.DOWN);
        var ignition = FusionFacilityGameTests.klyPower(klystron);
        var air = ModFluids.AIR.getSource();
        var warm = ModFluids.PERFLUOROMETHYL.getSource();
        var cold = ModFluids.PERFLUOROMETHYL_COLD.getSource();
        var deuterium = ModFluids.DEUTERIUM.getSource();
        var oxygen = ModFluids.OXYGEN.getSource();
        var superhot = ModFluids.SUPERHOTSTEAM.getSource();
        var hot = ModFluids.HOTSTEAM.getSource();
        var steam = ModFluids.STEAM.getSource();
        var spent = ModFluids.SPENTSTEAM.getSource();
        var meter = new Meter();

        var firstPos = new BlockPos(12, 1, 40);
        var secondPos = firstPos.east(8);
        var first = compressor(h, firstPos, 0);
        var second = compressor(h, secondPos, 1);
        var warmPort = fluids(h.getBlockEntity(firstPos.east()), Direction.EAST);
        ducts(h, warm, firstPos.east(2), firstPos.east(3), firstPos.east(4), firstPos.east(5), firstPos.east(6));
        overheadDuct(h, warm, 13, firstPos.west(2), core.west(6).above(5));
        overheadDuct(h, cold, 14, secondPos.east(2), core.above(5));
        h.assertTrue(warmPort.fill(new FluidStack(warm, 4000), EXECUTE) == 4000, "Cold start must begin with warm coolant");

        var intakes = new MachineIntakeBlockEntity[3];
        var airFeed = new BlockPos[intakes.length];
        var intakePower = new IEnergyStorage[intakes.length];
        for (int i = 0; i < intakes.length; i++) {
            var at = new BlockPos(32 + 4 * i, 1, 8);
            h.setBlock(at, ModBlocks.INTAKE.get().defaultBlockState().setValue(MachineIntakeBlock.FACING, Direction.NORTH));
            intakes[i] = (MachineIntakeBlockEntity) h.getBlockEntity(at);
            airFeed[i] = at.north();
            intakePower[i] = power(intakes[i], Direction.WEST);
        }
        overheadDuct(h, air, 12, FusionFacilityGameTests.KLY.east(3), airFeed);

        var boilerPos = core.east(12);
        h.setBlock(boilerPos, ModBlocks.BOILER_FUSION.get().defaultBlockState().setValue(FusionAttachmentBlock.FACING, Direction.EAST));
        var boiler = (MachineFusionBoilerBlockEntity) h.getBlockEntity(boilerPos);
        var boilerFluid = fluids(boiler, null);
        var stage1Pos = new BlockPos(36, 1, 23);
        var stage2Pos = new BlockPos(44, 1, 23);
        var stage3aPos = new BlockPos(52, 1, 23);
        var stage3bPos = new BlockPos(52, 1, 32);
        var stage1 = turbine(h, stage1Pos, superhot);
        var stage2 = turbine(h, stage2Pos, hot);
        var stage3a = turbine(h, stage3aPos, steam);
        var stage3b = turbine(h, stage3bPos, steam);
        var turbines = new Turbine[]{stage1, stage2, stage3a, stage3b};
        var condenserPos = new BlockPos(53, 1, 44);
        h.setBlock(condenserPos, ModBlocks.STEAM_CONDENSER.get());
        var condenser = (MachineSteamCondenserBlockEntity) h.getBlockEntity(condenserPos);
        overheadDuct(h, superhot, 7, boilerPos.east(2).south(2), stage1Pos.north(2));
        overheadDuct(h, hot, 8, stage1Pos.east(2), stage2Pos.north(2));
        overheadDuct(h, steam, 9, stage2Pos.east(2), stage3aPos.north(2), stage3bPos.north(2));
        overheadDuct(h, spent, 10, condenserPos.above(), stage3aPos.east(2), stage3bPos.east(2));
        overheadDuct(h, Fluids.WATER, 11, condenserPos.west(), boilerPos.west().north(2));
        h.assertTrue(boilerFluid.fill(new FluidStack(Fluids.WATER, 32_000), EXECUTE) == 32_000,
                "Closed water circuit didn't accept its finite charge");
        var compressorPower = new IEnergyStorage[]{power(first, null), power(second, null)};

        h.assertTrue(torus.setSelectedRecipeId(FusionFacilityGameTests.phase("do"))
                && torus.getTemperature() == 293 && torus.getEnergyStored() == 0, "Torus wasn't initially cold and uncharged");
        int[] fuelStock = {7000, 7000};
        Fluid[] fuels = {deuterium, oxygen};
        int[] run = {0};
        long[] last = {Long.MIN_VALUE}, startBalance = {-1L}, startGross = {0};
        long[] compressorCharges = new long[2], returnedWater = {0};
        boolean[] started = {false}, done = {false};
        h.onEachTick(() -> {
            var epoch = h.getLevel().getGameTime();
            if (done[0] || last[0] == epoch) return;
            last[0] = epoch;
            for (var turbine : turbines) meter.collect(turbine.energy());
            meter.charge(solenoid, 10_000_000);
            meter.charge(ignition, 25_000_000);
            for (int i = 0; i < compressorPower.length; i++)
                compressorCharges[i] += meter.charge(compressorPower[i], 100_000);
            for (var load : intakePower) meter.charge(load, 2_000);
            for (int i = 0; i < fuels.length; i++)
                fuelStock[i] -= torusFluid.fill(new FluidStack(fuels[i], fuelStock[i]), EXECUTE);
            int coolant = sum(torus.getCoolantTanks()) + sum(first.getTanks()) + sum(second.getTanks());
            h.assertTrue(coolant == 4000, "Cryogen loop lost fluid across a pressure channel: " + coolant);

            returnedWater[0] += condenser.getThroughput();
            long waterUnits = 100L * (sum(boiler.getTanks()) + sum(condenser.getTanks()))
                    + stage1.waterUnits(100, 10) + stage2.waterUnits(10, 1)
                    + stage3a.waterUnits(1, 100) + stage3b.waterUnits(1, 100);
            h.assertTrue(waterUnits == 3_200_000, "Steam loop lost water: " + waterUnits);

            if (!started[0]) {
                if (torus.getTemperature() > 123 || klystron.getAirTank().getFill() < 100_000
                        || torus.getCoolantTanks()[0].getFill() < 1000) return;
                h.assertTrue(klystron.setOutputTarget(250_000), "Starter ignition setting rejected");
                meter.charge(ignition, 25_000_000);
                started[0] = true;
                return;
            }
            h.assertTrue(torus.isActive() && torus.getPlasmaEnergy() == 1_250_000,
                    "Fusion stopped or throttled: temperature=" + torus.getTemperature()
                            + ", ignition=" + torus.getKlystronEnergy() + ", bus=" + meter.reserve);
            run[0]++;
            if (run[0] == 80) {
                startBalance[0] = balance(meter, ignition, solenoid, compressorPower, intakePower);
                startGross[0] = meter.gross;
            }
            if (run[0] == 240) {
                long delta = balance(meter, ignition, solenoid, compressorPower, intakePower) - startBalance[0];
                long coldBatches = (compressorCharges[1] - compressorPower[1].getEnergyStored()) / 125_000L;
                h.assertTrue(meter.gross - startGross[0] > 50_000_000L && delta > 16_000_000L
                        && returnedWater[0] > 250_000L && coldBatches > 4,
                        "Starter loop did not sustain its surplus and recycle coolant: net=" + delta
                                + ", condensate=" + returnedWater[0] + ", cold batches=" + coldBatches);
                done[0] = true;
                torus.setRecoveryPaused(true);
                klystron.setOutputTarget(0);
                int retainedFuel = sum(torus.getProcessTanks());
                long retainedPower = torus.getEnergyStored() + klystron.getEnergyStored();
                h.runAfterDelay(4, () -> {
                    h.assertTrue(!torus.isActive() && klystron.getOutput() == 0 && torus.getPlasmaEnergy() == 0
                            && sum(torus.getProcessTanks()) == retainedFuel
                            && torus.getEnergyStored() + klystron.getEnergyStored() == retainedPower,
                            "Shutdown spent fuel or power or replayed plasma");
                    MainRegistry.LOGGER.info("HBM_FUSION_SURVIVAL_BUDGET_PASS nativeAirSteamWaterCoolant=true shutdown=true activeTicks={} measuredTicks=160 grossFE={} netFE={} returnedWaterMb={} coldBatches={} airConsumedMb={}",
                            run[0], meter.gross - startGross[0], delta, returnedWater[0], coldBatches, 2500L * run[0]);
                    h.succeed();
                });
            }
        });
    }

    private static int sum(FluidTank[] tanks) {
        int total = 0;
        for (var tank : tanks) total += tank.getFill();
        return total;
    }

    private static long balance(Meter meter, IEnergyStorage ignition, IEnergyStorage solenoid,
                                IEnergyStorage[] compressors, IEnergyStorage[] intakes) {
        long available = meter.reserve + ignition.getEnergyStored() + solenoid.getEnergyStored();
        for (var load : compressors) available += load.getEnergyStored();
        for (var load : intakes) available += load.getEnergyStored();
        return available;
    }
}
