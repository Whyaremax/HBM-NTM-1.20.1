package com.hbm_m.powerarmor;

import net.minecraft.world.item.ArmorMaterial;

public class AJRArmor extends ClassicPowerArmor {
    public static final PowerArmorSpecs AJR_SPECS = createSpecs(true);

    public AJRArmor(ArmorMaterial material, Type type, Properties properties) {
        super(material, type, properties, AJR_SPECS);
    }
}
