package com.hbm_m.powerarmor.resist;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

import com.hbm_m.damagesource.ModDamageTypes;
import com.hbm_m.entity.mob.EntityCreeperNuclear;
import com.hbm_m.interfaces.IResistanceProvider;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.FireProximityArmorItem;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Damage Resistance Handler for HBM Modernized
 * Ported from original HBM 1.7.10 with full DT+DR system support
 * 
 * ОСОБЕННОСТИ:
 * - Силовая броня регистрируется ТОЛЬКО через registerSet()
 * - Защита применяется ТОЛЬКО при полном сете
 * - Система отскакивания стрел (deflectArrows)
 * 
 * @author hbm (ported to 1.20.1)
 */
public class DamageResistanceHandler {
    
    /** Currently cached DT reduction */
    // public static float currentPDT = 0F;
    // /** Currently cached armor piercing % */
    // public static float currentPDR = 0F;

    public static final String CATEGORY_EXPLOSION = "EXPL";
    public static final String CATEGORY_FIRE = "FIRE";
    public static final String CATEGORY_PHYSICAL = "PHYS";
    public static final String CATEGORY_ENERGY = "EN";

    // Damage classes for energy weapons
    public static enum DamageClass {
        PHYSICAL,
        FIRE,
        EXPLOSIVE,
        ELECTRIC,
        LASER,
        MICROWAVE,
        SUBATOMIC,
        OTHER
    }

    public static HashMap<Item, ResistanceStats> itemStats = new HashMap<>();
    public static HashMap<ArmorSet, ResistanceStats> setStats = new HashMap<>();
    public static HashMap<Class<? extends Entity>, ResistanceStats> entityStats = new HashMap<>();
    private static final HashMap<ArmorSet, ResistanceStats> passiveSetStats = new HashMap<>();
    private static final HashSet<Item> passiveChestplates = new HashSet<>();

    /** Tooltip snapshot; passive and powered sets share the same display contract. */
    public static Map<ArmorSet, ResistanceStats> describeSets() {
        var sets = new HashMap<>(setStats);
        sets.putAll(passiveSetStats);
        return Map.copyOf(sets);
    }

    /** Passive PPE never requires an enabled powered suit and may protect mob wearers. */
    public static boolean hasPassiveResistance(LivingEntity entity, DamageSource damage) {
        if (bypassesPassiveResistance(damage)) return false;
        if (passiveChestplates.contains(entity.getItemBySlot(EquipmentSlot.CHEST).getItem())) {
            var stats = passiveSetResistance(getWornArmorSet(entity), damage);
            if (stats != null && stats.getResistance(damage) != null) return true;
        }
        for (int i = 0; i < 4; i++) {
            if (wornItemResistance(entity, getEquipmentSlot(i), damage) != null) return true;
        }
        return false;
    }

    private static boolean bypassesPassiveResistance(DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypes.GENERIC_KILL)
                || source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(ModDamageTypes.DIGAMMA)
                || source.is(ModDamageTypes.ASBESTOS);
    }

    private static ResistanceStats passiveSetResistance(ArmorSet worn, DamageSource source) {
        if (worn.chestplate instanceof com.hbm_m.powerarmor.BismuthArmor
                && source.is(ModDamageTypes.RADIATION)) return null;
        return passiveSetStats.get(worn);
    }

    private static Resistance wornItemResistance(LivingEntity entity, EquipmentSlot slot, DamageSource damage) {
        Item item = entity.getItemBySlot(slot).getItem();
        var stats = itemStats.get(item);
        return stats != null && item instanceof ArmorItem armor && armor.getEquipmentSlot() == slot
                ? stats.getResistance(damage) : null;
    }

    /**
     * Check if entity should deflect projectiles (arrows, tridents, etc.)
     * Called BEFORE damage is applied
     */
    public static boolean shouldDeflectProjectile(LivingEntity entity, DamageSource damage) {
        if (entity instanceof net.minecraft.world.entity.player.Player player
                && !com.hbm_m.powerarmor.ModArmorFSB.hasFSBArmor(player)) return false;
        // Проверяем только снаряды
        if (!damage.is(DamageTypes.ARROW) && 
            !damage.is(DamageTypes.TRIDENT) &&
            !damage.is(DamageTypes.THROWN)) {
            return false;
        }
        
        // Проверяем полный сет
        ArmorSet wornSet = getWornArmorSet(entity);
        ResistanceStats setResistance = setStats.get(wornSet);
        if (setResistance != null && setResistance.deflectsArrows) {
            return true;
        }
        
        // Проверяем отдельные предметы (если есть флаг на одном - работает на всего игрока)
        for (int i = 0; i < 4; i++) {
            ItemStack armor = entity.getItemBySlot(getEquipmentSlot(i));
            if (armor.isEmpty()) continue;
            
            ResistanceStats stats = itemStats.get(armor.getItem());
            if (stats != null && stats.deflectsArrows) {
                return true;
            }
        }
        
        return false;
    }

    /**
     * Calculate damage with full DT+DR system
     * @param pierceDT Armor piercing value that reduces DT (e.g., 3.0 = ignores 3 points of DT)
     * @param pierceDR Armor piercing percentage that reduces DR effectiveness (0.0-1.0)
     */
    public static float calculateDamage(LivingEntity entity, DamageSource damage, 
                                    float amount, float pierceDT, float pierceDR) {
        if (damage.is(DamageTypes.GENERIC_KILL)) return amount;
        
        // Получаем базовые значения защиты
        float[] vals = getDTDR(entity, damage, amount, pierceDT, pierceDR);
        float dt = vals[0];
        float dr = vals[1];
        
        // Применяем бронепробиваемость
        dt = Math.max(0F, dt - pierceDT);
        if (dt >= amount) return 0F;
        
        amount -= dt;
        
        // pierceDR: 0.0 = нет пробития, 1.0 = полное игнорирование DR
        dr *= Math.max(0F, 1F - pierceDR);
        
        return amount * (1F - Math.max(0F, Math.min(1F, dr)));
    }

    /**
     * Get DT (Damage Threshold) and DR (Damage Resistance) for entity
     */
    public static float[] getDTDR(LivingEntity entity, DamageSource damage, float amount, float pierceDT, float pierceDR) {
        float dt = 0;
        float dr = 0;
        
        // Check for entity-specific resistance
        if (entity instanceof IResistanceProvider resistanceProvider) {
            float[] res = resistanceProvider.getCurrentDTDR(damage, amount, pierceDT, pierceDR);
            dt += res[0];
            dr += res[1];
        }
        
        // SET HANDLING - Check for full armor sets
        ArmorSet wornSet = getWornArmorSet(entity);
        boolean passiveAllowed = !bypassesPassiveResistance(damage);
        ResistanceStats setResistance = passiveAllowed ? passiveSetResistance(wornSet, damage) : null;
        if (setResistance == null && (!(entity instanceof net.minecraft.world.entity.player.Player player)
                || com.hbm_m.powerarmor.ModArmorFSB.hasFSBArmor(player))) {
            setResistance = setStats.get(wornSet);
        }
        if (setResistance != null) {
            Resistance res = setResistance.getResistance(damage);
            if (res != null) {
                dt += res.threshold;
                dr += res.resistance;
            }
        }
        
        // INDIVIDUAL ARMOR HANDLING - для отдельной одежды (куртки и т.п.)
        for (int i = 0; passiveAllowed && i < 4; i++) {
            Resistance res = wornItemResistance(entity, getEquipmentSlot(i), damage);
            if (res == null) continue;
            
            dt += res.threshold;
            dr += res.resistance;
        }
        
        // ENTITY CLASS HANDLING
        ResistanceStats innateResistance = entityStats.get(entity.getClass());
        if (innateResistance != null) {
            Resistance res = innateResistance.getResistance(damage);
            if (res != null) {
                dt += res.threshold;
                dr += res.resistance;
            }
        }
        
        return new float[]{dt, dr};
    }

    /**
     * Convert damage source to category string
     */
    public static String typeToCategory(DamageSource source) {
        if (isHbmEnergyDamage(source)) return CATEGORY_ENERGY;
        // Vanilla damage types
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            return CATEGORY_EXPLOSION;
        }
        
        if (source.is(DamageTypeTags.IS_FIRE)) {
            return CATEGORY_FIRE;
        }
        
        if (source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypes.CACTUS)) {
            return CATEGORY_PHYSICAL;
        }
        
        // Custom HBM damage types
        String damageType = source.getMsgId();
        if (damageType.equals(DamageClass.LASER.name()) ||
                damageType.equals(DamageClass.MICROWAVE.name()) ||
                damageType.equals(DamageClass.SUBATOMIC.name()) ||
                damageType.equals(DamageClass.ELECTRIC.name())) {
            return CATEGORY_ENERGY;
        }
        
        // Default to physical for entity attacks
        if (source.getEntity() != null && source.getDirectEntity() != null) {
            return CATEGORY_PHYSICAL;
        }
        
        return damageType;
    }

    public static boolean isHbmEnergyDamage(DamageSource source) {
        return source.is(ModDamageTypes.LASER) || source.is(ModDamageTypes.MICROWAVE)
                || source.is(ModDamageTypes.ELECTRICITY) || source.is(ModDamageTypes.ELECTRIFIED)
                || source.is(ModDamageTypes.SUB_ATOMIC);
    }

    /**
     * Setup pierce values for current damage calculation
     */
    // public static void setup(float dt, float dr) {
    //     currentPDT = dt;
    //     currentPDR = dr;
    // }

    /**
     * Reset pierce values
     */
    // public static void reset() {
    //     currentPDT = 0;
    //     currentPDR = 0;
    // }

    /**
     * Register armor set with resistance stats
     */
    public static void registerSet(Item helmet, Item chestplate, Item leggings, Item boots, ResistanceStats stats) {
        ArmorSet set = new ArmorSet(helmet, chestplate, leggings, boots);
        setStats.put(set, stats);
    }

    private static void registerPassiveSet(Item helmet, Item chestplate, Item leggings, Item boots, ResistanceStats stats) {
        passiveSetStats.put(new ArmorSet(helmet, chestplate, leggings, boots), stats);
        passiveChestplates.add(chestplate);
    }

    /**
     * Register individual armor piece (для курток и одиночной одежды)
     */
    public static void registerItem(Item item, ResistanceStats stats) {
        itemStats.put(item, stats);
    }

    /**
     * Register entity resistance
     */
    public static void registerEntity(Class<? extends Entity> entityClass, ResistanceStats stats) {
        entityStats.put(entityClass, stats);
    }

    // Helper method to get equipment slot from index
    private static net.minecraft.world.entity.EquipmentSlot getEquipmentSlot(int index) {
        return switch (index) {
            case 0 -> net.minecraft.world.entity.EquipmentSlot.FEET;
            case 1 -> net.minecraft.world.entity.EquipmentSlot.LEGS;
            case 2 -> net.minecraft.world.entity.EquipmentSlot.CHEST;
            case 3 -> net.minecraft.world.entity.EquipmentSlot.HEAD;
            default -> net.minecraft.world.entity.EquipmentSlot.CHEST;
        };
    }

    // Helper method to get worn armor set
    private static ArmorSet getWornArmorSet(LivingEntity entity) {
        return new ArmorSet(
                entity.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).getItem(),
                entity.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem(),
                entity.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS).getItem(),
                entity.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).getItem()
        );
    }

    /**
     * Armor set representation
     */
    public static class ArmorSet {
        public final Item helmet;
        public final Item chestplate;
        public final Item leggings;
        public final Item boots;

        public ArmorSet(Item helmet, Item chestplate, Item leggings, Item boots) {
            this.helmet = helmet;
            this.chestplate = chestplate;
            this.leggings = leggings;
            this.boots = boots;
        }

        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof ArmorSet other)) return false;
            return ItemStack.isSameItem(new ItemStack(this.helmet), new ItemStack(other.helmet)) &&
                   ItemStack.isSameItem(new ItemStack(this.chestplate), new ItemStack(other.chestplate)) &&
                   ItemStack.isSameItem(new ItemStack(this.leggings), new ItemStack(other.leggings)) &&
                   ItemStack.isSameItem(new ItemStack(this.boots), new ItemStack(other.boots));
        }

        @Override
        public int hashCode() {
            int result = helmet != null ? helmet.hashCode() : 0;
            result = 31 * result + (chestplate != null ? chestplate.hashCode() : 0);
            result = 31 * result + (leggings != null ? leggings.hashCode() : 0);
            result = 31 * result + (boots != null ? boots.hashCode() : 0);
            return result;
        }
    }

    /**
     * Resistance statistics for armor/entity
     */
    public static class ResistanceStats {
        public HashMap<String, Resistance> exactResistances = new HashMap<>();
        public HashMap<String, Resistance> categoryResistances = new HashMap<>();
        public Resistance otherResistance;
        
        /** 
         * NEW: Flag for deflecting arrows/projectiles
         * If true, arrows bounce off without dealing damage
         * Works for both full sets and individual items
         */
        public boolean deflectsArrows = false;

        public Resistance getResistance(DamageSource source) {
            // Check exact damage type match first
            Resistance exact = exactResistances.get(source.getMsgId());
            if (exact != null) return exact;
            
            // Then check category
            Resistance category = categoryResistances.get(typeToCategory(source));
            if (category != null) return category;
            
            // Finally check other (if not unblockable)
            return source.is(DamageTypes.GENERIC_KILL) ? null : otherResistance;
        }

        public ResistanceStats addExact(String type, float threshold, float resistance) {
            exactResistances.put(type, new Resistance(threshold, resistance));
            return this;
        }

        public ResistanceStats addCategory(String type, float threshold, float resistance) {
            categoryResistances.put(type, new Resistance(threshold, resistance));
            return this;
        }

        public ResistanceStats setOther(float threshold, float resistance) {
            otherResistance = new Resistance(threshold, resistance);
            return this;
        }
        
        /**
         * Set whether this armor deflects arrows/projectiles
         * @param deflects true to enable arrow deflection
         */
        public ResistanceStats setDeflectArrows(boolean deflects) {
            this.deflectsArrows = deflects;
            return this;
        }
    }

    /**
     * Individual resistance entry
     */
    public static class Resistance {
        public float threshold;  // DT - Damage Threshold
        public float resistance; // DR - Damage Resistance (0-1)

        public Resistance(float threshold, float resistance) {
            this.threshold = threshold;
            this.resistance = Math.max(0F, Math.min(1F, resistance));
        }
    }

    /**
     * Initialize armor stats after items are registered
     * Call this from FMLCommonSetupEvent or similar
     */
    private static ResistanceStats remnantStats(float energyThreshold, float energyReduction, float otherReduction) {
        return new ResistanceStats().addCategory(CATEGORY_PHYSICAL, 25F, .65F)
                .addCategory(CATEGORY_FIRE, 10F, .90F)
                .addCategory(CATEGORY_EXPLOSION, 15F, .25F)
                .addCategory(CATEGORY_ENERGY, energyThreshold, energyReduction)
                .addExact("fall", 0F, 1F).setOther(15F, otherReduction);
    }

    public static void initArmorStats() {
        registerEntity(EntityCreeperNuclear.class,
                new ResistanceStats().addCategory(CATEGORY_EXPLOSION, 5F, 0.35F));

        registerItem(ModItems.JACKT.get(), new ResistanceStats().addCategory(CATEGORY_PHYSICAL, 1F, .2F));
        registerItem(ModItems.JACKT2.get(), new ResistanceStats().addCategory(CATEGORY_PHYSICAL, 2F, .25F));
        registerPassiveSet(ModItems.TAURUN_HELMET.get(), ModItems.TAURUN_PLATE.get(), ModItems.TAURUN_LEGS.get(), ModItems.TAURUN_BOOTS.get(),
                new ResistanceStats().addCategory(CATEGORY_PHYSICAL, 2F, .15F).addCategory(CATEGORY_FIRE, 0F, .25F)
                        .addCategory(CATEGORY_EXPLOSION, 0F, .25F).addExact("fall", 4F, .5F).setOther(2F, .1F));
        registerPassiveSet(ModItems.TRENCHMASTER_HELMET.get(), ModItems.TRENCHMASTER_PLATE.get(), ModItems.TRENCHMASTER_LEGS.get(), ModItems.TRENCHMASTER_BOOTS.get(),
                new ResistanceStats().addCategory(CATEGORY_PHYSICAL, 5F, .5F).addCategory(CATEGORY_FIRE, 5F, .5F)
                        .addCategory(CATEGORY_EXPLOSION, 5F, .25F).addExact("fall", 10F, .5F).addExact("laser", 15F, .9F).setOther(5F, .25F));
        registerPassiveSet(ModItems.SECURITY_HELMET.get(), ModItems.SECURITY_CHESTPLATE.get(),
                ModItems.SECURITY_LEGGINGS.get(), ModItems.SECURITY_BOOTS.get(), new ResistanceStats()
                        .addCategory(CATEGORY_PHYSICAL, 5F, .5F).addCategory(CATEGORY_EXPLOSION, 2F, .25F));
        registerPassiveSet(ModItems.STEEL_HELMET.get(), ModItems.STEEL_CHESTPLATE.get(),
                ModItems.STEEL_LEGGINGS.get(), ModItems.STEEL_BOOTS.get(),
                new ResistanceStats().addCategory(CATEGORY_PHYSICAL, 2F, .1F));
        registerPassiveSet(ModItems.TITANIUM_HELMET.get(), ModItems.TITANIUM_CHESTPLATE.get(),
                ModItems.TITANIUM_LEGGINGS.get(), ModItems.TITANIUM_BOOTS.get(),
                new ResistanceStats().addCategory(CATEGORY_PHYSICAL, 3F, .1F));
        registerPassiveSet(ModItems.ALLOY_HELMET.get(), ModItems.ALLOY_CHESTPLATE.get(),
                ModItems.ALLOY_LEGGINGS.get(), ModItems.ALLOY_BOOTS.get(),
                new ResistanceStats().addCategory(CATEGORY_PHYSICAL, 2F, .1F));

        registerPassiveSet(ModItems.ASBESTOS_HELMET.get(), ModItems.ASBESTOS_CHESTPLATE.get(),
                ModItems.ASBESTOS_LEGGINGS.get(), ModItems.ASBESTOS_BOOTS.get(),
                new ResistanceStats().addCategory(CATEGORY_FIRE, FireProximityArmorItem.FIRE_THRESHOLD,
                        FireProximityArmorItem.FIRE_RESISTANCE));
        registerPassiveSet(ModItems.COBALT_HELMET.get(), ModItems.COBALT_CHESTPLATE.get(),
                ModItems.COBALT_LEGGINGS.get(), ModItems.COBALT_BOOTS.get(),
                new ResistanceStats().addCategory(CATEGORY_PHYSICAL, 2F, .1F));
        registerPassiveSet(ModItems.STARMETAL_HELMET.get(), ModItems.STARMETAL_CHESTPLATE.get(),
                ModItems.STARMETAL_LEGGINGS.get(), ModItems.STARMETAL_BOOTS.get(),
                new ResistanceStats().addCategory(CATEGORY_PHYSICAL, 3F, .25F).setOther(1F, .1F));
        registerPassiveSet(ModItems.CMB_HELMET.get(), ModItems.CMB_PLATE.get(), ModItems.CMB_LEGS.get(), ModItems.CMB_BOOTS.get(),
                new ResistanceStats().addCategory(CATEGORY_PHYSICAL, 5F, .5F).setOther(5F, .25F));
        registerPassiveSet(ModItems.SCHRABIDIUM_HELMET.get(), ModItems.SCHRABIDIUM_PLATE.get(),
                ModItems.SCHRABIDIUM_LEGS.get(), ModItems.SCHRABIDIUM_BOOTS.get(),
                new ResistanceStats().addCategory(CATEGORY_PHYSICAL, 10F, .65F).setOther(5F, .5F));

        // ========== T-51 POWER ARMOR ==========
        registerSet(ModItems.T51_HELMET.get(), ModItems.T51_CHESTPLATE.get(),
                ModItems.T51_LEGGINGS.get(), ModItems.T51_BOOTS.get(),
                new ResistanceStats()
                        .addCategory(CATEGORY_PHYSICAL, 2F, 0.15F)
                        .addCategory(CATEGORY_FIRE, 0.5F, 0.35F)
                        .addCategory(CATEGORY_EXPLOSION, 5F, 0.25F)
                        .addExact("fall", 0F, 1F)
                        .setOther(0F, 0.1F));
        
        // ========== AJR POWER ARMOR ==========
        registerSet(ModItems.AJR_HELMET.get(), ModItems.AJR_CHESTPLATE.get(),
                ModItems.AJR_LEGGINGS.get(), ModItems.AJR_BOOTS.get(),
                new ResistanceStats()
                        .addCategory(CATEGORY_PHYSICAL, 4F, 0.15F)
                        .addCategory(CATEGORY_FIRE, 0.5F, 0.35F)
                        .addCategory(CATEGORY_EXPLOSION, 7.5F, 0.25F)
                        .addExact("fall", 0F, 1F)
                        .setOther(0F, 0.15F));

        registerSet(ModItems.RPA_HELMET.get(), ModItems.RPA_PLATE.get(), ModItems.RPA_LEGS.get(),
                ModItems.RPA_BOOTS.get(), remnantStats(25F, .75F, .3F));
        registerSet(ModItems.NCRPA_HELMET.get(), ModItems.NCRPA_PLATE.get(), ModItems.NCRPA_LEGS.get(),
                ModItems.NCRPA_BOOTS.get(), remnantStats(10F, .5F, .25F));

        // ========== BISMUTH ARMOR (not powered) ==========
        // Ported from 1.7.10: CATEGORY_PHYSICAL 2/0.15, CATEGORY_FIRE 5/0.5, CATEGORY_EXPLOSION 5/0.25,
        // fall 0/1, other 2/0.25
        registerPassiveSet(ModItems.BISMUTH_HELMET.get(), ModItems.BISMUTH_CHESTPLATE.get(),
                ModItems.BISMUTH_LEGGINGS.get(), ModItems.BISMUTH_BOOTS.get(),
                new ResistanceStats()
                        .addCategory(CATEGORY_PHYSICAL, 2F, 0.15F)
                        .addCategory(CATEGORY_FIRE, 5F, 0.5F)
                        .addCategory(CATEGORY_EXPLOSION, 5F, 0.25F)
                        .addExact("fall", 0F, 1F)
                        .setOther(2F, 0.25F));

        registerSet(ModItems.AJRO_HELMET.get(), ModItems.AJRO_CHESTPLATE.get(),
                ModItems.AJRO_LEGGINGS.get(), ModItems.AJRO_BOOTS.get(),
                setStats.get(new ArmorSet(ModItems.AJR_HELMET.get(), ModItems.AJR_CHESTPLATE.get(),
                        ModItems.AJR_LEGGINGS.get(), ModItems.AJR_BOOTS.get())));
        // DNT's complete shield and 0.1% blast leakage are resolved by PowerArmorHandlers,
        // not the generic threshold/reduction table.
        
        /*
        ПРИМЕРЫ ИСПОЛЬЗОВАНИЯ deflectArrows:
        
        1. Для полного сета (работает только с полным сетом):
           registerSet(..., new ResistanceStats()
               .addCategory(...)
               .setDeflectArrows(true));
        
        2. Для отдельного предмета (работает даже если надет только он):
           registerItem(ModItems.SOME_HELMET.get(), 
               new ResistanceStats()
                   .setDeflectArrows(true));
        
        3. Можно комбинировать с обычными резистами:
           new ResistanceStats()
               .addCategory(CATEGORY_PHYSICAL, 5F, 0.5F)
               .setDeflectArrows(true)  // И защита, и отскок стрел
        */
    }
}
