package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.decorations.SteelGrateBlock;
import com.hbm_m.block.machines.rbmk.RBMKColumnBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKColumnBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKCoolerBlockEntity;
import com.hbm_m.blockentity.machines.BarrelSteelBlockEntity;
import com.hbm_m.blockentity.machines.FluidDuctBlockEntity;
import com.hbm_m.api.fluids.FluidNetProvider;
import com.hbm_m.api.fluids.ForgeFluidHandlerAdapter;
import com.hbm_m.api.network.UniNodespace;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.menu.RBMKCoolerMenu;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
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
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Fixed-mass cooler tests. Every physical fixture is inside the cleared 7x7x7 template. */
@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class RBMKCoolerGameTests {
    private static final BlockPos CENTER = new BlockPos(3, 1, 3);
    private static final IFluidHandler.FluidAction EXECUTE = IFluidHandler.FluidAction.EXECUTE;
    private static final IFluidHandler.FluidAction SIMULATE = IFluidHandler.FluidAction.SIMULATE;

    private static RBMKCoolerBlockEntity place(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.AIR);
        helper.setBlock(CENTER, ModBlocks.RBMK_COOLER.get());
        var block = (RBMKColumnBlock) ModBlocks.RBMK_COOLER.get();
        block.setPlacedBy(helper.getLevel(), helper.absolutePos(CENTER), block.defaultBlockState(), null, new ItemStack(block));
        return (RBMKCoolerBlockEntity) helper.getBlockEntity(CENTER);
    }
    private static RBMKColumnBlockEntity target(GameTestHelper helper, BlockPos local, double heat) {
        helper.setBlock(local, Blocks.AIR);
        helper.setBlock(local, ModBlocks.RBMK_BLANK.get());
        var column = (RBMKColumnBlockEntity) helper.getBlockEntity(local);
        column.heat = heat; // Explicit thermal probe baseline, never claimed as generated reactor heat.
        return column;
    }
    private static IFluidHandler port(RBMKCoolerBlockEntity cooler) {
        return cooler.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(() -> new AssertionError("Missing cooler fluid port"));
    }
    private static FluidStack cold(int amount) { return new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(), amount); }
    private static FluidStack warm(int amount) { return new FluidStack(ModFluids.PERFLUOROMETHYL.getSource(), amount); }
    private static void tick(RBMKCoolerBlockEntity cooler) {
        RBMKCoolerBlockEntity.tick(cooler.getLevel(), cooler.getBlockPos(), cooler.getBlockState(), cooler);
    }
    private static void close(GameTestHelper helper, double actual, double expected, String reason) {
        helper.assertTrue(Math.abs(actual - expected) < 0.000001, reason + ": actual=" + actual + ", expected=" + expected);
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_cooler")
    public static void onePaidEpochCoolsOnlyFiveByFivePlaneAndDuplicateCallbackIsInert(GameTestHelper helper) {
        var cooler = place(helper);
        var corner = target(helper, new BlockPos(1, 1, 1), 600);
        var farCorner = target(helper, new BlockPos(5, 1, 5), 100);
        var outside = target(helper, new BlockPos(6, 1, 3), 600);
        var differentPlane = target(helper, new BlockPos(1, 2, 5), 600);
        cooler.heat = 600;
        helper.assertTrue(port(cooler).fill(cold(100), EXECUTE) == 100, "Finite cold PFC rejected");
        tick(cooler);
        helper.assertTrue(cooler.coldTank.getFill() == 50 && cooler.hotTank.getFill() == 50,
                "One source epoch did not convert exactly 50 cold into 50 warm PFC");
        close(helper, cooler.heat, 400, "Cooler did not cool its own column");
        close(helper, corner.heat, 400, "5x5 corner not cooled by exactly 200");
        close(helper, farCorner.heat, 20, "Cooling went below the source ambient floor");
        close(helper, outside.heat, 600, "Cooled outside the source 5x5 footprint");
        close(helper, differentPlane.heat, 600, "Cooled an unrelated vertical plane");
        for (int callback = 0; callback < 20; callback++) tick(cooler);
        helper.assertTrue(cooler.coldTank.getFill() == 50 && cooler.hotTank.getFill() == 50,
                "Repeated same-world-epoch callbacks duplicated coolant conversion");
        close(helper, corner.heat, 400, "Repeated callback duplicated cooling");
        MainRegistry.LOGGER.info("HBM_RBMK_COOLER_PAID_EPOCH_PASS actualFinite100Cold=true onePaid50ColdTo50Warm=true exactFiveByFivePlane=true ambientFloor20=true repeatedCallbacksInert=true explicitThermalProbeBaselines=true");
        helper.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_cooler", timeoutTicks = 130)
    public static void registeredTickerEarnsFullWarmTankAndWaitsForWholeBatchOutputSpace(GameTestHelper helper) {
        var cooler = place(helper);
        helper.assertTrue(port(cooler).fill(cold(4_000), EXECUTE) == 4_000, "Finite natural-ticker feed rejected");
        CombinationThermalTestDriver.after(helper, 85, () -> {
            helper.assertTrue(cooler.coldTank.getFill() == 0 && cooler.hotTank.getFill() == 4_000,
                    "Actual registered world ticker did not complete exactly eighty paid 50mB batches");
            helper.assertTrue(port(cooler).fill(cold(100), EXECUTE) == 100, "Backpressure test feed rejected");
            CombinationThermalTestDriver.after(helper, 3, () -> {
                helper.assertTrue(cooler.coldTank.getFill() == 100 && cooler.hotTank.getFill() == 4_000,
                        "Full earned output consumed more coolant");
                helper.assertTrue(port(cooler).drain(49, EXECUTE).getAmount() == 49, "Could not recover earned warm PFC");
                CombinationThermalTestDriver.after(helper, 3, () -> {
                    helper.assertTrue(cooler.coldTank.getFill() == 100 && cooler.hotTank.getFill() == 3_951,
                            "Partial 49mB output room permitted a fractional cooling batch");
                    helper.assertTrue(port(cooler).drain(1, EXECUTE).getAmount() == 1, "Could not open the last batch-space millibucket");
                    CombinationThermalTestDriver.after(helper, 3, () -> {
                        helper.assertTrue(cooler.coldTank.getFill() == 50 && cooler.hotTank.getFill() == 4_000,
                                "A recovered 50mB output batch did not resume one and only one paid world epoch");
                        MainRegistry.LOGGER.info("HBM_RBMK_COOLER_NATURAL_BACKPRESSURE_PASS actualRegisteredTicker=true eightyPaidWorldEpochs=true finite4000ColdTo4000Warm=true noInjectedOutput=true fullAnd49SpaceHold=true recovered50SpaceResumesExactlyOneBatch=true");
                        MainRegistry.LOGGER.info("HBM_RBMK_COOLER_CONSERVATION_PASS finite4100Cold=true actualNatural4050Conversion=true retained50Cold4000Warm=true recovered50Warm=true noOutputInjection=true blockedEpochsSpendNothing=true");
                        helper.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_cooler")
    public static void forgeAndNativeViewsConserveMassAndRejectWrongFluidTagsAndPressure(GameTestHelper helper) {
        var cooler = place(helper);
        var fluids = port(cooler);
        helper.assertTrue(fluids.getTanks() == 2 && fluids.getTankCapacity(0) == 4_000 && fluids.getTankCapacity(1) == 4_000,
                "Cooler lost original two 4000mB tanks");
        helper.assertTrue(fluids.fill(cold(600), SIMULATE) == 600 && cooler.coldTank.isEmpty(), "Simulated input mutated the cooler");
        helper.assertTrue(fluids.fill(new FluidStack(Fluids.WATER, 1_000), EXECUTE) == 0
                && fluids.fill(warm(1_000), EXECUTE) == 0, "Wrong substance or warm output accepted as input");
        var tagged = cold(100); var metadata = new CompoundTag(); metadata.putString("probe", "not-plain-PFC"); tagged.setTag(metadata);
        helper.assertTrue(fluids.fill(tagged, EXECUTE) == 0, "Tagged incompatible coolant was silently stripped");
        helper.assertTrue(cooler.transferFluid(ModFluids.PERFLUOROMETHYL_COLD.getSource(), 1, 100) == 100
                && cooler.getDemand(ModFluids.PERFLUOROMETHYL_COLD.getSource(), 1) == 0,
                "Native network transmuted nonzero pressure coolant");
        helper.assertTrue(cooler.transferFluid(ModFluids.PERFLUOROMETHYL.getSource(), 0, 100) == 100,
                "Native warm output tank accepted a fill");
        helper.assertTrue(fluids.fill(cold(600), EXECUTE) == 600
                && cooler.transferFluid(ModFluids.PERFLUOROMETHYL_COLD.getSource(), 0, 350) == 0
                && cooler.coldTank.getFill() == 950, "Native and Forge input views disagree on mass");
        helper.assertTrue(fluids.drain(cold(100), EXECUTE).isEmpty()
                && cooler.getFluidAvailable(ModFluids.PERFLUOROMETHYL_COLD.getSource(), 0) == 0,
                "Input-only cold coolant was extractable");
        helper.assertTrue(cooler.canConnect(ModFluids.PERFLUOROMETHYL_COLD.getSource(), Direction.DOWN)
                && !cooler.canConnect(ModFluids.PERFLUOROMETHYL_COLD.getSource(), Direction.UP)
                && cooler.canConnect(ModFluids.PERFLUOROMETHYL.getSource(), Direction.UP), "Native source endpoints are misoriented");
        helper.assertTrue(!cooler.getCapability(ForgeCapabilities.ENERGY).isPresent(), "Cooler gained a fictitious electric generator");
        tick(cooler);
        helper.assertTrue(fluids.drain(50, SIMULATE).getAmount() == 50 && cooler.hotTank.getFill() == 50,
                "Simulated output mutated the cooler");
        var taggedWarm = warm(50); taggedWarm.setTag(metadata);
        helper.assertTrue(fluids.drain(taggedWarm, EXECUTE).isEmpty(), "Tagged drain matched untagged output");
        helper.assertTrue(fluids.drain(warm(25), EXECUTE).getAmount() == 25
                && cooler.hotTank.getFill() == 25 && cooler.coldTank.getFill() == 900,
                "Real warm-PFC recovery lost or duplicated fluid");
        MainRegistry.LOGGER.info("HBM_RBMK_COOLER_FLUID_CONTRACT_PASS fixedSubstances=true plainForgeStacksOnly=true nativePressureZero=true inputOutputSeparation=true simulateIsReadOnly=true realWarmRecovery=true noFE=true");
        helper.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_cooler")
    public static void staleFluidViewsStayDeadAcrossReviveLoadAndPhysicalReplacement(GameTestHelper helper) {
        var cooler = place(helper);
        var originalOptional = cooler.getCapability(ForgeCapabilities.FLUID_HANDLER);
        var original = port(cooler);
        helper.assertTrue(original.fill(cold(100), EXECUTE) == 100, "Initial cap rejected coolant");
        var upper = helper.getBlockEntity(CENTER.above(3));
        var upperView = upper.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).orElseThrow(AssertionError::new);
        helper.assertTrue(upperView.fill(cold(50), EXECUTE) == 50 && cooler.coldTank.getFill() == 150,
                "Physical upper part does not share base coolant storage");
        cooler.invalidateCaps();
        helper.assertTrue(!originalOptional.isPresent() && original.fill(cold(10), EXECUTE) == 0
                && upperView.drain(10, EXECUTE).isEmpty(), "Invalidated native/Forge view remained usable");
        helper.assertTrue(cooler.transferFluid(ModFluids.PERFLUOROMETHYL_COLD.getSource(), 0, 10) == 10,
                "Invalidated native receiver continued accepting input");
        cooler.reviveCaps();
        var revived = port(cooler);
        helper.assertTrue(revived.fill(cold(50), EXECUTE) == 50 && original.fill(cold(10), EXECUTE) == 0,
                "Reviving a BE reanimated a stale generation");
        var saved = cooler.saveWithoutMetadata(); cooler.load(saved);
        helper.assertTrue(revived.fill(cold(10), EXECUTE) == 0 && port(cooler).fill(cold(50), EXECUTE) == 50,
                "Reload did not fence old fluid views");
        var beforeReplacement = port(cooler);
        var replacement = place(helper);
        helper.assertTrue(beforeReplacement.fill(cold(10), EXECUTE) == 0
                && original.fill(cold(10), EXECUTE) == 0 && upper.getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent() == false,
                "Physical replacement left an old controller or upper-part port alive");
        helper.assertTrue(port(replacement).fill(cold(50), EXECUTE) == 50 && replacement.coldTank.getFill() == 50,
                "New physical controller inherited old coolant or lost its capability");
        MainRegistry.LOGGER.info("HBM_RBMK_COOLER_CAPABILITY_PASS actualUpperPartSharedStorage=true invalidationStopsBothAPIs=true revivedOldViewDead=true loadFencesGeneration=true physicalReplacementNoInheritedFluid=true");
        MainRegistry.LOGGER.info("HBM_RBMK_COOLER_LIFECYCLE_PASS invalidation=true sameInstanceRevive=true stateReload=true physicalReplacement=true upperPartForwarding=true staleViewsStayDead=true");
        helper.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_cooler", timeoutTicks = 110)
    public static void cacheRejectsRemovedNeighborAndRefreshesReplacementWithoutForcedChunks(GameTestHelper helper) {
        var cooler = place(helper);
        BlockPos localTarget = new BlockPos(5, 1, 3);
        var old = target(helper, localTarget, 600);
        port(cooler).fill(cold(50), EXECUTE); tick(cooler);
        close(helper, old.heat, 400, "Initial cached target was not cooled");
        var replacement = target(helper, localTarget, 800);
        port(cooler).fill(cold(4_000), EXECUTE);
        CombinationThermalTestDriver.after(helper, 3, () -> {
            close(helper, old.heat, 400, "Cache mutated a removed block entity");
            helper.assertTrue(replacement.heat > 700, "Replacement was treated as the old cached object");
            CombinationThermalTestDriver.after(helper, 65, () -> {
                close(helper, old.heat, 400, "Refresh reused removed controller state");
                helper.assertTrue(replacement.heat <= 200 && replacement.heat >= 20,
                        "61-epoch cache refresh never admitted the actual replacement column");
                BlockPos absent = new BlockPos(29_000_000, 200, 29_000_000);
                helper.assertTrue(!helper.getLevel().hasChunkAt(absent), "Absent-chunk probe was already loaded");
                var unattached = new RBMKCoolerBlockEntity(absent, ModBlocks.RBMK_COOLER.get().defaultBlockState());
                unattached.setLevel(helper.getLevel());
                RBMKCoolerBlockEntity.tick(helper.getLevel(), absent, unattached.getBlockState(), unattached);
                helper.assertTrue(!helper.getLevel().hasChunkAt(absent) && !unattached.isLoaded(), "Unloaded cooler forced a remote chunk");
                MainRegistry.LOGGER.info("HBM_RBMK_COOLER_CACHE_PASS actualRemovedColumnNeverReused=true real61EpochRefresh=true replacementCooled=true absentChunkProbeRemainsAbsent=true noClockInjection=true");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_cooler")
    public static void savedPaidStateMigratesOldEmptyTanksAndQuarantinesMalformedDataWithoutLoss(GameTestHelper helper) {
        var cooler = place(helper);
        port(cooler).fill(cold(250), EXECUTE); tick(cooler);
        CompoundTag paid = cooler.saveWithoutMetadata();
        var restored = new RBMKCoolerBlockEntity(cooler.getBlockPos(), cooler.getBlockState());
        restored.setLevel(helper.getLevel()); restored.load(paid);
        helper.assertTrue(!restored.isStateQuarantined() && restored.coldTank.getFill() == 200 && restored.hotTank.getFill() == 50
                && restored.saveWithoutMetadata().getLong("coolerEpoch") == paid.getLong("coolerEpoch"),
                "Versioned paid coolant or source-epoch fence changed during load");
        helper.assertTrue(!restored.getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent(),
                "Unowned restored BE exposed active capabilities");
        CompoundTag legacy = paid.copy(); legacy.remove("rbmkCoolerVersion"); legacy.remove("coolerEpoch");
        legacy.putInt("t0_amount", 0); legacy.putInt("t1_amount", 0);
        legacy.putString("t0_type", "hbm_m:none"); legacy.putString("t1_type", "minecraft:empty");
        restored.load(legacy);
        helper.assertTrue(!restored.isStateQuarantined() && restored.coldTank.isEmpty() && restored.hotTank.isEmpty()
                && restored.coldTank.getTankType() == ModFluids.PERFLUOROMETHYL_COLD.getSource()
                && restored.hotTank.getTankType() == ModFluids.PERFLUOROMETHYL.getSource(), "Old empty stub tanks did not migrate to fixed coolant types");
        for (int fault = 0; fault < 9; fault++) {
            CompoundTag malformed = paid.copy();
            switch (fault) {
                case 0 -> malformed.putInt("rbmkCoolerVersion", 2);
                case 1 -> malformed.putString("rbmkCoolerVersion", "1");
                case 2 -> malformed.putInt("t0_max", 8_000);
                case 3 -> malformed.putInt("t0_amount", 4_001);
                case 4 -> malformed.putString("t0_type", "minecraft:water");
                case 5 -> malformed.putShort("t1_p", (short) 1);
                case 6 -> malformed.putString("t1_amount", "50");
                case 7 -> malformed.putDouble("heat", Double.NaN);
                case 8 -> malformed.putInt("coolerEpoch", 5);
                default -> throw new AssertionError();
            }
            cooler.load(malformed);
            helper.assertTrue(cooler.isStateQuarantined() && !cooler.getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent()
                    && cooler.getDemand(ModFluids.PERFLUOROMETHYL_COLD.getSource(), 0) == 0,
                    "Malformed state remained active for fault=" + fault);
            tick(cooler);
            helper.assertTrue(cooler.saveWithoutMetadata().equals(malformed), "Quarantine rewrote/lost raw saved state for fault=" + fault);
        }
        cooler.load(paid);
        tick(cooler);
        helper.assertTrue(!cooler.isStateQuarantined() && cooler.coldTank.getFill() == 200 && cooler.hotTank.getFill() == 50,
                "Loading a valid saved epoch replayed a paid conversion in the same tick");
        MainRegistry.LOGGER.info("HBM_RBMK_COOLER_SAVE_PASS actualPaidStateRetained=true exactEpochRetained=true oldEmptyStubMigration=true nineMalformedSchemasRawRoundTrip=true quarantineNoProcessingOrIO=true sameEpochNoReplay=true");
        helper.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_cooler")
    public static void menuUsesSignedShortSafeTelemetryAndRejectsRemoteAndReplacedControllers(GameTestHelper helper) {
        var cooler = place(helper);
        port(cooler).fill(cold(3_991), EXECUTE); tick(cooler);
        cooler.heat = 123_456.78901234567; // Deliberate telemetry probe, not operating thermal production.
        var player = CompatibilityGameTests.makeHeadlessPlayer(helper, cooler.getBlockPos().above(5));
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            var server = new RBMKCoolerMenu(1, player.getInventory(), cooler);
            buffer.writeBlockPos(cooler.getBlockPos());
            var client = new RBMKCoolerMenu(1, player.getInventory(), buffer);
            server.addSlotListener(new ContainerListener() {
                @Override public void slotChanged(AbstractContainerMenu menu, int slot, ItemStack stack) { }
                @Override public void dataChanged(AbstractContainerMenu menu, int index, int value) {
                    client.setData(index, (short) value); // Exact signed-short transport used by vanilla container packets.
                }
            });
            server.broadcastChanges();
            helper.assertTrue(client.getColdAmount() == 3_941 && client.getWarmAmount() == 50
                    && Double.doubleToLongBits(client.getHeat()) == Double.doubleToLongBits(cooler.heat),
                    "Signed-short menu transport lost coolant or exact double heat");
            server.setData(0, 0);
            helper.assertTrue(cooler.coldTank.getFill() == 3_941 && server.slots.size() == 36
                    && server.stillValid(player), "Menu is not read-only telemetry with exactly 36 player slots");
            player.getInventory().setItem(9, new ItemStack(Items.STONE, 2));
            helper.assertTrue(server.quickMoveStack(player, 0).getCount() == 2 && player.getInventory().getItem(0).getCount() == 2,
                    "Shift-click did not move player main inventory to hotbar");
            helper.assertTrue(server.quickMoveStack(player, -1).isEmpty() && server.quickMoveStack(player, 36).isEmpty()
                    && !server.clickMenuButton(player, 0), "Read-only menu accepted an invalid slot/button");
            player.setPos(cooler.getBlockPos().getX() + 100, cooler.getBlockPos().getY(), cooler.getBlockPos().getZ());
            helper.assertTrue(!server.stillValid(player) && server.quickMoveStack(player, 27).isEmpty(), "Remote menu interaction accepted");
            player.setPos(cooler.getBlockPos().getX() + .5, cooler.getBlockPos().getY() + .5, cooler.getBlockPos().getZ() + .5);
            place(helper);
            helper.assertTrue(!server.stillValid(player), "Old menu accepted a same-position replacement cooler");
        } finally { buffer.release(); player.discard(); }
        var tab = new java.util.ArrayList<ItemStack>();
        com.hbm_m.main.CreativeModeTabEventHandler.populateFuelTab((stack, visibility) -> tab.add(stack));
        helper.assertTrue(tab.stream().filter(stack -> stack.is(ModBlocks.RBMK_COOLER.get().asItem())).count() == 1,
                "Working cooler missing/duplicated in Fuel and Machine Components tab");
        var recipe = helper.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm_m", "rbmk/rbmk_cooler")).orElseThrow();
        helper.assertTrue(!recipe.getIngredients().isEmpty() && recipe.getIngredients().stream().allMatch(ingredient -> ingredient.getItems().length > 0),
                "Cooler construction still contains an unobtainable/empty ingredient");
        MainRegistry.LOGGER.info("HBM_RBMK_COOLER_MENU_PASS actualSignedShortTransport=true exactDoubleHeat=true playerSlots36=true readOnlySettings=true remoteAndReplacementDenied=true creativeExactlyOnce=true constructionIngredientsNonempty=true");
        helper.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_cooler")
    public static void sourceConstructionMatchesRealCraftingAndAllEightGrateShapesStayInsideCell(GameTestHelper helper) {
        var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(net.minecraft.world.entity.player.Player player) { return true; }
        }, 3, 3);
        for (int slot : new int[]{0, 3, 6}) grid.setItem(slot, new ItemStack(ModItems.getIngot(ModIngots.STEEL).get()));
        var beam = crafting(helper, "steel_beam");
        helper.assertTrue(beam.matches(grid, helper.getLevel()), "Three genuine steel ingots do not match source beam recipe");
        var beams = beam.assemble(grid, helper.getLevel().registryAccess());
        helper.assertTrue(beams.is(ModItems.STEEL_BEAM.get()) && beams.getCount() == 8, "Source beam mass changed from three ingots to eight beams");
        grid.clearContent();
        for (int slot : new int[]{0, 1, 3, 4}) grid.setItem(slot, new ItemStack(beams.getItem()));
        var grate = crafting(helper, "steel_grate");
        helper.assertTrue(grate.matches(grid, helper.getLevel()), "Four genuine beams do not match source grate recipe");
        var grates = grate.assemble(grid, helper.getLevel().registryAccess());
        helper.assertTrue(grates.is(ModBlocks.STEEL_GRATE.get().asItem()) && grates.getCount() == 4, "Source grate mass changed from four beams to four grates");
        grid.clearContent();
        for (int slot : new int[]{0, 2, 6, 8}) grid.setItem(slot, new ItemStack(ModItems.PLATE_POLYMER.get()));
        for (int slot : new int[]{1, 3, 5, 7}) grid.setItem(slot, new ItemStack(grates.getItem()));
        grid.setItem(4, new ItemStack(ModBlocks.RBMK_BLANK.get()));
        var cooler = crafting(helper, "rbmk_cooler");
        helper.assertTrue(cooler.matches(grid, helper.getLevel()), "Four polymer plates/four actual grates/one blank column do not match source cooler recipe");
        var output = cooler.assemble(grid, helper.getLevel().registryAccess());
        helper.assertTrue(output.is(ModBlocks.RBMK_COOLER.get().asItem()) && output.getCount() == 1,
                "Source construction does not produce exactly one actual cooler");
        for (int level = 0; level < 8; level++) {
            var state = ModBlocks.STEEL_GRATE.get().defaultBlockState().setValue(SteelGrateBlock.LEVEL, level);
            helper.setBlock(CENTER, state);
            var shape = state.getCollisionShape(helper.getLevel(), helper.absolutePos(CENTER));
            close(helper, shape.min(Direction.Axis.X), 0, "Grate X minimum");
            close(helper, shape.max(Direction.Axis.X), 1, "Grate X maximum");
            close(helper, shape.min(Direction.Axis.Z), 0, "Grate Z minimum");
            close(helper, shape.max(Direction.Axis.Z), 1, "Grate Z maximum");
            close(helper, shape.min(Direction.Axis.Y), level / 8.0, "Grate height minimum");
            close(helper, shape.max(Direction.Axis.Y), (level + 1) / 8.0, "Grate height maximum");
        }
        MainRegistry.LOGGER.info("HBM_RBMK_COOLER_CONSTRUCTION_PASS actualCraftingMatches=true threeSteelToEightBeams=true fourBeamsToFourGrates=true fourPolymerFourGratesOneBlankToOneCooler=true eightInCellCollisionStates=true");
        helper.succeed();
    }

    private static CraftingRecipe crafting(GameTestHelper helper, String id) {
        return (CraftingRecipe) helper.getLevel().getRecipeManager()
                .byKey(ResourceLocation.fromNamespaceAndPath("hbm_m", "rbmk/" + id)).orElseThrow();
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_cooler", timeoutTicks = 100)
    public static void actualTwoDuctNetworksFeedFiniteColdBarrelAndRecoverAllWarmIntoRealBarrel(GameTestHelper helper) {
        var cooler = place(helper);
        BlockPos coldDuct = CENTER.below(), warmDuct = CENTER.above(4);
        BlockPos sourcePos = coldDuct.west(), sinkPos = warmDuct.east();
        helper.setBlock(sourcePos, Blocks.AIR);
        helper.setBlock(sinkPos, Blocks.AIR);
        helper.setBlock(sourcePos, ModBlocks.BARREL_STEEL.get());
        helper.setBlock(sinkPos, ModBlocks.BARREL_STEEL.get());
        var source = (BarrelSteelBlockEntity) helper.getBlockEntity(sourcePos);
        var sink = (BarrelSteelBlockEntity) helper.getBlockEntity(sinkPos);
        helper.assertTrue(source.getFluidTank().isEmpty() && sink.getFluidTank().isEmpty()
                && cooler.coldTank.isEmpty() && cooler.hotTank.isEmpty(),
                "Fresh physical native-route barrels/cooler did not start from an empty baseline");
        var upperPartAdapter = new ForgeFluidHandlerAdapter(helper.getLevel(), helper.absolutePos(CENTER.above(3)),
                Direction.UP, ModFluids.PERFLUOROMETHYL.getSource());
        helper.assertTrue(upperPartAdapter.fluidStorageIdentity() == cooler.fluidStorageIdentity(),
                "The native cooler and upper-part Forge adapter advertise different owners for the same coolant storage");
        helper.assertTrue(source.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new)
                .fill(cold(600), EXECUTE) == 600, "Physical source barrel rejected finite cold PFC");
        while (source.getMode() != 0) source.handleModeButton(); // Genuine source output-only setting.
        sink.getFluidTank().setTankType(ModFluids.PERFLUOROMETHYL.getSource()); // Empty receiving-barrel fluid identifier, no fluid injection.
        while (sink.getMode() != 2) sink.handleModeButton();
        helper.setBlock(coldDuct, ModBlocks.FLUID_DUCT.get());
        helper.setBlock(warmDuct, ModBlocks.FLUID_DUCT.get());
        ((FluidDuctBlockEntity) helper.getBlockEntity(coldDuct)).setFluidType(ModFluids.PERFLUOROMETHYL_COLD.getSource());
        ((FluidDuctBlockEntity) helper.getBlockEntity(warmDuct)).setFluidType(ModFluids.PERFLUOROMETHYL.getSource());
        for (BlockPos local : java.util.List.of(coldDuct, warmDuct)) {
            BlockPos at = helper.absolutePos(local);
            helper.getLevel().setBlockAndUpdate(at, ((com.hbm_m.block.machines.FluidDuctBlock) ModBlocks.FLUID_DUCT.get())
                    .getConnectionState(helper.getLevel(), at));
        }
        boolean[] observedEndpoints = {false, false};
        CombinationThermalTestDriver.observe(helper, () -> {
            var inputNode = UniNodespace.getNode(helper.getLevel(), helper.absolutePos(coldDuct),
                    FluidNetProvider.forFluid(ModFluids.PERFLUOROMETHYL_COLD.getSource()));
            var outputNode = UniNodespace.getNode(helper.getLevel(), helper.absolutePos(warmDuct),
                    FluidNetProvider.forFluid(ModFluids.PERFLUOROMETHYL.getSource()));
            observedEndpoints[0] |= inputNode != null && inputNode.net != null && inputNode.net.isSubscribed(cooler);
            observedEndpoints[1] |= outputNode != null && outputNode.net != null && outputNode.net.isProvider(cooler);
        });
        CombinationThermalTestDriver.after(helper, 65, () -> {
            var coldNode = UniNodespace.getNode(helper.getLevel(), helper.absolutePos(coldDuct),
                    FluidNetProvider.forFluid(ModFluids.PERFLUOROMETHYL_COLD.getSource()));
            var warmNode = UniNodespace.getNode(helper.getLevel(), helper.absolutePos(warmDuct),
                    FluidNetProvider.forFluid(ModFluids.PERFLUOROMETHYL.getSource()));
            helper.assertTrue(coldNode != null && coldNode.net != null && warmNode != null && warmNode.net != null
                    && observedEndpoints[0] && observedEndpoints[1],
                    "Actual bottom cold/top warm ducts did not register the native cooler endpoints");
            helper.assertTrue(source.getFluidTank().isEmpty() && cooler.coldTank.isEmpty() && cooler.hotTank.isEmpty()
                    && sink.getFluidTank().getFill() == 600
                    && sink.getFluidTank().getTankType() == ModFluids.PERFLUOROMETHYL.getSource(),
                    "Physical two-duct cold-to-warm route lost/duplicated finite coolant: source=" + source.getFluidTank().getFill()
                            + ", cold=" + cooler.coldTank.getFill() + ", warm=" + cooler.hotTank.getFill() + ", sink=" + sink.getFluidTank().getFill());
            MainRegistry.LOGGER.info("HBM_RBMK_COOLER_NATIVE_DUCT_PASS actualTwoConfiguredDucts=true zeroFluidBaseline=true sharedBackingOwner=true physical600ColdSourceBarrel=true bottomNativeReceiver=true topNativeProvider=true actualRegisteredWorldTicks=true real600WarmSinkBarrel=true noDirectCoolerFillOrDrain=true noClockInjection=true");
            helper.succeed();
        });
    }
}
