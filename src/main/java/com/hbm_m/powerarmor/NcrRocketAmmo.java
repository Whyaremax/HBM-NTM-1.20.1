package com.hbm_m.powerarmor;

import com.hbm_m.item.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** The five original NCR controller cartridges. These are ordinary in-game projectiles. */
public enum NcrRocketAmmo {
    HE("he", 5, 0, 0),
    HEAT("heat", 3.5F, 0, 0),
    DEMO("demo", 5, 0, 0),
    INCENDIARY("inc", 3, 300, 3),
    PHOSPHORUS("phosphorus", 3, 600, 15);

    private static final NcrRocketAmmo[] TYPES = values();
    public final String id;
    public final float radius;
    public final int burnTicks, contactSeconds;

    NcrRocketAmmo(String id, float radius, int burnTicks, int contactSeconds) {
        this.id = id;
        this.radius = radius;
        this.burnTicks = burnTicks;
        this.contactSeconds = contactSeconds;
    }

    public Item item() {
        return switch (this) {
            case HE -> ModItems.AMMO_ROCKET_HE.get();
            case HEAT -> ModItems.AMMO_ROCKET_HEAT.get();
            case DEMO -> ModItems.AMMO_ROCKET_DEMO.get();
            case INCENDIARY -> ModItems.AMMO_ROCKET_INC.get();
            case PHOSPHORUS -> ModItems.AMMO_ROCKET_PHOSPHORUS.get();
        };
    }

    public Item makeItem() {
        return new Item(new Item.Properties()) {
            @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
                tooltip.add(Component.translatable("tooltip.hbm_m.ncr_rocket." + id).withStyle(ChatFormatting.GRAY));
            }
        };
    }

    public static NcrRocketAmmo of(ItemStack stack) {
        if (!stack.isEmpty()) for (var type : TYPES) if (stack.is(type.item())) return type;
        return null;
    }

    public static NcrRocketAmmo byId(String id) {
        for (var type : TYPES) if (type.id.equals(id)) return type;
        return null;
    }
}
