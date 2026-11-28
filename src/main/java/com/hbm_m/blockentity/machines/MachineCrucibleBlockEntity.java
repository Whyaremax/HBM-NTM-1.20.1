package com.hbm_m.blockentity.machines;

import com.hbm_m.blockentity.ExternalMachineBlockEntity;

import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.inventory.material.MaterialStack;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.platform.ModItemStackHandler;
import com.hbm_m.recipe.CrucibleSmeltingRecipes;
import com.hbm_m.recipe.MoltenAlloyRecipe;
import com.hbm_m.recipe.MoltenAlloyRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class MachineCrucibleBlockEntity extends ExternalMachineBlockEntity {

    public static final int INPUT_SLOTS    = 9;
    public static final int LIQUID_CAPACITY = 18_000;
    public static final int PROCESS_TIME   = 200;
    private static final int MAX_HEAT      = 10_000;
    private static final int TU_PER_TICK   = 500;

    private final ModItemStackHandler itemHandler = new ModItemStackHandler(INPUT_SLOTS) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
    };
    private LazyOptional<IItemHandler> itemHandlerOpt = LazyOptional.of(() -> itemHandler);
    // One FE becomes one unit of the existing heat buffer, as with HBM heaters.
    // No extraction: this is a heater, not a generator or a battery.
    private boolean heaterCapsLive = true;
    private int heaterGeneration;
    private IEnergyStorage forgeHeater = createForgeHeater();
    private IEnergyStorage createForgeHeater() { return new IEnergyStorage() {
        private final int born = heaterGeneration;
        private boolean live() {
            return heaterCapsLive && born == heaterGeneration && !isRemoved()
                    && level != null && level.hasChunkAt(worldPosition) && level.getBlockEntity(worldPosition) == MachineCrucibleBlockEntity.this;
        }
        @Override public int receiveEnergy(int amount, boolean simulate) {
            if (!canReceive() || amount <= 0) return 0;
            int accepted = (int) Math.min(Math.min(amount, Math.max(0, maxHeat - heat)),
                    Math.min(TU_PER_TICK, Math.max(1L, ModClothConfig.get().externalEnergyTransferLimit)));
            if (!simulate && accepted > 0) { heat += accepted; setChanged(); }
            return accepted;
        }
        @Override public int extractEnergy(int amount, boolean simulate) { return 0; }
        @Override public int getEnergyStored() { return live() ? heat : 0; }
        @Override public int getMaxEnergyStored() { return live() ? maxHeat : 0; }
        @Override public boolean canExtract() { return false; }
        @Override public boolean canReceive() { return live() && ModClothConfig.get().enableExternalEnergy; }
    }; }
    private LazyOptional<IEnergyStorage> forgeHeaterOpt = LazyOptional.of(() -> forgeHeater);

    public  int   heat        = 0;
    private int   maxHeat     = MAX_HEAT;
    private int   progress    = 0;
    private int   processTime = PROCESS_TIME;
    /** Less than one mB per material, never pooled into a different element. */
    private final java.util.EnumMap<MaterialType, Integer> meltNinths = new java.util.EnumMap<>(MaterialType.class);
    public int getFractionalMeltNinths(MaterialType type) { return meltNinths.getOrDefault(type, 0); }
    private int fractionalTotal() { int total = 0; for (int value : meltNinths.values()) total += value; return total; }
    private boolean canMelt(CrucibleSmeltingRecipes.SmeltingEntry entry) {
        return (long) totalMoltenAmount() * 9 + fractionalTotal() + entry.amountNinths() <= (long) LIQUID_CAPACITY * 9;
    }
    private void meltOne(CrucibleSmeltingRecipes.SmeltingEntry entry) {
        long total = entry.amountNinths() + getFractionalMeltNinths(entry.output());
        int whole = (int) (total / 9), remainder = (int) (total % 9);
        if (whole > 0) addMaterial(new MaterialStack(entry.output(), whole));
        if (remainder == 0) meltNinths.remove(entry.output()); else meltNinths.put(entry.output(), remainder);
    }

    /**
     * Molten material pool. Unlike a single-material tank, the crucible can hold
     * several different molten materials simultaneously (like the 1.7.10
     * TileEntityCrucible's recipeStack), which is what lets alloying recipes
     * (steel, dura steel, bronzes, ...) combine multiple inputs at once.
     */
    private final List<MaterialStack> molten = new ArrayList<>();

    private float fillLevel = 0f;
    private int   fillColor = 0xFFC18336;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int i) { return switch (i) {
            case 0 -> progress; case 1 -> processTime;
            case 2 -> heat;     case 3 -> maxHeat;
            case 4 -> totalMoltenAmount();
            case 5 -> LIQUID_CAPACITY;
            default -> 0; }; }
        @Override public void set(int i, int v) { switch (i) {
            case 0 -> progress    = v; case 1 -> processTime = v;
            case 2 -> heat        = v; case 3 -> maxHeat     = v; } }
        @Override public int getCount() { return 6; }
    };

    public MachineCrucibleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CRUCIBLE_BE.get(), pos, state);
    }

    public IItemHandler          getItemHandler()        { return itemHandler; }
    public ModItemStackHandler   getModItemStackHandler() { return itemHandler; }
    public ContainerData         getData()               { return data; }
    public float                 getFillLevel()          { return fillLevel; }
    public int                   getFillColor()          { return fillColor; }

    /** Returns the single largest molten material for display purposes, or null if empty. */
    public @Nullable MaterialStack getMaterialStack() {
        MaterialStack biggest = null;
        for (MaterialStack ms : molten) {
            if (biggest == null || ms.amount > biggest.amount) biggest = ms;
        }
        return biggest;
    }

    public List<MaterialStack> getMoltenPool() { return molten; }

    private int totalMoltenAmount() {
        long total = 0;
        for (MaterialStack ms : molten) total += Math.max(0, ms.amount);
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MachineCrucibleBlockEntity be) {
        int oldHeat = be.heat, oldProg = be.progress;
        int oldAmt  = be.totalMoltenAmount();

        long pulled = 0L;
        for (int dy = 1; dy <= 2 && pulled <= 0; dy++)
            for (int dx = -2; dx <= 2 && pulled <= 0; dx++)
                for (int dz = -2; dz <= 2 && pulled <= 0; dz++)
                    pulled = tryPull(level, pos.offset(dx, -dy, dz), be);

        if (pulled <= 0) be.heat = Math.max(0, be.heat - 2);

        int slot = be.findSmeltSlot();
        boolean canSmelt = slot >= 0 && be.heat > 0;
        if (canSmelt) {
            ItemStack in = be.itemHandler.getStackInSlot(slot);
            var entry = CrucibleSmeltingRecipes.resolve(in);
            if (entry != null && be.canMelt(entry)) {
                be.progress++;
                be.heat = Math.max(0, be.heat - 1);
                if (be.progress >= be.processTime) {
                    in.shrink(1);
                    be.meltOne(entry);
                    be.progress = 0;
                }
            } else {
                be.progress = 0;
            }
        } else {
            be.progress = 0;
        }

        be.tryAlloy(level);
        be.tryPourFront(level, pos, state);

        int newAmt = be.totalMoltenAmount();
        MaterialStack primary = be.getMaterialStack();
        be.fillLevel = Math.min(1f, (float) newAmt / LIQUID_CAPACITY);
        be.fillColor = primary != null ? (0xFF000000 | primary.type.color) : 0xFFC18336;

        if (oldHeat != be.heat || oldProg != be.progress || oldAmt != newAmt) {
            be.setChanged();
            level.sendBlockUpdated(pos, state, state, 3);
        }
    }

    private boolean canAccept(@Nullable MaterialStack ms) {
        if (ms == null) return false;
        return ms.amount >= 0 && (long) totalMoltenAmount() * 9 + fractionalTotal() + (long) ms.amount * 9 <= (long) LIQUID_CAPACITY * 9;
    }

    private void addMaterial(MaterialStack ms) {
        for (MaterialStack existing : molten) {
            if (existing.type == ms.type) {
                existing.amount += ms.amount;
                return;
            }
        }
        molten.add(ms.copy());
    }

    private int poolAmount(MaterialType type) {
        long total=0;for(MaterialStack ms:molten)if(ms.type==type)total+=Math.max(0,ms.amount);return (int)Math.min(Integer.MAX_VALUE,total);
    }

    public long getMaterialNinths(MaterialType type){return (long)poolAmount(type)*9+getFractionalMeltNinths(type);}
    private void setMaterialNinths(MaterialType type,long amount){
        if(amount<0||amount>(long)LIQUID_CAPACITY*9)throw new IllegalArgumentException("Invalid molten pool amount");
        molten.removeIf(stack->stack.type==type);
        int whole=(int)(amount/9),fraction=(int)(amount%9);
        if(whole>0)molten.add(new MaterialStack(type,whole));
        if(fraction>0)meltNinths.put(type,fraction);else meltNinths.remove(type);
    }

    private boolean poolHasAll(MaterialStack[] required) {
        for (MaterialStack req : required) if (poolAmount(req.type) < req.amount) return false;
        return true;
    }

    private void poolConsume(MaterialStack req) {
        for (int i = 0; i < molten.size(); i++) {
            MaterialStack ms = molten.get(i);
            if (ms.type == req.type) {
                ms.amount -= req.amount;
                if (ms.amount <= 0) molten.remove(i);
                return;
            }
        }
    }

    /**
     * Combines molten materials into alloys (steel, dura steel, bronzes, ...)
     * whenever the pool holds enough of every required input.
     * Port of the 1.7.10 TileEntityCrucible#tryRecipe, generalized over all
     * registered {@link MoltenAlloyRecipe}s instead of a single active recipe.
     */
    private void tryAlloy(Level level) {
        long time = level.getGameTime();
        for (MoltenAlloyRecipe recipe : MoltenAlloyRecipes.getRecipes()) {
            if (recipe.frequency > 0 && time % recipe.frequency != 0) continue;
            if(recipe.inputNinths().entrySet().stream().anyMatch(entry->getMaterialNinths(entry.getKey())<entry.getValue()))continue;
            long outputTotal=recipe.outputNinths().values().stream().mapToLong(Long::longValue).sum();
            long inputTotal=recipe.inputNinths().values().stream().mapToLong(Long::longValue).sum();
            // don't let the reaction overflow the tank
            if ((long) totalMoltenAmount()*9+fractionalTotal()-inputTotal+outputTotal > (long) LIQUID_CAPACITY*9) continue;
            recipe.inputNinths().forEach((material,amount)->setMaterialNinths(material,getMaterialNinths(material)-amount));
            recipe.outputNinths().forEach((material,amount)->setMaterialNinths(material,getMaterialNinths(material)+amount));
        }
    }

    private int findSmeltSlot() {
        for (int i = 0; i < INPUT_SLOTS; i++) {
            ItemStack s = itemHandler.getStackInSlot(i);
            if (s.isEmpty()) continue;
            var entry = CrucibleSmeltingRecipes.resolve(s);
            if (entry != null && canMelt(entry)) return i;
        }
        return -1;
    }

    /**
     * Original behavior (TileEntityCrucible): the crucible pours out the FRONT
     * (1 block in facing direction), casting a hitscan up to 6 blocks straight
     * down, in portions of 3 nuggets per tick, into any ICrucibleAcceptor
     * (channel, basin with mold, ...). Nothing is lost if no target is found.
     * Only the single largest molten material is poured per tick, mirroring the
     * original's "drain top of the stack" behavior.
     */
    private static final int POUR_PORTION = MaterialStack.MB_PER_INGOT / 3;
    private static final int POUR_RANGE   = 6;

    private void tryPourFront(Level level, BlockPos cruciblePos, BlockState state) {
        MaterialStack top = getMaterialStack();
        if (top == null || top.isEmpty()) return;

        Direction facing = state.hasProperty(com.hbm_m.block.machines.MachineCrucibleBlock.FACING)
                ? state.getValue(com.hbm_m.block.machines.MachineCrucibleBlock.FACING)
                : Direction.NORTH;

        // The OBJ model's green pouring spout sits 90° counterclockwise from FACING
        // (model space: spout at west for facing=north) — pour where the spout is.
        Direction pourDir = facing.getCounterClockWise();

        // Original: pour point is 1.875 blocks from the multiblock center → the
        // block column 2 in front. Distance 1 is tried as fallback since our
        // crucible is a single block and blocks can be placed inside the model.
        for (int dist = 2; dist >= 1; dist--) {
            BlockPos pourPos = cruciblePos.relative(pourDir, dist);

            MaterialStack portion = new MaterialStack(top.type, Math.min(top.amount, POUR_PORTION));
            int poured = com.hbm_m.util.CrucibleUtil.pourSingleStack(level, pourPos, POUR_RANGE, portion);

            if (poured > 0) {
                poolConsume(new MaterialStack(top.type, poured));
                return;
            }
        }
    }

    /** The crucible model spans 3×3 blocks — keep the molten surface visible (Forge render culling). */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(
                worldPosition.getX() - 1, worldPosition.getY(),     worldPosition.getZ() - 1,
                worldPosition.getX() + 2, worldPosition.getY() + 2, worldPosition.getZ() + 2);
    }

    private static long pullEnergy(IEnergyProvider p, MachineCrucibleBlockEntity be) {
        if (!p.canExtract() || be.heat >= be.maxHeat) return 0L;
        long req = Math.min((long)(be.maxHeat - be.heat), TU_PER_TICK);
        long got = p.extractEnergy(req, false);
        if (got > 0) be.heat = Math.min(be.maxHeat, be.heat + (int) got);
        return got;
    }

    private static long tryPull(Level level, BlockPos src, MachineCrucibleBlockEntity be) {
        if (level.isOutsideBuildHeight(src) || !level.hasChunkAt(src)) return 0L;
        BlockEntity te = level.getBlockEntity(src);
        if (te == null) return 0L;
        long pulled = te.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER, Direction.UP)
                .map(p -> pullEnergy(p, be))
                .orElseGet(() -> te.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER)
                        .map(p -> pullEnergy(p, be)).orElse(0L));
        if (pulled > 0 || !be.forgeHeater.canReceive()) return pulled;
        // FE-only blocks below the crucible may supply heat too. Never debit both
        // capabilities of a dual HBM/FE source for the same transfer.
        return te.getCapability(ForgeCapabilities.ENERGY, Direction.UP).map(source -> {
            int request = be.forgeHeater.receiveEnergy(TU_PER_TICK, true);
            if (!source.canExtract() || request <= 0) return 0L;
            int received = source.extractEnergy(request, false);
            return (long) be.forgeHeater.receiveEnergy(received, false);
        }).orElse(0L);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getMachineCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) return itemHandlerOpt.cast();
        if (cap == ForgeCapabilities.ENERGY) return forgeHeaterOpt.cast();
        return super.getMachineCapability(cap, side);
    }

    @Override public void invalidateCaps() {
        heaterCapsLive = false; heaterGeneration++;
        super.invalidateCaps(); itemHandlerOpt.invalidate(); forgeHeaterOpt.invalidate();
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        itemHandlerOpt = LazyOptional.of(() -> itemHandler);
        heaterCapsLive = true; heaterGeneration++; forgeHeater = createForgeHeater();
        forgeHeaterOpt = LazyOptional.of(() -> forgeHeater);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("inventory", itemHandler.serializeNBT());
        tag.putInt("heat", heat); tag.putInt("progress", progress);
        tag.putFloat("fillLevel", fillLevel); tag.putInt("fillColor", fillColor);

        ListTag list = new ListTag();
        for (MaterialStack ms : molten) {
            CompoundTag entry = new CompoundTag();
            ms.writeToNBT(entry);
            list.add(entry);
        }
        tag.put("molten", list);
        var fractions = new ListTag();
        meltNinths.forEach((material, ninths) -> {
            var entry = new CompoundTag(); entry.putInt("material", material.id); entry.putInt("ninths", ninths); fractions.add(entry);
        });
        tag.put("melt_ninths", fractions);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("inventory")) itemHandler.deserializeNBT(tag.getCompound("inventory"));
        heat = Math.max(0, Math.min(maxHeat, tag.getInt("heat"))); progress = Math.max(0, Math.min(PROCESS_TIME - 1, tag.getInt("progress")));
        fillLevel = tag.getFloat("fillLevel"); fillColor = tag.getInt("fillColor");

        molten.clear();
        meltNinths.clear();
        // Old saves have no carry. Invalid/duplicate entries never print mass.
        var fractional = tag.getList("melt_ninths", net.minecraft.nbt.Tag.TAG_COMPOUND);
        var seenMaterials = java.util.EnumSet.noneOf(MaterialType.class);
        for (int index = 0; index < fractional.size(); index++) {
            var entry = fractional.getCompound(index); var material = MaterialType.byId(entry.getInt("material")); int ninths = entry.getInt("ninths");
            if (material != null && seenMaterials.add(material) && entry.contains("ninths", net.minecraft.nbt.Tag.TAG_INT) && ninths > 0 && ninths < 9)
                meltNinths.put(material, ninths);
        }
        if (tag.contains("molten")) {
            ListTag list = tag.getList("molten", net.minecraft.nbt.Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                MaterialStack ms = MaterialStack.readFromNBT(list.getCompound(i));
                if (ms != null) molten.add(ms);
            }
        } else if (tag.contains("material")) {
            // legacy single-material save format
            MaterialStack ms = MaterialStack.readFromNBT(tag.getCompound("material"));
            if (ms != null) molten.add(ms);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
}
