package com.hbm_m.gametest;

import java.util.List;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.hazard.type.HazardTypeBlinding;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.main.MainRegistry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class RespiratorGameTests {
    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "respirator_lifecycle")
    public static void recipesInstallationSwapRemovalAndGlare(GameTestHelper h) {
        for (var id : List.of("gas_mask", "gas_mask_m65", "gas_mask_mono", "gas_mask_olde", "goggles", "mask_rag", "mask_piss",
                "gas_mask_filter", "gas_mask_filter_rag", "gas_mask_filter_piss", "gas_mask_filter_mono", "gas_mask_filter_combo",
                "rag", "rag_damp", "rag_piss", "catalyst_clay")) {
            var recipe = h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm_m", "armor/" + id)).orElseThrow();
            var result = recipe.getResultItem(h.getLevel().registryAccess());
            h.assertTrue(!recipe.isIncomplete() && !result.isEmpty()
                    && BuiltInRegistries.ITEM.getKey(result.getItem()).getPath().equals(id), "Missing ingredient or result: " + id);
        }

        ServerPlayer player = player(h, new BlockPos(1, 1, 1));
        try {
            ItemStack mask = new ItemStack(ModItems.GAS_MASK.get());
            player.setItemSlot(EquipmentSlot.HEAD, mask);
            install(h, player, ModItems.GAS_MASK_FILTER.get(), 99);
            h.assertTrue(RespiratorItem.getFilter(mask).getDamageValue() == 99, "Installation did not preserve wear");
            h.assertTrue(RespiratorItem.getFilter(ItemStack.of(mask.save(new CompoundTag()))).getDamageValue() == 99,
                    "Filter wear was lost during item serialization");
            install(h, player, ModItems.GAS_MASK_FILTER_COMBO.get(), 12);
            h.assertTrue(count(player, ModItems.GAS_MASK_FILTER.get(), 99) == 1
                            && count(player, ModItems.GAS_MASK_FILTER_COMBO.get(), 12) == 0,
                    "Swapping duplicated or lost a cartridge");
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.MAIN_HAND, mask);
            player.setShiftKeyDown(true);
            player.gameMode.useItem(player, h.getLevel(), mask, InteractionHand.MAIN_HAND);
            player.setShiftKeyDown(false);
            h.assertTrue(RespiratorItem.getFilter(mask).isEmpty() && count(player, ModItems.GAS_MASK_FILTER_COMBO.get(), 12) == 1,
                    "Sneak use didn't eject exactly one used filter");

            var blinding = new HazardTypeBlinding();
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.GOGGLES.get()));
            blinding.onUpdate(player, 40F, ItemStack.EMPTY);
            h.assertFalse(player.hasEffect(MobEffects.BLINDNESS), "Goggles did not block HBM-item glare");
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            blinding.onUpdate(player, 40F, ItemStack.EMPTY);
            h.assertTrue(player.hasEffect(MobEffects.BLINDNESS), "An ordinary iron helmet gained HBM glare protection");
        } finally {
            h.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        }
        h.succeed();
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "respirator_cloud", timeoutTicks = 85)
    public static void wornFilterBlocksActualCloudUntilExhaustion(GameTestHelper h) {
        h.assertTrue(ModClothConfig.get().enableToxicGasHazard, "Respirator cloud test needs the default enabled gas hazard");
        ServerPlayer protectedPlayer = player(h, new BlockPos(1, 1, 1));
        ServerPlayer incompatiblePlayer = player(h, new BlockPos(3, 1, 1));
        ServerPlayer noFilterPlayer = player(h, new BlockPos(5, 1, 1));
        var mask = new ItemStack(ModItems.LIQUIDATOR_HELMET.get());
        protectedPlayer.setItemSlot(EquipmentSlot.HEAD, mask);
        var filter = ModItems.GAS_MASK_FILTER.get();
        install(h, protectedPlayer, filter, new ItemStack(filter).getMaxDamage() - 1);
        var incompatible = new ItemStack(ModItems.GAS_MASK_MONO.get());
        incompatiblePlayer.setItemSlot(EquipmentSlot.HEAD, incompatible);
        install(h, incompatiblePlayer, ModItems.GAS_MASK_FILTER_COMBO.get(), 0);
        noFilterPlayer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.GAS_MASK.get()));
        float protectedHealth = ArmorGameTests.measuredHealth(protectedPlayer);
        float incompatibleHealth = ArmorGameTests.measuredHealth(incompatiblePlayer);
        float noFilterHealth = ArmorGameTests.measuredHealth(noFilterPlayer);
        for (ServerPlayer witness : List.of(protectedPlayer, incompatiblePlayer, noFilterPlayer)) {
            var cloud = ModEntities.ENTITY_MIST.get().create(h.getLevel());
            if (cloud == null) throw new AssertionError("HBM mist is not constructible");
            cloud.setPos(witness.getX(), witness.getY(), witness.getZ());
            cloud.setFluidType(FluidType.forFluid(ModFluids.PHOSGENE.getSource())).setArea(0.5F, 2F).setDuration(65);
            h.getLevel().addFreshEntity(cloud);
        }
        boolean[] passedProtectedPulse = {false};
        h.onEachTick(() -> {
            if (!passedProtectedPulse[0] && RespiratorItem.getFilter(mask).isEmpty()) {
                h.assertTrue(ArmorGameTests.measuredHealth(protectedPlayer) == protectedHealth, "Last cartridge use failed to block the pulse");
                passedProtectedPulse[0] = true;
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(passedProtectedPulse[0] && ArmorGameTests.measuredHealth(protectedPlayer) < protectedHealth,
                    "The worn mask did not block exactly the last paid pulse");
            h.assertTrue(ArmorGameTests.measuredHealth(incompatiblePlayer) < incompatibleHealth
                            && RespiratorItem.getFilter(incompatible).getDamageValue() == 0,
                    "Monoxide-only mask blocked lung gas or spent an incompatible filter");
            h.assertTrue(ArmorGameTests.measuredHealth(noFilterPlayer) < noFilterHealth, "Empty mask blocked the cloud");
            for (ServerPlayer witness : List.of(protectedPlayer, incompatiblePlayer, noFilterPlayer)) {
                h.getLevel().removePlayerImmediately(witness, Entity.RemovalReason.DISCARDED);
            }
            MainRegistry.LOGGER.info("HBM_RESPIRATOR_CLOUD_PASS actualMist=true filterExhaustion=true incompatibleMaskAndEmptyMaskUnprotected=true");
        });
    }

    private static ServerPlayer player(GameTestHelper h, BlockPos pos) {
        ServerPlayer player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(pos));
        player.setGameMode(GameType.SURVIVAL);
        CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(player);
        return player;
    }

    private static void install(GameTestHelper h, ServerPlayer player, Item item, int used) {
        ItemStack stack = new ItemStack(item);
        stack.setDamageValue(used);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItem(player, h.getLevel(), stack, InteractionHand.MAIN_HAND);
        h.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty(), "Installing didn't transfer the held cartridge");
    }

    private static int count(ServerPlayer player, Item item, int used) {
        int found = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item) && stack.getDamageValue() == used) found += stack.getCount();
        }
        return found;
    }
}
