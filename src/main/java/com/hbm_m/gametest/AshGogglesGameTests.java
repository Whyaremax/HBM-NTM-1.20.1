package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineFelBlockEntity;
import com.hbm_m.blockentity.machines.SpentFuelPoolBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKRodBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.handler.rbmk.RBMKDials;
import com.hbm_m.handler.rbmk.RBMKNeutronHandler;
import com.hbm_m.inventory.menu.BoxcarsMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.RespiratorFilterItem.Protection;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.item.rbmk.RBMKFuelCycle;
import com.hbm_m.item.rbmk.RBMKRodItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.SilexWavelength;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class AshGogglesGameTests {
    @GameTest(template = "silex_beam", batch = "ash_goggles_process")
    public static void gammaUndefinedAndPaidDrxFloorFeedAshGoggles(GameTestHelper h) {
        var level = h.getLevel();
        var pellets = produceDrxPellets(h);
        var rig = SilexProgressionGameTests.rig(h, new ItemStack(ModItems.LASER_CRYSTAL_DNT.get()));
        var separated = SilexProgressionGameTests.separate(h, rig, pellets.copyWithCount(1), 600);
        h.assertTrue(separated.size() == 1 && separated.getOrDefault(ModItems.UNDEFINED.get(), 0) == 6,
                "One Gamma-separated DRX pellet must return exactly six Undefined");
        var u = new ItemStack(ModItems.UNDEFINED.get());
        var q = new ItemStack(ModBlocks.GLASS_QUARTZ.get());
        var electronium = craftElectronium(h);
        var crystal = WatzProgressionGameTests.craft(h, "fel/crystal_drx", List.of(q,u,q,u,electronium,u,q,u,q));
        h.assertTrue(crystal.is(ModItems.LASER_CRYSTAL_DIGAMMA.get()) && SilexWavelength.forCrystal(crystal) == SilexWavelength.DRX,
                "The original crystal grid didn't give a real DRX wavelength");
        var laser = rig.laser();
        var target = laser.getBlockPos().east(5).above();
        var floor = target.below();
        var outputGlass = new ItemStack(ModBlocks.GLASS_ASH.get(), 2);
        boolean old = ModClothConfig.get().enableHotHazard;
        int collected = 0;
        try {
            ModClothConfig.get().enableHotHazard = true;
            laser.setOn(false);
            MachineFelBlockEntity.tick(level, laser.getBlockPos(), laser.getBlockState(), laser);
            laser.getInventory().setStackInSlot(1, crystal);
            laser.setOn(true);
            level.setBlockAndUpdate(floor.below(), Blocks.STONE.defaultBlockState());
            for (int attempt = 0; attempt < 3; attempt++) {
                level.setBlockAndUpdate(floor, (attempt == 2 ? Blocks.BEDROCK : Blocks.SANDSTONE).defaultBlockState());
                level.setBlockAndUpdate(target, Blocks.STONE.defaultBlockState());
                for (int tick = 0; tick < 20; tick++) {
                    var fe = laser.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
                    int cost = (int) SilexWavelength.DRX.energyPerTick();
                    h.assertTrue(fe.receiveEnergy(cost, false) == cost, "DRX laser rejected its original paid work");
                    MachineFelBlockEntity.tick(level, laser.getBlockPos(), laser.getBlockState(), laser);
                    if (tick < 19) h.assertTrue(!level.getBlockState(floor).is(ModBlocks.ASH_DIGAMMA.get()), "Early unpaid ash");
                }
                h.assertTrue(laser.getEnergyStored() == 0, "Ash fixture did not spend its incoming power");
                if (attempt == 2) {
                    h.assertTrue(level.getBlockState(floor).is(Blocks.BEDROCK), "DRX beam replaced the protected substrate");
                } else {
                    var state = level.getBlockState(floor);
                    h.assertTrue(state.is(ModBlocks.ASH_DIGAMMA.get()), "The paid DRX hit missed the substrate beneath the obstruction");
                    var drops = Block.getDrops(state, level, floor, null, null, new ItemStack(Items.IRON_SHOVEL));
                    collected += drops.stream().filter(item -> item.is(ModBlocks.ASH_DIGAMMA.get().asItem())).mapToInt(ItemStack::getCount).sum();
                }
            }
            h.assertTrue(collected == 2, "Mining did not recover both actual ash drops");
            var furnaceAt = new BlockPos(4, 1, 2);
            h.setBlock(furnaceAt, Blocks.FURNACE);
            var furnace = (FurnaceBlockEntity) h.getBlockEntity(furnaceAt);
            furnace.setItem(0, new ItemStack(ModBlocks.ASH_DIGAMMA.get(), collected));
            furnace.setItem(1, new ItemStack(Items.COAL));
            for (int tick = 0; tick < 400; tick++)
                AbstractFurnaceBlockEntity.serverTick(level, furnace.getBlockPos(), furnace.getBlockState(), furnace);
            h.assertTrue(ItemStack.matches(outputGlass, furnace.getItem(2)) && furnace.getItem(0).isEmpty(),
                    "Actual vanilla furnace did not smelt the collected ash into two glass blocks");
            outputGlass = furnace.removeItem(2, 2);
        } finally {
            laser.setOn(false);
            ModClothConfig.get().enableHotHazard = old;
        }
        var r = new ItemStack(ModItems.getIngot(ModIngots.RUBBER).get());
        var p = new ItemStack(ModItems.getIngot(ModIngots.POLYMER).get());
        var g = outputGlass.copyWithCount(1);
        var goggles = WatzProgressionGameTests.craft(h, "armor/ashglasses", List.of(r,ItemStack.EMPTY,r,g,p,g));
        var wearer = h.spawn(EntityType.ARMOR_STAND, new BlockPos(3, 2, 2));
        h.assertTrue(RespiratorItem.ashHazeLimit(wearer) == .95F, "Bare face didn't use the original cap");
        wearer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.GOGGLES.get()));
        h.assertTrue(RespiratorItem.ashHazeLimit(wearer) == .75F, "Ordinary goggles gained the specialist cap");
        wearer.setItemSlot(EquipmentSlot.HEAD, goggles);
        h.assertTrue(goggles.is(ModItems.ASHGLASSES.get()) && RespiratorItem.ashHazeLimit(wearer) == .25F
                        && RespiratorItem.blockGlare(wearer) && !RespiratorItem.blockExposure(wearer, Protection.LUNG_GAS),
                "Ash Goggles didn't cut haze and glare, or were incorrectly turned into a gas mask");
        wearer.discard();
        MainRegistry.LOGGER.info("HBM_ASH_GOGGLES_PROCESS_PASS gammaUndefined=6 paidAsh=2 furnaceGlass=2 originalGrid=true hazeCap=.25 protectedFloor=true");
        h.succeed();
    }

    private static ItemStack craftElectronium(GameTestHelper h) {
        // The real book and its late-game feedstock are supplied here; vault
        // loot/reconstruction and their feedstock are covered separately.
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(2, 2, 2)));
        try {
            player.setGameMode(GameType.SURVIVAL);
            var book = new ItemStack(ModItems.BOOK_OF_.get());
            player.setItemInHand(InteractionHand.OFF_HAND, book);
            book.use(h.getLevel(), player, InteractionHand.OFF_HAND);
            var menu = (BoxcarsMenu) player.containerMenu;
            for (int i = 1; i <= 4; i++) menu.getSlot(i).set(new ItemStack(i <= 2 ? ModItems.PELLET_CHARGED.get()
                    : ModItems.getIngot(ModIngots.DINEUTRONIUM).get()));
            var product = menu.quickMoveStack(player, 0);
            h.assertTrue(product.is(ModItems.getIngot(ModIngots.ELECTRONIUM).get()) && product.getCount() == 1
                    && menu.getSlot(0).getItem().isEmpty() && player.getOffhandItem().is(ModItems.BOOK_OF_.get()),
                    "The DRX crystal did not get its ingot from the reusable paid book recipe");
            return product;
        } finally {
            player.closeContainer();
            player.discard();
        }
    }

    private static ItemStack produceDrxPellets(GameTestHelper h) {
        var level = h.getLevel();
        var manager = level.getRecipeManager();
        var grid = WatzProgressionGameTests.grid();
        var shard = new ItemStack(ModItems.EGG_BALEFIRE_SHARD.get());
        grid.setItem(0, new ItemStack(ModItems.RBMK_FUEL_EMPTY.get()));
        for (int i = 1; i < 9; i++) grid.setItem(i, shard.copy());
        var balefire = manager.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow().assemble(grid, level.registryAccess());
        h.assertTrue(RBMKFuelCycle.proven(balefire, RBMKFuelCycle.Kind.BALEFIRE), "Eight shards did not make the original Balefire rod");
        grid.clearContent();
        grid.setItem(0, new ItemStack(ModItems.RBMK_FUEL_BALEFIRE.get()));
        // The separately proven 70,000-momentum ring supplies this test's capsule.
        grid.setItem(1, new ItemStack(ModItems.PARTICLE_DIGAMMA.get()));
        h.assertTrue(manager.getRecipeFor(RecipeType.CRAFTING, grid, level).isEmpty(), "Unproven rod bypassed original composition");
        grid.setItem(0, balefire);
        var upgrade = manager.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow();
        var drx = upgrade.assemble(grid, level.registryAccess());
        h.assertTrue(RBMKFuelCycle.proven(drx, RBMKFuelCycle.Kind.DRX) && upgrade.getRemainingItems(grid).get(0).isEmpty(),
                "Upgrade lost the fresh DRX state or duplicated a casing");
        grid.clearContent();
        grid.setItem(0, drx);
        h.assertTrue(manager.getRecipeFor(RecipeType.CRAFTING, grid, level).isEmpty(), "Fresh DRX rod bypassed burnup");

        var at = new BlockPos(2, 2, 0);
        h.setBlock(at, ModBlocks.RBMK_ROD.get());
        var column = (RBMKRodBlockEntity) h.getBlockEntity(at);
        column.setLidState(1);
        h.assertTrue(column.canLoad(drx), "Actual RBMK column rejected DRX");
        column.load(drx);
        double full = RBMKRodItem.getYield(drx);
        boolean old = RBMKDials.REASIM_BOILERS;
        int fuelTicks = 0;
        ItemStack hot;
        try {
            // Step actual installed rod code, using its isolated passive-cooling
            // mode so heat/neutrons from other tests are not advanced here.
            RBMKDials.REASIM_BOILERS = true;
            while (RBMKRodItem.getEnrichment(column.provideNext()) > .99 && fuelTicks++ < 50_000) {
                RBMKRodBlockEntity.tick(level, column.getBlockPos(), column.getBlockState(), column);
                if (fuelTicks == 100) column.load(column.saveWithoutMetadata());
                h.assertTrue(column.hasRod, "Shielded test column lost its running rod");
            }
            // One declared neutron probe makes the drum exercise measurable;
            // the first percent of burnup above came from DRX self-flux.
            column.receiveFlux(new RBMKNeutronHandler.RBMKNeutronStream(
                    new RBMKNeutronHandler.RBMKNeutronNode(column, column.getRBMKType(), true), Vec3.ZERO, 150, 0));
            RBMKRodBlockEntity.tick(level, column.getBlockPos(), column.getBlockState(), column);
            hot = column.provideNext().copy();
        } finally {
            RBMKDials.REASIM_BOILERS = old;
            column.unload();
            h.setBlock(at, Blocks.AIR);
        }
        h.assertTrue(RBMKFuelCycle.proven(hot, RBMKFuelCycle.Kind.DRX)
                && RBMKRodItem.getYield(hot) <= full * .99 && RBMKRodItem.getCoreHeat(hot) >= 50,
                "Real DRX column did not accumulate measured depletion and heat");
        grid.setItem(0, hot);
        h.assertTrue(manager.getRecipeFor(RecipeType.CRAFTING, grid, level).isEmpty(), "Hot spent DRX rod bypassed cooling");

        var poolAt = new BlockPos(1, 2, 0);
        h.setBlock(poolAt, ModBlocks.MACHINE_WASTE_DRUM.get());
        var pool = (SpentFuelPoolBlockEntity) h.getBlockEntity(poolAt);
        var port = pool.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(port.getSlots() == 12 && port.insertItem(0, new ItemStack(Items.STICK), true).is(Items.STICK)
                && port.insertItem(0, hot.copy(), false).isEmpty() && port.extractItem(0, 1, false).isEmpty(),
                "Drum inventory accepted invalid cargo or let automation extract a hot rod");
        SpentFuelPoolBlockEntity.tick(level, pool.getBlockPos(), pool.getBlockState(), pool);
        h.assertTrue(ItemStack.matches(hot, port.getStackInSlot(0)), "Dry drum cooled the rod");
        h.setBlock(poolAt.east(), Blocks.WATER);
        int cooled = 0;
        do {
            SpentFuelPoolBlockEntity.tick(level, pool.getBlockPos(), pool.getBlockState(), pool);
            if (++cooled == 100) {
                var previousPort = port;
                var before = port.getStackInSlot(0).copy();
                CompoundTag saved = pool.saveWithoutMetadata();
                pool.load(saved);
                port = pool.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
                h.assertTrue(previousPort.getStackInSlot(0).isEmpty()
                        && previousPort.extractItem(0, 1, false).isEmpty() && ItemStack.matches(before, port.getStackInSlot(0)),
                        "Pool reload exposed an orphaned port or lost paid cooling");
            }
        } while (port.extractItem(0, 1, true).isEmpty() && cooled < 30_000);
        var rod = port.extractItem(0, 1, false);
        h.assertTrue(!rod.isEmpty() && RBMKRodItem.getYield(rod) == RBMKRodItem.getYield(hot)
                && RBMKRodItem.getPoison(rod) == RBMKRodItem.getPoison(hot) && h.getBlockState(poolAt.east()).is(Blocks.WATER)
                && port.extractItem(0, 1, false).isEmpty(), "Wet drum consumed water, reset burnup, or duplicated its rod");
        grid.setItem(0, rod);
        var recovery = manager.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow();
        var pellets = recovery.assemble(grid, level.registryAccess());
        h.assertTrue(pellets.getCount() == 8 && pellets.getItem() instanceof RBMKFuelCycle.SpentPellet pellet
                && pellet.kind == RBMKFuelCycle.Kind.DRX && pellet.stage == 0
                && recovery.getRemainingItems(grid).get(0).is(ModItems.RBMK_FUEL_EMPTY.get()), "Recovery lost its eight pellets or casing");
        MainRegistry.LOGGER.info("HBM_DRX_ROD_WET_RECOVERY_PASS simulatedFuelTicks={} simulatedWetTicks={} oneCasing=true pellets=8 hotRejected=true dryNoOp=true reloadFenced=true",
                fuelTicks, cooled);
        return pellets;
    }
}
