package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.inventory.fluid.ModFluids;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/** Wearable by itself or in a chestplate's Chestplate upgrade slot. The tank is fill-only. */
public class PortableJetpackItem extends ItemArmorMod implements Equipable {
    public enum Profile {
        LIFT("fly", 12_000, 6, 0xDB4837), BUILDER("break", 12_000, 6, 0x377FE1),
        VECTORED("vector", 16_000, 10, 0x56A846), BOOST("boost", 32_000, 30, 0xE9AE36),
        MODULAR("modular", 0, 0, 0x6DABB8);

        public final String id;
        public final int capacity, burnUnits, color;
        Profile(String id, int capacity, int burnUnits, int color) {
            this.id = id; this.capacity = capacity; this.burnUnits = burnUnits; this.color = color;
        }
        public Fluid fuel() { return this == BOOST ? ModFluids.BALEFIRE.getSource() : ModFluids.KEROSENE.getSource(); }
        public String fuelName() { return this == BOOST ? "balefire" : "kerosene"; }
    }

    protected static final String FUEL = "fuel"; // legacy name; absent means empty
    public static final int UNITS_PER_MB = 30;
    public final Profile profile;

    public PortableJetpackItem(Profile profile) {
        super(new Properties(), ArmorModificationHelper.plate_only);
        this.profile = profile;
    }

    @Override public EquipmentSlot getEquipmentSlot() { return EquipmentSlot.CHEST; }
    @Override public EquipmentSlot getEquipmentSlot(ItemStack stack) { return EquipmentSlot.CHEST; }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack pack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && pack.getCount() == 1) {
            InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            ItemStack held = player.getItemInHand(other);
            var source = FluidUtil.getFluidHandler(held.copyWithCount(1)).orElse(null);
            if (source == null) return InteractionResultHolder.pass(pack);
            var tank = new Tank(pack);
            if (FluidUtil.tryFluidTransfer(tank, source, capacity(pack), false).isEmpty()) return InteractionResultHolder.pass(pack);
            if (!level.isClientSide && !FluidUtil.tryFluidTransfer(tank, source, capacity(pack), true).isEmpty()
                    && !player.getAbilities().instabuild) {
                held.shrink(1);
                ItemStack remainder = source.getContainer();
                if (held.isEmpty()) player.setItemInHand(other, remainder);
                else if (!remainder.isEmpty()) ItemHandlerHelper.giveItemToPlayer(player, remainder);
            }
            return InteractionResultHolder.sidedSuccess(pack, level.isClientSide);
        }
        return swapWithEquipmentSlot(this, level, player, hand);
    }

    public int capacity(ItemStack stack) { return profile.capacity; }
    protected Fluid fuelFluid(ItemStack stack) { return profile.fuel(); }
    protected String fuelName(ItemStack stack) { return profile.fuelName(); }
    public int fuel(ItemStack stack) { return stack.getTag() == null ? 0 : net.minecraft.util.Mth.clamp(stack.getTag().getInt(FUEL), 0, capacity(stack)); }

    public boolean debitMillibucket(ItemStack stack) {
        int current = fuel(stack);
        if (stack.getCount() != 1 || current <= 0) return false;
        stack.getOrCreateTag().putInt(FUEL, current - 1);
        return true;
    }

    /** The installed stack is a copy; write it back only after a paid transfer. */
    public record Mounted(ItemStack chest, ItemStack pack, PortableJetpackItem item, boolean installed) {
        public void commit() { if (installed) ArmorModificationHelper.applyMod(chest, pack); }
    }

    public static @Nullable Mounted equipped(ItemStack chest) {
        if (chest.isEmpty() || chest.getCount() != 1) return null;
        if (chest.getItem() instanceof PortableJetpackItem item) return new Mounted(chest, chest, item, false);
        if (!ArmorModificationHelper.hasMods(chest)) return null;
        ItemStack pack = ArmorModificationHelper.pryMod(chest, ArmorModificationHelper.plate_only);
        return pack.getItem() instanceof PortableJetpackItem item && ArmorModificationHelper.isApplicable(chest, pack)
                ? new Mounted(chest, pack, item, true) : null;
    }

    public int fill(ItemStack stack, FluidStack resource, boolean commit) {
        if (stack.getCount() != 1 || resource.isEmpty() || resource.hasTag() || resource.getFluid() != fuelFluid(stack)) return 0;
        int existing = fuel(stack);
        int amount = Math.min(resource.getAmount(), capacity(stack) - existing);
        if (amount > 0 && commit) stack.getOrCreateTag().putInt(FUEL, existing + amount);
        return amount;
    }

    @Override public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return new ICapabilityProvider() {
            final LazyOptional<IFluidHandlerItem> fluid = LazyOptional.of(() -> new Tank(stack));
            @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
                return capability == ForgeCapabilities.FLUID_HANDLER_ITEM ? fluid.cast() : LazyOptional.empty();
            }
        };
    }

    private final class Tank implements IFluidHandlerItem {
        private final ItemStack stack;
        Tank(ItemStack stack) { this.stack = stack; }
        @Override public ItemStack getContainer() { return stack; }
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int tank) {
            int amount = fuel(stack);
            return tank == 0 && amount > 0 ? new FluidStack(fuelFluid(stack), amount) : FluidStack.EMPTY;
        }
        @Override public int getTankCapacity(int tank) { return tank == 0 ? capacity(stack) : 0; }
        @Override public boolean isFluidValid(int tank, FluidStack resource) {
            return tank == 0 && !resource.isEmpty() && !resource.hasTag() && resource.getFluid() == fuelFluid(stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) { return PortableJetpackItem.this.fill(stack, resource, action.execute()); }
        @Override public FluidStack drain(FluidStack resource, FluidAction action) { return FluidStack.EMPTY; }
        @Override public FluidStack drain(int amount, FluidAction action) { return FluidStack.EMPTY; }
    }

    @Override public boolean isBarVisible(ItemStack stack) { return capacity(stack) > 0; }
    @Override public int getBarWidth(ItemStack stack) { return capacity(stack) <= 0 ? 0 : Math.round(13F * fuel(stack) / capacity(stack)); }
    @Override public int getBarColor(ItemStack stack) { return profile.color; }

    @Override public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable("tooltip.hbm_m.jetpack." + profile.id),
                Component.translatable("tooltip.hbm_m.jetpack.controls", Component.keybind("key.jump"), Component.keybind("key.hbm_m.lunar_jetpack")));
    }
    @Override public List<Component> getFittedEffectTooltipLines(ItemStack chest) {
        var mounted = equipped(chest);
        if (mounted == null) return getEffectTooltipLines();
        var lines = new java.util.ArrayList<Component>();
        lines.add(fuelLine(mounted.pack()));
        lines.add(getEffectTooltipLines().get(0));
        lines.addAll(detailLines(mounted.pack()));
        return List.copyOf(lines);
    }
    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(fuelLine(stack));
        tooltip.addAll(detailLines(stack));
        tooltip.add(Component.translatable("tooltip.hbm_m.jetpack.fit"));
    }
    protected List<Component> detailLines(ItemStack pack) { return List.of(); }
    protected Component fuelLine(ItemStack stack) {
        return Component.translatable("tooltip.hbm_m.jetpack.fuel", Component.translatable("fluid.hbm_m." + fuelName(stack)), fuel(stack), capacity(stack));
    }
}
