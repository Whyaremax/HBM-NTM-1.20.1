package com.hbm_m.item.industrial;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class BedrockOreFragmentItem extends Item {
    private final BedrockOreFragments.Kind kind;
    public BedrockOreFragmentItem(Properties properties,BedrockOreFragments.Kind kind){super(properties);this.kind=kind;}
    public BedrockOreFragments.Kind kind(){return kind;}
    @Override public void appendHoverText(ItemStack stack,@Nullable Level level,List<Component> tooltip,TooltipFlag flag){
        tooltip.add(Component.translatable("tooltip.hbm_m.bedrock_fragment.mass"));
        tooltip.add(Component.translatable(kind.moltenMaterial()!=null?"tooltip.hbm_m.bedrock_fragment.melt":"tooltip.hbm_m.bedrock_fragment.recover"));
    }
}
