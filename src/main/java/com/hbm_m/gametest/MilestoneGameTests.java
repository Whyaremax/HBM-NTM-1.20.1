package com.hbm_m.gametest;

import com.hbm_m.advancement.Milestones;
import com.hbm_m.advancement.GenerationStreak;
import com.hbm_m.advancement.ReactorPowerCredit;
import com.hbm_m.api.fluids.FluidNet;
import com.hbm_m.api.fluids.IFluidStandardSenderMK2;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnBlock;
import com.hbm_m.blockentity.bomb.DataDrivenBombBlockEntity;
import com.hbm_m.blockentity.machines.LaunchPadBaseBlockEntity;
import com.hbm_m.blockentity.machines.MachineGasCentrifugeBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamTurbineBlockEntity;
import com.hbm_m.blockentity.machines.ParticleAcceleratorBlockEntity;
import com.hbm_m.blockentity.machines.fusion.FusionTorusAssembly;
import com.hbm_m.blockentity.machines.fusion.MachineIterBlockEntity;
import com.hbm_m.blockentity.machines.pwr.PWRControllerBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKRodBlockEntity;
import com.hbm_m.bomb.BombDefinitionManager;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.entity.effect.EntityCloudFleija;
import com.hbm_m.entity.logic.EntityNukeExplosionMK3;
import com.hbm_m.entity.missile.MissileTier0;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.recipe.PseudoFluidType;
import com.hbm_m.server.missile.MissileFlightSavedData;
import java.util.List;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.FrameType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_milestones")
@PrefixGameTestTemplate(false)
public final class MilestoneGameTests {
    @GameTest(template = "empty", batch = "milestones")
    public static void actualIterGenerationAwardsOnlyItsOperator(GameTestHelper helper) {
        for (String name : List.of("soyuz", "pwr", "rbmk", "torus", "iter", "icf", "mass_destruction_missile",
                "gadget", "little_boy", "fat_man", "tsar_bomba", "ivy_mike", "n2_mine", "osha_disapproved", "unit_4",
                "folkvangr_field", "prototype", "fleija", "solinium", "balefire_bomb", "custom_nuke",
                "icf_sustained", "torus_peak", "iter_built", "overclock", "lhc", "icf_blast")) {
            var advancement = advancement(helper, name);
            helper.assertTrue(advancement != null && advancement.getDisplay() != null
                    && advancement.getDisplay().getFrame() == FrameType.CHALLENGE
                    && advancement.getCriteria().containsKey("completed"), "Missing purple advancement " + name);
        }

        var pos = new BlockPos(1, 1, 1);
        var worldPos = helper.absolutePos(pos);
        helper.setBlock(pos, ModBlocks.ITER.get());
        var iter = (MachineIterBlockEntity) helper.getBlockEntity(pos);
        var operator = CompatibilityGameTests.makeHeadlessPlayer(helper, worldPos.above());
        var observer = CompatibilityGameTests.makeHeadlessPlayer(helper, worldPos.above(2));
        try {
            var hit = new BlockHitResult(Vec3.atCenterOf(worldPos), Direction.UP, worldPos, false);
            helper.getBlockState(pos).use(helper.getLevel(), operator, InteractionHand.MAIN_HAND, hit);
            helper.assertTrue(!done(helper, operator, "iter"), "An unsuccessful start awarded ITER");
            iter.setEnergyStored(MachineIterBlockEntity.STARTUP_ENERGY);
            helper.getBlockState(pos).use(helper.getLevel(), operator, InteractionHand.MAIN_HAND, hit);
            helper.assertTrue(iter.isRunning() && !done(helper, operator, "iter"),
                    "ITER awarded before generating electricity");
            MachineIterBlockEntity.tick(helper.getLevel(), worldPos, helper.getBlockState(pos), iter);
            helper.assertTrue(iter.getEnergyStored() > 0 && done(helper, operator, "iter")
                    && !done(helper, observer, "iter"), "ITER credited the wrong player or missed real generation");
            helper.succeed();
        } finally {
            operator.discard();
            observer.discard();
        }
    }

    @GameTest(template = "fusion_facility", batch = "milestones_icf_blast")
    public static void vanillaBlastAwardsIcfDestructionButManualRemovalDoesNot(GameTestHelper helper) {
        var level = helper.getLevel();
        var vessel = IcfVesselGameTests.build(helper, IcfVesselGameTests.POS, Direction.NORTH);
        var core = vessel.getBlockPos();
        var operator = CompatibilityGameTests.makeHeadlessPlayer(helper, core.above(8));
        var igniter = CompatibilityGameTests.makeHeadlessPlayer(helper, core.above(10));
        try {
            Milestones.rememberOperator(vessel, operator);
            level.destroyBlock(core.east(8).above(3), true);
            helper.assertTrue(vessel.isRemoved() && !done(helper, operator, "icf_blast"),
                    "Breaking an assembled ICF by hand awarded its blast milestone");

            var rebuilt = IcfVesselGameTests.build(helper, IcfVesselGameTests.POS, Direction.NORTH);
            Milestones.rememberOperator(rebuilt, operator);
            var edge = Vec3.atCenterOf(core.east(8).above(3));
            level.explode(igniter, edge.x, edge.y, edge.z, 5F, Level.ExplosionInteraction.BLOCK);
            helper.assertTrue(rebuilt.isRemoved() && done(helper, igniter, "icf_blast")
                    && !done(helper, operator, "icf_blast"), "A real blast did not credit the player who destroyed the ICF");
            helper.succeed();
        } finally {
            operator.discard();
            igniter.discard();
        }
    }

    @GameTest(template = "fusion_facility", batch = "milestones_icf_blast")
    public static void queuedBombAwardsIcfDestructionWhenTheBlastActuallyHits(GameTestHelper helper) {
        var level = helper.getLevel();
        var vessel = IcfVesselGameTests.build(helper, IcfVesselGameTests.POS, Direction.NORTH);
        var core = vessel.getBlockPos();
        var blast = core.below();
        var operator = CompatibilityGameTests.makeHeadlessPlayer(helper, core.above(8));
        var igniter = CompatibilityGameTests.makeHeadlessPlayer(helper, core.above(10));
        var service = ExplosionService.get(level.getServer());
        var config = ModClothConfig.get();
        int priorMaxRadius = config.maxWeaponRadius;
        try {
            Milestones.rememberOperator(vessel, operator);
            config.maxWeaponRadius = 2;
            level.setBlockAndUpdate(blast, ModBlocks.NUKE_FLEIJA.get().defaultBlockState());
            var bomb = (DataDrivenBombBlockEntity) level.getBlockEntity(blast);
            var definition = BombDefinitionManager.require(RefStrings.resourceLocation("fleija"));
            CompatibilityGameTests.fillValidComponents(bomb, definition);
            helper.assertTrue(bomb.arm(igniter), "F.L.E.I.J.A. fixture was not ready to detonate");
            var expiring = bomb.saveWithoutMetadata();
            expiring.putInt("FuseRemaining", 0);
            bomb.load(expiring);
            DataDrivenBombBlockEntity.serverTick(level, blast, bomb.getBlockState(), bomb);
            helper.assertTrue(!done(helper, igniter, "icf_blast") && !vessel.isRemoved(), "Queuing the blast unlocked ICF too early");
            for (int attempt = 0; attempt < 12 && !vessel.isRemoved(); attempt++) service.tick(level.getServer());
            helper.assertTrue(vessel.isRemoved() && done(helper, igniter, "icf_blast")
                    && !done(helper, operator, "icf_blast"), "A queued F.L.E.I.J.A. blast missed or misattributed ICF destruction");
            helper.succeed();
        } finally {
            config.maxWeaponRadius = priorMaxRadius;
            service.jobs().stream().filter(job -> job.center().equals(blast) && job.payloadId().equals(RefStrings.resourceLocation("fleija")))
                    .map(job -> job.id()).toList().forEach(service::cancel);
            operator.discard();
            igniter.discard();
        }
    }

    @GameTest(template = "fusion_facility", batch = "milestones_fusion_blast")
    public static void blastingAFormedTorusComponentAwardsHotMess(GameTestHelper helper) {
        var level = helper.getLevel();
        var reactor = FusionFacilityGameTests.buildTorus(helper, new BlockPos(24, 1, 24));
        var core = reactor.getBlockPos();
        var player = CompatibilityGameTests.makeHeadlessPlayer(helper, core.above(10));
        try {
            var edgeCell = FusionTorusAssembly.layout().stream().filter(cell -> cell.offset().getX() == 7).findFirst().orElseThrow();
            var edge = Vec3.atCenterOf(core.offset(edgeCell.offset()));
            level.explode(player, edge.x, edge.y, edge.z, 5F, Level.ExplosionInteraction.BLOCK);
            helper.assertTrue(reactor.isRemoved() && done(helper, player, "icf_blast"),
                    "Blasting a formed Torus component did not award Hot Mess");
            helper.succeed();
        } finally {
            player.discard();
        }
    }

    @GameTest(template = "empty", batch = "milestones_fusion_blast")
    public static void queuedBlastAwardsHotMessForIter(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, ModBlocks.ITER.get());
        var reactor = helper.getBlockEntity(pos);
        var core = reactor.getBlockPos();
        var player = CompatibilityGameTests.makeHeadlessPlayer(helper, core.above(8));
        var service = ExplosionService.get(level.getServer());
        var job = service.enqueueScenario(level, RefStrings.resourceLocation("test/iter_blast"), core,
                2, true, false, false, false, -1, false, false, false);
        try {
            Milestones.rememberOperator(reactor, player);
            helper.assertTrue(!done(helper, player, "icf_blast"), "Queuing a blast awarded Hot Mess before destroying ITER");
            for (int attempt = 0; attempt < 12 && !reactor.isRemoved(); attempt++) service.tick(level.getServer());
            helper.assertTrue(reactor.isRemoved() && done(helper, player, "icf_blast"),
                    "A queued explosion that destroyed ITER did not award Hot Mess");
            helper.succeed();
        } finally {
            service.cancel(job);
            player.discard();
        }
    }

    @GameTest(template = "empty", batch = "milestones")
    public static void steamCreditFollowsTheFluidAndRequiresActualPower(GameTestHelper helper) {
        var pos = new BlockPos(1, 1, 1);
        var worldPos = helper.absolutePos(pos);
        helper.setBlock(pos, ModBlocks.STEAM_TURBINE.get());
        var turbine = (MachineSteamTurbineBlockEntity) helper.getBlockEntity(pos);
        var operator = CompatibilityGameTests.makeHeadlessPlayer(helper, worldPos.above());
        try {
            Fluid steam = ModFluids.STEAM.getSource();
            var source = new SteamSource(new FluidTank(steam, 1_000));
            var credit = new ReactorPowerCredit(ReactorPowerCredit.Family.PWR, operator.getUUID());
            var input = turbine.getTanks()[0];
            input.fillMb(steam, 100);
            ReactorPowerCredit.fill(credit, () -> source.tank().fillMb(steam, 100));
            transfer(source, turbine, steam);
            helper.assertTrue(input.getFill() == 200 && input.reactorPowerCredit() == null,
                    "Mixed steam inherited exclusive reactor attribution");
            MachineSteamTurbineBlockEntity.tick(helper.getLevel(), worldPos, helper.getBlockState(pos), turbine);
            helper.assertTrue(!done(helper, operator, "pwr"), "Mixed steam awarded PWR");

            input.fillMb(steam, 100);
            ReactorPowerCredit.fill(credit, () -> input.fillMb(steam, 100));
            input.drainMb(100);
            helper.assertTrue(credit.equals(input.reactorPowerCredit()),
                    "A pre-existing buffer stayed permanently unattributed after its old stock was consumed");
            input.drainMb(100);

            ReactorPowerCredit.fill(credit, () -> source.tank().fillMb(steam, 100));
            transfer(source, turbine, steam);
            helper.assertTrue(credit.equals(input.reactorPowerCredit()) && !done(helper, operator, "pwr"),
                    "Pure native steam did not preserve its source or awarded before conversion");
            MachineSteamTurbineBlockEntity.tick(helper.getLevel(), worldPos, helper.getBlockState(pos), turbine);
            helper.assertTrue(done(helper, operator, "pwr"), "Actual credited turbine output did not unlock PWR");

            var rbmk = new ReactorPowerCredit(ReactorPowerCredit.Family.RBMK, operator.getUUID());
            rbmk.generated(helper.getLevel(), ReactorPowerCredit.RBMK_THRESHOLD);
            helper.assertTrue(!done(helper, operator, "rbmk"), "Exactly 500,000 FE wrongly exceeded the threshold");
            rbmk.generated(helper.getLevel(), 1);
            helper.assertTrue(done(helper, operator, "rbmk"), "RBMK turbine contributions did not aggregate");
            var zirnox = new ReactorPowerCredit(ReactorPowerCredit.Family.ZIRNOX, operator.getUUID());
            zirnox.generated(helper.getLevel(), 499_798);
            helper.assertTrue(!done(helper, operator, "overclock"), "999,999 FE in a tick unlocked Overclock");
            var watz = new ReactorPowerCredit(ReactorPowerCredit.Family.WATZ, operator.getUUID());
            watz.generated(helper.getLevel(), 1);
            helper.assertTrue(done(helper, operator, "overclock"), "Exactly 1,000,000 FE of fission output did not unlock Overclock");
            helper.succeed();
        } finally {
            operator.discard();
        }
    }

    @GameTest(template = "empty", batch = "milestones")
    public static void industryUsesNormalAdvancementsWithGameplayCriteria(GameTestHelper helper) {
        var level = helper.getLevel();
        var at = helper.absolutePos(new BlockPos(2, 2, 2)).atY(230);
        var player = CompatibilityGameTests.makeHeadlessPlayer(helper, at.above(12));
        try {
            for (String name : List.of("welcome", "mass_production", "eagle_sound", "lookout_for_b2", "cia_watching")) {
                var task = advancement(helper, "industry", name);
                helper.assertTrue(task != null && task.getDisplay().getFrame() == FrameType.TASK
                        && !task.getCriteria().get("completed").getTrigger().getCriterion().getPath().equals("impossible"),
                        "Missing normal advancement with gameplay criteria " + name);
            }
            placeForAdvancement(helper, player, new ItemStack(ModItems.MACHINE_ASSEMBLER.get()), at);
            placeForAdvancement(helper, player, new ItemStack(ModItems.CHEMICAL_FACTORY.get()), at.east(20));
            placeForAdvancement(helper, player, new ItemStack(ModBlocks.ITER.get()), at.west(20));
            helper.assertTrue(industryDone(helper, player, "welcome") && industryDone(helper, player, "mass_production")
                    && done(helper, player, "iter_built") && !done(helper, player, "iter"),
                    "Placing one of the machines missed or prematurely awarded its advancement");

            level.setBlockAndUpdate(player.blockPosition().below(8), ModBlocks.ORE_OIL.get().defaultBlockState());
            var detector = new ItemStack(ModItems.OIL_DETECTOR.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, detector);
            detector.getItem().use(level, player, InteractionHand.MAIN_HAND);
            helper.assertTrue(industryDone(helper, player, "eagle_sound"), "An affirmative oil survey missed its advancement");

            var centrifugePos = at.south(15);
            level.setBlockAndUpdate(centrifugePos, ModBlocks.GAS_CENTRIFUGE.get().defaultBlockState());
            var centrifuge = (MachineGasCentrifugeBlockEntity) level.getBlockEntity(centrifugePos);
            Milestones.rememberOperator(centrifuge, player);
            centrifuge.getInventory().setStackInSlot(6, new ItemStack(ModItems.UPGRADE_SPEED_1.get()));
            runEnrichmentCycle(centrifuge, PseudoFluidType.NUF6);
            helper.assertTrue(industryDone(helper, player, "lookout_for_b2") && !industryDone(helper, player, "cia_watching"),
                    "The first enrichment stage missed its achievement or qualified as weapon-grade");
            runEnrichmentCycle(centrifuge, PseudoFluidType.HEUF6);
            helper.assertTrue(industryDone(helper, player, "cia_watching"), "The completed high-enrichment stage missed its achievement");
            helper.succeed();
        } finally {
            player.discard();
        }
    }

    private static void placeForAdvancement(GameTestHelper helper, ServerPlayer player, ItemStack item, BlockPos at) {
        helper.getLevel().setBlockAndUpdate(at.below(), Blocks.STONE.defaultBlockState());
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        var hit = new BlockHitResult(Vec3.atCenterOf(at.below()).add(0, .5, 0), Direction.UP, at.below(), false);
        helper.assertTrue(item.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction(),
                "Could not place " + item.getItem());
    }

    private static void runEnrichmentCycle(MachineGasCentrifugeBlockEntity centrifuge, PseudoFluidType stage) {
        centrifuge.getInputTank().setTankType(stage);
        centrifuge.getInputTank().setFill(stage.getFluidConsumed());
        centrifuge.getOutputTank().setTankType(stage.getOutputType());
        centrifuge.getOutputTank().setFill(0);
        centrifuge.setEnergyStored(100_000);
        for (int i = 0; i < 200; i++) {
            MachineGasCentrifugeBlockEntity.tick(centrifuge.getLevel(), centrifuge.getBlockPos(), centrifuge.getBlockState(), centrifuge);
        }
    }

    @GameTest(template = "empty", batch = "milestones")
    public static void sustainedOutputRequiresEveryTickAtTheRightPower(GameTestHelper helper) {
        var pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, ModBlocks.ITER.get());
        var reactor = helper.getBlockEntity(pos);
        var player = CompatibilityGameTests.makeHeadlessPlayer(helper, helper.absolutePos(pos).above());
        try {
            Milestones.rememberOperator(reactor, player);
            var icf = new GenerationStreak("icf_sustained", 1, 200);
            for (int i = 0; i < 199; i++) icf.record(reactor, i, 1);
            icf.record(reactor, 199, 0);
            for (int i = 200; i < 399; i++) icf.record(reactor, i, 1);
            helper.assertTrue(!done(helper, player, "icf_sustained"), "Discontinuous ICF output unlocked the challenge");
            icf.record(reactor, 399, 1);
            helper.assertTrue(done(helper, player, "icf_sustained"), "200 continuous ICF ticks missed the challenge");

            long peak = 20_000_000_000_000L;
            var torus = new GenerationStreak("torus_peak", peak, 1_200);
            torus.record(reactor, 0, peak - 1);
            for (int i = 1; i < 1_200; i++) torus.record(reactor, i, peak);
            helper.assertTrue(!done(helper, player, "torus_peak"), "A below-peak tick counted toward the Torus challenge");
            torus.record(reactor, 1_200, peak);
            helper.assertTrue(done(helper, player, "torus_peak"), "1,200 peak Torus ticks missed the challenge");
            helper.succeed();
        } finally {
            player.discard();
        }
    }

    @GameTest(template = "empty", batch = "milestones_long_beamline")
    public static void lhcUnlocksOnAReal2700BlockBeamline(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(new BlockPos(2, 2, 2)).atY(280);
        int driftSections = 894;
        int detectorOffset = 9 + 3 * driftSections;
        for (int x = -16; x <= detectorOffset + 16; x += 16) level.getChunk(origin.east(x));
        var source = ParticleAcceleratorGameTests.place(helper, origin, ModBlocks.SOURCE.get(), Direction.EAST);
        for (int i = 0; i < driftSections; i++) {
            ParticleAcceleratorGameTests.place(helper, origin.east(6 + 3 * i), ModBlocks.BEAMLINE.get(), Direction.EAST);
        }
        ParticleAcceleratorGameTests.place(helper, origin.east(detectorOffset), ModBlocks.DETECTOR.get(), Direction.EAST);
        var player = CompatibilityGameTests.makeHeadlessPlayer(helper, origin.above(3));
        try {
            Milestones.rememberOperator(source, player);
            source.getReceivingTanks()[0].fillMb(ModFluids.PERFLUOROMETHYL_COLD.getSource(), 4_000);
            for (int i = 0; i < 62; i++) ParticleAcceleratorGameTests.tick(helper, source);
            source.setEnergyStored(100_000);
            source.getInventory().setStackInSlot(ParticleAcceleratorBlockEntity.A, new ItemStack(ModItems.PARTICLE_AMAT.get()));
            source.getInventory().setStackInSlot(ParticleAcceleratorBlockEntity.B, new ItemStack(ModItems.PARTICLE_AMAT.get()));
            for (int i = 0; i <= driftSections; i++) ParticleAcceleratorGameTests.tick(helper, source);
            helper.assertTrue(source.hasShot() && !done(helper, player, "lhc"), "LHC unlocked before the beam reached its detector");
            var inFlight = source.saveWithoutMetadata();
            source.load(inFlight);
            ParticleAcceleratorGameTests.tick(helper, source);
            helper.assertTrue(done(helper, player, "lhc"), "A beam reaching the end of a 2,700-block route did not unlock LHC");
            helper.succeed();
        } finally {
            player.discard();
        }
    }

    @GameTest(template = "pwr_vessel", batch = "milestones_pwr_meltdown")
    public static void pwrBlastAwardsOnlyItsOperator(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(3, 2, 1));
        PWRGameTests.resetFixturePending(level, pos);
        var reactor = PWRGameTests.buildVessel(level, pos, Direction.NORTH);
        var operator = CompatibilityGameTests.makeHeadlessPlayer(helper, pos.above());
        var observer = CompatibilityGameTests.makeHeadlessPlayer(helper, pos.above(2));
        try {
            reactor.createMenu(1, operator.getInventory(), operator);
            helper.assertTrue(reactor.assemble() && !done(helper, operator, "osha_disapproved"),
                    "Assembling a PWR awarded its meltdown advancement");
            reactor.coreHeat = reactor.coreHeatCapacity * 4;
            PWRControllerBlockEntity.tick(level, pos, reactor.getBlockState(), reactor);
            helper.assertTrue(reactor.getMeltdownJob() != null
                    && ExplosionService.get(level.getServer()).find(reactor.getMeltdownJob()).isPresent()
                    && done(helper, operator, "osha_disapproved") && !done(helper, observer, "osha_disapproved"),
                    "Committed PWR blast missed or misattributed its advancement");
            helper.succeed();
        } finally {
            PWRGameTests.cleanupOwnReaction(level, reactor.getMeltdownJob());
            operator.discard();
            observer.discard();
        }
    }

    @GameTest(template = "empty", batch = "milestones")
    public static void rbmkFuelColumnMeltdownAwardsOnlyItsOperator(GameTestHelper helper) {
        var pos = new BlockPos(2, 2, 2);
        var worldPos = helper.absolutePos(pos);
        var level = helper.getLevel();
        var block = (RBMKColumnBlock) ModBlocks.RBMK_ROD.get();
        helper.setBlock(pos, block);
        var state = helper.getBlockState(pos);
        block.setPlacedBy(level, worldPos, state, null, new ItemStack(block));
        var rod = (RBMKRodBlockEntity) helper.getBlockEntity(pos);
        var operator = CompatibilityGameTests.makeHeadlessPlayer(helper, worldPos.above());
        var observer = CompatibilityGameTests.makeHeadlessPlayer(helper, worldPos.above(2));
        try {
            operator.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RBMK_FUEL_HEU235.get()));
            var hit = new BlockHitResult(Vec3.atCenterOf(worldPos), Direction.UP, worldPos, false);
            state.use(level, operator, InteractionHand.MAIN_HAND, hit);
            helper.assertTrue(!rod.fuelSlot.isEmpty() && !done(helper, operator, "unit_4"),
                    "Fueling the RBMK awarded its meltdown advancement");
            rod.heat = 10_000;
            RBMKRodBlockEntity.tick(level, worldPos, state, rod);
            helper.assertBlockPresent(ModBlocks.RBMK_DEBRIS_RADIATING.get(), pos);
            helper.assertTrue(done(helper, operator, "unit_4") && !done(helper, observer, "unit_4"),
                    "RBMK fuel column meltdown missed or misattributed its advancement");
            helper.succeed();
        } finally {
            operator.discard();
            observer.discard();
        }
    }

    @GameTest(template = "empty", batch = "milestones")
    public static void realDetonationsAwardTheirBombAndFieldMilestones(GameTestHelper helper) {
        var config = ModClothConfig.get();
        int radius = config.maxWeaponRadius;
        try {
            config.maxWeaponRadius = 2;
            checkBombMilestones(helper, ModBlocks.NUKE_PROTOTYPE.get(), "prototype", true, false);
            checkBombMilestones(helper, ModBlocks.NUKE_FLEIJA.get(), "fleija", true, false);
            checkBombMilestones(helper, ModBlocks.NUKE_SOLINIUM.get(), "solinium", true, false);
            checkBombMilestones(helper, ModBlocks.NUKE_FSTBMB.get(), "balefire_bomb", false, false);
            checkBombMilestones(helper, ModBlocks.NUKE_CUSTOM.get(), "custom_nuke", false, false);
            checkBombMilestones(helper, ModBlocks.NUKE_CUSTOM.get(), "custom_nuke", true, true);
            helper.succeed();
        } finally {
            config.maxWeaponRadius = radius;
        }
    }

    private static void checkBombMilestones(GameTestHelper helper, Block block, String name,
                                           boolean createsField, boolean customSchrabidium) {
        var level = helper.getLevel();
        var pos = new BlockPos(2, 2, 2);
        var worldPos = helper.absolutePos(pos);
        var definition = BombDefinitionManager.require(RefStrings.resourceLocation(name));
        var explosions = ExplosionService.get(level.getServer());
        helper.setBlock(pos, block);
        var bomb = (DataDrivenBombBlockEntity) helper.getBlockEntity(pos);
        var operator = CompatibilityGameTests.makeHeadlessPlayer(helper, worldPos.above(6));
        var observer = CompatibilityGameTests.makeHeadlessPlayer(helper, worldPos.above(7));
        try {
            CompatibilityGameTests.fillValidComponents(bomb, definition);
            if (customSchrabidium) bomb.setItem(2, new ItemStack(ModItems.CUSTOM_SCHRAB.get()));
            helper.assertTrue(bomb.arm(operator) && !done(helper, operator, name)
                    && !done(helper, operator, "folkvangr_field"), "Arming awarded a milestone for " + name);
            var expiring = bomb.saveWithoutMetadata();
            expiring.putInt("FuseRemaining", 0);
            bomb.load(expiring);
            DataDrivenBombBlockEntity.serverTick(level, worldPos, helper.getBlockState(pos), bomb);
            helper.assertBlockPresent(Blocks.AIR, pos);
            helper.assertTrue(done(helper, operator, name) && !done(helper, observer, name),
                    "Detonation missed or misattributed " + name);
            helper.assertTrue(done(helper, operator, "folkvangr_field") == createsField
                    && !done(helper, observer, "folkvangr_field"), "Incorrect field credit from " + name);
        } finally {
            bomb.disarm();
            explosions.jobs().stream().filter(job -> job.center().equals(worldPos) && job.payloadId().equals(definition.id()))
                    .map(job -> job.id()).toList().forEach(explosions::cancel);
            operator.discard();
            observer.discard();
        }
    }

    @GameTest(template = "empty", batch = "milestones")
    public static void schrabidiumMissileCreditsItsLauncherOnImpact(GameTestHelper helper) {
        var pos = new BlockPos(0, 1, 0);
        var level = helper.getLevel();
        var padPos = helper.absolutePos(pos);
        helper.setBlock(pos, ModBlocks.LAUNCH_PAD.get());
        var pad = (LaunchPadBaseBlockEntity) helper.getBlockEntity(pos);
        var operator = CompatibilityGameTests.makeHeadlessPlayer(helper, padPos.above(6));
        var observer = CompatibilityGameTests.makeHeadlessPlayer(helper, padPos.above(7));
        var flights = MissileFlightSavedData.get(level.getServer());
        var config = ModClothConfig.get();
        int radius = config.aSchrabRadius;
        var impact = padPos.offset(3, 0, 3);
        var fieldArea = new AABB(impact).inflate(2);
        MissileTier0.MissileSchrabidium missile = null;
        try {
            config.aSchrabRadius = 2;
            var designator = new ItemStack(ModItems.DESIGNATOR.get());
            designator.getOrCreateTag().putInt("xCoord", impact.getX());
            designator.getOrCreateTag().putInt("zCoord", impact.getZ());
            pad.getInventory().setStackInSlot(LaunchPadBaseBlockEntity.SLOT_DESIGNATOR, designator);
            pad.getInventory().setStackInSlot(LaunchPadBaseBlockEntity.SLOT_MISSILE, new ItemStack(ModItems.MISSILE_SCHRABIDIUM.get()));
            pad.setEnergyStored(75_000L);
            pad.triggerLaunch(operator);
            var launched = level.getEntitiesOfClass(MissileTier0.MissileSchrabidium.class, new AABB(padPos).inflate(8));
            helper.assertTrue(launched.size() == 1 && !done(helper, operator, "folkvangr_field"),
                    "Launching the missile failed or awarded a field before impact");
            missile = launched.get(0);
            // Restore the launch snapshot so the impact must use persisted attribution.
            var saved = flights.find(missile.getUUID()).orElseThrow().entityData().copy();
            saved.putDouble("Velocity", 1);
            missile.load(saved);
            level.setBlockAndUpdate(impact, Blocks.STONE.defaultBlockState());
            missile.setPos(impact.getX() + 0.5, impact.getY() + 2, impact.getZ() + 0.5);
            missile.setDeltaMovement(0, -2, 0);
            missile.tick();
            helper.assertTrue(missile.isRemoved() && !level.getEntitiesOfClass(EntityNukeExplosionMK3.class, fieldArea).isEmpty()
                    && done(helper, operator, "folkvangr_field") && !done(helper, observer, "folkvangr_field"),
                    "A missile impact missed or misattributed the Fölkvangr field milestone");
            helper.succeed();
        } finally {
            config.aSchrabRadius = radius;
            if (missile != null && !missile.isRemoved()) {
                flights.abort(level, missile.getUUID());
                missile.discard();
            }
            level.getEntitiesOfClass(EntityNukeExplosionMK3.class, fieldArea).forEach(Entity::discard);
            level.getEntitiesOfClass(EntityCloudFleija.class, fieldArea).forEach(Entity::discard);
            operator.discard();
            observer.discard();
        }
    }

    private static Advancement advancement(GameTestHelper helper, String name) {
        return advancement(helper, "milestones", name);
    }

    private static Advancement advancement(GameTestHelper helper, String tab, String name) {
        return helper.getLevel().getServer().getAdvancements().getAdvancement(
                RefStrings.resourceLocation(tab + "/" + name));
    }

    private static boolean done(GameTestHelper helper, ServerPlayer player, String name) {
        return player.getAdvancements().getOrStartProgress(advancement(helper, name)).isDone();
    }

    private static boolean industryDone(GameTestHelper helper, ServerPlayer player, String name) {
        return player.getAdvancements().getOrStartProgress(advancement(helper, "industry", name)).isDone();
    }

    private static void transfer(SteamSource source, MachineSteamTurbineBlockEntity destination, Fluid steam) {
        var network = new FluidNet(steam);
        network.addProvider(source);
        network.addReceiver(destination);
        network.update();
    }

    private record SteamSource(FluidTank tank) implements IFluidStandardSenderMK2 {
        @Override public FluidTank[] getAllTanks() { return new FluidTank[]{tank}; }
        @Override public FluidTank[] getSendingTanks() { return getAllTanks(); }
        @Override public boolean canConnect(Fluid fluid, Direction side) { return true; }
        @Override public boolean isLoaded() { return true; }
    }
}
