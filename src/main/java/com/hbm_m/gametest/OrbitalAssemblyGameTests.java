package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.SatDockBlockEntity;
import com.hbm_m.blockentity.machines.SoyuzLauncherBlockEntity;
import com.hbm_m.entity.missile.SoyuzEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ISatChip;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.satellite.SatelliteManager;
import com.hbm_m.satellite.SatelliteScience;
import com.hbm_m.server.soyuz.SoyuzFlightSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("hbm_m_orbital_assembly")
@PrefixGameTestTemplate(false)
public final class OrbitalAssemblyGameTests {
    private OrbitalAssemblyGameTests() {}

    @GameTest(template = "empty", batch = "orbital_assembly", timeoutTicks = 3800)
    public static void soyuzPayloadsAssembleAndReturnCircuits(GameTestHelper h) {
        var level = h.getLevel();
        var manager = SatelliteManager.get(level);
        int frequency = 89_100;
        Item module = ModItems.SAT_SCIENCE_ASSEMBLER.get();
        Item kit = ModItems.ORBITAL_ASSEMBLY_CRYSTAL_CIRCUIT.get();
        checkRecipe(h, "satellite_science_assembler", module);
        checkRecipe(h, "orbital_assembly_crystal_circuit", kit);

        BlockPos launcherPos = new BlockPos(0, 1, 0);
        h.setBlock(launcherPos, ModBlocks.SOYUZ_LAUNCHER.get());
        var launcher = (SoyuzLauncherBlockEntity) h.getBlockEntity(launcherPos);
        launcher.getInventory().setStackInSlot(SoyuzLauncherBlockEntity.SLOT_SATELLITE, tuned(kit, frequency));
        h.assertTrue(launcher.satellite() == 1, "Kit was eligible without a science probe");
        launch(h, launcher, ModItems.SAT_SCIENCE.get(), frequency);
        h.assertTrue(manager.getSatFromFreq(frequency) instanceof SatelliteScience,
                "Soyuz failed to deploy the science probe");
        SatelliteScience science = (SatelliteScience) manager.getSatFromFreq(frequency);
        h.assertFalse(manager.canOrbit(frequency, ModItems.SAT_MAPPER.get()),
                "Science frequency accepted an unrelated satellite");

        UUID firstKit = launch(h, launcher, kit, frequency);
        h.assertFalse(science.hasCircuitReady(level), "Kit assembled with zero installed modules");
        launch(h, launcher, module, frequency);
        launch(h, launcher, module, frequency);
        launch(h, launcher, kit, frequency);
        h.assertFalse(science.hasCircuitReady(level), "New orbital work completed immediately");

        SatelliteManager reloaded = SatelliteManager.load(manager.save(new CompoundTag()));
        h.assertTrue(reloaded.orbit(level, frequency, kit, firstKit, 0, 600, 0)
                        == SatelliteManager.OrbitResult.ALREADY_ORBITED,
                "Reload allowed an already-delivered kit to be submitted again");

        BlockPos dockPos = new BlockPos(1, 1, 0);
        h.setBlock(dockPos, ModBlocks.SAT_DOCK.get());
        SatDockBlockEntity dock = (SatDockBlockEntity) h.getBlockEntity(dockPos);
        dock.getInventory().setStackInSlot(SatDockBlockEntity.SLOT_CHIP, tuned(ModItems.SAT_CHIP.get(), frequency));
        for (int slot = SatDockBlockEntity.OUTPUT_START; slot <= SatDockBlockEntity.OUTPUT_END; slot++) {
            dock.getInventory().setStackInSlot(slot, new ItemStack(Items.STONE, 64));
        }

        int duration = SatelliteScience.WORK_PER_CIRCUIT / 2;
        h.runAfterDelay(duration - 1, () ->
                h.assertFalse(science.hasCircuitReady(level), "Circuit completed earlier than 1800 ticks"));
        h.runAfterDelay(duration, () -> {
            h.assertTrue(science.hasCircuitReady(level), "Two assemblers did not finish at 1800 ticks");
            var restored = (SatelliteScience) SatelliteManager.load(manager.save(new CompoundTag()))
                    .getSatFromFreq(frequency);
            h.assertTrue(restored.hasCircuitReady(level), "Saved orbital state lost the finished circuit");
            h.assertFalse(SatDockBlockEntity.tryDelivery(level, dock), "Full dock accepted orbital output");
            h.assertTrue(science.hasCircuitReady(level), "Full dock consumed the circuit");
            int slot = SatDockBlockEntity.OUTPUT_START;
            dock.getInventory().setStackInSlot(slot, ItemStack.EMPTY);
            h.assertTrue(SatDockBlockEntity.tryDelivery(level, dock), "Dock did not receive the circuit");
            var circuit = dock.getInventory().getStackInSlot(slot);
            h.assertTrue(circuit.is(ModItems.CRYSTAL_CIRCUIT.get()) && circuit.getCount() == 1,
                    "One kit did not deliver exactly one Crystal Circuit");
            h.assertFalse(SatDockBlockEntity.tryDelivery(level, dock), "Second kit skipped its assembly timer");
            h.assertFalse(science.hasCircuitReady(level), "Collection left the preceding output claimable");
            h.assertTrue(science.status(level).getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents status
                            && status.getKey().equals("message.hbm_m.satellite.assembly_working")
                            && status.getArgs()[1].equals(1),
                    "First delivery did not leave exactly one kit processing");
            h.runAfterDelay(duration + 20, () -> {
                var delivered = dock.getInventory().getStackInSlot(slot);
                h.assertTrue(delivered.is(ModItems.CRYSTAL_CIRCUIT.get()) && delivered.getCount() == 2,
                        "The dock ticker did not deliver the second kit automatically");
                h.assertFalse(SatDockBlockEntity.tryDelivery(level, dock), "An empty queue yielded cargo");
                manager.remove(frequency);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "satellite_research", timeoutTicks = 80)
    public static void probeRecordsOrbitalDataAfterRelayWork(GameTestHelper h) {
        var level = h.getLevel();
        var manager = SatelliteManager.get(level);
        int frequency = 89_101;
        Item relay = ModItems.SAT_SCIENCE_SENSOR.get();
        checkRecipe(h, "satellite_science_sensor", relay);
        checkRecipe(h, "satellite_data_disk", ModItems.DISK_EMPTY.get());
        h.assertFalse(manager.canOrbit(frequency, relay), "A relay cannot establish its own satellite");
        h.assertTrue(manager.orbit(level, frequency, ModItems.SAT_SCIENCE.get(), 0, 600, 0)
                        == SatelliteManager.OrbitResult.SUCCESS, "Science Probe did not orbit");
        SatelliteScience science = (SatelliteScience) manager.getSatFromFreq(frequency);
        ItemStack blank = new ItemStack(ModItems.DISK_EMPTY.get());
        h.assertTrue(science.recordData(level, blank).isEmpty(), "A fresh probe bypassed its flight-data timer");

        UUID delivery = UUID.randomUUID();
        h.assertTrue(manager.canOrbit(frequency, relay)
                        && manager.orbit(level, frequency, relay, delivery, 0, 600, 0)
                        == SatelliteManager.OrbitResult.SUCCESS,
                "The relay could not attach to the probe");
        CompoundTag state = new CompoundTag();
        science.writeToNBT(state);
        state.putInt("sensorProgress", SatelliteScience.SENSOR_WORK_PER_DISK - 2);
        long now = level.getServer().overworld().getGameTime();
        state.putLong("researchUpdatedAt", now);
        science.readFromNBT(state);

        var restored = SatelliteManager.load(manager.save(new CompoundTag()));
        h.assertTrue(restored.orbit(level, frequency, relay, delivery, 0, 600, 0)
                        == SatelliteManager.OrbitResult.ALREADY_ORBITED, "Reload accepted the same relay flight twice");
        h.runAfterDelay(1, () ->
                h.assertTrue(science.recordData(level, blank).isEmpty(), "Relay finished before the final unit of work"));
        h.runAfterDelay(2, () -> {
            h.assertTrue(science.recordData(level, new ItemStack(Items.PAPER)).isEmpty(),
                    "Probe accepted a non-disk input");
            h.assertTrue(science.recordData(level, blank).is(ModItems.DISK_ORBIT_DATA.get()),
                    "Completed research did not record orbital data");
            h.assertTrue(science.recordData(level, blank).isEmpty(), "One batch of orbital data was recorded twice");
            science.writeToNBT(state);
            state.putLong("nextFlightDataAt", level.getServer().overworld().getGameTime());
            science.readFromNBT(state);
            h.assertTrue(science.recordData(level, blank).is(ModItems.DISK_FLIGHT_DATA.get()),
                    "Flight data did not record after its cooldown");
            h.assertTrue(science.recordData(level, blank).isEmpty(), "Recording flight data did not restart the cooldown");
            manager.remove(frequency);
            h.succeed();
        });
    }

    private static UUID launch(GameTestHelper h, SoyuzLauncherBlockEntity launcher, Item payload, int frequency) {
        var level = h.getLevel();
        var inventory = launcher.getInventory();
        inventory.setStackInSlot(SoyuzLauncherBlockEntity.SLOT_ROCKET, new ItemStack(SoyuzLauncherBlockEntity.rocketItem()));
        inventory.setStackInSlot(SoyuzLauncherBlockEntity.SLOT_SATELLITE, tuned(payload, frequency));
        launcher.setEnergyStored(launcher.getPowerRequired());
        int fuel = launcher.getFuelRequired();
        launcher.getTanks()[0].fillMb(ModFluids.KEROSENE.getSource(), fuel);
        launcher.getTanks()[1].fillMb(ModFluids.OXYGEN.getSource(), fuel);
        launcher.startCountdown();
        h.assertTrue(launcher.isStarting(), "Soyuz rejected a valid orbital assembly payload");
        CompoundTag ready = launcher.saveWithoutMetadata();
        ready.putInt("soyuz_countdown", 0);
        launcher.load(ready);
        var pos = launcher.getBlockPos();
        SoyuzLauncherBlockEntity.serverTick(level, pos, launcher.getBlockState(), launcher);
        var rockets = level.getEntitiesOfClass(SoyuzEntity.class, new AABB(pos).inflate(2));
        h.assertTrue(rockets.size() == 1 && launcher.getEnergyStored() == 0
                        && inventory.getStackInSlot(SoyuzLauncherBlockEntity.SLOT_SATELLITE).isEmpty()
                        && launcher.getTanks()[0].isEmpty() && launcher.getTanks()[1].isEmpty(),
                "Soyuz did not spend one payload and its launch resources");
        SoyuzEntity rocket = rockets.get(0);
        UUID flightId = rocket.getUUID();
        rocket.setPos(rocket.getX(), 601, rocket.getZ());
        rocket.tick();
        var flight = SoyuzFlightSavedData.get(level.getServer()).find(flightId).orElseThrow();
        h.assertTrue(flight.phase() == SoyuzFlightSavedData.Phase.COMPLETE, "Orbital delivery failed to complete");
        return flightId;
    }

    private static ItemStack tuned(Item item, int frequency) {
        ItemStack stack = new ItemStack(item);
        ISatChip.setFreqS(stack, frequency);
        return stack;
    }

    private static void checkRecipe(GameTestHelper h, String path, Item output) {
        var level = h.getLevel();
        var recipe = level.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm_m", path)).orElseThrow();
        h.assertTrue(recipe instanceof AssemblerRecipe && recipe.getResultItem(level.registryAccess()).is(output),
                "Missing assembler recipe for " + path);
        h.assertTrue(recipe.getIngredients().stream().allMatch(ingredient -> ingredient.getItems().length > 0),
                "Orbital payload recipe has an unresolved ingredient");
    }
}
