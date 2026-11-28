package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

/** Legacy VT-40: two hearts and a chance to save one point of wear per wear attempt. */
public final class ArmorLubricantItem extends ItemModHealth {
    private static final DustParticleOptions HIT_DUST = new DustParticleOptions(new Vector3f(.01F, .5F, .8F), .85F);

    public ArmorLubricantItem() { super(new Properties(), ArmorModificationHelper.extra, 4.0); }
    @Override public boolean canFit(ArmorItem armor) { return true; }

    private static boolean isFitted(ItemStack piece) {
        return ArmorModificationHelper.pryMod(piece, ArmorModificationHelper.extra).getItem() instanceof ArmorLubricantItem;
    }

    public static int reduceWornDamage(ItemStack piece, LivingEntity wearer, int wear) {
        if (wear <= 0 || wearer.level().isClientSide || !piece.isDamageableItem()
                || !(piece.getItem() instanceof ArmorItem armor) || wearer.getItemBySlot(armor.getEquipmentSlot()) != piece
                || wearer instanceof net.minecraft.world.entity.player.Player player && player.getAbilities().instabuild
                || !isFitted(piece)) return wear;
        return wearer.getRandom().nextInt(5) != 0 ? wear - 1 : wear;
    }

    public static void tickParticles(LivingEntity wearer) {
        if (!wearer.level().isClientSide || wearer.hurtTime <= 0 || (wearer.tickCount & 3) != 0) return;
        for (var piece : wearer.getArmorSlots()) {
            if (!isFitted(piece)) continue;
            wearer.level().addParticle(HIT_DUST, wearer.getRandomX(1.2), wearer.getRandomY(), wearer.getRandomZ(1.2), 0, 0, 0);
            return;
        }
    }

    @Override public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable("tooltip.hbm_m.vt40_health"), Component.translatable("tooltip.hbm_m.vt40_wear"));
    }
}
