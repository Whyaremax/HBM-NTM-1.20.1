package com.hbm_m.powerarmor;

import com.hbm_m.entity.projectile.NcrRocketEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.sound.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

public final class NcrRanged {
    private NcrRanged() {}

    public static boolean canFire(Player player) {
        return player != null && player.containerMenu == player.inventoryMenu
                && player.getMainHandItem().is(ModItems.GUN_PA_RANGED.get())
                && RemnantArmor.wearsChest(player, RemnantArmor.Suit.NCR_RANGER)
                && ModArmorFSB.hasFSBArmorIgnoreCharge(player);
    }

    /** Only input intent crosses the wire; ammunition, owner, origin and aim come from the server. */
    public static boolean fire(ServerPlayer player, boolean guided) {
        var controller = ModItems.GUN_PA_RANGED.get();
        if (!canFire(player) || player.getCooldowns().isOnCooldown(controller)) return false;
        player.getCooldowns().addCooldown(controller, 10);
        var inventory = player.getInventory();
        var level = player.serverLevel();
        for (var stack : inventory.items) {
            var ammo = NcrRocketAmmo.of(stack);
            if (ammo == null) continue;
            var projectile = NcrRocketEntity.create(player, ammo, guided);
            if (!level.addFreshEntity(projectile)) return false;
            stack.shrink(1);
            inventory.setChanged();
            level.playSound(null, player, ModSounds.NCR_ROCKET_LAUNCH.get(), SoundSource.PLAYERS, .5F,
                    .9F + player.getRandom().nextFloat() * .2F);
            return true;
        }
        level.playSound(null, player, ModSounds.NCR_ROCKET_DRY.get(), SoundSource.PLAYERS, 1F, 1F);
        return false;
    }
}
