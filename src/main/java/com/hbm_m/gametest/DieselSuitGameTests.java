package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineFluidTankBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.DieselSuitArmor;
import com.hbm_m.powerarmor.FluidFueledArmor;
import com.hbm_m.powerarmor.ModArmorFSB;
import com.hbm_m.powerarmor.PowerArmorClientState;
import com.hbm_m.util.ArmorUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class DieselSuitGameTests {
    private DieselSuitGameTests() {}

    static List<Item> pieces() {
        return List.of(ModItems.DIESELSUIT_HELMET.get(), ModItems.DIESELSUIT_PLATE.get(),
                ModItems.DIESELSUIT_LEGS.get(), ModItems.DIESELSUIT_BOOTS.get());
    }

    static FluidStack diesel(int amount) { return new FluidStack(ModFluids.DIESEL.getSource(), amount); }
    static FluidStack cracked(int amount) { return new FluidStack(ModFluids.DIESEL_CRACK.getSource(), amount); }

    static void equip(Player player, int amount) {
        var items = pieces();
        for (int i = 0; i < items.size(); i++) {
            var stack = new ItemStack(items.get(i));
            var cell = SteamSuitGameTests.cell(stack);
            for (int remaining = amount; remaining > 0; remaining -= FluidFueledArmor.FILL_RATE) {
                cell.fill(diesel(remaining), FluidAction.EXECUTE);
            }
            player.setItemSlot(EnvironmentSuitGameTests.SLOTS[i], stack);
        }
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "dieselsuit_crafting")
    public static void originalFourCraftsCreateEmptyDieselCells(GameTestHelper h) {
        var steel = new ItemStack(ModItems.getIngot(ModIngots.STEEL).get());
        var wool = new ItemStack(Items.RED_WOOL);
        var analog = new ItemStack(ModItems.ANALOG_CIRCUIT.get());
        var motor = new ItemStack(ModItems.MOTOR.get());
        var empty = ItemStack.EMPTY;
        var rows = List.of(
                List.of(wool, empty, wool, wool, empty, wool, steel, analog, steel),
                List.of(wool, empty, wool, analog, new ItemStack(ModBlocks.DIESELGEN.get()), analog, steel, wool, steel),
                List.of(motor, empty, motor, steel, empty, steel, wool, empty, wool),
                List.of(wool, empty, wool, steel, empty, steel, empty, empty, empty));
        var suffixes = List.of("helmet", "plate", "legs", "boots");
        for (int i = 0; i < rows.size(); i++) {
            var stack = WatzProgressionGameTests.craft(h, "armor/dieselsuit_" + suffixes.get(i), rows.get(i));
            h.assertTrue(stack.is(pieces().get(i)) && stack.getItem() instanceof DieselSuitArmor armor
                            && armor.getEquipmentSlot() == EnvironmentSuitGameTests.SLOTS[i] && stack.getCount() == 1,
                    "Wrong Diesel Suit item or armor slot: " + suffixes.get(i));
            var cell = SteamSuitGameTests.cell(stack);
            h.assertTrue(FluidFueledArmor.getFuel(stack) == 0 && cell.getTankCapacity(0) == 64_000
                    && !stack.getCapability(ForgeCapabilities.ENERGY).isPresent()
                    && cell.fill(cracked(900), FluidAction.SIMULATE) == 500 && !stack.hasTag(), "Fuel simulation mutated the armor or disagreed with capacity");
            h.assertTrue(cell.fill(new FluidStack(Fluids.WATER, 500), FluidAction.EXECUTE) == 0
                            && cell.fill(new FluidStack(ModFluids.DIESEL_CRACK_REFORM.getSource(), 500), FluidAction.EXECUTE) == 0
                            && cell.fill(SteamSuitGameTests.steam(500), FluidAction.EXECUTE) == 0
                            && cell.fill(diesel(700), FluidAction.EXECUTE) == 500
                            && cell.fill(cracked(251), FluidAction.EXECUTE) == 251 && cell.drain(751, FluidAction.EXECUTE).isEmpty(),
                    "Fuel restriction, blending or in-place fill contract failed");
            var restored = ItemStack.of(stack.save(new CompoundTag()));
            var restoredCell = SteamSuitGameTests.cell(restored);
            h.assertTrue(FluidFueledArmor.getFuel(restored) == 751 && restoredCell.getFluidInTank(0).getFluid() == ModFluids.DIESEL.getSource(),
                    "Saved Diesel Suit lost its mixed combustible fuel units");
            while (FluidFueledArmor.getFuel(restored) < 64_000) {
                if (restoredCell.fill(cracked(500), FluidAction.EXECUTE) == 0) throw new AssertionError("Cannot fill remaining capacity");
            }
            h.assertTrue(restoredCell.fill(diesel(1), FluidAction.EXECUTE) == 0 && FluidFueledArmor.getFuel(stack) == 751,
                    "Capacity overflow or the copied cell mutated the original");
        }
        MainRegistry.LOGGER.info("HBM_DIESELSUIT_CRAFT_PASS fourOriginalRecipes=true twoAllowedFuels=true noFE=true saved=true inputOnly=true");
        h.succeed();
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "dieselsuit_refill")
    public static void finiteCrackedDieselFillsArmorInRealBarrel(GameTestHelper h) {
        var pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, ModBlocks.BARREL_STEEL.get());
        var barrel = (MachineFluidTankBlockEntity) h.getBlockEntity(pos);
        var tank = barrel.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(tank.fill(cracked(2_211), FluidAction.EXECUTE) == 2_211, "Cracked diesel did not enter the real barrel");
        int input = MachineFluidTankBlockEntity.SLOT_UNLOAD_IN;
        barrel.getItemHandler().setStackInSlot(input, new ItemStack(ModItems.DIESELSUIT_PLATE.get()));
        h.succeedWhen(() -> {
            h.assertTrue(tank.getFluidInTank(0).isEmpty() && FluidFueledArmor.getFuel(barrel.getItemHandler().getStackInSlot(input)) == 2_211
                    && barrel.getItemHandler().getStackInSlot(MachineFluidTankBlockEntity.SLOT_UNLOAD_OUT).isEmpty(), "Refilling lost or duplicated cracked diesel");
            MainRegistry.LOGGER.info("HBM_DIESELSUIT_BARREL_PASS realBarrel=true finiteFuel=2211 armorStaysInSlot=true");
        });
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "dieselsuit_protection")
    public static void dieselPoweredAbilitiesNeedFourFullSetPieces(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        var player = CompatibilityGameTests.makeTickedHeadlessPlayer(h, h.absolutePos(new BlockPos(2, 2, 2)));
        player.setGameMode(GameType.SURVIVAL);
        equip(player, 2_000);
        h.runAfterDelay(13, () -> {
            var speed = player.getEffect(MobEffects.MOVEMENT_SPEED);
            var jump = player.getEffect(MobEffects.JUMP);
            h.assertTrue(PowerArmorClientState.canUseVats(player) && PowerArmorClientState.canUseThermal(player)
                    && speed != null && speed.getAmplifier() == 2 && jump != null && jump.getAmplifier() == 2,
                    "Fueled suit didn't enable the original mobility and optics");
            h.assertTrue(!ArmorUtil.checkForHazmat(player) && !ArmorUtil.checkAsbestosChestProtection(player)
                    && player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= .99, "Diesel Suit gained an unrelated seal or lost bracing");
            for (var stack : player.getArmorSlots()) {
                int fuel = FluidFueledArmor.getFuel(stack);
                h.assertTrue(fuel < 2_000 && fuel >= 1_998, "The engine's idle cost was not exactly one per cell every ten ticks");
            }
            var boots = player.getItemBySlot(EquipmentSlot.FEET);
            int fueled = FluidFueledArmor.getFuel(boots);
            CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(player);
            h.assertTrue(player.hurt(h.getLevel().damageSources().cactus(), 8) && FluidFueledArmor.getFuel(boots) == fueled - 100,
                    "Damage did not debit two units of impact wear");
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.DIESELSUIT_BOOTS.get()));
            h.assertTrue(FluidFueledArmor.wearsFluidSuit(player) && !ModArmorFSB.hasFSBArmor(player)
                    && !PowerArmorClientState.canUseVats(player) && !PowerArmorClientState.canUseThermal(player),
                    "An unpowered piece didn't stop the optics immediately");
            var mixed = new ItemStack(ModItems.STEAMSUIT_BOOTS.get());
            SteamSuitGameTests.cell(mixed).fill(SteamSuitGameTests.steam(500), FluidAction.EXECUTE);
            player.setItemSlot(EquipmentSlot.FEET, mixed);
            h.assertFalse(FluidFueledArmor.wearsFluidSuit(player), "Steam boots formed a mixed Diesel set");
            h.runAfterDelay(23, () -> {
                h.assertTrue(!player.hasEffect(MobEffects.MOVEMENT_SPEED) && !player.hasEffect(MobEffects.JUMP), "Mixed suit refreshed the mobility effects");
                player.discard();
                MainRegistry.LOGGER.info("HBM_DIESELSUIT_PPE_PASS idle=true actualDamage=true speedIII=true jumpIII=true optics=true noFalseSeal=true mixedRejected=true");
                h.succeed();
            });
        });
    }
}
