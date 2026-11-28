package com.hbm_m.item.industrial;

import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.IcfFuel;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Finite owned ICF fuel state. Reading never creates NBT or upgrades an unknown/corrupt format. */
public final class IcfPelletItem extends Item {
    public static final String VERSION_KEY="icf_version";
    public static final int VERSION=1;
    private static final Set<String> KEYS=Set.of(VERSION_KEY,"fuel1","fuel2","muon","depletion","display","HideFlags","CustomModelData");
    private static final Set<String> LEGACY_KEYS=Set.of("type1","type2","muon","depletion","display","HideFlags","CustomModelData");
    public record State(IcfFuel primary,IcfFuel secondary,boolean muon,long depletion){
        public State {
            if(primary==null||secondary==null||primary==secondary||depletion<0||depletion>IcfFuel.maxDepletion(primary,secondary))
                throw new IllegalArgumentException("Invalid distinct finite ICF fuel state");
        }
    }
    public IcfPelletItem(Properties properties){super(properties.stacksTo(1));}
    private static boolean owned(ItemStack stack){return !stack.isEmpty()&&stack.getCount()==1&&stack.is(ModItems.ICF_PELLET.get())
            &&stack.getItem() instanceof IcfPelletItem;}
    public static Optional<State> read(ItemStack stack){
        if(!owned(stack))return Optional.empty();var tag=stack.getTag();
        // The published modern plain item and the original no-NBT item both explicitly mean fresh D/T.
        if(tag==null||tag.isEmpty())return Optional.of(new State(IcfFuel.DEUTERIUM,IcfFuel.TRITIUM,false,0));
        try{
            if(tag.contains(VERSION_KEY)){
                if(!tag.contains(VERSION_KEY,Tag.TAG_INT)||tag.getInt(VERSION_KEY)!=VERSION||!KEYS.containsAll(tag.getAllKeys())
                        ||!tag.contains("fuel1",Tag.TAG_STRING)||!tag.contains("fuel2",Tag.TAG_STRING)
                        ||!tag.contains("muon",Tag.TAG_BYTE)||tag.getByte("muon")<0||tag.getByte("muon")>1
                        ||!tag.contains("depletion",Tag.TAG_LONG))return Optional.empty();
                var first=IcfFuel.byId(tag.getString("fuel1"));var second=IcfFuel.byId(tag.getString("fuel2"));
                if(first.isEmpty()||second.isEmpty())return Optional.empty();
                return Optional.of(new State(first.get(),second.get(),tag.getBoolean("muon"),tag.getLong("depletion")));
            }
            // Genuine legacy ordinal layout is accepted only when BOTH source IDs and every
            // stored physics field have their exact original types. Partial/mixed layouts quarantine.
            if(!LEGACY_KEYS.containsAll(tag.getAllKeys())||!tag.contains("type1",Tag.TAG_BYTE)||!tag.contains("type2",Tag.TAG_BYTE)
                    ||tag.contains("depletion")&&!tag.contains("depletion",Tag.TAG_LONG)
                    ||tag.contains("muon")&&(!tag.contains("muon",Tag.TAG_BYTE)||tag.getByte("muon")<0||tag.getByte("muon")>1))return Optional.empty();
            int first=tag.getByte("type1"),second=tag.getByte("type2");
            if(first<0||second<0||first>=IcfFuel.values().length||second>=IcfFuel.values().length)return Optional.empty();
            return Optional.of(new State(IcfFuel.values()[first],IcfFuel.values()[second],tag.getBoolean("muon"),tag.getLong("depletion")));
        }catch(IllegalArgumentException invalid){return Optional.empty();}
    }
    private static void write(ItemStack stack,State state){
        var previous=stack.getTag();var tag=new CompoundTag();
        if(previous!=null)for(String cosmetic:List.of("display","HideFlags","CustomModelData"))
            if(previous.contains(cosmetic))tag.put(cosmetic,previous.get(cosmetic).copy());
        tag.putInt(VERSION_KEY,VERSION);tag.putString("fuel1",state.primary().id());tag.putString("fuel2",state.secondary().id());
        tag.putBoolean("muon",state.muon());tag.putLong("depletion",state.depletion());stack.setTag(tag);
    }
    public static ItemStack create(IcfFuel first,IcfFuel second,boolean muon){
        var stack=new ItemStack(ModItems.ICF_PELLET.get());write(stack,new State(first,second,muon,0));return stack;
    }
    public static ItemStack setup(IcfFuel first,IcfFuel second,boolean muon){return create(first,second,muon);}
    public static boolean valid(ItemStack stack){return read(stack).isPresent();}
    public static long maxDepletion(State state){return IcfFuel.maxDepletion(state.primary(),state.secondary());}
    public static long maxDepletion(ItemStack stack){return read(stack).map(IcfPelletItem::maxDepletion).orElse(0L);}
    public static long ignitionEnergy(State state){return IcfFuel.ignitionEnergy(state.primary(),state.secondary(),state.muon());}
    public static long ignitionEnergy(ItemStack stack){return read(stack).map(IcfPelletItem::ignitionEnergy).orElse(Long.MAX_VALUE);}
    public static double reactivity(State state){return IcfFuel.reactivity(state.primary(),state.secondary());}
    public static double reactivity(ItemStack stack){return read(stack).map(IcfPelletItem::reactivity).orElse(0D);}
    public static long getDepletion(ItemStack stack){return read(stack).map(State::depletion).orElse(0L);}
    public static long getMaxDepletion(ItemStack stack){return maxDepletion(stack);}
    public static long getFusingDifficulty(ItemStack stack){return ignitionEnergy(stack);}
    public static boolean isDepleted(ItemStack stack){return read(stack).map(s->s.depletion()>=maxDepletion(s)).orElse(false);}
    public static boolean isFresh(ItemStack stack){return read(stack).map(s->s.depletion()==0).orElse(false);}
    public static long react(ItemStack stack,long paidLaser){
        var decoded=read(stack);if(decoded.isEmpty()||paidLaser<=0)return 0;var state=decoded.get();
        long paid=Math.min(paidLaser,maxDepletion(state)-state.depletion());if(paid<=0)return 0;
        write(stack,new State(state.primary(),state.secondary(),state.muon(),state.depletion()+paid));
        return (long)(paid*reactivity(state));
    }
    public static int fuelColor(ItemStack stack){return read(stack).map(s->{int a=s.primary().color(),b=s.secondary().color();
        return (((a>>16&255)+(b>>16&255))/2)<<16|(((a>>8&255)+(b>>8&255))/2)<<8|((a&255)+(b&255))/2;
    }).orElse(0x777777);}
    @Override public boolean isBarVisible(ItemStack stack){return read(stack).map(s->s.depletion()>0).orElse(false);}
    @Override public int getBarWidth(ItemStack stack){return read(stack).map(s->(int)Math.round(13D*(1D-(double)s.depletion()/maxDepletion(s)))).orElse(0);}
    @Override public int getBarColor(ItemStack stack){return 0x66CCFF;}
    @Override public void appendHoverText(ItemStack stack,@Nullable Level level,List<Component> tooltip,TooltipFlag flag){
        var state=read(stack);if(state.isEmpty()){tooltip.add(Component.translatable("tooltip.hbm_m.icf.invalid").withStyle(ChatFormatting.RED));return;}
        var fuel=state.get();
        tooltip.add(Component.translatable("tooltip.hbm_m.icf.fuel",Component.translatable("icffuel.hbm_m."+fuel.primary().id()),
                Component.translatable("icffuel.hbm_m."+fuel.secondary().id())).withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.hbm_m.icf.depletion",String.format(Locale.ROOT,"%.1f",100D*fuel.depletion()/maxDepletion(fuel))).withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("tooltip.hbm_m.icf.ignition",ignitionEnergy(fuel)).withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.hbm_m.icf.reactivity",reactivity(fuel)).withStyle(ChatFormatting.YELLOW));
        if(fuel.muon())tooltip.add(Component.translatable("tooltip.hbm_m.icf.muon").withStyle(ChatFormatting.DARK_AQUA));
    }
}
