package com.hbm_m.hazard;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.hbm_m.block.generic.BlockSellafieldSlaked;
import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.hazard.modifier.HazardModifier;
import com.hbm_m.hazard.type.HazardTypeBase;
import com.hbm_m.main.MainRegistry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Central item-hazard registry.
 *
 * <p>Hazards are deliberately restricted to items owned by {@code hbm_m}. Forge
 * tags are still used by recipes for material interchangeability, but are not
 * a trust boundary: assigning a hazard through {@code forge:*} would silently
 * contaminate Mekanism, Thermal, IC2-compatible, and datapack items. Keeping
 * this invariant here makes accidental cross-mod poisoning impossible even if
 * a future registration call is incorrect.</p>
 */

public final class HazardSystem {

    // Приватный конструктор, чтобы никто не мог создать экземпляр этого класса.
    private HazardSystem() {}

    // ВНУТРЕННИЕ ХРАНИЛИЩА ПРАВИЛ 
    // Они приватные, чтобы гарантировать целостность данных. Все взаимодействие идет через публичные методы.

    private static final Map<Item, HazardData> ITEM_RULES = new ConcurrentHashMap<>();
    // Кэш для уже вычисленных результатов. Ключ - Item, Значение - финальный список опасностей.
    private static final Map<Item, List<HazardEntry>> HAZARD_CACHE = new ConcurrentHashMap<>();

    // ПУБЛИЧНЫЕ МЕТОДЫ РЕГИСТРАЦИИ 

    /**
     * Регистрирует правило опасности для конкретного предмета.
     * Это правило имеет более высокий приоритет, чем правила для тегов.
     * @param item Предмет (например, ModItems.URANIUM_INGOT.get())
     * @param data Данные об опасности.
     */

    public static void register(Item item, HazardData data) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (!MainRegistry.MOD_ID.equals(id.getNamespace())) {
            throw new IllegalArgumentException("HBM hazards may only be assigned to hbm_m items, got " + id);
        }
        ITEM_RULES.put(item, data);
        HAZARD_CACHE.remove(item);
    }

    /**
     * Удобный метод-обертка для регистрации опасности для блока.
     * @param block Блок (например, ModBlocks.URANIUM_BLOCK.get())
     * @param data  Данные об опасности.
     */

    public static void register(Block block, HazardData data) {
        register(block.asItem(), data);
    }

    // ПУБЛИЧНЫЕ МЕТОДЫ ПОЛУЧЕНИЯ ДАННЫХ 

    /**
     * Главный метод. Возвращает итоговый список опасностей для указанного ItemStack,
     * применяя все правила приоритетов и переопределений.
     *
     * @param stack ItemStack для проверки.
     * @return Финальный список HazardEntry.
     */
    public static List<HazardEntry> getHazardsFromStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Collections.emptyList();
        }

        Item item = stack.getItem();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (!MainRegistry.MOD_ID.equals(id.getNamespace())) {
            return Collections.emptyList();
        }

        // 1. Сначала проверяем кэш
        if (HAZARD_CACHE.containsKey(item)) {
            return HAZARD_CACHE.get(item);
        }

        HazardData data = ITEM_RULES.get(item);
        if (data == null) {
            HAZARD_CACHE.put(item, Collections.emptyList()); // Кэшируем и пустой результат
            return Collections.emptyList();
        }

        List<HazardEntry> finalEntries = List.copyOf(data.entries);
        HAZARD_CACHE.put(item, finalEntries);
        return finalEntries;
    }

    /**
     * Удобный метод для получения числового значения конкретной опасности для предмета.
     *
     * @param stack ItemStack для проверки.
     * @param type  Тип искомой опасности.
     * @return Уровень опасности или 0.0f, если не найдено.
     */
    
    public static float getHazardLevelFromStack(ItemStack stack, HazardTypeBase hazard) {
        // Получаем список опасностей и дополнительно защищаемся от возможного null
        List<HazardEntry> entries = getHazardsFromStack(stack);
        if (entries == null || entries.isEmpty()) {
            return 0.0f;
        }
    
        // Обычный цикл без stream, чуть быстрее и без лишных объектов
        for (HazardEntry entry : entries) {
            if (entry.type == hazard) {
                return HazardModifier.evalAllModifiers(stack, null, entry.baseLevel, entry.mods);
            }
        }
    
        return 0.0f;
    }

    public static void applyHazards(ItemStack stack, LivingEntity entity) {
        for (HazardEntry hazardEntry : getHazardsFromStack(stack)) {
            hazardEntry.applyHazard(stack, entity);
        }
    }

    public static float getHazardLevelFromState(BlockState state, HazardTypeBase hazard) {
        if (state.isAir() || state.getBlock().asItem() == Items.AIR) {
            return 0.0f;
        }
        float fromItem = getHazardLevelFromStack(new ItemStack(state.getBlock()), hazard);
        if (fromItem > 0.0f) {
            return fromItem;
        }
        if (hazard == HazardRegistry.RADIATION && state.hasProperty(BlockSellafieldSlaked.COLOR_LEVEL)) {
            return sellafiteRadiationForLevel(state.getValue(BlockSellafieldSlaked.COLOR_LEVEL));
        }
        return 0.0f;
    }

    /** GIT HazardRegistry sellafield meta 0–5; уровни 6–10 — горячий центр кратера (fallout color_level). */
    public static float sellafiteRadiationForLevel(int level) {
        level = Mth.clamp(level, 0, 10);
        if (level <= 5) {
            return switch (level) {
                case 0 -> 0.5f;
                case 1 -> 1.0f;
                case 2 -> 2.5f;
                case 3 -> 4.0f;
                case 4 -> 5.0f;
                default -> 10.0f;
            };
        }
        return 10.0f + (level - 5) * 5.0f;
    }

    /**
     * Сопротивление брони (как {@link HazmatRegistry#getResistance(ItemStack)}).
     */
    public static float getArmorProtection(ItemStack armorStack) {
        return (float) HazmatRegistry.getResistance(armorStack);
    }
}
