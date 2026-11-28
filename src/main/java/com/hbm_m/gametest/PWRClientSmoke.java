package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.blockentity.machines.MachineIndustrialBoilerBlockEntity;
import com.hbm_m.blockentity.machines.pwr.PWRControllerBlockEntity;
import com.hbm_m.client.model.HeatExBakedModel;
import com.hbm_m.client.model.HeatExModelChecks;
import com.hbm_m.client.render.implementations.HeatExRenderer;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.GUIHeatEx;
import com.hbm_m.inventory.gui.GUIIndustrialBoiler;
import com.hbm_m.inventory.gui.GUIPWR;
import com.hbm_m.item.industrial.PWRFuelDefinition;
import com.hbm_m.item.industrial.PWRFuelItem;
import com.hbm_m.item.industrial.PWRFuels;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.sound.ClientSoundManager;
import dev.architectury.registry.menu.MenuRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

/** Actual server menu packets, rendered original assets and thermal-facility controls. */
public final class PWRClientSmoke {
    private static int phase, ticks, after;
    private static BlockPos core, heater;
    private static Vec3 returnPos;
    private static float yaw, pitch;
    private static boolean oldGravity;
    private static final AtomicBoolean ready = new AtomicBoolean();
    private static final AtomicBoolean heaterOpenScheduled=new AtomicBoolean(),boilerOpenScheduled=new AtomicBoolean();
    private static final AtomicBoolean pwrSaved = new AtomicBoolean(), heaterSaved = new AtomicBoolean(), boilerSaved = new AtomicBoolean(), worldSaved = new AtomicBoolean();
    private static final ItemStack[] previous = new ItemStack[4];

    public static boolean verify(Minecraft client) {
        if (phase == 16) return true;
        if (++ticks > 900) throw new AssertionError("PWR client smoke timed out phase=" + phase + " screen=" + client.screen);
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.level == null) return false;
        var uuid = client.player.getUUID();
        if (phase == 0) {
            phase = 1; after = ticks + 30; client.setScreen(null); HeatExRenderer.resetSmoke();
            returnPos = client.player.position(); yaw = client.player.getYRot(); pitch = client.player.getXRot();
            core = client.player.blockPosition().offset(-96, 20, -96); heater = core.offset(6, -2, 2);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel(); player.closeContainer();
                oldGravity = player.isNoGravity(); player.setNoGravity(true);
                for (int x = -5; x <= 12; x++) for (int z = -5; z <= 8; z++) for (int y = -3; y <= 8; y++)
                    level.setBlockAndUpdate(core.offset(x, y, z), (y == -3 ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState());
                var be = PWRGameTests.buildVessel(level, core, Direction.NORTH);
                if (!be.assemble()) throw new AssertionError("PWR client fixture cannot assemble: " + be.getAssemblyError());
                be.inventory.setItem(0, PWRFuels.stack(PWRFuelDefinition.HEU235, PWRFuelItem.State.FRESH, 2));
                be.getTanks()[0].fillMb(ModFluids.COOLANT.getSource(), 32_000); be.setRodTarget(0);
                level.setBlockAndUpdate(heater, ModBlocks.HEATEX.get().defaultBlockState());
                var exchanger = (HeatExBlockEntity) level.getBlockEntity(heater);
                exchanger.getTanks()[0].fillMb(ModFluids.COOLANT_HOT.getSource(), 1000);
                level.setBlockAndUpdate(heater.above(), ModBlocks.INDUSTRIAL_BOILER.get().defaultBlockState());
                ((MachineIndustrialBoilerBlockEntity) level.getBlockEntity(heater.above())).getWaterTank().fillMb(Fluids.WATER, 5000);
                ItemStack[] icons = {PWRFuels.stack(PWRFuelDefinition.HEU235, PWRFuelItem.State.FRESH, 1),
                        PWRFuels.stack(PWRFuelDefinition.MEU, PWRFuelItem.State.FRESH, 1),
                        PWRFuels.stack(PWRFuelDefinition.MOX, PWRFuelItem.State.FRESH, 1), new ItemStack(ModBlocks.HEATEX.get())};
                for (int i = 0; i < 4; i++) { previous[i] = player.getInventory().getItem(9 + i).copy(); player.getInventory().setItem(9 + i, icons[i]); }
                player.teleportTo(level, core.getX() + 3.5, core.getY() - 2, core.getZ() - 3.5, 35, -8);
                ready.set(true);
            });
        } else if (phase == 1 && ticks >= after && ready.get()
                && client.level.getBlockEntity(core) instanceof PWRControllerBlockEntity be && be.assembled && be.amountLoaded == 2) {
            MainRegistry.LOGGER.info("HBM_PWR_MODELS fuelVariants={} exchanger={}", verifyFuelModels(client), HeatExModelChecks.verify(client));
            phase = 2; server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                MenuRegistry.openExtendedMenu(player, (PWRControllerBlockEntity) player.serverLevel().getBlockEntity(core), b -> b.writeBlockPos(core));
            });
        } else if (phase == 2 && client.screen instanceof GUIPWR screen && client.player.containerMenu.slots.size() == 39) {
            if (!screen.fitsViewport()) throw new AssertionError("PWR GUI escapes minimum viewport");
            phase = 3; after = ticks + 12;
        } else if (phase == 3 && ticks >= after && client.screen instanceof GUIPWR screen) {
            Screenshot.grab(client.gameDirectory, "hbm-pwr-gui.png", client.getMainRenderTarget(), m -> pwrSaved.set(true));
            screen.mouseClicked(screen.getGuiLeft() + 67, screen.getGuiTop() + 89, 0); phase = 4;
        } else if (phase == 4 && client.screen instanceof GUIPWR screen && screen.getMenu().reactor.scramLatched && screen.getMenu().reactor.rodLevel == 100) {
            screen.mouseClicked(screen.getGuiLeft() + 110, screen.getGuiTop() + 89, 0); phase = 5;
        } else if (phase == 5 && client.screen instanceof GUIPWR screen && !screen.getMenu().reactor.scramLatched) {
            var edit = screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
            edit.setValue("50"); screen.mouseClicked(screen.getGuiLeft() + 107, screen.getGuiTop() + 68, 0); phase = 6;
        } else if (phase == 6 && client.screen instanceof GUIPWR screen && screen.getMenu().reactor.rodTarget == 50
                && screen.getMenu().reactor.rodLevel < 100 && pwrSaved.get()) {
            client.player.closeContainer(); client.setScreen(null); phase = 7;
        } else if (phase == 7 && client.screen instanceof GUIHeatEx screen && client.player.containerMenu.slots.size() == 37) {
            if (screen.height < screen.getYSize()) throw new AssertionError("Heat exchanger GUI clips viewport");
            phase = 8; after = ticks + 12;
        } else if(phase==7&&client.screen==null&&heaterOpenScheduled.compareAndSet(false,true)){
            server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);boolean opened=ServerMenuTransition.openAfterClientClose(player,()->{player.teleportTo(player.serverLevel(),heater.getX()+.5,heater.getY(),heater.getZ()-3,0,-10);MenuRegistry.openExtendedMenu(player,(HeatExBlockEntity)player.serverLevel().getBlockEntity(heater),b->b.writeBlockPos(heater));MainRegistry.LOGGER.info("HBM_PWR_HEATEX_CLOSE_BARRIER previousCloseObserved=true menu={}",player.containerMenu.getClass().getSimpleName());});if(!opened)heaterOpenScheduled.set(false);});
        } else if (phase == 8 && ticks >= after && client.screen instanceof GUIHeatEx screen) {
            Screenshot.grab(client.gameDirectory, "hbm-heatex-gui.png", client.getMainRenderTarget(), m -> heaterSaved.set(true));
            var edits = screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).toList();
            MainRegistry.LOGGER.info("HBM_PWR_HEATEX_EDIT_PROBE initialSync={} widgets={} amountIndex={} delayIndex={} amountData={} delayData={}",screen.areControlsInitialized(),edits.size(),edits.indexOf(screen.getAmountField()),edits.indexOf(screen.getDelayField()),screen.getMenu().getAmountToCool(),screen.getMenu().getTickDelay());
            screen.getAmountField().setValue("23456"); screen.getDelayField().setValue("7"); phase = 9;
        } else if (phase == 9 && client.screen instanceof GUIHeatEx screen && screen.getMenu().getAmountToCool() == 23_456
                && screen.getMenu().getTickDelay() == 7 && heaterSaved.get()) {
            client.player.closeContainer(); client.setScreen(null); phase = 10;
        } else if(phase==9&&ticks%50==0&&client.screen instanceof GUIHeatEx screen){
            MainRegistry.LOGGER.info("HBM_PWR_HEATEX_WAIT initialSync={} amountText={} delayText={} amountData={} delayData={} screenshot={}",screen.areControlsInitialized(),screen.getAmountField().getValue(),screen.getDelayField().getValue(),screen.getMenu().getAmountToCool(),screen.getMenu().getTickDelay(),heaterSaved.get());
            server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);var current=player.serverLevel().getBlockEntity(heater);MainRegistry.LOGGER.info("HBM_PWR_HEATEX_SERVER_PROBE menu={} block={} amount={} delay={} playerPos={}",player.containerMenu.getClass().getSimpleName(),current,current instanceof HeatExBlockEntity be?be.getAmountToCool():-1,current instanceof HeatExBlockEntity be?be.getTickDelay():-1,player.position());});
        } else if(phase==10&&client.screen==null&&boilerOpenScheduled.compareAndSet(false,true)){
            server.execute(()->{var player=server.getPlayerList().getPlayer(uuid);boolean opened=ServerMenuTransition.openAfterClientClose(player,()->{var pos=heater.above();MenuRegistry.openExtendedMenu(player,(MachineIndustrialBoilerBlockEntity)player.serverLevel().getBlockEntity(pos),b->b.writeBlockPos(pos));});if(!opened)boilerOpenScheduled.set(false);});
        } else if (phase == 10 && client.screen instanceof GUIIndustrialBoiler screen && client.player.containerMenu.slots.size() == 40
                && screen.getMenu().getSteamCapacity() == 6_400_000 && screen.getMenu().getSteamAmount() > 0) {
            if (!screen.fitsViewport()) throw new AssertionError("Boiler GUI escapes viewport");
            phase = 11; after = ticks + 12;
        } else if (phase == 11 && ticks >= after && client.screen instanceof GUIIndustrialBoiler) {
            Screenshot.grab(client.gameDirectory, "hbm-industrial-boiler-gui.png", client.getMainRenderTarget(), m -> boilerSaved.set(true));
            client.player.closeContainer(); client.setScreen(null); phase = 12; after = ticks + 20;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                player.teleportTo(player.serverLevel(), core.getX() + 9, core.getY() + 3, core.getZ() - 7, 43, 14);
            });
        } else if (phase == 12 && ticks >= after && boilerSaved.get() && HeatExRenderer.smokeRendered
                && HeatExRenderer.smokeDrawnParts.contains(HeatExBakedModel.BODY) && ClientSoundManager.isSoundActive(core, "machine")) {
            Screenshot.grab(client.gameDirectory, "hbm-pwr-facility.png", client.getMainRenderTarget(), m -> worldSaved.set(true)); phase = 13;
        } else if (phase == 13 && worldSaved.get()) {
            phase = 14; ready.set(false);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                ((PWRControllerBlockEntity) player.serverLevel().getBlockEntity(core)).scram();
                for (int i = 0; i < 4; i++) player.getInventory().setItem(9 + i, previous[i]);
                player.teleportTo(player.serverLevel(), returnPos.x, returnPos.y, returnPos.z, yaw, pitch); player.setNoGravity(oldGravity); ready.set(true);
            });
        } else if (phase == 14 && ready.get() && client.player.position().distanceTo(returnPos) < 2) {
            phase = 16;
            MainRegistry.LOGGER.info("HBM_PWR_CLIENT_SMOKE_PASS fuelModels=45 slots=39 scram=true reset=true insertion=true heaterSettings=23456 boilerSlots=40 boilerSteam=true exchangerRendered=true sound=true screenshots=true");
            return true;
        }
        return false;
    }
    private static int verifyFuelModels(Minecraft client) {
        int count = 0;
        for (var definition : PWRFuelDefinition.values()) for (var state : PWRFuelItem.State.values()) {
            var stack = PWRFuels.stack(definition, state, 1); var model = client.getItemRenderer().getModel(stack, client.level, client.player, 0);
            if (model == client.getModelManager().getMissingModel()) throw new AssertionError("Missing PWR fuel model: " + definition + "/" + state);
            var quads = model.getQuads(null, null, RandomSource.create(42));
            if (quads.isEmpty() || quads.stream().anyMatch(q -> q.getSprite().contents().name().equals(MissingTextureAtlasSprite.getLocation())))
                throw new AssertionError("PWR assembly has untextured geometry: " + definition + "/" + state);
            count++;
        }
        return count;
    }
}
