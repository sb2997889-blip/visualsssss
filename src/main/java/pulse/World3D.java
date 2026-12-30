package pulse;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import java.util.*;

public class World3D {
    private record Ring(Vec3d pos, float radius, long life, long born) {}
    private record Point(Vec3d pos, long time) {}
    private static final List<Ring> rings = new ArrayList<>();
    private static final Deque<Point> trail = new ArrayDeque<>();
    private static final long TRAIL_MS = 650;
    private static Object lastWorld;

    static void ring(Vec3d p, float r, long life) {
        if (Config.Mod.JUMP.on) rings.add(new Ring(p.add(0,0.03,0), r, life, System.currentTimeMillis()));
    }
    static void hitRing(Vec3d p) { rings.add(new Ring(p, 1.1f, 400, System.currentTimeMillis())); }

    private record Dmg(Vec3d pos, float amount, long born) {}
    private static final List<Dmg> damages = new ArrayList<>();
    private static final Map<LivingEntity, Float> health = new WeakHashMap<>();

    static void tick(MinecraftClient mc) {
        for (var ent : mc.world.getEntities()) {
            if (!(ent instanceof LivingEntity e) || e == mc.player || e.squaredDistanceTo(mc.player) > 1024) continue;
            Float old = health.put(e, e.getHealth());
            if (Config.Mod.DAMAGE.on && old != null && old - e.getHealth() > 0.05f && !e.isInvisibleTo(mc.player))
                damages.add(new Dmg(e.getEntityPos().add((Math.random()-0.5)*0.8, e.getHeight()*0.8, (Math.random()-0.5)*0.8), old - e.getHealth(), System.currentTimeMillis()));
        }
    }

    static void render(WorldRenderContext c) {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null || c.matrices() == null || c.consumers() == null) return;
        if (lastWorld != mc.world) { trail.clear(); rings.clear(); damages.clear(); health.clear(); lastWorld = mc.world; }
        float td = mc.getRenderTickCounter().getTickProgress(false);
        var camera = mc.gameRenderer.getCamera();
        Vec3d cam = camera.getCameraPos();
        MatrixStack ms = c.matrices();
        long now = System.currentTimeMillis();
        var me = mc.player;
        Vec3d pos = me.getLerpedPos(td);

        ms.push();
        ms.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = ms.peek().getPositionMatrix();
        VertexConsumer v = c.consumers().getBuffer(RenderLayers.debugQuads());

        for (var it = rings.iterator(); it.hasNext();) {
            Ring r = it.next();
            float t = (now - r.born) / (float) r.life;
            if (t >= 1) { it.remove(); continue; }
            float rad = r.radius * (1 - (1-t)*(1-t)*(1-t));
            glowRing(v, m, r.pos, rad, 0.22f, (int)(230*(1-t)));
        }

        // Трейл: вертикальная лента по центру спины
        double yaw = Math.toRadians(me.bodyYaw);
        Vec3d back = pos.add(Math.sin(yaw)*0.25, 0, -Math.cos(yaw)*0.25);
        if (Config.Mod.TRAIL.on && !me.isInvisible()) {
            Point last = trail.peekFirst();
            if (last == null || last.pos.squaredDistanceTo(back) > 0.0009) trail.addFirst(new Point(back, now));
        } else trail.clear();
        while (!trail.isEmpty() && now - trail.peekLast().time > TRAIL_MS) trail.removeLast();
        if (camera.isThirdPerson()) {
            Point prev = null; int i = 0;
            for (Point p : trail) {
                if (prev != null) {
                    float a = 1 - (now - prev.time)/(float)TRAIL_MS, b = 1 - (now - p.time)/(float)TRAIL_MS;
                    double h = me.getHeight()/1.8;
                    int ca = Config.flow(i*0.02f, (int)(150*Math.max(0,a))), cb = Config.flow((i+1)*0.02f, (int)(150*Math.max(0,b)));
                    quad(v, m, prev.pos.add(0,0.65*h,0), ca, p.pos.add(0,0.65*h,0), cb, p.pos.add(0,1.35*h,0), cb, prev.pos.add(0,1.35*h,0), ca);
                }
                prev = p; i++;
            }
        }

        // China Hat
        if (Config.Mod.HAT.on && camera.isThirdPerson() && !me.isInvisible()) {
            Vec3d base = pos.add(0, me.getHeight() - 0.02, 0), top = base.add(0, 0.3, 0);
            for (int i = 0; i < 64; i++) {
                Vec3d a = circle(base, 0.58f, i/64f), b = circle(base, 0.58f, (i+1)/64f);
                int ca = Config.flow(i/64f, 120), cb = Config.flow((i+1)/64f, 120);
                quad(v, m, top, Config.flow(0,190), top, Config.flow(0,190), b, cb, a, ca);
                quad(v, m, a, ca|0xFF000000, b, cb|0xFF000000, circle(base,0.6f,(i+1)/64f), cb|0xFF000000, circle(base,0.6f,i/64f), ca|0xFF000000);
            }
        }

        if (Config.Mod.HALO.on && camera.isThirdPerson() && !me.isInvisible())
            glowRing(v, m, pos.add(0, me.getHeight()+0.45+Math.sin(now/400.0)*0.04, 0), 0.32f, 0.09f, 240);
        if (Config.Mod.ORBS.on && camera.isThirdPerson() && !me.isInvisible()) {
            for (int k = 0; k < 3; k++) for (int i = 0; i < 14; i++) {
                double t = (now % 3000)/3000.0 + k/3.0 - i*0.012;
                Vec3d o = circle(pos.add(0, 0.9+Math.sin(t*Math.PI*4)*0.45, 0), 0.8f, (float)t);
                double s = 0.07*(1-i/14.0);
                int col = Config.flow(k/3f, 230-i*15);
                quad(v,m, o.add(-s,0,0),col, o.add(0,s,0),col, o.add(s,0,0),col, o.add(0,-s,0),col);
                quad(v,m, o.add(0,0,-s),col, o.add(0,s,0),col, o.add(0,0,s),col, o.add(0,-s,0),col);
            }
        }

        // Кольцо на цели
        if (Config.Mod.TARGET_RING.on && mc.targetedEntity instanceof LivingEntity e) {
            double wave = Math.sin(now/300.0)*0.5+0.5;
            glowRing(v, m, e.getLerpedPos(td).add(0, e.getHeight()*wave, 0), e.getWidth()*0.9f, 0.1f, 210);
        }
        ms.pop();

        for (var it = damages.iterator(); it.hasNext();) {
            Dmg d = it.next();
            float t = (now - d.born)/900f;
            if (t >= 1) { it.remove(); continue; }
            Vec3d p = d.pos.subtract(cam);
            ms.push();
            ms.translate(p.x, p.y + t*0.8, p.z);
            ms.multiply(camera.getRotation());
            ms.scale(0.03f, -0.03f, 0.03f);
            String s = String.format(Locale.US, "-%.1f HP", d.amount);
            mc.textRenderer.draw(s, -mc.textRenderer.getWidth(s)/2f, 0, ((int)(255*(1-t*0.8f))<<24) | 0xFF5566, true,
                    ms.peek().getPositionMatrix(), c.consumers(), TextRenderer.TextLayerType.NORMAL, 0, LightmapTextureManager.MAX_LIGHT_COORDINATE);
            ms.pop();
        }

        Extras.render(c, mc, ms, td);
        if (!Config.Mod.HP_BAR.on) return;
        for (var ent : mc.world.getEntities()) {
            if (!(ent instanceof LivingEntity e) || e == me || !e.isAlive() || e.isInvisibleTo(me)
                    || e.squaredDistanceTo(me) > 32*32 || !me.canSee(e)) continue;
            label(c, mc, ms, e, e.getLerpedPos(td).subtract(cam));
        }
    }

    private static void label(WorldRenderContext c, MinecraftClient mc, MatrixStack ms, LivingEntity e, Vec3d p) {
        float hp = e.getHealth() + e.getAbsorptionAmount();
        float frac = Math.min(1, e.getHealth()/e.getMaxHealth());
        String s = String.format(Locale.US, "%.1f / %.0f HP", hp, e.getMaxHealth());
        ms.push();
        // выше ника, чтобы не перекрывать его
        ms.translate(p.x, p.y + e.getHeight() + (e.isPlayer() || e.hasCustomName() ? 0.9 : 0.55), p.z);
        ms.multiply(mc.gameRenderer.getCamera().getRotation());
        ms.scale(0.025f, -0.025f, 0.025f);
        Matrix4f m = ms.peek().getPositionMatrix();
        VertexConsumer v = c.consumers().getBuffer(RenderLayers.debugQuads());
        int col = 0xFF000000 | (int)(255*Math.min(1,2-2*frac))<<16 | (int)(255*Math.min(1,2*frac))<<8 | 60;
        float split = -25 + 50*frac;
        rect(v, m, -25, 10, split, 14, col);
        rect(v, m, split, 10, 25, 14, 0x90101018);
        TextRenderer tr = mc.textRenderer;
        tr.draw(s, -tr.getWidth(s)/2f, 0, 0xFFFFFFFF, false, m, c.consumers(),
                TextRenderer.TextLayerType.NORMAL, 0x70000000, LightmapTextureManager.MAX_LIGHT_COORDINATE);
        ms.pop();
    }

    private static Vec3d circle(Vec3d c, float r, float t) {
        double a = t*Math.PI*2;
        return c.add(Math.cos(a)*r, 0, Math.sin(a)*r);
    }
    private static void glowRing(VertexConsumer v, Matrix4f m, Vec3d c, float r, float w, int alpha) {
        for (int i = 0; i < 72; i++) {
            float a = i/72f, b = (i+1)/72f, in = Math.max(0, r-w);
            int ca = Config.flow(a, alpha), cb = Config.flow(b, alpha), za = ca & 0xFFFFFF, zb = cb & 0xFFFFFF;
            quad(v, m, circle(c,in,a), za, circle(c,in,b), zb, circle(c,r,b), cb, circle(c,r,a), ca);
            quad(v, m, circle(c,r,a), ca, circle(c,r,b), cb, circle(c,r+w/2,b), zb, circle(c,r+w/2,a), za);
        }
    }
    private static void quad(VertexConsumer v, Matrix4f m, Vec3d a, int ca, Vec3d b, int cb, Vec3d c, int cc, Vec3d d, int cd) {
        vert(v,m,a,ca); vert(v,m,b,cb); vert(v,m,c,cc); vert(v,m,d,cd);
    }
    private static void vert(VertexConsumer v, Matrix4f m, Vec3d p, int c) {
        v.vertex(m, (float)p.x, (float)p.y, (float)p.z).color(c);
    }
    private static void rect(VertexConsumer v, Matrix4f m, float x1, float y1, float x2, float y2, int c) {
        v.vertex(m,x1,y1,0).color(c); v.vertex(m,x1,y2,0).color(c);
        v.vertex(m,x2,y2,0).color(c); v.vertex(m,x2,y1,0).color(c);
    }
}
