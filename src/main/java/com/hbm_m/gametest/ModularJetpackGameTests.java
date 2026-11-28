package com.hbm_m.gametest;

import com.hbm_m.armormod.item.ModularJetpackItem;
import com.hbm_m.armormod.item.ModularJetpackItem.Group;
import com.hbm_m.armormod.item.ModularJetpackItem.Part;
import com.hbm_m.armormod.item.PortableJetpackItem;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.PortableJetpackFlight;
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
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe_transplant")
@PrefixGameTestTemplate(false)
public final class ModularJetpackGameTests {
    @GameTest(template = "empty", batch = "ppe_modular_jetpack")
    public static void recipesPartsFuelAndFittedSave(GameTestHelper h) {
        var frame = craft(h, ModItems.JETPACK_MODULAR.get(), "jetpack_modular");
        for (var part : Part.values()) craft(h, ModItems.JETPACK_PARTS.get(part).get(), part.registryPath());
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 6, 1)));
        player.setGameMode(GameType.SURVIVAL);
        try {
            var item = (ModularJetpackItem) frame.getItem();
            var cap = frame.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
            var coalGas = new FluidStack(ModFluids.COALGAS.getSource(), 2_000);
            var kerosene = new FluidStack(ModFluids.KEROSENE.getSource(), 10_000);
            var jetFuel = new FluidStack(ModFluids.KEROSENE_REFORM.getSource(), 10_000);
            h.assertTrue(cap.getTankCapacity(0) == 0 && cap.fill(coalGas, FluidAction.EXECUTE) == 0,
                    "An empty frame accepted fuel");
            player.setItemInHand(InteractionHand.MAIN_HAND, frame);
            item.use(h.getLevel(), player, InteractionHand.MAIN_HAND);
            h.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).is(item), "Frame could not be worn");
            frame = player.getItemBySlot(EquipmentSlot.CHEST);
            cap = frame.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
            h.assertTrue(!usePart(h, player, Part.EXTENSION_TANKS) && usePart(h, player, Part.TANK_COALGAS),
                    "Extension installed without a tank or the normal install failed");
            h.assertTrue(cap.getTankCapacity(0) == 1_000 && cap.fill(coalGas, FluidAction.SIMULATE) == 1_000
                            && item.fuel(frame) == 0 && cap.fill(coalGas, FluidAction.EXECUTE) == 1_000,
                    "Original coal gas capacity or exact simulation/commit changed");
            h.assertTrue(!usePart(h, player, Part.TANK_COALGAS) && item.fuel(frame) == 1_000
                            && usePart(h, player, Part.EXTENSION_TANKS) && cap.getTankCapacity(0) == 7_000,
                    "Identical part was charged twice or extension incorrectly replaced tank");
            int refunded = countPart(player, Part.TANK_COALGAS);
            h.assertTrue(usePart(h, player, Part.TANK_KEROSENE) && countPart(player, Part.TANK_COALGAS) == refunded + 1
                            && cap.getTankCapacity(0) == 8_000 && item.fuel(frame) == 0
                            && cap.fill(coalGas, FluidAction.EXECUTE) == 0 && cap.fill(kerosene, FluidAction.EXECUTE) == 8_000,
                    "Tank swap did not refund once, purge and switch capacity/fuel");

            var chest = new ItemStack(Items.IRON_CHESTPLATE);
            h.assertTrue(ArmorModificationHelper.isApplicable(chest, frame)
                    && !ArmorModificationHelper.isApplicable(new ItemStack(Items.IRON_HELMET), frame), "Invalid mount scope");
            ArmorModificationHelper.applyMod(chest, frame);
            player.setItemSlot(EquipmentSlot.CHEST, chest);
            h.assertTrue(usePart(h, player, Part.TANK_JETFUEL) && usePart(h, player, Part.THRUSTERS)
                            && usePart(h, player, Part.THRUSTER_LARGE) && usePart(h, player, Part.STABILIZER)
                            && usePart(h, player, Part.WINGS) && countPart(player, Part.THRUSTERS) == 1
                            && countPart(player, Part.STABILIZER) == 1, "Nested modification did not replace and refund modules");
            var fitted = PortableJetpackItem.equipped(chest);
            h.assertTrue(fitted != null && fitted.installed() && fitted.item().fuel(fitted.pack()) == 0
                    && fitted.item().capacity(fitted.pack()) == 10_000
                    && fitted.item().fill(fitted.pack(), jetFuel, true) == 10_000, "Nested stack refused reformed kerosene after swap");
            fitted.commit();
            var saved = PortableJetpackItem.equipped(ItemStack.of(chest.save(new CompoundTag())));
            var loadout = ModularJetpackItem.loadout(saved.pack());
            h.assertTrue(loadout.tank() == Part.TANK_JETFUEL && loadout.thruster() == Part.THRUSTER_LARGE
                            && loadout.control() == Part.WINGS && loadout.extension() && saved.item().fuel(saved.pack()) == 10_000
                            && saved.pack().getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new)
                                .drain(1, FluidAction.EXECUTE).isEmpty(), "Modules, tank or fill-only rules lost in save");
        } finally { player.discard(); }
        MainRegistry.LOGGER.info("HBM_MODULAR_JETPACK_CRAFT_PASS recipes=9 modules=8 tankProfiles=3 fitted=true save=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ppe_modular_jetpack", timeoutTicks = 50)
    public static void serverThrustRequiresPartsAndFiniteFuel(GameTestHelper h) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 9, 1)));
        player.setGameMode(GameType.SURVIVAL);
        var frame = new ItemStack(ModItems.JETPACK_MODULAR.get());
        var item = (ModularJetpackItem) frame.getItem();
        player.setItemSlot(EquipmentSlot.CHEST, frame);
        player.setOnGround(false);
        player.setYRot(0);
        player.setXRot(0);
        usePart(h, player, Part.TANK_KEROSENE);
        item.fill(frame, new FluidStack(ModFluids.KEROSENE.getSource(), 1), true);
        PortableJetpackFlight.acceptInput(player, true, true);
        h.assertTrue(!PortableJetpackFlight.tick(player) && item.fuel(frame) == 1, "Incomplete frame burned fuel or applied motion");
        usePart(h, player, Part.THRUSTERS);
        usePart(h, player, Part.STABILIZER);
        for (int i = 0; i <= 3; i++) {
            final int tick = i;
            h.runAfterDelay(i + 1, () -> {
                player.setDeltaMovement(Vec3.ZERO);
                if (tick == 0) PortableJetpackFlight.acceptInput(player, true, true);
                h.assertTrue(PortableJetpackFlight.tick(player) == (tick < 3),
                        "Expected three paid thruster ticks from one mB");
                if (tick < 3) {
                    h.assertTrue(Math.abs(player.getDeltaMovement().y - .1) < .0001 && item.fuel(frame) == 0,
                            "Stabilizer failed vertical acceleration or did not spend fuel");
                    h.assertTrue(!PortableJetpackFlight.tick(player), "Duplicate same-tick thrust");
                }
                if (tick == 3) {
                    usePart(h, player, Part.THRUSTER_LARGE);
                    usePart(h, player, Part.WINGS);
                    h.assertTrue(ModularJetpackItem.part(frame, Group.CONTROL) == Part.WINGS
                                    && !PortableJetpackFlight.tick(player), "Swapped module reused its old input");
                }
            });
        }
        h.runAfterDelay(6, () -> {
            try {
                player.setDeltaMovement(new Vec3(0, -.7, 0));
                PortableJetpackFlight.acceptInput(player, true, false);
                h.assertTrue(PortableJetpackFlight.tick(player) && player.getDeltaMovement().z > 0
                        && player.getDeltaMovement().y > -.7 && item.fuel(frame) == 0, "The wings did not convert falling motion into a glide");
                player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                h.assertTrue(!PortableJetpackFlight.tick(player), "Flight continued after unequip");
                MainRegistry.LOGGER.info("HBM_MODULAR_JETPACK_FLIGHT_PASS finiteFuel=true incompleteDenied=true flightModes=true glide=true");
                h.succeed();
            } finally { player.discard(); }
        });
    }

    private static boolean usePart(GameTestHelper h, Player player, Part part) {
        var partItem = new ItemStack(ModItems.JETPACK_PARTS.get(part).get());
        player.setItemInHand(InteractionHand.MAIN_HAND, partItem);
        var use = partItem.getItem().use(h.getLevel(), player, InteractionHand.MAIN_HAND);
        h.assertTrue(use.getResult().consumesAction() == partItem.isEmpty(), "Part not consumed exactly once: " + part);
        return use.getResult().consumesAction();
    }

    private static int countPart(Player player, Part part) {
        var item = ModItems.JETPACK_PARTS.get(part).get();
        return (int) player.getInventory().items.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static ItemStack craft(GameTestHelper h, Item result, String path) {
        var recipe = (ShapedRecipe) h.getLevel().getRecipeManager().byKey(RefStrings.resourceLocation("armor/" + path)).orElseThrow();
        var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 3, 3);
        for (int i = 0; i < recipe.getIngredients().size(); i++) {
            var ingredient = recipe.getIngredients().get(i);
            if (ingredient.isEmpty()) continue;
            var example = java.util.Arrays.stream(ingredient.getItems()).filter(stack -> !stack.isEmpty()).findFirst().orElseThrow();
            grid.setItem((i / recipe.getWidth()) * 3 + (i % recipe.getWidth()), example.copy());
        }
        h.assertTrue(recipe.matches(grid, h.getLevel()), "Crafting recipe malformed: " + path);
        var output = recipe.assemble(grid, h.getLevel().registryAccess());
        h.assertTrue(output.is(result) && output.getCount() == 1, "Wrong crafting result for " + path);
        return output;
    }
}
