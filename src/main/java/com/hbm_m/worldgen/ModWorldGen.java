package com.hbm_m.worldgen;

import com.hbm_m.lib.RefStrings;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;

public class ModWorldGen {

    // Biome modifiers are Forge-only registry (forge:biome_modifier), not a vanilla registry.
    // Architectury's DeferredRegister cannot access it via RegistrarManager.
    //? if forge {
    public static final net.minecraftforge.registries.DeferredRegister<net.minecraftforge.common.world.BiomeModifier> BIOME_MODIFIERS =
            net.minecraftforge.registries.DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.Keys.BIOME_MODIFIERS, RefStrings.MODID);
    //?}

    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(RefStrings.MODID, Registries.FEATURE);

    private static final DeferredRegister<PlacementModifierType<?>> PLACEMENTS =
            DeferredRegister.create(RefStrings.MODID, Registries.PLACEMENT_MODIFIER_TYPE);
    public static final RegistrySupplier<PlacementModifierType<AustraliumDepositFilter>> AUSTRALIUM_DEPOSIT =
            PLACEMENTS.register("australium_deposit", () -> () -> AustraliumDepositFilter.CODEC);


    public static final DeferredRegister<StructureProcessorType<?>> PROCESSORS =
            DeferredRegister.create(RefStrings.MODID, Registries.STRUCTURE_PROCESSOR);

    private static final DeferredRegister<StructureType<?>> STRUCTURES =
            DeferredRegister.create(RefStrings.MODID, Registries.STRUCTURE_TYPE);
    private static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(RefStrings.MODID, Registries.STRUCTURE_PIECE);

    static final RegistrySupplier<StructureType<AncientTombStructure>> ANCIENT_TOMB =
            STRUCTURES.register("ancient_tomb", () -> () -> AncientTombStructure.CODEC);
    static final RegistrySupplier<StructurePieceType> ANCIENT_TOMB_PIECE =
            STRUCTURE_PIECES.register("ancient_tomb", () -> (context, tag) -> new AncientTombStructure.TombPiece(tag));
    static final RegistrySupplier<StructureType<MeteorVaultStructure>> METEOR_VAULT =
            STRUCTURES.register("meteor_vault", () -> () -> MeteorVaultStructure.CODEC);
    static final RegistrySupplier<StructurePieceType> METEOR_VAULT_PIECE =
            STRUCTURE_PIECES.register("meteor_vault", () -> (context, tag) -> new MeteorVaultStructure.VaultPiece(tag));
    static final RegistrySupplier<StructureType<ExpeditionSiteStructure>> EXPEDITION_SITE =
            STRUCTURES.register("expedition_site", () -> () -> ExpeditionSiteStructure.CODEC);
    static final RegistrySupplier<StructurePieceType> EXPEDITION_SITE_PIECE =
            STRUCTURE_PIECES.register("expedition_site", () -> (context, tag) -> new ExpeditionSiteStructure.SitePiece(tag));

    public static final ResourceKey<ConfiguredFeature<?, ?>> URANIUM_ORE_CONFIGURED_KEY =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, RefStrings.resourceLocation("ore_uranium"));

    public static final RegistrySupplier<StructureProcessorType<StructureFoundationProcessor>>
            FOUNDATION_PROCESSOR = PROCESSORS.register("foundation_processor",
            () -> () -> StructureFoundationProcessor.CODEC);

    /**
     * Процессор, назначающий лут-таблицы сундукам и ящикам HBM при генерации
     * структур. Подключён в {@code worldgen/processor_list/foundation_processor.json},
     * на который ссылается подавляющее большинство структурных template_pool.
     */
    public static final RegistrySupplier<StructureProcessorType<StructureLootProcessor>>
            LOOT_PROCESSOR = PROCESSORS.register("loot_processor",
            () -> () -> StructureLootProcessor.CODEC);

    public static final RegistrySupplier<Feature<NoneFeatureConfiguration>> OILCLASTER_SURROUNDED =
            FEATURES.register("oilclaster_surrounded", () -> new OilClasterSurroundedFeature(NoneFeatureConfiguration.CODEC));

    public static final RegistrySupplier<Feature<NoneFeatureConfiguration>> BEDROCK_OIL_ORE =
            FEATURES.register("bedrock_oil_ore", () -> new BedrockOilOreFeature(NoneFeatureConfiguration.CODEC));

    public static final RegistrySupplier<Feature<NoneFeatureConfiguration>> BEDROCK_ORE =
            FEATURES.register("ore_bedrock_mineral", () -> new BedrockOreFeature(NoneFeatureConfiguration.CODEC));

    public static final RegistrySupplier<Feature<DepthDepositConfiguration>> DEPTH_DEPOSIT =
            FEATURES.register("depth_deposit", DepthDepositFeature::new);

    public static final ResourceKey<ConfiguredFeature<?, ?>> BEDROCK_ORE_CONFIGURED_KEY =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, RefStrings.resourceLocation("ore_bedrock_mineral"));

    public static final ResourceKey<PlacedFeature> BEDROCK_ORE_PLACED_KEY =
            ResourceKey.create(Registries.PLACED_FEATURE, RefStrings.resourceLocation("ore_bedrock_mineral_placed"));

    public static final ResourceKey<ConfiguredFeature<?, ?>> BEDROCK_OIL_ORE_CONFIGURED_KEY =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, RefStrings.resourceLocation("ore_bedrock_oil"));

    public static final ResourceKey<PlacedFeature> BEDROCK_OIL_ORE_PLACED_KEY =
            ResourceKey.create(Registries.PLACED_FEATURE, RefStrings.resourceLocation("ore_bedrock_oil_placed"));

    public static final ResourceKey<PlacedFeature> URANIUM_ORE_PLACED_KEY =
            ResourceKey.create(Registries.PLACED_FEATURE, RefStrings.resourceLocation("ore_uranium_placed"));

    public static final ResourceKey<PlacedFeature> STRAWBERRY_BUSH_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE,
                    //? if fabric && < 1.21.1 {
                    /*new ResourceLocation(RefStrings.MODID, "strawberry_bush_placed"));
                    *///?} else {
                                        ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "strawberry_bush_placed"));
                    //?}


    /** Регистрация worldgen DeferredRegister на всех лоадерах. */
    public static void register() {
        FEATURES.register();
        PLACEMENTS.register();
        PROCESSORS.register();
        STRUCTURES.register();
        STRUCTURE_PIECES.register();
    }

    //? if forge {
    /** Регистрация worldgen DeferredRegister на Forge mod event bus (как в старом {@code MainRegistry}). */
    public static void register(net.minecraftforge.eventbus.api.IEventBus modEventBus) {
        BIOME_MODIFIERS.register(modEventBus);
        register();
    }
    //?}
}
