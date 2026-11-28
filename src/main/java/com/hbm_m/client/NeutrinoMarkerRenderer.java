package com.hbm_m.client;

import com.hbm_m.armormod.item.NeutrinoLensItem;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.network.NeutrinoMarkersPacket;
import com.hbm_m.satellite.NeutrinoTarget;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/** Private, short-lived screen markers. No world block or entity is revealed to other players. */
@Mod.EventBusSubscriber(modid = RefStrings.MODID, value = Dist.CLIENT)
public final class NeutrinoMarkerRenderer {
    private static final int LIMIT = 128;
    private static final Map<BlockPos, Seen> MARKERS = new LinkedHashMap<>();
    private static final Matrix4f WORLD_TO_CLIP = new Matrix4f();
    private static final Vector4f CLIP = new Vector4f();
    private static final HashSet<BlockPos> DRAWN = new HashSet<>();
    private static Vec3 cameraPosition = Vec3.ZERO;
    private static boolean projected;
    private static LocalPlayer owner;
    private static ClientLevel world;
    private static int frequency = -1;

    private record Seen(NeutrinoTarget type, long expires) {}

    private NeutrinoMarkerRenderer() {}

    private static boolean updateView(Minecraft mc) {
        int fitted = NeutrinoLensItem.fittedFrequency(mc.player);
        if (owner != mc.player || world != mc.level || frequency != fitted) {
            MARKERS.clear();
            owner = mc.player;
            world = mc.level;
            frequency = fitted;
        }
        return owner != null && world != null && frequency >= 0;
    }

    public static void accept(NeutrinoMarkersPacket packet) {
        var mc = Minecraft.getInstance();
        if (!updateView(mc) || packet.frequency() != frequency || !world.dimension().location().equals(packet.dimension())) return;
        if (packet.markers().isEmpty()) { MARKERS.clear(); return; }
        long expires = world.getGameTime() + NeutrinoMarkersPacket.LIFETIME_TICKS;
        for (var marker : packet.markers()) {
            MARKERS.remove(marker.pos());
            MARKERS.put(marker.pos(), new Seen(marker.target(), expires));
        }
        while (MARKERS.size() > LIMIT) MARKERS.remove(MARKERS.keySet().iterator().next());
    }

    public static boolean hasMarker(BlockPos pos, NeutrinoTarget type) {
        if (!updateView(Minecraft.getInstance())) return false;
        Seen seen = MARKERS.get(pos);
        return seen != null && seen.type == type && seen.expires > world.getGameTime();
    }

    public static boolean drewMarker(BlockPos pos) { return DRAWN.contains(pos); }

    @SubscribeEvent
    public static void frame(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            projected = false;
            DRAWN.clear();
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !updateView(Minecraft.getInstance()) || MARKERS.isEmpty()) return;
        long time = world.getGameTime();
        MARKERS.entrySet().removeIf(entry -> entry.getValue().expires <= time);
    }

    @SubscribeEvent
    public static void project(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || MARKERS.isEmpty()) return;
        if (!updateView(Minecraft.getInstance())) return;
        // Capture the live camera's view and projection (including FOV and view bob).
        // The HUD pass does not depend on world depth or the particle render target.
        WORLD_TO_CLIP.set(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose());
        cameraPosition = event.getCamera().getPosition();
        projected = true;
    }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        if (!projected || MARKERS.isEmpty()) return;
        var mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.screen != null || !updateView(mc)) return;
        var graphics = event.getGuiGraphics();
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        for (var entry : MARKERS.entrySet()) {
            var position = Vec3.atCenterOf(entry.getKey());
            double squared = position.distanceToSqr(cameraPosition);
            if (squared > 300 * 300 || squared < .5 || entry.getValue().expires <= world.getGameTime()) continue;
            CLIP.set((float) (position.x - cameraPosition.x), (float) (position.y - cameraPosition.y),
                    (float) (position.z - cameraPosition.z), 1).mul(WORLD_TO_CLIP);
            if (CLIP.w <= 0 || Math.abs(CLIP.x) > CLIP.w || Math.abs(CLIP.y) > CLIP.w) continue;
            int x = (int) ((.5f + .5f * CLIP.x / CLIP.w) * width);
            int y = (int) ((.5f - .5f * CLIP.y / CLIP.w) * height);
            var target = entry.getValue().type;
            int color = 0xFF000000 | target.rgb();
            graphics.fill(x - 1, y - 1, x + 2, y + 2, color);
            graphics.drawCenteredString(mc.font, Component.translatable(target.translationKey()), x, y + 4, color);
            DRAWN.add(entry.getKey());
        }
    }
}
