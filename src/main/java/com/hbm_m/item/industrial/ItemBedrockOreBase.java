package com.hbm_m.item.industrial;

import com.hbm_m.item.ModItems;
import com.hbm_m.worldgen.BedrockOreDensity;
import java.util.List;
import java.util.Optional;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Explicit HBM-only, bounded composition of a mined bedrock sample. */
public final class ItemBedrockOreBase extends Item {
    public static final int VERSION=1;
    public static final String VERSION_KEY="hbm_bedrock_sample_version";
    public static final double MAX_MULTIPLIER=1.4,MAX_DENSITY=2*MAX_MULTIPLIER;
    public ItemBedrockOreBase(Properties properties){super(properties);}
    public static ItemStack create(int x,int z,double multiplier){
        if(!Double.isFinite(multiplier)||multiplier<1||multiplier>MAX_MULTIPLIER)throw new IllegalArgumentException("Invalid original drill fortune multiplier");
        var stack=new ItemStack(ModItems.BEDROCK_ORE_BASE.get());var tag=stack.getOrCreateTag();tag.putInt(VERSION_KEY,VERSION);
        for(var type:BedrockOreDensity.Type.values())tag.putDouble(type.key(),BedrockOreDensity.getDensity(x,z,type)*multiplier);
        return stack;
    }
    /** No mutation; every successful read returns an independent value array. */
    public static Optional<double[]> decode(ItemStack stack){
        if(stack.isEmpty()||!stack.is(ModItems.BEDROCK_ORE_BASE.get())||!stack.hasTag())return Optional.empty();
        var tag=stack.getTag();
        if(tag.contains(VERSION_KEY)&&(!tag.contains(VERSION_KEY,Tag.TAG_INT)||tag.getInt(VERSION_KEY)!=VERSION))return Optional.empty();
        var values=new double[BedrockOreDensity.Type.values().length];
        for(var type:BedrockOreDensity.Type.values()){
            if(!tag.contains(type.key(),Tag.TAG_ANY_NUMERIC))return Optional.empty();double value=tag.getDouble(type.key());
            if(!Double.isFinite(value)||value<0||value>MAX_DENSITY)return Optional.empty();values[type.ordinal()]=value;
        }
        return Optional.of(values);
    }
    public static double getOreAmount(ItemStack stack,BedrockOreDensity.Type type){return decode(stack).map(values->values[type.ordinal()]).orElse(0D);}
    public static Item outputItem(BedrockOreDensity.Type type){
        return switch(type){
            case LIGHT->ModItems.BEDROCK_ORE_BASE_LIGHT.get();case HEAVY->ModItems.BEDROCK_ORE_BASE_HEAVY.get();
            case RARE->ModItems.BEDROCK_ORE_BASE_RARE.get();case ACTINIDE->ModItems.BEDROCK_ORE_BASE_ACTINIDE.get();
            case NONMETAL->ModItems.BEDROCK_ORE_BASE_NONMETAL.get();case CRYSTAL->ModItems.BEDROCK_ORE_BASE_CRYSTAL.get();
        };
    }
    @Override public void appendHoverText(ItemStack stack,@Nullable Level level,List<Component> tooltip,TooltipFlag flag){
        var composition=decode(stack);
        if(composition.isEmpty()){tooltip.add(Component.translatable("tooltip.hbm_m.bedrock_ore.invalid"));return;}
        for(var type:BedrockOreDensity.Type.values())tooltip.add(Component.translatable("tooltip.hbm_m.bedrock_ore.density",
                Component.translatable("item.hbm_m.bedrock_ore.type."+type.key()+".name"),String.format(java.util.Locale.ROOT,"%.2f",composition.get()[type.ordinal()])));
    }
}
