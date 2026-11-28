package com.hbm_m.compat;

import com.hbm_m.main.MainRegistry;
import java.lang.reflect.Method;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fml.ModList;

/** Optional adapter to First Aid's healing path; never substitute a vanilla health-bar write for limb healing. */
public final class FirstAidHealing {
    private FirstAidHealing() {}

    public static boolean restoreLimbs(Player player) {
        return ModList.get().isLoaded("firstaid") && Adapter.restore(player);
    }

    private static final class Adapter {
        private record Methods(Method optionalModel, Method heal) {}
        private static Methods methods = resolve();

        private static Methods resolve() {
            try {
                Class<?> utils = Class.forName("ichttt.mods.firstaid.common.util.CommonUtils");
                Class<?> model = Class.forName("ichttt.mods.firstaid.api.damagesystem.AbstractPlayerDamageModel");
                return new Methods(utils.getMethod("getOptionalDamageModel", Player.class),
                        utils.getMethod("healPlayerByPercentage", double.class, model, Player.class));
            } catch (ReflectiveOperationException | LinkageError error) {
                MainRegistry.LOGGER.warn("First Aid limb healing API is not available; using the normal heal event", error);
                return null;
            }
        }

        private static boolean restore(Player player) {
            if (methods == null) return false;
            try {
                var model = ((LazyOptional<?>) methods.optionalModel().invoke(null, player)).orElse(null);
                if (model == null) return false;
                methods.heal().invoke(null, 1D, model, player);
                return true;
            } catch (ReflectiveOperationException | LinkageError error) {
                methods = null;
                MainRegistry.LOGGER.warn("First Aid limb healing failed; using the normal heal event", error);
                return false;
            }
        }
    }
}
