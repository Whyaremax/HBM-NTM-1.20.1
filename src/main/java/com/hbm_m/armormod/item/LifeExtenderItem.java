package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.network.LifeExtenderHudPacket;
import com.hbm_m.network.ModPacketHandler;
import com.hbm_m.platform.PlayerPersistentData;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The personal, rechargeable Mark III shield. Not extra max health or vanilla absorption. */
@Mod.EventBusSubscriber(modid = RefStrings.MODID)
public final class LifeExtenderItem extends ItemArmorMod {
    public static final int CAPACITY = 25;
    public static final int RECHARGE_DELAY = 60;
    private static final int MAX_QUIET_TICKS = RECHARGE_DELAY + 100;
    private static final String SAVE = "hbm_m:life_extender";
    private static final String CHARGE = "Charge";
    private static final String QUIET = "QuietTicks";
    private static final Map<ServerPlayer, Integer> DISPLAYED = new WeakHashMap<>();

    public LifeExtenderItem() { super(new Properties(), ArmorModificationHelper.kevlar); }

    public static boolean isFitted(Player player) {
        if (player == null) return false;
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof ArmorItem armor) || armor.getType() != ArmorItem.Type.CHESTPLATE) return false;
        var part = ArmorModificationHelper.pryMod(chest, ArmorModificationHelper.kevlar);
        return part.getCount() == 1 && part.getItem() instanceof LifeExtenderItem;
    }

    public static float charge(Player player) {
        return isFitted(player) ? parseCharge(PlayerPersistentData.get(player).getCompound(SAVE)) : 0;
    }

    private static float parseCharge(CompoundTag state) {
        float raw = state.getFloat(CHARGE);
        return Float.isFinite(raw) ? Mth.clamp(raw, 0, CAPACITY) : 0;
    }

    private static CompoundTag state(CompoundTag playerData) {
        if (!playerData.contains(SAVE, Tag.TAG_COMPOUND)) playerData.put(SAVE, new CompoundTag());
        return playerData.getCompound(SAVE);
    }

    public static void tickPlayer(Player player) {
        if (!(player instanceof ServerPlayer server)) return;
        var data = PlayerPersistentData.get(server);
        if (!server.isAlive() || server.isSpectator() || !isFitted(server)) {
            data.remove(SAVE);
            // Do not send empty HUD packets for ordinary unmodified players.
            if (DISPLAYED.containsKey(server)) sync(server, -1);
            return;
        }
        var state = state(data);
        int quiet = Math.min(MAX_QUIET_TICKS, Mth.clamp(state.getInt(QUIET), 0, MAX_QUIET_TICKS) + 1);
        state.putInt(QUIET, quiet);
        float current = parseCharge(state);
        if (quiet > RECHARGE_DELAY) current = Math.min(CAPACITY, current + .005f * (quiet - RECHARGE_DELAY));
        state.putFloat(CHARGE, current);
        sync(server, toTenths(current));
    }

    /** Called only on a positive, authoritative LivingHurtEvent, before First Aid divides damage among limbs. */
    public static float absorb(Player player, DamageSource source, float amount) {
        if (!(player instanceof ServerPlayer server) || !isFitted(player)
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return amount;
        var state = state(PlayerPersistentData.get(player));
        float absorbed = Math.min(parseCharge(state), amount);
        float remaining = parseCharge(state) - absorbed;
        state.putFloat(CHARGE, remaining);
        state.putInt(QUIET, 0);
        sync(server, toTenths(remaining));
        return amount - absorbed;
    }

    private static int toTenths(float value) { return (int) (value * 10); }

    private static void sync(ServerPlayer player, int tenths) {
        if (player.getServer() == null || player.getServer().getPlayerList().getPlayer(player.getUUID()) != player) return;
        Integer last = DISPLAYED.put(player, tenths);
        if (last == null || last != tenths)
            ModPacketHandler.sendToPlayer(player, LifeExtenderHudPacket.ID, new LifeExtenderHudPacket(tenths));
        if (tenths < 0) DISPLAYED.remove(player);
    }

    @SubscribeEvent
    public static void clonePlayer(PlayerEvent.Clone event) {
        if (event.getEntity().level().isClientSide) return;
        var previous = PlayerPersistentData.get(event.getOriginal());
        var next = PlayerPersistentData.get(event.getEntity());
        if (event.isWasDeath()) next.remove(SAVE);
        else if (previous.contains(SAVE, Tag.TAG_COMPOUND)) next.put(SAVE, previous.getCompound(SAVE).copy());
    }

    @SubscribeEvent
    public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer server) DISPLAYED.remove(server);
    }

    @Override public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable("tooltip.hbm_m.life_extender.shield", CAPACITY),
                Component.translatable("tooltip.hbm_m.life_extender.recharge", RECHARGE_DELAY / 20));
    }
}
