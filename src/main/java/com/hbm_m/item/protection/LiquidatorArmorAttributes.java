package com.hbm_m.item.protection;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.UUID;

import com.hbm_m.item.tools_and_armor.ModArmorMaterials;
import com.hbm_m.lib.RefStrings;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The legacy lead suit trades movement speed for resistance to being knocked around. */
@Mod.EventBusSubscriber(modid = RefStrings.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LiquidatorArmorAttributes {
    private static final AttributeModifier[] SPEED_BY_SLOT = Arrays.stream(ArmorItem.Type.values())
            .map(type -> new AttributeModifier(UUID.nameUUIDFromBytes(("hbm_m:liquidator_speed/" + type.getName())
                    .getBytes(StandardCharsets.UTF_8)), "Liquidator suit weight", -0.10, AttributeModifier.Operation.MULTIPLY_BASE))
            .toArray(AttributeModifier[]::new);

    private LiquidatorArmorAttributes() {}

    @SubscribeEvent
    public static void addWeight(ItemAttributeModifierEvent event) {
        if (event.getItemStack().getItem() instanceof ArmorItem armor
                && armor.getMaterial() == ModArmorMaterials.LIQUIDATOR && armor.getEquipmentSlot() == event.getSlotType()) {
            event.addModifier(Attributes.MOVEMENT_SPEED, SPEED_BY_SLOT[armor.getType().ordinal()]);
        }
    }
}
