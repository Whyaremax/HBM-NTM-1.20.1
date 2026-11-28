package com.hbm_m.powerarmor;

import net.minecraft.world.item.ArmorMaterial;

public class AJROArmor extends ClassicPowerArmor {
    public static final PowerArmorSpecs AJRO_SPECS = createSpecs(true);

    public AJROArmor(ArmorMaterial material, Type type, Properties properties) {
        super(material, type, properties, AJRO_SPECS);
    }
}
