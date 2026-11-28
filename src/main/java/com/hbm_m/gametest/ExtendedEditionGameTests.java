package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.entity.doors.DoorDecl;
import com.hbm_m.blockentity.machines.MachineRbmkConsoleBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKBoilerBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlBlockEntity;
import com.hbm_m.creativetabs.MissileTab;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.missile.CustomMissileData;
import com.hbm_m.network.RBMKConsoleControlPacket;
import com.hbm_m.sound.ModSounds;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_extended")
@PrefixGameTestTemplate(false)
public final class ExtendedEditionGameTests {
    @GameTest(template = "silex_beam", batch = "extended_edition")
    public static void leviathanAssemblyPaysExtendedEditionBills(GameTestHelper h) {
        var tungsten = stack(ingot(ModIngots.TUNGSTEN), 1);
        var titanium = stack(ingot(ModIngots.TITANIUM), 1);
        var titaniumPlate = stack(ModItems.PLATE_TITANIUM.get(), 1);
        var blades = WatzProgressionGameTests.craft(h, "steam_facility/leviathan_tungsten_blades", List.of(
                tungsten, titaniumPlate, ItemStack.EMPTY,
                titanium, titaniumPlate, ItemStack.EMPTY,
                titanium, tungsten, ItemStack.EMPTY));
        h.assertTrue(blades.is(ModItems.BLADE_TUNGSTEN.get()) && blades.getCount() == 2, "Extended blade recipe changed yield");
        var rotor = WatzProgressionGameTests.craft(h, "steam_facility/leviathan_tungsten_turbine", List.of(
                blades, blades, blades, blades, stack(ingot(ModIngots.DURA_STEEL), 1), blades, blades, blades, blades));
        var iron = stack(ModItems.PLATE_CAST_IRON.get(), 1);
        var beryllium = new ItemStack(ModBlocks.getIngotBlock(ModIngots.BERYLLIUM).get());
        var flywheel = WatzProgressionGameTests.craft(h, "steam_facility/leviathan_beryllium_flywheel", List.of(
                iron, beryllium, iron, beryllium, stack(ModItems.PIPE_DURA_STEEL.get(), 1), beryllium, iron, beryllium, iron));
        var generator = WatzProgressionGameTests.assemble(h, "steam_facility/leviathan_generator_body", List.of(
                stack(ModItems.COIL_GOLD.get(), 6), stack(ModItems.COIL_GOLD_TORUS.get(), 3), stack(ingot(ModIngots.STEEL), 6)));
        for (var alloy : List.of(ModIngots.TCALLOY, ModIngots.CDALLOY)) {
            var leviathan = WatzProgressionGameTests.assemble(h, "steam_facility/leviathan", List.of(
                    generator.copyWithCount(6), stack(ModItems.PLATE_WELDED_STEEL.get(), 16), titaniumPlate.copyWithCount(12),
                    stack(ingot(alloy), 16), rotor.copyWithCount(5), stack(ModItems.TURBINE_TITANIUM.get(), 3), flywheel,
                    stack(ModItems.WIRE_DENSE_GOLD.get(), 48), stack(ModItems.PIPE_DURA_STEEL.get(), 16), stack(ModItems.PIPE_STEEL.get(), 16)));
            h.assertTrue(leviathan.is(ModItems.MACHINE_CHUNGUS.get()) && leviathan.getCount() == 1 && !leviathan.hasTag(),
                    "Paid assembly did not output the existing clean Leviathan item");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "extended_edition")
    public static void siloHatchesUseDedicatedOneShotRecordings(GameTestHelper h) throws Exception {
        for (var hatch : List.of(DoorDecl.SILO_HATCH, DoorDecl.SILO_HATCH_LARGE)) {
            h.assertTrue(hatch.getOpenSoundStart() == ModSounds.SILO_HATCH_OPEN.get()
                    && hatch.getCloseSoundStart() == ModSounds.SILO_HATCH_CLOSE.get(), "Silo uses the wrong directional start audio");
            h.assertTrue(hatch.getOpenSoundLoop() == null && hatch.getCloseSoundLoop() == null
                    && hatch.getOpenSoundEnd() == null && hatch.getCloseSoundEnd() == null, "A whole-door recording loops or adds an unrelated impact");
        }
        assertRecording(h, "siloopen", "0d9817955d7368368d708ba21043578a7f5907aae5dbe932c6b3e9edb98a279d");
        assertRecording(h, "siloclose", "d02570a86fbc6f10c48bd53be5df98eb637a1dd7edd13e2c40e26d4f1c228142");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "extended_edition")
    public static void namedCreativeMissileUsesTheExistingModularRegistry(GameTestHelper h) {
        var entries = new java.util.ArrayList<ItemStack>();
        MissileTab.appendExtraItems(entries::add);
        var preset = entries.stream().filter(s -> "Uncle Kim".equals(s.getHoverName().getString())).findFirst().orElseThrow();
        var data = CustomMissileData.fromStack(preset).orElseThrow();
        h.assertTrue(preset.is(ModItems.MISSILE_CUSTOM.get()) && data.resolve().valid(), "Extended preset does not validate with the live parts registry: " + data.resolve().status());
        h.succeed();
    }

    @GameTest(template = "empty", batch = "extended_edition")
    public static void consoleCyclesOnlySelectedEmptyBoilers(GameTestHelper h) {
        var origin = new BlockPos(1, 1, 1);
        var consolePos = origin.south();
        h.setBlock(origin, ModBlocks.RBMK_BOILER.get());
        h.setBlock(origin.east(), ModBlocks.RBMK_BOILER.get());
        h.setBlock(origin.east(2), ModBlocks.RBMK_CONTROL.get());
        h.setBlock(consolePos, ModBlocks.RBMK_CONSOLE.get());
        var console = (MachineRbmkConsoleBlockEntity) h.getBlockEntity(consolePos);
        console.reactorOrigin = h.absolutePos(origin);
        var empty = (RBMKBoilerBlockEntity) h.getBlockEntity(origin);
        var full = (RBMKBoilerBlockEntity) h.getBlockEntity(origin.east());
        var control = (RBMKControlBlockEntity) h.getBlockEntity(origin.east(2));
        var steam = ModFluids.STEAM.getSource();
        h.assertTrue(full.steamTank.fillMb(steam, 250) == 250, "Could not fill the selected output fixture");
        short color = control.color;
        console.handleControl(h.getLevel(), RBMKConsoleControlPacket.ACTION_CYCLE_STEAM_GRADE, 0, 0,
                new int[] {0, 0, 1, 2, -1, MachineRbmkConsoleBlockEntity.AREA});
        h.assertTrue(empty.steamGrade == 1 && empty.steamTank.getTankType() == ModFluids.HOTSTEAM.getSource(),
                "An empty selected boiler did not cycle exactly once");
        h.assertTrue(full.steamGrade == 0 && full.steamTank.getStoredFluid() == steam && full.steamTank.getFill() == 250,
                "Console-grade command relabeled or drained retained steam");
        h.assertTrue(control.color == color, "A boiler command modified a control-rod group");
        console.handleControl(h.getLevel(), RBMKConsoleControlPacket.ACTION_ASSIGN_COLOR, 0, -1, new int[] {2});
        h.assertTrue(control.color == color, "Invalid group number could still change the control rod");
        h.succeed();
    }

    private static void assertRecording(GameTestHelper h, String name, String sha256) throws Exception {
        var path = "/assets/hbm_m/sounds/block/door/" + name + ".ogg";
        try (var audio = ExtendedEditionGameTests.class.getResourceAsStream(path)) {
            h.assertTrue(audio != null, "Missing Extended Edition recording: " + path);
            h.assertTrue(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(audio.readAllBytes())).equals(sha256),
                    "Silo recording no longer matches the credited source: " + path);
        }
    }

    private static Item ingot(ModIngots material) { return ModItems.getIngot(material).get(); }
    private static ItemStack stack(Item item, int count) { return new ItemStack(item, count); }
}
