package com.hbm_m.item.tool;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.icf.IcfVesselComponentBlock;
import com.hbm_m.item.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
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

/** Source three-ingot conversion costs; the modern two-ingot casts pay two conversions exactly. */
public final class IcfComponentConversions {
    public static final String KEY="HBMIcfConversionCredit";
    public record Credit(String material,int milliIngots){
        public Credit {if(!Set.of("steel","bismoid_bronze").contains(material)||milliIngots!=0&&milliIngots!=3000)throw new IllegalArgumentException("Invalid typed ICF material credit");}
    }
    private record Cost(int slot,int count,ItemStack before){}
    private IcfComponentConversions(){}
    public static Optional<Credit> readCredit(ItemStack tool,String material){
        if(tool.getCount()!=1)return Optional.empty();var outer=tool.getTag();
        if(outer==null||!outer.contains(KEY))return Optional.of(new Credit(material,0));
        if(!outer.contains(KEY,Tag.TAG_COMPOUND))return Optional.empty();var tag=outer.getCompound(KEY);
        if(!tag.getAllKeys().equals(Set.of("version","material","milliIngots"))||!tag.contains("version",Tag.TAG_INT)
                ||tag.getInt("version")!=1||!tag.contains("material",Tag.TAG_STRING)||!tag.contains("milliIngots",Tag.TAG_INT)
                ||!tag.getString("material").equals(material))return Optional.empty();
        try{return Optional.of(new Credit(material,tag.getInt("milliIngots")));}catch(IllegalArgumentException invalid){return Optional.empty();}
    }
    private static void writeCredit(ItemStack tool,Credit credit){
        if(credit.milliIngots()==0){var tag=tool.getTag();if(tag!=null)tag.remove(KEY);return;}
        var tag=new CompoundTag();tag.putInt("version",1);tag.putString("material",credit.material());tag.putInt("milliIngots",credit.milliIngots());tool.getOrCreateTag().put(KEY,tag);
    }
    private static boolean collect(Player player,List<Cost> costs,int required,java.util.function.Predicate<ItemStack> matches){
        for(int slot=0;slot<player.getInventory().getContainerSize()&&required>0;slot++){
            var stack=player.getInventory().getItem(slot);if(stack.hasTag()||!matches.test(stack))continue;
            int count=Math.min(required,stack.getCount());costs.add(new Cost(slot,count,stack.copy()));required-=count;
        }
        return required==0;
    }
    public static InteractionResult tryConvert(Level level,BlockPos pos,Player player,InteractionHand hand){
        if(!level.hasChunkAt(pos))return InteractionResult.PASS;var beforeState=level.getBlockState(pos);var tool=player.getItemInHand(hand);
        boolean weld=beforeState.is(ModBlocks.ICF_COMPONENT_VESSEL.get())&&tool.getItem() instanceof BlowtorchItem;
        boolean bolt=beforeState.is(ModBlocks.ICF_COMPONENT_STRUCTURE.get())&&tool.is(ModItems.BOLTGUN.get());
        if(!weld&&!bolt)return InteractionResult.PASS;
        if(beforeState.getValue(IcfVesselComponentBlock.ASSEMBLED))return InteractionResult.FAIL;
        if(level.isClientSide)return InteractionResult.SUCCESS;
        double reach=player.getAttributeValue(ForgeMod.BLOCK_REACH.get());
        if(!(level instanceof ServerLevel server)||player.level()!=level||player.isSpectator()||!player.isAlive()||!Double.isFinite(reach)||reach<0
                ||player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos))>reach*reach||!level.mayInteract(player,pos)||!player.mayUseItemAt(pos,Direction.UP,tool))return InteractionResult.FAIL;
        var material=weld?"bismoid_bronze":"steel";var credit=readCredit(tool,material);if(credit.isEmpty())return InteractionResult.FAIL;
        BlowtorchItem torch=weld?(BlowtorchItem)tool.getItem():null;var fuel=torch==null?Optional.<BlowtorchItem.State>empty():torch.readState(tool);
        if(torch!=null&&(fuel.isEmpty()||!torch.hasFuel(fuel.get())))return InteractionResult.FAIL;
        var costs=new ArrayList<Cost>();
        if(credit.get().milliIngots()==0&&!collect(player,costs,3,stack->weld
                ?stack.is(ModItems.PLATE_CAST_BBRONZE.get())||stack.is(ModItems.PLATE_CAST_ABRONZE.get()):stack.is(ModItems.PLATE_CAST_STEEL.get())))return InteractionResult.FAIL;
        if(bolt&&!collect(player,costs,4,stack->stack.is(ModItems.BOLT_DURA.get())))return InteractionResult.FAIL;
        var beforeTool=tool.copy();var target=(weld?ModBlocks.ICF_COMPONENT_VESSEL_WELDED:ModBlocks.ICF_COMPONENT_STRUCTURE_BOLTED).get();
        var snapshot=BlockSnapshot.create(level.dimension(),level,pos);
        if(!level.setBlock(pos,target.defaultBlockState(),3))return InteractionResult.FAIL;
        boolean cancelled=ForgeEventFactory.onBlockPlace(player,snapshot,Direction.UP);
        if(cancelled||player.getItemInHand(hand)!=tool||!ItemStack.matches(tool,beforeTool)
                ||costs.stream().anyMatch(cost->!ItemStack.matches(player.getInventory().getItem(cost.slot()),cost.before()))||!level.getBlockState(pos).is(target)){
            snapshot.restore(true,false);return InteractionResult.FAIL;
        }
        for(var cost:costs)player.getInventory().removeItem(cost.slot(),cost.count());
        // The old torch's STEEL weld credit is independent; never reinterpret it as bismoid bronze.
        if(torch!=null)torch.commitWeld(tool,torch.paidWeld(fuel.orElseThrow(),fuel.orElseThrow().weldCredit()));
        writeCredit(tool,new Credit(material,credit.get().milliIngots()==0?3000:0));
        player.getInventory().setChanged();player.containerMenu.broadcastChanges();
        if(weld)server.sendParticles(ParticleTypes.FLAME,pos.getX()+.5,pos.getY()+.7,pos.getZ()+.5,8,.15,.15,.15,.01);
        level.playSound(null,pos,weld?SoundEvents.ANVIL_USE:SoundEvents.IRON_TRAPDOOR_CLOSE,SoundSource.BLOCKS,.25F,1.5F);
        return InteractionResult.CONSUME;
    }
}
