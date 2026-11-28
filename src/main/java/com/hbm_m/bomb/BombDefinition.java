package com.hbm_m.bomb;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hbm_m.config.ModClothConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Versioned, server-owned description of a placeable nuclear weapon.
 *
 * <p>The fixed component layout, fuse and secondary effects are datapack data.
 * Custom-nuke component scoring is data too; the evaluator below deliberately
 * has no HBM item-specific branches.</p>
 */
public final class BombDefinition {
    public static final int FORMAT_VERSION = 1;
    public static final int MAX_COMPONENT_SLOTS = 27;

    public enum ComponentOperation {
        ADD,
        MULTIPLY
    }

    public record ComponentValue(String category, ComponentOperation operation, double value) {}

    /** One stack unpacked by the matching legacy-style bomb test kit. */
    public record KitComponent(ResourceLocation itemId, int count) {}

    public record ScoreGate(String prerequisite, double minimum, List<String> zeroCategories) {}

    /** First matching rule wins, so JSON order is also effect precedence. */
    public record EffectRule(String category,
                             double minimum,
                             BombEffectProfile profile,
                             boolean fallout,
                             boolean radiation,
                             boolean emp,
                             boolean entityDamage,
                             int mushroomType) {}

    public record Evaluation(boolean ready,
                             Map<String, Double> scores,
                             int radius,
                             BombEffectProfile profile,
                             boolean fallout,
                             boolean radiation,
                             boolean emp,
                             boolean entityDamage,
                             int mushroomType) {}

    private final ResourceLocation id;
    private final String translationKey;
    private final int slotCount;
    private final int maxStackSize;
    private final List<List<ResourceLocation>> fixedComponents;
    private final Map<ResourceLocation, ComponentValue> scoredComponents;
    private final List<KitComponent> explicitKitComponents;
    private final List<ScoreGate> scoreGates;
    private final List<EffectRule> effectRules;
    private final Map<String, Double> yieldWeights;
    private final String readyCategory;
    private final double readyMinimum;
    private final String radiusConfig;
    private final int fuseTicks;
    private final boolean fallout;
    private final boolean radiation;
    private final boolean emp;
    private final boolean entityDamage;
    private final int mushroomType;
    private final BombEffectProfile effectProfile;
    private final ResourceLocation guiLayout;
    private final boolean breaksBedrock;
    private final double bedrockRadiusFactor;

    private BombDefinition(ResourceLocation id,
                           String translationKey,
                           int slotCount,
                           int maxStackSize,
                           List<List<ResourceLocation>> fixedComponents,
                           Map<ResourceLocation, ComponentValue> scoredComponents,
                           List<KitComponent> explicitKitComponents,
                           List<ScoreGate> scoreGates,
                           List<EffectRule> effectRules,
                           Map<String, Double> yieldWeights,
                           String readyCategory,
                           double readyMinimum,
                           String radiusConfig,
                           int fuseTicks,
                           boolean fallout,
                           boolean radiation,
                           boolean emp,
                           boolean entityDamage,
                           int mushroomType,
                           BombEffectProfile effectProfile,
                           ResourceLocation guiLayout,
                           boolean breaksBedrock,
                           double bedrockRadiusFactor) {
        this.id = id;
        this.translationKey = translationKey;
        this.slotCount = slotCount;
        this.maxStackSize = maxStackSize;
        this.fixedComponents = List.copyOf(fixedComponents);
        this.scoredComponents = Map.copyOf(scoredComponents);
        this.explicitKitComponents = List.copyOf(explicitKitComponents);
        this.scoreGates = List.copyOf(scoreGates);
        this.effectRules = List.copyOf(effectRules);
        this.yieldWeights = Map.copyOf(yieldWeights);
        this.readyCategory = readyCategory;
        this.readyMinimum = readyMinimum;
        this.radiusConfig = radiusConfig;
        this.fuseTicks = fuseTicks;
        this.fallout = fallout;
        this.radiation = radiation;
        this.emp = emp;
        this.entityDamage = entityDamage;
        this.mushroomType = mushroomType;
        this.effectProfile = effectProfile;
        this.guiLayout = guiLayout;
        this.breaksBedrock = breaksBedrock;
        this.bedrockRadiusFactor = bedrockRadiusFactor;
    }

    public static BombDefinition fromJson(ResourceLocation id, JsonObject json) {
        int version = GsonHelper.getAsInt(json, "format_version", -1);
        if (version != FORMAT_VERSION) {
            throw new IllegalArgumentException(id + " uses unsupported bomb format " + version);
        }

        String translationKey = GsonHelper.getAsString(json, "translation_key", "block." + id.getNamespace() + ".nuke_" + id.getPath());
        String radiusConfig = GsonHelper.getAsString(json, "radius_config");
        int fuseTicks = requireRange(id, "fuse_ticks", GsonHelper.getAsInt(json, "fuse_ticks", 100), 0, 72_000);
        int maxStackSize = requireRange(id, "max_stack_size", GsonHelper.getAsInt(json, "max_stack_size", 1), 1, 64);
        boolean fallout = GsonHelper.getAsBoolean(json, "fallout", true);
        boolean radiation = GsonHelper.getAsBoolean(json, "radiation", true);
        boolean emp = GsonHelper.getAsBoolean(json, "emp", false);
        boolean entityDamage = GsonHelper.getAsBoolean(json, "entity_damage", true);
        int mushroomType = requireRange(id, "mushroom_type", GsonHelper.getAsInt(json, "mushroom_type", 0), 0, 8);
        BombEffectProfile effectProfile = BombEffectProfile.parse(
                GsonHelper.getAsString(json, "effect_profile", "standard"));
        ResourceLocation guiLayout = ResourceLocation.tryParse(
                GsonHelper.getAsString(json, "gui_layout", BombGuiLayout.genericId().toString()));
        if (guiLayout == null) throw new IllegalArgumentException(id + " has an invalid gui_layout");
        boolean breaksBedrock = GsonHelper.getAsBoolean(json, "breaks_bedrock", false);
        double bedrockRadiusFactor = GsonHelper.getAsDouble(json, "bedrock_radius_factor", 0.1D);
        if (!Double.isFinite(bedrockRadiusFactor) || bedrockRadiusFactor < 0D || bedrockRadiusFactor > 1D) {
            throw new IllegalArgumentException(id + " has bedrock_radius_factor outside 0..1");
        }

        List<List<ResourceLocation>> fixed = new ArrayList<>();
        if (json.has("components")) {
            JsonArray components = GsonHelper.getAsJsonArray(json, "components");
            for (JsonElement element : components) {
                List<ResourceLocation> alternatives = new ArrayList<>();
                if (element.isJsonArray()) {
                    for (JsonElement alternative : element.getAsJsonArray()) {
                        alternatives.add(parseItemId(id, alternative.getAsString()));
                    }
                } else {
                    alternatives.add(parseItemId(id, element.getAsString()));
                }
                if (alternatives.isEmpty()) throw new IllegalArgumentException(id + " has an empty component alternative list");
                fixed.add(List.copyOf(alternatives));
            }
        }

        Map<ResourceLocation, ComponentValue> scored = new LinkedHashMap<>();
        if (json.has("scored_components")) {
            JsonObject entries = GsonHelper.getAsJsonObject(json, "scored_components");
            for (Map.Entry<String, JsonElement> entry : entries.entrySet()) {
                ResourceLocation itemId = parseItemId(id, entry.getKey());
                JsonObject value = entry.getValue().getAsJsonObject();
                String category = normalizedName(GsonHelper.getAsString(value, "category"));
                ComponentOperation operation = ComponentOperation.valueOf(
                        GsonHelper.getAsString(value, "operation", "add").toUpperCase(Locale.ROOT));
                double amount = GsonHelper.getAsDouble(value, "value");
                if (!Double.isFinite(amount) || amount <= 0D) {
                    throw new IllegalArgumentException(id + " has invalid score for " + itemId);
                }
                scored.put(itemId, new ComponentValue(category, operation, amount));
            }
        }

        // Scored bombs do not have a single component per slot. Their starter
        // kit loadout therefore lives in the same validated datapack record.
        List<KitComponent> kitComponents = new ArrayList<>();
        if (json.has("kit_components")) {
            for (JsonElement element : GsonHelper.getAsJsonArray(json, "kit_components")) {
                JsonObject component = element.getAsJsonObject();
                ResourceLocation itemId = parseItemId(id, GsonHelper.getAsString(component, "item"));
                int count = requireRange(id, "kit_components.count",
                        GsonHelper.getAsInt(component, "count", 1), 1, 64);
                kitComponents.add(new KitComponent(itemId, count));
            }
        }

        int defaultSlots = fixed.isEmpty() ? MAX_COMPONENT_SLOTS : fixed.size();
        int slotCount = requireRange(id, "slot_count", GsonHelper.getAsInt(json, "slot_count", defaultSlots), 1, MAX_COMPONENT_SLOTS);
        if (!fixed.isEmpty() && fixed.size() != slotCount) {
            throw new IllegalArgumentException(id + " declares " + slotCount + " slots but has " + fixed.size() + " fixed components");
        }
        if (fixed.isEmpty() == scored.isEmpty()) {
            throw new IllegalArgumentException(id + " must declare exactly one of components or scored_components");
        }
        for (KitComponent component : kitComponents) {
            boolean accepted = scored.containsKey(component.itemId())
                    || fixed.stream().anyMatch(alternatives -> alternatives.contains(component.itemId()));
            if (!accepted) {
                throw new IllegalArgumentException(id + " kit references a component the bomb cannot accept: "
                        + component.itemId());
            }
        }
        if (!scored.isEmpty() && kitComponents.isEmpty()) {
            throw new IllegalArgumentException(id + " uses scored components and must declare kit_components");
        }

        List<ScoreGate> gates = new ArrayList<>();
        if (json.has("score_gates")) {
            for (JsonElement element : GsonHelper.getAsJsonArray(json, "score_gates")) {
                JsonObject gate = element.getAsJsonObject();
                String prerequisite = normalizedName(GsonHelper.getAsString(gate, "prerequisite"));
                double minimum = GsonHelper.getAsDouble(gate, "minimum");
                List<String> zero = new ArrayList<>();
                for (JsonElement category : GsonHelper.getAsJsonArray(gate, "zero_categories")) {
                    zero.add(normalizedName(category.getAsString()));
                }
                gates.add(new ScoreGate(prerequisite, minimum, List.copyOf(zero)));
            }
        }

        List<EffectRule> effectRules = new ArrayList<>();
        if (json.has("effect_rules")) {
            if (scored.isEmpty()) {
                throw new IllegalArgumentException(id + " declares effect_rules without scored_components");
            }
            for (JsonElement element : GsonHelper.getAsJsonArray(json, "effect_rules")) {
                JsonObject rule = element.getAsJsonObject();
                String category = normalizedName(GsonHelper.getAsString(rule, "category"));
                double minimum = GsonHelper.getAsDouble(rule, "minimum", 0.0001D);
                if (!Double.isFinite(minimum) || minimum < 0D) {
                    throw new IllegalArgumentException(id + " has invalid effect-rule minimum for " + category);
                }
                BombEffectProfile profile = BombEffectProfile.parse(
                        GsonHelper.getAsString(rule, "profile", effectProfile.serializedName()));
                int ruleMushroom = requireRange(id, "effect_rules.mushroom_type",
                        GsonHelper.getAsInt(rule, "mushroom_type", mushroomType), 0, 8);
                effectRules.add(new EffectRule(
                        category,
                        minimum,
                        profile,
                        GsonHelper.getAsBoolean(rule, "fallout", fallout),
                        GsonHelper.getAsBoolean(rule, "radiation", radiation),
                        GsonHelper.getAsBoolean(rule, "emp", emp),
                        GsonHelper.getAsBoolean(rule, "entity_damage", entityDamage),
                        ruleMushroom));
            }
        }

        Map<String, Double> weights = new LinkedHashMap<>();
        if (json.has("yield_weights")) {
            for (Map.Entry<String, JsonElement> entry : GsonHelper.getAsJsonObject(json, "yield_weights").entrySet()) {
                weights.put(normalizedName(entry.getKey()), entry.getValue().getAsDouble());
            }
        }

        String readyCategory = normalizedName(GsonHelper.getAsString(json, "ready_category", "nuke"));
        double readyMinimum = GsonHelper.getAsDouble(json, "ready_minimum", 0.0001D);

        // Config keys are explicitly validated. Datapacks may select an HBM
        // weapon-radius field but cannot reflect into arbitrary objects.
        readConfiguredRadius(radiusConfig, ModClothConfig.get());

        return new BombDefinition(id, translationKey, slotCount, maxStackSize, fixed, scored, kitComponents,
                gates, effectRules, weights, readyCategory, readyMinimum, radiusConfig, fuseTicks,
                fallout, radiation, emp, entityDamage, mushroomType, effectProfile,
                guiLayout, breaksBedrock, bedrockRadiusFactor);
    }

    private static ResourceLocation parseItemId(ResourceLocation definitionId, String raw) {
        ResourceLocation result = ResourceLocation.tryParse(raw);
        if (result == null || !BuiltInRegistries.ITEM.containsKey(result)) {
            throw new IllegalArgumentException(definitionId + " references missing item " + raw);
        }
        // Forge resolves retired item names to the canonical Item. Store its
        // current key too, since component validation compares registry keys.
        return BuiltInRegistries.ITEM.getKey(BuiltInRegistries.ITEM.get(result));
    }

    private static int requireRange(ResourceLocation id, String field, int value, int min, int max) {
        if (value < min || value > max) {
            throw new IllegalArgumentException(id + " field " + field + " is outside " + min + ".." + max);
        }
        return value;
    }

    private static String normalizedName(String value) {
        String normalized = value.toLowerCase(Locale.ROOT).trim();
        if (!normalized.matches("[a-z0-9_]+")) {
            throw new IllegalArgumentException("Invalid bomb score category " + value);
        }
        return normalized;
    }

    public boolean mayPlace(int slot, ItemStack stack) {
        if (slot < 0 || slot >= slotCount || stack.isEmpty()) return false;
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!fixedComponents.isEmpty()) {
            return fixedComponents.get(slot).contains(itemId);
        }
        return scoredComponents.containsKey(itemId);
    }

    public Evaluation evaluate(Container container) {
        if (!fixedComponents.isEmpty()) {
            boolean ready = true;
            for (int slot = 0; slot < fixedComponents.size(); slot++) {
                ItemStack stack = container.getItem(slot);
                if (stack.isEmpty() || !fixedComponents.get(slot).contains(BuiltInRegistries.ITEM.getKey(stack.getItem()))) {
                    ready = false;
                    break;
                }
            }
            return new Evaluation(ready, Map.of(), configuredRadius(), effectProfile,
                    fallout, radiation, emp, entityDamage, mushroomType);
        }

        Map<String, Double> add = new HashMap<>();
        Map<String, Double> multiply = new HashMap<>();
        for (int slot = 0; slot < Math.min(slotCount, container.getContainerSize()); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.isEmpty()) continue;
            ComponentValue value = scoredComponents.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
            if (value == null) continue;
            if (value.operation == ComponentOperation.ADD) {
                add.merge(value.category, value.value * stack.getCount(), Double::sum);
            } else {
                multiply.merge(value.category, value.value * stack.getCount(), (left, right) -> left * right);
            }
        }

        Map<String, Double> scores = new HashMap<>(add);
        for (Map.Entry<String, Double> entry : multiply.entrySet()) {
            scores.compute(entry.getKey(), (category, base) -> (base == null ? 0D : base) * entry.getValue());
        }
        for (ScoreGate gate : scoreGates) {
            if (scores.getOrDefault(gate.prerequisite, 0D) < gate.minimum) {
                for (String category : gate.zeroCategories) scores.put(category, 0D);
            }
        }

        boolean ready = scores.getOrDefault(readyCategory, 0D) >= readyMinimum;
        double calculatedYield = 0D;
        for (Map.Entry<String, Double> weight : yieldWeights.entrySet()) {
            calculatedYield += scores.getOrDefault(weight.getKey(), 0D) * weight.getValue();
        }
        int configuredMaximum = configuredRadius();
        int radius = calculatedYield <= 0D ? configuredMaximum
                : Math.max(1, Math.min(configuredMaximum, (int) Math.ceil(calculatedYield)));
        BombEffectProfile selectedProfile = effectProfile;
        boolean selectedFallout = fallout;
        boolean selectedRadiation = radiation;
        boolean selectedEmp = emp;
        boolean selectedEntityDamage = entityDamage;
        int selectedMushroomType = mushroomType;
        for (EffectRule rule : effectRules) {
            if (scores.getOrDefault(rule.category, 0D) >= rule.minimum) {
                selectedProfile = rule.profile;
                selectedFallout = rule.fallout;
                selectedRadiation = rule.radiation;
                selectedEmp = rule.emp;
                selectedEntityDamage = rule.entityDamage;
                selectedMushroomType = rule.mushroomType;
                break;
            }
        }
        return new Evaluation(ready, Collections.unmodifiableMap(scores), radius, selectedProfile,
                selectedFallout, selectedRadiation, selectedEmp, selectedEntityDamage, selectedMushroomType);
    }

    private int configuredRadius() {
        return readConfiguredRadius(radiusConfig, ModClothConfig.get());
    }

    private static int readConfiguredRadius(String fieldName, ModClothConfig config) {
        if (!fieldName.matches("(gadget|boy|man|mike|tsar|prototype|fleija|solinium|n2)Radius")) {
            throw new IllegalArgumentException("Unsupported bomb radius config field " + fieldName);
        }
        try {
            Field field = ModClothConfig.class.getField(fieldName);
            return Math.max(1, field.getInt(config));
        } catch (ReflectiveOperationException exception) {
            throw new IllegalArgumentException("Missing bomb radius config field " + fieldName, exception);
        }
    }

    public ResourceLocation id() { return id; }
    public String translationKey() { return translationKey; }
    public int slotCount() { return slotCount; }
    public int maxStackSize() { return maxStackSize; }
    public int fuseTicks() { return fuseTicks; }
    public boolean fallout() { return fallout; }
    public boolean radiation() { return radiation; }
    public boolean emp() { return emp; }
    public boolean entityDamage() { return entityDamage; }
    public int mushroomType() { return mushroomType; }
    public BombEffectProfile effectProfile() { return effectProfile; }
    public List<EffectRule> effectRules() { return effectRules; }
    public List<List<ResourceLocation>> fixedComponents() { return fixedComponents; }
    public Map<ResourceLocation, ComponentValue> scoredComponents() { return scoredComponents; }
    public List<KitComponent> kitComponents() {
        if (!explicitKitComponents.isEmpty()) return explicitKitComponents;
        Map<ResourceLocation, Integer> grouped = new LinkedHashMap<>();
        for (List<ResourceLocation> alternatives : fixedComponents) {
            grouped.merge(alternatives.get(0), 1, Integer::sum);
        }
        return grouped.entrySet().stream()
                .map(entry -> new KitComponent(entry.getKey(), entry.getValue()))
                .toList();
    }
    public ResourceLocation guiLayout() { return guiLayout; }
    public boolean breaksBedrock() { return breaksBedrock; }
    public double bedrockRadiusFactor() { return bedrockRadiusFactor; }
}
