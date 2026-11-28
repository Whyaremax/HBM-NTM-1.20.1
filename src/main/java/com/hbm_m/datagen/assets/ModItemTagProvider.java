package com.hbm_m.datagen.assets;
//? if forge {
import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.hbm_m.item.tags_and_tiers.ModTags;
import com.hbm_m.datagen.recipes.custom.ForgeMaterialCompat;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.lib.RefStrings;

import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.data.ExistingFileHelper;

import static com.hbm_m.item.tags_and_tiers.ModTags.Items.*;

public class ModItemTagProvider extends ItemTagsProvider {

    public ModItemTagProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider, CompletableFuture<TagLookup<Block>> blockTagsProvider, ExistingFileHelper existingFileHelper) {
        super(packOutput, lookupProvider, blockTagsProvider, RefStrings.MODID, existingFileHelper);
    }

    @Override
    protected void addTags(@NotNull HolderLookup.Provider provider) {

        com.hbm_m.datagen.recipes.CommonResourceRecipeGenerator.strata().forEach((material, blocks) -> {
            var stratum = this.tag(com.hbm_m.datagen.recipes.CommonResourceRecipeGenerator.strataTag(material));
            blocks.forEach(block -> stratum.add(block.asItem()));
        });

        java.util.Map.ofEntries(
                java.util.Map.entry("uranium", ModItems.URANIUM_RAW.get()),
                java.util.Map.entry("thorium", ModItems.THORIUM_RAW.get()),
                java.util.Map.entry("lead", ModItems.LEAD_RAW.get()),
                java.util.Map.entry("beryllium", ModItems.BERYLLIUM_RAW.get()),
                java.util.Map.entry("aluminum", ModItems.ALUMINUM_RAW.get()),
                java.util.Map.entry("titanium", ModItems.TITANIUM_RAW.get()),
                java.util.Map.entry("cobalt", ModItems.COBALT_RAW.get()),
                java.util.Map.entry("tungsten", ModItems.TUNGSTEN_RAW.get()),
                java.util.Map.entry("radium", ModItems.RADIUM_RAW.get()),
                java.util.Map.entry("rareground", ModItems.RAREEARTH_RAW.get()))
                .forEach((name, item) -> {
                    this.tag(forgeItemTag("raw_materials/" + name)).add(item);
                    this.tag(forgeItemTag("raw_materials")).addTag(forgeItemTag("raw_materials/" + name));
                });

        //  АВТОМАТИЧЕСКАЯ ГЕНЕРАЦИЯ ТЕГОВ ДЛЯ СЛИТКОВ
        //? if fabric && < 1.21.1 {
        /*TagsProvider.TagAppender<Item> ingotsTagBuilder = this.tag(ItemTags.create(new ResourceLocation("forge", "ingots")));
        *///?} else {
                TagsProvider.TagAppender<Item> ingotsTagBuilder = this.tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge", "ingots")));
        //?}


        for (ModIngots ingot : ModIngots.values()) {
            RegistrySupplier<Item> ingotObject = ModItems.getIngot(ingot);
            //  ПРОВЕРКА НА NULL И НА РЕГИСТРАЦИЮ
            if (ingotObject != null && ingotObject.isPresent()) {
                String ingotName = ingot.getName();
                //? if fabric && < 1.21.1 {
                /*this.tag(ItemTags.create(new ResourceLocation("forge", "ingots/" + ingotName)))
                        .add(ingotObject.get());
                *///?} else {
                                this.tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge", "ingots/" + ingotName)))
                        .add(ingotObject.get());
                //?}

                ingotsTagBuilder.add(ingotObject.getKey());
            }
        }

        this.tag(forgeItemTag("nuggets/copper")).add(ModItems.NUGGET_COPPER.get());
        this.tag(forgeItemTag("nuggets/calcium")).add(ModItems.NUGGET_CALCIUM.get());
        this.tag(forgeItemTag("nuggets/strontium")).add(ModItems.NUGGET_STRONTIUM.get());
        this.tag(forgeItemTag("nuggets/bismuth")).add(ModItems.NUGGET_BISMUTH.get());
        this.tag(forgeItemTag("ores/australium")).add(ModBlocks.ORE_AUSTRALIUM.get().asItem());
        this.tag(forgeItemTag("wires/dense/bscco")).add(ModItems.WIRE_DENSE_BSCCO.get());
        this.tag(forgeItemTag("wires/dense/gold")).add(ModItems.WIRE_DENSE_GOLD.get());
        this.tag(forgeItemTag("wires/dense/niobium")).add(ModItems.WIRE_DENSE_NIOBIUM.get());
        this.tag(forgeItemTag("wires/dense/schrabidate")).add(ModItems.WIRE_DENSE_SCHRABIDATE.get());
        this.tag(forgeItemTag("wires/dense/neodymium")).add(ModItems.WIRE_DENSE_NEODYMIUM.get());
        this.tag(forgeItemTag("wires/dense/dineutronium")).add(ModItems.WIRE_DENSE_DINEUTRONIUM.get());
        this.tag(forgeItemTag("wires/dense/starmetal")).add(ModItems.WIRE_DENSE_STAR_METAL.get());
        this.tag(forgeItemTag("wires/dense/magnetized_tungsten")).add(ModItems.WIRE_DENSE_MAGNETIZED_TUNGSTEN.get());
        this.tag(forgeItemTag("wires/dense/red_copper")).add(ModItems.WIRE_DENSE_MINGRADE.get());
        this.tag(forgeItemTag("wires/dense/mingrade")).addTag(forgeItemTag("wires/dense/red_copper"));
        this.tag(forgeItemTag("plates/cast/schrabidate")).add(ModItems.PLATE_CAST_SCHRABIDATE.get());
        // The retired plate_polymer name is a save alias, so name-based plate
        // discovery can no longer see it. Keep that material tag functional.
        this.tag(forgeItemTag("plates/polymer")).add(ModItems.INSULATOR.get());
        this.tag(forgeItemTag("ingots/lithium")).add(ModItems.LITHIUM.get());
        this.tag(forgeItemTag("dusts/fluorite")).add(ModItems.FLUORITE.get())
                .addOptionalTag(forgeItemTag("gems/fluorite").location());
        this.tag(forgeItemTag("dusts/sodium")).add(ModItems.POWDER_SODIUM.get());
        // Original powder_molysite is already published here as MOLYSITE:
        // its unchanged sprite is byte-identical to the source powder sprite.
        // The full-unit bedrock recovery therefore binds to its genuine dust
        // identity; never introduce an empty recipe tag or duplicate item.
        this.tag(forgeItemTag("dusts/molysite")).add(ModItems.MOLYSITE.get());
        this.tag(forgeItemTag("dusts/wood")).add(ModItems.POWDER_SAWDUST.get());
        this.tag(forgeItemTag("dusts")).addTag(forgeItemTag("dusts/molysite"))
                .addTag(forgeItemTag("dusts/wood"));
        // Original CINNABAR binds the same cinnebar item as both crystal/gem.
        this.tag(forgeItemTag("crystals/cinnabar")).add(ModItems.CINNABAR.get());
        this.tag(forgeItemTag("gems/cinnabar")).add(ModItems.CINNABAR.get());
        this.tag(forgeItemTag("gems/sodalite")).add(ModItems.GEM_SODALITE.get());
        this.tag(forgeItemTag("gems")).addTag(forgeItemTag("gems/cinnabar"))
                .addTag(forgeItemTag("gems/sodalite"));
        // CMB is the original Combine Steel, not a second material or Durasteel.
        this.tag(forgeItemTag("ingots/cmb")).addTag(forgeItemTag("ingots/combine_steel"));
        this.tag(forgeItemTag("dusts/cmb")).addTag(forgeItemTag("dusts/combine_steel"));
        this.tag(forgeItemTag("ingots/watz_mud")).add(ModItems.getIngot(ModIngots.MUD).get());
        this.tag(forgeItemTag("concrete")).add(
                net.minecraft.world.level.block.Blocks.WHITE_CONCRETE.asItem(),net.minecraft.world.level.block.Blocks.ORANGE_CONCRETE.asItem(),
                net.minecraft.world.level.block.Blocks.MAGENTA_CONCRETE.asItem(),net.minecraft.world.level.block.Blocks.LIGHT_BLUE_CONCRETE.asItem(),
                net.minecraft.world.level.block.Blocks.YELLOW_CONCRETE.asItem(),net.minecraft.world.level.block.Blocks.LIME_CONCRETE.asItem(),
                net.minecraft.world.level.block.Blocks.PINK_CONCRETE.asItem(),net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.asItem(),
                net.minecraft.world.level.block.Blocks.LIGHT_GRAY_CONCRETE.asItem(),net.minecraft.world.level.block.Blocks.CYAN_CONCRETE.asItem(),
                net.minecraft.world.level.block.Blocks.PURPLE_CONCRETE.asItem(),net.minecraft.world.level.block.Blocks.BLUE_CONCRETE.asItem(),
                net.minecraft.world.level.block.Blocks.BROWN_CONCRETE.asItem(),net.minecraft.world.level.block.Blocks.GREEN_CONCRETE.asItem(),
                net.minecraft.world.level.block.Blocks.RED_CONCRETE.asItem(),net.minecraft.world.level.block.Blocks.BLACK_CONCRETE.asItem(),
                ModBlocks.CONCRETE.get().asItem(),ModBlocks.CONCRETE_CRACKED.get().asItem(),ModBlocks.CONCRETE_HAZARD.get().asItem());
        this.tag(forgeItemTag("dusts/i131")).add(ModItems.I131_POWDER.get());
        this.tag(forgeItemTag("dusts/xe135")).add(ModItems.XE135_POWDER.get());
        this.tag(forgeItemTag("dusts/cs137")).add(ModItems.CS137_POWDER.get());
        this.tag(forgeItemTag("dusts/tiny/i131")).add(ModItems.I131_POWDER_TINY.get());
        this.tag(forgeItemTag("dusts/tiny/xe135")).add(ModItems.XE135_POWDER_TINY.get());
        this.tag(forgeItemTag("dusts/tiny/cs137")).add(ModItems.CS137_POWDER_TINY.get());

        // Publish every registered HBM material block under the matching Forge
        // item tag so recipes can mix HBM and third-party storage blocks.
        ModBlocks.INGOT_BLOCKS.forEach((material, block) ->
                this.tag(forgeItemTag("storage_blocks/" + material.getName()))
                        .add(block.get().asItem()));

        // Legacy ANY_PLASTICEXPLOSIVE: allow either C-4 or Semtex (including
        // compatible external implementations) in bomb-component recipes.
        this.tag(forgeItemTag("ingots/plastic_explosive"))
                .addTag(forgeItemTag("ingots/c4"))
                .addTag(forgeItemTag("ingots/semtex"));
        this.tag(forgeItemTag("ingots/high_explosive"))
                .add(ModItems.BALL_TNT.get(), ModItems.BALL_TATB.get())
                .addTag(forgeItemTag("ingots/plastic_explosive"));
        this.tag(forgeItemTag("ingots/plastic"))
                .addTag(forgeItemTag("ingots/polymer"))
                .addTag(forgeItemTag("ingots/bakelite"));
        this.tag(forgeItemTag("ingots/hard_plastic"))
                .addTag(forgeItemTag("ingots/pvc"))
                .addTag(forgeItemTag("ingots/pc"))
                .addOptionalTag(forgeItemTag("ingots/polymer_composite").location());

        //  АВТОМАТИЧЕСКАЯ ГЕНЕРАЦИЯ ТЕГОВ ДЛЯ ПОРОШКОВ
        //? if fabric && < 1.21.1 {
        /*TagsProvider.TagAppender<Item> powdersTagBuilder = this.tag(ItemTags.create(new ResourceLocation("forge", "powders")));
        *///?} else {
                TagsProvider.TagAppender<Item> powdersTagBuilder = this.tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge", "powders")));
        //?}


        for (ModPowders powder : ModPowders.values()) {
            RegistrySupplier<Item> powderObject = ModItems.getPowders(powder);
            //  ПОЛНАЯ ПРОВЕРКА - ИСПРАВЛЕНА ОСНОВНАЯ ОШИБКА!
            if (powderObject != null && powderObject.isPresent()) {
                String powderName = powder.getName();
                //? if fabric && < 1.21.1 {
                /*this.tag(ItemTags.create(new ResourceLocation("forge", "powders/" + powderName)))
                        .add(powderObject.get());
                *///?} else {
                                this.tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge", "powders/" + powderName)))
                        .add(powderObject.get());
                //?}

                powdersTagBuilder.add(powderObject.getKey());
            }
        }

        //  ПОРОШКИ ИЗ СЛИТКОВ
        for (ModIngots ingot : ModIngots.values()) {
            RegistrySupplier<Item> powderObject = ModItems.getPowder(ingot);
            if (powderObject != null && powderObject.isPresent()) {  //  ДОБАВЛЕНА ПРОВЕРКА isPresent()
                //? if fabric && < 1.21.1 {
                /*this.tag(ItemTags.create(new ResourceLocation("forge", "powders/" + ingot.getName())))
                        .add(powderObject.get());
                *///?} else {
                                this.tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge", "powders/" + ingot.getName())))
                        .add(powderObject.get());
                //?}

                powdersTagBuilder.add(powderObject.getKey());
            }

            //  МАЛЕНЬКИЕ ПОРОШКИ С ПРОВЕРКОЙ
            ModItems.getTinyPowder(ingot).ifPresent(tiny -> {
                if (tiny != null && tiny.isPresent()) {  //  ДОПОЛНИТЕЛЬНАЯ ПРОВЕРКА
                    //? if fabric && < 1.21.1 {
                    /*this.tag(ItemTags.create(new ResourceLocation("forge", "powders/" + ingot.getName() + "/tiny")))
                            .add(tiny.get());
                    *///?} else {
                                        this.tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge", "powders/" + ingot.getName() + "/tiny")))
                            .add(tiny.get());
                    //?}

                }
            });
        }

        //  БАЗОВЫЕ ПОРОШКИ (всегда существуют)
        powdersTagBuilder.add(ModItems.DUST.getKey());
        powdersTagBuilder.add(ModItems.DUST_TINY.getKey());

        // Forge's current cross-mod convention is dusts/*, while older HBM
        // integrations used powders/*. Publish both and make dust recipes accept
        // entries contributed to either spelling.
        for (RegistrySupplier<Item> item : ModItems.ITEMS) {
            ForgeMaterialCompat.tagLocation(item.getId()).ifPresent(location -> {
                String path = location.getPath();
                if (path.startsWith("dusts/")) {
                    String material = path.substring("dusts/".length());
                    TagKey<Item> powderTag = forgeItemTag("powders/" + material);
                    this.tag(powderTag).add(item.get());
                    this.tag(ForgeMaterialCompat.itemTag(location)).addTag(powderTag);
                }
            });
        }

        // Standard Forge wire tags are recipe-interchangeability contracts only.
        // They intentionally carry no HBM hazard semantics.
        TagsProvider.TagAppender<Item> wires = this.tag(forgeItemTag("wires"));
        addWire(wires, "copper", ModItems.WIRE_COPPER);
        addWire(wires, "gold", ModItems.WIRE_GOLD);
        addWire(wires, "iron", ModItems.WIRE_IRON);
        addWire(wires, "steel", ModItems.WIRE_STEEL);
        addWire(wires, "titanium", ModItems.WIRE_TITANIUM);
        addWire(wires, "tungsten", ModItems.WIRE_TUNGSTEN);
        addWire(wires, "advanced_alloy", ModItems.WIRE_ADVANCED_ALLOY);
        addWire(wires, "schrabidium", ModItems.WIRE_SCHRABIDIUM);
        addWire(wires, "saturnite", ModItems.WIRE_SATURNITE);
        addWire(wires, "combine_steel", ModItems.WIRE_COMBINE_STEEL);
        addWire(wires, "aluminium", ModItems.WIRE_ALUMINIUM);
        // US and international spellings are both common in Forge integrations.
        this.tag(forgeItemTag("wires/aluminum"))
                .add(ModItems.WIRE_ALUMINIUM.get())
                .addTag(forgeItemTag("wires/aluminium"));


        // АВТОМАТИЧЕСКОЕ КОПИРОВАНИЕ ТЕГОВ ИЗ БЛОКОВ
        //? if fabric && < 1.21.1 {
        /*this.copy(BlockTags.create(new ResourceLocation("forge", "storage_blocks/uranium")),
                ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge", "storage_blocks/uranium")));
        *///?} else {
                this.copy(BlockTags.create(ResourceLocation.fromNamespaceAndPath("forge", "storage_blocks/uranium")),
                ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge", "storage_blocks/uranium")));
        //?}

        //? if fabric && < 1.21.1 {
        /*this.copy(BlockTags.create(new ResourceLocation("forge", "storage_blocks/plutonium")),
                ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge", "storage_blocks/plutonium")));
        *///?} else {
                this.copy(BlockTags.create(ResourceLocation.fromNamespaceAndPath("forge", "storage_blocks/plutonium")),
                ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge", "storage_blocks/plutonium")));
        //?}

        //? if fabric && < 1.21.1 {
        /*this.copy(BlockTags.create(new ResourceLocation("forge", "ores/uranium")),
                ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge", "ores/uranium")));
        *///?} else {
                this.copy(BlockTags.create(ResourceLocation.fromNamespaceAndPath("forge", "ores/uranium")),
                ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge", "ores/uranium")));
        //?}



        this.tag(ModTags.Items.SLABS_HARD)
                .add(Items.STONE_SLAB)
                .add(Items.COBBLESTONE_SLAB)
                .add(Items.SMOOTH_STONE_SLAB)
                .add(Items.STONE_BRICK_SLAB)
                .add(Items.MOSSY_STONE_BRICK_SLAB)
                .add(Items.GRANITE_SLAB)
                .add(Items.POLISHED_GRANITE_SLAB)
                .add(Items.DIORITE_SLAB)
                .add(Items.POLISHED_DIORITE_SLAB)
                .add(Items.ANDESITE_SLAB)
                .add(Items.POLISHED_ANDESITE_SLAB)
                .add(Items.COBBLED_DEEPSLATE_SLAB)
                .add(Items.POLISHED_DEEPSLATE_SLAB)
                .add(Items.DEEPSLATE_BRICK_SLAB)
                .add(Items.DEEPSLATE_TILE_SLAB)
                .add(Items.BRICK_SLAB)
                .add(Items.MUD_BRICK_SLAB)
                .add(Items.SANDSTONE_SLAB)
                .add(Items.SMOOTH_SANDSTONE_SLAB)
                .add(Items.CUT_STANDSTONE_SLAB)
                .add(Items.RED_SANDSTONE_SLAB)
                .add(Items.SMOOTH_RED_SANDSTONE_SLAB)
                .add(Items.CUT_RED_SANDSTONE_SLAB)
                .add(Items.PRISMARINE_BRICK_SLAB)
                .add(Items.PRISMARINE_SLAB)
                .add(Items.DARK_PRISMARINE_SLAB)
                .add(Items.NETHER_BRICK_SLAB)
                .add(Items.RED_NETHER_BRICK_SLAB)
                .add(Items.BLACKSTONE_SLAB)
                .add(Items.POLISHED_BLACKSTONE_SLAB)
                .add(Items.POLISHED_BLACKSTONE_BRICK_SLAB)
                .add(Items.END_STONE_BRICK_SLAB)
                .add(Items.PURPUR_SLAB)
                .add(Items.QUARTZ_SLAB)
                .add(Items.SMOOTH_QUARTZ_SLAB)
                .add(Items.CUT_COPPER_SLAB)
                .add(Items.EXPOSED_CUT_COPPER_SLAB)
                .add(Items.WEATHERED_CUT_COPPER_SLAB)
                .add(Items.OXIDIZED_CUT_COPPER_SLAB)
                .add(Items.MOSSY_COBBLESTONE_SLAB);

        this.tag(ModTags.Items.BLADES)
                .add(ModItems.BLADE_STEEL.get())
                .add(ModItems.BLADE_TITANIUM.get())
                .add(ModItems.BLADE_ALLOY.get())
                .add(ModItems.BLADE_TEST.get());
        // ТЕГИ ДЛЯ ШТАМПОВ ПРЕССА

        // Все штампы пластин
        this.tag(ModTags.Items.STAMPS_PLATE)
                .add(ModItems.STAMP_STONE_PLATE.get())
                .add(ModItems.STAMP_IRON_PLATE.get())
                .add(ModItems.STAMP_STEEL_PLATE.get())
                .add(ModItems.STAMP_TITANIUM_PLATE.get())
                .add(ModItems.STAMP_OBSIDIAN_PLATE.get())
                .add(ModItems.STAMP_DESH_PLATE.get());
        this.tag(ModTags.Items.STAMPS_FLAT)
                .add(ModItems.STAMP_STONE_FLAT.get(),ModItems.STAMP_IRON_FLAT.get(),ModItems.STAMP_STEEL_FLAT.get(),
                        ModItems.STAMP_TITANIUM_FLAT.get(),ModItems.STAMP_OBSIDIAN_FLAT.get(),ModItems.STAMP_DESH_FLAT.get());

        // Rubber Bars
        this.tag(ModTags.Items.RUBBER_BAR)
                .add(ModItems.getIngot(ModIngots.BIORUBBER).get())
                .add(ModItems.getIngot(ModIngots.RUBBER).get());

        // Deliberately HBM-owned so packs can opt equivalent propellants in
        // without treating a broad Forge material tag as hazardous fuel.
        this.tag(ModTags.Items.MISSILE_SOLID_FUELS)
                .add(ModItems.ROCKET_FUEL.get());

        this.tag(ZIRNOX_RODS)
                .add(ModItems.ROD_ZIRNOX_LES_FUEL.get())
                .add(ModItems.ROD_ZIRNOX_LITHIUM.get())
                .add(ModItems.ROD_ZIRNOX_MOX_FUEL.get())
                .add(ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL.get())
                .add(ModItems.ROD_ZIRNOX_PLUTONIUM_FUEL.get())
                .add(ModItems.ROD_ZIRNOX_TH232.get())
                .add(ModItems.ROD_ZIRNOX_THORIUM_FUEL.get())
                .add(ModItems.ROD_ZIRNOX_U233_FUEL.get())
                .add(ModItems.ROD_ZIRNOX_U235_FUEL.get())
                .add(ModItems.ROD_ZIRNOX_URANIUM_FUEL.get())
                .add(ModItems.ROD_ZIRNOX_ZFB_MOX.get())
                ;

        // Все штампы проводов
        this.tag(ModTags.Items.STAMPS_WIRE)
                .add(ModItems.STAMP_STONE_WIRE.get())
                .add(ModItems.STAMP_IRON_WIRE.get())
                .add(ModItems.STAMP_STEEL_WIRE.get())
                .add(ModItems.STAMP_TITANIUM_WIRE.get())
                .add(ModItems.STAMP_OBSIDIAN_WIRE.get())
                .add(ModItems.STAMP_DESH_WIRE.get());

        // Все штампы микросхем
        this.tag(ModTags.Items.STAMPS_CIRCUIT)
                .add(ModItems.STAMP_STONE_CIRCUIT.get())
                .add(ModItems.STAMP_IRON_CIRCUIT.get())
                .add(ModItems.STAMP_STEEL_CIRCUIT.get())
                .add(ModItems.STAMP_TITANIUM_CIRCUIT.get())
                .add(ModItems.STAMP_OBSIDIAN_CIRCUIT.get())
                .add(ModItems.STAMP_DESH_CIRCUIT.get());

        this.tag(ModTags.Items.REQUIRES_HELMET)
                .add(ModItems.ATTACHMENT_MASK.get())
                .add(ModItems.ATTACHMENT_MASK_MONO.get())
                .add(ModItems.GHIORSIUM_CLADDING.get())
                .add(ModItems.DESH_CLADDING.get())
                .add(ModItems.LEAD_CLADDING.get())
                .add(ModItems.RUBBER_CLADDING.get())
                .add(ModItems.PAINT_CLADDING.get())
                // Новые модификаторы брони
                // .add(ModItems.ARMOR_MOD_SERVOS.get())
                // .add(ModItems.ARMOR_MOD_CLADDING.get())
                // .add(ModItems.ARMOR_MOD_KEVLAR.get())
                // .add(ModItems.ARMOR_MOD_EXTRA.get())
                .add(ModItems.ARMOR_BATTERY.get())
                .add(ModItems.ARMOR_BATTERY_MK2.get())
                .add(ModItems.ARMOR_BATTERY_MK3.get());

        this.tag(ModTags.Items.REQUIRES_CHESTPLATE)
                .add(ModItems.HEART_PIECE.get())
                .add(ModItems.HEART_CONTAINER.get())
                .add(ModItems.HEART_BOOSTER.get())
                .add(ModItems.HEART_FAB.get())
                .add(ModItems.BLACK_DIAMOND.get())
                .add(ModItems.GHIORSIUM_CLADDING.get())
                .add(ModItems.DESH_CLADDING.get())
                .add(ModItems.LEAD_CLADDING.get())
                .add(ModItems.RUBBER_CLADDING.get())
                .add(ModItems.PAINT_CLADDING.get())
                // Новые модификаторы брони
                // .add(ModItems.ARMOR_MOD_SERVOS.get())
                // .add(ModItems.ARMOR_MOD_CLADDING.get())
                // .add(ModItems.ARMOR_MOD_KEVLAR.get())
                // .add(ModItems.ARMOR_MOD_EXTRA.get())
                .add(ModItems.ARMOR_BATTERY.get())
                .add(ModItems.ARMOR_BATTERY_MK2.get())
                .add(ModItems.ARMOR_BATTERY_MK3.get());

        this.tag(ModTags.Items.REQUIRES_LEGGINGS)
                .add(ModItems.GHIORSIUM_CLADDING.get())
                .add(ModItems.DESH_CLADDING.get())
                .add(ModItems.LEAD_CLADDING.get())
                .add(ModItems.RUBBER_CLADDING.get())
                .add(ModItems.PAINT_CLADDING.get())
                // Новые модификаторы брони
                // .add(ModItems.ARMOR_MOD_SERVOS.get())
                // .add(ModItems.ARMOR_MOD_CLADDING.get())
                // .add(ModItems.ARMOR_MOD_KEVLAR.get())
                // .add(ModItems.ARMOR_MOD_EXTRA.get())
                .add(ModItems.ARMOR_BATTERY.get())
                .add(ModItems.ARMOR_BATTERY_MK2.get())
                .add(ModItems.ARMOR_BATTERY_MK3.get());

        this.tag(ModTags.Items.REQUIRES_BOOTS)
                .add(ModItems.GHIORSIUM_CLADDING.get())
                .add(ModItems.DESH_CLADDING.get())
                .add(ModItems.LEAD_CLADDING.get())
                .add(ModItems.RUBBER_CLADDING.get())
                .add(ModItems.PAINT_CLADDING.get())
                // Новые модификаторы брони
                // .add(ModItems.ARMOR_MOD_SERVOS.get())
                // .add(ModItems.ARMOR_MOD_CLADDING.get())
                // .add(ModItems.ARMOR_MOD_KEVLAR.get())
                // .add(ModItems.ARMOR_MOD_EXTRA.get())
                .add(ModItems.ARMOR_BATTERY.get())
                .add(ModItems.ARMOR_BATTERY_MK2.get())
                .add(ModItems.ARMOR_BATTERY_MK3.get());

        // These applicability tags drive the tooltips, not the runtime checks.
        for (var slot : List.of(ModTags.Items.REQUIRES_HELMET, ModTags.Items.REQUIRES_CHESTPLATE,
                ModTags.Items.REQUIRES_LEGGINGS, ModTags.Items.REQUIRES_BOOTS))
            tag(slot).add(ModItems.OBSIDIAN_CLADDING.get(), ModItems.ARMOR_POLISH.get(), ModItems.GAS_TESTER.get(),
                    ModItems.BANDAID.get(), ModItems.SERUM.get(), ModItems.QUARTZ_PLUTONIUM.get(),
                    ModItems.MORNING_GLORY.get(), ModItems.SPIDER_MILK.get(), ModItems.INK.get(),
                    ModItems.BATHWATER.get(), ModItems.BATHWATER_MK2.get(), ModItems.LODESTONE.get(),
                    ModItems.HORSESHOE_MAGNET.get(), ModItems.INDUSTRIAL_MAGNET.get(), ModItems.DEFUSER_GOLD.get());
        tag(ModTags.Items.REQUIRES_HELMET).add(ModItems.NIGHT_VISION.get());
        tag(ModTags.Items.REQUIRES_HELMET).add(ModItems.PROTECTION_CHARM.get(), ModItems.METEOR_CHARM.get());
        tag(ModTags.Items.REQUIRES_CHESTPLATE).add(ModItems.PROTECTION_CHARM.get(), ModItems.METEOR_CHARM.get(), ModItems.AUSTRALIUM_III.get());
        tag(ModTags.Items.REQUIRES_HELMET).add(ModItems.CARD_QOS.get());
        tag(ModTags.Items.REQUIRES_CHESTPLATE).add(ModItems.CARD_QOS.get());
        tag(ModTags.Items.REQUIRES_CHESTPLATE).add(ModItems.MEDAL_LIQUIDATOR.get(), ModItems.SERVO_SET.get(), ModItems.SERVO_SET_DESH.get());
        tag(ModTags.Items.REQUIRES_LEGGINGS).add(ModItems.SERVO_SET.get(), ModItems.SERVO_SET_DESH.get(),
                ModItems.SCRUMPY.get(), ModItems.WILD_P.get(), ModItems.SHACKLES.get());
        tag(ModTags.Items.REQUIRES_BOOTS).add(ModItems.PADS_RUBBER.get(), ModItems.PADS_SLIME.get(), ModItems.PADS_STATIC.get());

        // ТЕГИ ДЛЯ МОДИФИКАТОРОВ БРОНИ
        this.tag(SLOT_SPECIAL_MODS)
                .add(ModItems.SCRUMPY.get(), ModItems.WILD_P.get(), ModItems.SHACKLES.get())
                .add(ModItems.HEART_PIECE.get())
                .add(ModItems.HEART_CONTAINER.get())
                .add(ModItems.HEART_BOOSTER.get())
                .add(ModItems.HEART_FAB.get())
                .add(ModItems.BLACK_DIAMOND.get());

        this.tag(ModTags.Items.SLOT_CLADDING_MODS)
                .add(ModItems.IRON_CLADDING.get())
                .add(ModItems.OBSIDIAN_CLADDING.get())
                .add(ModItems.GHIORSIUM_CLADDING.get())
                .add(ModItems.DESH_CLADDING.get())
                .add(ModItems.LEAD_CLADDING.get())
                .add(ModItems.RUBBER_CLADDING.get())
                .add(ModItems.PAINT_CLADDING.get());


        this.tag(ModTags.Items.SLOT_SPECIAL_MODS).add(ModItems.INJECTOR_5HTP.get(), ModItems.INJECTOR_KNIFE.get(),
                ModItems.ARMOR_POLISH.get(), ModItems.GAS_TESTER.get(), ModItems.BANDAID.get(), ModItems.SERUM.get(),
                ModItems.QUARTZ_PLUTONIUM.get(), ModItems.MORNING_GLORY.get(), ModItems.SPIDER_MILK.get(),
                ModItems.INK.get(), ModItems.BATHWATER.get(), ModItems.BATHWATER_MK2.get(),
                ModItems.LODESTONE.get(), ModItems.HORSESHOE_MAGNET.get(), ModItems.INDUSTRIAL_MAGNET.get(), ModItems.DEFUSER_GOLD.get());
        this.tag(ModTags.Items.SLOT_HELMET_MODS)
                .add(ModItems.ATTACHMENT_MASK.get(), ModItems.ATTACHMENT_MASK_MONO.get(), ModItems.NIGHT_VISION.get(),
                        ModItems.PROTECTION_CHARM.get(), ModItems.METEOR_CHARM.get());
        this.tag(ModTags.Items.SLOT_CHESTPLATE_MODS).add(ModItems.MEDAL_LIQUIDATOR.get());
        this.tag(ModTags.Items.SLOT_LEGGINGS_MODS);
        this.tag(ModTags.Items.SLOT_BOOTS_MODS).add(ModItems.PADS_RUBBER.get(), ModItems.PADS_SLIME.get(), ModItems.PADS_STATIC.get());
        this.tag(ModTags.Items.SLOT_SERVOS_MODS).add(ModItems.SERVO_SET.get(), ModItems.SERVO_SET_DESH.get());
        
        this.tag(SLOT_BATTERY_MODS)
                .add(ModItems.ARMOR_BATTERY.get())
                .add(ModItems.ARMOR_BATTERY_MK2.get())
                .add(ModItems.ARMOR_BATTERY_MK3.get());
                
        this.tag(SLOT_INSERT_MODS).add(ModItems.AUSTRALIUM_III.get(), ModItems.INSERT_KEVLAR.get(), ModItems.INSERT_SAPI.get(), ModItems.INSERT_ESAPI.get(),
                ModItems.INSERT_XSAPI.get(), ModItems.INSERT_STEEL.get(), ModItems.INSERT_DU.get(), ModItems.INSERT_POLONIUM.get(),
                ModItems.INSERT_GHIORSIUM.get(), ModItems.INSERT_ERA.get(), ModItems.INSERT_YHARONITE.get(), ModItems.INSERT_DOXIUM.get());

        this.tag(ModTags.Items.UPGRADE_MODULES)
                .addTag(SLOT_HELMET_MODS)
                .addTag(SLOT_CHESTPLATE_MODS)
                .addTag(SLOT_LEGGINGS_MODS)
                .addTag(SLOT_BOOTS_MODS)
                .addTag(SLOT_SERVOS_MODS)
                .addTag(SLOT_CLADDING_MODS)
                .addTag(SLOT_SPECIAL_MODS)
                .addTag(SLOT_BATTERY_MODS)
                .addTag(SLOT_INSERT_MODS);

        this.tag(ItemTags.TRIMMABLE_ARMOR)
        .add(ModItems.ALLOY_HELMET.get(),
                ModItems.ALLOY_CHESTPLATE.get(),
                ModItems.ALLOY_LEGGINGS.get(),
                ModItems.TITANIUM_HELMET.get(),
                ModItems.TITANIUM_CHESTPLATE.get(),
                ModItems.TITANIUM_LEGGINGS.get(),
                ModItems.TITANIUM_BOOTS.get(),
                ModItems.STEEL_HELMET.get(),
                ModItems.STEEL_CHESTPLATE.get(),
                ModItems.STEEL_LEGGINGS.get(),
                ModItems.STEEL_BOOTS.get(),
                ModItems.HAZMAT_HELMET.get(),
                ModItems.HAZMAT_CHESTPLATE.get(),
                ModItems.HAZMAT_LEGGINGS.get(),
                ModItems.HAZMAT_BOOTS.get(),
                ModItems.SECURITY_HELMET.get(),
                ModItems.SECURITY_CHESTPLATE.get(),
                ModItems.SECURITY_LEGGINGS.get(),
                ModItems.SECURITY_BOOTS.get(),
                ModItems.AJR_HELMET.get(),
                ModItems.AJR_CHESTPLATE.get(),
                ModItems.AJR_LEGGINGS.get(),
                ModItems.AJR_BOOTS.get(),
                ModItems.STARMETAL_HELMET.get(),
                ModItems.STARMETAL_CHESTPLATE.get(),
                ModItems.STARMETAL_LEGGINGS.get(),
                ModItems.STARMETAL_BOOTS.get(),
                ModItems.SCHRABIDIUM_HELMET.get(),
                ModItems.SCHRABIDIUM_PLATE.get(),
                ModItems.SCHRABIDIUM_LEGS.get(),
                ModItems.SCHRABIDIUM_BOOTS.get(),
                ModItems.ASBESTOS_HELMET.get(),
                ModItems.ASBESTOS_CHESTPLATE.get(),
                ModItems.ASBESTOS_LEGGINGS.get(),
                ModItems.ASBESTOS_BOOTS.get(),
                ModItems.COBALT_HELMET.get(),
                ModItems.COBALT_CHESTPLATE.get(),
                ModItems.COBALT_LEGGINGS.get(),
                ModItems.COBALT_BOOTS.get(),
                ModItems.CMB_HELMET.get(), ModItems.CMB_PLATE.get(), ModItems.CMB_LEGS.get(), ModItems.CMB_BOOTS.get(),
                ModItems.ROBES_HELMET.get(), ModItems.ROBES_PLATE.get(), ModItems.ROBES_LEGS.get(), ModItems.ROBES_BOOTS.get(),
                ModItems.ALLOY_BOOTS.get());

        // Vanilla jukebox accepts only items in this tag (1.20.1)
        this.tag(ItemTags.MUSIC_DISCS)
                .add(ModItems.MUSIC_DISC_BUNKER.get());

        // Forge dye tags used by assembler recipes (JEI + crafting)
        this.tag(Tags.Items.DYES_GREEN).add(Items.GREEN_DYE);
        this.tag(Tags.Items.DYES_RED).add(Items.RED_DYE);
        this.tag(Tags.Items.DYES_BLACK).add(Items.BLACK_DYE);
        this.tag(Tags.Items.DYES_WHITE).add(Items.WHITE_DYE);
        this.tag(Tags.Items.DYES_BLUE).add(Items.BLUE_DYE);
        this.tag(Tags.Items.DYES_YELLOW).add(Items.YELLOW_DYE);
        this.tag(Tags.Items.DYES_GRAY).add(Items.GRAY_DYE);
        this.tag(Tags.Items.DYES_LIGHT_GRAY).add(Items.LIGHT_GRAY_DYE);
        this.tag(forgeItemTag("wires/lead")).add(ModItems.WIRE_LEAD.get());
        this.tag(forgeItemTag("wires/zirconium")).add(ModItems.WIRE_ZIRCONIUM.get());
        this.tag(forgeItemTag("wires_fine/lead")).addTag(forgeItemTag("wires/lead"));
        this.tag(forgeItemTag("wires_fine/zirconium")).addTag(forgeItemTag("wires/zirconium"));

        // Original ANY_TAR contains exactly four chemical families; paraffin is not tar fuel.
        this.tag(forgeItemTag("tar/crude")).add(ModItems.CRUDE_TAR.get());
        this.tag(forgeItemTag("tar/crack")).add(ModItems.CRACK_TAR.get());
        this.tag(forgeItemTag("tar/coal")).add(ModItems.COAL_TAR.get());
        this.tag(forgeItemTag("tar/wood")).add(ModItems.WOOD_TAR.get());
        this.tag(forgeItemTag("tar")).addTag(forgeItemTag("tar/crude")).addTag(forgeItemTag("tar/crack"))
                .addTag(forgeItemTag("tar/coal")).addTag(forgeItemTag("tar/wood"));
        this.tag(forgeItemTag("paraffin")).add(ModItems.PARAFFIN_TAR.get());
        // EnumCokeType identities stay separate. Original steel/graphite/Pyro
        // recipes deliberately use ANY_COKE, which contains all three kinds.
        this.tag(forgeItemTag("gems/coal")).add(Items.COAL); // NEVER minecraft:coals (also contains charcoal).
        this.tag(forgeItemTag("gems/lignite")).add(ModItems.LIGNITE.get());
        this.tag(forgeItemTag("gems/coal_coke")).add(ModItems.COAL_COKE.get());
        this.tag(forgeItemTag("gems/lignite_coke")).add(ModItems.LIGNITE_COKE.get());
        this.tag(forgeItemTag("gems/petroleum_coke")).add(ModItems.PETROLEUM_COKE.get());
        this.tag(forgeItemTag("coal_coke")).addTag(forgeItemTag("gems/coal_coke"));
        this.tag(forgeItemTag("gems/coke")).addTag(forgeItemTag("gems/coal_coke"))
                .addTag(forgeItemTag("gems/lignite_coke")).addTag(forgeItemTag("gems/petroleum_coke"))
                .addTag(forgeItemTag("coal_coke"));

        // Standard Forge material interchangeability only. These tags are recipe inputs;
        // HBM hazards remain explicitly attached to HBM-owned registry IDs elsewhere.
        for (RegistrySupplier<Item> item : ModItems.ITEMS) {
            ForgeMaterialCompat.tagLocation(item.getId()).ifPresent(location -> {
                String path = location.getPath();
                if (path.startsWith("plates/") || path.startsWith("nuggets/")
                        || path.startsWith("wires/") || path.startsWith("circuits/")) {
                    this.tag(ForgeMaterialCompat.itemTag(location)).add(item.get());
                }
            });
        }
        this.tag(forgeItemTag("plates/aluminium"))
                .add(ModItems.PLATE_ALUMINUM.get(), ModItems.PLATE_ALUMINIUM.get());
        this.tag(forgeItemTag("plates/aluminum"))
                .addTag(forgeItemTag("plates/aluminium"));

        TagKey<Item> projectENoEmc = ItemTags.create(
                ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "projecte_no_emc"));
        TagKey<Item> projectEPermissive = ItemTags.create(
                ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "projecte_permissive_emc"));
        // A hot output would otherwise reappear freshly heated after transmutation.
        for (int fold = 0; fold < ModItems.CHAINSTEEL_FOLDS; fold++) {
            this.tag(projectENoEmc).add(ModItems.dustedSteel(fold, true).get());
        }
        this.tag(projectENoEmc).add(ModItems.getIngot(ModIngots.CHAINSTEEL_HOT).get());
        this.tag(projectENoEmc).add(ModItems.I131_POWDER.get(),ModItems.XE135_POWDER.get(),ModItems.CS137_POWDER.get(),
                ModItems.I131_POWDER_TINY.get(),ModItems.XE135_POWDER_TINY.get(),ModItems.CS137_POWDER_TINY.get());
        this.tag(projectENoEmc).add(ModItems.WASTE_PLATE_U233.get(), ModItems.WASTE_PLATE_U235.get(), ModItems.WASTE_PLATE_PU239.get(),
                ModItems.WASTE_PLATE_MOX.get(), ModItems.WASTE_PLATE_PU238BE.get(), ModItems.WASTE_PLATE_RA226BE.get(), ModItems.WASTE_PLATE_SA326.get());
        ModItems.HOT_RESEARCH_PLATES.values().forEach(item -> this.tag(projectENoEmc).add(item.get()));
        ModItems.TYPED_NUCLEAR_WASTE.values().forEach(item -> this.tag(projectENoEmc).add(item.get()));
        ModItems.SPENT_RBMK_PELLETS.values().forEach(item -> this.tag(projectENoEmc).add(item.get()));
        // All WATZ kinds carry finite reactor yield, including nonradioactive
        // lead/boron absorbers. Never infer state safety from radiation or IDs.
        ModItems.WATZ_PELLETS.values().forEach(item -> this.tag(projectENoEmc).add(item.get()));
        this.tag(projectENoEmc).add(ModItems.BEDROCK_ORE_BASE.get());
        for(var kind:com.hbm_m.item.industrial.BedrockOreFragments.Kind.values()){
            this.tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge","bedrock_ore_fragments/"+kind.id())))
                    .add(ModItems.BEDROCK_FRAGMENTS.get(kind).get());
        }
        this.tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge","dusts/bauxite"))).add(ModItems.POWDER_BAUXITE.get());
        this.tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge","dusts/red_phosphorus"))).add(ModItems.POWDER_FIRE.get());
        this.tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge","ingots/borax"))).add(ModItems.INGOT_BORAX.get());
        this.tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge","ingots/redstone"))).add(ModItems.INGOT_REDSTONE.get());
        // Portable paid fractions/fluid buffers must not duplicate through EMC.
        this.tag(projectENoEmc).add(ModItems.JETPACK_FLY.get(), ModItems.JETPACK_BREAK.get(),
                ModItems.JETPACK_VECTOR.get(), ModItems.JETPACK_BOOST.get(), ModItems.JETPACK_MODULAR.get());
        this.tag(projectENoEmc).add(ModBlocks.ORE_SLOPPER.get().asItem());
        this.tag(projectENoEmc).add(ModBlocks.COMPRESSOR.get().asItem());
        this.tag(projectENoEmc).add(ModBlocks.TORUS.get().asItem(),ModBlocks.STRUCT_TORUS_CORE.get().asItem(),
                ModBlocks.KLYSTRON.get().asItem(),ModBlocks.BOILER_FUSION.get().asItem(),
                ModBlocks.MHDT.get().asItem(),ModBlocks.BREEDER_FUSION.get().asItem(),ModBlocks.PLASMA_FORGE.get().asItem(),ModBlocks.SOLDERING_STATION.get().asItem(),
                ModBlocks.ICF.get().asItem(),ModBlocks.STRUCT_ICF_CORE.get().asItem(),ModBlocks.ICF_CONTROLLER.get().asItem(),
                ModBlocks.MACHINE_ICF_PRESS.get().asItem(),ModBlocks.MIXER.get().asItem(),ModBlocks.PYROOVEN.get().asItem(),
                ModBlocks.CHIMNEY_INDUSTRIAL.get().asItem(),ModBlocks.ASHPIT.get().asItem(),ModBlocks.COMBINATION_OVEN.get().asItem(),ModBlocks.SOLIDIFIER.get().asItem(),ModBlocks.CRACKING_TOWER.get().asItem(),ModBlocks.CATALYTIC_REFORMER.get().asItem(),ModBlocks.COKER.get().asItem(),ModBlocks.ELECTRIC_HEATER.get().asItem(),ModBlocks.FIREBOX.get().asItem(),ModBlocks.HEATING_OVEN.get().asItem(),
                ModBlocks.VACUUM_DISTILL.get().asItem(),ModBlocks.HYDROTREATER.get().asItem(),
                ModItems.ICF_PELLET.get(),ModItems.ICF_PELLET_DEPLETED.get(),ModItems.BOLTGUN.get());
        this.tag(projectENoEmc).add(ModItems.BLOWTORCH.get(),ModItems.ACETYLENE_TORCH.get());
        this.tag(projectENoEmc).add(ModBlocks.STRUCT_WATZ_CORE.get().asItem(), ModItems.WATZ_POWERPLANT.get(),
                ModItems.WATZ_MUD_BUCKET.get());
        // A single rod ID carries source provenance, depletion, xenon and heat.
        // Pricing its bare item would let spent fuel reset through transmutation.
        for (var fuel : com.hbm_m.item.rbmk.RBMKFuelCycle.Kind.values())
            this.tag(projectENoEmc).add(com.hbm_m.item.rbmk.RBMKFuelCycle.item(fuel.rod));
        this.tag(projectENoEmc).add(ModItems.RBMK_PELLET_DRX.get(), ModItems.RBMK_PELLET_BALEFIRE.get());
        this.tag(projectENoEmc).add(ModItems.ROD_ZIRNOX_LES_FUEL_DEPLETED.get(), ModItems.ROD_ZIRNOX_MOX_FUEL_DEPLETED.get(),
                ModItems.ROD_ZIRNOX_PLUTONIUM_FUEL_DEPLETED.get(), ModItems.ROD_ZIRNOX_THORIUM_FUEL_DEPLETED.get(),
                ModItems.ROD_ZIRNOX_U233_FUEL_DEPLETED.get(), ModItems.ROD_ZIRNOX_U235_FUEL_DEPLETED.get(),
                ModItems.ROD_ZIRNOX_URANIUM_FUEL_DEPLETED.get(), ModItems.ROD_ZIRNOX_ZFB_MOX_DEPLETED.get(),
                ModItems.WASTE_MOX.get(), ModItems.WASTE_PLUTONIUM.get(), ModItems.WASTE_SCHRABIDIUM.get(),
                ModItems.WASTE_THORIUM.get(), ModItems.WASTE_URANIUM.get(), ModItems.WASTE_ZFB_MOX.get());
        for (var definition : com.hbm_m.item.industrial.PWRFuelDefinition.values()) {
            this.tag(projectENoEmc).add(com.hbm_m.item.industrial.PWRFuels.stack(definition, com.hbm_m.item.industrial.PWRFuelItem.State.HOT, 1).getItem(),
                    com.hbm_m.item.industrial.PWRFuels.stack(definition, com.hbm_m.item.industrial.PWRFuelItem.State.DEPLETED, 1).getItem());
        }
        this.tag(projectENoEmc).add(ModItems.CARD_QOS.get(), ModItems.MISSILE_CUSTOM.get(),
                ModItems.SAT_CHIP.get(), ModItems.SAT_COORD.get(), ModItems.SAT_DESIGNATOR.get(),
                ModItems.SAT_INTERFACE.get(), ModItems.SAT_LASER.get(), ModItems.SAT_RADAR.get(),
                ModItems.SAT_MAPPER.get(), ModItems.SAT_RESONATOR.get(), ModItems.SAT_RELAY.get(),
                ModItems.SAT_MINER.get(), ModItems.SAT_LUNAR_MINER.get(), ModItems.SAT_GERALD.get(),
                ModItems.SAT_DEPTH_SCANNER.get(), ModItems.SAT_PRECISION_LASER.get(),
                ModItems.SAT_DETECTOR.get(), ModItems.SAT_RAY_SCAN.get(), ModItems.SAT_SCIENCE.get(),
                ModItems.SAT_SCIENCE_ASSEMBLER.get(), ModItems.ORBITAL_ASSEMBLY_CRYSTAL_CIRCUIT.get(),
                ModItems.SAT_SCIENCE_SENSOR.get(), ModItems.DISK_FLIGHT_DATA.get(), ModItems.DISK_ORBIT_DATA.get(),
                ModItems.NEUTRINO_LENS.get());
        // Kits create preloaded test assemblies and detonators/templates carry
        // identity or frequency state. None of them may collapse into a generic
        // EMC item, even under the permissive policy.
        this.tag(projectENoEmc).add(ModItems.GADGET_KIT.get(), ModItems.BOY_KIT.get(),
                ModItems.MAN_KIT.get(), ModItems.MIKE_KIT.get(), ModItems.TSAR_KIT.get(),
                ModItems.PROTOTYPE_KIT.get(), ModItems.CUSTOM_KIT.get(), ModItems.FLEIJA_KIT.get(),
                ModItems.SOLINIUM_KIT.get(), ModItems.N2_KIT.get(), ModItems.BALEFIRE_KIT.get(),
                ModItems.DETONATOR.get(), ModItems.MULTI_DETONATOR.get(),
                ModItems.RANGE_DETONATOR.get(), ModItems.TEMPLATE_FOLDER.get());

        TagsProvider.TagAppender<Item> permissive = this.tag(projectEPermissive)
                .add(ModItems.MISSILE_TEST.get(), ModItems.MISSILE_ANTI_BALLISTIC.get(),
                        ModItems.MISSILE_ABM.get(),
                        ModItems.MISSILE_MICRO.get(), ModItems.MISSILE_SCHRABIDIUM.get(),
                        ModItems.MISSILE_BHOLE.get(), ModItems.MISSILE_TAINT.get(), ModItems.MISSILE_EMP.get(),
                        ModItems.MISSILE_GENERIC.get(), ModItems.MISSILE_INCENDIARY.get(),
                        ModItems.MISSILE_CLUSTER.get(), ModItems.MISSILE_BUSTER.get(), ModItems.MISSILE_DECOY.get(),
                        ModItems.MISSILE_STEALTH.get(), ModItems.MISSILE_STRONG.get(),
                        ModItems.MISSILE_INCENDIARY_STRONG.get(), ModItems.MISSILE_CLUSTER_STRONG.get(),
                        ModItems.MISSILE_BUSTER_STRONG.get(), ModItems.MISSILE_EMP_STRONG.get(),
                        ModItems.MISSILE_BURST.get(), ModItems.MISSILE_INFERNO.get(), ModItems.MISSILE_RAIN.get(),
                        ModItems.MISSILE_DRILL.get(), ModItems.MISSILE_SHUTTLE.get(),
                        ModItems.MISSILE_NUCLEAR.get(), ModItems.MISSILE_NUCLEAR_CLUSTER.get(),
                        ModItems.MISSILE_VOLCANO.get(), ModItems.MISSILE_DOOMSDAY.get(),
                        ModItems.MISSILE_DOOMSDAY_RUSTED.get());
        // Every individual part is a deterministic, tag-free assembler output. The assembled
        // custom missile is deliberately absent because its identity/value lives in component NBT.
        ModItems.MISSILE_PART_ITEMS.values().forEach(item -> permissive.add(item.getKey()));

        // Only fresh, deterministic PWR fuel assemblies are opt-in values.
        // Hot/spent state is earned by actual reactor operation, not synthesized.
        for (var definition : com.hbm_m.item.industrial.PWRFuelDefinition.values())
            permissive.add(ModItems.PWR_FUELS.get(com.hbm_m.item.industrial.PWRFuels.path(definition,
                    com.hbm_m.item.industrial.PWRFuelItem.State.FRESH)).getKey());

        // Deterministic empty bomb shells and loadable components are opt-in
        // EMC outputs. BALANCED keeps them out; PERMISSIVE derives their values
        // from the same server recipes shown in JEI.
        this.tag(projectEPermissive).add(
                ModBlocks.NUKE_GADGET.get().asItem(), ModBlocks.NUKE_BOY.get().asItem(),
                ModItems.NUKE_FAT_MAN.get(), ModBlocks.NUKE_MIKE.get().asItem(),
                ModBlocks.NUKE_TSAR.get().asItem(), ModItems.NUKE_PROTOTYPE.get(),
                ModBlocks.NUKE_CUSTOM.get().asItem(), ModBlocks.NUKE_FLEIJA.get().asItem(),
                ModBlocks.NUKE_SOLINIUM.get().asItem(), ModBlocks.NUKE_N2.get().asItem(),
                ModBlocks.NUKE_FSTBMB.get().asItem(),
                ModItems.GADGET_WIREING.get(), ModItems.GADGET_EXPLOSIVE.get(),
                ModItems.GADGET_CORE.get(), ModItems.BOY_SHIELDING.get(), ModItems.BOY_TARGET.get(),
                ModItems.BOY_BULLET.get(), ModItems.BOY_PROPELLANT.get(), ModItems.BOY_IGNITER.get(),
                ModItems.FAT_MAN_EXPLOSIVE.get(), ModItems.FAT_MAN_IGNITER.get(),
                ModItems.FAT_MAN_CORE.get(), ModItems.MAN_CORE.get(), ModItems.MIKE_CORE.get(),
                ModItems.MIKE_DEUT.get(), ModItems.MIKE_COOLING_UNIT.get(), ModItems.TSAR_CORE.get(),
                ModItems.FLEIJA_IGNITER.get(), ModItems.FLEIJA_PROPELLANT.get(),
                ModItems.FLEIJA_CORE.get(), ModItems.SOLINIUM_IGNITER.get(),
                ModItems.SOLINIUM_PROPELLANT.get(), ModItems.SOLINIUM_CORE.get(),
                ModItems.N2_CHARGE.get(), ModItems.CELL_DEUTERIUM.get(), ModItems.CELL_TRITIUM.get(),
                ModItems.CELL_SAS3.get(), ModItems.CELL_ANTIMATTER.get(),
                ModItems.ROD_QUAD_URANIUM.get(), ModItems.ROD_QUAD_LEAD.get(),
                ModItems.ROD_QUAD_NP237.get(), ModItems.CUSTOM_TNT.get(),
                ModItems.CUSTOM_NUKE.get(), ModItems.CUSTOM_HYDRO.get(), ModItems.CUSTOM_AMAT.get(),
                ModItems.CUSTOM_DIRTY.get(), ModItems.CUSTOM_SCHRAB.get(), ModItems.CUSTOM_FALL.get(),
                ModItems.EGG_BALEFIRE.get(), ModItems.EGG_BALEFIRE_SHARD.get(),
                ModItems.BATTERY_SPARK.get());
    }

    private void addWire(TagsProvider.TagAppender<Item> parent, String material,
                         RegistrySupplier<Item> wire) {
        this.tag(forgeItemTag("wires/" + material)).add(wire.get());
        parent.add(wire.getKey());
    }

    private static TagKey<Item> forgeItemTag(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge", path));
    }
}
//?}
