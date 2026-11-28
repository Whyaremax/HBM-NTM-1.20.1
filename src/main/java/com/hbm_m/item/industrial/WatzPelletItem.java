package com.hbm_m.item.industrial;

import java.util.List;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Distinct fresh/depleted IDs retain their exact WATZ source kind without guessing generic waste. */
public final class WatzPelletItem extends Item {
    public enum State{FRESH,DEPLETED}
    public static final String YIELD_KEY="yield";
    private final WatzFuelDefinition definition;
    private final State state;
    public WatzPelletItem(Properties properties,WatzFuelDefinition definition,State state){super(properties.stacksTo(16));this.definition=definition;this.state=state;}
    public WatzFuelDefinition definition(){return definition;}
    public State state(){return state;}
    public static double getYield(ItemStack stack){
        if(!(stack.getItem() instanceof WatzPelletItem pellet)||pellet.state==State.DEPLETED)return 0;
        var tag=stack.getTag();if(tag==null||!tag.contains(YIELD_KEY))return pellet.definition.yield();
        if(!tag.contains(YIELD_KEY,Tag.TAG_ANY_NUMERIC))return 0;
        double value=tag.getDouble(YIELD_KEY);return Double.isFinite(value)?Math.max(0,Math.min(pellet.definition.yield(),value)):0;
    }
    public static void setYield(ItemStack stack,double value){
        if(!(stack.getItem() instanceof WatzPelletItem pellet))return;
        double safe=pellet.state==State.DEPLETED||!Double.isFinite(value)?0:Math.max(0,Math.min(pellet.definition.yield(),value));
        stack.getOrCreateTag().putDouble(YIELD_KEY,safe);
    }
    public static int desaturate(int color){
        int r=(color>>16)&255,g=(color>>8)&255,b=color&255,average=(r+g+b)/3;
        r-=(r-average)*.9;g-=(g-average)*.9;b-=(b-average)*.9;r*=.75;g*=.75;b*=.75;
        return (r<<16)|(g<<8)|b;
    }
    @Override public boolean isBarVisible(ItemStack stack){return state==State.FRESH&&getYield(stack)<definition.yield();}
    @Override public int getBarWidth(ItemStack stack){return (int)Math.round(13D*getYield(stack)/definition.yield());}
    @Override public int getBarColor(ItemStack stack){return definition.colorLight();}
    @Override public void appendHoverText(ItemStack stack,@Nullable Level level,List<Component> lines,TooltipFlag flag){
        lines.add(Component.translatable("tooltip.hbm_m.watz.kind",definition.name()));
        if(state==State.FRESH){
            lines.add(Component.translatable("tooltip.hbm_m.watz.remaining",getYield(stack),definition.yield()));
            lines.add(Component.translatable("tooltip.hbm_m.watz.passive",definition.passive()));
            lines.add(Component.translatable("tooltip.hbm_m.watz.heat",definition.heatEmission()));
        }else lines.add(Component.translatable("tooltip.hbm_m.watz.recovery"));
        if(definition==WatzFuelDefinition.NQD||definition==WatzFuelDefinition.NQR)
            lines.add(Component.translatable("tooltip.hbm_m.watz.optional_foreign_source"));
    }
}
