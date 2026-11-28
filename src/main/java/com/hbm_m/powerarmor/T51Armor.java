package com.hbm_m.powerarmor;

import net.minecraft.world.item.ArmorMaterial;

public class T51Armor extends ClassicPowerArmor {
    public static final PowerArmorSpecs T51_SPECS = createSpecs(false);

    public T51Armor(ArmorMaterial material, Type type, Properties properties) {
        super(material, type, properties, T51_SPECS);
    }
}
