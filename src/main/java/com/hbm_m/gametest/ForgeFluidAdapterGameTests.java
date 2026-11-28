package com.hbm_m.gametest;

import com.hbm_m.api.fluids.ForgeFluidHandlerAdapter;
import com.hbm_m.inventory.fluid.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/** A Forge-only external-machine fixture: no HBM interfaces, tags, or hazards. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class ForgeFluidAdapterGameTests {
    private static final BlockPos POS=new BlockPos(2,1,2);
    private static final class MultiHandler implements IFluidHandler {
        final FluidTank[] tanks=new FluidTank[2];
        int untypedDrains;
        boolean normalizeWaterReturn;
        MultiHandler(Fluid first,int firstAmount,Fluid second,int secondAmount){
            tanks[0]=new FluidTank(2000,stack->stack.getFluid()==first);
            tanks[1]=new FluidTank(2000,stack->stack.getFluid()==second);
            tanks[0].setFluid(new FluidStack(first,firstAmount));tanks[1].setFluid(new FluidStack(second,secondAmount));
        }
        @Override public int getTanks(){return 2;}
        @Override public FluidStack getFluidInTank(int index){return tanks[index].getFluid().copy();}
        @Override public int getTankCapacity(int index){return tanks[index].getCapacity();}
        @Override public boolean isFluidValid(int index,FluidStack stack){return tanks[index].isFluidValid(stack);}
        @Override public int fill(FluidStack stack,FluidAction action){int left=stack.getAmount();for(var tank:tanks){if(left<=0)break;left-=tank.fill(new FluidStack(stack.getFluid(),left),action);}return stack.getAmount()-left;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){
            for(var tank:tanks){var drained=tank.drain(stack,action);if(!drained.isEmpty()){
                if(normalizeWaterReturn&&drained.getFluid()==ModFluids.WATER.getSource())return new FluidStack(Fluids.WATER,drained.getAmount());
                return drained;
            }}return FluidStack.EMPTY;
        }
        @Override public FluidStack drain(int amount,FluidAction action){untypedDrains++;for(var tank:tanks){var drained=tank.drain(amount,action);if(!drained.isEmpty())return drained;}return FluidStack.EMPTY;}
        int total(){return tanks[0].getFluidAmount()+tanks[1].getFluidAmount();}
    }
    private static final class ExternalFixture extends BlockEntity {
        private final LazyOptional<IFluidHandler> fluids;
        ExternalFixture(BlockPos pos,MultiHandler handler){super(BlockEntityType.CHEST,pos,Blocks.CHEST.defaultBlockState());fluids=LazyOptional.of(()->handler);}
        @Override public <T> LazyOptional<T> getCapability(Capability<T> cap,@Nullable Direction side){return cap==ForgeCapabilities.FLUID_HANDLER?fluids.cast():super.getCapability(cap,side);}
        @Override public void invalidateCaps(){fluids.invalidate();super.invalidateCaps();}
    }
    private static ForgeFluidHandlerAdapter adapter(GameTestHelper h,MultiHandler handler,Fluid target){
        h.setBlock(POS,Blocks.CHEST);var fixture=new ExternalFixture(h.absolutePos(POS),handler);h.getLevel().setBlockEntity(fixture);
        return new ForgeFluidHandlerAdapter(h.getLevel(),fixture.getBlockPos(),Direction.NORTH,target);
    }
    @GameTest(template="empty",batch="forge_fluid_adapter") public static void keroseneDemandAndFillNeverSubstituteAnEarlierAcidTank(GameTestHelper h){
        var acid=ModFluids.NITRIC_ACID.getSource();var kerosene=ModFluids.KEROSENE.getSource();
        var handler=new MultiHandler(acid,1000,kerosene,500);var adapter=adapter(h,handler,kerosene);
        h.assertTrue(adapter.getDemand(kerosene,0)==1500&&handler.total()==1500,"Kerosene demand advertised acid capacity or mutated a simulation");
        h.assertTrue(adapter.getDemand(acid,0)==0&&adapter.transferFluid(acid,0,600)==600&&handler.total()==1500,"Kerosene adapter accepted a different substance");
        var source=new FluidTank(2000);source.fill(new FluidStack(kerosene,600),IFluidHandler.FluidAction.EXECUTE);
        int before=source.getFluidAmount()+handler.total();long remainder=adapter.transferFluid(kerosene,0,600);source.drain((int)(600-remainder),IFluidHandler.FluidAction.EXECUTE);
        h.assertTrue(remainder==0&&source.isEmpty()&&handler.tanks[0].getFluidAmount()==1000&&handler.tanks[1].getFluidAmount()==1100
                &&handler.tanks[1].getFluid().getFluid()==kerosene&&source.getFluidAmount()+handler.total()==before,"Mixed external input transmuted kerosene into acid or lost mass");
        h.succeed();
    }
    @GameTest(template="empty",batch="forge_fluid_adapter") public static void typedExtractionFindsAndConsumesLaterOutputWithoutDrainingTheFirst(GameTestHelper h){
        var acid=ModFluids.NITRIC_ACID.getSource();var kerosene=ModFluids.KEROSENE.getSource();
        var handler=new MultiHandler(acid,1000,kerosene,500);var adapter=adapter(h,handler,kerosene);
        h.assertTrue(adapter.getFluidAvailable(kerosene,0)==500&&handler.total()==1500&&handler.untypedDrains==0,"Later matching output is masked by a different first output, or probing mutated fluid");
        adapter.useUpFluid(acid,0,500);h.assertTrue(handler.total()==1500,"Adapter consumed a non-network substance");
        var receiver=new FluidTank(2000);int before=handler.total()+receiver.getFluidAmount();
        int accepted=receiver.fill(new FluidStack(kerosene,500),IFluidHandler.FluidAction.EXECUTE);adapter.useUpFluid(kerosene,0,accepted);
        h.assertTrue(handler.tanks[0].getFluidAmount()==1000&&handler.tanks[1].isEmpty()&&receiver.getFluidAmount()==500
                &&handler.total()+receiver.getFluidAmount()==before&&handler.untypedDrains==0,"Typed full drain consumed the wrong output or failed exact source/destination conservation");
        h.assertTrue(adapter.getFluidAvailable(kerosene,0)==0,"Fully drained output remained advertised");h.succeed();
    }
    @GameTest(template="empty",batch="forge_fluid_adapter") public static void emptySecondInputUsesRequestedFluidNotTheFirstOccupiedWaterTank(GameTestHelper h){
        var kerosene=ModFluids.KEROSENE.getSource();var handler=new MultiHandler(Fluids.WATER,750,kerosene,0);var adapter=adapter(h,handler,kerosene);
        h.assertTrue(adapter.getDemand(kerosene,0)==2000&&handler.total()==750,"Empty kerosene input used occupied water capacity");
        h.assertTrue(adapter.transferFluid(kerosene,0,600)==0&&handler.tanks[0].getFluidAmount()==750&&handler.tanks[1].getFluidAmount()==600
                &&handler.tanks[1].getFluid().getFluid()==kerosene,"Filling an empty second tank duplicated water instead of delivering kerosene");h.succeed();
    }
    @GameTest(template="empty",batch="forge_fluid_adapter") public static void existingWaterAliasPolicyUsesTheSuccessfulTypedRequestForExecution(GameTestHelper h){
        var alias=ModFluids.WATER.getSource();var handler=new MultiHandler(ModFluids.NITRIC_ACID.getSource(),700,alias,500);handler.normalizeWaterReturn=true;
        var adapter=adapter(h,handler,Fluids.WATER);
        h.assertTrue(adapter.getDemand(Fluids.WATER,0)==1500&&adapter.getFluidAvailable(Fluids.WATER,0)==500,"Existing HBM/vanilla water alias no longer resolves to the stored equivalent instance");
        adapter.useUpFluid(Fluids.WATER,0,500);
        h.assertTrue(handler.tanks[0].getFluidAmount()==700&&handler.tanks[1].isEmpty()&&handler.untypedDrains==0,"Normalized simulation output changed the strict execution request or drained unrelated acid");h.succeed();
    }
}
