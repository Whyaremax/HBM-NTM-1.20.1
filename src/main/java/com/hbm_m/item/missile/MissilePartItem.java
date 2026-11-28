package com.hbm_m.item.missile;

import com.hbm_m.missile.part.MissilePartDefinition;
import com.hbm_m.missile.part.MissilePartDefinitionManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/** One registry-stable item backed by a reloadable missile-part definition. */
public final class MissilePartItem extends Item {
    private final ResourceLocation definitionId;

    public MissilePartItem(ResourceLocation definitionId) {
        super(new Item.Properties().stacksTo(1));
        this.definitionId = definitionId;
    }

    public ResourceLocation definitionId() {
        return definitionId;
    }

    //? if forge {
    @Override
    public void initializeClient(Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return com.hbm_m.client.render.item.ItemRenderMissilePart.INSTANCE;
            }
        });
    }
    //?}

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        MissilePartDefinitionManager.find(definitionId).ifPresentOrElse(definition -> {
            if (!definition.title().isBlank()) tooltip.add(Component.literal('"' + definition.title() + '"').withStyle(ChatFormatting.DARK_PURPLE));
            tooltip.add(Component.translatable("tooltip.hbm_m.missile_part.type", definition.type().name()).withStyle(ChatFormatting.GRAY));
            if (definition.type() == MissilePartDefinition.PartType.WARHEAD) {
                tooltip.add(Component.translatable("tooltip.hbm_m.missile_part.payload", definition.payload().name(), definition.strength()));
                tooltip.add(Component.translatable("tooltip.hbm_m.missile_part.weight", definition.weight()));
            } else if (definition.type() == MissilePartDefinition.PartType.FUSELAGE) {
                tooltip.add(Component.translatable("tooltip.hbm_m.missile_part.fuel", definition.fuel().name(), definition.capacity()));
            } else if (definition.type() == MissilePartDefinition.PartType.THRUSTER) {
                tooltip.add(Component.translatable("tooltip.hbm_m.missile_part.thruster", definition.fuel().name(), definition.consumption(), definition.lift()));
            } else if (definition.type() == MissilePartDefinition.PartType.CHIP || definition.type() == MissilePartDefinition.PartType.FINS) {
                tooltip.add(Component.translatable("tooltip.hbm_m.missile_part.inaccuracy", definition.inaccuracy() * 100D));
            }
            tooltip.add(Component.translatable("tooltip.hbm_m.missile_part.health", definition.health()));
            if (!definition.author().isBlank()) tooltip.add(Component.translatable("tooltip.hbm_m.missile_part.author", definition.author()).withStyle(ChatFormatting.WHITE));
            if (!definition.witty().isBlank()) tooltip.add(Component.literal(definition.witty()).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        }, () -> tooltip.add(Component.translatable("tooltip.hbm_m.missile_part.unavailable").withStyle(ChatFormatting.RED)));
    }
}
