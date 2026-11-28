package com.hbm_m.gametest;

import com.hbm_m.api.energy.EnergyNetworkManager;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineBatteryBlockEntity;
import com.hbm_m.blockentity.machines.dfc.DarkFusionBlockEntity;
import com.hbm_m.blockentity.machines.fusion.MachineFusionMhdtBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.menu.DarkFusionMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.radiation.ChunkRadiationManager;
import java.util.UUID;
import net.minecraft.advancements.FrameType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
import static net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;

@GameTestHolder("hbm_m_dfc")
@PrefixGameTestTemplate(false)
public final class DarkFusionGameTests {
    private static final long PEAK = 1_000_000_000_000_000L;
    private static final long EMITTER_START = 300_000_000_000_000L;
    private static final long STABILIZER_START = 100_000_000_000_000L;
    private static final long EMITTER_SUSTAIN = 75_000_000_000_000L;
    private static final long STABILIZER_SUSTAIN = 25_000_000_000_000L;
    private static final int PEAK_TICKS = 1_200;
    private static final int WIRE_HEIGHT = 12;

    private DarkFusionGameTests() {}

    private record Facility(
            DarkFusionBlockEntity core,
            DarkFusionBlockEntity emitter,
            DarkFusionBlockEntity receiver,
            DarkFusionBlockEntity stabilizer,
            DarkFusionBlockEntity injector) {

        long installedEnergy() {
            return emitter.getEnergyStored() + receiver.getEnergyStored() + stabilizer.getEnergyStored();
        }

        int totalFuel() {
            return injector.tankFill(0) + injector.tankFill(1) + core.tankFill(0) + core.tankFill(1);
        }
    }

    private static DarkFusionBlockEntity place(GameTestHelper helper, BlockPos pos, Block block, Direction facing) {
        helper.setBlock(pos, block.defaultBlockState().setValue(BlockStateProperties.FACING, facing));
        return (DarkFusionBlockEntity) helper.getBlockEntity(pos);
    }

    private static Facility build(GameTestHelper helper, BlockPos center) {
        return new Facility(
                place(helper, center, ModBlocks.DFC_CORE.get(), Direction.NORTH),
                place(helper, center.west(4), ModBlocks.DFC_EMITTER.get(), Direction.EAST),
                place(helper, center.east(4), ModBlocks.DFC_RECEIVER.get(), Direction.WEST),
                place(helper, center.north(4), ModBlocks.DFC_STABILIZER.get(), Direction.SOUTH),
                place(helper, center.south(4), ModBlocks.DFC_INJECTOR.get(), Direction.NORTH));
    }

    private static IFluidHandler fluidPort(DarkFusionBlockEntity machine) {
        return machine.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(AssertionError::new);
    }

    private static IEnergyReceiver input(DarkFusionBlockEntity machine) {
        return machine.getCapability(ModCapabilities.HBM_ENERGY_RECEIVER, Direction.UP).orElseThrow(AssertionError::new);
    }

    private static IEnergyProvider output(DarkFusionBlockEntity machine) {
        return machine.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER, Direction.UP).orElseThrow(AssertionError::new);
    }

    private static void fill(GameTestHelper helper, IFluidHandler handler, Fluid fluid, int amount) {
        helper.assertTrue(handler.fill(new FluidStack(fluid, amount), EXECUTE) == amount,
                "DFC port rejected required input " + fluid + " (" + amount + " mB)");
    }

    private static void installInserts(GameTestHelper helper, Facility facility, ServerPlayer operator) {
        var menu = open(facility, operator);
        var inventory = operator.getInventory();
        var playerSlot = menu.slots.stream()
                .filter(slot -> slot.container == inventory && slot.getContainerSlot() == 9)
                .findFirst().orElseThrow();
        for (var item : new net.minecraft.world.item.Item[] {
                ModItems.AMS_CATALYST_LITHIUM.get(), ModItems.AMS_CORE_SING.get(), ModItems.AMS_CATALYST_COPPER.get()
        }) {
            inventory.setItem(9, new ItemStack(item));
            helper.assertTrue(!menu.quickMoveStack(operator, playerSlot.index).isEmpty(),
                    "DFC menu rejected a required insert through Survival shift-click");
        }
        helper.assertTrue(menu.getSlot(0).getItem().is(ModItems.AMS_CATALYST_LITHIUM.get())
                        && menu.getSlot(1).getItem().is(ModItems.AMS_CORE_SING.get())
                        && menu.getSlot(2).getItem().is(ModItems.AMS_CATALYST_COPPER.get()),
                "DFC menu placed an insert in the wrong slot");
        var lens = facility.stabilizer.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).orElseThrow(AssertionError::new);
        helper.assertTrue(lens.insertItem(0, new ItemStack(ModItems.AMS_LENS.get()), false).isEmpty(),
                "Stabilizer rejected a legitimate lens on its item port");
    }

    private static void loadFuel(GameTestHelper helper, Facility facility, int fuel, int cryogel) {
        var injector = fluidPort(facility.injector);
        fill(helper, injector, ModFluids.DEUTERIUM.getSource(), fuel);
        fill(helper, injector, ModFluids.TRITIUM.getSource(), fuel);
        fill(helper, fluidPort(facility.emitter), ModFluids.CRYOGEL.getSource(), cryogel);
        fill(helper, fluidPort(facility.receiver), ModFluids.CRYOGEL.getSource(), cryogel);
    }

    private static AbstractContainerMenu open(Facility facility, ServerPlayer operator) {
        var menu = facility.core.createMenu(1, operator.getInventory(), operator);
        operator.containerMenu = menu;
        return menu;
    }

    private static ServerPlayer player(GameTestHelper helper, Facility facility) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(helper, facility.core.getBlockPos().above(6));
        helper.assertTrue(!player.getAbilities().instabuild && !player.isSpectator(),
                "DFC operating fixture requires Survival player controls");
        return player;
    }

    private static void moveAboveDfc(ServerPlayer player, DarkFusionBlockEntity machine, int blocks) {
        var position = machine.getBlockPos().above(blocks);
        player.setPos(position.getX() + 0.5, position.getY(), position.getZ() + 0.5);
    }

    private static boolean awarded(GameTestHelper helper, ServerPlayer player, String name) {
        var advancement = helper.getLevel().getServer().getAdvancements()
                .getAdvancement(RefStrings.resourceLocation("milestones/" + name));
        helper.assertTrue(advancement != null && advancement.getDisplay() != null
                        && advancement.getDisplay().getFrame() == FrameType.CHALLENGE
                        && advancement.getCriteria().containsKey("completed"),
                "Missing DFC challenge " + name);
        return player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    @GameTest(template = "fusion_facility", batch = "dark_fusion_ports", timeoutTicks = 80)
    public static void oneMissingFeCannotIgniteOrSustainAndMenuOwnsTheControls(GameTestHelper helper) {
        var facility = build(helper, new BlockPos(24, 2, 24));
        var operator = player(helper, facility);
        var staleNative = input(facility.emitter);
        var staleForge = facility.emitter.getCapability(ForgeCapabilities.ENERGY, Direction.UP).orElseThrow(AssertionError::new);
        var staleCoolant = fluidPort(facility.emitter);
        facility.emitter.invalidateCaps();
        facility.emitter.reviveCaps();
        helper.assertTrue(staleNative.receiveEnergy(1, false) == 0 && staleForge.receiveEnergy(1, false) == 0
                        && staleCoolant.fill(new FluidStack(ModFluids.CRYOGEL.getSource(), 1), EXECUTE) == 0,
                "A captured DFC automation view still spent resources after invalidation and revival");
        var emitter = input(facility.emitter);
        var forgeIn = facility.emitter.getCapability(ForgeCapabilities.ENERGY, Direction.UP).orElseThrow(AssertionError::new);
        var stabilizer = input(facility.stabilizer);
        var receiver = output(facility.receiver);
        installInserts(helper, facility, operator);
        loadFuel(helper, facility, 2_000, 2_000);
        var menu = operator.containerMenu;
        var before = facility.emitter.saveWithoutMetadata();
        helper.assertTrue(emitter.receiveEnergy(EMITTER_START - 1, true) == EMITTER_START - 1
                        && before.equals(facility.emitter.saveWithoutMetadata()),
                "Simulating a trillions-scale native charge mutated stored power");
        helper.assertTrue(emitter.receiveEnergy(EMITTER_START - 1, false) == EMITTER_START - 1
                        && stabilizer.receiveEnergy(STABILIZER_START, false) == STABILIZER_START,
                "Physical long FE ports lost precision or capped an exact startup charge");
        helper.assertTrue(!facility.emitter.getCapability(ModCapabilities.HBM_ENERGY_RECEIVER, Direction.EAST).isPresent()
                        && !facility.emitter.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER).isPresent()
                        && !facility.receiver.getCapability(ModCapabilities.HBM_ENERGY_RECEIVER).isPresent()
                        && !facility.receiver.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.WEST).isPresent()
                        && !facility.core.getCapability(ForgeCapabilities.ENERGY).isPresent(),
                "An optical face or the bare core exposed an invalid automation port");
        var emitterMenu = facility.emitter.createMenu(2, operator.getInventory(), operator);
        helper.assertTrue(emitterMenu.clickMenuButton(operator, DarkFusionMenu.TOGGLE)
                        && emitterMenu.clickMenuButton(operator, DarkFusionMenu.TOGGLE),
                "The emitter's server control could not disable and re-enable an assembled optical line");
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(facility.emitter.getEnergyStored() == EMITTER_START - 1
                            && facility.receiver.getEnergyStored() == 0
                            && facility.emitter.tankFill(0) == 2_000 && facility.receiver.tankFill(0) == 2_000,
                    "An assembled optical line discharged as a standalone emitter while the core was off");
            helper.assertTrue(!menu.clickMenuButton(operator, Integer.MAX_VALUE) && menu.clickMenuButton(operator, 0),
                    "The physical core's server menu failed to handle valid and invalid control IDs");
            helper.assertTrue(!menu.clickMenuButton(operator, DarkFusionMenu.PURGE_FIRST_TANK),
                    "An armed DFC allowed its fuel to be purged from the core");
            moveAboveDfc(operator, facility.core, 14);
        });
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(facility.core.lastGenerated() == 0 && !facility.core.running()
                            && facility.installedEnergy() == EMITTER_START + STABILIZER_START - 1
                            && facility.totalFuel() == 4_000 && facility.emitter.tankFill(0) == 2_000
                            && facility.receiver.tankFill(0) == 2_000 && !awarded(helper, operator, "dfc"),
                    "Startup rejected at one FE short must not spend the startup bill, coolant, or fuel");
            helper.assertTrue(forgeIn.receiveEnergy(1, false) == 1, "Forge input rejected the final FE in a long-backed bank");
        });
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(facility.emitter.getEnergyStored() == 0 && facility.stabilizer.getEnergyStored() == 0
                            && receiver.extractEnergy(PEAK, true) == PEAK && facility.receiver.getEnergyStored() == PEAK
                            && awarded(helper, operator, "dfc"),
                    "Exact 400 trillion FE did not generate a true quadrillion-FE pulse at the receiver");
            var display = (DarkFusionMenu) facility.receiver.createMenu(2, operator.getInventory(), operator);
            helper.assertTrue(display.stored() == PEAK && display.capacity() == 2 * PEAK,
                    "Menu data truncated the long receiver storage");
            helper.assertTrue(receiver.extractEnergy(PEAK, false) == PEAK, "Native receiver did not export one full 64-bit pulse");
            int fuelAfterStart = facility.totalFuel();
            int coolantAfterStart = facility.receiver.tankFill(0);
            helper.assertTrue(emitter.receiveEnergy(EMITTER_SUSTAIN - 1, false) == EMITTER_SUSTAIN - 1
                            && stabilizer.receiveEnergy(STABILIZER_SUSTAIN, false) == STABILIZER_SUSTAIN,
                    "Sustain input rejected a paid partial batch");
            helper.runAfterDelay(3, () -> {
                helper.assertTrue(facility.core.lastGenerated() == 0 && facility.receiver.getEnergyStored() == 0
                                && facility.installedEnergy() == EMITTER_SUSTAIN + STABILIZER_SUSTAIN - 1
                                && facility.totalFuel() == fuelAfterStart && facility.receiver.tankFill(0) == coolantAfterStart
                                && !awarded(helper, operator, "dfc_peak"),
                        "Sustain at one FE short transformed or spent inputs");
                helper.assertTrue(!menu.stillValid(operator) && !menu.clickMenuButton(operator, 0),
                        "A stale or remote menu controlled the reactor");
                operator.discard();
                helper.succeed();
            });
        });
    }

    @GameTest(template = "fusion_facility", batch = "dark_fusion_world")
    public static void opticsUseSixFacingsAndStopAtObstructionsAndWrongReceivers(GameTestHelper helper) {
        var pos = new BlockPos(24, 2, 24);
        var facility = build(helper, pos);
        helper.assertTrue(facility.core.isFacilityReady()
                        && facility.emitter.connectedCore() == facility.core
                        && facility.receiver.connectedCore() == facility.core
                        && facility.injector.connectedCore() == facility.core
                        && facility.stabilizer.connectedCore() == facility.core,
                "An aligned DFC facility did not connect through open optical lines");

        var coolant = fluidPort(facility.emitter);
        var snapshot = facility.emitter.saveWithoutMetadata();
        helper.assertTrue(coolant.fill(new FluidStack(ModFluids.CRYOGEL.getSource(), 1_000), SIMULATE) == 1_000
                        && coolant.fill(new FluidStack(ModFluids.DEUTERIUM.getSource(), 1_000), EXECUTE) == 0
                        && snapshot.equals(facility.emitter.saveWithoutMetadata()),
                "Cryogel simulation spent material or the emitter accepted wrong coolant");
        var items = facility.core.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        helper.assertTrue(items.insertItem(1, new ItemStack(ModItems.AMS_CATALYST_BLANK.get()), false).is(ModItems.AMS_CATALYST_BLANK.get())
                        && items.insertItem(1, new ItemStack(Items.IRON_INGOT), false).is(Items.IRON_INGOT),
                "Core accepted an invalid insert");

        helper.setBlock(pos.west(2), Blocks.OBSIDIAN);
        helper.assertTrue(!facility.core.isFacilityReady() && facility.emitter.connectedCore() == null,
                "Core credited an obstructed emitter beam");
        helper.setBlock(pos.west(2), Blocks.AIR);
        place(helper, pos.east(4), ModBlocks.DFC_RECEIVER.get(), Direction.EAST);
        helper.assertTrue(!facility.core.isFacilityReady(), "Receiver accepted an optical beam through its back");
        place(helper, pos.east(4), ModBlocks.DFC_RECEIVER.get(), Direction.WEST);
        helper.setBlock(pos.north(4), Blocks.AIR);
        helper.setBlock(pos.south(4), Blocks.AIR);
        var vertical = place(helper, pos.above(6), ModBlocks.DFC_STABILIZER.get(), Direction.DOWN);
        var upward = place(helper, pos.below(2), ModBlocks.DFC_INJECTOR.get(), Direction.UP);
        helper.assertTrue(facility.core.isFacilityReady() && vertical.connectedCore() == facility.core
                        && upward.connectedCore() == facility.core,
                "The original vertical DFC facings cannot close the stabilizer and injector beams");

        helper.setBlock(pos.west(4), Blocks.AIR);
        helper.setBlock(pos.east(4), Blocks.AIR);
        place(helper, pos.west(20), ModBlocks.DFC_EMITTER.get(), Direction.EAST);
        place(helper, pos.east(30), ModBlocks.DFC_RECEIVER.get(), Direction.WEST);
        helper.assertTrue(facility.core.isFacilityReady(), "Maximum 50-block emitter-to-receiver beam did not align");
        helper.setBlock(pos.east(30), Blocks.AIR);
        place(helper, pos.east(31), ModBlocks.DFC_RECEIVER.get(), Direction.WEST);
        helper.assertTrue(!facility.core.isFacilityReady(), "Emitter-to-receiver beam exceeded its 50-block range");

        var remote = new BlockPos(24_000_000, 100, -24_000_000);
        var detached = new DarkFusionBlockEntity(remote, facility.core.getBlockState());
        detached.setLevel(helper.getLevel());
        helper.assertTrue(!helper.getLevel().hasChunkAt(remote) && !detached.isFacilityReady()
                        && !helper.getLevel().hasChunkAt(remote),
                "Readiness probe force-loaded terrain");
        helper.succeed();
    }

    @GameTest(template = "fusion_facility", batch = "dark_fusion_beam", timeoutTicks = 45)
    public static void standaloneLaserPaysItsLossAndWrongFacingReceiverFails(GameTestHelper helper) {
        var emitterPos = new BlockPos(24, 2, 24);
        var receiverPos = emitterPos.east(6);
        var emitter = place(helper, emitterPos, ModBlocks.DFC_EMITTER.get(), Direction.EAST);
        var receiver = place(helper, receiverPos, ModBlocks.DFC_RECEIVER.get(), Direction.WEST);
        var player = CompatibilityGameTests.makeHeadlessPlayer(helper, emitter.getBlockPos().above(4));
        var menu = emitter.createMenu(1, player.getInventory(), player);
        player.containerMenu = menu;
        fill(helper, fluidPort(emitter), ModFluids.CRYOGEL.getSource(), 100);
        fill(helper, fluidPort(receiver), ModFluids.CRYOGEL.getSource(), 100);
        input(emitter).receiveEnergy(EMITTER_SUSTAIN, false);
        long rawOutput = EMITTER_SUSTAIN * 95 / 100;

        helper.runAfterDelay(3, () -> {
            helper.assertTrue(emitter.connectedCore() == null && emitter.getEnergyStored() == EMITTER_SUSTAIN
                            && receiver.getEnergyStored() == 0,
                    "An unwired optical pair fired without the standalone enable action");
            helper.assertTrue(menu.clickMenuButton(player, DarkFusionMenu.TOGGLE)
                            && menu.clickMenuButton(player, DarkFusionMenu.TOGGLE),
                    "Emitter menu did not enable standalone operation");
        });
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(emitter.getEnergyStored() == 0 && emitter.tankFill(0) == 80
                            && receiver.tankFill(0) == 80 && receiver.getEnergyStored() == rawOutput
                            && output(receiver).extractEnergy(rawOutput, false) == rawOutput
                            && !awarded(helper, player, "dfc"),
                    "Standalone beam did not deliver a paid 95% raw pulse without a DFC advancement");
            helper.setBlock(receiverPos, Blocks.AIR);
            var wrong = place(helper, receiverPos, ModBlocks.DFC_RECEIVER.get(), Direction.EAST);
            fill(helper, fluidPort(wrong), ModFluids.CRYOGEL.getSource(), 100);
            input(emitter).receiveEnergy(EMITTER_SUSTAIN, false);

            helper.runAfterDelay(3, () -> {
                helper.assertTrue(wrong.isRemoved() && emitter.tankFill(0) == 60
                                && !awarded(helper, player, "icf_blast") && !awarded(helper, player, "dfc_meltdown"),
                        "Receiving the standalone beam from the back missed its local failure or gave a reactor milestone");
                player.discard();
                helper.succeed();
            });
        });
    }

    @GameTest(template = "fusion_facility", batch = "dark_fusion_world", timeoutTicks = 80)
    public static void vanillaExplosionCreditsIgniterOnlyWhenItBreaksTheLinkedFacility(GameTestHelper helper) {
        var pos = new BlockPos(24, 2, 24);
        var facility = build(helper, pos);
        var operator = player(helper, facility);
        var igniter = CompatibilityGameTests.makeHeadlessPlayer(helper, facility.core.getBlockPos().above(8));
        try {
            com.hbm_m.advancement.Milestones.rememberOperator(facility.core, operator);
            helper.getLevel().destroyBlock(facility.injector.getBlockPos(), true, operator);
            helper.assertTrue(!facility.core.isFacilityReady() && !awarded(helper, operator, "icf_blast"),
                    "Manually removing a linked DFC component awarded Hot Mess");

            var injector = place(helper, pos.south(4), ModBlocks.DFC_INJECTOR.get(), Direction.NORTH);
            helper.assertTrue(facility.core.isFacilityReady(), "Repaired DFC did not recognize a replaced injector");
            var center = Vec3.atCenterOf(injector.getBlockPos());
            helper.getLevel().explode(igniter, center.x, center.y, center.z, 3F, Level.ExplosionInteraction.BLOCK);
            helper.assertTrue(injector.isRemoved() && !facility.core.isRemoved() && !facility.core.isFacilityReady()
                            && awarded(helper, igniter, "icf_blast") && !awarded(helper, operator, "icf_blast")
                            && !awarded(helper, igniter, "dfc_meltdown"),
                    "A real blast that broke the aligned DFC facility missed or misattributed Hot Mess");
            helper.succeed();
        } finally {
            operator.discard();
            igniter.discard();
        }
    }

    @GameTest(template = "fusion_facility", batch = "dark_fusion_reload", timeoutTicks = 60)
    public static void serializedPaidIgnitionAndStoredPulseSurviveWithoutReplay(GameTestHelper helper) {
        var level = helper.getLevel();
        var initial = build(helper, new BlockPos(24, 2, 24));
        var operator = player(helper, initial);
        installInserts(helper, initial, operator);
        loadFuel(helper, initial, 2_000, 2_000);
        input(initial.emitter).receiveEnergy(EMITTER_START, false);
        input(initial.stabilizer).receiveEnergy(STABILIZER_START, false);
        helper.assertTrue(operator.containerMenu.clickMenuButton(operator, 0), "Could not arm reload fixture");
        moveAboveDfc(operator, initial.core, 14);

        var reloaded = new Facility[1];
        helper.onEachTick(() -> {
            if (reloaded[0] == null) {
                if (initial.core.lastGenerated() != PEAK) return;
                helper.assertTrue(initial.receiver.getEnergyStored() == PEAK && initial.totalFuel() == 3_980
                                && initial.emitter.tankFill(0) == 1_980 && initial.receiver.tankFill(0) == 1_980,
                        "First paid pulse lost energy or did not consume its exact two fluids and coolant");
                input(initial.emitter).receiveEnergy(EMITTER_SUSTAIN, false);
                input(initial.stabilizer).receiveEnergy(STABILIZER_SUSTAIN, false);
                var next = new Facility(
                        reload(initial.core), reload(initial.emitter), reload(initial.receiver),
                        reload(initial.stabilizer), reload(initial.injector));
                reloaded[0] = next;
                for (var machine : new DarkFusionBlockEntity[] {next.core, next.emitter, next.receiver, next.stabilizer, next.injector}) {
                    level.setBlockEntity(machine);
                }
                helper.assertTrue(next.core.lastGenerated() == 0 && next.receiver.lastGenerated() == 0
                                && next.receiver.getEnergyStored() == PEAK && next.totalFuel() == 3_980
                                && next.core.getInventory().getStackInSlot(1).is(ModItems.AMS_CORE_SING.get())
                                && next.stabilizer.getInventory().getStackInSlot(0).getDamageValue() == 100,
                        "Disk NBT replayed transient generation or discarded paid inventory, fuel, or FE");
                var injector = fluidPort(next.injector);
                var hydrogen = new FluidStack(ModFluids.HYDROGEN.getSource(), 1);
                helper.assertTrue(next.injector.tankFill(0) == 0 && next.injector.tankFill(1) == 0
                                && injector.fill(hydrogen, EXECUTE) == 0
                                && injector.fill(new FluidStack(ModFluids.DEUTERIUM.getSource(), 1), SIMULATE) == 1,
                        "Empty reloaded injector swapped its selected fuels or rejected a legitimate refill");
                return;
            }

            var next = reloaded[0];
            helper.assertTrue(next.core.lastGenerated() == PEAK && next.receiver.getEnergyStored() == 2 * PEAK
                            && next.emitter.getEnergyStored() == 0 && next.stabilizer.getEnergyStored() == 0
                            && next.totalFuel() == 3_960 && next.receiver.tankFill(0) == 1_960,
                    "A fresh paid pulse after reload was duplicated, suppressed, or charged startup twice");
            moveAboveDfc(operator, next.injector, 5);
            var menu = next.injector.createMenu(2, operator.getInventory(), operator);
            operator.containerMenu = menu;
            helper.assertTrue(menu.clickMenuButton(operator, DarkFusionMenu.PURGE_FIRST_TANK)
                            && fluidPort(next.injector).fill(new FluidStack(ModFluids.HYDROGEN.getSource(), 1), EXECUTE) == 1
                            && next.injector.tankFill(0) == 1 && next.injector.tankFill(1) == 0,
                    "Explicit injector purge did not unlock the corresponding empty tank");
            operator.discard();
            helper.succeed();
        });
    }

    private static DarkFusionBlockEntity reload(DarkFusionBlockEntity original) {
        var loaded = BlockEntity.loadStatic(original.getBlockPos(), original.getBlockState(), original.saveWithFullMetadata());
        if (!(loaded instanceof DarkFusionBlockEntity machine)) throw new AssertionError("Serialized DFC component could not be restored");
        return machine;
    }

    @GameTest(template = "fusion_facility", batch = "dark_fusion_failure", timeoutTicks = 120)
    public static void nearbyNuclearBlastDefersContainmentFailureUntilItClears(GameTestHelper helper) {
        BlockPos origin = new BlockPos(24, 2, 24);
        // Surrounding worldgen can drop gravel into the live beams during a longer failure test.
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) helper.setBlock(origin.offset(x, 1, z), Blocks.STONE);
        }
        var facility = build(helper, origin);
        var operator = player(helper, facility);
        installInserts(helper, facility, operator);
        loadFuel(helper, facility, 2_000, 2_000);
        var emitter = input(facility.emitter);
        var stabilizer = input(facility.stabilizer);
        var receiver = output(facility.receiver);
        emitter.receiveEnergy(EMITTER_START, false);
        stabilizer.receiveEnergy(STABILIZER_START, false);
        helper.assertTrue(operator.containerMenu.clickMenuButton(operator, 0), "Could not arm failure fixture");
        moveAboveDfc(operator, facility.core, 14);
        var center = facility.core.getBlockPos();
        var level = helper.getLevel();
        var service = ExplosionService.get(level.getServer());
        float initialRadiation = ChunkRadiationManager.getRadiation(level, center.getX(), center.getY(), center.getZ());
        boolean[] reducedField = {false};
        int[] unstableTicks = {0};
        UUID[] concurrentJob = {null};
        helper.runAfterDelay(110, () -> {
            if (facility.core.isRemoved()) return;
            var saved = facility.core.saveWithoutMetadata();
            helper.fail("Deferred DFC breach did not resume: " + facility.core.status()
                    + ", unstableTicks=" + unstableTicks[0] + ", coreInstability=" + saved.getInt("instability")
                    + ", heat=" + facility.core.heat() + ", field=" + facility.core.field()
                    + ", fuel=" + facility.totalFuel() + ", emitter=" + facility.emitter.getEnergyStored()
                    + ", stabilizer=" + facility.stabilizer.getEnergyStored()
                    + ", nearbyBlast=" + service.hasActiveNuclearBlastNear(level, center, 300));
        });
        helper.onEachTick(() -> {
            if (!reducedField[0] && facility.core.lastGenerated() != PEAK) return;
            if (!reducedField[0]) {
                moveAboveDfc(operator, facility.stabilizer, 5);
                var menu = facility.stabilizer.createMenu(2, operator.getInventory(), operator);
                operator.containerMenu = menu;
                helper.assertTrue(menu.clickMenuButton(operator, DarkFusionMenu.SETTING_BASE + 1),
                        "Could not set the stabilizer to weak containment through its menu");
                moveAboveDfc(operator, facility.core, 60);
                reducedField[0] = true;
            }
            if (facility.core.isRemoved()) {
                var jobs = service.jobs().stream().filter(job -> center.equals(job.center())
                        && RefStrings.resourceLocation("dfc_meltdown").equals(job.payloadId())).toList();
                try {
                    helper.assertTrue(unstableTicks[0] >= 35 && jobs.size() == 1
                                    && awarded(helper, operator, "dfc_meltdown") && awarded(helper, operator, "icf_blast"),
                            "Loss of containment failed to schedule exactly one blast or missed the DFC challenges");
                    helper.succeed();
                } finally {
                    if (concurrentJob[0] != null) service.cancel(concurrentJob[0]);
                    for (var job : jobs) service.cancel(job.id());
                    operator.discard();
                }
                return;
            }
            if (facility.core.status() == DarkFusionBlockEntity.Status.UNSTABLE) {
                helper.assertTrue(facility.core.lastGenerated() == 0 && !awarded(helper, operator, "dfc_meltdown"),
                        "Uncontained beam generated usable power or awarded failure before the core was destroyed");
                if (++unstableTicks[0] == 1) {
                    concurrentJob[0] = service.enqueueScenario(level, RefStrings.resourceLocation("test/dfc_nuclear_deferral"),
                            center.above(220), 64, true, false, true, false, -1, false, false, false);
                }
                if (unstableTicks[0] == 35) {
                    try {
                        helper.assertTrue(service.hasActiveNuclearBlastNear(level, center, 300)
                                        && service.jobs().stream().noneMatch(job -> center.equals(job.center()))
                                        && !awarded(helper, operator, "icf_blast"),
                                "DFC scheduled an overlapping blast or announced Hot Mess before deferral ended");
                        if (ModClothConfig.get().enableRadiation && ModClothConfig.get().enableChunkRads) {
                            helper.assertTrue(ChunkRadiationManager.getRadiation(level, center.getX(), center.getY(), center.getZ())
                                            > initialRadiation,
                                    "Suppressed containment failure did not add local radiation");
                        }
                    } finally {
                        service.cancel(concurrentJob[0]);
                    }
                }
            }
            receiver.extractEnergy(PEAK, false);
            emitter.receiveEnergy(EMITTER_SUSTAIN, false);
            stabilizer.receiveEnergy(STABILIZER_SUSTAIN, false);
        });
    }

    @GameTest(template = "fusion_facility", batch = "dark_fusion_failure", timeoutTicks = 60)
    public static void dryLiveReceiverMeltsWithoutAwardingContainmentFailure(GameTestHelper helper) {
        var facility = build(helper, new BlockPos(24, 2, 24));
        var operator = player(helper, facility);
        installInserts(helper, facility, operator);
        fill(helper, fluidPort(facility.injector), ModFluids.DEUTERIUM.getSource(), 2_000);
        fill(helper, fluidPort(facility.injector), ModFluids.TRITIUM.getSource(), 2_000);
        fill(helper, fluidPort(facility.emitter), ModFluids.CRYOGEL.getSource(), 2_000);
        fill(helper, fluidPort(facility.receiver), ModFluids.CRYOGEL.getSource(), 20);
        var emitter = input(facility.emitter);
        var stabilizer = input(facility.stabilizer);
        var receiver = output(facility.receiver);
        emitter.receiveEnergy(EMITTER_START, false);
        stabilizer.receiveEnergy(STABILIZER_START, false);
        helper.assertTrue(operator.containerMenu.clickMenuButton(operator, 0), "Could not arm the cooling failure fixture");
        moveAboveDfc(operator, facility.core, 14);

        boolean[] firstPulse = {false};
        helper.onEachTick(() -> {
            if (!firstPulse[0]) {
                if (facility.core.lastGenerated() != PEAK) return;
                helper.assertTrue(facility.receiver.tankFill(0) == 0 && receiver.extractEnergy(PEAK, false) == PEAK,
                        "A receiver with exactly one tick of cryogel did not convert the paid ignition pulse");
                emitter.receiveEnergy(EMITTER_SUSTAIN, false);
                stabilizer.receiveEnergy(STABILIZER_SUSTAIN, false);
                firstPulse[0] = true;
                return;
            }
            helper.assertTrue(facility.receiver.isRemoved()
                            && helper.getLevel().getBlockState(facility.receiver.getBlockPos()).is(Blocks.LAVA)
                            && !facility.core.isRemoved() && facility.core.lastGenerated() == 0
                            && facility.installedEnergy() == EMITTER_SUSTAIN + STABILIZER_SUSTAIN
                            && facility.totalFuel() == 3_980 && facility.emitter.tankFill(0) == 1_980
                            && !awarded(helper, operator, "dfc_meltdown") && !awarded(helper, operator, "icf_blast"),
                    "A dry powered receiver failed to melt, paid for unusable output, or awarded a core explosion");
            operator.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "fusion_facility", batch = "dark_fusion_energy", timeoutTicks = 1_420)
    public static void torusChargesRealWiresAndTheReceiverKeepsTheReactorAtPeakForOneMinute(GameTestHelper helper) {
        var level = helper.getLevel();
        var torusPos = FusionFacilityGameTests.CORE;
        var torus = FusionFacilityGameTests.buildTorus(helper, torusPos);
        var klystron = FusionFacilityGameTests.buildKlystron(helper, FusionFacilityGameTests.KLY, Direction.NORTH);
        var mhdPos = torusPos.east(14);
        var mhd = FusionMhdtGameTests.build(helper, mhdPos, Direction.EAST);
        FusionFacilityGameTests.cool(helper, torus);
        fill(helper, mhd.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new),
                ModFluids.PERFLUOROMETHYL_COLD.getSource(), 4_000);
        var center = new BlockPos(50, 1, 41);
        var facility = build(helper, center);
        var operator = player(helper, facility);
        var observer = CompatibilityGameTests.makeHeadlessPlayer(helper, facility.core.getBlockPos().above(16));
        installInserts(helper, facility, operator);
        loadFuel(helper, facility, 32_000, 32_000);

        // East-facing converter has an outward side at +4 east/+4 south.
        var mhdWire = helper.absolutePos(mhdPos.east(4).south(4));
        var bus = raiseWire(helper, mhdWire);
        for (var port : new DarkFusionBlockEntity[] {facility.emitter, facility.stabilizer, facility.receiver}) {
            connectAtHeight(helper, bus, raiseWire(helper, port.getBlockPos().above()));
        }
        var sinkPos = center.east(7).south(2);
        helper.setBlock(sinkPos, ModBlocks.MACHINE_BATTERY_DINEUTRONIUM.get());
        var sink = (MachineBatteryBlockEntity) helper.getBlockEntity(sinkPos);
        sink.modeOnNoSignal = 1;
        connectAtHeight(helper, bus, raiseWire(helper, sink.getBlockPos().above()));
        EnergyNetworkManager.get(level).rebuildAllNetworks();

        class Run {
            private boolean fusionStarted;
            private long chargingTime;
            private int pulses;
            private long extracted;
            private long baseline;
            private boolean armed;
            private final IEnergyProvider receiver = output(facility.receiver);

            void beginCharging() {
                FusionFacilityGameTests.fuel(helper, torus, "do");
                FusionFacilityGameTests.ignite(helper, klystron, 250_000, 25_000_000, 150_000);
                chargingTime = level.getGameTime();
                fusionStarted = true;
            }

            void eachTick() {
                if (!fusionStarted) return;
                if (!armed) {
                    helper.assertTrue(facility.core.lastGenerated() == 0 && !awarded(helper, operator, "dfc"),
                            "An unarmed DFC generated power or awarded a challenge");
                    if (facility.emitter.getEnergyStored() != EMITTER_START || facility.stabilizer.getEnergyStored() != STABILIZER_START) {
                        helper.assertTrue(level.getGameTime() - chargingTime < 100,
                                "Physical MHD could not charge DFC startup buffers: emitter=" + facility.emitter.getEnergyStored()
                                        + ", stabilizer=" + facility.stabilizer.getEnergyStored()
                                        + ", MHD=" + mhd.getEnergyStored());
                        return;
                    }
                    helper.assertTrue(level.getGameTime() - chargingTime >= 20 && mhd.getTanks()[1].getFill() > 0,
                            "DFC charged faster than the 20-trillion-FE/t upstream or bypassed real conversion");
                    mhd.setRecoveryPaused(true);
                    torus.setRecoveryPaused(true);
                    klystron.setOutputTarget(0);
                    level.removeBlock(mhdWire, false);
                    baseline = facility.installedEnergy() + sink.getEnergyStored();
                    armed = true;
                    helper.assertTrue(operator.containerMenu.clickMenuButton(operator, 0),
                            "Survival menu could not arm a fully charged DFC");
                    moveAboveDfc(operator, facility.core, 14);
                    return;
                }

                helper.assertTrue(facility.core.lastGenerated() == PEAK,
                        "The self-fed DFC missed peak generation at pulse " + (pulses + 1)
                                + ": gross=" + facility.core.lastGenerated()
                                + ", stored=" + facility.installedEnergy());
                pulses++;
                extracted += receiver.extractEnergy(PEAK, false);
                long runningCost = (pulses - 1) * (EMITTER_SUSTAIN + STABILIZER_SUSTAIN);
                long expected = baseline + pulses * PEAK - (EMITTER_START + STABILIZER_START) - runningCost;
                helper.assertTrue(facility.installedEnergy() + sink.getEnergyStored() + extracted == expected,
                        "Native output/input accounting lost or duplicated FE at pulse " + pulses);
                helper.assertTrue(awarded(helper, operator, "dfc") && !awarded(helper, observer, "dfc"),
                        "Real generated power unlocked DFC ignition for the wrong player");
                helper.assertTrue(awarded(helper, operator, "dfc_peak") == (pulses == PEAK_TICKS)
                                && !awarded(helper, observer, "dfc_peak"),
                        "Sustained peak challenge awarded at the wrong tick or to the wrong player");
                if (pulses == PEAK_TICKS) {
                    helper.assertTrue(sink.getEnergyStored() > 0
                                    && facility.totalFuel() == 64_000 - 20 * PEAK_TICKS
                                    && facility.emitter.tankFill(0) == 32_000 - 20 * PEAK_TICKS
                                    && facility.receiver.tankFill(0) == 32_000 - 20 * PEAK_TICKS
                                    && facility.stabilizer.getInventory().getStackInSlot(0).getDamageValue() == 100 * PEAK_TICKS,
                            "Wired output, fuel, cryogel, or lens wear changed during sustained generation");
                    moveAboveDfc(operator, facility.core, 6);
                    helper.assertTrue(operator.containerMenu.clickMenuButton(operator, 0), "Operator could not stop the DFC");
                    MainRegistry.LOGGER.info("HBM_DFC_WIRED_POWER_PASS startup={} sustain={} grossPerTick={} peakTicks={} nativeExtracted={}",
                            EMITTER_START + STABILIZER_START, EMITTER_SUSTAIN + STABILIZER_SUSTAIN, PEAK, pulses, extracted);
                    observer.discard();
                    operator.discard();
                    helper.succeed();
                }
            }
        }
        var run = new Run();
        helper.runAfterDelay(37, run::beginCharging);
        helper.onEachTick(run::eachTick);
    }

    private static BlockPos raiseWire(GameTestHelper helper, BlockPos start) {
        var top = new BlockPos(start.getX(), helper.absolutePos(new BlockPos(0, WIRE_HEIGHT, 0)).getY(), start.getZ());
        for (int y = start.getY(); y <= top.getY(); y++) wire(helper, new BlockPos(start.getX(), y, start.getZ()));
        return top;
    }

    private static void connectAtHeight(GameTestHelper helper, BlockPos from, BlockPos to) {
        for (int x = Math.min(from.getX(), to.getX()); x <= Math.max(from.getX(), to.getX()); x++) {
            wire(helper, new BlockPos(x, from.getY(), from.getZ()));
        }
        for (int z = Math.min(from.getZ(), to.getZ()); z <= Math.max(from.getZ(), to.getZ()); z++) {
            wire(helper, new BlockPos(to.getX(), from.getY(), z));
        }
    }

    private static void wire(GameTestHelper helper, BlockPos pos) {
        var level = helper.getLevel();
        var state = level.getBlockState(pos);
        var wire = ModBlocks.WIRE_COATED.get();
        helper.assertTrue(state.isAir() || state.is(wire), "Fixture crossed a real machine wall at " + pos);
        if (state.isAir()) level.setBlockAndUpdate(pos, wire.defaultBlockState());
    }
}
