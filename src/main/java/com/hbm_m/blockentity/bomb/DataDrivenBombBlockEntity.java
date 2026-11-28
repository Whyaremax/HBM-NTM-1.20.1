package com.hbm_m.blockentity.bomb;

import com.hbm_m.advancement.Milestones;
import com.hbm_m.block.bomb.DataDrivenBombBlock;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.bomb.BombDefinition;
import com.hbm_m.bomb.BombDefinitionManager;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.inventory.menu.DataDrivenBombMenu;
import com.hbm_m.lib.RefStrings;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

//? if forge {
import net.minecraftforge.common.world.ForgeChunkManager;
//?}

/** Persistent arming/fuse state and validated inventory shared by all placeable bombs. */
public class DataDrivenBombBlockEntity extends NukeBaseBlockEntity {
    private ResourceLocation definitionId;
    private boolean armed;
    private int fuseRemaining;
    /** Runtime mirror only; Forge persists the actual owner ticket. */
    private transient boolean chunkTicketHeld;

    public DataDrivenBombBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.DATA_DRIVEN_BOMB_BE.get(), pos, state,
                state.getBlock() instanceof DataDrivenBombBlock bomb ? bomb.definitionId() : null);
    }

    /**
     * Compatibility constructor for published bomb block-entity registry IDs.
     * Old Fat Man and Prototype saves keep their original type IDs while using
     * the same authoritative inventory, fuse, and detonation implementation.
     */
    protected DataDrivenBombBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
                                        @Nullable ResourceLocation definitionId) {
        super(type, pos, state, BombDefinition.MAX_COMPONENT_SLOTS);
        this.definitionId = definitionId;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DataDrivenBombBlockEntity bomb) {
        if (!bomb.armed || !(level instanceof ServerLevel serverLevel)) return;
        bomb.setChunkTicket(serverLevel, true);
        if (bomb.fuseRemaining > 0) {
            bomb.fuseRemaining--;
            bomb.setChangedAndSync();
        }
        if (bomb.fuseRemaining <= 0) bomb.detonate(serverLevel);
    }

    private BombDefinition definition() {
        if (definitionId == null && getBlockState().getBlock() instanceof DataDrivenBombBlock bomb) {
            definitionId = bomb.definitionId();
        }
        return BombDefinitionManager.require(definitionId);
    }

    public int activeSlotCount() {
        return BombDefinitionManager.find(definitionId).map(BombDefinition::slotCount).orElse(0);
    }

    @Override
    public int getMaxStackSize() {
        return BombDefinitionManager.find(definitionId).map(BombDefinition::maxStackSize).orElse(1);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return !armed && BombDefinitionManager.find(definitionId)
                .map(definition -> definition.mayPlace(slot, stack))
                .orElse(false);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, net.minecraft.core.Direction direction) {
        return !armed;
    }

    @Override
    public boolean isReady() {
        return BombDefinitionManager.find(definitionId).map(definition -> definition.evaluate(this).ready()).orElse(false);
    }

    public boolean arm() {
        return arm(null);
    }

    public boolean arm(@Nullable Player player) {
        if (armed || level == null || level.isClientSide || !isReady()) return false;
        BombDefinition definition = definition();
        Milestones.rememberOperator(this, player);
        armed = true;
        fuseRemaining = definition.fuseTicks();
        if (level instanceof ServerLevel serverLevel) setChunkTicket(serverLevel, true);
        setChangedAndSync();
        if (fuseRemaining == 0 && level instanceof ServerLevel serverLevel) detonate(serverLevel);
        return true;
    }

    public boolean disarm() {
        if (!armed) return false;
        armed = false;
        fuseRemaining = 0;
        if (level instanceof ServerLevel serverLevel) setChunkTicket(serverLevel, false);
        setChangedAndSync();
        return true;
    }

    private void detonate(ServerLevel level) {
        if (!armed || !isReady()) {
            disarm();
            return;
        }
        BombDefinition definition = definition();
        BombDefinition.Evaluation evaluation = definition.evaluate(this);
        BlockPos center = worldPosition.immutable();
        clearContent(); // Components are consumed, never duplicated as drops.
        armed = false;
        fuseRemaining = 0;
        setChunkTicket(level, false);
        level.setBlock(center, Blocks.AIR.defaultBlockState(), 3);
        var operator = Milestones.operator(this);
        ExplosionService.get(level.getServer()).enqueue(level, definition, center, evaluation, operator);
        Milestones.bombDetonated(level, operator, definition.id(), evaluation.profile());
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (armed && level instanceof ServerLevel serverLevel) {
            setChunkTicket(serverLevel, true);
        }
    }

    /** Called by the owning block when it is genuinely replaced, not on chunk unload. */
    public void releaseChunkTicket() {
        if (level instanceof ServerLevel serverLevel) setChunkTicket(serverLevel, false);
    }

    private void setChunkTicket(ServerLevel level, boolean add) {
        if (add == chunkTicketHeld) return;
        ChunkPos chunk = new ChunkPos(worldPosition);
        //? if forge {
        ForgeChunkManager.forceChunk(level, RefStrings.MODID, worldPosition,
                chunk.x, chunk.z, add, true);
        chunkTicketHeld = add;
        //?} else {
        /*chunkTicketHeld = false;
        *///?}
    }

    @Override
    protected Component getDefaultName() {
        return BombDefinitionManager.find(definitionId)
                .map(definition -> Component.translatable(definition.translationKey()))
                .orElse(Component.translatable("container.hbm_m.data_driven_bomb"));
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new DataDrivenBombMenu(id, inventory, this);
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        if (armed || index < 0 || index >= activeSlotCount()) return;
        super.setItem(index, stack);
        setChangedAndSync();
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (armed) return ItemStack.EMPTY;
        ItemStack result = super.removeItem(slot, amount);
        if (!result.isEmpty()) setChangedAndSync();
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
        if (armed) return ItemStack.EMPTY;
        ItemStack result = super.removeItemNoUpdate(index);
        if (!result.isEmpty()) setChangedAndSync();
        return result;
    }

    private void setChangedAndSync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        // Published Fat Man and Prototype saves predate this field. Keep the
        // definition supplied by their save-compatible block-entity type when
        // loading old NBT rather than parsing an absent string as a new ID.
        if (tag.contains("BombDefinition", CompoundTag.TAG_STRING)) {
            ResourceLocation loadedId = ResourceLocation.tryParse(tag.getString("BombDefinition"));
            if (loadedId != null) definitionId = loadedId;
        }
        armed = tag.getBoolean("Armed");
        fuseRemaining = Math.max(0, tag.getInt("FuseRemaining"));
        // Depending on the chunk-load path, Forge can attach the block entity
        // before or after its saved NBT is applied. Reconcile in both load()
        // and onLoad() so an armed save always mirrors (and, for older saves,
        // creates) its persistent ticking ticket before normal ticking begins.
        if (level instanceof ServerLevel serverLevel) {
            setChunkTicket(serverLevel, armed);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (definitionId != null) tag.putString("BombDefinition", definitionId.toString());
        tag.putBoolean("Armed", armed);
        tag.putInt("FuseRemaining", fuseRemaining);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Nullable
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        CompoundTag tag = packet.getTag();
        if (tag != null) load(tag);
    }

    public ResourceLocation definitionId() { return definitionId; }
    public boolean isArmed() { return armed; }
    public int fuseRemaining() { return fuseRemaining; }
    public boolean isChunkTicketHeld() { return chunkTicketHeld; }
}
