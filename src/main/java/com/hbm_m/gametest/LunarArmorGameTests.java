package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.AnvilBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.LunarArmor;
import com.hbm_m.powerarmor.ModArmorFSB;
import com.hbm_m.powerarmor.PowerArmorClientState;
import com.hbm_m.util.ArmorUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class LunarArmorGameTests {
    private static final ResourceLocation PLATING = ResourceLocation.fromNamespaceAndPath("hbm_m", "anvil/nuclear/craft_plate_armor_lunar");
    private LunarArmorGameTests() {}

    static List<Item> pieces() { return List.of(ModItems.BJ_HELMET.get(), ModItems.BJ_PLATE.get(), ModItems.BJ_LEGS.get(), ModItems.BJ_BOOTS.get()); }

    static void equip(Player wearer, long charge) {
        for (int i = 0; i < 4; i++) {
            var stack = new ItemStack(pieces().get(i));
            if (charge > 0) ((LunarArmor) stack.getItem()).setCharge(stack, charge);
            wearer.setItemSlot(EnvironmentSuitGameTests.SLOTS[i], stack);
        }
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "lunar_armor")
    public static void lunarOriginalAnvilAndFourRecipes(GameTestHelper h) {
        var wearer = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        var anvilPos = new BlockPos(2, 1, 2);
        var star = ModItems.getIngot(ModIngots.STARMETAL).get();
        try {
            var inventory = wearer.getInventory();
            inventory.setItem(0, new ItemStack(ModItems.PLATE_GUNSTEEL.get(), 41));
            inventory.setItem(1, new ItemStack(star, 11));
            inventory.setItem(2, new ItemStack(ModItems.WIRE_MAGNETIZED_TUNGSTEN.get(), 64));
            inventory.setItem(3, new ItemStack(ModItems.WIRE_MAGNETIZED_TUNGSTEN.get(), 20));
            h.setBlock(anvilPos, ModBlocks.ANVIL_DESH.get());
            var anvil = (AnvilBlockEntity) h.getBlockEntity(anvilPos);
            anvil.setSelectedRecipeId(PLATING);
            var original = inventory.save(new ListTag());
            h.assertTrue(!anvil.craft(wearer, true) && original.equals(inventory.save(new ListTag())), "Anvil accepted Lunar Plating below tier four");
            h.setBlock(anvilPos, Blocks.AIR);
            h.setBlock(anvilPos, ModBlocks.ANVIL_FERROURANIUM.get());
            anvil = (AnvilBlockEntity) h.getBlockEntity(anvilPos);
            anvil.setSelectedRecipeId(PLATING);
            h.assertTrue(anvil.craft(wearer, true), "Tier-four anvil did not make Lunar Plating");
            h.assertTrue(count(inventory.items, ModItems.PLATE_ARMOR_LUNAR.get()) == 10 && count(inventory.items, ModItems.PLATE_GUNSTEEL.get()) == 1
                    && count(inventory.items, star) == 1 && count(inventory.items, ModItems.WIRE_MAGNETIZED_TUNGSTEN.get()) == 4,
                    "Lunar Plating did not charge its exact grouped material bill");
            var produced = inventory.items.stream().filter(s -> s.is(ModItems.PLATE_ARMOR_LUNAR.get())).findFirst().orElseThrow().copyWithCount(1);
            var motor = new ItemStack(ModItems.MOTOR_DESH.get());
            var advanced = new ItemStack(ModItems.ADVANCED_CIRCUIT.get());
            var starmetal = new ItemStack(ModBlocks.getIngotBlock(ModIngots.STARMETAL).get());
            var string = new ItemStack(Items.STRING);
            var e = ItemStack.EMPTY;
            var rows = List.of(
                    List.of(string, new ItemStack(Items.BLACK_WOOL), string, e, advanced, e, e, new ItemStack(star), e),
                    List.of(produced, e, produced, motor, new ItemStack(ModItems.STARMETAL_CHESTPLATE.get()), motor, produced, advanced, produced),
                    List.of(motor, starmetal, motor, produced, new ItemStack(ModItems.STARMETAL_LEGGINGS.get()), produced, produced, e, produced),
                    List.of(produced, e, produced, starmetal, new ItemStack(ModItems.STARMETAL_BOOTS.get()), starmetal, e, e, e));
            var suffix = List.of("helmet", "plate", "legs", "boots");
            for (int i = 0; i < rows.size(); i++) {
                var stack = WatzProgressionGameTests.craft(h, "armor/bj_" + suffix.get(i), rows.get(i));
                h.assertTrue(stack.is(pieces().get(i)) && stack.getItem() instanceof LunarArmor
                        && ((LunarArmor) stack.getItem()).getEquipmentSlot() == EnvironmentSuitGameTests.SLOTS[i], "Wrong Lunar recipe result or slot");
                var armor = (LunarArmor) stack.getItem();
                var energy = stack.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
                h.assertTrue(armor.getMaxCharge(stack) == 10_000_000 && armor.getCharge(stack) == 0
                        && energy.receiveEnergy(20_000, true) == 10_000 && armor.getCharge(stack) == 0
                        && energy.receiveEnergy(20_000, false) == 10_000 && !energy.canExtract()
                        && armor.getCharge(ItemStack.of(stack.save(new CompoundTag()))) == 10_000, "Lunar cell is not an independent saved FE input");
            }
        } finally {
            wearer.discard();
        }
        MainRegistry.LOGGER.info("HBM_LUNAR_CRAFT_PASS tierFour=true exactBill=true originals=true savedFe=true");
        h.succeed();
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "lunar_armor_power", timeoutTicks = 385)
    public static void poweredLunarAbilitiesAndWarnedShutdown(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        var wearer = CompatibilityGameTests.makeTickedHeadlessPlayer(h, h.absolutePos(new BlockPos(2, 2, 2)));
        wearer.setGameMode(GameType.SURVIVAL);
        CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(wearer);
        equip(wearer, 0);
        h.runAtTickTime(110, () -> {
            h.assertTrue(wearer.isAlive() && wearer.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.BJ_HELMET.get())
                    && !LunarArmor.hasPoweredLunarSet(wearer) && Math.abs(HazmatRegistry.getResistance(wearer) - 1F) < .001,
                    "Never-powered wear triggered shutdown or lost passive shielding");
            equip(wearer, 100_000);
            wearer.getItemBySlot(EquipmentSlot.HEAD).setHoverName(Component.literal("Lunar fixture"));
            wearer.getFoodData().setFoodLevel(10);
        });
        h.runAtTickTime(133, () -> {
            var speed = wearer.getEffect(MobEffects.MOVEMENT_SPEED);
            var jump = wearer.getEffect(MobEffects.JUMP);
            h.assertTrue(LunarArmor.hasPoweredLunarSet(wearer) && PowerArmorClientState.canUseVats(wearer)
                    && PowerArmorClientState.canUseThermal(wearer) && speed != null && speed.getAmplifier() == 1
                    && jump != null && jump.getAmplifier() == 0 && wearer.getFoodData().getFoodLevel() > 10
                    && Math.abs(HazmatRegistry.getResistance(wearer) - 1.2F) < .001 && !ArmorUtil.checkForHazmat(wearer),
                    "Lunar mobility, powered radiation bonus, saturation, or optics didn't match the source");
            var boots = wearer.getItemBySlot(EquipmentSlot.FEET);
            long before = ((LunarArmor) boots.getItem()).getCharge(boots);
            h.assertTrue(before < 100_000 && before >= 97_500, "Idle consumption did not debit exactly 100 per tick");
            var fall = new LivingFallEvent(wearer, 15, 1);
            MinecraftForge.EVENT_BUS.post(fall);
            h.assertTrue(fall.isCanceled() && ((LunarArmor) boots.getItem()).getCharge(boots) < before, "Powered fall protection did not pay energy");
            setBootCharge(wearer, 0);
        });
        h.runAtTickTime(150, () -> {
            var head = wearer.getItemBySlot(EquipmentSlot.HEAD);
            h.assertTrue(!PowerArmorClientState.canUseVats(wearer) && !PowerArmorClientState.canUseThermal(wearer)
                    && head.is(ModItems.BJ_HELMET.get()) && head.getOrCreateTag().getLong("hbm_lunar_shutdown_due") > h.getLevel().getGameTime(),
                    "Power loss did not shut optics off and warn before damage");
            setBootCharge(wearer, 100_000);
        });
        h.runAtTickTime(257, () -> {
            var head = wearer.getItemBySlot(EquipmentSlot.HEAD);
            h.assertTrue(wearer.isAlive() && head.is(ModItems.BJ_HELMET.get()) && !head.getOrCreateTag().contains("hbm_lunar_shutdown_due"),
                    "Recharging during the warning did not cancel it");
            wearer.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
            setBootCharge(wearer, 0);
        });
        h.runAtTickTime(280, () -> {
            var head = wearer.getItemBySlot(EquipmentSlot.HEAD);
            var reloaded = ItemStack.of(head.save(new CompoundTag()));
            h.assertTrue(reloaded.getOrCreateTag().getLong("hbm_lunar_shutdown_due") == head.getOrCreateTag().getLong("hbm_lunar_shutdown_due")
                    && reloaded.getOrCreateTag().contains("hbm_lunar_shutdown_due"), "Pending shutdown didn't survive item reload");
            wearer.setItemSlot(EquipmentSlot.HEAD, reloaded);
        });
        h.runAtTickTime(372, () -> {
            try {
                var inventory = wearer.getInventory().items;
                h.assertTrue(ModClothConfig.get().enableLunarShutdownPenalty && wearer.isAlive() && wearer.getHealth() > 0
                        && wearer.getOffhandItem().isEmpty() && wearer.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                        && count(inventory, ModItems.BJ_HELMET.get()) == 1
                        && inventory.stream().anyMatch(s -> s.is(ModItems.BJ_HELMET.get()) && s.getHoverName().getString().equals("Lunar fixture")),
                        "Warned shutdown must return exactly one original eyepatch and honor the native Totem revival");
                MainRegistry.LOGGER.info("HBM_LUNAR_POWER_PASS noEmptySetTrap=true poweredRad=true abilityLoss=true recoveryCancels=true graceSaved=true safeTotem=true");
                h.succeed();
            } finally {
                wearer.discard();
            }
        });
    }

    private static void setBootCharge(Player wearer, long energy) {
        var boots = wearer.getItemBySlot(EquipmentSlot.FEET);
        ((LunarArmor) boots.getItem()).setCharge(boots, energy);
    }

    private static int count(List<ItemStack> stacks, Item item) {
        return stacks.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }
}
