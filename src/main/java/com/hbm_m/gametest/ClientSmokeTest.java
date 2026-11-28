//? if forge {
package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.SirenBlock;
import com.hbm_m.blockentity.bomb.DataDrivenBombBlockEntity;
import com.hbm_m.blockentity.machines.LaunchPadBaseBlockEntity;
import com.hbm_m.blockentity.machines.LaunchPadBlockEntity;
import com.hbm_m.blockentity.machines.MachineBatteryBlockEntity;
import com.hbm_m.blockentity.machines.MissileAssemblyBlockEntity;
import com.hbm_m.blockentity.machines.SoyuzCapsuleBlockEntity;
import com.hbm_m.blockentity.machines.SoyuzLauncherBlockEntity;
import com.hbm_m.bomb.BombDefinition;
import com.hbm_m.bomb.BombDefinitionManager;
import com.hbm_m.client.missile.track.MissileTrackClient;
import com.hbm_m.client.render.missile.CustomMissileRenderer;
import com.hbm_m.client.render.missile.MissileRenderRegistry;
import com.hbm_m.client.render.implementations.SoyuzEntityRenderer;
import com.hbm_m.client.render.implementations.SoyuzLauncherRenderer;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.entity.missile.CustomMissileEntity;
import com.hbm_m.entity.missile.SoyuzEntity;
import com.hbm_m.inventory.gui.GUIDataDrivenBomb;
import com.hbm_m.inventory.gui.GUIMissileAssembly;
import com.hbm_m.inventory.gui.GUISoyuzLauncher;
import com.hbm_m.inventory.gui.GUISoyuzCapsule;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ISatChip;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.missile.MissilePartItem;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.missile.CustomMissileData;
import com.hbm_m.missile.part.MissilePartDefinitionManager;
import com.hbm_m.missile.part.MissilePartIds;
import com.hbm_m.missile.part.MissilePartRenderCatalog;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.satellite.Satellite;
import com.hbm_m.satellite.SatelliteManager;
import com.hbm_m.sound.ClientSoundManager;
import com.hbm_m.powerarmor.ModEventHandlerClient;
import dev.architectury.event.events.client.ClientTickEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/**
 * Opt-in real-client smoke harness used only by {@code verifyClientSmoke}.
 *
 * <p>It joins a copied disposable GameTest world, performs mutations on the
 * integrated server, waits for the actual client to receive both inventory and
 * block-entity state, then shuts Minecraft down normally.</p>
 */
public final class ClientSmokeTest {
    // Keep the original suite allowance plus the two real, independently
    // bounded reactor workflows. Their paid ticks cannot be compressed into
    // a synthetic clock; the flash/Soyuz checks must still run afterwards.
    private static final int TIMEOUT_TICKS = 2_400 + 1_600 + 1_500 + 1_500 + 1_500 + 1_700 + 1_500 + 1_800 + 4_000 + 2_400 + 2_600 + 2_400 + 4_000 + 1_800 + 6_000;
    private static final int MIN_RENDERED_WORLD_TICKS = 40;
    private static final int EXPECTED_MISSILE_MODELS = 30;
    private static final int EXPECTED_PHYSICAL_PART_MODELS = 117;
    private static final int EXPECTED_SATELLITE_MODELS = 13;
    private static final AtomicBoolean MUTATION_SCHEDULED = new AtomicBoolean();
    private static final AtomicBoolean SERVER_MUTATION_COMPLETE = new AtomicBoolean();
    private static final AtomicBoolean INITIAL_MOTION_ACKNOWLEDGED = new AtomicBoolean();
    private static int initialAnchorWaitTicks,tsarRangeWaitTicks;
    private static int soyuzAnchorWaitTicks,capsuleAnchorWaitTicks,soyuzClickTick,capsuleClickTick;
    private static String soyuzClickResult="not sent",capsuleClickResult="not sent";
    private static final AtomicBoolean DEFUSE_SCHEDULED = new AtomicBoolean();
    private static final AtomicBoolean SERVER_DEFUSE_COMPLETE = new AtomicBoolean();
    private static final AtomicBoolean MENU_INTERACTION_SENT = new AtomicBoolean();
    private static final AtomicBoolean CAPTURE_PREPARED = new AtomicBoolean();
    private static final AtomicBoolean SCREENSHOT_SCHEDULED = new AtomicBoolean();
    private static final AtomicBoolean SCREENSHOT_COMPLETE = new AtomicBoolean();
    private static final AtomicBoolean MISSILE_DEFINITIONS_OBSERVED = new AtomicBoolean();
    private static final AtomicBoolean MISSILE_ASSEMBLER_MENU_INTERACTION_SENT = new AtomicBoolean();
    private static final AtomicBoolean MISSILE_ASSEMBLER_BUILD_INTERACTION_SENT = new AtomicBoolean();
    private static final AtomicBoolean MISSILE_ASSEMBLER_BUILD_OBSERVED = new AtomicBoolean();
    private static final AtomicBoolean MISSILE_PAD_OBSERVED = new AtomicBoolean();
    private static final AtomicBoolean MISSILE_LAUNCH_SCHEDULED = new AtomicBoolean();
    private static final AtomicBoolean SERVER_MISSILE_LAUNCHED = new AtomicBoolean();
    private static final AtomicBoolean CLIENT_MISSILE_ENTITY_OBSERVED = new AtomicBoolean();
    private static final AtomicBoolean CLIENT_MISSILE_TRACK_OBSERVED = new AtomicBoolean();
    private static final AtomicBoolean CLIENT_MISSILE_RENDERED = new AtomicBoolean();
    private static final AtomicBoolean SOYUZ_LAUNCHER_OBSERVED = new AtomicBoolean();
    private static final AtomicBoolean SOYUZ_COUNTDOWN_LOOP_OBSERVED = new AtomicBoolean();
    private static final AtomicBoolean SOYUZ_LAUNCH_SCHEDULED = new AtomicBoolean();
    private static final AtomicBoolean SERVER_SOYUZ_LAUNCHED = new AtomicBoolean();
    private static final AtomicBoolean CLIENT_SOYUZ_ENTITY_OBSERVED = new AtomicBoolean();
    private static final AtomicBoolean CLIENT_SOYUZ_RENDERED = new AtomicBoolean();
    private static final AtomicBoolean BOMB_MENU_OBSERVED = new AtomicBoolean();
    private static final AtomicBoolean BOMB_MENU_SCREENSHOT_SCHEDULED = new AtomicBoolean();
    private static final AtomicBoolean BOMB_MENU_SCREENSHOT_COMPLETE = new AtomicBoolean();
    private static final AtomicBoolean TSAR_MENU_INTERACTION_SENT = new AtomicBoolean();
    private static final AtomicBoolean TSAR_MENU_OBSERVED = new AtomicBoolean();
    private static final AtomicBoolean TSAR_FISSION_PROBE_SCHEDULED = new AtomicBoolean();
    private static final AtomicBoolean TSAR_FISSION_BADGE_OBSERVED = new AtomicBoolean();
    private static final AtomicBoolean TSAR_FUSION_RESTORE_SCHEDULED = new AtomicBoolean();
    private static final AtomicBoolean TSAR_FUSION_RESTORED = new AtomicBoolean();
    private static final AtomicBoolean TSAR_MENU_SCREENSHOT_SCHEDULED = new AtomicBoolean();
    private static final AtomicBoolean TSAR_MENU_SCREENSHOT_COMPLETE = new AtomicBoolean();
    private static final AtomicBoolean SIREN_LOOP_OBSERVED = new AtomicBoolean();
    private static final AtomicBoolean SOYUZ_MENU_TELEPORT_SCHEDULED = new AtomicBoolean();
    private static final AtomicBoolean SOYUZ_MENU_TELEPORT_COMPLETE = new AtomicBoolean();
    private static final AtomicBoolean SOYUZ_MENU_INTERACTION_SENT = new AtomicBoolean();
    private static final AtomicBoolean SOYUZ_MENU_OBSERVED = new AtomicBoolean();
    private static final AtomicBoolean SOYUZ_MENU_SCREENSHOT_SCHEDULED = new AtomicBoolean();
    private static final AtomicBoolean SOYUZ_MENU_SCREENSHOT_COMPLETE = new AtomicBoolean();
    private static final AtomicBoolean CAPSULE_MENU_TELEPORT_SCHEDULED = new AtomicBoolean();
    private static final AtomicBoolean CAPSULE_MENU_TELEPORT_COMPLETE = new AtomicBoolean();
    private static final AtomicBoolean CAPSULE_MENU_INTERACTION_SENT = new AtomicBoolean();
    private static final AtomicBoolean CAPSULE_MENU_OBSERVED = new AtomicBoolean();
    private static final AtomicBoolean NUCLEAR_FLASH_SCREENSHOT_SCHEDULED = new AtomicBoolean();
    private static final AtomicBoolean NUCLEAR_FLASH_SCREENSHOT_COMPLETE = new AtomicBoolean();
    private static final AtomicInteger VERIFIED_MODELS = new AtomicInteger();
    private static final AtomicInteger VERIFIED_MISSILE_MODELS = new AtomicInteger();
    private static final AtomicInteger VERIFIED_MISSILE_PART_MODELS = new AtomicInteger();
    private static final AtomicInteger VERIFIED_SATELLITE_MODELS = new AtomicInteger();
    private static final AtomicInteger MISSILE_ENTITY_ID = new AtomicInteger(-1);
    private static final AtomicInteger SOYUZ_ENTITY_ID = new AtomicInteger(-1);
    private static final AtomicInteger SATELLITE_FREQUENCY = new AtomicInteger(-1);
    private static final AtomicLong MISSILE_RENDER_BASELINE = new AtomicLong(-1L);
    private static final AtomicLong SOYUZ_RENDER_BASELINE = new AtomicLong(-1L);
    private static final AtomicLong NUCLEAR_FLASH_RENDER_BASELINE = new AtomicLong(-1L);
    private static final AtomicReference<BlockPos> BATTERY_POSITION = new AtomicReference<>();
    private static final AtomicReference<BlockPos> BOMB_POSITION = new AtomicReference<>();
    private static final AtomicReference<BlockPos> TSAR_POSITION = new AtomicReference<>();
    private static final AtomicReference<BlockPos> LAUNCH_PAD_POSITION = new AtomicReference<>();
    private static final AtomicReference<BlockPos> MISSILE_ASSEMBLER_POSITION = new AtomicReference<>();
    private static final AtomicReference<BlockPos> SOYUZ_LAUNCHER_POSITION = new AtomicReference<>();
    private static final AtomicReference<BlockPos> SOYUZ_CAPSULE_POSITION = new AtomicReference<>();
    private static final AtomicReference<BlockPos> SIREN_POSITION = new AtomicReference<>();
    private static final AtomicReference<List<BlockPos>> GALLERY_POSITIONS = new AtomicReference<>();

    private static int elapsedTicks;
    private static int renderedWorldTicks;
    private static int capturePreparationTicks;
    private static int bombMenuRenderedTicks;
    private static int tsarMenuRenderedTicks;
    private static int tsarSlotClickTick;
    private static boolean tsarSlotRestoring, tsarSlotInputVerified;
    private static int soyuzMenuRenderedTicks;
    private static int nuclearFlashTriggerTick;
    private static boolean finished;
    private static boolean tutorialDisabled;
    private static int fusionConversionJeiOnlyTicks;
    private static boolean plasmaForgeDebugStarted, plasmaForgeDebugRestoring, plasmaForgeDebugInvulnerable;
    private static volatile boolean plasmaForgeDebugReady, plasmaForgeDebugRestored;
    private static boolean icfDebugStarted,icfDebugRestoring,icfDebugInvulnerable;
    private static volatile boolean icfDebugReady,icfDebugRestored;

    private ClientSmokeTest() {}

    public static void init() {
        if (!Boolean.getBoolean("hbm_m.clientSmoke")) return;
        MainRegistry.LOGGER.info("HBM client smoke harness armed");
        ClientTickEvent.CLIENT_POST.register(ClientSmokeTest::tick);
        if (Boolean.getBoolean("hbm_m.ppeTransplantOnly")) {
            PpeTransplantClientSmoke.init();
            ModularJetpackClientSmoke.init();
        }
        if (Boolean.getBoolean("hbm_m.ppeCraftingOnly")) {
            PaAClientSmoke.init();
            ServoAndMedalClientSmoke.init();
            MedicalArmorClientSmoke.init();
            ReactiveArmorClientSmoke.init();
            ReactiveDefenseClientSmoke.init();
            ArmorMagnetClientSmoke.init();
            ArmorLubricantClientSmoke.init();
            HeartUpgradeClientSmoke.init();
            ArmorRevivalClientSmoke.init();
            WeatherCharmClientSmoke.init();
            WireCutterClientSmoke.init();
            ArmorBatteryUpgradeClientSmoke.init();
            LifeExtenderClientSmoke.init();
            NeutrinoLensClientSmoke.init();
            TeslaEquipmentClientSmoke.init();
            QueenOfSpadesClientSmoke.init();
            PortableJetpackClientSmoke.init();
        }
        if (Boolean.getBoolean("hbm_m.respiratorOnly")) {
            RespiratorClientSmoke.init();
            RespiratorVisorClientSmoke.init();
            PaAClientSmoke.init();
            RemnantPpeClientSmoke.init();
            RemnantMeleeClientSmoke.init();
            NcrRocketClientSmoke.init();
            BismuthDashClientSmoke.init();
            ClassicArmorClientSmoke.init();
            HevClientSmoke.init();
            EnvironmentSuitClientSmoke.init();
            SteamSuitClientSmoke.init();
            FauClientSmoke.init();
            TungstenBeamClientSmoke.init();
            DemonCoreClientSmoke.init();
            DieselSuitClientSmoke.init();
            LunarArmorClientSmoke.init();
            MaskManClientSmoke.init();
            WormPrimeClientSmoke.init();
            DntRocketClientSmoke.init();
            AlbionCollisionClientSmoke.init();
            ExposureChamberClientSmoke.init();
            EuphemiumArmorClientSmoke.init();
            FireProximityClientSmoke.init();
            LegacyMetalPpeClientSmoke.init();
            StandaloneHeadgearClientSmoke.init();
            AshGogglesClientSmoke.init();
            BoxcarsClientSmoke.init();
            SpentFuelPoolClientSmoke.init();
            CombineAndRobesClientSmoke.init();
            StandaloneArmorClientSmoke.init();
            SecurityAndInsertsClientSmoke.init();
            ProtectiveArmorModClientSmoke.init();
            HelmetEquipmentClientSmoke.init();
            ServoAndMedalClientSmoke.init();
            MedicalArmorClientSmoke.init();
            ReactiveArmorClientSmoke.init();
            ReactiveDefenseClientSmoke.init();
            ArmorMagnetClientSmoke.init();
            ExpeditionPpeClientSmoke.init();
        }
    }

    private static void tick(Minecraft client) {
        if (finished) return;
        elapsedTicks++;
        if (stopAfterTimeout(client)) return;
        checkInitialMenuDeadlines(client);

        if (client.player != null && client.level != null && client.getSingleplayerServer() != null) {
            if (Boolean.getBoolean("hbm_m.multiblockInspectionSmoke")) {
                if (MultiblockInspectionClientSmoke.verify(client)) { finished = true; client.stop(); }
                return;
            }
            if (Boolean.getBoolean("hbm_m.extendedSiloOnly")) {
                if (ExtendedSiloClientSmoke.verify(client)) { finished = true; client.stop(); }
                return;
            }
            if (Boolean.getBoolean("hbm_m.rbmkCraneOnly")) {
                if (RBMKCraneClientSmoke.verify(client)) { finished = true; client.stop(); }
                return;
            }
            if (Boolean.getBoolean("hbm_m.leviathanOnly")) {
                if (LeviathanClientSmoke.verify(client)) { finished = true; client.stop(); }
                return;
            }
            if (Boolean.getBoolean("hbm_m.facilityRenderOnly")) {
                if (FacilityMeshRenderSmoke.verify(client)) { finished = true; client.stop(); }
                return;
            }
            if (Boolean.getBoolean("hbm_m.turbineRenderOnly")) {
                if (IndustrialTurbineRenderSmoke.verify(client)) { finished = true; client.stop(); }
                return;
            }
            // Disposable visual acceptance should show the panels, not tutorial
            // overlays or recipe toasts produced by the fixture inventories.
            if (!tutorialDisabled) { client.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE); tutorialDisabled = true; }
            client.getToasts().clear();
            if (Boolean.getBoolean("hbm_m.darkFusionOnly")) {
                if (DarkFusionClientSmoke.verify(client)) { finished = true; client.stop(); }
                return;
            }
            if (Boolean.getBoolean("hbm_m.ppeTransplantOnly")) {
                if (PpeTransplantClientSmoke.verify(client) && WingsClientSmoke.verify(client)
                        && ModularJetpackClientSmoke.verify(client)) { finished = true; client.stop(); }
                return;
            }
            if (Boolean.getBoolean("hbm_m.ppeCraftingOnly")) {
                if (!PaAClientSmoke.verify(client) || !ServoAndMedalClientSmoke.verify(client)
                        || !MedicalArmorClientSmoke.verify(client) || !ReactiveArmorClientSmoke.verify(client)
                        || !ReactiveDefenseClientSmoke.verify(client) || !ArmorMagnetClientSmoke.verify(client)
                        || !ArmorLubricantClientSmoke.verify(client) || !HeartUpgradeClientSmoke.verify(client)
                        || !ArmorRevivalClientSmoke.verify(client) || !WeatherCharmClientSmoke.verify(client)
                        || !WireCutterClientSmoke.verify(client) || !ArmorBatteryUpgradeClientSmoke.verify(client)
                        || !LifeExtenderClientSmoke.verify(client) || !NeutrinoLensClientSmoke.verify(client)
                        || !TeslaEquipmentClientSmoke.verify(client) || !QueenOfSpadesClientSmoke.verify(client)
                        || !PortableJetpackClientSmoke.verify(client)) return;
                finished = true;
                client.stop();
                return;
            }
            if (Boolean.getBoolean("hbm_m.respiratorOnly")) {
                if (!RespiratorClientSmoke.verify(client) || !RespiratorVisorClientSmoke.verify(client)
                        || !PaAClientSmoke.verify(client) || !RemnantPpeClientSmoke.verify(client)
                        || !RemnantMeleeClientSmoke.verify(client) || !NcrRocketClientSmoke.verify(client)
                        || !BismuthDashClientSmoke.verify(client) || !ClassicArmorClientSmoke.verify(client) || !HevClientSmoke.verify(client)
                        || !EnvironmentSuitClientSmoke.verify(client) || !SteamSuitClientSmoke.verify(client)
                        || !FauClientSmoke.verify(client) || !TungstenBeamClientSmoke.verify(client)
                        || !DemonCoreClientSmoke.verify(client) || !DieselSuitClientSmoke.verify(client) || !LunarArmorClientSmoke.verify(client)
                        || !ParticleAcceleratorClientSmoke.verify(client) || !MaskManClientSmoke.verify(client)
                        || !WormPrimeClientSmoke.verify(client) || !DntRocketClientSmoke.verify(client)
                        || !AlbionCollisionClientSmoke.verify(client) || !ExposureChamberClientSmoke.verify(client)
                        || !EuphemiumArmorClientSmoke.verify(client) || !FireProximityClientSmoke.verify(client)
                        || !LegacyMetalPpeClientSmoke.verify(client) || !StandaloneHeadgearClientSmoke.verify(client)
                        || !AshGogglesClientSmoke.verify(client) || !BoxcarsClientSmoke.verify(client)
                        || !SpentFuelPoolClientSmoke.verify(client) || !CombineAndRobesClientSmoke.verify(client)
                        || !StandaloneArmorClientSmoke.verify(client) || !SecurityAndInsertsClientSmoke.verify(client)
                        || !ProtectiveArmorModClientSmoke.verify(client)
                        || !HelmetEquipmentClientSmoke.verify(client)
                        || !ServoAndMedalClientSmoke.verify(client)
                        || !MedicalArmorClientSmoke.verify(client)
                        || !ReactiveArmorClientSmoke.verify(client)
                        || !ReactiveDefenseClientSmoke.verify(client)
                        || !ArmorMagnetClientSmoke.verify(client)
                        || !ExpeditionPpeClientSmoke.verify(client)) return;
                if (net.minecraftforge.fml.ModList.get().isLoaded("jei")
                        && (!com.hbm_m.compat.jei.HbmJeiPlugin.verifyDntMetallurgy()
                        || !com.hbm_m.compat.jei.HbmJeiPlugin.verifyAcceleratorFeedstock()
                        || !com.hbm_m.compat.jei.HbmJeiPlugin.verifyDntSingularity()
                        || !com.hbm_m.compat.jei.HbmJeiPlugin.verifyWormPrimeProgression())) return;
                finished = true;
                client.stop();
                return;
            }
            if (Boolean.getBoolean("hbm_m.rbmkPolishOnly")) {
                if (!RBMKClientSmoke.verify(client) || !RBMKAutoClientSmoke.verify(client)
                        || !RBMKWallDisplayClientSmoke.verify(client) || !RBMKControlCapClientSmoke.verify(client)
                        || !RBMKRadioClientSmoke.verify(client) || !RBMKRadioControlClientSmoke.verify(client)
                        || !RBMKRadioReadoutClientSmoke.verify(client)) return;
                finished = true;
                client.stop();
                return;
            }
            if (Boolean.getBoolean("hbm_m.templateFolderJeiOnly")) {
                if (!com.hbm_m.compat.jei.HbmJeiPlugin.verifyTemplateFolderClientSmoke()) return;
                finished = true;
                client.stop();
                return;
            }
            if (Boolean.getBoolean("hbm_m.fluidAppearanceOnly")) {
                if (!com.hbm_m.compat.jei.HbmJeiPlugin.verifyFluidAppearanceClientSmoke()) return;
                finished = true;
                client.stop();
                return;
            }
            if(Boolean.getBoolean("hbm_m.reactorPowerOnly")){
                if(!RBMKHeaterClientSmoke.verify(client))return;
                if(!ZirnoxClientSmoke.verify(client))return;
                finished=true;MainRegistry.LOGGER.info("HBM_REACTOR_POWER_ONLY_PASS optionalDebugOnly=true defaultQualityGateUnchanged=true");client.stop();return;
            }
            if(Boolean.getBoolean("hbm_m.rbmkCoolerOnly")){
                if(!RBMKCoolerClientSmoke.verify(client))return;
                finished=true;MainRegistry.LOGGER.info("HBM_RBMK_COOLER_ONLY_PASS optionalDebugOnly=true defaultQualityGateUnchanged=true");client.stop();return;
            }
            if(Boolean.getBoolean("hbm_m.solidFuelHeaterOnly")){
                if(!SolidFuelHeaterClientSmoke.verify(client))return;
                if(!SolidFuelHeaterProfileClientSmoke.verify(client))return;
                finished=true;MainRegistry.LOGGER.info("HBM_SOLID_HEATER_ONLY_PASS optionalDebugOnly=true defaultQualityGateUnchanged=true");client.stop();return;
            }
            if(Boolean.getBoolean("hbm_m.electricHeaterOnly")){
                if(!ElectricHeaterClientSmoke.verify(client))return;
                finished=true;MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_ONLY_PASS optionalDebugOnly=true defaultQualityGateUnchanged=true");client.stop();return;
            }
            if(Boolean.getBoolean("hbm_m.combinationFacilityOnly")){
                if(!CombinationFacilityClientSmoke.verify(client))return;
                finished=true;MainRegistry.LOGGER.info("HBM_COMBINATION_FACILITY_ONLY_PASS optionalDebugOnly=true defaultQualityGateUnchanged=true");client.stop();return;
            }
            if(Boolean.getBoolean("hbm_m.selectorIntentOnly")){
                if(!RecipeSelectorIntentClientSmoke.verify(client))return;
                finished=true;MainRegistry.LOGGER.info("HBM_SELECTOR_INTENT_ONLY_PASS optionalDebugOnly=true defaultQualityGateUnchanged=true");client.stop();return;
            }
            if(Boolean.getBoolean("hbm_m.cokeOnly")){
                if(!CokeClientSmoke.verify(client))return;
                finished=true;MainRegistry.LOGGER.info("HBM_COKE_ONLY_PASS optionalDebugOnly=true defaultQualityGateUnchanged=true");client.stop();return;
            }
            if(Boolean.getBoolean("hbm_m.pressureOilOnly")){
                if(!OilProcessingClientSmoke.verify(client))return;
                finished=true;MainRegistry.LOGGER.info("HBM_PRESSURE_OIL_ONLY_PASS optionalDebugOnly=true defaultQualityGateUnchanged=true");client.stop();return;
            }
            if(Boolean.getBoolean("hbm_m.cokerOnly")){
                if(!CokerClientSmoke.verify(client))return;
                finished=true;MainRegistry.LOGGER.info("HBM_COKER_ONLY_PASS optionalDebugOnly=true defaultQualityGateUnchanged=true");client.stop();return;
            }
            if(Boolean.getBoolean("hbm_m.catalyticReformerOnly")){
                if(!CatalyticReformerClientSmoke.verify(client))return;
                finished=true;MainRegistry.LOGGER.info("HBM_REFORMER_ONLY_PASS optionalDebugOnly=true defaultQualityGateUnchanged=true");client.stop();return;
            }
            if(Boolean.getBoolean("hbm_m.crackingTowerOnly")){
                if(!CrackingTowerClientSmoke.verify(client))return;
                finished=true;MainRegistry.LOGGER.info("HBM_CRACKER_ONLY_PASS optionalDebugOnly=true defaultQualityGateUnchanged=true");client.stop();return;
            }
            if(Boolean.getBoolean("hbm_m.solidifierCompletionOnly")){
                if(!SolidifierCompletionClientSmoke.verify(client))return;
                finished=true;MainRegistry.LOGGER.info("HBM_SOLIDIFIER_COMPLETION_ONLY_PASS optionalDebugOnly=true defaultQualityGateUnchanged=true");client.stop();return;
            }
            if(Boolean.getBoolean("hbm_m.ashFacilityOnly")){
                if(!AshFacilityClientSmoke.verify(client))return;
                if(!SolidifierClientSmoke.verify(client))return;
                finished=true;MainRegistry.LOGGER.info("HBM_ASH_FACILITY_ONLY_PASS optionalDebugOnly=true defaultQualityGateUnchanged=true");client.stop();return;
            }
            if(Boolean.getBoolean("hbm_m.icfOnly")){
                if(!icfDebugStarted){icfDebugStarted=true;var uuid=client.player.getUUID();client.getSingleplayerServer().execute(()->{var p=client.getSingleplayerServer().getPlayerList().getPlayer(uuid);icfDebugInvulnerable=p.isInvulnerable();p.setInvulnerable(true);icfDebugReady=true;});return;}
                if(!icfDebugReady||!IcfClientSmoke.verify(client))return;
                if(!icfDebugRestoring){icfDebugRestoring=true;var uuid=client.player.getUUID();client.getSingleplayerServer().execute(()->{client.getSingleplayerServer().getPlayerList().getPlayer(uuid).setInvulnerable(icfDebugInvulnerable);icfDebugRestored=true;});return;}
                if(!icfDebugRestored)return;finished=true;MainRegistry.LOGGER.info("HBM_ICF_ONLY_PASS optionalDebugOnly=true defaultQualityGateUnchanged=true");client.stop();return;
            }
            if(Boolean.getBoolean("hbm_m.icfJeiOnly")){
                if(!net.minecraftforge.fml.ModList.get().isLoaded("jei"))throw new AssertionError("ICF JEI-only debug requires actual JEI runtime");
                if(++fusionConversionJeiOnlyTicks>400)throw new AssertionError("ICF JEI-only debug timed out");
                if(!com.hbm_m.compat.jei.HbmJeiPlugin.verifyIcfClientSmoke())return;
                finished=true;MainRegistry.LOGGER.info("HBM_ICF_JEI_ONLY_PASS optionalDebugOnly=true defaultQualityGateUnchanged=true");client.stop();return;
            }
            if(Boolean.getBoolean("hbm_m.plasmaForgeOnly")){
                if(!plasmaForgeDebugStarted){
                    plasmaForgeDebugStarted=true;
                    var uuid=client.player.getUUID();
                    client.getSingleplayerServer().execute(()->{
                        var player=client.getSingleplayerServer().getPlayerList().getPlayer(uuid);
                        plasmaForgeDebugInvulnerable=player.isInvulnerable();
                        player.setInvulnerable(true); // Same isolated QA protection as the full-suite fixture.
                        plasmaForgeDebugReady=true;
                    });
                    return;
                }
                if(!plasmaForgeDebugReady)return;
                if(!PlasmaForgeClientSmoke.verify(client))return;
                if(!plasmaForgeDebugRestoring){
                    plasmaForgeDebugRestoring=true;
                    var uuid=client.player.getUUID();
                    client.getSingleplayerServer().execute(()->{
                        client.getSingleplayerServer().getPlayerList().getPlayer(uuid).setInvulnerable(plasmaForgeDebugInvulnerable);
                        plasmaForgeDebugRestored=true;
                    });
                    return;
                }
                if(!plasmaForgeDebugRestored)return;
                finished=true;
                MainRegistry.LOGGER.info("HBM_PLASMA_FORGE_ONLY_PASS optionalDebugOnly=true defaultQualityGateUnchanged=true");
                client.stop();return;
            }
            if(Boolean.getBoolean("hbm_m.plasmaForgeJeiOnly")){
                if(!net.minecraftforge.fml.ModList.get().isLoaded("jei"))throw new AssertionError("Plasma Forge JEI-only debug requires actual JEI runtime");
                if(++fusionConversionJeiOnlyTicks>400)throw new AssertionError("Plasma Forge JEI-only debug timed out");
                if(!com.hbm_m.compat.jei.HbmJeiPlugin.verifyPlasmaForgeClientSmoke())return;
                finished=true;MainRegistry.LOGGER.info("HBM_PLASMA_FORGE_JEI_ONLY_PASS optionalDebugOnly=true defaultQualityGateUnchanged=true");client.stop();return;
            }
            if(Boolean.getBoolean("hbm_m.fusionConversionJeiOnly")){
                if(!net.minecraftforge.fml.ModList.get().isLoaded("jei"))throw new AssertionError("JEI-only debug mode requires the actual JEI runtime");
                if(++fusionConversionJeiOnlyTicks>400)throw new AssertionError("Fusion conversion JEI-only debug mode timed out");
                if(!com.hbm_m.compat.jei.HbmJeiPlugin.verifyFusionConversionClientSmoke())return;
                finished=true;
                MainRegistry.LOGGER.info("HBM_FUSION_CONVERSION_JEI_ONLY_PASS optionalDebugOnly=true defaultQualityGateUnchanged=true");
                client.stop();return;
            }
            if (!clientObservedMissileDefinitions(client)) return;
            if (CAPSULE_MENU_OBSERVED.get()) {
                if (net.minecraftforge.fml.ModList.get().isLoaded("jei")
                        && !com.hbm_m.compat.jei.HbmJeiPlugin.verifyAcidizerClientSmoke()) return;
                if (!RBMKClientSmoke.verify(client)) return;
                if (!RBMKAutoClientSmoke.verify(client)) return;
                if (!RBMKCoolerClientSmoke.verify(client)) return;
                if (!RBMKHeaterClientSmoke.verify(client)) return;
                if (!ZirnoxClientSmoke.verify(client)) return;
                if (!ResearchReactorClientSmoke.verify(client)) return;
                if (!ChemicalPlantClientSmoke.verify(client)) return;
                if (!ChemicalFactoryClientSmoke.verify(client)) return;
                if (!RecipeSelectorIntentClientSmoke.verify(client)) return;
                if (!PWRClientSmoke.verify(client)) return;
                if (!GasCentrifugeClientSmoke.verify(client)) return;
                if (!PurexClientSmoke.verify(client)) return;
                if (!FractionTowerClientSmoke.verify(client)) return;
                if (!SilexFelClientSmoke.verify(client)) return;
                if (!IntakeClientSmoke.verify(client)) return;
                if (!StorageDrumClientSmoke.verify(client)) return;
                if (!SteamFacilityClientSmoke.verify(client)) return;
                if (!SolarLargeClientSmoke.verify(client)) return;
                if (!WatzClientSmoke.verify(client)) return;
                if (!RotaryClientSmoke.verify(client)) return;
                if (!OreSlopperClientSmoke.verify(client)) return;
                if (!CompressorClientSmoke.verify(client)) return;
                if (!FusionClientSmoke.verify(client)) return;
                if (!FusionConversionClientSmoke.verify(client)) return;
                if (!PlasmaForgeClientSmoke.verify(client)) return;
                if (!IcfClientSmoke.verify(client)) return;
                if (!AshFacilityClientSmoke.verify(client)) return;
                if (!SolidifierClientSmoke.verify(client)) return;
                if (!SolidifierCompletionClientSmoke.verify(client)) return;
                if (!CrackingTowerClientSmoke.verify(client)) return;
                if (!CatalyticReformerClientSmoke.verify(client)) return;
                if (!CokerClientSmoke.verify(client)) return;
                if (!OilProcessingClientSmoke.verify(client)) return;
                if (!CokeClientSmoke.verify(client)) return;
                if (!CombinationFacilityClientSmoke.verify(client)) return;
                if (!ElectricHeaterClientSmoke.verify(client)) return;
                if (!SolidFuelHeaterClientSmoke.verify(client)) return;
                if (!SolidFuelHeaterProfileClientSmoke.verify(client)) return;
                if (!ArmorClientSmoke.verify(client)) return;
                if (nuclearFlashTriggerTick == 0) {
                    ModClothConfig.get().enableNuclearFlashes = true;
                    NUCLEAR_FLASH_RENDER_BASELINE.set(ModEventHandlerClient.nuclearFlashRenderedFrames());
                    ModEventHandlerClient.triggerNuclearFlash();
                    nuclearFlashTriggerTick = elapsedTicks;
                    return;
                }
                verifyAndCaptureNuclearFlash(client);
                if (finished) return;
            }
            if (client.screen == null) {
                renderedWorldTicks++;
            }
            scheduleServerMutation(client.getSingleplayerServer(), client.player.getUUID());
            if (SERVER_MUTATION_COMPLETE.get() && !acknowledgeInitialMotion(client)) return;
            if (SERVER_MUTATION_COMPLETE.get()) clientObservedPoweredSiren(client);
            if (SERVER_MUTATION_COMPLETE.get() && clientObservedArmedBomb(client)) {
                scheduleServerDefuse(client.getSingleplayerServer());
            }
            if (SERVER_MUTATION_COMPLETE.get() && clientObservedMissilePadAndModels(client)) {
                scheduleServerMissileLaunch(client.getSingleplayerServer());
            }
            if (SERVER_MUTATION_COMPLETE.get() && clientObservedSoyuzLauncherAndModels(client)
                    && clientObservedSoyuzCountdownLoop()) {
                scheduleServerSoyuzLaunch(client.getSingleplayerServer());
            }
            if (SERVER_MISSILE_LAUNCHED.get()) {
                clientObservedLaunchedMissile(client);
            }
            if (SERVER_SOYUZ_LAUNCHED.get()) {
                clientObservedLaunchedSoyuz(client);
            }
            if (SERVER_DEFUSE_COMPLETE.get() && clientObservedDefusedBomb(client)
                    && clientObservedBombGalleryAndModels(client)
                    && CLIENT_MISSILE_ENTITY_OBSERVED.get()
                    && CLIENT_MISSILE_TRACK_OBSERVED.get()
                    && CLIENT_MISSILE_RENDERED.get()
                    && SOYUZ_LAUNCHER_OBSERVED.get()
                    && CLIENT_SOYUZ_ENTITY_OBSERVED.get()
                    && CLIENT_SOYUZ_RENDERED.get()
                    && SIREN_LOOP_OBSERVED.get()
                    && renderedWorldTicks >= MIN_RENDERED_WORLD_TICKS) {
                prepareAndCaptureGalleryScreenshot(client);
                if (SCREENSHOT_COMPLETE.get()) {
                    client.options.hideGui = false;
                    openMissileAssemblerMenuFromRealClient(client);
                }
            }
            if (client.screen instanceof GUIMissileAssembly assemblyScreen) {
                if (MISSILE_ASSEMBLER_BUILD_INTERACTION_SENT.get()) {
                    if (assemblyScreen.getMenu().isBuilding()) {
                        MISSILE_ASSEMBLER_BUILD_OBSERVED.set(true);
                        MainRegistry.LOGGER.info(
                                "HBM client smoke started the exact size-15 N2 missile through the real assembly GUI");
                        client.player.closeContainer();
                    }
                    return;
                }

                if (!assemblyScreen.getMenu().canBuild()
                        || assemblyScreen.getMenu().chipState() != 1
                        || assemblyScreen.getMenu().warheadState() != 1
                        || assemblyScreen.getMenu().fuselageState() != 1
                        || assemblyScreen.getMenu().stabilityState() != -1
                        || assemblyScreen.getMenu().thrusterState() != 1) {
                    return;
                }
                if (assemblyScreen.getMenu().energy() != MissileAssemblyBlockEntity.ENERGY_CAPACITY
                        || assemblyScreen.getMenu().validationStatus() != CustomMissileData.ValidationStatus.VALID) return;
                MainRegistry.LOGGER.info("HBM_MODULAR_MISSILE_ASSEMBLER_CLIENT_PASS full50kEnergy=true validExactN2BuildStatus=true");

                double clickX = (client.getWindow().getGuiScaledWidth() - 176) / 2.0D + 124.0D;
                double clickY = (client.getWindow().getGuiScaledHeight() - 222) / 2.0D + 44.0D;
                if (!assemblyScreen.mouseClicked(clickX, clickY, 0)) {
                    throw new AssertionError("Missile assembler rejected its visible build button click");
                }
                MISSILE_ASSEMBLER_BUILD_INTERACTION_SENT.set(true);
                return;
            }
            if (MISSILE_ASSEMBLER_BUILD_OBSERVED.get() && client.screen == null) {
                openBombMenuFromRealClient(client);
            }
            if (client.screen instanceof GUIDataDrivenBomb bombScreen) {
                if (!bombScreen.fitsViewport()) throw new AssertionError("Bomb menu extends beyond the client viewport");
                ResourceLocation layoutId = bombScreen.getMenu().layout().id();
                if (layoutId.equals(ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "n2_mine"))) {
                    BOMB_MENU_OBSERVED.set(true);
                    if (bombScreen.renderedN2FillHeight() != 72 || !bombScreen.getMenu().isReady()) return;
                    if (++bombMenuRenderedTicks >= 2
                            && BOMB_MENU_SCREENSHOT_SCHEDULED.compareAndSet(false, true)) {
                        Screenshot.grab(client.gameDirectory, "hbm-client-smoke-bomb-gui.png",
                                client.getMainRenderTarget(), message -> {
                                    MainRegistry.LOGGER.info("HBM client smoke bomb GUI screenshot: {}",
                                            message.getString());
                                    BOMB_MENU_SCREENSHOT_COMPLETE.set(true);
                                });
                    }
                    if (BOMB_MENU_SCREENSHOT_COMPLETE.get()) client.player.closeContainer();
                    return;
                }
                if (layoutId.equals(ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "tsar_bomba"))) {
                    TSAR_MENU_OBSERVED.set(true);
                    if (!tsarSlotInputVerified) {
                        var menu = bombScreen.getMenu();
                        var slot = menu.getSlot(5);
                        double x = bombScreen.slotCenterX(5), y = bombScreen.slotCenterY(5);
                        if (tsarSlotClickTick == 0 && menu.isReady() && slot.hasItem() && menu.getCarried().isEmpty()) {
                            bombScreen.mouseClicked(x, y, 0);
                            bombScreen.mouseReleased(x, y, 0);
                            tsarSlotClickTick = elapsedTicks;
                        } else if (tsarSlotClickTick != 0 && !tsarSlotRestoring && !menu.isReady()
                                && !slot.hasItem() && !menu.getCarried().isEmpty() && elapsedTicks - tsarSlotClickTick >= 8) {
                            bombScreen.mouseClicked(x, y, 0);
                            bombScreen.mouseReleased(x, y, 0);
                            tsarSlotRestoring = true;
                        } else if (tsarSlotRestoring && menu.isReady() && slot.hasItem() && menu.getCarried().isEmpty()) {
                            tsarSlotInputVerified = true;
                            MainRegistry.LOGGER.info("HBM_BOMB_SCALED_MENU_PASS viewport=true actualMousePickupAndReturn=true serverReadyStateRoundTrip=true");
                        }
                        return;
                    }
                    if (!TSAR_FISSION_PROBE_SCHEDULED.get()) {
                        scheduleTsarFissionProbe(client.getSingleplayerServer());
                        return;
                    }
                    if (!TSAR_FISSION_BADGE_OBSERVED.get()) {
                        if (bombScreen.renderedComponentOverlayCount() == 5
                                && bombScreen.renderedYieldIndicator()
                                == GUIDataDrivenBomb.YieldIndicator.FISSION) {
                            TSAR_FISSION_BADGE_OBSERVED.set(true);
                            scheduleTsarFusionRestore(client.getSingleplayerServer());
                        }
                        return;
                    }
                    if (!TSAR_FUSION_RESTORED.get()) return;
                    if (bombScreen.renderedComponentOverlayCount() != 6
                            || bombScreen.renderedYieldIndicator()
                            != GUIDataDrivenBomb.YieldIndicator.FUSION) {
                        return;
                    }
                    if (++tsarMenuRenderedTicks >= 2
                            && TSAR_MENU_SCREENSHOT_SCHEDULED.compareAndSet(false, true)) {
                        Screenshot.grab(client.gameDirectory, "hbm-client-smoke-tsar-gui.png",
                                client.getMainRenderTarget(), message -> {
                                    MainRegistry.LOGGER.info("HBM client smoke Tsar GUI screenshot: {}",
                                            message.getString());
                                    TSAR_MENU_SCREENSHOT_COMPLETE.set(true);
                                });
                    }
                    if (TSAR_MENU_SCREENSHOT_COMPLETE.get()) client.player.closeContainer();
                    return;
                }
            }
            if (BOMB_MENU_OBSERVED.get() && BOMB_MENU_SCREENSHOT_COMPLETE.get() && client.screen == null) {
                openTsarMenuFromRealClient(client);
            }
            if (TSAR_MENU_OBSERVED.get() && TSAR_MENU_SCREENSHOT_COMPLETE.get() && client.screen == null) {
                if (Boolean.getBoolean("hbm_m.bombMenusOnly")) {
                    finished = true;
                    MainRegistry.LOGGER.info("HBM_BOMB_MENUS_ONLY_PASS N2Fill=true TsarFissionAndFusion=true actualMenus=true");
                    client.stop();
                    return;
                }
                scheduleSoyuzMenuTeleport(client.getSingleplayerServer(), client.player.getUUID());
                if (SOYUZ_MENU_TELEPORT_COMPLETE.get()) openSoyuzMenuFromRealClient(client);
            }
            if (client.screen instanceof GUISoyuzLauncher soyuzScreen) {
                SOYUZ_MENU_OBSERVED.set(true);
                if (!"Soyuz Launch Platform".equals(soyuzScreen.getTitle().getString())) {
                    throw new AssertionError("Soyuz launcher title did not resolve: "
                            + soyuzScreen.getTitle().getString());
                }
                if (soyuzScreen.renderedFuelTopY() != 62 || soyuzScreen.renderedFuelBottomY() != 88) {
                    return;
                }
                BlockPos launcherPosition = SOYUZ_LAUNCHER_POSITION.get();
                if (launcherPosition != null && ClientSoundManager.isSoundActive(launcherPosition, "machine")) {
                    return;
                }
                if (++soyuzMenuRenderedTicks >= 2
                        && SOYUZ_MENU_SCREENSHOT_SCHEDULED.compareAndSet(false, true)) {
                    Screenshot.grab(client.gameDirectory, "hbm-client-smoke-soyuz-gui.png",
                            client.getMainRenderTarget(), message -> {
                                MainRegistry.LOGGER.info("HBM client smoke Soyuz GUI screenshot: {}",
                                        message.getString());
                                SOYUZ_MENU_SCREENSHOT_COMPLETE.set(true);
                            });
                }
                if (SOYUZ_MENU_SCREENSHOT_COMPLETE.get()) client.player.closeContainer();
                return;
            }
            if (SOYUZ_MENU_OBSERVED.get() && SOYUZ_MENU_SCREENSHOT_COMPLETE.get()
                    && client.screen == null) {
                scheduleCapsuleMenuTeleport(client.getSingleplayerServer(), client.player.getUUID());
                if (CAPSULE_MENU_TELEPORT_COMPLETE.get()) openCapsuleMenuFromRealClient(client);
            }
            if (client.screen instanceof GUISoyuzCapsule) {
                client.player.closeContainer();
                CAPSULE_MENU_OBSERVED.set(true);
                return;
            }
        }

    }

    /** Runs before every early-return path, including an open but stalled GUI. */
    private static boolean stopAfterTimeout(Minecraft client) {
        if (elapsedTicks >= TIMEOUT_TICKS) {
            finished = true;
            MainRegistry.LOGGER.error(
                    "HBM_CLIENT_SMOKE_FAIL timeout player={} level={} integratedServer={} mutation={} "
                            + "defused={} bombModels={} pad={} launched={} entity={} track={} rendered={} "
                            + "soyuzLauncher={} soyuzLaunched={} soyuzEntity={} soyuzRendered={} "
                            + "sirenLoop={} bombMenu={} soyuzCountdownLoop={} soyuzMenu={} soyuzGuiShot={} "
                            + "tsarMenu={} tsarGuiShot={} "
                            + "missileDefinitions={} missileAssembler={} "
                            + "capsuleMenuSent={} flashRendered={} "
                            + "flashScreenshot={} screenshot={} screen={}",
                    client.player != null, client.level != null,
                    client.getSingleplayerServer() != null, SERVER_MUTATION_COMPLETE.get(),
                    SERVER_DEFUSE_COMPLETE.get(), VERIFIED_MODELS.get(),
                    MISSILE_PAD_OBSERVED.get(), SERVER_MISSILE_LAUNCHED.get(),
                    CLIENT_MISSILE_ENTITY_OBSERVED.get(), CLIENT_MISSILE_TRACK_OBSERVED.get(),
                    CLIENT_MISSILE_RENDERED.get(), SOYUZ_LAUNCHER_OBSERVED.get(),
                    SERVER_SOYUZ_LAUNCHED.get(), CLIENT_SOYUZ_ENTITY_OBSERVED.get(),
                    CLIENT_SOYUZ_RENDERED.get(), SIREN_LOOP_OBSERVED.get(), BOMB_MENU_OBSERVED.get(),
                    SOYUZ_COUNTDOWN_LOOP_OBSERVED.get(), SOYUZ_MENU_OBSERVED.get(),
                    SOYUZ_MENU_SCREENSHOT_COMPLETE.get(), TSAR_MENU_OBSERVED.get(),
                    TSAR_MENU_SCREENSHOT_COMPLETE.get(), MissilePartDefinitionManager.clientSnapshotSize(),
                    MISSILE_ASSEMBLER_BUILD_OBSERVED.get(),
                    CAPSULE_MENU_INTERACTION_SENT.get(),
                    ModEventHandlerClient.nuclearFlashRenderedFrames() > NUCLEAR_FLASH_RENDER_BASELINE.get(),
                    NUCLEAR_FLASH_SCREENSHOT_COMPLETE.get(), SCREENSHOT_COMPLETE.get(),
                    client.screen == null ? "none" : client.screen.getClass().getSimpleName());
            client.stop();
            MainRegistry.LOGGER.error("HBM_CLIENT_SMOKE_TIMEOUT_STATE {}",initialInteractionDiagnostics(client));
            return true;
        }
        return false;
    }

    private static boolean acknowledgeInitialMotion(Minecraft client) {
        if (INITIAL_MOTION_ACKNOWLEDGED.get()) return true;
        BlockPos battery=BATTERY_POSITION.get();
        if (battery==null) return false;
        BlockPos anchor=battery.north(2);
        if (client.player.distanceToSqr(Vec3.atBottomCenterOf(anchor))>1) {
            if (++initialAnchorWaitTicks>200) throw new AssertionError("Initial gallery teleport was not acknowledged: "+initialInteractionDiagnostics(client));
            return false;
        }
        // noGravity does not cancel residual velocity from the loading-world fall.
        // This is a one-time QA camera acknowledgment, never a corrective teleport loop.
        client.player.setNoGravity(true);
        client.player.setDeltaMovement(Vec3.ZERO);
        client.player.fallDistance=0;
        INITIAL_MOTION_ACKNOWLEDGED.set(true);
        MainRegistry.LOGGER.info("HBM_CLIENT_INITIAL_ANCHOR_ACK actualSurvival={} realFooting=true {}",client.gameMode.getPlayerMode()==net.minecraft.world.level.GameType.SURVIVAL,initialInteractionDiagnostics(client));
        return true;
    }

    private static String initialInteractionDiagnostics(Minecraft client) {
        var server=client.getSingleplayerServer();
        var player=server==null||client.player==null?null:server.getPlayerList().getPlayer(client.player.getUUID());
        return "clientPos="+(client.player==null?"none":client.player.position())+" clientMotion="+(client.player==null?"none":client.player.getDeltaMovement())+" clientNoGravity="+(client.player!=null&&client.player.isNoGravity())+" serverPos="+(player==null?"none":player.position())+" serverMotion="+(player==null?"none":player.getDeltaMovement())+" serverNoGravity="+(player!=null&&player.isNoGravity())+" serverMenu="+(player==null?"none":player.containerMenu.getClass().getSimpleName())+" screen="+(client.screen==null?"none":client.screen.getClass().getSimpleName())+" n2Shot="+BOMB_MENU_SCREENSHOT_COMPLETE.get()+" tsarSent="+TSAR_MENU_INTERACTION_SENT.get()+" tsarObserved="+TSAR_MENU_OBSERVED.get()+" fissionProbe="+TSAR_FISSION_PROBE_SCHEDULED.get()+" fissionBadge="+TSAR_FISSION_BADGE_OBSERVED.get()+" fusionRestored="+TSAR_FUSION_RESTORED.get()+" tsarShot="+TSAR_MENU_SCREENSHOT_COMPLETE.get()+" soyuzSent="+SOYUZ_MENU_INTERACTION_SENT.get()+" soyuzObserved="+SOYUZ_MENU_OBSERVED.get()+" soyuzResult="+soyuzClickResult+" capsuleSent="+CAPSULE_MENU_INTERACTION_SENT.get()+" capsuleObserved="+CAPSULE_MENU_OBSERVED.get()+" capsuleResult="+capsuleClickResult+" capsulePos="+SOYUZ_CAPSULE_POSITION.get();
    }

    private static void checkInitialMenuDeadlines(Minecraft client) {
        if(SOYUZ_MENU_INTERACTION_SENT.get()&&!SOYUZ_MENU_OBSERVED.get()&&elapsedTicks-soyuzClickTick>100)
            throw new AssertionError("Real Soyuz menu did not acknowledge its one physical use packet: "+initialInteractionDiagnostics(client));
        if(CAPSULE_MENU_INTERACTION_SENT.get()&&!CAPSULE_MENU_OBSERVED.get()&&elapsedTicks-capsuleClickTick>100)
            throw new AssertionError("Real capsule menu did not acknowledge its one physical use packet: "+initialInteractionDiagnostics(client));
    }

    private static boolean initialMenuPositionReady(Minecraft client,BlockPos position,boolean capsule) {
        Vec3 expected=new Vec3(position.getX()+.5,position.getY()+2,position.getZ()+5.5);
        boolean ready=client.player.position().distanceToSqr(expected)<=.0625&&client.level.hasChunkAt(position)
                &&(capsule?client.level.getBlockEntity(position) instanceof SoyuzCapsuleBlockEntity
                          :client.level.getBlockEntity(position) instanceof SoyuzLauncherBlockEntity);
        if(!ready) {
            int waited=capsule?++capsuleAnchorWaitTicks:++soyuzAnchorWaitTicks;
            if(waited>200)throw new AssertionError("Real "+(capsule?"capsule":"Soyuz")+" teleport/chunk/BE acknowledgment timed out expected="+expected+" "+initialInteractionDiagnostics(client));
        }
        return ready;
    }

    private static void verifyAndCaptureNuclearFlash(Minecraft client) {
        if (elapsedTicks - nuclearFlashTriggerTick < 1
                || ModEventHandlerClient.nuclearFlashRenderedFrames()
                <= NUCLEAR_FLASH_RENDER_BASELINE.get()) {
            return;
        }
        if (NUCLEAR_FLASH_SCREENSHOT_SCHEDULED.compareAndSet(false, true)) {
            Screenshot.grab(client.gameDirectory, "hbm-client-smoke-nuclear-flash.png",
                    client.getMainRenderTarget(), message -> {
                        MainRegistry.LOGGER.info("HBM client smoke nuclear-flash screenshot: {}",
                                message.getString());
                        NUCLEAR_FLASH_SCREENSHOT_COMPLETE.set(true);
                    });
            return;
        }
        if (!NUCLEAR_FLASH_SCREENSHOT_COMPLETE.get()) return;

        finished = true;
        MainRegistry.LOGGER.info(
                "HBM_CLIENT_SMOKE_PASS player={} battery={} bomb={} soyuzLauncher={} soyuzCapsule={} "
                        + "deathRayFrequency={} inventory=true fe=true "
                        + "bombReady=true armedSync=true defuseSync=true menuInteraction=true "
                        + "missileAssemblerInteraction=true "
                        + "bombModels={} missileModels={} missilePartModels={} customItemRendered=true "
                        + "launchPadSync=true missileEntity=true missileTrack=true "
                        + "customMissileRendered=true satelliteModels={} soyuzLauncherSync=true "
                        + "soyuzEntity=true soyuzRendered=true soyuzCountdownLoop=true "
                        + "tsarComponentOverlays=true tsarFissionBadge=true tsarFusionBadge=true "
                        + "tsarGuiScreenshot=true "
                        + "soyuzMenuInteraction=true soyuzGuiScreenshot=true "
                        + "soyuzCapsuleMenuInteraction=true nuclearFlash=true "
                        + "sirenLoop=true screenshot=true bombGuiScreenshot=true "
                        + "missileDefinitions={} renderedWorldTicks={} assemblerRecipes={}",
                client.player.getGameProfile().getName(), BATTERY_POSITION.get(), BOMB_POSITION.get(),
                SOYUZ_LAUNCHER_POSITION.get(), SOYUZ_CAPSULE_POSITION.get(), SATELLITE_FREQUENCY.get(),
                VERIFIED_MODELS.get(), VERIFIED_MISSILE_MODELS.get(),
                VERIFIED_MISSILE_PART_MODELS.get(), VERIFIED_SATELLITE_MODELS.get(),
                MissilePartDefinitionManager.clientSnapshotSize(), renderedWorldTicks,
                client.level.getRecipeManager().getAllRecipesFor(AssemblerRecipe.Type.INSTANCE).size());
        client.stop();
    }

    private static boolean clientObservedMissileDefinitions(Minecraft client) {
        if (MISSILE_DEFINITIONS_OBSERVED.get()) return true;
        if (MissilePartDefinitionManager.clientSnapshotGeneration() <= 0
                || MissilePartDefinitionManager.clientSnapshotSize() < MissilePartIds.ALL.size()) {
            return false;
        }

        for (String path : MissilePartIds.ALL) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, path);
            var supplier = ModItems.MISSILE_PART_ITEMS.get(path);
            if (supplier == null || !(supplier.get() instanceof MissilePartItem part)
                    || MissilePartDefinitionManager.find(id).isEmpty()) {
                throw new AssertionError("Client missile-part snapshot is missing " + id);
            }
            List<net.minecraft.network.chat.Component> description = new ArrayList<>();
            part.appendHoverText(new ItemStack(part), client.level, description, TooltipFlag.Default.NORMAL);
            if (description.size() < 3) {
                throw new AssertionError("Client missile-part description was not restored for " + id
                        + ": " + description);
            }
        }

        MISSILE_DEFINITIONS_OBSERVED.set(true);
        MainRegistry.LOGGER.info(
                "HBM client smoke received and described {} authoritative missile parts",
                MissilePartDefinitionManager.clientSnapshotSize());
        return true;
    }

    private static void scheduleServerMutation(MinecraftServer server, UUID playerId) {
        if (!MUTATION_SCHEDULED.compareAndSet(false, true)) return;
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player == null) {
                MUTATION_SCHEDULED.set(false);
                return;
            }

            BlockPos originalPosition = player.blockPosition();
            // The disposable client save is seeded from the completed GameTest
            // world. Keep the visual/interaction gallery well outside every
            // test structure and persisted detonation so those jobs cannot
            // destroy the smoke fixture while the client is loading assets.
            BlockPos origin = new BlockPos(originalPosition.getX() + 2_048, 70,
                    originalPosition.getZ() + 2_048);
            BlockPos interactionOrigin = origin.above(4);
            BlockPos position = interactionOrigin.relative(Direction.SOUTH, 2);
            BlockPos bombPosition = interactionOrigin.relative(Direction.SOUTH, 3);
            // Keep this outside the N2 mine's tall 2x2 dummy-block footprint.
            BlockPos tsarPosition = interactionOrigin.relative(Direction.EAST, 4);
            BlockPos missileAssemblerPosition = interactionOrigin.relative(Direction.WEST, 3);
            BlockPos launchPadPosition = origin.offset(0, 0, -7);
            BlockPos soyuzLauncherPosition = origin.offset(18, 0, -20);
            BlockPos soyuzCapsulePosition = origin.offset(24, 0, -20);
            BlockPos sirenPosition = origin.offset(-18, 0, -7);
            player.serverLevel().setDayTime(6_000L);
            player.serverLevel().setWeatherParameters(0, 0, false, false);
            for (int x = -30; x <= 30; x++) {
                for (int z = -45; z <= -7; z++) {
                    player.serverLevel().setBlock(origin.offset(x, -1, z),
                            Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), 2);
                    for (int y = 0; y <= 9; y++) {
                        player.serverLevel().setBlock(origin.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
            player.serverLevel().setBlockAndUpdate(position, ModBlocks.MACHINE_BATTERY.get().defaultBlockState());
            player.serverLevel().setBlockAndUpdate(bombPosition, ModBlocks.NUKE_N2.get().defaultBlockState());
            player.serverLevel().setBlockAndUpdate(tsarPosition, ModBlocks.NUKE_TSAR.get().defaultBlockState());
            player.serverLevel().setBlockAndUpdate(missileAssemblerPosition,
                    ModBlocks.MACHINE_MISSILE_ASSEMBLY.get().defaultBlockState());
            player.serverLevel().setBlockAndUpdate(launchPadPosition, ModBlocks.LAUNCH_PAD.get().defaultBlockState());
            player.serverLevel().setBlockAndUpdate(
                    soyuzLauncherPosition, ModBlocks.SOYUZ_LAUNCHER.get().defaultBlockState());
            player.serverLevel().setBlockAndUpdate(
                    soyuzCapsulePosition, ModBlocks.SOYUZ_CAPSULE.get().defaultBlockState());
            player.serverLevel().setBlockAndUpdate(
                    sirenPosition, ModBlocks.MACHINE_SIREN.get().defaultBlockState());
            player.serverLevel().setBlockAndUpdate(sirenPosition.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            if (!player.serverLevel().getBlockState(sirenPosition).getValue(SirenBlock.POWERED)) {
                throw new AssertionError("Client smoke siren did not enter its powered state");
            }
            DataDrivenBombBlockEntity bomb = (DataDrivenBombBlockEntity) player.serverLevel().getBlockEntity(bombPosition);
            BombDefinition definition = BombDefinitionManager.require(
                    ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "n2_mine"));
            for (int slot = 0; slot < definition.slotCount(); slot++) {
                bomb.setItem(slot, new ItemStack(BuiltInRegistries.ITEM.get(
                        definition.fixedComponents().get(slot).get(0))));
            }
            if (!bomb.arm()) throw new AssertionError("Client smoke N2 failed to arm on integrated server");
            DataDrivenBombBlockEntity tsar = (DataDrivenBombBlockEntity) player.serverLevel()
                    .getBlockEntity(tsarPosition);
            BombDefinition tsarDefinition = BombDefinitionManager.require(
                    ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "tsar_bomba"));
            for (int slot = 0; slot < tsarDefinition.slotCount(); slot++) {
                tsar.setItem(slot, new ItemStack(BuiltInRegistries.ITEM.get(
                        tsarDefinition.fixedComponents().get(slot).get(0))));
            }
            if (!tsar.isReady()) {
                throw new AssertionError("Client smoke Tsar rejected its complete fission/fusion load");
            }

            if (!(player.serverLevel().getBlockEntity(missileAssemblerPosition)
                    instanceof MissileAssemblyBlockEntity missileAssembler)) {
                throw new AssertionError("Client smoke missile assembler did not create its block entity");
            }
            missileAssembler.getInventory().setStackInSlot(MissileAssemblyBlockEntity.SLOT_CHIP,
                    missilePartStack("mp_c_5"));
            missileAssembler.getInventory().setStackInSlot(MissileAssemblyBlockEntity.SLOT_WARHEAD,
                    missilePartStack("mp_warhead_15_n2"));
            missileAssembler.getInventory().setStackInSlot(MissileAssemblyBlockEntity.SLOT_FUSELAGE,
                    missilePartStack("mp_fuselage_15_solid"));
            missileAssembler.getInventory().setStackInSlot(MissileAssemblyBlockEntity.SLOT_THRUSTER,
                    missilePartStack("mp_thruster_15_solid"));
            missileAssembler.setEnergyStored(MissileAssemblyBlockEntity.ENERGY_CAPACITY);
            if (!missileAssembler.canBuild() || missileAssembler.stabilityState() != -1) {
                throw new AssertionError("Client smoke exact size-15 N2 stack was not server-valid: "
                        + missileAssembler.validateInputs().status());
            }
            missileAssembler.setChanged();

            CustomMissileData missileData = smokeMissileData();
            if (!missileData.resolve().valid()) {
                throw new AssertionError("Client smoke custom missile definition is not valid");
            }
            ItemStack customMissile = new ItemStack(ModItems.MISSILE_CUSTOM.get());
            missileData.writeToStack(customMissile);
            if (!(player.serverLevel().getBlockEntity(launchPadPosition) instanceof LaunchPadBlockEntity pad)) {
                throw new AssertionError("Client smoke launch pad did not create its block entity");
            }
            pad.getInventory().setStackInSlot(LaunchPadBaseBlockEntity.SLOT_MISSILE, customMissile.copy());
            pad.setEnergyStored(100_000L);
            pad.getTanks()[0].setTankType(ModFluids.KEROSENE.getSource());
            pad.getTanks()[1].setTankType(ModFluids.PEROXIDE.getSource());
            IFluidHandler fluidHandler = pad.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH)
                    .orElseThrow(() -> new AssertionError("Client smoke launch pad exposed no fluid capability"));
            if (fluidHandler.fill(new FluidStack(ModFluids.KEROSENE.getSource(), 2_500),
                    IFluidHandler.FluidAction.EXECUTE) != 2_500
                    || fluidHandler.fill(new FluidStack(ModFluids.PEROXIDE.getSource(), 2_500),
                    IFluidHandler.FluidAction.EXECUTE) != 2_500
                    || !pad.canLaunch()) {
                throw new AssertionError("Client smoke launch pad rejected its FE/fuel/oxidizer load");
            }
            pad.setChanged();

            if (!(player.serverLevel().getBlockEntity(soyuzLauncherPosition)
                    instanceof SoyuzLauncherBlockEntity soyuzLauncher)) {
                throw new AssertionError("Client smoke Soyuz launcher did not create its block entity");
            }
            int satelliteFrequency = 96_000;
            SatelliteManager satelliteManager = SatelliteManager.get(server);
            while (satelliteFrequency <= SatelliteManager.MAX_FREQUENCY
                    && satelliteManager.isFreqTaken(satelliteFrequency)) {
                satelliteFrequency++;
            }
            if (satelliteFrequency > SatelliteManager.MAX_FREQUENCY) {
                throw new AssertionError("Client smoke could not allocate a free satellite frequency");
            }
            ItemStack deathRay = new ItemStack(ModItems.SAT_LASER.get());
            ISatChip.setFreqS(deathRay, satelliteFrequency);
            soyuzLauncher.getInventory().setStackInSlot(SoyuzLauncherBlockEntity.SLOT_ROCKET,
                    new ItemStack(SoyuzLauncherBlockEntity.rocketItem()));
            soyuzLauncher.getInventory().setStackInSlot(SoyuzLauncherBlockEntity.SLOT_SATELLITE, deathRay);
            soyuzLauncher.setEnergyStored(soyuzLauncher.getPowerRequired());
            IFluidHandler soyuzFluids = soyuzLauncher
                    .getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH)
                    .orElseThrow(() -> new AssertionError("Client smoke Soyuz launcher exposed no fluid capability"));
            if (soyuzFluids.fill(new FluidStack(ModFluids.KEROSENE.getSource(), 128_000),
                    IFluidHandler.FluidAction.EXECUTE) != 128_000
                    || soyuzFluids.fill(new FluidStack(ModFluids.OXYGEN.getSource(), 128_000),
                    IFluidHandler.FluidAction.EXECUTE) != 128_000
                    || !soyuzLauncher.canLaunch()) {
                throw new AssertionError("Client smoke Soyuz rejected its FE/kerosene/oxygen/Death Ray load");
            }
            soyuzLauncher.startCountdown();
            soyuzLauncher.setChanged();

            if (!(player.serverLevel().getBlockEntity(soyuzCapsulePosition)
                    instanceof SoyuzCapsuleBlockEntity soyuzCapsule)) {
                throw new AssertionError("Client smoke Soyuz capsule did not create its block entity");
            }
            List<ItemStack> returnedCargo = new ArrayList<>();
            for (int slot = 0; slot <= SoyuzCapsuleBlockEntity.CARGO_END; slot++) {
                returnedCargo.add(ItemStack.EMPTY);
            }
            returnedCargo.set(5, new ItemStack(net.minecraft.world.item.Items.DIAMOND, 7));
            soyuzCapsule.storeLandingCargo(returnedCargo);

            player.getInventory().selected = 0;
            player.setItemInHand(InteractionHand.MAIN_HAND, customMissile.copy());
            player.getInventory().setItem(1, new ItemStack(ModBlocks.MACHINE_BATTERY.get()));
            player.getInventory().setItem(2, new ItemStack(ModBlocks.NUKE_N2.get()));
            player.getInventory().setItem(3, deathRay.copy());
            player.getInventory().setItem(4, new ItemStack(ModBlocks.SOYUZ_LAUNCHER.get()));
            player.getInventory().setItem(5, new ItemStack(SoyuzLauncherBlockEntity.rocketItem()));
            player.inventoryMenu.broadcastChanges();

            List<BlockPos> gallery = new ArrayList<>();
            int[][] offsets = {
                    {-14, -14}, {-7, -14}, {0, -14}, {7, -14}, {14, -14},
                    {-12, -25}, {-4, -25}, {4, -25}, {12, -25},
                    {-6, -36}, {6, -36}
            };
            List<Block> galleryBlocks = canonicalBombBlocks();
            for (int index = 0; index < galleryBlocks.size(); index++) {
                BlockPos galleryPosition = origin.offset(offsets[index][0], 0, offsets[index][1]);
                player.serverLevel().setBlockAndUpdate(galleryPosition,
                        galleryBlocks.get(index).defaultBlockState());
                gallery.add(galleryPosition.immutable());
            }
            // Face north toward the three-row legacy-model gallery. The bomb
            // GUI interaction below targets its block directly and does not
            // depend on the camera remaining pointed at it.
            player.setNoGravity(true);
            player.setInvulnerable(true);
            for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)
                player.serverLevel().setBlockAndUpdate(interactionOrigin.offset(dx,-1,dz),Blocks.STONE_BRICKS.defaultBlockState());
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance=0;
            player.connection.teleport(origin.getX() + 0.5D, origin.getY() + 4.0D,
                    origin.getZ() + 0.5D, 180F, 8F);
            BATTERY_POSITION.set(position.immutable());
            BOMB_POSITION.set(bombPosition.immutable());
            TSAR_POSITION.set(tsarPosition.immutable());
            MISSILE_ASSEMBLER_POSITION.set(missileAssemblerPosition.immutable());
            LAUNCH_PAD_POSITION.set(launchPadPosition.immutable());
            SOYUZ_LAUNCHER_POSITION.set(soyuzLauncherPosition.immutable());
            SOYUZ_CAPSULE_POSITION.set(soyuzCapsulePosition.immutable());
            SIREN_POSITION.set(sirenPosition.immutable());
            SATELLITE_FREQUENCY.set(satelliteFrequency);
            GALLERY_POSITIONS.set(List.copyOf(gallery));
            SERVER_MUTATION_COMPLETE.set(true);
            MainRegistry.LOGGER.info(
                    "HBM client smoke server mutation sent battery={} bomb={} tsar={} missileAssembler={} launchPad={} "
                            + "soyuzLauncher={} soyuzCapsule={} siren={} deathRayFrequency={} gallery={}",
                    position, bombPosition, tsarPosition, missileAssemblerPosition, launchPadPosition,
                    soyuzLauncherPosition, soyuzCapsulePosition,
                    sirenPosition,
                    satelliteFrequency, gallery.size());
        });
    }

    private static boolean clientObservedPoweredSiren(Minecraft client) {
        if (SIREN_LOOP_OBSERVED.get()) return true;
        BlockPos position = SIREN_POSITION.get();
        if (position == null || client.level == null) return false;
        var state = client.level.getBlockState(position);
        if (!state.is(ModBlocks.MACHINE_SIREN.get()) || !state.getValue(SirenBlock.POWERED)
                || !ClientSoundManager.isSoundActive(position, "machine")) {
            return false;
        }
        SIREN_LOOP_OBSERVED.set(true);
        MainRegistry.LOGGER.info("HBM client smoke observed powered siren loop at {}", position);
        return true;
    }

    private static boolean clientObservedMissilePadAndModels(Minecraft client) {
        if (MISSILE_PAD_OBSERVED.get()) return true;
        BlockPos position = LAUNCH_PAD_POSITION.get();
        if (position == null || client.level == null || client.player == null
                || !(client.level.getBlockEntity(position) instanceof LaunchPadBaseBlockEntity pad)) {
            return false;
        }
        ItemStack preview = pad.getMissilePreviewStack();
        CustomMissileData previewData = CustomMissileData.fromStack(preview).orElse(null);
        CustomMissileData heldData = CustomMissileData.fromStack(
                client.player.getItemInHand(InteractionHand.MAIN_HAND)).orElse(null);
        if (!smokeMissileData().equals(previewData) || !smokeMissileData().equals(heldData)
                || CustomMissileRenderer.successfulItemRenderCount() <= 0L
                || CustomMissileRenderer.successfulWorldRenderCount() <= 0L) {
            return false;
        }
        if (pad.getTanks()[0].getFill() != 2_500 || pad.getTanks()[1].getFill() != 2_500
                || pad.getFuelState() != 1 || pad.getOxidizerState() != 1) return false;
        MainRegistry.LOGGER.info("HBM_MODULAR_MISSILE_PAD_CLIENT_PASS realUpdateTag=true kerosene2500=true peroxide2500=true readyGauges=true");

        BakedModel missing = client.getModelManager().getMissingModel();
        var fixedModels = MissileRenderRegistry.all();
        if (fixedModels.size() != EXPECTED_MISSILE_MODELS) {
            throw new AssertionError("Expected " + EXPECTED_MISSILE_MODELS
                    + " fixed missile models, found " + fixedModels.size());
        }
        int seed = 0;
        for (var entry : fixedModels.entrySet()) {
            BakedModel model = client.getItemRenderer().getModel(
                    new ItemStack(entry.getKey()), client.level, client.player, seed++);
            if (model == missing || model.getQuads(null, null, RandomSource.create(seed)).isEmpty()) {
                throw new AssertionError("Missing/empty baked missile model for "
                        + BuiltInRegistries.ITEM.getKey(entry.getKey()));
            }
        }

        var partModels = MissilePartRenderCatalog.all();
        if (partModels.size() != EXPECTED_PHYSICAL_PART_MODELS) {
            throw new AssertionError("Expected " + EXPECTED_PHYSICAL_PART_MODELS
                    + " physical missile-part models, found " + partModels.size());
        }
        for (ResourceLocation partId : partModels.keySet()) {
            var item = BuiltInRegistries.ITEM.get(partId);
            if (!(item instanceof MissilePartItem)) {
                throw new AssertionError("Physical missile-part model has no item: " + partId);
            }
            BakedModel model = client.getItemRenderer().getModel(
                    new ItemStack(item), client.level, client.player, seed++);
            if (model == missing || model.getQuads(null, null, RandomSource.create(seed)).isEmpty()) {
                throw new AssertionError("Missing/empty baked physical missile-part model for " + partId);
            }
        }

        VERIFIED_MISSILE_MODELS.set(fixedModels.size());
        VERIFIED_MISSILE_PART_MODELS.set(partModels.size());
        MISSILE_PAD_OBSERVED.set(true);
        MainRegistry.LOGGER.info(
                "HBM client smoke verified {} fixed missile and {} physical missile-part models",
                fixedModels.size(), partModels.size());
        return true;
    }

    private static void scheduleServerMissileLaunch(MinecraftServer server) {
        if (!MISSILE_LAUNCH_SCHEDULED.compareAndSet(false, true)) return;
        server.execute(() -> {
            BlockPos position = LAUNCH_PAD_POSITION.get();
            if (position == null || !(server.overworld().getBlockEntity(position) instanceof LaunchPadBlockEntity pad)) {
                throw new AssertionError("Client smoke launch pad disappeared before launch");
            }
            if (!pad.launchToCoordinate(position.getX() + 500, position.getZ())) {
                throw new AssertionError("Client smoke launch pad rejected a fully fueled custom missile");
            }
            List<CustomMissileEntity> missiles = server.overworld().getEntitiesOfClass(
                    CustomMissileEntity.class, new AABB(position).inflate(12));
            if (missiles.size() != 1) {
                throw new AssertionError("Client smoke launch created " + missiles.size()
                        + " nearby custom missile entities");
            }
            MISSILE_ENTITY_ID.set(missiles.get(0).getId());
            SERVER_MISSILE_LAUNCHED.set(true);
            MainRegistry.LOGGER.info("HBM client smoke launched custom missile entity={} from {}",
                    missiles.get(0).getId(), position);
        });
    }

    private static void clientObservedLaunchedMissile(Minecraft client) {
        if (CLIENT_MISSILE_RENDERED.get() || client.level == null) return;
        int entityId = MISSILE_ENTITY_ID.get();
        Entity entity = entityId < 0 ? null : client.level.getEntity(entityId);
        BlockPos padPosition = LAUNCH_PAD_POSITION.get();
        boolean padCleared = padPosition != null
                && client.level.getBlockEntity(padPosition) instanceof LaunchPadBaseBlockEntity pad
                && pad.getMissilePreviewStack().isEmpty();
        if (!(entity instanceof CustomMissileEntity custom) || !padCleared
                || !custom.getMissileData().filter(smokeMissileData()::equals).isPresent()) {
            return;
        }
        CLIENT_MISSILE_ENTITY_OBSERVED.set(true);
        if (!MissileTrackClient.hasActiveTrack(entityId)) return;
        CLIENT_MISSILE_TRACK_OBSERVED.set(true);

        long renders = CustomMissileRenderer.successfulWorldRenderCount();
        long baseline = MISSILE_RENDER_BASELINE.get();
        if (baseline < 0L) {
            MISSILE_RENDER_BASELINE.compareAndSet(-1L, renders);
            return;
        }
        if (renders > baseline) {
            CLIENT_MISSILE_RENDERED.set(true);
            MainRegistry.LOGGER.info(
                    "HBM client smoke observed synchronized custom missile entity={}, track=true, renders={}",
                    entityId, renders - baseline);
        }
    }

    private static boolean clientObservedSoyuzLauncherAndModels(Minecraft client) {
        if (SOYUZ_LAUNCHER_OBSERVED.get()) return true;
        BlockPos position = SOYUZ_LAUNCHER_POSITION.get();
        if (position == null || client.level == null || client.player == null
                || !(client.level.getBlockEntity(position) instanceof SoyuzLauncherBlockEntity launcher)) {
            return false;
        }
        ItemStack payload = launcher.getInventory().getStackInSlot(SoyuzLauncherBlockEntity.SLOT_SATELLITE);
        if (!launcher.hasRocket() || !payload.is(ModItems.SAT_LASER.get())
                || ISatChip.getFreqS(payload) != SATELLITE_FREQUENCY.get()
                || !launcher.hasFuel() || !launcher.hasOxy() || !launcher.hasPower()
                || !launcher.canLaunch()
                || SoyuzLauncherRenderer.successfulWorldRenderCount() <= 0L) {
            return false;
        }

        Satellite.register();
        if (Satellite.types().size() != EXPECTED_SATELLITE_MODELS) {
            throw new AssertionError("Expected " + EXPECTED_SATELLITE_MODELS
                    + " satellite payload models, found " + Satellite.types().size());
        }
        BakedModel missing = client.getModelManager().getMissingModel();
        int seed = 10_000;
        for (Satellite.Type type : Satellite.types()) {
            BakedModel model = client.getItemRenderer().getModel(
                    new ItemStack(type.payloadItem()), client.level, client.player, seed++);
            if (model == missing || model.getQuads(null, null, RandomSource.create(seed)).isEmpty()) {
                throw new AssertionError("Missing/empty baked satellite payload model for " + type.id());
            }
        }

        VERIFIED_SATELLITE_MODELS.set(Satellite.types().size());
        SOYUZ_LAUNCHER_OBSERVED.set(true);
        MainRegistry.LOGGER.info(
                "HBM client smoke verified synchronized Soyuz launcher and {} satellite payload models",
                Satellite.types().size());
        return true;
    }

    private static boolean clientObservedSoyuzCountdownLoop() {
        if (SOYUZ_COUNTDOWN_LOOP_OBSERVED.get()) return true;
        BlockPos position = SOYUZ_LAUNCHER_POSITION.get();
        if (position != null && ClientSoundManager.isSoundActive(position, "machine")) {
            SOYUZ_COUNTDOWN_LOOP_OBSERVED.set(true);
            MainRegistry.LOGGER.info("HBM client smoke observed legacy Soyuz ready loop at {}", position);
            return true;
        }
        return false;
    }

    private static void scheduleServerSoyuzLaunch(MinecraftServer server) {
        if (!SOYUZ_LAUNCH_SCHEDULED.compareAndSet(false, true)) return;
        server.execute(() -> {
            BlockPos position = SOYUZ_LAUNCHER_POSITION.get();
            if (position == null || !(server.overworld().getBlockEntity(position)
                    instanceof SoyuzLauncherBlockEntity launcher)) {
                throw new AssertionError("Client smoke Soyuz launcher disappeared before launch");
            }
            if (!launcher.canLaunch()) {
                throw new AssertionError("Client smoke synchronized Soyuz became unready before launch");
            }
            SOYUZ_RENDER_BASELINE.set(SoyuzEntityRenderer.successfulWorldRenderCount());
            CompoundTag launchNow = launcher.saveWithoutMetadata();
            launchNow.putBoolean("soyuz_starting", true);
            launchNow.putInt("soyuz_countdown", 0);
            launcher.load(launchNow);
            SoyuzLauncherBlockEntity.serverTick(
                    server.overworld(), position, launcher.getBlockState(), launcher);

            List<SoyuzEntity> rockets = server.overworld().getEntitiesOfClass(
                    SoyuzEntity.class, new AABB(position).inflate(12));
            if (rockets.size() != 1) {
                throw new AssertionError("Client smoke launch created " + rockets.size()
                        + " nearby Soyuz entities");
            }
            SOYUZ_ENTITY_ID.set(rockets.get(0).getId());
            SERVER_SOYUZ_LAUNCHED.set(true);
            MainRegistry.LOGGER.info("HBM client smoke launched Death Ray Soyuz entity={} from {}",
                    rockets.get(0).getId(), position);
        });
    }

    private static void clientObservedLaunchedSoyuz(Minecraft client) {
        if (CLIENT_SOYUZ_RENDERED.get() || client.level == null) return;
        int entityId = SOYUZ_ENTITY_ID.get();
        Entity entity = entityId < 0 ? null : client.level.getEntity(entityId);
        BlockPos launcherPosition = SOYUZ_LAUNCHER_POSITION.get();
        boolean payloadConsumed = launcherPosition != null
                && client.level.getBlockEntity(launcherPosition) instanceof SoyuzLauncherBlockEntity launcher
                && !launcher.hasRocket()
                && launcher.getInventory().getStackInSlot(SoyuzLauncherBlockEntity.SLOT_SATELLITE).isEmpty();
        if (!(entity instanceof SoyuzEntity) || !payloadConsumed) return;
        CLIENT_SOYUZ_ENTITY_OBSERVED.set(true);
        long renders = SoyuzEntityRenderer.successfulWorldRenderCount();
        if (renders > SOYUZ_RENDER_BASELINE.get()) {
            CLIENT_SOYUZ_RENDERED.set(true);
            MainRegistry.LOGGER.info(
                    "HBM client smoke observed synchronized and rendered Soyuz entity={} renders={}",
                    entityId, renders - SOYUZ_RENDER_BASELINE.get());
        }
    }

    private static boolean clientObservedArmedBomb(Minecraft client) {
        BlockPos position = BATTERY_POSITION.get();
        BlockPos bombPosition = BOMB_POSITION.get();
        if (position == null || bombPosition == null || client.level == null || client.player == null) return false;
        boolean inventorySynced = client.player.getInventory().items.stream()
                .anyMatch(stack -> stack.is(ModBlocks.MACHINE_BATTERY.get().asItem()));
        if (!inventorySynced || !client.level.getBlockState(position).is(ModBlocks.MACHINE_BATTERY.get())) {
            return false;
        }
        if (!(client.level.getBlockEntity(position) instanceof MachineBatteryBlockEntity battery)) {
            return false;
        }
        boolean recipesSynced = client.level.getRecipeManager()
                .getAllRecipesFor(AssemblerRecipe.Type.INSTANCE).size() >= 180;
        if (!(client.level.getBlockEntity(bombPosition) instanceof DataDrivenBombBlockEntity bomb)) return false;
        return recipesSynced && battery.getCapability(ForgeCapabilities.ENERGY, Direction.NORTH).isPresent()
                && bomb.isReady() && bomb.isArmed() && bomb.fuseRemaining() > 0;
    }

    private static void scheduleServerDefuse(MinecraftServer server) {
        if (!DEFUSE_SCHEDULED.compareAndSet(false, true)) return;
        server.execute(() -> {
            BlockPos position = BOMB_POSITION.get();
            if (position == null || !(server.overworld().getBlockEntity(position) instanceof DataDrivenBombBlockEntity bomb)) {
                throw new AssertionError("Client smoke bomb disappeared before defusing");
            }
            if (!bomb.disarm()) throw new AssertionError("Client smoke bomb failed safe defusing");
            SERVER_DEFUSE_COMPLETE.set(true);
        });
    }

    private static boolean clientObservedDefusedBomb(Minecraft client) {
        BlockPos position = BOMB_POSITION.get();
        return position != null && client.level != null
                && client.level.getBlockEntity(position) instanceof DataDrivenBombBlockEntity bomb
                && bomb.isReady() && !bomb.isArmed();
    }

    private static boolean clientObservedBombGalleryAndModels(Minecraft client) {
        List<BlockPos> positions = GALLERY_POSITIONS.get();
        if (positions == null || client.level == null || client.player == null) return false;
        List<Block> blocks = canonicalBombBlocks();
        if (positions.size() != blocks.size()) return false;
        for (int index = 0; index < blocks.size(); index++) {
            if (!client.level.getBlockState(positions.get(index)).is(blocks.get(index))) return false;
        }
        if (VERIFIED_MODELS.get() == blocks.size()) return true;

        BakedModel missing = client.getModelManager().getMissingModel();
        for (int index = 0; index < blocks.size(); index++) {
            Block block = blocks.get(index);
            BakedModel blockModel = client.getBlockRenderer().getBlockModel(
                    client.level.getBlockState(positions.get(index)));
            BakedModel itemModel = client.getItemRenderer().getModel(
                    new ItemStack(block), client.level, client.player, index);
            if (blockModel == missing || itemModel == missing) {
                throw new AssertionError("Missing baked block/item model for "
                        + BuiltInRegistries.BLOCK.getKey(block));
            }
        }
        VERIFIED_MODELS.set(blocks.size());
        MainRegistry.LOGGER.info("HBM client smoke verified {} canonical bomb block/item models", blocks.size());
        return true;
    }

    private static void prepareAndCaptureGalleryScreenshot(Minecraft client) {
        if (CAPTURE_PREPARED.compareAndSet(false, true)) {
            client.options.hideGui = true;
            return;
        }
        if (++capturePreparationTicks < 3) return;
        if (!SCREENSHOT_SCHEDULED.compareAndSet(false, true)) return;
        Screenshot.grab(client.gameDirectory, "hbm-client-smoke-gallery.png",
                client.getMainRenderTarget(), message -> {
                    MainRegistry.LOGGER.info("HBM client smoke gallery screenshot: {}", message.getString());
                    SCREENSHOT_COMPLETE.set(true);
                });
    }

    private static void openMissileAssemblerMenuFromRealClient(Minecraft client) {
        if (client.gameMode == null || client.player == null) return;
        BlockPos position = MISSILE_ASSEMBLER_POSITION.get();
        if (position == null || client.player.distanceToSqr(Vec3.atCenterOf(position)) > 64.0D
                || !MISSILE_ASSEMBLER_MENU_INTERACTION_SENT.compareAndSet(false, true)) {
            return;
        }
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(position), Direction.UP, position, false);
        client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
    }

    private static void openBombMenuFromRealClient(Minecraft client) {
        if (!MENU_INTERACTION_SENT.compareAndSet(false, true) || client.gameMode == null || client.player == null) return;
        BlockPos position = BOMB_POSITION.get();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(position), Direction.UP, position, false);
        client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
    }

    private static void openTsarMenuFromRealClient(Minecraft client) {
        if (client.gameMode == null || client.player == null
                || !TSAR_MENU_INTERACTION_SENT.compareAndSet(false, true)) return;
        BlockPos position = TSAR_POSITION.get();
        if (position == null || client.player.distanceToSqr(Vec3.atCenterOf(position)) > 64.0D) {
            TSAR_MENU_INTERACTION_SENT.set(false);
            if(++tsarRangeWaitTicks>100)throw new AssertionError("QA player left real Tsar interaction range after initial anchor acknowledgment: "+initialInteractionDiagnostics(client));
            return;
        }
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(position), Direction.UP, position, false);
        client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
    }

    private static void scheduleTsarFissionProbe(MinecraftServer server) {
        if (!TSAR_FISSION_PROBE_SCHEDULED.compareAndSet(false, true)) return;
        server.execute(() -> {
            BlockPos position = TSAR_POSITION.get();
            if (position == null || !(server.overworld().getBlockEntity(position)
                    instanceof DataDrivenBombBlockEntity tsar)) {
                throw new AssertionError("Client smoke Tsar disappeared before fission-badge probe");
            }
            tsar.setItem(5, ItemStack.EMPTY);
        });
    }

    private static void scheduleTsarFusionRestore(MinecraftServer server) {
        if (!TSAR_FUSION_RESTORE_SCHEDULED.compareAndSet(false, true)) return;
        server.execute(() -> {
            BlockPos position = TSAR_POSITION.get();
            if (position == null || !(server.overworld().getBlockEntity(position)
                    instanceof DataDrivenBombBlockEntity tsar)) {
                throw new AssertionError("Client smoke Tsar disappeared before fusion-stage restore");
            }
            tsar.setItem(5, new ItemStack(ModItems.TSAR_CORE.get()));
            TSAR_FUSION_RESTORED.set(true);
        });
    }

    private static void openSoyuzMenuFromRealClient(Minecraft client) {
        if (client.gameMode == null || client.player == null) return;
        BlockPos position = SOYUZ_LAUNCHER_POSITION.get();
        if (SOYUZ_MENU_INTERACTION_SENT.get()||position==null||!initialMenuPositionReady(client,position,false)
                ||client.player.distanceToSqr(Vec3.atCenterOf(position))>64.0D
                || !SOYUZ_MENU_INTERACTION_SENT.compareAndSet(false, true)) return;
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(position), Direction.UP, position, false);
        var result=client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
        soyuzClickTick=elapsedTicks;soyuzClickResult=result.toString();
        if(!result.consumesAction())throw new AssertionError("Actual Soyuz physical use rejected: "+initialInteractionDiagnostics(client));
        MainRegistry.LOGGER.info("HBM_CLIENT_SOYUZ_MENU_USE exactTeleportPose=true actualChunkAndBe=true realUseResult={} {}",result,initialInteractionDiagnostics(client));
    }

    private static void scheduleSoyuzMenuTeleport(MinecraftServer server, UUID playerId) {
        if (!SOYUZ_MENU_TELEPORT_SCHEDULED.compareAndSet(false, true)) return;
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            BlockPos position = SOYUZ_LAUNCHER_POSITION.get();
            if (player == null || position == null) {
                SOYUZ_MENU_TELEPORT_SCHEDULED.set(false);
                return;
            }
            if (!(player.serverLevel().getBlockEntity(position) instanceof SoyuzLauncherBlockEntity launcher)) {
                throw new AssertionError("Client smoke Soyuz launcher disappeared before GUI capture");
            }
            launcher.getTanks()[0].fillMb(ModFluids.KEROSENE.getSource(), 64_000);
            launcher.getTanks()[1].fillMb(ModFluids.OXYGEN.getSource(), 64_000);
            launcher.setChanged();
            player.serverLevel().sendBlockUpdated(position, launcher.getBlockState(),
                    launcher.getBlockState(), Block.UPDATE_CLIENTS);
            player.connection.teleport(position.getX() + 0.5D, position.getY() + 2.0D,
                    position.getZ() + 5.5D, 180.0F, 0.0F);
            SOYUZ_MENU_TELEPORT_COMPLETE.set(true);
        });
    }

    private static void openCapsuleMenuFromRealClient(Minecraft client) {
        if (client.gameMode == null || client.player == null) return;
        BlockPos position = SOYUZ_CAPSULE_POSITION.get();
        if (CAPSULE_MENU_INTERACTION_SENT.get()||position==null||!initialMenuPositionReady(client,position,true)
                ||client.player.distanceToSqr(Vec3.atCenterOf(position))>64.0D
                || !CAPSULE_MENU_INTERACTION_SENT.compareAndSet(false, true)) return;
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(position), Direction.UP, position, false);
        var result=client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
        capsuleClickTick=elapsedTicks;capsuleClickResult=result.toString();
        if(!result.consumesAction())throw new AssertionError("Actual capsule physical use rejected: "+initialInteractionDiagnostics(client));
        MainRegistry.LOGGER.info("HBM_CLIENT_CAPSULE_MENU_USE exactTeleportPose=true actualChunkAndBe=true realUseResult={} {}",result,initialInteractionDiagnostics(client));
    }

    private static void scheduleCapsuleMenuTeleport(MinecraftServer server, UUID playerId) {
        if (!CAPSULE_MENU_TELEPORT_SCHEDULED.compareAndSet(false, true)) return;
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            BlockPos position = SOYUZ_CAPSULE_POSITION.get();
            if (player == null || position == null) {
                CAPSULE_MENU_TELEPORT_SCHEDULED.set(false);
                return;
            }
            player.connection.teleport(position.getX() + 0.5D, position.getY() + 2.0D,
                    position.getZ() + 5.5D, 180.0F, 0.0F);
            CAPSULE_MENU_TELEPORT_COMPLETE.set(true);
        });
    }

    private static List<Block> canonicalBombBlocks() {
        return List.of(
                ModBlocks.NUKE_GADGET.get(),
                ModBlocks.NUKE_BOY.get(),
                ModBlocks.NUKE_FAT_MAN.get(),
                ModBlocks.NUKE_MIKE.get(),
                ModBlocks.NUKE_TSAR.get(),
                ModBlocks.NUKE_PROTOTYPE.get(),
                ModBlocks.NUKE_CUSTOM.get(),
                ModBlocks.NUKE_FLEIJA.get(),
                ModBlocks.NUKE_SOLINIUM.get(),
                ModBlocks.NUKE_N2.get(),
                ModBlocks.NUKE_FSTBMB.get());
    }

    private static CustomMissileData smokeMissileData() {
        return new CustomMissileData(
                ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "mp_c_1"),
                ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "mp_warhead_10_he"),
                ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "mp_fuselage_10_kerosene"),
                ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "mp_stability_10_flat"),
                ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "mp_thruster_10_kerosene"));
    }

    private static ItemStack missilePartStack(String path) {
        var supplier = ModItems.MISSILE_PART_ITEMS.get(path);
        if (supplier == null) throw new AssertionError("Unknown client-smoke missile part " + path);
        return new ItemStack(supplier.get());
    }
}
//?}
