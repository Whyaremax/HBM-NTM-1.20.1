package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.IcfPelletItem;
import com.hbm_m.recipe.IcfFuel;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Actual optional ProjectE API values, not merely presence of a descriptive tag. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class IcfProjectEGameTests {
    private static long value(ItemStack stack)throws ReflectiveOperationException{
        var proxy=Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);
        return ((Number)Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue",ItemStack.class).invoke(proxy,stack)).longValue();
    }
    @GameTest(template="pwr_vessel",batch="icf_emc")
    public static void paidLaserPelletAndMachineStateCannotBeResetByTransmutation(GameTestHelper h)throws ReflectiveOperationException{
        var excluded=TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("hbm_m","projecte_no_emc"));
        var stacks=new java.util.ArrayList<ItemStack>();
        for(var block:List.of(ModBlocks.ICF,ModBlocks.STRUCT_ICF_CORE,ModBlocks.ICF_CONTROLLER,
                ModBlocks.MACHINE_ICF_PRESS,ModBlocks.PYROOVEN,ModBlocks.MIXER,ModBlocks.CHIMNEY_INDUSTRIAL,ModBlocks.ASHPIT,ModBlocks.COMBINATION_OVEN,ModBlocks.SOLIDIFIER,ModBlocks.CRACKING_TOWER,ModBlocks.CATALYTIC_REFORMER,ModBlocks.COKER,ModBlocks.VACUUM_DISTILL,ModBlocks.HYDROTREATER))stacks.add(new ItemStack(block.get()));
        stacks.add(new ItemStack(ModItems.BOLTGUN.get()));stacks.add(new ItemStack(ModItems.ICF_PELLET_DEPLETED.get()));
        stacks.add(IcfPelletItem.create(IcfFuel.DEUTERIUM,IcfFuel.TRITIUM,true));
        boolean api=Boolean.getBoolean("hbm_m.expectProjectE")&&ModClothConfig.get().projectEPolicy!=ModClothConfig.ProjectEPolicy.OFF;
        for(var stack:stacks){
            h.assertTrue(stack.is(excluded),"A state-bearing ICF/Pyro/Mixer item lacks explicit transmutation exclusion: "+stack);
            if(api)h.assertTrue(value(stack)==0,"Actual ProjectE mapped a paid machine/pellet: "+stack);
            var charged=stack.copy();charged.getOrCreateTag().putLong("retainedPaidState",100_000_000L);
            if(api)h.assertTrue(value(charged)==0,"Opaque paid NBT bypassed actual ProjectE exclusion: "+charged);
        }
        h.assertTrue(!new ItemStack(ModItems.ICF_PELLET_EMPTY.get()).is(excluded),"Ordinary empty lead/zirconium capsule was incorrectly treated as installed fuel");
        h.succeed();
    }
}
