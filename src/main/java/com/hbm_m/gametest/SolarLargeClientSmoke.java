package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineLargeTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachineSolarBoilerBlockEntity;
import com.hbm_m.blockentity.machines.MachineSolarMirrorsBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.client.model.SteamFacilityModelChecks;
import com.hbm_m.client.overlay.SteamFacilityLookOverlay;
import com.hbm_m.client.render.implementations.LargeTurbineRenderer;
import com.hbm_m.client.render.implementations.SolarBoilerRenderer;
import com.hbm_m.client.render.implementations.SolarMirrorRenderer;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.GUIMachineLargeTurbine;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.SteamTurbineProcess;
import com.hbm_m.sound.ClientSoundManager;
import dev.architectury.registry.menu.MenuRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;

/** Real tool packets, thirteen contributing mirrors and finite solar water feed; no injected heat. */
public final class SolarLargeClientSmoke {
    private static final int WATER = 100, STEAM = WATER * MachineSolarBoilerBlockEntity.STEAM_PER_WATER;
    private static final long BASELINE = 123_456, LEGACY_BASE = 4_294_980_123L, LEGACY_CAPACITY = 5_000_000_000L;
    private static int phase, ticks, after, mirrorIndex, previousSelected;
    private static BlockPos origin, boiler, large;
    private static final List<BlockPos> mirrors = new ArrayList<>();
    private static final ItemStack[] previous = new ItemStack[36];
    private static Vec3 returnPos;
    private static float yaw, pitch;
    private static long previousTime;
    private static boolean gravity, oldRain, oldThunder, oldCycle;
    private static CompoundTag genuineLargeSnapshot;
    private static final AtomicInteger transferred = new AtomicInteger();
    private static final AtomicBoolean ready = new AtomicBoolean(), worldSaved = new AtomicBoolean(), guiSaved = new AtomicBoolean(), hudSaved = new AtomicBoolean(), largeWorldSaved = new AtomicBoolean();
    private SolarLargeClientSmoke() {}
    private static long generated() { var rule = SteamTurbineProcess.resolve(ModFluids.STEAM.getSource(), MachineLargeTurbineBlockEntity.LARGE_EFFICIENCY); return rule.energyForOperations(STEAM / rule.inputAmount()); }
    private static long legacyDisplayEnergy() { return LEGACY_BASE + generated() - 200; }
    public static boolean verify(Minecraft client) {
        if (phase == 16) return true;
        if (++ticks > 1200) throw new AssertionError("Solar/large client timeout phase=" + phase + " mirror=" + mirrorIndex + " steam=" + transferred + " hit=" + client.hitResult);
        var server = client.getSingleplayerServer(); if (server == null || client.player == null || client.level == null) return false; var uuid = client.player.getUUID();
        if (phase == 0) {
            phase = 1; after = ticks + 25; client.setScreen(null); LargeTurbineRenderer.resetSmoke(); SolarMirrorRenderer.resetSmoke();
            returnPos = client.player.position(); yaw = client.player.getYRot(); pitch = client.player.getXRot(); previousSelected = client.player.getInventory().selected; client.player.getInventory().selected = 0;
            origin = client.player.blockPosition().offset(-144, 12, 112); boiler = origin.above(20); large = origin.offset(-18, 0, -2);
            for (int x : new int[]{-9,-6,-3,3,6,9}) for (int z : new int[]{-3,3}) mirrors.add(origin.offset(x,0,z)); mirrors.add(origin.offset(0,0,9));
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel(); player.closeContainer(); gravity = player.isNoGravity(); player.setNoGravity(true);
                previousTime = level.getDayTime(); oldRain = level.isRaining(); oldThunder = level.isThundering(); oldCycle = level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT); level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,server); level.setDayTime(6000); level.setWeatherParameters(6000,0,false,false);
                for (int i = 0; i < 36; i++) previous[i] = player.getInventory().getItem(i).copy(); player.getInventory().selected = 0; player.getInventory().setItem(0,new ItemStack(ModItems.MIRROR_TOOL.get()));
                for (int x=-22;x<=12;x++) for(int z=-12;z<=12;z++) for(int y=-1;y<=24;y++) level.setBlockAndUpdate(origin.offset(x,y,z),(y==-1?Blocks.STONE_BRICKS:Blocks.AIR).defaultBlockState());
                level.setBlockAndUpdate(boiler,ModBlocks.SOLAR_BOILER.get().defaultBlockState()); level.setBlockAndUpdate(large,ModBlocks.MACHINE_LARGE_TURBINE.get().defaultBlockState());
                for(var at:mirrors) level.setBlockAndUpdate(at,ModBlocks.SOLAR_MIRRORS.get().defaultBlockState());
                var receiver=(MachineSolarBoilerBlockEntity)level.getBlockEntity(boiler); var turbine=(MachineLargeTurbineBlockEntity)level.getBlockEntity(large); turbine.setEnergyStored(BASELINE);
                if(receiver.getCapability(ForgeCapabilities.ENERGY).isPresent() || receiver.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new).fill(new FluidStack(Fluids.WATER,WATER),IFluidHandler.FluidAction.EXECUTE)!=WATER) throw new AssertionError("Solar boiler has inventedFE or rejected vanilla water");
                var blocks=List.of(ModBlocks.SOLAR_BOILER.get(),ModBlocks.SOLAR_MIRRORS.get(),ModBlocks.MACHINE_LARGE_TURBINE.get()); for(int i=0;i<3;i++)player.getInventory().setItem(9+i,new ItemStack(blocks.get(i)));
                player.teleportTo(level,boiler.getX()+.5,boiler.getY()+3,boiler.getZ()-2.5,0,35);ready.set(true);
            });
        } else if(phase==1 && ready.get() && ticks>=after && client.player.getMainHandItem().is(ModItems.MIRROR_TOOL.get()) && client.level.getBlockEntity(boiler) instanceof MachineSolarBoilerBlockEntity) {
            for(var block:List.of(ModBlocks.SOLAR_BOILER.get(),ModBlocks.SOLAR_MIRRORS.get(),ModBlocks.MACHINE_LARGE_TURBINE.get())) {
                String name=new ItemStack(block).getHoverName().getString(); if(!net.minecraft.client.resources.language.I18n.exists(block.getDescriptionId()) || name.contains("WIP") || name.contains("LEGACY") || name.equals(block.getDescriptionId())) throw new AssertionError("Restored solar/large name is missing or stale: "+name);
            }
            MainRegistry.LOGGER.info("HBM_SOLAR_LARGE_MODEL boiler {}",SteamFacilityModelChecks.verify(client,ModBlocks.SOLAR_BOILER.get(),Set.of("Base")));
            MainRegistry.LOGGER.info("HBM_SOLAR_LARGE_MODEL mirror {}",SteamFacilityModelChecks.verify(client,ModBlocks.SOLAR_MIRRORS.get(),Set.of("Base","Mirror")));
            MainRegistry.LOGGER.info("HBM_SOLAR_LARGE_MODEL turbine {}",SteamFacilityModelChecks.verify(client,ModBlocks.MACHINE_LARGE_TURBINE.get(),Set.of("Body","Blades")));
            use(client,boiler.above(2),Direction.UP);phase=2;
        } else if(phase==2 && client.player.getMainHandItem().hasTag() && client.player.getMainHandItem().getTag().contains("SolarTarget") && BlockPos.of(client.player.getMainHandItem().getTag().getLong("SolarTarget")).equals(boiler.above())) {
            phase=3;ready.set(false);after=ticks+3;server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);var at=mirrors.get(mirrorIndex);p.teleportTo(p.serverLevel(),at.getX()+.5,at.getY()+1,at.getZ()-2,0,35);ready.set(true);});
        } else if(phase==3 && ready.get() && ticks>=after && client.player.position().distanceTo(Vec3.atCenterOf(mirrors.get(mirrorIndex)))<4 && client.level.getBlockEntity(mirrors.get(mirrorIndex)) instanceof MachineSolarMirrorsBlockEntity) {
            use(client,mirrors.get(mirrorIndex),Direction.NORTH);phase=4;
        } else if(phase==4 && client.level.getBlockEntity(mirrors.get(mirrorIndex)) instanceof MachineSolarMirrorsBlockEntity mirror && boiler.equals(mirror.getBoilerPos())) {
            mirrorIndex++;
            if(mirrorIndex<mirrors.size()){phase=3;ready.set(false);after=ticks+3;server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);var at=mirrors.get(mirrorIndex);p.teleportTo(p.serverLevel(),at.getX()+.5,at.getY()+1,at.getZ()-2,0,35);ready.set(true);});}
            else {phase=5;after=ticks+5;}
        } else if(phase==5 && ticks>=after && client.level.getBlockEntity(boiler) instanceof MachineSolarBoilerBlockEntity receiver && receiver.getHeatInput()>=MachineSolarBoilerBlockEntity.HEAT_PER_WATER && receiver.getActiveMirrorCount()==13) {
            phase=6;after=ticks+20;ready.set(false);server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);p.teleportTo(p.serverLevel(),origin.getX()-14,origin.getY()+10,origin.getZ()-20,-35,5);ready.set(true);});
        } else if(phase==6 && ready.get() && ticks>=after && LargeTurbineRenderer.smokeMoved && LargeTurbineRenderer.smokeParts.containsAll(Set.of("Body","Blades")) && SolarMirrorRenderer.smokeAimed && SolarMirrorRenderer.smokeBeam && SolarMirrorRenderer.smokeParts.containsAll(Set.of("Base","Mirror")) && SolarBoilerRenderer.smokeRendered && ClientSoundManager.isSoundActive(large,"machine")) {
            Screenshot.grab(client.gameDirectory,"hbm-solar-large-world.png",client.getMainRenderTarget(),message->worldSaved.set(true));phase=7;
        } else if(phase==7 && worldSaved.get() && transferred.get()==STEAM && client.level.getBlockEntity(large) instanceof MachineLargeTurbineBlockEntity turbine && turbine.getInputTanks()[0].isEmpty() && turbine.getEnergyStored()==BASELINE+generated()) {
            phase=8;ready.set(false);server.execute(()->{
                var p=server.getPlayerList().getPlayer(uuid);var level=p.serverLevel();var receiver=(MachineSolarBoilerBlockEntity)level.getBlockEntity(boiler);var actual=(MachineLargeTurbineBlockEntity)level.getBlockEntity(large);
                if(!receiver.getTanks()[0].isEmpty() || !receiver.getTanks()[1].isEmpty() || actual.getEnergyStored()!=BASELINE+generated() || actual.getOutputTanks()[0].getFill()!=WATER) throw new AssertionError("Finite solar100water→10000steam→100spent+20000HE was not conserved");
                var energy=actual.getCapability(ForgeCapabilities.ENERGY,Direction.SOUTH).orElseThrow(AssertionError::new);if(energy.extractEnergy(200,false)!=200)throw new AssertionError("Solar-generated turbine energy cannot power realFE consumers");
                genuineLargeSnapshot=actual.saveWithoutMetadata();var oversized=genuineLargeSnapshot.copy();oversized.putLong("capacity",LEGACY_CAPACITY);oversized.putLong("energy",LEGACY_BASE+actual.getEnergyStored()-BASELINE);actual.load(oversized);
                if(actual.getEnergyStored()!=legacyDisplayEnergy() || actual.getMaxEnergyStored()!=LEGACY_CAPACITY)throw new AssertionError("Valid oversized legacy snapshot was truncated");
                p.teleportTo(level,large.getX()+.5,large.getY(),large.getZ()-3.5,0,15);MenuRegistry.openExtendedMenu(p,actual,buffer->buffer.writeBlockPos(large));ready.set(true);
            });
        } else if(phase==8 && ready.get() && client.screen instanceof GUIMachineLargeTurbine screen && screen.getMenu().getEnergyStored()==legacyDisplayEnergy() && screen.getMenu().getMaxEnergyStored()==LEGACY_CAPACITY) {
            String title=screen.getTitle().getString();if(!screen.fitsViewport() || screen.getMenu().slots.size()!=43 || title.contains("WIP") || title.contains("LEGACY") || title.startsWith("container."))throw new AssertionError("Large turbine GUI clips, loses64-bit words or has an unresolved title");phase=9;after=ticks+12;
        } else if(phase==9 && ticks>=after && client.screen instanceof GUIMachineLargeTurbine) {
            Screenshot.grab(client.gameDirectory,"hbm-large-turbine-gui.png",client.getMainRenderTarget(),message->guiSaved.set(true));client.player.closeContainer();client.setScreen(null);phase=13;after=ticks+12;ready.set(false);
            server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);p.closeContainer();p.teleportTo(p.serverLevel(),large.getX()-5,large.getY()+2,large.getZ()-7,-35,15);ready.set(true);});
        } else if(phase==13 && ready.get() && ticks>=after && guiSaved.get() && client.screen==null && client.player.position().distanceTo(new Vec3(large.getX()-5,large.getY()+2,large.getZ()-7))<2) {
            Screenshot.grab(client.gameDirectory,"hbm-large-turbine-world.png",client.getMainRenderTarget(),message->largeWorldSaved.set(true));phase=14;
        } else if(phase==14 && largeWorldSaved.get()) {
            phase=10;after=ticks+12;ready.set(false);SteamFacilityLookOverlay.smokeRendered=false;
            server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);p.closeContainer();p.teleportTo(p.serverLevel(),boiler.getX()+.5,boiler.getY()+3.5,boiler.getZ()-3.5,0,45);ready.set(true);});
        } else if(phase==10 && ready.get() && ticks>=after && guiSaved.get() && SteamFacilityLookOverlay.smokeRendered && client.hitResult instanceof BlockHitResult hit && client.level.getBlockEntity(hit.getBlockPos()) instanceof UniversalMachinePartBlockEntity part && boiler.equals(part.getControllerPos())) {
            Screenshot.grab(client.gameDirectory,"hbm-solar-large-hud.png",client.getMainRenderTarget(),message->hudSaved.set(true));phase=11;
        } else if(phase==11 && hudSaved.get()) {
            if(ModList.get().isLoaded("jei") && !verifyJei())return false;phase=12;ready.set(false);
            server.execute(()->{var p=server.getPlayerList().getPlayer(uuid);var level=p.serverLevel();((MachineLargeTurbineBlockEntity)level.getBlockEntity(large)).load(genuineLargeSnapshot);for(int i=0;i<36;i++)p.getInventory().setItem(i,previous[i]);p.getInventory().selected=previousSelected;level.setDayTime(previousTime);level.setWeatherParameters(0,0,oldRain,oldThunder);level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(oldCycle,server);p.teleportTo(level,returnPos.x,returnPos.y,returnPos.z,yaw,pitch);p.setNoGravity(gravity);ready.set(true);});
        } else if(phase==12 && ready.get() && client.player.position().distanceTo(returnPos)<2) {
            client.player.getInventory().selected=previousSelected;phase=16;MainRegistry.LOGGER.info("HBM_SOLAR_LARGE_CLIENT_SMOKE_PASS realMirrorToolPackets=true linked13=true noNearbyHeat=true solar100water=true steam10000=true generated20000HE=true spent100=true realFE=true noSolarFE=true originalModels=true aim=true reflectedBeam=true rotor=true loop=true slots43=true viewport=true title=true saved64bitTelemetry=true actualPartHUD=true saveReload=true largeWorldScreenshot=true screenshots=true restoredInventoryWeatherTime=true");return true;
        }
        if(phase>=5 && phase<=7)server.execute(()->{
            var p=server.getPlayerList().getPlayer(uuid);if(p==null)return;var level=p.serverLevel();var receiver=(MachineSolarBoilerBlockEntity)level.getBlockEntity(boiler);var turbine=(MachineLargeTurbineBlockEntity)level.getBlockEntity(large);
            var source=receiver.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);var target=turbine.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.EAST).orElseThrow(AssertionError::new);var offered=source.drain(new FluidStack(ModFluids.STEAM.getSource(),1000),IFluidHandler.FluidAction.SIMULATE);
            if(!offered.isEmpty()){int amount=target.fill(offered,IFluidHandler.FluidAction.SIMULATE);if(amount>0){var paid=source.drain(new FluidStack(ModFluids.STEAM.getSource(),amount),IFluidHandler.FluidAction.EXECUTE);if(target.fill(paid,IFluidHandler.FluidAction.EXECUTE)!=amount)throw new AssertionError("Validated solar-to-turbine transport lost steam");transferred.addAndGet(amount);}}
        });
        return false;
    }
    private static void use(Minecraft client,BlockPos pos,Direction side){if(client.gameMode==null)throw new AssertionError("No actual client game mode");var result=client.gameMode.useItemOn(client.player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos),side,pos,false));if(!result.consumesAction())throw new AssertionError("Actual mirror-tool client interaction was not accepted at "+pos);}
    private static boolean verifyJei(){try{return Boolean.TRUE.equals(Class.forName("com.hbm_m.compat.jei.HbmJeiPlugin").getMethod("verifySolarLargeClientSmoke").invoke(null));}catch(ReflectiveOperationException error){throw new AssertionError("Solar/large JEI client hook failed",error);}}
}
