package com.hbm_m.item.special;

import com.hbm_m.bomb.BombDefinition;
import com.hbm_m.bomb.BombDefinitionManager;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/** Server-authoritative restoration of the consumable 1.7.10 bomb starter boxes. */
public final class BombKitItem extends Item {
    private final ResourceLocation definitionId;
    private final Supplier<ItemStack> shell;

    public BombKitItem(String definitionPath, Supplier<ItemStack> shell) {
        super(new Item.Properties().stacksTo(1));
        this.definitionId = ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, definitionPath);
        this.shell = shell;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack kit = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(kit);

        BombDefinition definition = BombDefinitionManager.find(definitionId).orElse(null);
        if (definition == null) {
            player.displayClientMessage(Component.translatable("message.hbm_m.bomb_kit.definition_missing",
                    definitionId), true);
            return InteractionResultHolder.fail(kit);
        }

        give(player, shell.get().copyWithCount(1));
        for (BombDefinition.KitComponent component : definition.kitComponents()) {
            Item item = BuiltInRegistries.ITEM.get(component.itemId());
            int remaining = component.count();
            while (remaining > 0) {
                int count = Math.min(remaining, item.getMaxStackSize());
                give(player, new ItemStack(item, count));
                remaining -= count;
            }
        }

        // Preserve the original "ready to test" purpose, but do not overwrite
        // worn armor or throw it on the ground as the legacy implementation did.
        give(player, new ItemStack(ModItems.IGNITER.get()));
        give(player, new ItemStack(ModItems.DEFUSER.get()));
        give(player, new ItemStack(ModItems.GEIGER_COUNTER.get()));
        give(player, new ItemStack(ModItems.RADAWAY.get(), 4));
        give(player, new ItemStack(ModItems.HAZMAT_HELMET.get()));
        give(player, new ItemStack(ModItems.HAZMAT_CHESTPLATE.get()));
        give(player, new ItemStack(ModItems.HAZMAT_LEGGINGS.get()));
        give(player, new ItemStack(ModItems.HAZMAT_BOOTS.get()));

        level.playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP,
                SoundSource.PLAYERS, 0.8F, 0.9F + level.random.nextFloat() * 0.2F);
        if (!player.getAbilities().instabuild) kit.shrink(1);
        return InteractionResultHolder.consume(kit);
    }

    private static void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    public ResourceLocation definitionId() {
        return definitionId;
    }

    /** Fresh one-count shell used by creative screens, audits, and tests. */
    public ItemStack createShellStack() {
        return shell.get().copyWithCount(1);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm_m.bomb_kit.contents")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.hbm_m.bomb_kit.inventory_warning")
                .withStyle(ChatFormatting.YELLOW));
    }
}
