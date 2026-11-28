package com.hbm_m.item.protection;

import java.util.List;
import java.util.function.Consumer;

import com.hbm_m.client.model.RespiratorModels;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.RespiratorFilterItem.Protection;
import com.hbm_m.powerarmor.SealedPowerArmorItem;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** An HBM-only head slot item, with persistent, replaceable cartridges where applicable. */
public final class RespiratorItem extends ArmorItem implements FilterCarrier {
    public enum Style {
        STANDARD("gas_mask", true), M65("gas_mask_m65", true),
        MONO("gas_mask_mono", true), OLDE("gas_mask_olde", true),
        HOOD(null, true), PAA_HOOD(null, true), RED_HOOD("hazmat_red", true), GREY_HOOD("hazmat_grey", true),
        LIQUIDATOR("liquidator", true), RAG("rag_damp", false), TREATED_RAG("rag_piss", false),
        GOGGLES("goggles", false), ASH_GOGGLES("goggles", false);

        public final String texture;
        private final boolean acceptsFilters;

        Style(String texture, boolean acceptsFilters) {
            this.texture = texture;
            this.acceptsFilters = acceptsFilters;
        }

        boolean allows(Protection hazard) {
            return switch (this) {
                case STANDARD, M65, OLDE -> hazard != Protection.BLISTERING_GAS;
                case MONO -> hazard != Protection.LUNG_GAS && hazard != Protection.BLISTERING_GAS
                        && hazard != Protection.BIOLOGICAL;
                default -> true;
            };
        }

        public boolean acceptsFilters() {
            return acceptsFilters;
        }
    }

    private final Style style;

    public RespiratorItem(ArmorMaterial material, Style style) {
        super(material, Type.HELMET, new Properties());
        this.style = style;
    }

    public boolean acceptsFilters() {
        return style.acceptsFilters();
    }

    @Override
    public Style respiratorStyle() {
        return style;
    }

    public static ItemStack getFilter(ItemStack mask) {
        return FilterCarrier.getFilter(mask);
    }

    /** Pay for one successful exposure on the server, including the filter's last use. */
    public static boolean blockExposure(LivingEntity wearer, Protection hazard) {
        if (wearer.level().isClientSide) return false;
        if (SealedPowerArmorItem.isSealed(wearer) || EuphemiumArmorItem.wearsHelmet(wearer)
                || SchrabidiumArmorItem.wearsHelmet(wearer)) return true;
        ItemStack helmet = wearer.getItemBySlot(EquipmentSlot.HEAD);
        if (com.hbm_m.powerarmor.ClassicPowerArmor.filtersAir(helmet)) return true;
        if (helmet.getItem() instanceof RespiratorItem mask && !mask.acceptsFilters()) {
            boolean blocks = (mask.style == Style.RAG || mask.style == Style.TREATED_RAG) && hazard == Protection.COARSE_DUST
                    || mask.style == Style.TREATED_RAG && hazard == Protection.LUNG_GAS;
            if (blocks) helmet.hurtAndBreak(1, wearer, entity -> entity.broadcastBreakEvent(EquipmentSlot.HEAD));
            return blocks;
        }
        ItemStack mask = FilterCarrier.getWornMask(helmet);
        if (!(mask.getItem() instanceof FilterCarrier carrier) || !carrier.respiratorStyle().allows(hazard)) return false;
        ItemStack filter = getFilter(mask);
        if (!(filter.getItem() instanceof RespiratorFilterItem cartridge) || !cartridge.protects(hazard)) return false;
        filter.setDamageValue(filter.getDamageValue() + 1);
        boolean spent = filter.getDamageValue() >= filter.getMaxDamage();
        FilterCarrier.updateWornFilter(helmet, mask, spent ? ItemStack.EMPTY : filter);
        if (spent && wearer instanceof Player player) {
            player.displayClientMessage(Component.translatable("message.hbm_m.respirator.filter_spent"), true);
        }
        return true;
    }

    public static boolean blockGlare(LivingEntity wearer) {
        if (SealedPowerArmorItem.isSealed(wearer) || EuphemiumArmorItem.wearsHelmet(wearer)
                || SchrabidiumArmorItem.wearsHelmet(wearer)) return true;
        ItemStack helmet = wearer.getItemBySlot(EquipmentSlot.HEAD);
        if (com.hbm_m.powerarmor.ClassicPowerArmor.blocksGlare(helmet)) return true;
        if (helmet.is(ModItems.ASBESTOS_HELMET.get())) return true;
        if (!(helmet.getItem() instanceof RespiratorItem mask)) return false;
        return switch (mask.style) {
            case GOGGLES, ASH_GOGGLES, STANDARD, PAA_HOOD, LIQUIDATOR -> true;
            default -> false;
        };
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            ItemStack filter = getFilter(held);
            if (!filter.isEmpty()) {
                if (!level.isClientSide) {
                    FilterCarrier.setFilter(held, ItemStack.EMPTY);
                    FilterCarrier.returnFilter(player, filter);
                }
                return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
            }
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        if (!acceptsFilters()) {
            tooltip.add(Component.translatable(style == Style.GOGGLES || style == Style.ASH_GOGGLES ? "tooltip.hbm_m.respirator.glare"
                    : style == Style.TREATED_RAG ? Protection.LUNG_GAS.tooltipKey() : Protection.COARSE_DUST.tooltipKey())
                    .withStyle(ChatFormatting.GRAY));
            if (style == Style.ASH_GOGGLES)
                tooltip.add(Component.translatable("tooltip.hbm_m.ash_goggles").withStyle(ChatFormatting.GRAY));
            return;
        }
        FilterCarrier.appendFilterTooltip(stack, tooltip);
    }

    public static float ashHazeLimit(LivingEntity wearer) {
        ItemStack helmet = wearer.getItemBySlot(EquipmentSlot.HEAD);
        if (helmet.is(ModItems.ASHGLASSES.get())) return .25F;
        if (com.hbm_m.powerarmor.ClassicPowerArmor.filtersAir(helmet)) return .75F;
        if (blockGlare(wearer)) return .75F;
        var mask = FilterCarrier.getWornMask(helmet);
        if (mask.getItem() instanceof FilterCarrier carrier && switch (carrier.respiratorStyle()) {
            case STANDARD, M65, HOOD, RED_HOOD, GREY_HOOD, PAA_HOOD, LIQUIDATOR, GOGGLES, ASH_GOGGLES -> true;
            default -> false;
        }) return .75F;
        return .95F;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        if (style.texture == null || type != null) return null;
        return "hbm_m:textures/models/respirator/" + style.texture + ".png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        // Forge calls this from Item's constructor, before style has been assigned.
        RespiratorModels.initialize(consumer, () -> style);
    }
}
