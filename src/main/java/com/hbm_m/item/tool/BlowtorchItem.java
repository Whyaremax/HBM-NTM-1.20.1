package com.hbm_m.item.tool;

import com.hbm_m.inventory.fluid.ModFluids;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.InteractionResult;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import org.jetbrains.annotations.Nullable;

/** Source ItemBlowtorch capacities/costs; unlike legacy lazy NBT initialization, a new tool is EMPTY. */
public final class BlowtorchItem extends Item {
    public static final String STATE_KEY="HBMBlowtorch";
    public static final int VERSION=1,STEEL_WELD_CREDIT=3000,MAX_FILL_PER_CALL=50;
    private static final Set<String> FIELDS=Set.of("version","gas","unsaturateds","oxygen","weldCredit");
    private final boolean acetylene;
    public BlowtorchItem(Properties properties,boolean acetylene){super(properties.stacksTo(1));this.acetylene=acetylene;}
    public boolean isAcetylene(){return acetylene;}
    public record State(int gas,int unsaturateds,int oxygen,int weldCredit){
        public State {if(gas<0||gas>4000||unsaturateds<0||unsaturateds>8000||oxygen<0||oxygen>16000||weldCredit!=0&&weldCredit!=STEEL_WELD_CREDIT)throw new IllegalArgumentException("Invalid torch fuel or paid weld credit");}
    }
    /** Strict, nonmutating decoding: wrong versions/types/ranges never produce fresh fuel or material credit. */
    public Optional<State> readState(ItemStack stack){
        if(stack.getItem()!=this||stack.getCount()!=1)return Optional.empty();
        var outer=stack.getTag();if(outer==null||!outer.contains(STATE_KEY))return Optional.of(new State(0,0,0,0));
        if(!outer.contains(STATE_KEY,Tag.TAG_COMPOUND))return Optional.empty();var tag=outer.getCompound(STATE_KEY);
        if(!tag.getAllKeys().equals(FIELDS)||FIELDS.stream().anyMatch(key->!tag.contains(key,Tag.TAG_INT))||tag.getInt("version")!=VERSION)return Optional.empty();
        try{var state=new State(tag.getInt("gas"),tag.getInt("unsaturateds"),tag.getInt("oxygen"),tag.getInt("weldCredit"));
            return acetylene?state.gas()==0?Optional.of(state):Optional.empty():state.unsaturateds()==0&&state.oxygen()==0?Optional.of(state):Optional.empty();
        }catch(IllegalArgumentException invalid){return Optional.empty();}
    }
    public int getFuel(ItemStack stack,Fluid fluid){return readState(stack).map(state->fluid==ModFluids.GAS.getSource()?state.gas():fluid==ModFluids.UNSATURATEDS.getSource()?state.unsaturateds():fluid==ModFluids.OXYGEN.getSource()?state.oxygen():0).orElse(0);}
    public int getWeldCredit(ItemStack stack){return readState(stack).map(State::weldCredit).orElse(0);}
    public boolean hasFuel(State state){return acetylene?state.unsaturateds()>=20&&state.oxygen()>=10:state.gas()>=250;}
    public State paidWeld(State state,int remainingCredit){return acetylene?new State(0,state.unsaturateds()-20,state.oxygen()-10,remainingCredit):new State(state.gas()-250,0,0,remainingCredit);}
    private void writeState(ItemStack stack,State state){
        var tag=new CompoundTag();tag.putInt("version",VERSION);tag.putInt("gas",state.gas());tag.putInt("unsaturateds",state.unsaturateds());tag.putInt("oxygen",state.oxygen());tag.putInt("weldCredit",state.weldCredit());
        stack.getOrCreateTag().put(STATE_KEY,tag);
    }
    /** Package-private: only the server-authoritative successful welding transaction spends material credit/fuel. */
    void commitWeld(ItemStack stack,State state){writeState(stack,state);}
    @Override public InteractionResult useOn(UseOnContext context){return context.getPlayer()==null?InteractionResult.PASS:FusionWelding.tryWeld(context.getLevel(),context.getClickedPos(),context.getPlayer(),context.getHand());}
    @Override public @Nullable ICapabilityProvider initCapabilities(ItemStack stack,@Nullable CompoundTag nbt){
        return new ICapabilityProvider(){
            final LazyOptional<IFluidHandlerItem> fluid=LazyOptional.of(()->new FuelHandler(stack));
            @Override public <T> LazyOptional<T> getCapability(Capability<T> capability,@Nullable net.minecraft.core.Direction side){return capability==ForgeCapabilities.FLUID_HANDLER_ITEM?fluid.cast():LazyOptional.empty();}
        };
    }
    private final class FuelHandler implements IFluidHandlerItem {
        private final ItemStack stack;FuelHandler(ItemStack stack){this.stack=stack;}
        @Override public ItemStack getContainer(){return stack;}
        @Override public int getTanks(){return acetylene?2:1;}
        private Fluid fluid(int tank){return acetylene?tank==0?ModFluids.UNSATURATEDS.getSource():ModFluids.OXYGEN.getSource():ModFluids.GAS.getSource();}
        @Override public FluidStack getFluidInTank(int tank){if(tank<0||tank>=getTanks())return FluidStack.EMPTY;int amount=getFuel(stack,fluid(tank));return amount==0?FluidStack.EMPTY:new FluidStack(fluid(tank),amount);}
        @Override public int getTankCapacity(int tank){return tank<0||tank>=getTanks()?0:acetylene?tank==0?8000:16000:4000;}
        @Override public boolean isFluidValid(int tank,FluidStack resource){return tank>=0&&tank<getTanks()&&!resource.isEmpty()&&!resource.hasTag()&&resource.getFluid()==fluid(tank);}
        @Override public int fill(FluidStack resource,FluidAction action){
            var decoded=readState(stack);if(decoded.isEmpty()||resource.isEmpty()||resource.hasTag())return 0;var state=decoded.get();
            for(int tank=0;tank<getTanks();tank++)if(isFluidValid(tank,resource)){
                Fluid selected=fluid(tank);int amount=Math.min(MAX_FILL_PER_CALL,Math.min(resource.getAmount(),getTankCapacity(tank)-getFuel(stack,selected)));
                if(amount>0&&action.execute())writeState(stack,new State(state.gas()+(selected==ModFluids.GAS.getSource()?amount:0),state.unsaturateds()+(selected==ModFluids.UNSATURATEDS.getSource()?amount:0),state.oxygen()+(selected==ModFluids.OXYGEN.getSource()?amount:0),state.weldCredit()));return amount;
            }return 0;
        }
        @Override public FluidStack drain(FluidStack resource,FluidAction action){return FluidStack.EMPTY;}
        @Override public FluidStack drain(int amount,FluidAction action){return FluidStack.EMPTY;}
    }
    @Override public boolean isBarVisible(ItemStack stack){return readState(stack).map(state->acetylene?state.unsaturateds()>0||state.oxygen()>0:state.gas()>0).orElse(false);}
    @Override public int getBarWidth(ItemStack stack){return readState(stack).map(state->Math.round(13F*(acetylene?Math.min(state.unsaturateds()/8000F,state.oxygen()/16000F):state.gas()/4000F))).orElse(0);}
    @Override public int getBarColor(ItemStack stack){return 0xE5B23A;}
    @Override public void appendHoverText(ItemStack stack,@Nullable Level level,List<Component> lines,TooltipFlag flag){
        if(readState(stack).isEmpty()){lines.add(Component.translatable("tooltip.hbm_m.blowtorch.invalid").withStyle(ChatFormatting.RED));return;}
        if(acetylene){lines.add(Component.translatable("tooltip.hbm_m.blowtorch.fuel",Component.translatable("fluid.hbm_m.unsaturateds"),getFuel(stack,ModFluids.UNSATURATEDS.getSource()),8000));lines.add(Component.translatable("tooltip.hbm_m.blowtorch.fuel",Component.translatable("fluid.hbm_m.oxygen"),getFuel(stack,ModFluids.OXYGEN.getSource()),16000));}
        else lines.add(Component.translatable("tooltip.hbm_m.blowtorch.fuel",Component.translatable("fluid.hbm_m.gas"),getFuel(stack,ModFluids.GAS.getSource()),4000));
        lines.add(Component.translatable("tooltip.hbm_m.blowtorch.welding").withStyle(ChatFormatting.GRAY));
        if(getWeldCredit(stack)>0)lines.add(Component.translatable("tooltip.hbm_m.blowtorch.credit").withStyle(ChatFormatting.YELLOW));
    }
}
