package com.hbm_m.gametest;

import com.hbm_m.api.fluids.FluidNetProvider;
import com.hbm_m.api.fluids.ForgeFluidHandlerAdapter;
import com.hbm_m.api.network.UniNodespace;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnBlock;
import com.hbm_m.blockentity.machines.AnvilBlockEntity;
import com.hbm_m.blockentity.machines.BarrelSteelBlockEntity;
import com.hbm_m.blockentity.machines.FluidDuctBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKColumnBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKHeaterBlockEntity;
import com.hbm_m.handler.rbmk.NeutronNodeWorld;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.trait.FT_Heatable;
import com.hbm_m.inventory.menu.RBMKHeaterMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.AnvilRecipe;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Actual component IO/epochs; deliberate heat probes are not claimed as earned reactor production. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class RBMKHeaterGameTests {
    private static final BlockPos CENTER = new BlockPos(3, 1, 3);
    private static final IFluidHandler.FluidAction EXECUTE = IFluidHandler.FluidAction.EXECUTE;
    private static final IFluidHandler.FluidAction SIMULATE = IFluidHandler.FluidAction.SIMULATE;
    private static RBMKHeaterBlockEntity place(GameTestHelper h) {
        h.setBlock(CENTER, Blocks.AIR); h.setBlock(CENTER, ModBlocks.RBMK_HEATER.get());
        var block = (RBMKColumnBlock) ModBlocks.RBMK_HEATER.get();
        block.setPlacedBy(h.getLevel(), h.absolutePos(CENTER), block.defaultBlockState(), null, new ItemStack(block));
        return (RBMKHeaterBlockEntity) h.getBlockEntity(CENTER);
    }
    private static IFluidHandler port(RBMKHeaterBlockEntity be) {
        return be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
    }
    private static void tick(RBMKHeaterBlockEntity be) { RBMKHeaterBlockEntity.tick(be.getLevel(), be.getBlockPos(), be.getBlockState(), be); }
    private static FluidStack coolant(int amount) { return new FluidStack(ModFluids.COOLANT.getSource(), amount); }
    private static FluidStack hot(int amount) { return new FluidStack(ModFluids.COOLANT_HOT.getSource(), amount); }
    private static ItemStack identifier(net.minecraft.world.level.material.Fluid fluid) {
        var stack = new ItemStack(ModItems.FLUID_IDENTIFIER.get()); FluidIdentifierItem.setType(stack, fluid, true); return stack;
    }
    private static void close(GameTestHelper h, double actual, double expected, String reason) {
        h.assertTrue(Math.abs(actual - expected) < 0.000001, reason + ": " + actual + " != " + expected);
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_heater")
    public static void defaultCoolantPaysExactSourceHeatAndRepeatedCallbacksCannotProduceAgain(GameTestHelper h) {
        var be = place(h); be.heat = 1200; // Explicit isolated component heat probe.
        h.assertTrue(be.inputTank.getMaxFill() == 16000 && be.outputTank.getMaxFill() == 16000
                && be.getSelectedFluid() == ModFluids.COOLANT.getSource()
                && be.getOutputFluid() == ModFluids.COOLANT_HOT.getSource(), "Wrong source tanks/default coolant pair");
        h.assertTrue(port(be).fill(coolant(100), EXECUTE) == 100, "Actual finite coolant feed rejected");
        tick(be);
        h.assertTrue(be.inputTank.isEmpty() && be.outputTank.getFill() == 100 && be.getLastOperations() == 100,
                "Source coolant operation did not retain exact whole fluid mass");
        close(h, be.heat, 1185, "100mB coolant did not debit exactly30000TU/2000 degrees");
        long epoch = be.saveWithoutMetadata().getLong("heaterEpoch");
        h.assertTrue(port(be).fill(coolant(100), EXECUTE) == 100, "Second finite feed rejected");
        for (int i = 0; i < 20; i++) tick(be);
        h.assertTrue(be.inputTank.getFill() == 100 && be.outputTank.getFill() == 100
                && be.saveWithoutMetadata().getLong("heaterEpoch") == epoch, "Same-world-epoch callbacks duplicated processing");
        close(h, be.heat, 1185, "Repeated callback debited heat twice");
        h.assertTrue(!be.getCapability(ForgeCapabilities.ENERGY).isPresent(), "Heat-exchanger column became a fictitious direct FE generator");
        MainRegistry.LOGGER.info("HBM_RBMK_HEATER_PROCESS_PASS source16kTanks=true actual100ColdTo100Hot=true heatDebit15Degrees30000TU=true repeatedEpochInert=true noColumnFE=true explicitHeatProbeNotEarned=true");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_heater", timeoutTicks = 70)
    public static void waterUsesFirstTraitStepAndNeedsOneWholeHundredMbOutputSpace(GameTestHelper h) {
        var be = place(h);
        h.assertTrue(be.setSelectedFluid(Fluids.WATER), "Vanilla water first-step selection rejected");
        var trait = FluidType.getTrait(Fluids.WATER, FT_Heatable.class); var step = trait.getFirstStep();
        h.assertTrue(step.amountReq == 1 && step.amountProduced == 100 && step.heatReq == 200
                && step.typeProduced == ModFluids.STEAM.getSource()
                && trait.getEfficiency(FT_Heatable.HeatingType.HEATEXCHANGER) == .25, "Actual source water trait changed");
        be.heat = FluidType.getTemperatureCelsius(step.typeProduced) + 500; // Explicit heat baseline.
        double before = be.heat;
        h.assertTrue(port(be).fill(new FluidStack(Fluids.WATER, 200), EXECUTE) == 200, "Vanilla water rejected");
        tick(be);
        h.assertTrue(be.getLastOperations() == 160 && be.inputTank.getFill() == 40
                && be.outputTank.getFill() == 16000 && be.getOutputFluid() == ModFluids.STEAM.getSource(),
                "First water step did not produce160 complete100mB steam batches");
        close(h, be.heat, before - 16, "Source quarter-efficiency throughput changed its actual2000TU/degree debit");
        h.assertTrue(port(be).drain(99, EXECUTE).getAmount() == 99, "Cannot recover earned steam");
        CombinationThermalTestDriver.after(h, 3, () -> {
            h.assertTrue(be.inputTank.getFill() == 40 && be.outputTank.getFill() == 15901,
                    "99mB output room allowed an incomplete water conversion");
            h.assertTrue(port(be).drain(1, EXECUTE).getAmount() == 1, "Cannot free last required millibucket");
            CombinationThermalTestDriver.after(h, 3, () -> {
                h.assertTrue(be.inputTank.getFill() == 39 && be.outputTank.getFill() == 16000,
                        "Exactly100mB output room did not resume exactly one whole source operation");
                MainRegistry.LOGGER.info("HBM_RBMK_HEATER_WATER_PASS actualVanillaWaterTrait=true firstStepOnly=true efficiencyQuarter=true source200TUPerMb=true whole100SteamBatch=true earnedOutputBackpressure99Then100=true noFluidInjection=true explicitHeatProbeNotEarned=true"); h.succeed();
            });
        });
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_heater", timeoutTicks = 70)
    public static void recoveryPreservesAndDrainsBothFluidsAndOnlyEmptyTanksMayRetarget(GameTestHelper h) {
        var be = place(h); be.heat = 1200; port(be).fill(coolant(100), EXECUTE); tick(be); port(be).fill(coolant(50), EXECUTE);
        var card = identifier(Fluids.WATER); be.inventory.setItem(0, card);
        h.assertTrue(!be.setSelectedFluid(Fluids.WATER) && be.inputTank.getFill() == 50 && be.outputTank.getFill() == 100,
                "Fluid retarget silently destroyed retained cold/hot coolant");
        h.assertTrue(port(be).drain(coolant(50), EXECUTE).isEmpty(), "Ordinary output path extracted input coolant");
        h.assertTrue(be.setRecoveryPaused(true) && be.isRecoveryPaused(), "Cannot enter controlled drain recovery");
        h.assertTrue(port(be).fill(coolant(50), EXECUTE) == 0 && be.transferFluid(ModFluids.COOLANT.getSource(), 0, 50) == 50,
                "Recovery mode continued accepting new feed");
        CombinationThermalTestDriver.after(h, 3, () -> {
            h.assertTrue(be.inputTank.getFill() == 50 && be.outputTank.getFill() == 100 && be.getLastOperations() == 0,
                    "Recovery mode consumed feed or performed unpaid conversion");
            h.assertTrue(port(be).drain(coolant(50), EXECUTE).getAmount() == 50
                    && !be.setSelectedFluid(Fluids.WATER), "Retarget ignored retained product");
            h.assertTrue(port(be).drain(hot(100), EXECUTE).getAmount() == 100 && be.setSelectedFluid(Fluids.WATER),
                    "Recovery failed exact two-fluid extraction or safe empty retarget");
            h.assertTrue(be.inventory.getItem(0) == card && card.getCount() == 1 && be.setRecoveryPaused(false),
                    "Reusable identifier consumed or controlled resume failed");
            MainRegistry.LOGGER.info("HBM_RBMK_HEATER_RECOVERY_PASS retainedCold50Hot100=true bothTanksBlockRetarget=true pausedFillAndProcessReject=true exactTwoFluidRecovery=true emptyRetargetWater=true identifierReusable=true"); h.succeed();
        });
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_heater")
    public static void fluidContractsRejectWrongTagsAndPressureAndSimulateWithoutMutating(GameTestHelper h) {
        var be = place(h); var fluids = port(be);
        h.assertTrue(fluids.fill(coolant(100), SIMULATE) == 100 && be.inputTank.isEmpty(), "Simulation filled actual storage");
        var tagged = coolant(100); var metadata = new CompoundTag(); metadata.putBoolean("probe", true); tagged.setTag(metadata);
        h.assertTrue(fluids.fill(tagged, EXECUTE) == 0 && fluids.fill(hot(100), EXECUTE) == 0
                && fluids.fill(new FluidStack(Fluids.WATER, 100), EXECUTE) == 0, "Unselected/tagged input silently changed configuration");
        h.assertTrue(be.transferFluid(ModFluids.COOLANT.getSource(), 1, 100) == 100
                && be.getDemand(ModFluids.COOLANT.getSource(), 1) == 0, "Native pressure was laundered to zero");
        h.assertTrue(be.canConnect(ModFluids.COOLANT.getSource(), Direction.DOWN)
                && !be.canConnect(ModFluids.COOLANT.getSource(), Direction.UP)
                && be.canConnect(ModFluids.COOLANT_HOT.getSource(), Direction.UP), "Default native ports misoriented");
        h.assertTrue(fluids.fill(coolant(100), EXECUTE) == 100 && be.transferFluid(ModFluids.COOLANT.getSource(), 0, 50) == 0,
                "Actual Forge and native inputs disagree");
        be.heat = 1200; tick(be);
        h.assertTrue(fluids.drain(hot(150), SIMULATE).getAmount() == 150 && be.outputTank.getFill() == 150,
                "Simulated drain mutated paid product");
        h.assertTrue(fluids.drain(hot(150), EXECUTE).getAmount() == 150 && be.outputTank.isEmpty(), "Actual paid product recovery failed");
        MainRegistry.LOGGER.info("HBM_RBMK_HEATER_FLUID_PASS actualForgeNativeSharedMass=true noTaggedOrWrongFluid=true pressureZeroOnly=true simulationReadOnly=true inputOutputSeparation=true"); h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_heater")
    public static void staleCapabilitiesNeverReviveAndUnownedRestoredEntitiesCannotAccessStorage(GameTestHelper h) {
        var be = place(h); var oldOptional = be.getCapability(ForgeCapabilities.FLUID_HANDLER); var old = port(be);
        h.assertTrue(old.fill(coolant(100), EXECUTE) == 100, "Initial finite feed rejected");
        var upper = h.getBlockEntity(CENTER.above(3));
        var upperView = upper.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(AssertionError::new);
        h.assertTrue(upperView.fill(coolant(50), EXECUTE) == 50 && be.inputTank.getFill() == 150, "Upper port has separate storage");
        var adapter = new ForgeFluidHandlerAdapter(h.getLevel(), upper.getBlockPos(), Direction.UP, ModFluids.COOLANT_HOT.getSource());
        h.assertTrue(adapter.fluidStorageIdentity() == be.fluidStorageIdentity(), "Upper Forge view lost shared finite source identity");
        be.invalidateCaps();
        h.assertTrue(!oldOptional.isPresent() && old.fill(coolant(50), EXECUTE) == 0
                && be.transferFluid(ModFluids.COOLANT.getSource(), 0, 50) == 50, "Invalidated Forge/native endpoint stayed live");
        be.reviveCaps(); var revived = port(be);
        h.assertTrue(revived.fill(coolant(50), EXECUTE) == 50 && old.fill(coolant(50), EXECUTE) == 0, "Revive reanimated old cap generation");
        var save = be.saveWithoutMetadata(); be.load(save);
        h.assertTrue(revived.fill(coolant(50), EXECUTE) == 0 && port(be).fill(coolant(50), EXECUTE) == 50,
                "Load did not fence old cap generation");
        var clone = new RBMKHeaterBlockEntity(be.getBlockPos(), be.getBlockState()); clone.setLevel(h.getLevel()); clone.load(save);
        h.assertTrue(!clone.isLoaded() && !clone.getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent()
                && !clone.setRecoveryPaused(true), "Unowned restored BE became a second active storage endpoint");
        var replacedView = port(be); var replacement = place(h);
        h.assertTrue(replacedView.fill(coolant(50), EXECUTE) == 0 && old.fill(coolant(50), EXECUTE) == 0
                && !upper.getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent() && replacement.inputTank.isEmpty(),
                "Physical replacement retained old storage handles or copied contents");
        MainRegistry.LOGGER.info("HBM_RBMK_HEATER_LIFECYCLE_PASS actualUpperSharedOwner=true invalidation=true sameInstanceRevive=true stateLoad=true replacement=true staleViewsDead=true unownedCloneRejected=true"); h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_heater")
    public static void oldTenKEmptyStateMigratesAndMalformedSchemasRoundTripWithoutOperating(GameTestHelper h) {
        var be = place(h); be.heat = 1200; port(be).fill(coolant(100), EXECUTE); tick(be); port(be).fill(coolant(250), EXECUTE);
        be.inventory.setItem(0, identifier(ModFluids.COOLANT.getSource())); var paid = be.saveWithoutMetadata();
        be.load(paid); tick(be);
        h.assertTrue(!be.isStateQuarantined() && be.inputTank.getFill() == 250 && be.outputTank.getFill() == 100
                && be.saveWithoutMetadata().getLong("heaterEpoch") == paid.getLong("heaterEpoch"), "Load replayed already-paid epoch or lost fluid");
        var legacy = paid.copy(); legacy.remove("rbmkHeaterVersion"); legacy.remove("heaterEpoch"); legacy.remove("heaterIdentifier");
        for (String prefix : java.util.List.of("input", "output")) {
            legacy.putInt(prefix + "_amount", 0); legacy.putInt(prefix + "_max", 10000); legacy.putString(prefix + "_type", "minecraft:empty");
        }
        be.load(legacy);
        h.assertTrue(!be.isStateQuarantined() && be.inputTank.getMaxFill() == 16000 && be.outputTank.getMaxFill() == 16000
                && be.getSelectedFluid() == ModFluids.COOLANT.getSource() && be.getOutputFluid() == ModFluids.COOLANT_HOT.getSource(),
                "Legacy empty untyped10k stub did not migrate to source16k tanks");
        for (int fault = 0; fault < 14; fault++) {
            var malformed = paid.copy();
            switch (fault) {
                case 0 -> malformed.putInt("rbmkHeaterVersion", 2);
                case 1 -> malformed.putString("rbmkHeaterVersion", "1");
                case 2 -> malformed.putInt("input_max", 20000);
                case 3 -> malformed.putInt("input_amount", 16001);
                case 4 -> malformed.putString("input_type", "minecraft:water");
                case 5 -> malformed.putString("output_type", "minecraft:water");
                case 6 -> malformed.putShort("input_p", (short) 1);
                case 7 -> malformed.putString("output_amount", "100");
                case 8 -> malformed.putDouble("heat", Double.NaN);
                case 9 -> malformed.putInt("heaterEpoch", 5);
                case 10 -> malformed.putString("heaterRecovery", "true");
                case 11 -> malformed.putString("heaterIdentifier", "not-an-item");
                case 12 -> malformed.putInt("heaterLastOperations", -1);
                case 13 -> malformed.putInt("heaterLastOperations", 16001);
                default -> throw new AssertionError();
            }
            be.load(malformed); tick(be);
            h.assertTrue(be.isStateQuarantined() && !be.getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent()
                    && !be.setRecoveryPaused(false) && be.getDemand(ModFluids.COOLANT.getSource(), 0) == 0,
                    "Malformed state continued operation for fault=" + fault);
            h.assertTrue(be.saveWithoutMetadata().equals(malformed), "Quarantine rewrote/destroyed raw state for fault=" + fault);
        }
        be.load(paid);
        h.assertTrue(!be.isStateQuarantined() && be.inputTank.getFill() == 250 && be.outputTank.getFill() == 100,
                "Restoring genuine paid checkpoint lost its content");
        // Explicit residual-heat probe, not fuel-generated heat. Quarantining an
        // already-cached exchanger must remove its thermal registration too.
        var adjacent = CENTER.east(); var blank = (RBMKColumnBlock) ModBlocks.RBMK_BLANK.get();
        h.setBlock(adjacent, Blocks.AIR); h.setBlock(adjacent, blank);
        blank.setPlacedBy(h.getLevel(), h.absolutePos(adjacent), blank.defaultBlockState(), null, new ItemStack(blank));
        var neighbor = (RBMKColumnBlockEntity) h.getBlockEntity(adjacent); neighbor.heat = 800;
        var world = NeutronNodeWorld.getOrAddWorld(h.getLevel());
        world.addThermalColumn(be); world.addThermalColumn(neighbor);
        var malformed = paid.copy(); malformed.putInt("rbmkHeaterVersion", 2);
        be.load(malformed);
        CombinationThermalTestDriver.after(h, 4, () -> {
            close(h, be.heat, 20, "Quarantined exchanger retained its cached thermal registration");
            h.assertTrue(be.isStateQuarantined() && be.saveWithoutMetadata().equals(malformed)
                    && neighbor.heat > 700, "Thermal quarantine changed raw retained state or invalidated its hot-neighbor probe");
            be.load(paid);
            h.assertTrue(!be.isStateQuarantined() && be.inputTank.getFill() == 250 && be.outputTank.getFill() == 100,
                    "Post-quarantine repair lost the genuine retained checkpoint");
            MainRegistry.LOGGER.info("HBM_RBMK_HEATER_SAVE_PASS actualPaidFluidAndEpoch=true oldEmpty10kTo16kMigration=true fourteenRawMalformedRoundTrips=true noQuarantinedIO=true sameEpochNoReplay=true cachedThermalQuarantineNaturalFourEpochs=true explicitNeighborHeatProbeNotEarned=true"); h.succeed();
        });
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_heater", timeoutTicks = 100)
    public static void nativeBottomAndTopDuctsConserveFiniteBarrelFeedWithoutUpperProxyDoubleCredit(GameTestHelper h) {
        var be = place(h); be.heat = 1200; // Explicit component heat probe, not fuel-generated heat.
        var coldDuct = CENTER.below(); var hotDuct = CENTER.above(4); var sourcePos = coldDuct.west(); var sinkPos = hotDuct.east();
        h.setBlock(sourcePos, Blocks.AIR); h.setBlock(sinkPos, Blocks.AIR);
        h.setBlock(sourcePos, ModBlocks.BARREL_STEEL.get()); h.setBlock(sinkPos, ModBlocks.BARREL_STEEL.get());
        var source = (BarrelSteelBlockEntity) h.getBlockEntity(sourcePos); var sink = (BarrelSteelBlockEntity) h.getBlockEntity(sinkPos);
        h.assertTrue(source.getFluidTank().isEmpty() && sink.getFluidTank().isEmpty() && be.inputTank.isEmpty() && be.outputTank.isEmpty(), "Finite route did not start empty");
        h.assertTrue(source.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(coolant(600), EXECUTE) == 600,
                "Finite source barrel rejected600mB");
        while (source.getMode() != 0) source.handleModeButton();
        sink.getFluidTank().setTankType(ModFluids.COOLANT_HOT.getSource()); while (sink.getMode() != 2) sink.handleModeButton();
        h.setBlock(coldDuct, ModBlocks.FLUID_DUCT.get()); h.setBlock(hotDuct, ModBlocks.FLUID_DUCT.get());
        ((FluidDuctBlockEntity) h.getBlockEntity(coldDuct)).setFluidType(ModFluids.COOLANT.getSource());
        ((FluidDuctBlockEntity) h.getBlockEntity(hotDuct)).setFluidType(ModFluids.COOLANT_HOT.getSource());
        for (var local : java.util.List.of(coldDuct, hotDuct)) {
            var at = h.absolutePos(local); h.getLevel().setBlockAndUpdate(at,
                    ((com.hbm_m.block.machines.FluidDuctBlock) ModBlocks.FLUID_DUCT.get()).getConnectionState(h.getLevel(), at));
        }
        boolean[] observed = {false, false}; long[] epoch = {Long.MIN_VALUE}; int[] operations = {0};
        CombinationThermalTestDriver.observe(h, () -> {
            var input = UniNodespace.getNode(h.getLevel(), h.absolutePos(coldDuct), FluidNetProvider.forFluid(ModFluids.COOLANT.getSource()));
            var output = UniNodespace.getNode(h.getLevel(), h.absolutePos(hotDuct), FluidNetProvider.forFluid(ModFluids.COOLANT_HOT.getSource()));
            observed[0] |= input != null && input.net != null && input.net.isSubscribed(be);
            observed[1] |= output != null && output.net != null && output.net.isProvider(be);
            long now = be.saveWithoutMetadata().getLong("heaterEpoch");
            if (now != epoch[0]) { epoch[0] = now; operations[0] += be.getLastOperations(); }
        });
        CombinationThermalTestDriver.after(h, 65, () -> {
            var adapter = new ForgeFluidHandlerAdapter(h.getLevel(), be.getBlockPos().above(3), Direction.UP, ModFluids.COOLANT_HOT.getSource());
            h.assertTrue(adapter.fluidStorageIdentity() == be.fluidStorageIdentity() && observed[0] && observed[1], "Physical native/upper-proxy endpoints do not share finite owner");
            h.assertTrue(source.getFluidTank().isEmpty() && be.inputTank.isEmpty() && be.outputTank.isEmpty()
                    && sink.getFluidTank().getFill() == 600 && operations[0] == 600,
                    "Two-duct route changed finite600mB: source=" + source.getFluidTank().getFill() + " in=" + be.inputTank.getFill()
                            + " out=" + be.outputTank.getFill() + " sink=" + sink.getFluidTank().getFill() + " operations=" + operations[0]);
            MainRegistry.LOGGER.info("HBM_RBMK_HEATER_NATIVE_PASS actualTwoDucts=true zeroStartingStores=true finite600ColdBarrel=true real600HotBarrel=true sharedUpperProxyOwner=true distinctWorldEpochInvoices600=true explicitHeatBaselineNotEarned=true"); h.succeed();
        });
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_heater")
    public static void originalMenuUsesLiveIdentifierExactShortWordsAndAuthorizedRecoveryOnly(GameTestHelper h) {
        var be = place(h); be.heat = 1200; port(be).fill(coolant(500), EXECUTE); tick(be); port(be).fill(coolant(1234), EXECUTE);
        var card = identifier(ModFluids.COOLANT.getSource()); be.inventory.setItem(0, card);
        be.heat = 123456.78901234567; // Deliberate double-transport probe, not earned heat.
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, be.getBlockPos().above(5));
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            var server = new RBMKHeaterMenu(1, player.getInventory(), be); buffer.writeBlockPos(be.getBlockPos());
            var client = new RBMKHeaterMenu(1, player.getInventory(), buffer);
            server.addSlotListener(new ContainerListener() {
                @Override public void slotChanged(AbstractContainerMenu menu, int slot, ItemStack stack) { }
                @Override public void dataChanged(AbstractContainerMenu menu, int index, int value) { client.setData(index, (short) value); }
            }); server.broadcastChanges();
            h.assertTrue(server.slots.size() == 37 && server.getSlot(0).x == 41 && server.getSlot(0).y == 45
                    && server.getSlot(1).y == 104 && server.getSlot(36).y == 162 && server.getSlot(0).getItem() == card,
                    "Menu lost source37-slot geometry or uses a copied identifier");
            h.assertTrue(client.getInputAmount() == 1234 && client.getOutputAmount() == 500 && client.getLastOperations() == 500
                    && client.getInputFluid() == ModFluids.COOLANT.getSource() && client.getOutputFluid() == ModFluids.COOLANT_HOT.getSource()
                    && Double.doubleToLongBits(client.getHeat()) == Double.doubleToLongBits(be.heat), "Signed-short menu transport lost tank, ID, operation or exact double words");
            for (var slot : server.slots) h.assertTrue(slot.x >= 1 && slot.y >= 1 && slot.x + 17 <= 176 && slot.y + 17 <= 186, "Slot extends outside original176x186 source panel");
            server.setData(0, 0); h.assertTrue(be.inputTank.getFill() == 1234, "Client data modified server fluid storage");
            h.assertTrue(server.clickMenuButton(player, RBMKHeaterMenu.RECOVERY_BUTTON) && be.isRecoveryPaused(), "Authorized recovery button rejected");
            h.assertTrue(!server.clickMenuButton(player, 1) && !server.clickMenuButton(player, Integer.MAX_VALUE), "Unknown settings button accepted");
            h.assertTrue(server.quickMoveStack(player, 0).getCount() == 1 && be.inventory.isEmpty(), "Actual identifier recovery failed");
            player.getInventory().setItem(9, identifier(Fluids.WATER));
            h.assertTrue(!server.quickMoveStack(player, 1).isEmpty() && be.inventory.getItem(0).getItem() == ModItems.FLUID_IDENTIFIER.get(), "Actual identifier insertion failed");
            h.assertTrue(server.quickMoveStack(player, -1).isEmpty() && server.quickMoveStack(player, 37).isEmpty(), "Invalid quickmove index accepted");
            player.setPos(be.getBlockPos().getX() + 100, be.getBlockPos().getY(), be.getBlockPos().getZ());
            h.assertTrue(!server.stillValid(player) && !server.clickMenuButton(player, 0), "Remote player changed recovery");
            player.setPos(be.getBlockPos().getX() + .5, be.getBlockPos().getY() + .5, be.getBlockPos().getZ() + .5); place(h);
            h.assertTrue(!server.stillValid(player) && !server.clickMenuButton(player, 0), "Stale menu controlled a replacement heater");
        } finally { buffer.release(); player.discard(); }
        MainRegistry.LOGGER.info("HBM_RBMK_HEATER_MENU_PASS original37Slots186Panel=true liveReusableIdentifier=true exactSignedShortTelemetry14Words=true serverDataReadOnly=true actualRecoveryButton=true distanceAndReplacementDenied=true"); h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_heater")
    public static void massNormalizedSourceConstructionActuallyCraftsOnSteelAnvilAndNotIron(GameTestHelper h) {
        var recipeId = ResourceLocation.fromNamespaceAndPath("hbm_m", "rbmk/rbmk_heater");
        var recipe = (AnvilRecipe) h.getLevel().getRecipeManager().byKey(recipeId).orElseThrow();
        h.assertTrue(recipe.getInventoryRequirements().stream().allMatch(row -> !row.displayStacks().isEmpty()), "Heater construction has an empty material tag");
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(CENTER));
        try {
            player.getInventory().setItem(0, new ItemStack(ModBlocks.RBMK_BLANK.get()));
            player.getInventory().setItem(1, new ItemStack(ModItems.PIPE_COPPER.get(), 12));
            player.getInventory().setItem(2, new ItemStack(ModItems.SHELL_STEEL.get(), 8));
            player.getInventory().setItem(3, new ItemStack(ModItems.getIngot(ModIngots.POLYMER).get(), 2));
            var at = new BlockPos(1, 1, 1); h.setBlock(at, Blocks.AIR); h.setBlock(at, ModBlocks.ANVIL_IRON.get());
            var iron = (AnvilBlockEntity) h.getBlockEntity(at); iron.setSelectedRecipeId(recipeId);
            h.assertTrue(!iron.craft(player, false) && player.getInventory().getItem(1).getCount() == 12, "Iron tier crafted heater or consumed an invalid invoice");
            h.setBlock(at, Blocks.AIR); h.setBlock(at, ModBlocks.ANVIL_STEEL.get());
            var steel = (AnvilBlockEntity) h.getBlockEntity(at); steel.setSelectedRecipeId(recipeId);
            h.assertTrue(steel.craft(player, false), "Actual steel anvil rejected complete source-mass bill");
            int made = 0; for (var stack : player.getInventory().items) {
                if (stack.is(ModBlocks.RBMK_HEATER.get().asItem())) made += stack.getCount();
                h.assertTrue(!stack.is(ModItems.PIPE_COPPER.get()) && !stack.is(ModItems.SHELL_STEEL.get())
                        && !stack.is(ModItems.getIngot(ModIngots.POLYMER).get()) && !stack.is(ModBlocks.RBMK_BLANK.get().asItem()), "Actual source construction left an unpaid input");
            }
            h.assertTrue(made == 1, "Actual source construction did not yield exactly one heater");
        } finally { player.discard(); }
        var tab = new java.util.ArrayList<ItemStack>(); com.hbm_m.main.CreativeModeTabEventHandler.populateFuelTab((stack, visibility) -> tab.add(stack));
        h.assertTrue(tab.stream().filter(stack -> stack.is(ModBlocks.RBMK_HEATER.get().asItem())).count() == 1, "Working heater missing or duplicated in component tab");
        MainRegistry.LOGGER.info("HBM_RBMK_HEATER_CONSTRUCTION_PASS actualSteelAnvil=true ironRejectedAtomic=true sourceMassCopper12SteelShell8Plastic2Blank1=true oneActualHeater=true countedRecipeNoNineSlotOverflow=true creativeExactlyOnce=true"); h.succeed();
    }
}
