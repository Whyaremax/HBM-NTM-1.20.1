package com.hbm_m.item.tools;

import com.hbm_m.blockentity.machines.MachineSolarBoilerBlockEntity;
import com.hbm_m.blockentity.machines.MachineSolarMirrorsBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Original select-boiler, aim-reflector workflow; world/distance checks stay on the server. */
public final class MirrorToolItem extends Item {
    public MirrorToolItem(Properties properties){super(properties.stacksTo(1));}
    public static @Nullable BlockPos resolveController(Level level,BlockPos clicked){
        if(!level.hasChunkAt(clicked))return null;
        if(level.getBlockEntity(clicked) instanceof UniversalMachinePartBlockEntity part){
            BlockPos core=part.getControllerPos();return core!=null&&level.hasChunkAt(core)?core:null;
        }
        return clicked;
    }
    @Override public InteractionResult useOn(UseOnContext context){
        Level level=context.getLevel();BlockPos core=resolveController(level,context.getClickedPos());if(core==null)return InteractionResult.PASS;
        var be=level.getBlockEntity(core);if(!(be instanceof MachineSolarBoilerBlockEntity)&&!(be instanceof MachineSolarMirrorsBlockEntity))return InteractionResult.PASS;
        if(level.isClientSide)return InteractionResult.SUCCESS;
        ItemStack tool=context.getItemInHand();String result;
        if(be instanceof MachineSolarBoilerBlockEntity){
            var tag=tool.getOrCreateTag();tag.putInt("SolarToolVersion",1);tag.putLong("SolarTarget",core.above().asLong());tag.putString("SolarDimension",level.dimension().location().toString());result="selected";
        }else {
            var mirror=(MachineSolarMirrorsBlockEntity)be;
            if(context.getPlayer()!=null&&context.getPlayer().isShiftKeyDown()){mirror.clearTarget();result="cleared";}
            else if(!tool.hasTag()||!tool.getTag().contains("SolarTarget"))result="select_first";
            else if(!level.dimension().location().toString().equals(tool.getTag().getString("SolarDimension")))result="wrong_dimension";
            else {
                BlockPos aim=BlockPos.of(tool.getTag().getLong("SolarTarget"));
                result=!MachineSolarMirrorsBlockEntity.canAimAt(core,aim)?"unreachable":mirror.setTarget(aim)?"linked":"invalid_target";
            }
        }
        if(context.getPlayer()!=null)context.getPlayer().displayClientMessage(Component.translatable("message.hbm_m.solar_tool."+result).withStyle(result.equals("selected")||result.equals("linked")||result.equals("cleared")?ChatFormatting.YELLOW:ChatFormatting.RED),true);
        return InteractionResult.CONSUME;
    }
    @Override public void appendHoverText(ItemStack stack,@Nullable Level level,List<Component> lines,TooltipFlag flag){
        lines.add(Component.translatable("tooltip.hbm_m.mirror_tool.instructions").withStyle(ChatFormatting.YELLOW));
        lines.add(Component.translatable("tooltip.hbm_m.mirror_tool.range").withStyle(ChatFormatting.GRAY));
        if(stack.hasTag()&&stack.getTag().contains("SolarTarget")){
            BlockPos target=BlockPos.of(stack.getTag().getLong("SolarTarget"));
            lines.add(Component.translatable("tooltip.hbm_m.mirror_tool.target",target.getX(),target.getY(),target.getZ(),stack.getTag().getString("SolarDimension")).withStyle(ChatFormatting.GRAY));
        }
    }
}
