package zevo.fx;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import java.util.*;

public class Animations {
    public static final String[] NAMES = {"GG Hologramm", "Bombe mit GG", "China-Drache"};
    private static final String[] G = {".###.", "#...#", "#....", "#.###", "#...#", "#...#", ".###."};
    private static final List<Anim> active = new ArrayList<>();
    private static final Random random = new Random();

    private static class Anim {
        int type, age;
        Vec3d pos, right;
    }

    public static void play(int type, Vec3d pos) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        Anim a = new Anim();
        a.type = type;
        a.pos = pos;
        double yaw = Math.toRadians(mc.player.getYaw());
        a.right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        active.add(a);
    }

    public static void tick(MinecraftClient mc) {
        if (mc.world == null) { active.clear(); return; }
        for (Iterator<Anim> it = active.iterator(); it.hasNext(); ) {
            Anim a = it.next();
            boolean done = switch (a.type) {
                case 0 -> gg(a, a.pos.add(a.right.multiply(1.8)).add(0, 1.2, 0), a.age) || a.age >= 50;
                case 1 -> bomb(mc, a);
                default -> dragon(mc, a);
            };
            a.age++;
            if (done) it.remove();
        }
    }

    // Leuchtendes "GG", baut sich Zeile für Zeile auf
    private static boolean gg(Anim a, Vec3d center, int age) {
        if (age % 3 != 0) return false;
        for (int row = 0; row < 7 && row <= age / 2; row++)
            for (int col = 0; col < 11; col++) {
                if (col == 5 || G[row].charAt(col % 6) != '#') continue;
                Vec3d p = center.add(a.right.multiply((col - 5) * 0.16)).add(0, (3 - row) * 0.16, 0);
                int color = (row + age / 3) % 7 == 0 ? 0xFFFFFF : col < 5 ? 0xC77DFF : 0x4DE8FF;
                dust(p, color, 0.7f, 4);
            }
        return false;
    }

    private static boolean bomb(MinecraftClient mc, Anim a) {
        Vec3d c = a.pos.add(a.right.multiply(1.8)).add(0, 1.0, 0);
        if (a.age < 30) {
            if (a.age % 3 == 0)
                for (int i = 0; i < 60; i++) {
                    double y = 1 - 2 * (i + 0.5) / 60, r = Math.sqrt(1 - y * y), t = i * 2.39996;
                    dust(c.add(r * Math.cos(t) * 0.45, y * 0.45, r * Math.sin(t) * 0.45),
                            a.age > 18 && a.age % 6 == 0 ? 0xFF2222 : 0x222222, 0.9f, 4);
                }
            particle(ParticleTypes.FLAME, c.add(0, 0.7 - a.age * 0.006, 0), Vec3d.ZERO, 3);
        } else if (a.age == 30) {
            particle(ParticleTypes.EXPLOSION_EMITTER, c, Vec3d.ZERO, 0);
            for (int i = 0; i < 160; i++) {
                Vec3d v = new Vec3d(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
                particle(ParticleTypes.FIREWORK, c, v.multiply(0.35), 0);
            }
            mc.player.playSound(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 0.8f, 1f);
        } else {
            gg(a, c.add(0, 0.8, 0), a.age - 30);
        }
        return a.age >= 65;
    }

    // Drache windet sich um den Gegner nach oben
    private static Vec3d path(Anim a, double t) {
        double angle = t * 0.2, radius = 1.6 + Math.sin(t * 0.35) * 0.3;
        return a.pos.add(Math.cos(angle) * radius, t * 0.085 + Math.sin(t * 0.5) * 0.2, Math.sin(angle) * radius);
    }

    private static boolean dragon(MinecraftClient mc, Anim a) {
        if (a.age == 0) mc.player.playSound(SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 0.5f, 1.3f);
        if (a.age % 2 != 0) return false;
        for (int k = 0; k < 50; k++) {
            double t = a.age - k * 0.5;
            if (t < 0) break;
            Vec3d p = path(a, t);
            float size = 1.8f - k * 0.025f;
            dust(p, k % 6 < 3 ? 0xE01B1B : 0xF23C14, size, 3);
            dust(p.add(0, 0.2, 0), 0xFFD23C, size * 0.6f, 3);
            if (k % 12 == 6) { dust(p.add(0.25, -0.25, 0), 0xFFD23C, 0.8f, 3); dust(p.add(-0.25, -0.25, 0), 0xFFD23C, 0.8f, 3); }
        }
        Vec3d head = path(a, a.age);
        Vec3d forward = path(a, a.age + 1).subtract(head).normalize();
        Vec3d side = new Vec3d(-forward.z, 0, forward.x).normalize();
        for (int i = 0; i < 25; i++)
            dust(head.add(random.nextGaussian() * 0.14, random.nextGaussian() * 0.11, random.nextGaussian() * 0.14), 0xE01B1B, 1.6f, 3);
        for (int s = -1; s <= 1; s += 2) {
            particle(ParticleTypes.FLAME, head.add(side.multiply(s * 0.22)).add(forward.multiply(0.3)).add(0, 0.15, 0), Vec3d.ZERO, 3);
            for (int i = 1; i <= 5; i++) {
                dust(head.add(side.multiply(s * (0.2 + i * 0.06))).add(0, 0.2 + i * 0.12, 0), 0xFFD23C, 0.8f, 3);
                dust(head.add(forward.multiply(0.45 - i * 0.12)).add(side.multiply(s * i * 0.18)), 0xFFFFFF, 0.5f, 3);
            }
        }
        return a.age >= 70;
    }

    private static void dust(Vec3d p, int color, float size, int life) {
        particle(new DustParticleEffect(color, size), p, Vec3d.ZERO, life);
    }

    private static void particle(ParticleEffect effect, Vec3d p, Vec3d v, int life) {
        Particle particle = MinecraftClient.getInstance().particleManager.addParticle(effect, p.x, p.y, p.z, v.x, v.y, v.z);
        if (particle != null && life > 0) particle.setMaxAge(life);
    }
}
