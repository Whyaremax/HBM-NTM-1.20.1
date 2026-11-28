package com.hbm_m.compat;

import com.hbm_m.main.MainRegistry;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

/** Optional TaCZ API bridge. Read the server gun index per roll, including custom packs. */
public final class TaczCrateLoot {
    private static Api api;
    private static boolean incompatible;

    private TaczCrateLoot() {}

    public static ItemStack roll(RandomSource random) {
        if (incompatible || !ModList.get().isLoaded("tacz")) return ItemStack.EMPTY;
        try {
            if (api == null) api = Api.bind();
            var ids = new ArrayList<ResourceLocation>();
            if (api.guns.invoke(null) instanceof Set<?> guns) {
                for (var gun : guns)
                    if (gun instanceof Map.Entry<?, ?> entry && entry.getKey() instanceof ResourceLocation id) ids.add(id);
            }
            while (!ids.isEmpty()) {
                int index = random.nextInt(ids.size());
                var id = ids.get(index);
                var last = ids.remove(ids.size() - 1);
                if (index < ids.size()) ids.set(index, last);
                var builder = api.create.invoke(null);
                api.setId.invoke(builder, id);
                if (api.build.invoke(builder) instanceof ItemStack stack && !stack.isEmpty()) return stack;
            }
        } catch (ReflectiveOperationException | LinkageError exception) {
            incompatible = true;
            MainRegistry.LOGGER.warn("TaCZ crate integration is unavailable; using regular crate loot", exception);
        }
        return ItemStack.EMPTY;
    }

    private record Api(Method guns, Method create, Method setId, Method build) {
        private static Api bind() throws ReflectiveOperationException {
            var timeless = Class.forName("com.tacz.guns.api.TimelessAPI");
            var builder = Class.forName("com.tacz.guns.api.item.builder.GunItemBuilder");
            return new Api(timeless.getMethod("getAllCommonGunIndex"), builder.getMethod("create"),
                    builder.getMethod("setId", ResourceLocation.class), builder.getMethod("build"));
        }
    }
}
