package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineFelBlock;
import com.hbm_m.blockentity.crates.TungstenCrateBlockEntity;
import com.hbm_m.blockentity.machines.AnvilBlockEntity;
import com.hbm_m.blockentity.machines.MachineFelBlockEntity;
import com.hbm_m.inventory.menu.TungstenCrateMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.SilexWavelength;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class TungstenBeamGameTests {
    private static final BlockPos FEL = new BlockPos(1, 1, 1);
    private static final BlockPos TARGET = FEL.east(4).above();
    private static final int GAMMA_HE = (int) SilexWavelength.GAMMA.energyPerTick();
    private static final int PULSES = (TungstenCrateBlockEntity.YHARONITE_EXPOSURE + GAMMA_HE - 1) / GAMMA_HE;

    private TungstenBeamGameTests() {}

    record Rig(MachineFelBlockEntity emitter, TungstenCrateBlockEntity crate) {}

    private static Rig place(GameTestHelper h) {
        h.setBlock(FEL, ModBlocks.FEL.get().defaultBlockState().setValue(MachineFelBlock.FACING, Direction.EAST));
        h.setBlock(TARGET, ModBlocks.CRATE_TUNGSTEN.get());
        var emitter = (MachineFelBlockEntity) h.getBlockEntity(FEL);
        var crate = (TungstenCrateBlockEntity) h.getBlockEntity(TARGET);
        emitter.getInventory().setStackInSlot(1, new ItemStack(ModItems.LASER_CRYSTAL_DNT.get()));
        emitter.setOn(true);
        return new Rig(emitter, crate);
    }

    private static void ticks(MachineFelBlockEntity emitter, int n) {
        for (int i = 0; i < n; i++) MachineFelBlockEntity.tick(emitter.getLevel(), emitter.getBlockPos(), emitter.getBlockState(), emitter);
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "tungsten_beam")
    public static void paidGammaBeamMakesExactYharoniteAndFauPlate(GameTestHelper h) {
        var rig = place(h);
        var power = rig.emitter.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(TARGET.south()));
        try {
            var inv = player.getInventory();
            var storage = rig.crate.getItemHandler();
            inv.setItem(9, new ItemStack(ModItems.BILLET_POLONIUM.get(), 3));
            var crateMenu = new TungstenCrateMenu(1, inv, rig.crate);
            crateMenu.quickMoveStack(player, rig.crate.getSlotCount());
            h.assertTrue(inv.getItem(9).isEmpty() && storage.getStackInSlot(0).is(ModItems.BILLET_POLONIUM.get()),
                    "Ordinary crate menu rejected the legacy material");
            storage.setStackInSlot(8, new ItemStack(ModItems.BILLET_POLONIUM.get(), 2));
            storage.setStackInSlot(15, new ItemStack(Items.IRON_INGOT));
            int finite = PULSES * GAMMA_HE - 1;
            h.assertTrue(power.receiveEnergy(finite, true) == finite && rig.emitter.getEnergyStored() == 0
                            && power.receiveEnergy(finite, false) == finite,
                    "Real FEL Forge Energy simulation or committed receive disagreed");
            ticks(rig.emitter, 50);
            h.assertTrue(crateMenu.getBeamExposure() == 50 * GAMMA_HE && rig.emitter.getDistance() == 4
                            && !rig.emitter.getMissingValidSilex(), "The aligned crate did not terminate and absorb the gamma beam");
            var snapshot = rig.crate.saveWithoutMetadata();
            var portable = new ItemStack(ModItems.CRATE_TUNGSTEN.get());
            rig.crate.saveToItem(portable);
            var itemState = portable.getTagElement("BlockEntityTag");
            h.assertTrue(itemState != null && !itemState.contains("hbm_fel_exposure") && !itemState.contains("hbm_fel_polonium_batch"),
                    "Portable crate retained the paid exposure of its old installation");
            h.setBlock(TARGET, Blocks.AIR);
            h.setBlock(TARGET, ModBlocks.CRATE_TUNGSTEN.get());
            var restored = (TungstenCrateBlockEntity) h.getBlockEntity(TARGET);
            restored.load(snapshot);
            h.assertTrue(restored.getBeamExposure() == 50 * GAMMA_HE, "Valid batch disappeared on block reload");
            ticks(rig.emitter, PULSES - 49);
            h.assertTrue(rig.emitter.getEnergyStored() == GAMMA_HE - 1L
                            && restored.getBeamExposure() == (PULSES - 1) * GAMMA_HE
                            && restored.getItemHandler().getStackInSlot(0).is(ModItems.BILLET_POLONIUM.get()),
                    "A one-FE-short source completed the invoice or advanced the crate");
            h.assertTrue(power.receiveEnergy(1, false) == 1, "Cannot supply the final FE");
            ticks(rig.emitter, 1);
            var slots = restored.getItemHandler();
            h.assertTrue(rig.emitter.getEnergyStored() == 0 && restored.getBeamExposure() == 0
                            && slots.getStackInSlot(0).is(ModItems.BILLET_YHARONITE.get()) && slots.getStackInSlot(0).getCount() == 3
                            && slots.getStackInSlot(8).is(ModItems.BILLET_YHARONITE.get()) && slots.getStackInSlot(8).getCount() == 2
                            && slots.getStackInSlot(15).is(Items.IRON_INGOT),
                    "The paid batch duplicated material, changed unrelated slots or lost polonium");
            ticks(rig.emitter, 3);
            h.assertTrue(slots.getStackInSlot(0).getCount() == 3 && restored.getBeamExposure() == 0, "Unpaid replay on finished slots");
            var anvilPos = TARGET.south(2).below();
            h.setBlock(anvilPos, ModBlocks.ANVIL_SCHRABIDATE.get());
            var anvil = (AnvilBlockEntity) h.getBlockEntity(anvilPos);
            inv.setItem(0, new ItemStack(ModItems.getIngot(ModIngots.METEORITE_FORGED).get(), 4));
            inv.setItem(1, new ItemStack(ModItems.getIngot(ModIngots.DESH).get()));
            inv.setItem(2, slots.extractItem(0, 1, false));
            anvil.setSelectedRecipeId(ResourceLocation.fromNamespaceAndPath("hbm_m", "anvil/fusion/craft_plate_armor_fau"));
            h.assertTrue(anvil.craft(player, false) && inv.items.stream().anyMatch(s -> s.is(ModItems.PLATE_ARMOR_FAU.get())),
                    "Earned billet did not satisfy the actual tier-six FAU anvil recipe");
        } finally {
            player.discard();
        }
        MainRegistry.LOGGER.info("HBM_TUNGSTEN_BEAM_PASS exactFiniteFE=true paidGamma=true restoredBatch=true portableReset=true fauPlate=true");
        h.succeed();
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "tungsten_beam_edges")
    public static void tungstenCrateRequiresTraceAndRetainsOnlyTheSameBatch(GameTestHelper h) {
        var rig = place(h);
        var crate = rig.crate;
        var storage = crate.getItemHandler();
        storage.setStackInSlot(0, new ItemStack(ModItems.BILLET_POLONIUM.get(), 2));
        rig.emitter.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(GAMMA_HE * 20, false);
        rig.emitter.getInventory().setStackInSlot(1, new ItemStack(ModItems.LASER_CRYSTAL_BISMUTH.get()));
        ticks(rig.emitter, 1);
        h.assertTrue(crate.getBeamExposure() == 0 && rig.emitter.getDistance() == 4, "A visible FEL pulse affected or crossed the crate");
        rig.emitter.getInventory().setStackInSlot(1, new ItemStack(ModItems.LASER_CRYSTAL_DNT.get()));
        var barrier = FEL.east(3).above();
        h.setBlock(barrier, Blocks.BEDROCK);
        ticks(rig.emitter, 1);
        crate.acceptPaidFelPulse(rig.emitter);
        h.assertTrue(crate.getBeamExposure() == 0 && rig.emitter.getDistance() == 3, "Beam crossed a solid block or accepted an unpaid call");
        h.setBlock(barrier, Blocks.AIR);
        ticks(rig.emitter, 3);
        h.assertTrue(crate.getBeamExposure() == 3 * GAMMA_HE, "Aligned uninterrupted FEL failed to deposit paid exposure");
        var stale = crate.saveWithoutMetadata();
        storage.extractItem(0, 1, false);
        h.assertTrue(crate.getBeamExposure() == 0, "Changing feed retained old batch credit");
        stale.getCompound("inventory").getList("Items", 10).getCompound(0).putByte("Count", (byte) 1);
        crate.load(stale);
        h.assertTrue(crate.getBeamExposure() == 0 && storage.getStackInSlot(0).getCount() == 1,
                "Mismatched saved bill revived discarded exposure");
        ticks(rig.emitter, 1);
        h.assertTrue(crate.getBeamExposure() == GAMMA_HE, "New batch did not start at one paid pulse");
        MainRegistry.LOGGER.info("HBM_TUNGSTEN_BEAM_EDGES_PASS darkAndVisibleRejected=true opaqueBlocked=true invalidBatchCleared=true");
        h.succeed();
    }
}
