package com.hbm_m.block.machines;

import com.hbm_m.blockentity.machines.MachineWatzPowerplantBlockEntity;
import com.hbm_m.blockentity.machines.watz.WatzAssembly;
import com.hbm_m.blockentity.machines.watz.WatzComponentBlockEntity;
import com.hbm_m.blockentity.machines.watz.WatzFailureService;
import com.hbm_m.item.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

/** Original visible materials remain real blocks while their assembled state delegates ports/rendering. */
public final class WatzComponentBlock extends BaseEntityBlock {
    public static final BooleanProperty ASSEMBLED=BooleanProperty.create("assembled"),BOLTED=BooleanProperty.create("bolted");
    private final WatzAssembly.Kind kind;
    public WatzComponentBlock(Properties properties,WatzAssembly.Kind kind){super(properties);this.kind=kind;registerDefaultState(stateDefinition.any().setValue(ASSEMBLED,false).setValue(BOLTED,false));}
    public WatzAssembly.Kind kind(){return kind;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(ASSEMBLED,BOLTED);}
    @Override public RenderShape getRenderShape(BlockState state){return state.getValue(ASSEMBLED)?RenderShape.ENTITYBLOCK_ANIMATED:RenderShape.MODEL;}
    // Formed cells are collision/ownership proxies for the whole reactor model,
    // not invisible iron cubes. State-specific shapes remain safely cacheable:
    // reverting ASSEMBLED restores the original opaque material immediately.
    @Override public int getLightBlock(BlockState state,BlockGetter level,BlockPos pos){return state.getValue(ASSEMBLED)?0:super.getLightBlock(state,level,pos);}
    @Override public boolean propagatesSkylightDown(BlockState state,BlockGetter level,BlockPos pos){return state.getValue(ASSEMBLED)||super.propagatesSkylightDown(state,level,pos);}
    @Override public VoxelShape getOcclusionShape(BlockState state,BlockGetter level,BlockPos pos){return state.getValue(ASSEMBLED)?Shapes.empty():super.getOcclusionShape(state,level,pos);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new WatzComponentBlockEntity(pos,state);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(level.isClientSide)return InteractionResult.SUCCESS;
        if(!(level.getBlockEntity(pos) instanceof WatzComponentBlockEntity part))return InteractionResult.PASS;
        var core=part.getController();
        if(core!=null){if(player instanceof ServerPlayer serverPlayer)NetworkHooks.openScreen(serverPlayer,core,core.getBlockPos());return InteractionResult.CONSUME;}
        if(kind!=WatzAssembly.Kind.END||state.getValue(BOLTED)||!player.getItemInHand(hand).is(ModItems.BOLTGUN.get()))return InteractionResult.PASS;
        int count=0;for(int slot=0;slot<player.getInventory().getContainerSize();slot++){var stack=player.getInventory().getItem(slot);if(stack.is(ModItems.BOLT_DURA.get()))count+=stack.getCount();}
        if(!player.isCreative()&&count<4)return InteractionResult.FAIL;
        int remaining=player.isCreative()?0:4;
        for(int slot=0;slot<player.getInventory().getContainerSize()&&remaining>0;slot++){var stack=player.getInventory().getItem(slot);if(stack.is(ModItems.BOLT_DURA.get())){int used=Math.min(remaining,stack.getCount());stack.shrink(used);remaining-=used;}}
        part.setPaidBolts(player.isCreative()?0:4);level.setBlock(pos,state.setValue(BOLTED,true),3);player.getInventory().setChanged();return InteractionResult.CONSUME;
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){
        if(level instanceof ServerLevel server&&!state.is(next.getBlock())&&!WatzAssembly.isMutating()
                &&level.getBlockEntity(pos) instanceof WatzComponentBlockEntity part){
            var core=part.getController();if(core!=null)WatzAssembly.dismantle(server,core,pos);
        }
        super.onRemove(state,level,pos,next,moving);
    }
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){
        if(state.getValue(ASSEMBLED))return List.of();
        if(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof WatzComponentBlockEntity owned
                &&owned.getControllerPos()!=null&&owned.getLevel() instanceof ServerLevel server
                &&WatzFailureService.hasPendingController(server,owned.getControllerPos()))return List.of();
        var drops=new ArrayList<ItemStack>();drops.add(new ItemStack(this));
        if(kind==WatzAssembly.Kind.END&&params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof WatzComponentBlockEntity part&&part.getPaidBolts()>0)
            drops.add(new ItemStack(ModItems.BOLT_DURA.get(),part.getPaidBolts()));
        return drops;
    }
}
