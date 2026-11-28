//? if forge {
package com.hbm_m.compat.projecte;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.hbm_m.blockentity.machines.MachineCrystallizerBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.recipe.CrystallizerRecipes;
import dev.architectury.fluid.FluidStack;
import java.util.HashMap;
import java.util.HashSet;
import moze_intel.projecte.api.mapper.EMCMapper;
import moze_intel.projecte.api.mapper.IEMCMapper;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;

/** Map only real, deterministic Acidizer material invoices, never guessed values for ores or crystals. */
@EMCMapper(requiredMods = {"hbm_m", "projecte"})
public final class HbmAcidizerEMCMapper implements IEMCMapper<NormalizedSimpleStack, Long> {
    @Override public String getName() { return "HBMModernizedAcidizer"; }
    @Override public String getDescription() { return "Maps exact deterministic Ore Acidizer material and fluid costs."; }
    @Override public boolean isAvailable() { return true; }

    @Override
    public void addMappings(IMappingCollector<NormalizedSimpleStack, Long> mapper, CommentedFileConfig config,
            ReloadableServerResources resources, RegistryAccess registries, ResourceManager manager) {
        if (ModClothConfig.get().projectEPolicy == ModClothConfig.ProjectEPolicy.OFF) return;
        for (var recipe : CrystallizerRecipes.getAll()) {
            // EFFECT upgrades can retain the material on probabilistic rows.
            // Do not turn a chance into an EMC conversion for that output.
            if (recipe.getProductivity() != 0f) continue;
            var output = recipe.getOutput();
            if (output.isEmpty() || output.hasTag() || output.getCount() > output.getMaxStackSize()
                    || !RefStrings.MODID.equals(BuiltInRegistries.ITEM.getKey(output.getItem()).getNamespace())
                    || HbmMachineRecipeMapper.isExcluded(output)) continue;
            var acid = recipe.getAcid();
            if (acid != null && (acid.isEmpty() || acid.getFluid() == Fluids.EMPTY
                    || acid.getAmount() > MachineCrystallizerBlockEntity.TANK_CAPACITY)) continue;

            var seen = new HashSet<NormalizedSimpleStack>();
            for (var input : recipe.getInput().getItems()) {
                if (input.isEmpty() || input.is(Items.BARRIER) || input.hasTag() || input.isDamageableItem()
                        || recipe.getInputCount() > input.getMaxStackSize() || HbmMachineRecipeMapper.isExcluded(input)) continue;
                // Tags may acquire overlapping members after a datapack or mod
                // changes them. Price only the row the controller would select.
                if (CrystallizerRecipes.findRecipe(input, acid == null ? FluidStack.empty() : acid) != recipe) continue;
                var source = NSSItem.createItem(input.copyWithCount(1));
                if (!seen.add(source)) continue;
                var invoice = new HashMap<NormalizedSimpleStack, Integer>();
                invoice.put(source, recipe.getInputCount());
                if (acid != null) HbmMachineRecipeMapper.addFluid(invoice,
                        BuiltInRegistries.FLUID.getKey(acid.getFluid()), recipe.getAcidAmount());
                mapper.addConversion(output.getCount(), NSSItem.createItem(output.copyWithCount(1)), invoice);
            }
        }
    }
}
//?}
