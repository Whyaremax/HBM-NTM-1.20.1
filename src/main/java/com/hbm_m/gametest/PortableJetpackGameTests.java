package com.hbm_m.gametest;

import com.hbm_m.armormod.item.PortableJetpackItem;
import com.hbm_m.armormod.item.PortableJetpackItem.Profile;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.PortableJetpackFlight;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class PortableJetpackGameTests {
    @GameTest(template = "empty", batch = "ppe_portable_jetpack_crafting")
    public static void buildsUpgradeChainAndRefillsMountedPack(GameTestHelper h) {
        var steel = stack(ModItems.PLATE_STEEL.get());
        var titanium = stack(ModItems.PLATE_TITANIUM.get());
        var tanks = craft(h, "tank_steel", steel, titanium, steel, steel, ItemStack.EMPTY, steel, steel, titanium, steel);
        h.assertTrue(tanks.is(ModItems.TANK_STEEL.get()) && tanks.getCount() == 2, "Missing the original two-tank output");
        var tank = tanks.copyWithCount(1);
        var al = stack(ModItems.PLATE_ALUMINUM.get());
        var basic = stack(ModItems.ANALOG_CIRCUIT.get());
        var advanced = stack(ModItems.INTEGRATED_CIRCUIT.get());
        var thruster = stack(ModItems.THRUSTER_SMALL.get());
        var lift = craft(h, "jetpack_fly", al, basic, al, tank, stack(Items.LEATHER), tank, thruster, ItemStack.EMPTY, thruster);
        var plastic = stack(ModItems.INSULATOR.get());
        var dura = stack(ModItems.getIngot(ModIngots.DURA_STEEL).get());
        var builder = craft(h, "jetpack_break", plastic, basic, plastic, dura, lift, dura, plastic, ItemStack.EMPTY, plastic);
        var motor = stack(ModItems.MOTOR.get());
        var bolt = stack(ModItems.BOLT_DURA.get());
        var vector = craft(h, "jetpack_vector", tank, advanced, tank, motor, builder, motor, bolt, ItemStack.EMPTY, bolt);
        var saturnite = stack(ModItems.PLATE_SATURNITE.get());
        var desh = stack(ModItems.getIngot(ModIngots.DESH).get());
        var boost = craft(h, "jetpack_boost", saturnite, advanced, saturnite, desh, vector, desh, saturnite,
                stack(ModItems.PLATE_CAST_COPPER.get()), saturnite);
        var packs = List.of(lift, builder, vector, boost);
        for (int i = 0; i < packs.size(); i++) {
            var pack = packs.get(i);
            var item = (PortableJetpackItem) pack.getItem();
            var cap = pack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
            var valid = new FluidStack(item.profile.fuel(), item.profile.capacity + 1);
            var invalid = new FluidStack(i == 3 ? ModFluids.KEROSENE.getSource() : ModFluids.BALEFIRE.getSource(), 1_000);
            h.assertTrue(item.profile == Profile.values()[i] && pack.getMaxStackSize() == 1 && item.fuel(pack) == 0
                            && cap.fill(invalid, FluidAction.EXECUTE) == 0
                            && cap.fill(valid, FluidAction.SIMULATE) == item.profile.capacity && item.fuel(pack) == 0
                            && cap.fill(valid, FluidAction.EXECUTE) == item.profile.capacity
                            && cap.fill(valid, FluidAction.EXECUTE) == 0 && cap.drain(1_000, FluidAction.EXECUTE).isEmpty(),
                    "Wrong fuel, capacity, simulation, or drain behavior for " + item.profile);
            h.assertTrue(item.fuel(ItemStack.of(pack.save(new CompoundTag()))) == item.profile.capacity, "Tank did not survive NBT round-trip");
        }

        var reserve = produceReserve(h);
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 3, 1)));
        player.setGameMode(GameType.SURVIVAL);
        try {
            var fresh = stack(ModItems.JETPACK_FLY.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, fresh);
            fresh.getItem().use(h.getLevel(), player, InteractionHand.MAIN_HAND);
            h.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.JETPACK_FLY.get()), "Normal item use did not wear the pack");
            var jet = (PortableJetpackItem) ModItems.JETPACK_FLY.get();
            var portable = stack(jet);
            var barrel = stack(ModItems.FLUID_BARREL.get());
            var kerosene = new FluidStack(ModFluids.KEROSENE.getSource(), 750);
            h.assertTrue(barrel.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new)
                    .fill(kerosene, FluidAction.EXECUTE) == 750, "Test barrel refused Kerosene");
            player.setItemInHand(InteractionHand.MAIN_HAND, portable);
            player.setItemInHand(InteractionHand.OFF_HAND, barrel);
            player.setShiftKeyDown(true);
            jet.use(h.getLevel(), player, InteractionHand.MAIN_HAND);
            player.setShiftKeyDown(false);
            h.assertTrue(jet.fuel(portable) == 750 && player.getOffhandItem().is(ModItems.FLUID_BARREL.get())
                    && player.getOffhandItem().getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new)
                            .getFluidInTank(0).isEmpty(), "Sneak-use did not exchange a real fluid container's 750 mB");
            var table = new ArmorTableMenu(1, player.getInventory(), player.blockPosition());
            var center = table.getSlot(ArmorTableMenu.SLOT_ARMOR_IN);
            var mount = table.getSlot(ArmorModificationHelper.plate_only);
            center.set(stack(Items.IRON_CHESTPLATE));
            h.assertTrue(mount.mayPlace(portable) && !ArmorModificationHelper.isApplicable(stack(Items.IRON_HELMET), portable), "Wrong mount slot");
            mount.set(stack(ModItems.JETPACK_FLY.get()));
            var chest = center.remove(1);
            player.setItemSlot(EquipmentSlot.CHEST, chest);
            player.setItemInHand(InteractionHand.MAIN_HAND, reserve);
            reserve.getItem().use(h.getLevel(), player, InteractionHand.MAIN_HAND);
            var stored = PortableJetpackItem.equipped(ItemStack.of(chest.save(new CompoundTag())));
            h.assertTrue(player.getMainHandItem().isEmpty() && stored != null && stored.installed()
                            && stored.item().fuel(stored.pack()) == 1_000, "Paid reserve failed to fill the synchronized fitted pack");
            player.setItemSlot(EquipmentSlot.CHEST, boost);
            var spare = stack(ModItems.JETPACK_TANK.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, spare);
            spare.getItem().use(h.getLevel(), player, InteractionHand.MAIN_HAND);
            h.assertTrue(player.getMainHandItem().getCount() == 1, "Wrong fuel consumed the Kerosene reserve");
        } finally { player.discard(); }
        MainRegistry.LOGGER.info("HBM_PORTABLE_JETPACK_CRAFT_PASS originalRecipes=5 paidReserve=true fit=true equip=true capabilities=true savedFuel=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ppe_portable_jetpack_flight", timeoutTicks = 50)
    public static void fourModesSpendFiniteFuelAndExpire(GameTestHelper h) {
        var packs = List.of(ModItems.JETPACK_FLY.get(), ModItems.JETPACK_BREAK.get(), ModItems.JETPACK_VECTOR.get(), ModItems.JETPACK_BOOST.get());
        var pilots = packs.stream().map(item -> {
            var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 12, 1)));
            player.setGameMode(GameType.SURVIVAL);
            var stack = stack(item);
            var pack = (PortableJetpackItem) item;
            pack.fill(stack, new FluidStack(pack.profile.fuel(), 1), true);
            player.setItemSlot(EquipmentSlot.CHEST, stack);
            player.setOnGround(false);
            player.setYRot(0);
            return player;
        }).toList();
        var burns = new int[]{5, 10, 3, 1};
        for (int i = 0; i <= 12; i++) {
            final int tick = i;
            h.runAfterDelay(i + 1, () -> {
                for (int variant = 0; variant < 4; variant++) {
                    var player = pilots.get(variant);
                    player.setDeltaMovement(variant == 1 ? new Vec3(0, -.6, 0) : Vec3.ZERO);
                    player.fallDistance = 4;
                    if (tick == 0) PortableJetpackFlight.acceptInput(player, true, variant != 1);
                    h.assertTrue(PortableJetpackFlight.tick(player) == (tick < burns[variant]), "Wrong finite burn on tick " + tick + " variant " + variant);
                    if (tick == 0) {
                        Vec3 motion = player.getDeltaMovement();
                        double expectedY = variant == 1 ? -.5 : .1;
                        double expectedZ = variant == 2 ? .1 : variant == 3 ? .25 : 0;
                        h.assertTrue(Math.abs(motion.y - expectedY) < .0001 && Math.abs(motion.z - expectedZ) < .0001,
                                "Wrong thrust or braking direction on variant " + variant + ": " + motion);
                        h.assertTrue(!PortableJetpackFlight.tick(player), "Multiple callbacks granted extra thrust in one tick");
                    }
                    if (tick == 12) {
                        var equipped = PortableJetpackItem.equipped(player.getItemBySlot(EquipmentSlot.CHEST));
                        equipped.item().fill(equipped.pack(), new FluidStack(equipped.item().profile.fuel(), 1), true);
                        h.assertTrue(!PortableJetpackFlight.tick(player), "Expired input restarted a refuelled pack");
                        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                        PortableJetpackFlight.acceptInput(player, true, true);
                        h.assertTrue(!PortableJetpackFlight.tick(player), "Thrust with no worn pack");
                        player.discard();
                    }
                }
                if (tick == 12) {
                    MainRegistry.LOGGER.info("HBM_PORTABLE_JETPACK_FLIGHT_PASS profiles=4 paidTicks=5/10/3/1 noDoubleTick=true expires=true noPack=true");
                    h.succeed();
                }
            });
        }
    }

    private static ItemStack produceReserve(GameTestHelper h) {
        var pos = new BlockPos(1, 2, 1);
        h.setBlock(pos, ModBlocks.CHEMICAL_PLANT.get());
        var plant = (MachineChemicalPlantBlockEntity) h.getBlockEntity(pos);
        var recipe = (ChemicalPlantRecipe) h.getLevel().getRecipeManager().byKey(RefStrings.resourceLocation("chemplant/fill_jetpack_reserve")).orElseThrow();
        plant.setSelectedRecipe(recipe.getId());
        plant.getInventory().setStackInSlot(4, new ItemStack(ModItems.PLATE_STEEL.get(), 2));
        plant.getInventory().setStackInSlot(5, new ItemStack(ModItems.BOLT_STEEL.get(), 2));
        var input = plant.getInputTanks()[0];
        input.fillMb(ModFluids.KEROSENE.getSource(), 1_000);
        var energy = plant.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for (int i = 0; i < recipe.getDuration(); i++) {
            h.assertTrue(energy.receiveEnergy(recipe.getPowerConsumption(), false) == recipe.getPowerConsumption(), "Chemical Plant did not accept FE");
            MachineChemicalPlantBlockEntity.tick(h.getLevel(), h.absolutePos(pos), plant.getBlockState(), plant);
        }
        var output = plant.getInventory().getStackInSlot(7).copy();
        h.assertTrue(output.is(ModItems.JETPACK_TANK.get()) && output.getCount() == 1 && input.getFill() == 0
                        && plant.getInventory().getStackInSlot(4).isEmpty() && plant.getInventory().getStackInSlot(5).isEmpty(),
                "Reserve was not produced from two plates, two bolts, and exactly 1,000 mB");
        return output;
    }

    private static ItemStack stack(Item item) { return new ItemStack(item); }

    private static ItemStack craft(GameTestHelper h, String path, ItemStack... inputs) {
        var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 3, 3);
        for (int i = 0; i < inputs.length; i++) grid.setItem(i, inputs[i].copy());
        var recipe = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow();
        h.assertTrue(recipe.getId().equals(RefStrings.resourceLocation("armor/" + path)), "Recipe changed: " + recipe.getId());
        return recipe.assemble(grid, h.getLevel().registryAccess());
    }
}
