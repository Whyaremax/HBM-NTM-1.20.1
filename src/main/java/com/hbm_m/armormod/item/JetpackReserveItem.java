package com.hbm_m.armormod.item;

import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.sound.ModSounds;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;

/** Legacy one-shot handheld refill for a worn or fitted Kerosene pack. */
public final class JetpackReserveItem extends Item {
    public static final int VOLUME = 1_000;
    public JetpackReserveItem() { super(new Properties()); }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var held = player.getItemInHand(hand);
        var mounted = PortableJetpackItem.equipped(player.getItemBySlot(EquipmentSlot.CHEST));
        if (mounted == null || player.isSpectator()) return InteractionResultHolder.pass(held);
        int accepted = mounted.item().fill(mounted.pack(), new FluidStack(ModFluids.KEROSENE.getSource(), VOLUME), !level.isClientSide);
        if (accepted == 0) return InteractionResultHolder.pass(held);
        if (!level.isClientSide) {
            mounted.commit();
            if (!player.getAbilities().instabuild) held.shrink(1);
            level.playSound(null, player, ModSounds.JETPACK_TANK.get(), SoundSource.PLAYERS, 1F, 1F);
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm_m.jetpack.reserve"));
    }
}
