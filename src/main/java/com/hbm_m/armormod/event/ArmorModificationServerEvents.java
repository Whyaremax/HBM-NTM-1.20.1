package com.hbm_m.armormod.event;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

// Этот класс отвечает за корректировку здоровья игрока при смене брони с модификациями.
import com.hbm_m.lib.RefStrings;
import com.hbm_m.armormod.item.ArmorInsertItem;
import com.hbm_m.armormod.item.IronCladdingItem;
import com.hbm_m.armormod.item.ItemModServos;
import com.hbm_m.armormod.item.LiquidatorMedalItem;
import com.hbm_m.armormod.util.ArmorModificationHelper;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.entity.player.Player;
//? if forge {
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RefStrings.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
@SuppressWarnings("UnstableApiUsage")
public class ArmorModificationServerEvents {

    private static final Set<UUID> playersToUpdate = new HashSet<>();

    @SubscribeEvent
    public static void addWornModifiers(ItemAttributeModifierEvent event) {
        var stack = event.getItemStack();
        if (!(stack.getItem() instanceof ArmorItem armor) || event.getSlotType() != armor.getEquipmentSlot()
                || !ArmorModificationHelper.hasMods(stack)) return;
        var health = ArmorModificationHelper.pryMod(stack, ArmorModificationHelper.extra);
        if (health.getItem() instanceof com.hbm_m.armormod.item.ItemModHealth part && part.canFit(armor)) {
            part.getModifiers(stack).forEach((attribute, modifier) -> {
                if (event.getModifiers().get(attribute).stream().noneMatch(current -> current.getId().equals(modifier.getId())))
                    event.addModifier(attribute, modifier);
            });
        } else if (health.getItem() instanceof com.hbm_m.armormod.item.ItemModHealth) {
            // Keep the old upgrade recoverable at the table, but stop applying the old
            // HBM-tagged bonus to helmets/legs/boots. Don't touch unrelated attributes.
            var own = ArmorModificationHelper.MODIFIER_UUIDS.get(armor.getEquipmentSlot().getIndex());
            var tag = stack.getTag();
            if (tag != null && tag.getList("AttributeModifiers", net.minecraft.nbt.Tag.TAG_COMPOUND).stream()
                    .anyMatch(value -> value instanceof net.minecraft.nbt.CompoundTag entry
                            && entry.getBoolean(ArmorModificationHelper.MODIFIER_MARKER_KEY)
                            && entry.getString("AttributeName").equals("minecraft:generic.max_health")
                            && entry.hasUUID("UUID") && entry.getUUID("UUID").equals(own))) {
                var saved = event.getModifiers().get(Attributes.MAX_HEALTH).stream().filter(value -> value.getId().equals(own)).toList();
                saved.forEach(value -> event.removeModifier(Attributes.MAX_HEALTH, value));
            }
        }
        var lining = ArmorModificationHelper.pryMod(stack, ArmorModificationHelper.cladding);
        if (lining.getItem() instanceof IronCladdingItem iron) {
            iron.getModifiers(stack).forEach((attribute, modifier) -> {
                if (event.getModifiers().get(attribute).stream().noneMatch(current -> current.getId().equals(modifier.getId()))) {
                    event.addModifier(attribute, modifier);
                }
            });
        }
        var servo = ArmorModificationHelper.pryMod(stack, ArmorModificationHelper.servos);
        if (servo.getItem() instanceof ItemModServos part && ArmorModificationHelper.isApplicable(stack, servo)) {
            part.getModifiers(stack).forEach((attribute, modifier) -> {
                if (event.getModifiers().get(attribute).stream().noneMatch(current -> current.getId().equals(modifier.getId())))
                    event.addModifier(attribute, modifier);
            });
        }
        if (event.getSlotType() == EquipmentSlot.CHEST) {
            var insert = ArmorModificationHelper.pryMod(stack, ArmorModificationHelper.kevlar);
            if (ArmorInsertItem.isUsable(insert) && insert.getItem() instanceof ArmorInsertItem item) {
                var speed = item.speedModifier();
                if (speed != null) event.addModifier(Attributes.MOVEMENT_SPEED, speed);
            }
        }
    }

    @SubscribeEvent
    public static void onWornProtectionTick(LivingEvent.LivingTickEvent event) {
        var wearer = event.getEntity();
        ArmorInsertItem.tickExposure(wearer);
        ItemModServos.tickEffects(wearer);
        LiquidatorMedalItem.tickDose(wearer);
        com.hbm_m.armormod.item.MedicalArmorModItem.tickSerum(wearer);
        com.hbm_m.armormod.item.ReactiveArmorModItem.tickProtection(wearer);
        com.hbm_m.armormod.item.ArmorMagnetItem.tickWorn(wearer);
        com.hbm_m.armormod.item.ArmorLubricantItem.tickParticles(wearer);
        com.hbm_m.armormod.item.GoldenWireCutterItem.tickWorn(wearer);
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getSlot().getType() == EquipmentSlot.Type.ARMOR && event.getEntity() instanceof Player) {
            playersToUpdate.add(event.getEntity().getUUID());
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            if (!playersToUpdate.isEmpty()) {
                for (UUID playerUUID : playersToUpdate.toArray(new UUID[0])) {
                    ServerPlayer player = event.getServer().getPlayerList().getPlayer(playerUUID);
                    if (player != null && player.getHealth() > player.getMaxHealth()) {
                        player.setHealth(player.getMaxHealth());
                    }
                }
                playersToUpdate.clear();
            }
        }
    }
}
//?}

//? if fabric {
/*import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import com.hbm_m.platform.PlatformHooks;
*///?}

//? if fabric {
/*public class ArmorModificationServerEvents {

    private static final Set<UUID> playersToUpdate = ConcurrentHashMap.newKeySet();
    private static final ConcurrentMap<UUID, ArmorSnapshot> lastArmor = new ConcurrentHashMap<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            // 1) Детектим изменение брони (Fabric не даёт удобного LivingEquipmentChangeEvent)
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                ArmorSnapshot now = ArmorSnapshot.capture(player);
                ArmorSnapshot prev = lastArmor.put(player.getUUID(), now);
                if (prev != null && !prev.equals(now)) {
                    playersToUpdate.add(player.getUUID());
                }
            }

            // 2) В конце тика корректируем здоровье, если максимум уменьшился
            if (!playersToUpdate.isEmpty()) {
                for (UUID uuid : playersToUpdate.toArray(new UUID[0])) {
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    if (player != null && player.getHealth() > player.getMaxHealth()) {
                        player.setHealth(player.getMaxHealth());
                    }
                }
                playersToUpdate.clear();
            }
        });
    }

    private record ArmorSnapshot(Object head, Object chest, Object legs, Object feet) {
        static ArmorSnapshot capture(LivingEntity e) {
            return new ArmorSnapshot(
                    key(e.getItemBySlot(EquipmentSlot.HEAD)),
                    key(e.getItemBySlot(EquipmentSlot.CHEST)),
                    key(e.getItemBySlot(EquipmentSlot.LEGS)),
                    key(e.getItemBySlot(EquipmentSlot.FEET))
            );
        }

        private static Object key(net.minecraft.world.item.ItemStack stack) {
            if (stack.isEmpty()) return "";
            return stack.getItem().builtInRegistryHolder().key().location().toString() + "#" + PlatformHooks.getItemTag(stack);
        }
    }
}
*///?}
