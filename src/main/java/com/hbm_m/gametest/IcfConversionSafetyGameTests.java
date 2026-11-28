package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tool.BlowtorchItem;
import com.hbm_m.item.tool.IcfComponentConversions;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Protection denial and incomplete paid bills cannot create physical conversions or consume retained credit. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class IcfConversionSafetyGameTests {
    @GameTest(template="pwr_vessel",batch="icf_conversion_safety")
    public static void cancelledPlacementRestoresRawPartAndPreservesBothFreshAndAlreadyPaidConversionBills(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(3,1,3));var second=at.east(2);
        var player=FakePlayerFactory.get(h.getLevel(),new GameProfile(UUID.fromString("13886872-eec3-477e-8003-454e681ac19c"),"[hbm-icf-protected]"));
        player.getInventory().clearContent();player.setGameMode(GameType.SURVIVAL);player.setPos(at.getX()+1.5,at.getY(),at.getZ()+2.5);
        var tool=new ItemStack(ModItems.BLOWTORCH.get());var torch=(BlowtorchItem)tool.getItem();player.setItemInHand(InteractionHand.MAIN_HAND,tool);player.getInventory().setItem(1,new ItemStack(ModItems.PLATE_CAST_BBRONZE.get(),3));
        var fluid=tool.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);for(int i=0;i<10;i++)fluid.fill(new FluidStack(ModFluids.GAS.getSource(),50),IFluidHandler.FluidAction.EXECUTE);
        h.getLevel().setBlock(at,ModBlocks.ICF_COMPONENT_VESSEL.get().defaultBlockState(),3);h.getLevel().setBlock(second,ModBlocks.ICF_COMPONENT_VESSEL.get().defaultBlockState(),3);
        Consumer<BlockEvent.EntityPlaceEvent> protect=event->{if(event.getLevel()==h.getLevel()&&(event.getPos().equals(at)||event.getPos().equals(second)))event.setCanceled(true);};
        try{
            var before=tool.copy();MinecraftForge.EVENT_BUS.addListener(protect);
            try{h.assertTrue(!IcfComponentConversions.tryConvert(h.getLevel(),at,player,InteractionHand.MAIN_HAND).consumesAction()&&h.getLevel().getBlockState(at).is(ModBlocks.ICF_COMPONENT_VESSEL.get())&&ItemStack.matches(tool,before)&&player.getInventory().getItem(1).getCount()==3,"Denied first conversion left a free welded block or charged casts/fuel");}finally{MinecraftForge.EVENT_BUS.unregister(protect);}
            h.assertTrue(IcfComponentConversions.tryConvert(h.getLevel(),at,player,InteractionHand.MAIN_HAND).consumesAction()&&torch.getFuel(tool,ModFluids.GAS.getSource())==250&&IcfComponentConversions.readCredit(tool,"bismoid_bronze").orElseThrow().milliIngots()==3000&&player.getInventory().getItem(1).isEmpty(),"Allowed first conversion did not pay exact6ingots/250gas");
            before=tool.copy();MinecraftForge.EVENT_BUS.addListener(protect);
            try{h.assertTrue(!IcfComponentConversions.tryConvert(h.getLevel(),second,player,InteractionHand.MAIN_HAND).consumesAction()&&h.getLevel().getBlockState(second).is(ModBlocks.ICF_COMPONENT_VESSEL.get())&&ItemStack.matches(tool,before)&&IcfComponentConversions.readCredit(tool,"bismoid_bronze").orElseThrow().milliIngots()==3000,"Denied prepaid conversion consumed paid credit or left free welded material");}finally{MinecraftForge.EVENT_BUS.unregister(protect);}
            h.assertTrue(IcfComponentConversions.tryConvert(h.getLevel(),second,player,InteractionHand.MAIN_HAND).consumesAction()&&torch.getFuel(tool,ModFluids.GAS.getSource())==0&&IcfComponentConversions.readCredit(tool,"bismoid_bronze").orElseThrow().milliIngots()==0&&player.getInventory().getItem(1).isEmpty(),"Successful second conversion reused steel or skipped its own fuel charge");
        }finally{MinecraftForge.EVENT_BUS.unregister(protect);player.getInventory().clearContent();}h.succeed();
    }

    @GameTest(template="pwr_vessel",batch="icf_conversion_safety")
    public static void partialBoltsNeverSpendCastOrSavedSteelCreditUntilAllFourBoltsArePresent(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(3,1,3));var second=at.east(2);
        var player=FakePlayerFactory.get(h.getLevel(),new GameProfile(UUID.fromString("13886872-eec3-477e-8003-454e681ac19d"),"[hbm-icf-partial]"));
        player.getInventory().clearContent();player.setGameMode(GameType.SURVIVAL);player.setPos(at.getX()+1.5,at.getY(),at.getZ()+2.5);
        var tool=new ItemStack(ModItems.BOLTGUN.get());player.setItemInHand(InteractionHand.MAIN_HAND,tool);player.getInventory().setItem(1,new ItemStack(ModItems.PLATE_CAST_STEEL.get(),3));player.getInventory().setItem(2,new ItemStack(ModItems.BOLT_DURA.get(),3));
        h.getLevel().setBlock(at,ModBlocks.ICF_COMPONENT_STRUCTURE.get().defaultBlockState(),3);h.getLevel().setBlock(second,ModBlocks.ICF_COMPONENT_STRUCTURE.get().defaultBlockState(),3);
        try{
            var before=tool.copy();h.assertTrue(!IcfComponentConversions.tryConvert(h.getLevel(),at,player,InteractionHand.MAIN_HAND).consumesAction()&&ItemStack.matches(tool,before)&&player.getInventory().getItem(1).getCount()==3&&player.getInventory().getItem(2).getCount()==3,"Incomplete first bolt bill consumed partial casts/bolts");
            player.getInventory().getItem(2).grow(1);h.assertTrue(IcfComponentConversions.tryConvert(h.getLevel(),at,player,InteractionHand.MAIN_HAND).consumesAction()&&player.getInventory().getItem(1).isEmpty()&&player.getInventory().getItem(2).isEmpty()&&IcfComponentConversions.readCredit(tool,"steel").orElseThrow().milliIngots()==3000,"Actual first bolt bill did not preserve one paid3ingot credit");
            tool=ItemStack.of(tool.save(new net.minecraft.nbt.CompoundTag()));player.setItemInHand(InteractionHand.MAIN_HAND,tool);player.getInventory().setItem(2,new ItemStack(ModItems.BOLT_DURA.get(),3));before=tool.copy();
            h.assertTrue(!IcfComponentConversions.tryConvert(h.getLevel(),second,player,InteractionHand.MAIN_HAND).consumesAction()&&ItemStack.matches(tool,before)&&player.getInventory().getItem(2).getCount()==3,"Reloaded steel credit substituted for missing fourth bolt");
            player.getInventory().getItem(2).grow(1);h.assertTrue(IcfComponentConversions.tryConvert(h.getLevel(),second,player,InteractionHand.MAIN_HAND).consumesAction()&&player.getInventory().getItem(2).isEmpty()&&IcfComponentConversions.readCredit(tool,"steel").orElseThrow().milliIngots()==0,"Actual second bolt bill did not consume only credit+four freshbolts");
        }finally{player.getInventory().clearContent();}h.succeed();
    }
}

