package com.hbm_m.armormod.item;

import com.hbm_m.item.ModItems;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.ItemHandlerHelper;

public final class ModularJetpackPartItem extends Item {
    private final ModularJetpackItem.Part part;

    public ModularJetpackPartItem(ModularJetpackItem.Part part) {
        super(new Properties().stacksTo(1));
        this.part = part;
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        var mounted = PortableJetpackItem.equipped(player.getItemBySlot(EquipmentSlot.CHEST));
        if (player.isSpectator() || held.getCount() != 1 || mounted == null || !ModularJetpackItem.canInstall(mounted.pack(), part))
            return InteractionResultHolder.pass(held);
        if (!level.isClientSide) {
            var previous = ModularJetpackItem.install(mounted.pack(), part);
            mounted.commit();
            if (!player.getAbilities().instabuild) {
                if (previous != null) ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(ModItems.JETPACK_PARTS.get(previous).get()));
                // Keep the held slot occupied until the refund has been inserted. The
                // vanilla use handler subsequently writes the returned held stack there.
                held.shrink(1);
            }
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.hbm_m.jetpack.modular.install"));
        if (part.group == ModularJetpackItem.Group.TANK) lines.add(Component.translatable("tooltip.hbm_m.jetpack.modular.purge"));
        if (part == ModularJetpackItem.Part.EXTENSION_TANKS) lines.add(Component.translatable("tooltip.hbm_m.jetpack.modular.extension"));
    }
}
