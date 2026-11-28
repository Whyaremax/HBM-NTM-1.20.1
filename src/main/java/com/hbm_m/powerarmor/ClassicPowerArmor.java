package com.hbm_m.powerarmor;

import com.hbm_m.item.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Shared behavior of the legacy T-51b and Steel Ranger chassis. */
public abstract class ClassicPowerArmor extends ModPowerArmorItem {
    protected ClassicPowerArmor(ArmorMaterial material, Type type, Properties properties, PowerArmorSpecs specs) {
        super(material, type, properties, specs);
    }

    protected static PowerArmorSpecs createSpecs(boolean ranger) {
        float physical = ranger ? 4F : 2F;
        float other = ranger ? .15F : .1F;
        var specs = new PowerArmorSpecs(ranger ? 2_500_000 : 1_000_000, 10_000, ranger ? 25 : 5, ranger ? 2_000 : 1_000)
                .setProtection(0F, 1F, ranger ? 7.5F : 5F, .25F, physical, .15F, physical, .15F,
                        .5F, .35F, 0, other, 0, other, 0, other)
                .setFeatures(true, false, true, true)
                .setSounds("hbm_m:step.metal", "hbm_m:step.iron_jump", "hbm_m:step.iron_land")
                .addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20, 0, true, false));
        if (ranger) specs.addEffect(new MobEffectInstance(MobEffects.JUMP, 20, 0, true, false));
        return specs;
    }

    // These are the original helmet material protections, independent of the powered full-set bonus.
    public static boolean filtersAir(ItemStack helmet) {
        return helmet.is(ModItems.T51_HELMET.get()) || blocksGlare(helmet);
    }

    public static boolean blocksGlare(ItemStack helmet) {
        return helmet.is(ModItems.AJR_HELMET.get()) || helmet.is(ModItems.AJRO_HELMET.get());
    }

    static boolean usesRangerChassis(ModArmorFSB piece) {
        return piece instanceof AJRArmor || piece instanceof AJROArmor;
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        if (filtersAir(stack)) lines.add(Component.translatable(blocksGlare(stack)
                ? "tooltip.hbm_m.classic_power.visor" : "tooltip.hbm_m.classic_power.filter").withStyle(ChatFormatting.GRAY));
    }
}
