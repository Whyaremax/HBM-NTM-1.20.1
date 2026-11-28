package com.hbm_m.item.protection;

import java.util.List;
import java.util.function.Supplier;

import com.hbm_m.item.ModItems;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

/** The four pieces that seal the Battle Hazmat suit. PaA Mining pieces never count. */
public final class PaABattleHazmat {
    public enum Piece {
        HELMET(EquipmentSlot.HEAD, () -> ModItems.PAA_HELMET.orElse(null)),
        CHESTPLATE(EquipmentSlot.CHEST, () -> ModItems.PAA_CHESTPLATE.orElse(null)),
        LEGGINGS(EquipmentSlot.LEGS, () -> ModItems.PAA_LEGGINGS.orElse(null)),
        BOOTS(EquipmentSlot.FEET, () -> ModItems.PAA_BOOTS.orElse(null));

        private final EquipmentSlot slot;
        private final Supplier<Item> item;

        Piece(EquipmentSlot slot, Supplier<Item> item) {
            this.slot = slot;
            this.item = item;
        }

        private boolean isWornBy(LivingEntity wearer) {
            Item expected = item.get();
            return expected != null && wearer.getItemBySlot(slot).is(expected);
        }
    }

    private static final List<Piece> PIECES = List.of(Piece.values());

    private PaABattleHazmat() {}

    public static boolean isSealed(LivingEntity wearer) {
        for (Piece piece : PIECES) if (!piece.isWornBy(wearer)) return false;
        return true;
    }

    public static List<Piece> missingPieces(LivingEntity wearer) {
        return PIECES.stream().filter(piece -> !piece.isWornBy(wearer)).toList();
    }
}
