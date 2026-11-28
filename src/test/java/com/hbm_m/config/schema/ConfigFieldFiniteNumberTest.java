package com.hbm_m.config.schema;

import static org.junit.jupiter.api.Assertions.*;
import com.hbm_m.config.ModClothConfig;
import org.junit.jupiter.api.Test;

/** Finite-number policy belongs to the common schema, not only heater widgets. */
final class ConfigFieldFiniteNumberTest {
    private static ConfigField field(ConfigField.FieldType type) {
        return ConfigField.builder("firebox.burnTimeMultiplier",type).parent("firebox").range(0,1000).build();
    }
    @Test void doubleParserRejectsAllNonFiniteSpellingsAndOverflow() {
        var field=field(ConfigField.FieldType.DOUBLE);
        for(var raw:new String[]{"NaN","Infinity","-Infinity","+Infinity","1e309","-1e309"})
            assertThrows(IllegalArgumentException.class,()->field.parse(raw),raw);
    }
    @Test void floatParserRejectsNonFiniteAndFiniteDoubleOverflow() {
        var field=field(ConfigField.FieldType.FLOAT);
        for(var raw:new String[]{"NaN","Infinity","-Infinity","1e39"})
            assertThrows(IllegalArgumentException.class,()->field.parse(raw),raw);
    }
    @Test void finiteFractionsAndExponentsRemainNumbers() {
        var field=field(ConfigField.FieldType.DOUBLE);
        assertEquals(.125,field.parse("0.125"));assertEquals(1000D,field.parse("1e3"));
        assertEquals(-0D,field.parse("-0.0"));
    }
    @Test void directSetterRejectsNonFiniteWithoutMutatingLastValidValue() {
        var cfg=new ModClothConfig();var field=field(ConfigField.FieldType.DOUBLE);
        field.set(cfg,.375);
        for(double value:new double[]{Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class,()->field.set(cfg,value));
            assertEquals(.375,cfg.firebox.burnTimeMultiplier);
        }
    }
    @Test void finiteOutOfRangeValuesStillUseExistingClampingPolicy() {
        var cfg=new ModClothConfig();var field=field(ConfigField.FieldType.DOUBLE);
        field.setFromString(cfg,"-5");assertEquals(0,cfg.firebox.burnTimeMultiplier);
        field.setFromString(cfg,"1e300");assertEquals(1000,cfg.firebox.burnTimeMultiplier);
    }
    @Test void nonNumericEnumAndBooleanPathsKeepTheirContract() {
        assertEquals(true,ConfigField.builder("enableRadiation",ConfigField.FieldType.BOOLEAN).build().parse("true"));
        assertEquals(7,ConfigField.builder("x",ConfigField.FieldType.INT).build().parse("7"));
        assertEquals(7L,ConfigField.builder("x",ConfigField.FieldType.LONG).build().parse("7"));
    }
}
