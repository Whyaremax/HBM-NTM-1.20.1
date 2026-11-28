package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineAssemblerBlockEntity;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.projectile.NcrRocketEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemAssemblyTemplate;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.NcrRanged;
import com.hbm_m.powerarmor.NcrRocketAmmo;
import com.hbm_m.powerarmor.RemnantArmor;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class NcrRocketGameTests {
    @GameTest(template = "empty", batch = "ncr_rocket_recipes")
    public static void actualMachinesProduceAllFiveCartridgesFromBothPropellants(GameTestHelper h) {
        var crafted = WatzProgressionGameTests.craft(h, "armor/gun_pa_ranged",
                List.of(ItemStack.EMPTY, new ItemStack(ModItems.INTEGRATED_CIRCUIT.get()), ItemStack.EMPTY,
                        ItemStack.EMPTY, new ItemStack(ModItems.WIRE_DENSE_GOLD.get()), ItemStack.EMPTY,
                        ItemStack.EMPTY, new ItemStack(ModItems.getIngot(ModIngots.POLYMER).get()), ItemStack.EMPTY));
        h.assertTrue(crafted.is(ModItems.GUN_PA_RANGED.get()) && crafted.getMaxStackSize() == 1, "Lost original controller bill");
        // Both controllers spawn their own parts. Vertically separate their footprints.
        BlockPos a = new BlockPos(1, 1, 1), c = new BlockPos(1, 8, 1);
        h.setBlock(a, ModBlocks.MACHINE_ASSEMBLER.get());
        h.setBlock(c, ModBlocks.CHEMICAL_PLANT.get());
        var assembler = (MachineAssemblerBlockEntity) h.getBlockEntity(a);
        var plant = (MachineChemicalPlantBlockEntity) h.getBlockEntity(c);
        h.assertTrue(assembler != null && plant != null, "The test machines did not form two separate controllers");
        for (var ammo : NcrRocketAmmo.values()) for (boolean solid : new boolean[]{false, true}) {
            var id = RefStrings.resourceLocation("ncr_rocket/" + ammo.id + (solid ? "_solid" : ""));
            var recipe = h.getLevel().getRecipeManager().byKey(id).orElseThrow();
            List<ItemStack> inputs = new ArrayList<>(List.of(new ItemStack(ModItems.SHELL_STEEL.get()),
                    solid ? new ItemStack(ModItems.SOLID_FUEL.get(), 3) : new ItemStack(ModItems.ROCKET_FUEL.get())));
            var tatb = ModItems.BALL_TATB.get();
            switch (ammo) {
                case HE, INCENDIARY -> inputs.add(new ItemStack(ModItems.BALL_DYNAMITE.get()));
                case HEAT -> { inputs.add(new ItemStack(ModItems.PLATE_COPPER.get())); inputs.add(new ItemStack(tatb)); }
                case DEMO -> inputs.add(new ItemStack(tatb, 2));
                case PHOSPHORUS -> {
                    inputs.add(new ItemStack(ModItems.getIngot(ModIngots.PHOSPHORUS).get()));
                    inputs.add(new ItemStack(tatb));
                }
            }
            var result = new ItemStack(ammo.item(), 2);
            if (recipe instanceof ChemicalPlantRecipe chemical && ammo == NcrRocketAmmo.INCENDIARY) {
                var items = plant.getInventory();
                items.setStackInSlot(7, ItemStack.EMPTY);
                plant.setSelectedRecipe(chemical.getId());
                for (int k = 0; k < inputs.size(); k++) items.setStackInSlot(4 + k, inputs.get(k));
                var power = plant.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
                var fluid = plant.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
                h.assertTrue(fluid.fill(new FluidStack(ModFluids.DIESEL.getSource(), 1000), IFluidHandler.FluidAction.EXECUTE) == 1000,
                        "Incendiary batch did not accept native diesel");
                for (int t = 0; t < chemical.getDuration(); t++) {
                    power.receiveEnergy(chemical.getPowerConsumption(), false);
                    MachineChemicalPlantBlockEntity.tick(h.getLevel(), plant.getBlockPos(), plant.getBlockState(), plant);
                }
                h.assertTrue(ItemStack.matches(items.getStackInSlot(7), result) && plant.getInputTanks()[0].isEmpty()
                        && plant.getEnergyStored() == 0, "Incendiary batch failed or was not fully paid: " + id);
                for (int k = 0; k < inputs.size(); k++) h.assertTrue(items.getStackInSlot(4 + k).isEmpty(), "Incendiary materials not spent");
            } else if (recipe instanceof AssemblerRecipe assembly && ammo != NcrRocketAmmo.INCENDIARY) {
                var items = assembler.getInventory();
                items.setStackInSlot(5, ItemStack.EMPTY);
                var template = new ItemStack(ModItems.ASSEMBLY_TEMPLATE.get());
                ItemAssemblyTemplate.writeRecipeOutput(template, result);
                items.setStackInSlot(4, template);
                for (int k = 0; k < inputs.size(); k++) items.setStackInSlot(6 + k, inputs.get(k));
                var power = assembler.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
                for (int t = 0; t < assembly.getDuration(); t++) {
                    power.receiveEnergy(assembly.getPowerConsumption(), false);
                    MachineAssemblerBlockEntity.tick(h.getLevel(), assembler.getBlockPos(), assembler.getBlockState(), assembler);
                }
                h.assertTrue(ItemStack.matches(items.getStackInSlot(5), result) && assembler.getEnergyStored() == 0,
                        "Assembler rejected the required propellant route: " + id + "; selected=" + assembler.getCurrentRecipeId());
                for (int k = 0; k < inputs.size(); k++) h.assertTrue(items.getStackInSlot(6 + k).isEmpty(), "Assembler materials not spent: " + id);
            } else throw new AssertionError("Wrong production machine for " + id);
        }
        MainRegistry.LOGGER.info("HBM_NCR_ROCKET_RECIPES_PASS controller=true paidBatches=10 originalOutputs=2 dieselPaid=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ncr_rocket_input")
    public static void onlyRangersSpendAmmoAndGuidanceFollowsServerAim(GameTestHelper h) {
        var level = h.getLevel();
        var anchor = h.absolutePos(new BlockPos(1, 0, 1));
        var start = new BlockPos(anchor.getX(), level.getMaxBuildHeight() - 24, anchor.getZ());
        // A real rocket must not acquire chunks itself. Keep the witness flight and
        // first segments of its look ray in loaded, empty sky regardless of test placement.
        for (int x = -16; x <= 32; x += 16) for (int z = -16; z <= 32; z += 16)
            level.getChunkAt(start.offset(x, 0, z));
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, start);
        player.setGameMode(GameType.SURVIVAL);
        var ammo = new ItemStack(NcrRocketAmmo.HEAT.item(), 2);
        player.getInventory().setItem(0, new ItemStack(ModItems.GUN_PA_RANGED.get()));
        player.getInventory().setItem(1, ammo);
        var active = new ArrayList<NcrRocketEntity>();
        try {
            h.assertFalse(NcrRanged.fire(player, true), "No suit accepted");
            LegacyMetalPpeGameTests.wear(player, RemnantPpeGameTests.remnants());
            h.assertFalse(NcrRanged.fire(player, true), "Remnants should not operate Ranger rockets");
            LegacyMetalPpeGameTests.wear(player, RemnantPpeGameTests.ranger());
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.RPA_BOOTS.get()));
            h.assertFalse(NcrRanged.fire(player, true), "Mixed suit fired");
            h.assertTrue(ammo.getCount() == 2, "Rejected firing spent ammunition");
            LegacyMetalPpeGameTests.wear(player, RemnantPpeGameTests.ranger());
            player.setYRot(0); player.setXRot(0);
            h.assertTrue(NcrRanged.fire(player, true) && ammo.getCount() == 1, "Uncharged Ranger did not pay exactly one rocket");
            var range = new AABB(start).inflate(10);
            var guided = level.getEntitiesOfClass(NcrRocketEntity.class, range).get(0);
            active.add(guided);
            h.assertTrue(guided.guided() && guided.ammo() == NcrRocketAmmo.HEAT && guided.getOwner() == player, "Wrong server ammo, mode or owner");
            h.assertFalse(NcrRanged.fire(player, false), "Duplicate shot ignored cooldown");
            player.setYRot(-90);
            guided.tick();
            h.assertTrue(guided.getDeltaMovement().x > .65 && Math.abs(guided.getDeltaMovement().z) < .2, "Guided flight did not follow authenticated aim");
            var copy = ModEntities.NCR_ROCKET.get().create(level);
            if (copy == null) throw new AssertionError("Cannot create reload fixture");
            copy.load(guided.saveWithoutId(new CompoundTag()));
            h.assertTrue(copy.guided() && copy.ammo() == guided.ammo() && copy.getOwner() == player
                    && copy.position().distanceToSqr(guided.position()) < .001, "In-flight state did not survive save/load");
            for (int i = 0; i < 10; i++) player.getCooldowns().tick();
            player.setYRot(0);
            h.assertTrue(NcrRanged.fire(player, false) && ammo.isEmpty(), "Straight shot did not take the second rocket");
            var straight = level.getEntitiesOfClass(NcrRocketEntity.class, range).stream()
                    .filter(rocket -> !rocket.guided()).findFirst().orElseThrow();
            active.add(straight);
            player.setYRot(-90);
            straight.tick();
            h.assertTrue(straight.getDeltaMovement().z > .65 && Math.abs(straight.getDeltaMovement().x) < .1, "Straight projectile changed heading");
            for (int i = 0; i < 10; i++) player.getCooldowns().tick();
            h.assertFalse(NcrRanged.fire(player, true), "Dry controller fabricated a rocket");
            h.assertTrue(player.getCooldowns().isOnCooldown(ModItems.GUN_PA_RANGED.get()), "Dry click did not apply its cooldown");
            for (var stack : player.getArmorSlots()) h.assertTrue(((RemnantArmor) stack.getItem()).getCharge(stack) == 0, "Shot spent suit charge");
        } finally {
            active.forEach(NcrRocketEntity::discard);
            player.discard();
        }
        MainRegistry.LOGGER.info("HBM_NCR_ROCKET_INPUT_PASS fullRangerOnly=true actualAmmo=true modes=2 noReplay=true noCharge=true savedOwner=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ncr_rocket_impact")
    public static void terrainDirectHitAndLingeringEffectsDiffer(GameTestHelper h) {
        var level = h.getLevel();
        // Keep the impact wall and witness in open air; natural hills can otherwise mask the test blast.
        var anchor = h.absolutePos(new BlockPos(1, 0, 1));
        var start = new BlockPos(anchor.getX(), level.getMaxBuildHeight() - 24, anchor.getZ());
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, start);
        player.setGameMode(GameType.SURVIVAL);
        player.setYRot(0); player.setXRot(0);
        var base = Vec3.atBottomCenterOf(start);
        try {
            // Make the synthetic blast neighborhood available; ordinary flights never ticket terrain.
            for (int x = -16; x <= 16; x += 16) for (int z = -16; z <= 32; z += 16)
                level.getChunkAt(start.offset(x, 0, z));
            for (var ammo : NcrRocketAmmo.values()) {
                var target = EntityType.PIG.create(level);
                if (target == null) throw new AssertionError("Cannot create impact dummy");
                var wall = start.offset(0, 1, 12);
                target.moveTo(base.x + (ammo == NcrRocketAmmo.HEAT ? 0 : 3.3), base.y + 1, base.z + 10, 0, 0);
                target.setNoAi(true);
                target.setNoGravity(true);
                target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(250);
                target.setHealth(250);
                level.addFreshEntity(target);
                for (int x = -2; x <= 2; x++) for (int y = -1; y <= 2; y++)
                    level.setBlockAndUpdate(wall.offset(x, y, 0), Blocks.WHITE_WOOL.defaultBlockState());
                var rocket = NcrRocketEntity.create(player, ammo, false);
                level.addFreshEntity(rocket);
                for (int t = 0; t < 25 && rocket.isAlive() && !rocket.isLingering(); t++) rocket.tick();
                h.assertTrue(rocket.isRemoved() || rocket.isLingering(), "Projectile flew through an impact wall: " + ammo.id);
                if (ammo == NcrRocketAmmo.DEMO) {
                    h.assertTrue(target.getHealth() == 250 && level.getBlockState(wall).isAir(), "Demolition did not limit damage to the center or break the soft target");
                } else if (ammo == NcrRocketAmmo.HEAT) {
                    h.assertTrue(target.getHealth() <= 190, "Shaped Charge impact lost its direct hit bonus: " + target.getHealth());
                } else if (ammo == NcrRocketAmmo.HE) {
                    h.assertTrue(target.getHealth() < 250 && level.getBlockState(wall).isAir(), "HE failed to affect both terrain and nearby entities");
                } else {
                    h.assertTrue(rocket.isLingering() && rocket.fireRemaining() == ammo.burnTicks, "Incorrect fire lifetime: " + ammo.id);
                    var copy = ModEntities.NCR_ROCKET.get().create(level);
                    if (copy == null) throw new AssertionError("Cannot create fire reload fixture");
                    rocket.tick();
                    copy.load(rocket.saveWithoutId(new CompoundTag()));
                    h.assertTrue(copy.isLingering() && copy.fireRemaining() == ammo.burnTicks - 1, "Fire restarted or vanished on reload");
                    target.setPos(rocket.getX() + 1.5, rocket.getY(), rocket.getZ());
                    for (int i = 0; i < 5; i++) copy.tick();
                    h.assertTrue(target.getRemainingFireTicks() == ammo.contactSeconds * 20, "Incorrect contact fire duration on a reloaded patch");
                }
                rocket.discard();
                target.discard();
            }
        } finally { player.discard(); }
        MainRegistry.LOGGER.info("HBM_NCR_ROCKET_IMPACT_PASS cartridges=5 area=true direct=true terrain=true fireDuration=true fireSaved=true");
        h.succeed();
    }
}
