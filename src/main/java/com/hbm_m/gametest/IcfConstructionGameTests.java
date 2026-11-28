package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tool.BlowtorchItem;
import com.hbm_m.item.tool.IcfComponentConversions;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class IcfConstructionGameTests {
    @GameTest(template="pwr_vessel",batch="icf_construction")
    public static void genuineWeldsSpendBismoidBronzeAndFuelWithoutReusingTheOldSteelCredit(GameTestHelper h){
        var pos=h.absolutePos(new BlockPos(3,1,3));
        var player=FakePlayerFactory.get(h.getLevel(),new GameProfile(UUID.fromString("13886872-eec3-477e-8003-454e681ac19a"),"[hbm-icf-weld]"));
        player.getInventory().clearContent();player.setGameMode(GameType.SURVIVAL);player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+2.5);
        var tool=new ItemStack(ModItems.BLOWTORCH.get());var torch=(BlowtorchItem)tool.getItem();player.setItemInHand(InteractionHand.MAIN_HAND,tool);
        player.getInventory().setItem(1,new ItemStack(ModItems.PLATE_CAST_BBRONZE.get(),3));
        h.getLevel().setBlock(pos,ModBlocks.ICF_COMPONENT_VESSEL.get().defaultBlockState(),3);
        h.assertTrue(!IcfComponentConversions.tryConvert(h.getLevel(),pos,player,InteractionHand.MAIN_HAND).consumesAction()
                &&player.getInventory().getItem(1).getCount()==3,"Empty torch performed a free weld");
        var fluid=tool.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);
        for(int i=0;i<10;i++)h.assertTrue(fluid.fill(new FluidStack(ModFluids.GAS.getSource(),50),IFluidHandler.FluidAction.EXECUTE)==50,"Actual torch fuel fill rejected");
        tool.getTag().getCompound(BlowtorchItem.STATE_KEY).putInt("weldCredit",3000);
        for(int i=0;i<2;i++){
            var at=pos.east(i);h.getLevel().setBlock(at,ModBlocks.ICF_COMPONENT_VESSEL.get().defaultBlockState(),3);
            h.assertTrue(IcfComponentConversions.tryConvert(h.getLevel(),at,player,InteractionHand.MAIN_HAND).consumesAction()
                    &&h.getLevel().getBlockState(at).is(ModBlocks.ICF_COMPONENT_VESSEL_WELDED.get()),"Real source vessel conversion failed");
            h.assertTrue(torch.getWeldCredit(tool)==3000&&torch.getFuel(tool,ModFluids.GAS.getSource())==250*(1-i)
                    &&player.getInventory().getItem(1).isEmpty()&&IcfComponentConversions.readCredit(tool,"bismoid_bronze").orElseThrow().milliIngots()==(i==0?3000:0),
                    "Two bismoid conversions did not pay exactly three2-ingot casts and500mB fuel, independently of steel credit");
            if(i==0){tool=ItemStack.of(tool.save(new net.minecraft.nbt.CompoundTag()));player.setItemInHand(InteractionHand.MAIN_HAND,tool);}
        }h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="icf_construction")
    public static void boltingSpendsEveryBoltAndTypedUnknownCreditCannotBecomeFreeMaterial(GameTestHelper h){
        var pos=h.absolutePos(new BlockPos(3,1,3));
        var player=FakePlayerFactory.get(h.getLevel(),new GameProfile(UUID.fromString("13886872-eec3-477e-8003-454e681ac19b"),"[hbm-icf-bolt]"));
        player.getInventory().clearContent();player.setGameMode(GameType.SURVIVAL);player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+2.5);
        var tool=new ItemStack(ModItems.BOLTGUN.get());player.setItemInHand(InteractionHand.MAIN_HAND,tool);
        player.getInventory().setItem(1,new ItemStack(ModItems.PLATE_CAST_STEEL.get(),3));player.getInventory().setItem(2,new ItemStack(ModItems.BOLT_DURA.get(),8));
        for(int i=0;i<2;i++){
            var at=pos.east(i);h.getLevel().setBlock(at,ModBlocks.ICF_COMPONENT_STRUCTURE.get().defaultBlockState(),3);
            h.assertTrue(IcfComponentConversions.tryConvert(h.getLevel(),at,player,InteractionHand.MAIN_HAND).consumesAction()
                    &&h.getLevel().getBlockState(at).is(ModBlocks.ICF_COMPONENT_STRUCTURE_BOLTED.get())
                    &&player.getInventory().getItem(2).getCount()==4*(1-i),"Source bolting failed or reused already-spent bolts");
        }
        h.assertTrue(player.getInventory().getItem(1).isEmpty()&&IcfComponentConversions.readCredit(tool,"steel").orElseThrow().milliIngots()==0,"Bolting lost exact six-ingot mass");
        var bad=tool.copy();var tag=new net.minecraft.nbt.CompoundTag();tag.putInt("version",2);tag.putString("material","steel");tag.putInt("milliIngots",3000);bad.getOrCreateTag().put(IcfComponentConversions.KEY,tag);
        h.assertTrue(IcfComponentConversions.readCredit(bad,"steel").isEmpty(),"Future material credit silently became current paid steel");
        tag.putInt("version",1);tag.putString("material","bismoid_bronze");h.assertTrue(IcfComponentConversions.readCredit(bad,"steel").isEmpty(),"Typed bismoid credit was laundered into steel");
        h.succeed();
    }
}
