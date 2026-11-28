package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ArmorMagnetItem extends ItemArmorMod {
    public static final int INTERVAL = 4;
    public static final int MAX_ITEMS_PER_PULSE = 64;
    private static final double SPEED_CAP = .8D;
    private static final String DISABLED = "hbm_m:magnetDisabled";
    private static final String LAST_TOGGLE = "hbm_m:lastMagnetToggle";
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private final int range;

    public ArmorMagnetItem(int range) {
        super(new Properties(), ArmorModificationHelper.extra);
        this.range = range;
    }

    private static int rangeIn(LivingEntity wearer, EquipmentSlot slot) {
        var stack = wearer.getItemBySlot(slot);
        return stack.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == slot
                && ArmorModificationHelper.pryMod(stack, ArmorModificationHelper.extra).getItem() instanceof ArmorMagnetItem magnet
                ? magnet.range : 0;
    }

    public static boolean wearsMagnet(LivingEntity wearer) {
        for (var slot : SLOTS) if (rangeIn(wearer, slot) != 0) return true;
        return false;
    }

    public static boolean isEnabled(Player player) {
        return !player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(DISABLED);
    }

    public static boolean toggle(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || !wearsMagnet(player)) return false;
        var root = player.getPersistentData();
        long now = player.serverLevel().getGameTime();
        if (root.contains(LAST_TOGGLE, Tag.TAG_LONG)) {
            long elapsed = now - root.getLong(LAST_TOGGLE);
            if (elapsed >= 0 && elapsed < 5) return false;
        }
        root.putLong(LAST_TOGGLE, now);
        boolean enabled = !isEnabled(player);
        var persistent = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (enabled) persistent.remove(DISABLED); else persistent.putBoolean(DISABLED, true);
        root.put(Player.PERSISTED_NBT_TAG, persistent);
        player.displayClientMessage(Component.translatable(enabled ? "message.hbm_m.armor_magnet.on" : "message.hbm_m.armor_magnet.off"), true);
        return true;
    }

    public static void tickWorn(LivingEntity wearer) {
        var level = wearer.level();
        if (level.isClientSide || Math.floorMod(level.getGameTime() + wearer.getId(), INTERVAL) != 0
                || !wearer.isAlive() || wearer.isSpectator()) return;
        int head = rangeIn(wearer, EquipmentSlot.HEAD), chest = rangeIn(wearer, EquipmentSlot.CHEST);
        int legs = rangeIn(wearer, EquipmentSlot.LEGS), feet = rangeIn(wearer, EquipmentSlot.FEET);
        int radius = Math.max(Math.max(head, chest), Math.max(legs, feet));
        if (radius == 0 || (wearer instanceof Player p && !isEnabled(p))) return;

        var bounds = wearer.getBoundingBox();
        var sensed = new ArrayList<ItemEntity>();
        // Entity lookup never loads distant chunks. One bounded query even
        // when several armor pieces contribute to the same item's motion.
        level.getEntities(EntityTypeTest.forClass(ItemEntity.class), bounds.inflate(radius),
                item -> item.isAlive() && !item.hasPickUpDelay() && !item.getItem().isEmpty(),
                sensed, MAX_ITEMS_PER_PULSE);
        AABB a = head == 0 ? null : bounds.inflate(head);
        AABB b = chest == 0 ? null : bounds.inflate(chest);
        AABB c = legs == 0 ? null : bounds.inflate(legs);
        AABB d = feet == 0 ? null : bounds.inflate(feet);
        for (var item : sensed) {
            var hitBox = item.getBoundingBox();
            int power = (intersects(a, hitBox) ? 1 : 0) + (intersects(b, hitBox) ? 1 : 0)
                    + (intersects(c, hitBox) ? 1 : 0) + (intersects(d, hitBox) ? 1 : 0);
            var delta = wearer.position().subtract(item.position());
            if (power == 0 || delta.lengthSqr() < 1.0e-4) continue;
            var direction = delta.normalize();
            Vec3 prior = item.getDeltaMovement();
            Vec3 next = prior.add(direction.scale(.05D * INTERVAL * power));
            if (direction.y > 0D && next.y < .04D) next = next.add(0D, .2D, 0D);
            // Don't amplify an item that was already moving faster than the
            // normal cap, or erase velocity imposed by another mechanic.
            if (next.lengthSqr() > SPEED_CAP * SPEED_CAP) {
                if (prior.lengthSqr() > SPEED_CAP * SPEED_CAP) {
                    if (next.lengthSqr() >= prior.lengthSqr()) continue;
                } else next = next.normalize().scale(SPEED_CAP);
            }
            item.setDeltaMovement(next);
            item.hasImpulse = true;
        }
    }

    private static boolean intersects(AABB range, AABB item) { return range != null && range.intersects(item); }

    @Override public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable("tooltip.hbm_m.armor_magnet", range));
    }

    @Override public List<Component> getFittedEffectTooltipLines(ItemStack armor) { return getEffectTooltipLines(); }
}
