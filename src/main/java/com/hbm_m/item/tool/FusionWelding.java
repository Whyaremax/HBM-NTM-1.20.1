package com.hbm_m.item.tool;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.fusion.FusionComponentBlock;
import com.hbm_m.item.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;

/** Physical source TORCH conversion, with exact3-ingot steel cost despite modern2-ingot cast plates. */
public final class FusionWelding {
    private FusionWelding(){}
    private record Cost(int slot,int count,ItemStack before){}
    public static InteractionResult tryWeld(Level level,BlockPos pos,Player player,InteractionHand hand){
        var stack=player.getItemInHand(hand);if(!(stack.getItem() instanceof BlowtorchItem torch)||!level.hasChunkAt(pos))return InteractionResult.PASS;
        var state=level.getBlockState(pos);if(!state.is(ModBlocks.FUSION_COMPONENT.get())||state.getValue(FusionComponentBlock.ASSEMBLED))return InteractionResult.PASS;
        if(level.isClientSide)return InteractionResult.SUCCESS;
        double reach=player.getAttributeValue(ForgeMod.BLOCK_REACH.get());
        if(!(level instanceof ServerLevel server)||player.level()!=level||!player.isAlive()||player.isSpectator()||!Double.isFinite(reach)||reach<0
                ||player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos))>reach*reach||!level.mayInteract(player,pos)||!player.mayUseItemAt(pos,Direction.UP,stack))return InteractionResult.FAIL;
        var decoded=torch.readState(stack);if(decoded.isEmpty()||!torch.hasFuel(decoded.get()))return InteractionResult.FAIL;
        var fuel=decoded.get();List<Cost> costs=new ArrayList<>();
        if(fuel.weldCredit()==0){
            int remaining=3;
            for(int slot=0;slot<player.getInventory().getContainerSize()&&remaining>0;slot++){
                var material=player.getInventory().getItem(slot);if(material.is(ModItems.PLATE_CAST_STEEL.get())){int count=Math.min(remaining,material.getCount());costs.add(new Cost(slot,count,material.copy()));remaining-=count;}
            }
            if(remaining>0)return InteractionResult.FAIL;
        }
        var before=stack.copy();var next=torch.paidWeld(fuel,fuel.weldCredit()==0?BlowtorchItem.STEEL_WELD_CREDIT:0);
        var snapshot=BlockSnapshot.create(level.dimension(),level,pos);
        if(!level.setBlock(pos,ModBlocks.FUSION_COMPONENT_BSCCO_WELDED.get().defaultBlockState(),3))return InteractionResult.FAIL;
        boolean cancelled=ForgeEventFactory.onBlockPlace(player,snapshot,Direction.UP);
        boolean unchanged=player.getItemInHand(hand)==stack&&ItemStack.matches(stack,before)
                &&costs.stream().allMatch(cost->ItemStack.matches(player.getInventory().getItem(cost.slot()),cost.before()));
        if(cancelled||!unchanged||!level.getBlockState(pos).is(ModBlocks.FUSION_COMPONENT_BSCCO_WELDED.get())){
            snapshot.restore(true,false);return InteractionResult.FAIL;
        }
        for(var cost:costs)player.getInventory().removeItem(cost.slot(),cost.count());
        torch.commitWeld(stack,next);player.getInventory().setChanged();player.containerMenu.broadcastChanges();
        server.sendParticles(ParticleTypes.FLAME,pos.getX()+.5,pos.getY()+.7,pos.getZ()+.5,8,.15,.15,.15,.01);
        level.playSound(null,pos,SoundEvents.ANVIL_USE,SoundSource.BLOCKS,.25F,1.5F);
        return InteractionResult.CONSUME;
    }
}
