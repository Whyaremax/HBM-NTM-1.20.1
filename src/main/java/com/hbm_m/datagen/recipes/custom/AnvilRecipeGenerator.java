package com.hbm_m.datagen.recipes.custom;
//? if forge {
import java.util.function.Consumer;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.anvils.AnvilTier;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.recipe.AnvilRecipe;

import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import dev.architectury.registry.registries.RegistrySupplier;

public final class AnvilRecipeGenerator {
    private AnvilRecipeGenerator() { }

    public static void generate(Consumer<FinishedRecipe> writer) {
        registerTieredRecipes(writer);
    }

    private static void registerTieredRecipes(Consumer<FinishedRecipe> writer) {
        registerCombineRecipes(writer);
        registerCraftRecipes(writer);
        registerDisassemblyRecipes(writer);
    }

    private static void registerCombineRecipes(Consumer<FinishedRecipe> writer) {
        registerCombineRecipe(writer, "murky", "wings_murk", stack(ModItems.WINGS_LIMP),
                stack(ModItems.PARTICLE_TACHYON), stack(ModItems.WINGS_MURK), AnvilTier.MURKY);

        registerCombineRecipe(writer, "oil", "meteorite_forged",
                stack(ModItems.getIngot(ModIngots.METEORITE_HOT), 1),
                stack(ModItems.getIngot(ModIngots.METEORITE_HOT), 1),
                stack(ModItems.getIngot(ModIngots.METEORITE_FORGED_HOT), 1),
                AnvilTier.OIL);

        for (int fold = 0; fold < ModItems.CHAINSTEEL_FOLDS; fold++) {
            var input = stack(ModItems.dustedSteel(fold, true));
            var next = fold + 1 == ModItems.CHAINSTEEL_FOLDS
                    ? ModItems.getIngot(ModIngots.CHAINSTEEL_HOT) : ModItems.dustedSteel(fold + 1, true);
            registerCombineRecipe(writer, "oil", "chainsteel_fold_" + (fold + 1),
                    input, input.copy(), stack(next), AnvilTier.OIL);
        }

        registerCombineRecipe(writer, "iron", "silicon",
                stack(ModItems.CINNABAR.get(), 1),
                stack(ModItems.BORAX.get(), 1),
                stack(ModItems.BILLET_SILICON.get(), 3),
                AnvilTier.IRON);

        registerCombineRecipe(writer, "iron", "anvil_steel",
                stack(ModBlocks.ANVIL_IRON.get(), 1),
                stack(ModItems.getIngot(ModIngots.STEEL).get(), 10),
                stack(ModBlocks.ANVIL_STEEL.get(), 1),
                AnvilTier.IRON);

        registerCombineRecipe(writer, "iron", "anvil_desh",
                stack(ModBlocks.ANVIL_IRON.get(), 1),
                stack(ModItems.getIngot(ModIngots.DESH).get(), 10),
                stack(ModBlocks.ANVIL_DESH.get(), 1),
                AnvilTier.IRON);

        registerCombineRecipe(writer, "iron", "anvil_ferrouranium",
                stack(ModBlocks.ANVIL_IRON.get(), 1),
                stack(ModItems.getIngot(ModIngots.FERROURANIUM).get(), 10),
                stack(ModBlocks.ANVIL_FERROURANIUM.get(), 1),
                AnvilTier.IRON);

        registerCombineRecipe(writer, "iron", "anvil_saturnite",
                stack(ModBlocks.ANVIL_IRON.get(), 1),
                stack(ModItems.getIngot(ModIngots.SATURNITE).get(), 10),
                stack(ModBlocks.ANVIL_SATURNITE.get(), 1),
                AnvilTier.IRON);

        registerCombineRecipe(writer, "iron", "anvil_bismuth_bronze",
                stack(ModBlocks.ANVIL_IRON.get(), 1),
                stack(ModItems.getIngot(ModIngots.BISMUTH_BRONZE).get(), 10),
                stack(ModBlocks.ANVIL_BISMUTH_BRONZE.get(), 1),
                AnvilTier.IRON);

        registerCombineRecipe(writer, "iron", "anvil_arsenic_bronze",
                stack(ModBlocks.ANVIL_IRON.get(), 1),
                stack(ModItems.getIngot(ModIngots.ARSENIC_BRONZE).get(), 10),
                stack(ModBlocks.ANVIL_ARSENIC_BRONZE.get(), 1),
                AnvilTier.IRON);

        registerCombineRecipe(writer, "iron", "anvil_schrabidate",
                stack(ModBlocks.ANVIL_IRON.get(), 1),
                stack(ModItems.getIngot(ModIngots.SCHRABIDATE).get(), 10),
                stack(ModBlocks.ANVIL_SCHRABIDATE.get(), 1),
                AnvilTier.IRON);

        registerCombineRecipe(writer, "iron", "anvil_dineutronium",
                stack(ModBlocks.ANVIL_IRON.get(), 1),
                stack(ModItems.getIngot(ModIngots.DINEUTRONIUM).get(), 10),
                stack(ModBlocks.ANVIL_DNT.get(), 1),
                AnvilTier.IRON);

        registerCombineRecipe(writer, "iron", "anvil_osmiridium",
                stack(ModBlocks.ANVIL_IRON.get(), 1),
                stack(ModItems.getIngot(ModIngots.OSMIRIDIUM).get(), 10),
                stack(ModBlocks.ANVIL_OSMIRIDIUM.get(), 1),
                AnvilTier.IRON);



    }

    private static void registerCraftRecipes(Consumer<FinishedRecipe> writer) {
        AnvilRecipeBuilder.anvilRecipe(ItemStack.EMPTY, ItemStack.EMPTY, stack(ModItems.WINGS_LIMP), AnvilTier.STEEL)
                .withOverlay(AnvilRecipe.OverlayType.CONSTRUCTION)
                .addInventoryRequirement(new ItemStack(Items.BONE, 16))
                .addInventoryRequirement(new ItemStack(Items.LEATHER, 4))
                .addInventoryRequirement(new ItemStack(Items.FEATHER, 24))
                .save(writer, ResourceLocation.fromNamespaceAndPath("hbm_m", "armor/wings_limp"));

        AnvilRecipeBuilder.anvilRecipe(ItemStack.EMPTY, ItemStack.EMPTY, stack(ModItems.PLATE_ARMOR_TITANIUM), AnvilTier.STEEL)
                .withOverlay(AnvilRecipe.OverlayType.CONSTRUCTION)
                .addInventoryRequirement(ForgeMaterialCompat.ingredient(ModItems.PLATE_TITANIUM.get()), 2)
                .addInventoryRequirement(ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.STEEL).get()), 1)
                .addInventoryRequirement(new ItemStack(ModItems.BOLT_STEEL.get(), 4))
                .save(writer, ResourceLocation.fromNamespaceAndPath("hbm_m", "armor/plate_armor_titanium"));

        AnvilRecipeBuilder.anvilRecipe(ItemStack.EMPTY, ItemStack.EMPTY, new ItemStack(ModItems.PLATE_ARMOR_AJR.get(), 2), AnvilTier.OIL)
                .withOverlay(AnvilRecipe.OverlayType.CONSTRUCTION)
                .addInventoryRequirement(ForgeMaterialCompat.ingredient(ModItems.PLATE_IRON.get()), 6)
                .addInventoryRequirement(ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.NIOBIUM).get()), 1)
                .addInventoryRequirement(stack(ModItems.PLATE_ARMOR_TITANIUM))
                .save(writer, ResourceLocation.fromNamespaceAndPath("hbm_m", "armor/plate_armor_ajr"));

        AnvilRecipeBuilder.anvilRecipe(ItemStack.EMPTY, ItemStack.EMPTY, stack(ModItems.DEMON_CORE_OPEN), AnvilTier.OIL)
                .withOverlay(AnvilRecipe.OverlayType.CONSTRUCTION)
                .addInventoryRequirement(stack(ModItems.MAN_CORE))
                .addInventoryRequirement(ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.BERYLLIUM).get()), 4)
                .addInventoryRequirement(stack(ModItems.SCREWDRIVER))
                .save(writer, anvilId("oil", "craft", "demon_core_open"));

        AnvilRecipeBuilder.anvilRecipe(ItemStack.EMPTY, ItemStack.EMPTY, stack(ModItems.PLATE_ARMOR_HEV), AnvilTier.NUCLEAR)
                .withOverlay(AnvilRecipe.OverlayType.CONSTRUCTION)
                .addInventoryRequirement(ForgeMaterialCompat.ingredient(ModItems.PLATE_DURA_STEEL.get()), 4)
                .addInventoryRequirement(stack(ModItems.PLATE_ARMOR_TITANIUM))
                .addInventoryRequirement(ForgeMaterialCompat.ingredient(ModItems.WIRE_TUNGSTEN.get()), 8)
                .save(writer, anvilId("nuclear", "craft", "plate_armor_hev"));

        AnvilRecipeBuilder.anvilRecipe(ItemStack.EMPTY, ItemStack.EMPTY, stack(ModItems.PLATE_BISMUTH), AnvilTier.NUCLEAR)
                .withOverlay(AnvilRecipe.OverlayType.CONSTRUCTION)
                .addInventoryRequirement(ForgeMaterialCompat.ingredient(ModItems.NUGGET_BISMUTH.get()), 2)
                .addInventoryRequirement(ForgeMaterialCompat.ingredient(ModItems.BILLET_U238.get()), 2)
                .addInventoryRequirement(ForgeMaterialCompat.ingredient(
                        ModItems.getPowder(ModIngots.NIOBIUM).get()), 1)
                .save(writer, anvilId("nuclear", "craft", "plate_bismuth_composite"));

        AnvilRecipeBuilder.anvilRecipe(ItemStack.EMPTY, ItemStack.EMPTY, stack(ModItems.PLATE_ARMOR_LUNAR), AnvilTier.NUCLEAR)
                .withOverlay(AnvilRecipe.OverlayType.CONSTRUCTION)
                .addInventoryRequirement(ForgeMaterialCompat.ingredient(ModItems.PLATE_GUNSTEEL.get()), 4)
                .addInventoryRequirement(ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.STARMETAL).get()), 1)
                .addInventoryRequirement(ForgeMaterialCompat.ingredient(ModItems.WIRE_MAGNETIZED_TUNGSTEN.get()), 8)
                .save(writer, anvilId("nuclear", "craft", "plate_armor_lunar"));

        AnvilRecipeBuilder.anvilRecipe(ItemStack.EMPTY, ItemStack.EMPTY, stack(ModItems.PLATE_ARMOR_FAU), AnvilTier.FUSION)
                .withOverlay(AnvilRecipe.OverlayType.CONSTRUCTION)
                .addInventoryRequirement(new ItemStack(ModItems.getIngot(ModIngots.METEORITE_FORGED).get(), 4))
                .addInventoryRequirement(ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.DESH).get()), 1)
                .addInventoryRequirement(stack(ModItems.BILLET_YHARONITE))
                .save(writer, anvilId("fusion", "craft", "plate_armor_fau"));

        AnvilRecipeBuilder.anvilRecipe(ItemStack.EMPTY, ItemStack.EMPTY, stack(ModItems.PLATE_ARMOR_DNT), AnvilTier.PARTICLE)
                .withOverlay(AnvilRecipe.OverlayType.CONSTRUCTION)
                .addInventoryRequirement(new ItemStack(ModItems.PLATE_DINEUTRONIUM.get(), 4))
                .addInventoryRequirement(stack(ModItems.PARTICLE_SPARKTICLE))
                .addInventoryRequirement(new ItemStack(ModItems.PLATE_ARMOR_FAU.get(), 6))
                .save(writer, anvilId("particle", "craft", "plate_armor_dnt"));

        registerInventoryRecipe(writer, "steel", "1coil_copper_torus",
                AnvilTier.STEEL,
                stack(ModItems.COIL_COPPER_TORUS),
                stack(ModItems.COIL_COPPER, 2 ));

        registerInventoryRecipe(writer, "steel", "2coil_gold_torus",
                AnvilTier.STEEL,
                stack(ModItems.COIL_GOLD_TORUS),
                stack(ModItems.COIL_GOLD, 2 ));

        registerInventoryRecipe(writer, "steel", "3coil_alloy_torus",
                AnvilTier.STEEL,
                stack(ModItems.COIL_ADVANCED_ALLOY_TORUS),
                stack(ModItems.COIL_ADVANCED_ALLOY, 2 ));

        registerInventoryRecipe(writer, "steel", "4coil_tungsten_torus",
                AnvilTier.STEEL,
                stack(ModItems.COIL_MAGNETIZED_TUNGSTEN_TORUS),
                stack(ModItems.COIL_MAGNETIZED_TUNGSTEN, 2 ));

        registerInventoryRecipe(writer, "steel", "5silicon",
                AnvilTier.STEEL,
                stack(ModItems.SILICON_CIRCUIT),
                stack(ModItems.BILLET_SILICON, 1 ));

        registerInventoryRecipe(writer, "steel", "6motor",
                AnvilTier.STEEL,
                stack(ModItems.MOTOR),
                stack(ModItems.COIL_COPPER, 1 ),
                stack(ModItems.PLATE_IRON, 2 ),
                stack(ModItems.COIL_COPPER_TORUS, 1 ));

        registerInventoryRecipe(writer, "iron", "7blast_furnace",
                AnvilTier.IRON,
                stack(ModBlocks.BLAST_FURNACE),
                stack(ModItems.PLATE_COPPER, 4),
                stack(Items.STONE_BRICKS, 4 ),
                stack(ModItems.FIREBRICK, 4 ));

        registerInventoryRecipe(writer, "steel", "7crucible",
                AnvilTier.STEEL,
                stack(ModBlocks.CRUCIBLE),
                stack(ModItems.FIREBRICK, 20),
                stack(Items.COPPER_INGOT, 8),
                stack(ModItems.PLATE_STEEL, 8));

        registerInventoryRecipe(writer, "steel", "8advanced_assemble_machine",
                AnvilTier.STEEL,
                stack(ModBlocks.ADVANCED_ASSEMBLY_MACHINE),
                stack(ModItems.PLATE_COPPER, 4),
                stack(ModItems.getIngot(ModIngots.STEEL).get(), 8),
                stack(ModItems.MOTOR, 2 ),
                stack(ModItems.VACUUM_TUBE, 4 ));

        registerInventoryRecipe(writer, "steel", "9arc_welder",
                AnvilTier.STEEL,
                stack(ModBlocks.ARC_WELDER),
                stack(ModItems.PLATE_CAST_STEEL, 4),
                stack(ModItems.getIngot(ModIngots.TUNGSTEN).get(), 8),
                stack(ModItems.BOLT_STEEL, 16),
                stack(ModBlocks.getIngotBlock(ModIngots.STEEL).get(), 2),
                stack(ModItems.WIRE_COPPER, 32));

    }

    private static void registerDisassemblyRecipes(Consumer<FinishedRecipe> writer) {

        registerDisassemblyRecipe(writer, "steel", "crt_breakdown1",
                AnvilTier.STEEL,
                stack(ModBlocks.CRT_BROKEN),
                stack(ModItems.PLATE_STEEL, 4),
                builder -> builder.addOutput(stack(ModItems.PLATE_LEAD), 1.0F)
                        .addOutput(stack(ModItems.CAPACITOR_BOARD), 0.4F)
                        .addOutput(stack(ModItems.PCB), 1F)
                        .addOutput(stack(ModItems.ANALOG_CIRCUIT), 0.4F)
                        .addOutput(stack(ModItems.CAPACITOR_BOARD), 0.4F)
                        .addOutput(stack(ModItems.MICROCHIP), 0.5F));

        registerDisassemblyRecipe(writer, "steel", "crt_breakdown2",
                AnvilTier.STEEL,
                stack(ModBlocks.CRT_BSOD),
                stack(ModItems.PLATE_STEEL, 4),
                builder -> builder.addOutput(stack(ModItems.PLATE_LEAD), 1.0F)
                        .addOutput(stack(ModItems.CAPACITOR_BOARD), 0.4F)
                        .addOutput(stack(ModItems.PCB), 1F)
                        .addOutput(stack(ModItems.ANALOG_CIRCUIT), 0.4F)
                        .addOutput(stack(ModItems.CAPACITOR_BOARD), 0.4F)
                        .addOutput(stack(ModItems.MICROCHIP), 0.5F));

        registerDisassemblyRecipe(writer, "steel", "crt_breakdown3",
                AnvilTier.STEEL,
                stack(ModBlocks.CRT_CLEAN),
                stack(ModItems.PLATE_STEEL, 4),
                builder -> builder.addOutput(stack(ModItems.PLATE_LEAD), 1.0F)
                        .addOutput(stack(ModItems.CAPACITOR_BOARD), 0.4F)
                        .addOutput(stack(ModItems.PCB), 1F)
                        .addOutput(stack(ModItems.ANALOG_CIRCUIT), 0.4F)
                        .addOutput(stack(ModItems.CAPACITOR_BOARD), 0.4F)
                        .addOutput(stack(ModItems.MICROCHIP), 0.5F));

        registerDisassemblyRecipe(writer, "steel", "tape_breakdown",
                AnvilTier.STEEL,
                stack(ModBlocks.TAPE_RECORDER),
                stack(ModItems.PLATE_STEEL, 4),
                builder -> builder.addOutput(stack(ModItems.PLATE_LEAD), 1.0F)
                        .addOutput(stack(ModItems.WIRE_RED_COPPER), 0.5F)
                        .addOutput(stack(ModItems.VACUUM_TUBE), 0.5F)
                        .addOutput(stack(ModItems.MICROCHIP), 0.1F));

        registerDisassemblyRecipe(writer, "iron", "cabinet_breakdown",
                AnvilTier.IRON,
                stack(ModBlocks.FILE_CABINET),
                stack(ModItems.PLATE_STEEL, 2),
                builder -> builder.addOutput(stack(ModItems.DUST), 1.0F)
                        .addOutput(stack(ModItems.PLATE_STEEL), 0.5F)
                        .addOutput(stack(ModItems.PLATE_STEEL), 0.5F)
                        .addOutput(stack(ModItems.INSULATOR), 0.25F)
                        .addOutput(stack(ModItems.INSULATOR), 0.25F)
                        .addOutput(stack(ModItems.SCRAP), 1F));

        registerDisassemblyRecipe(writer, "steel", "toaster_breakdown",
                AnvilTier.STEEL,
                stack(ModBlocks.TOASTER),
                stack(ModItems.PLATE_STEEL, 2),
                builder -> builder
                        .addOutput(stack(ModItems.FAT_MAN_CORE), 0.001F));

        registerDisassemblyRecipe(writer, "steel", "freaky_breakdown",
                AnvilTier.STEEL,
                stack(ModBlocks.FREAKY_ALIEN_BLOCK),
                stack(ModItems.CANNED_JIZZ, 1),
                builder -> builder
                        .addOutput(stack(ModItems.CANNED_ASBESTOS), 0.5F));

    }

    /**
     * Регистрирует рецепт объединения (Combine Recipe).
     *
     * @param writer      Потребитель рецептов
     * @param tierFolder  Папка тира (iron, steel...)
     * @param name        Имя рецепта
     * @param inputA      Первый входной слот
     * @param inputB      Второй входной слот
     * @param output      Результат
     * @param tier        Минимальный тир наковальни
     */
    private static void registerCombineRecipe(Consumer<FinishedRecipe> writer, String tierFolder, String name,
                                                ItemStack inputA, ItemStack inputB, ItemStack output,
                                                AnvilTier tier) {
        // Вызываем перегруженный метод без дополнительных настроек
        registerCombineRecipe(writer, tierFolder, name, inputA, inputB, output, tier, builder -> {});
    }

    /**
     * Регистрирует рецепт объединения с дополнительными настройками (например, сохранение предметов).
     */
    private static void registerCombineRecipe(Consumer<FinishedRecipe> writer, String tierFolder, String name,
                                                ItemStack inputA, ItemStack inputB, ItemStack output,
                                                AnvilTier tier, Consumer<AnvilRecipeBuilder> settings) {
        AnvilRecipeBuilder builder = AnvilRecipeBuilder.anvilRecipe(inputA, inputB, output, tier)
                .withOverlay(AnvilRecipe.OverlayType.SMITHING);
        
        // Применяем пользовательские настройки (здесь можно вызвать .keepInputA() и т.д.)
        settings.accept(builder);

        builder.save(writer, anvilId(tierFolder, "combine", name));
    }

    private static void registerInventoryRecipe(Consumer<FinishedRecipe> writer, String tierFolder, String name,
                                                AnvilTier tier, ItemStack output, ItemStack... requirements) {
        AnvilRecipeBuilder builder = AnvilRecipeBuilder.anvilRecipe(ItemStack.EMPTY, ItemStack.EMPTY, output, tier)
                .withOverlay(AnvilRecipe.OverlayType.CONSTRUCTION);
        for (ItemStack stack : requirements) {
            builder.addInventoryRequirement(stack);
        }
        builder.save(writer, anvilId(tierFolder, "craft", name));
    }

    private static void registerDisassemblyRecipe(Consumer<FinishedRecipe> writer, String tierFolder, String name,
                                                  AnvilTier tier, ItemStack dismantled, ItemStack primaryOutput,
                                                  Consumer<AnvilRecipeBuilder> outputs) {
        AnvilRecipeBuilder builder = AnvilRecipeBuilder.anvilRecipe(ItemStack.EMPTY, ItemStack.EMPTY, primaryOutput, tier)
                .withOverlay(AnvilRecipe.OverlayType.RECYCLING)
                .addInventoryRequirement(dismantled)
                .clearOutputs()
                .addOutput(primaryOutput, 1.0F);
        outputs.accept(builder);
        builder.save(writer, anvilId(tierFolder, "disassemble", name));
    }

    private static ResourceLocation anvilId(String tierFolder, String category, String name) {
        //? if fabric && < 1.21.1 {
        /*return new ResourceLocation(RefStrings.MODID,
                "anvil/" + tierFolder + "/" + category + "_" + name);
        *///?} else {
                return ResourceLocation.fromNamespaceAndPath(RefStrings.MODID,
                "anvil/" + tierFolder + "/" + category + "_" + name);
        //?}

    }

    private static ItemStack stack(Object obj, int count) {
        if (obj instanceof RegistrySupplier<?>) {
            Object val = ((RegistrySupplier<?>) obj).get();
            if (val instanceof Item) {
                return new ItemStack((Item) val, count);
            } else if (val instanceof Block) {
                return new ItemStack(((Block) val).asItem(), count);
            }
        } else if (obj instanceof RegistrySupplier<?>) {
            Object val = ((RegistrySupplier<?>) obj).get();
            if (val instanceof Item) {
                return new ItemStack((Item) val, count);
            } else if (val instanceof Block) {
                return new ItemStack(((Block) val).asItem(), count);
            }
        } else if (obj instanceof Item) {
            return new ItemStack((Item) obj, count);
        } else if (obj instanceof Block) {
            return new ItemStack(((Block) obj).asItem(), count);
        }
        throw new IllegalArgumentException("Unsupported object for stack: " + obj);
    }

    private static ItemStack stack(Object obj) {
        return stack(obj, 1);
    }
}
//?}
