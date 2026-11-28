package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tool.BlowtorchItem;
import com.hbm_m.item.tool.FusionWelding;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class FusionWeldingGameTests {
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    private static IFluidHandlerItem fluids(ItemStack stack){return stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);}
    private static void fill(GameTestHelper h,ItemStack stack,Fluid fluid,int amount){
        var handler=fluids(stack);int remaining=amount;
        while(remaining>0){int accepted=handler.fill(new FluidStack(fluid,remaining),EXECUTE);h.assertTrue(accepted>0&&accepted<=50,"Actual torch fill failed or exceeded original50mB/call");remaining-=accepted;}
    }
    private static Player player(GameTestHelper h,UUID id,BlockPos pos){
        var player=FakePlayerFactory.get(h.getLevel(),new GameProfile(id,"[hbm-fusion-weld]"));player.getInventory().clearContent();player.setGameMode(GameType.SURVIVAL);
        var at=h.absolutePos(pos);player.setPos(at.getX()+.5,at.getY(),at.getZ()+2.5);return player;
    }
    private static boolean click(GameTestHelper h,Player player,BlockPos local){
        var pos=h.absolutePos(local);var state=h.getLevel().getBlockState(pos);
        return state.getBlock().use(state,h.getLevel(),pos,player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false)).consumesAction();
    }
    @GameTest(template="pwr_vessel",batch="fusion_welding")
    public static void realFillOnlyTorchCapabilitiesStayEmptyUntilPaidAndRejectCorruptVersionedState(GameTestHelper h){
        for(var item:List.of(ModItems.BLOWTORCH.get(),ModItems.ACETYLENE_TORCH.get())){
            var torch=(BlowtorchItem)item;var tool=new ItemStack(item);var handler=fluids(tool);int tanks=torch.isAcetylene()?2:1;
            h.assertTrue(tool.getMaxStackSize()==1&&handler.getTanks()==tanks&&torch.readState(tool).isPresent()&&!tool.hasTag()&&torch.getWeldCredit(tool)==0,"Fresh torch gained free fuel/credit or display NBT");
            var fuels=torch.isAcetylene()?List.of(ModFluids.UNSATURATEDS.getSource(),ModFluids.OXYGEN.getSource()):List.of(ModFluids.GAS.getSource());
            int[] capacities=torch.isAcetylene()?new int[]{8000,16000}:new int[]{4000};
            for(int tank=0;tank<tanks;tank++){
                var fuel=fuels.get(tank);h.assertTrue(handler.getTankCapacity(tank)==capacities[tank]&&handler.getFluidInTank(tank).isEmpty(),"Torch lost a source fuel capacity");
                var untouched=tool.copy();h.assertTrue(handler.fill(new FluidStack(fuel,1000),SIMULATE)==50&&ItemStack.matches(tool,untouched),"Simulated refill mutated fuel/credit");
                fill(h,tool,fuel,capacities[tank]);h.assertTrue(torch.getFuel(tool,fuel)==capacities[tank]&&handler.fill(new FluidStack(fuel,1),EXECUTE)==0,"Refill exceeded actual source capacity");
                h.assertTrue(handler.drain(1000,EXECUTE).isEmpty()&&handler.drain(new FluidStack(fuel,1000),EXECUTE).isEmpty(),"Fill-only torch became a free general fluid container");
            }
            h.assertTrue(handler.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000),EXECUTE)==0,"Torch accepted arbitrary foreign fuel");
            var copied=tool.copy();h.assertTrue(torch.readState(copied).equals(torch.readState(tool))&&fluids(copied).getContainer()==copied,"Copied torch capability retained the original container");
            for(int version:new int[]{-1,0,2,Integer.MAX_VALUE}){var bad=tool.copy();bad.getTag().getCompound(BlowtorchItem.STATE_KEY).putInt("version",version);h.assertTrue(torch.readState(bad).isEmpty()&&fluids(bad).fill(new FluidStack(fuels.get(0),1),EXECUTE)==0,"Unknown saved torch version laundered fuel/credit");}
            for(int credit:new int[]{-3000,1,2999,3001,Integer.MAX_VALUE}){var bad=tool.copy();bad.getTag().getCompound(BlowtorchItem.STATE_KEY).putInt("weldCredit",credit);h.assertTrue(torch.readState(bad).isEmpty(),"Corrupt paid-steel credit became valid");}
            var bad=tool.copy();bad.getTag().getCompound(BlowtorchItem.STATE_KEY).putString("weldCredit","3000");h.assertTrue(torch.readState(bad).isEmpty(),"Wrong-type credit became valid");
            bad=tool.copy();bad.getTag().getCompound(BlowtorchItem.STATE_KEY).putInt("gas",4001);h.assertTrue(torch.readState(bad).isEmpty(),"Overfull/wrong-mode fuel became valid");
            bad=tool.copy();bad.getTag().getCompound(BlowtorchItem.STATE_KEY).putInt("futureCredit",3000);h.assertTrue(torch.readState(bad).isEmpty(),"Unknown state fields were silently treated as current credit");
            h.assertTrue(torch.readState(ItemStack.of(tool.save(new CompoundTag()))).equals(torch.readState(tool)),"Torch save/reload changed fuel/material state");
        }h.succeed();
    }
    @GameTest(template="solar_facility",batch="fusion_welding")
    public static void physicalCoilsConsumeExactlyThreeSteelIngotsAndFuelPerWeldAcrossItemReload(GameTestHelper h){
        var first=new BlockPos(6,1,5);var second=first.east(2);var third=second.east(2);
        for(var pos:List.of(first,second,third))h.setBlock(pos,ModBlocks.FUSION_COMPONENT.get());
        var player=player(h,UUID.fromString("74370b5e-696b-4c1d-8500-fcc0210f2298"),second);
        try{
            var tool=new ItemStack(ModItems.BLOWTORCH.get());var torch=(BlowtorchItem)tool.getItem();player.setItemInHand(InteractionHand.MAIN_HAND,tool);
            player.getInventory().setItem(1,new ItemStack(ModItems.PLATE_CAST_STEEL.get(),3));
            h.assertTrue(!click(h,player,first)&&!tool.hasTag()&&player.getInventory().getItem(1).getCount()==3,"An empty fresh tool welded or spent waiting steel");
            fill(h,tool,ModFluids.GAS.getSource(),500);player.getInventory().getItem(1).setCount(2);var before=tool.copy();
            h.assertTrue(!click(h,player,first)&&ItemStack.matches(tool,before)&&player.getInventory().getItem(1).getCount()==2,"Two modern cast plates bypassed the exact double-weld steel bill");
            player.getInventory().setItem(2,new ItemStack(ModItems.PLATE_CAST_STEEL.get()));
            var near=player.position();player.setPos(near.x+100,near.y,near.z);h.assertTrue(!click(h,player,first)&&ItemStack.matches(tool,before),"Remote/unreachable interaction welded a block");player.setPos(near.x,near.y,near.z);
            h.assertTrue(click(h,player,first)&&h.getBlockState(first).is(ModBlocks.FUSION_COMPONENT_BSCCO_WELDED.get())
                    &&player.getInventory().getItem(1).isEmpty()&&player.getInventory().getItem(2).isEmpty()&&torch.getFuel(tool,ModFluids.GAS.getSource())==250&&torch.getWeldCredit(tool)==3000,
                    "First physical weld did not consume3casts and250gas while retaining exactly one3-ingot paid weld credit");
            var restored=ItemStack.of(tool.save(new CompoundTag()));player.setItemInHand(InteractionHand.MAIN_HAND,restored);
            h.assertTrue(click(h,player,second)&&h.getBlockState(second).is(ModBlocks.FUSION_COMPONENT_BSCCO_WELDED.get())&&torch.getWeldCredit(restored)==0&&torch.getFuel(restored,ModFluids.GAS.getSource())==0
                    &&torch.getWeldCredit(tool)==3000&&torch.getFuel(tool,ModFluids.GAS.getSource())==250,"Second weld lost/refunded steel, skipped its fuel, or mutated the separately saved original stack");
            player.getInventory().setItem(1,new ItemStack(ModItems.PLATE_CAST_STEEL.get(),3));before=restored.copy();
            h.assertTrue(!click(h,player,third)&&ItemStack.matches(restored,before)&&player.getInventory().getItem(1).getCount()==3,"Third coil reused spent credit or free fuel");
            h.assertTrue(!FusionWelding.tryWeld(h.getLevel(),h.absolutePos(first),player,InteractionHand.MAIN_HAND).consumesAction()&&ItemStack.matches(restored,before),"Already welded coil consumed a second transaction");
        }finally{player.getInventory().clearContent();}h.succeed();
    }
    @GameTest(template="solar_facility",batch="fusion_welding")
    public static void acetyleneNeedsBothRealFuelsAndCancelledProtectionEventRollsBackWithoutDebit(GameTestHelper h){
        var pos=new BlockPos(6,1,5);h.setBlock(pos,ModBlocks.FUSION_COMPONENT.get());
        var player=player(h,UUID.fromString("5722d60e-34fb-4944-87c5-bc4cc38e5f27"),pos);var at=h.absolutePos(pos);
        Consumer<BlockEvent.EntityPlaceEvent> protect=event->{if(event.getLevel()==h.getLevel()&&event.getPos().equals(at))event.setCanceled(true);};
        try{
            var tool=new ItemStack(ModItems.ACETYLENE_TORCH.get());var torch=(BlowtorchItem)tool.getItem();player.setItemInHand(InteractionHand.MAIN_HAND,tool);player.getInventory().setItem(1,new ItemStack(ModItems.PLATE_CAST_STEEL.get(),3));
            fill(h,tool,ModFluids.UNSATURATEDS.getSource(),20);var before=tool.copy();h.assertTrue(!click(h,player,pos)&&ItemStack.matches(tool,before),"Acetylene torch welded without its oxygen coproduct bill");
            fill(h,tool,ModFluids.OXYGEN.getSource(),10);before=tool.copy();
            MinecraftForge.EVENT_BUS.addListener(protect);
            try{h.assertTrue(!click(h,player,pos)&&h.getBlockState(pos).is(ModBlocks.FUSION_COMPONENT.get())&&ItemStack.matches(tool,before)&&player.getInventory().getItem(1).getCount()==3,"Cancelled protection event consumed fuel/steel or left a welded block");}
            finally{MinecraftForge.EVENT_BUS.unregister(protect);}
            var result=torch.useOn(new UseOnContext(player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false)));
            h.assertTrue(result.consumesAction()&&h.getBlockState(pos).is(ModBlocks.FUSION_COMPONENT_BSCCO_WELDED.get())&&torch.getFuel(tool,ModFluids.UNSATURATEDS.getSource())==0&&torch.getFuel(tool,ModFluids.OXYGEN.getSource())==0
                    &&torch.getWeldCredit(tool)==3000&&player.getInventory().getItem(1).isEmpty(),"Actual item-use path did not pay20unsaturated+10oxygen and exact steel mass");
        }finally{MinecraftForge.EVENT_BUS.unregister(protect);player.getInventory().clearContent();}h.succeed();
    }
    private static long value(ItemStack stack)throws Exception{
        var proxy=Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);
        return ((Number)Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue",ItemStack.class).invoke(proxy,stack)).longValue();
    }
    @GameTest(template="pwr_vessel",batch="fusion_welding")
    public static void freshFueledAndCreditBearingToolsAreExplicitlyUntransmutable(GameTestHelper h)throws Exception{
        var excluded=TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("hbm_m","projecte_no_emc"));
        for(var item:List.of(ModItems.BLOWTORCH.get(),ModItems.ACETYLENE_TORCH.get())){
            var tool=new ItemStack(item);h.assertTrue(tool.is(excluded),"Fuel/paid-steel tool is not explicitly excluded from EMC");
            if(Boolean.getBoolean("hbm_m.expectProjectE"))h.assertTrue(value(tool)==0,"Fresh empty refillable torch received EMC");
            fill(h,tool,((BlowtorchItem)item).isAcetylene()?ModFluids.UNSATURATEDS.getSource():ModFluids.GAS.getSource(),50);
            tool.getTag().getCompound(BlowtorchItem.STATE_KEY).putInt("weldCredit",3000);
            if(Boolean.getBoolean("hbm_m.expectProjectE"))h.assertTrue(value(tool)==0,"Paid fuel/steel credit was reset through EMC");
        }h.succeed();
    }
}
