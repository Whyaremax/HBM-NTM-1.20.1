package com.hbm_m.client.render;

import com.hbm_m.lib.RefStrings;
import com.hbm_m.network.TeslaArcPacket;
import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Visible electrical arcs are short-lived client state, never lightning entities. */
@Mod.EventBusSubscriber(modid = RefStrings.MODID, value = Dist.CLIENT)
public final class TeslaArcRenderer {
    private static final int LIMIT = 96;
    private static final ArrayDeque<Arc> ARCS = new ArrayDeque<>();
    private static ClientLevel owner;
    private static final boolean SMOKE = Boolean.getBoolean("hbm_m.clientSmoke");
    public static int renderedFrames;
    private record Arc(Vec3 from, Vec3 to, long expiry, long seed) {}

    private TeslaArcRenderer() {}

    private static void checkLevel(ClientLevel current) {
        if (owner != current) { ARCS.clear(); owner = current; }
    }

    public static void accept(TeslaArcPacket packet) {
        checkLevel(Minecraft.getInstance().level);
        if (owner == null) return;
        for (var to : packet.targets()) {
            double distance = packet.source().distanceToSqr(to);
            if (!Double.isFinite(distance) || distance > 100.01 || distance < .001) continue;
            if (ARCS.size() == LIMIT) ARCS.removeFirst();
            ARCS.addLast(new Arc(packet.source(), to, owner.getGameTime() + 4, owner.getGameTime() ^ to.hashCode()));
        }
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        var mc = Minecraft.getInstance();
        checkLevel(mc.level);
        if (owner == null || ARCS.isEmpty()) return;
        long tick = owner.getGameTime();
        ARCS.removeIf(arc -> arc.expiry <= tick);
        if (ARCS.isEmpty()) return;
        var type = RenderType.lines();
        var buffers = mc.renderBuffers().bufferSource();
        var consumer = buffers.getBuffer(type);
        var pose = event.getPoseStack().last();
        var camera = event.getCamera().getPosition();
        for (var arc : ARCS) {
            var delta = arc.to.subtract(arc.from);
            int segments = Math.min(24, Math.max(3, (int) (delta.length() * 4)));
            var random = RandomSource.create(arc.seed + tick / 2);
            var start = arc.from.subtract(camera);
            var a = start;
            for (int i = 1; i <= segments; i++) {
                var b = start.add(delta.scale(i / (double) segments));
                if (i < segments) b = b.add((random.nextDouble() - .5) * .28, (random.nextDouble() - .5) * .28, (random.nextDouble() - .5) * .28);
                var n = b.subtract(a).normalize();
                for (var v : new Vec3[]{a, b}) consumer.vertex(pose.pose(), (float) v.x, (float) v.y, (float) v.z)
                        .color(135, 204, 255, 255).normal(pose.normal(), (float) n.x, (float) n.y, (float) n.z).endVertex();
                a = b;
            }
        }
        buffers.endBatch(type);
        if (SMOKE) renderedFrames++;
    }
}
