//? if forge {
package com.hbm_m.compat.projecte;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.recipe.ArcFurnaceRecipe;
import com.hbm_m.recipe.AnvilRecipe;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.BlastFurnaceRecipe;
import com.hbm_m.recipe.CentrifugeRecipe;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.CombinationOvenRecipe;
import com.hbm_m.recipe.PressRecipe;
import com.hbm_m.recipe.RBMKIrradiationRecipe;
import com.hbm_m.recipe.ShredderRecipe;
import java.util.Collection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager;
import moze_intel.projecte.api.mapper.recipe.IRecipeTypeMapper;
import moze_intel.projecte.api.mapper.recipe.RecipeTypeMapper;
import moze_intel.projecte.api.nss.NSSFluid;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Tuple;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * ProjectE recipe mapper for deterministic HBM machine recipes.
 *
 * <p>Deterministic multi-output recipes divide the input value across every
 * produced unit. Probabilistic outputs are deliberately omitted: treating a
 * chance as a guaranteed conversion can create an EMC-positive loop. ProjectE
 * discovers this class through its public annotation scanner.
 */
@RecipeTypeMapper(requiredMods = {"hbm_m", "projecte"})
public final class HbmMachineRecipeMapper implements IRecipeTypeMapper {

    private static final TagKey<Item> NO_EMC = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "projecte_no_emc"));
    private static final TagKey<Item> PERMISSIVE_ONLY = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "projecte_permissive_emc"));

    @Override
    public String getName() {
        return "HBMModernizedMachineRecipes";
    }

    @Override
    public String getDescription() {
        return "Adds safe deterministic HBM Modernized machine conversions.";
    }

    @Override
    public boolean isAvailable() {
        // ProjectE persists this dependency default in mapping.toml. HBM
        // policy belongs to the callbacks below, not a sticky enable flag.
        return true;
    }

    @Override
    public boolean canHandle(RecipeType<?> type) {
        if (ModClothConfig.get().projectEPolicy == ModClothConfig.ProjectEPolicy.OFF) return false;
        return type == AssemblerRecipe.Type.INSTANCE
                || type == PressRecipe.Type.INSTANCE
                || type == ArcFurnaceRecipe.Type.INSTANCE
                || type == BlastFurnaceRecipe.Type.INSTANCE
                || type == ShredderRecipe.Type.INSTANCE
                || type == CombinationOvenRecipe.Type.INSTANCE
                || type == ChemicalPlantRecipe.Type.INSTANCE
                || type == CentrifugeRecipe.Type.INSTANCE
                || type == AnvilRecipe.Type.INSTANCE
                || type == com.hbm_m.recipe.PurexRecipe.Type.INSTANCE
                    && ModClothConfig.get().projectEPolicy == ModClothConfig.ProjectEPolicy.PERMISSIVE
                || type == RBMKIrradiationRecipe.Type.INSTANCE
                    && ModClothConfig.get().projectEPolicy == ModClothConfig.ProjectEPolicy.PERMISSIVE;
    }

    @Override
    public boolean handleRecipe(IMappingCollector<NormalizedSimpleStack, Long> mapper,
                                Recipe<?> recipe,
                                RegistryAccess registryAccess,
                                INSSFakeGroupManager fakeGroupManager) {
        if (ModClothConfig.get().projectEPolicy == ModClothConfig.ProjectEPolicy.OFF) return true;
        if (recipe instanceof com.hbm_m.recipe.PurexRecipe purex) {
            if (ModClothConfig.get().projectEPolicy != ModClothConfig.ProjectEPolicy.PERMISSIVE) return true;
            Map<NormalizedSimpleStack, Integer> inputs = new HashMap<>();
            for (var input : purex.getItemInputs())
                if (!addCountedIngredient(mapper, fakeGroupManager, inputs, input.ingredient(), input.count())) return true;
            for (var input : purex.getFluidInputs()) addFluid(inputs, input.fluidId(), input.amount());
            if (!inputs.isEmpty()) addDeterministicOutputs(mapper, inputs, purex.getItemOutputs(), purex.getFluidOutputs());
            return true;
        }
        if (recipe instanceof RBMKIrradiationRecipe irradiation) {
            // Only the real, deterministic item transformation is mapped.
            // Time-dependent source fuel and fluid irradiation EMC are not
            // reinterpreted by this integration.
            ItemStack output = irradiation.output();
            if (ModClothConfig.get().projectEPolicy != ModClothConfig.ProjectEPolicy.PERMISSIVE
                    || output.isEmpty() || output.hasTag() || !irradiation.fluid().isEmpty()
                    || !RefStrings.MODID.equals(BuiltInRegistries.ITEM.getKey(output.getItem()).getNamespace())
                    || isExcluded(output)) return true;
            Map<NormalizedSimpleStack, Integer> inputs = new HashMap<>();
            if (addCountedIngredient(mapper, fakeGroupManager, inputs, irradiation.input(), 1) && !inputs.isEmpty())
                mapper.addConversion(output.getCount(), NSSItem.createItem(output), inputs);
            return true;
        }
        if (recipe instanceof ChemicalPlantRecipe chemical) {
            return handleChemicalPlant(mapper, chemical, fakeGroupManager);
        }
        if (recipe instanceof CentrifugeRecipe centrifuge) {
            return handleCentrifuge(mapper, centrifuge, fakeGroupManager);
        }
        if (recipe instanceof AnvilRecipe anvil) {
            return handleAnvil(mapper, anvil,fakeGroupManager);
        }
        if(recipe instanceof CombinationOvenRecipe oven && handlesWoodAcquisition(mapper,oven,fakeGroupManager))return true;
        if(recipe instanceof CombinationOvenRecipe oven && handlesCoalAcquisition(mapper,oven,fakeGroupManager))return true;
        if(recipe instanceof CombinationOvenRecipe oven && handleOptionalCombinationOutputs(mapper,oven,fakeGroupManager))return true;

        ItemStack output = recipe.getResultItem(registryAccess);
        if (output.isEmpty() || output.hasTag() || isExcluded(output)) return true;

        Map<NormalizedSimpleStack, Integer> inputs = new HashMap<>();
        if (!addItemIngredients(mapper, fakeGroupManager, inputs, ingredientsFor(recipe))) return true;

        if (recipe instanceof ArcFurnaceRecipe arc) {
            addFluid(inputs, arc.getFluidId1(), arc.getFluidAmount1());
            addFluid(inputs, arc.getFluidId2(), arc.getFluidAmount2());
        } else if (recipe instanceof CombinationOvenRecipe oven) {
            addFluid(inputs, oven.getFluidId(), oven.getFluidAmount());
            if(oven.hasFluidOutput())inputs.merge(NSSFluid.createFluid(oven.getFluidOutputId()),-oven.getFluidOutputAmount(),Math::addExact);
        }

        if (inputs.isEmpty()) return true;
        mapper.addConversion(Math.max(1, output.getCount()), NSSItem.createItem(output), inputs);
        return true;
    }

    /** Missing outputs are not AIR or a free fluid. Reserve already-valued
     * solids rather than pricing each coproduct from the complete feed bill.
     * In particular source cane2sugar / wood-briquette charcoal can exceed
     * fixed vanilla prices: an infeasible residual must stay unresolved, not
     * be hidden by repricing vanilla or anchoring a finished HBM product. */
    private static boolean handleOptionalCombinationOutputs(IMappingCollector<NormalizedSimpleStack,Long> mapper,
            CombinationOvenRecipe recipe,INSSFakeGroupManager groups){
        if(!recipe.isThermal())return false;
        // Wood's fixed vanilla charcoal value can exhaust the complete feed
        // invoice. ProjectE then represents its infeasible oil residual as
        // zero. Wood tar inherits it directly; ANY_TAR -> bitumen -> crude tar
        // carries the same zero. Independently inferring already-priced coke
        // from those residues would erase its legitimate primary-source value.
        // Keep both physical source recipes, but do not invent this EMC edge,
        // a finished-product anchor, or a new vanilla price to hide the conflict.
        if(recipe.getId().getNamespace().equals(RefStrings.MODID)&&Set.of(
                "combination_oven/wood_tar","combination_oven/crude_tar").contains(recipe.getId().getPath()))return true;
        boolean reserveSolid=recipe.getId().getNamespace().equals(RefStrings.MODID)&&Set.of(
                "combination_oven/coal_briquette","combination_oven/lignite_briquette",
                "combination_oven/wood_briquette","combination_oven/sugar_cane").contains(recipe.getId().getPath());
        if(recipe.hasItemOutput()&&!reserveSolid)return false;
        if(!recipe.hasFluidOutput())return true;
        var choices=recipe.getInput().getItems();if(choices.length==0||choices.length>256)return true;
        for(var choice:choices)if(choice.isEmpty()||choice.hasTag()||choice.getMaxDamage()!=0||isExcluded(choice))return true;
        var bill=new HashMap<NormalizedSimpleStack,Integer>();
        if(!addCountedIngredient(mapper,groups,bill,recipe.getInput(),recipe.getInputCount())||bill.isEmpty())return true;
        if(reserveSolid){
            var output=recipe.getOutput();if(output.isEmpty()||output.hasTag()||isExcluded(output))return true;
            bill.merge(NSSItem.createItem(output.copyWithCount(1)),-output.getCount(),Math::addExact);
        }
        mapper.addConversion(recipe.getFluidOutputAmount(),NSSFluid.createFluid(recipe.getFluidOutputId()),bill);
        return true;
    }

    private static boolean handleChemicalPlant(IMappingCollector<NormalizedSimpleStack, Long> mapper,
                                               ChemicalPlantRecipe recipe,
                                               INSSFakeGroupManager fakeGroupManager) {
        boolean balefire=recipe.getId().equals(ResourceLocation.fromNamespaceAndPath("hbm_m","chemplant/chem_balefire"));
        if(balefire&&ModClothConfig.get().projectEPolicy!=ModClothConfig.ProjectEPolicy.PERMISSIVE)return true;
        // UF6 is part of a coupled isotope/coproduct process. An independently
        // rounded per-mB price cannot conserve its fixed-value item remainders.
        // The actual source + two-stage MEU route is mapped atomically instead.
        if (recipe.getFluidOutputs().stream().anyMatch(output -> output.getFluid() == com.hbm_m.inventory.fluid.ModFluids.UF6.getSource())) return true;
        Map<NormalizedSimpleStack, Integer> inputs = new HashMap<>();
        for (ChemicalPlantRecipe.CountedIngredient counted : recipe.getItemInputs()) {
            if (!addCountedIngredient(mapper, fakeGroupManager, inputs,
                    counted.ingredient(), counted.count())) {
                return true;
            }
        }
        for (ChemicalPlantRecipe.FluidIngredient fluid : recipe.getFluidInputs()) {
            addFluid(inputs, fluid.fluidId(), fluid.amount());
        }
        if (inputs.isEmpty()) return true;
        if(balefire){
            // The source shard is four powders; this recipe returns one.
            // Preserve that real partial material refund before pricing fluid,
            // rather than independently devaluing/crediting both coproducts.
            var solids=recipe.getItemOutputs();var fluids=recipe.getFluidOutputs();
            if(solids.size()!=1||fluids.size()!=1)return true;
            var powder=solids.get(0);var fluid=fluids.get(0);
            if(!powder.is(com.hbm_m.item.ModItems.POWDER_BALEFIRE.get())||powder.hasTag()||isExcluded(powder)
                    ||fluid.isEmpty()||fluid.getAmount()>Integer.MAX_VALUE||fluid.getFluid()!=com.hbm_m.inventory.fluid.ModFluids.BALEFIRE.getSource())return true;
            var reserved=new HashMap<NormalizedSimpleStack,Integer>(inputs);
            reserved.merge(NSSItem.createItem(powder.copyWithCount(1)),-powder.getCount(),Math::addExact);
            mapper.addConversion((int)fluid.getAmount(),NSSFluid.createFluid(fluid.getFluid()),reserved);
            return true;
        }
        if(recipe.getId().equals(ResourceLocation.fromNamespaceAndPath("hbm_m","chemplant/chem_tarsand"))){
            // Sand already has a vanilla value. Reserve the actual solid
            // coproduct before pricing bitumen; a shared item/fluid unit pool
            // would overspend cheap feeds when vanilla sand cannot be lowered.
            var solids=recipe.getItemOutputs();var fluids=recipe.getFluidOutputs();
            if(solids.size()!=1||fluids.size()!=1)return true;
            var sand=solids.iterator().next();var bitumen=fluids.iterator().next();
            if(!sand.is(net.minecraft.world.item.Items.SAND)||sand.hasTag()||sand.getCount()<1||bitumen.isEmpty()
                    ||bitumen.getFluid()!=com.hbm_m.inventory.fluid.ModFluids.BITUMEN.getSource()
                    ||bitumen.getAmount()>Integer.MAX_VALUE)return true;
            var reserved=new HashMap<NormalizedSimpleStack,Integer>(inputs);
            reserved.merge(NSSItem.createItem(sand.copyWithCount(1)),-sand.getCount(),Math::addExact);
            mapper.addConversion((int)bitumen.getAmount(),NSSFluid.createFluid(bitumen.getFluid()),reserved);
            return true;
        }
        addDeterministicOutputs(mapper, inputs, recipe.getItemOutputs(), recipe.getFluidOutputs());
        return true;
    }

    private static boolean handlesCoalAcquisition(IMappingCollector<NormalizedSimpleStack,Long> mapper,
            CombinationOvenRecipe recipe,INSSFakeGroupManager groups){
        var key=recipe.getId();
        if(!RefStrings.MODID.equals(key.getNamespace()))return false;
        boolean coal=Set.of("combination_oven/coal_coke","combination_oven/coal_dust_coke").contains(key.getPath());
        boolean lignite=Set.of("combination_oven/lignite_coke","combination_oven/lignite_dust_coke").contains(key.getPath());
        if(!coal&&!lignite)return false;
        var output=recipe.getOutput();
        if(!recipe.isPyrolysis()||recipe.getFluidOutput()!=com.hbm_m.inventory.fluid.ModFluids.COALCREOSOTE.getSource()
                ||!output.is(coal?com.hbm_m.item.ModItems.COAL_COKE.get():com.hbm_m.item.ModItems.LIGNITE_COKE.get())
                ||output.hasTag()||isExcluded(output)||recipe.getFluidOutputAmount()<=0)return true;
        var choices=recipe.getInput().getItems();
        if(choices.length==0||choices.length>256)return true;
        for(var choice:choices)if(choice.isEmpty()||choice.hasTag()||choice.getMaxDamage()!=0||isExcluded(choice))return true;
        var bill=new HashMap<NormalizedSimpleStack,Integer>();
        if(!addCountedIngredient(mapper,groups,bill,recipe.getInput(),recipe.getInputCount())||bill.isEmpty())return true;
        // These are both newly restored products. Reserving unpriced creosote
        // negatively would deadlock the first coke price, while pricing each
        // product from the full feed invoice would duplicate material value.
        int units=Math.addExact(output.getCount(),recipe.getFluidOutputAmount());
        mapper.addConversion(units,NSSItem.createItem(output.copyWithCount(1)),new HashMap<>(bill));
        mapper.addConversion(units,NSSFluid.createFluid(recipe.getFluidOutput()),new HashMap<>(bill));
        return true;
    }

    private static boolean handlesWoodAcquisition(IMappingCollector<NormalizedSimpleStack,Long> mapper,
            CombinationOvenRecipe recipe,INSSFakeGroupManager groups){
        boolean log=recipe.getId().equals(ResourceLocation.fromNamespaceAndPath("hbm_m","combination_oven/log_pyrolysis"));
        boolean sapling=recipe.getId().equals(ResourceLocation.fromNamespaceAndPath("hbm_m","combination_oven/sapling_pyrolysis"));
        if(!log&&!sapling)return false;
        var output=recipe.getOutput();
        if(!recipe.isPyrolysis()||recipe.getFluidOutput()!=com.hbm_m.inventory.fluid.ModFluids.WOODOIL.getSource()
                ||output.isEmpty()||output.hasTag()||recipe.getFluidOutputAmount()<=0)return true;
        var bill=new HashMap<NormalizedSimpleStack,Integer>();
        if(!addCountedIngredient(mapper,groups,bill,recipe.getInput(),recipe.getInputCount())||bill.isEmpty())return true;
        if(log){
            if(!output.is(net.minecraft.world.item.Items.CHARCOAL))return true;
            // Charcoal already has a vanilla price; never overwrite it or
            // give wood oil a second copy of the same log's entire value.
            bill.merge(NSSItem.createItem(output.copyWithCount(1)),-output.getCount(),Math::addExact);
            mapper.addConversion(recipe.getFluidOutputAmount(),NSSFluid.createFluid(recipe.getFluidOutput()),bill);
        }else{
            if(!output.is(com.hbm_m.item.ModItems.WOOD_ASH_POWDER.get())||isExcluded(output))return true;
            int total=Math.addExact(output.getCount(),recipe.getFluidOutputAmount());
            mapper.addConversion(total,NSSItem.createItem(output.copyWithCount(1)),new HashMap<>(bill));
            mapper.addConversion(total,NSSFluid.createFluid(recipe.getFluidOutput()),new HashMap<>(bill));
        }
        return true;
    }

    private static boolean handleCentrifuge(IMappingCollector<NormalizedSimpleStack, Long> mapper,
                                            CentrifugeRecipe recipe,
                                            INSSFakeGroupManager fakeGroupManager) {
        Map<NormalizedSimpleStack, Integer> inputs = new HashMap<>();
        if (!addCountedIngredient(mapper, fakeGroupManager, inputs, recipe.getInput(), 1)
                || inputs.isEmpty()) {
            return true;
        }
        addDeterministicOutputs(mapper, inputs, List.of(recipe.getOutputs()), List.of());
        return true;
    }

    private static boolean handleAnvil(IMappingCollector<NormalizedSimpleStack, Long> mapper,
                                       AnvilRecipe recipe,INSSFakeGroupManager groups) {
        // A chance output cannot be represented as a guaranteed ProjectE conversion.
        for (AnvilRecipe.ResultEntry output : recipe.getOutputs()) {
            if (Float.compare(output.chance(), 1.0F) != 0) return true;
        }

        Map<NormalizedSimpleStack, Integer> inputs = new HashMap<>();
        if (recipe.consumesA() && !addExactInput(inputs, recipe.getInputA())) return true;
        if (recipe.consumesB() && !addExactInput(inputs, recipe.getInputB())) return true;
        for (var required : recipe.getInventoryRequirements()) {
            var exact=required.exactStack();
            if(!exact.isEmpty()){if(!addExactInput(inputs,exact))return true;}
            else if(!addCountedIngredient(mapper,groups,inputs,required.ingredient(),required.count()))return true;
        }
        if (inputs.isEmpty()) return true;

        List<ItemStack> outputs = recipe.getOutputs().stream()
                .map(entry -> entry.stack().copy())
                .toList();
        addDeterministicOutputs(mapper, inputs, outputs, List.of());
        return true;
    }

    private static void addDeterministicOutputs(IMappingCollector<NormalizedSimpleStack, Long> mapper,
                                                Map<NormalizedSimpleStack, Integer> inputs,
                                                Collection<ItemStack> itemOutputs,
                                                Collection<dev.architectury.fluid.FluidStack> fluidOutputs) {
        long producedUnits = 0L;
        for (ItemStack output : itemOutputs) {
            if (output != null && !output.isEmpty()) producedUnits += Math.max(1, output.getCount());
        }
        for (dev.architectury.fluid.FluidStack output : fluidOutputs) {
            if (output != null && !output.isEmpty()) producedUnits += Math.max(1L, output.getAmount());
        }
        if (producedUnits <= 0L) return;

        // ProjectE's count is an int. HBM recipe fluid amounts are bounded well below this.
        int divisor = (int) Math.min(Integer.MAX_VALUE, producedUnits);
        Set<NormalizedSimpleStack> mapped = new HashSet<>();
        for (ItemStack output : itemOutputs) {
            if (output == null || output.isEmpty() || output.hasTag() || isExcluded(output)) continue;
            NormalizedSimpleStack nss = NSSItem.createItem(output);
            if (mapped.add(nss)) mapper.addConversion(divisor, nss, inputs);
        }
        for (dev.architectury.fluid.FluidStack output : fluidOutputs) {
            if (output == null || output.isEmpty()) continue;
            ResourceLocation fluidId = BuiltInRegistries.FLUID.getKey(output.getFluid());
            if (fluidId == null) continue;
            NormalizedSimpleStack nss = NSSFluid.createFluid(canonicalFluidId(fluidId));
            if (mapped.add(nss)) mapper.addConversion(divisor, nss, inputs);
        }
    }

    static boolean isExcluded(ItemStack output) {
        if (output.is(NO_EMC)) return true;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(output.getItem());
        String path = id == null ? "" : id.getPath();
        boolean permissive = ModClothConfig.get().projectEPolicy == ModClothConfig.ProjectEPolicy.PERMISSIVE;
        boolean permissiveOutput = output.is(PERMISSIVE_ONLY);
        if (containsAny(path, "nuke", "bomb", "missile", "warhead", "grenade", "ammo_",
                "detonator", "igniter", "template", "battery", "creative")
                && !(permissive && permissiveOutput)) {
            return true;
        }
        if (ModClothConfig.get().projectEPolicy == ModClothConfig.ProjectEPolicy.BALANCED) {
            return output.is(PERMISSIVE_ONLY) || containsAny(path, "fuel", "waste", "depleted",
                    "plutonium", "polonium", "americium", "neptunium", "schrab", "euphemium",
                    "solinium", "balefire", "antimatter", "antischrab", "rbmk_");
        }
        return false;
    }

    private static boolean containsAny(String value, String... fragments) {
        for (String fragment : fragments) {
            if (value.contains(fragment)) return true;
        }
        return false;
    }

    private static Collection<Ingredient> ingredientsFor(Recipe<?> recipe) {
        if (recipe instanceof ArcFurnaceRecipe arc) {
            return repeated(arc.getInput(), arc.getInputCount());
        }
        if (recipe instanceof CombinationOvenRecipe oven) {
            return repeated(oven.getInput(), oven.getInputCount());
        }
        if (recipe instanceof PressRecipe press) {
            // Slot zero is the reusable stamp. Charging its EMC on every
            // operation makes all pressed plates and wires unresolved (and
            // would be incorrect even when the stamp itself has a value).
            List<Ingredient> inputs = press.getIngredients();
            return inputs.size() > 1 ? List.of(inputs.get(1)) : List.of();
        }
        if (recipe instanceof ShredderRecipe shredder) {
            return java.util.List.of(shredder.getInput());
        }
        return recipe.getIngredients();
    }

    private static Collection<Ingredient> repeated(Ingredient ingredient, int count) {
        ArrayList<Ingredient> result = new ArrayList<>(Math.max(0, count));
        for (int i = 0; i < Math.max(0, count); i++) result.add(ingredient);
        return result;
    }

    static boolean addItemIngredients(IMappingCollector<NormalizedSimpleStack, Long> mapper,
                                              INSSFakeGroupManager fakeGroupManager,
                                              Map<NormalizedSimpleStack, Integer> inputs,
                                              Collection<Ingredient> ingredients) {
        for (Ingredient ingredient : ingredients) {
            if (ingredient == null || ingredient.isEmpty()) continue;
            ItemStack[] matches;
            try {
                matches = ingredient.getItems();
            } catch (RuntimeException malformedIngredient) {
                return false;
            }
            Set<NormalizedSimpleStack> alternatives = new HashSet<>();
            for (ItemStack match : matches) {
                if (!match.isEmpty() && !match.hasTag()) alternatives.add(NSSItem.createItem(match));
            }
            if (alternatives.isEmpty()) return false;

            NormalizedSimpleStack input;
            if (alternatives.size() == 1) {
                input = alternatives.iterator().next();
            } else {
                Tuple<NormalizedSimpleStack, Boolean> group = fakeGroupManager.getOrCreateFakeGroup(alternatives);
                input = group.getA();
                if (group.getB()) {
                    for (NormalizedSimpleStack alternative : alternatives) {
                        // ProjectE's 1.20.1 collector probes the supplied map
                        // with containsKey(null). Java's Map.of implementation
                        // throws for that probe, so pass a null-tolerant map.
                        Map<NormalizedSimpleStack, Integer> alternativeInput = new HashMap<>();
                        alternativeInput.put(alternative, 1);
                        mapper.addConversion(1, input, alternativeInput);
                    }
                }
            }
            inputs.merge(input, 1, Integer::sum);
        }
        return true;
    }

    static boolean addCountedIngredient(IMappingCollector<NormalizedSimpleStack, Long> mapper,
                                                INSSFakeGroupManager fakeGroupManager,
                                                Map<NormalizedSimpleStack, Integer> inputs,
                                                Ingredient ingredient, int count) {
        Map<NormalizedSimpleStack, Integer> one = new HashMap<>();
        if (!addItemIngredients(mapper, fakeGroupManager, one, List.of(ingredient)) || one.isEmpty()) {
            return false;
        }
        int safeCount = Math.max(1, count);
        one.forEach((input, amount) -> inputs.merge(input, amount * safeCount, Integer::sum));
        return true;
    }

    private static boolean addExactInput(Map<NormalizedSimpleStack, Integer> inputs, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return true;
        if (stack.hasTag()) return false;
        inputs.merge(NSSItem.createItem(stack), Math.max(1, stack.getCount()), Integer::sum);
        return true;
    }

    static void addFluid(Map<NormalizedSimpleStack, Integer> inputs,
                                 ResourceLocation fluidId, int amount) {
        if (fluidId != null && amount > 0) {
            inputs.merge(NSSFluid.createFluid(canonicalFluidId(fluidId)), amount, Integer::sum);
        }
    }

    private static ResourceLocation canonicalFluidId(ResourceLocation fluidId) {
        if (RefStrings.MODID.equals(fluidId.getNamespace())) {
            if ("water".equals(fluidId.getPath()) || "water_flowing".equals(fluidId.getPath())) {
                return ResourceLocation.fromNamespaceAndPath("minecraft", "water");
            }
            if ("lava".equals(fluidId.getPath()) || "lava_flowing".equals(fluidId.getPath())) {
                return ResourceLocation.fromNamespaceAndPath("minecraft", "lava");
            }
        }
        return fluidId;
    }
}
//?}
