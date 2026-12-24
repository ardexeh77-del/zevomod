package zevo.fx;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;
import java.util.*;

public class ZevoFx implements ClientModInitializer {
    private static final Map<UUID, Long> targets = new HashMap<>();
    private static final Map<UUID, Long> lastPop = new HashMap<>();
    private static final Map<UUID, Integer> pops = new HashMap<>();
    private static long now;

    @Override
    public void onInitializeClient() {
        Config.load();
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.zevofx.menu",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            now++;
            while (key.wasPressed()) mc.setScreen(new FxScreen());
            if (mc.world == null) { targets.clear(); pops.clear(); lastPop.clear(); }
            if (!mc.isPaused()) Animations.tick(mc);
        });
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient()) {
                if (entity instanceof PlayerEntity p) {
                    targets.put(p.getUuid(), now);
                    if (player.getMainHandStack().isOf(Items.MACE) && player.fallDistance > 1.5) fire(Event.MACE, p);
                } else if (entity instanceof EndCrystalEntity) {
                    markNear(new Vec3d(entity.getX(), entity.getY(), entity.getZ()));
                }
            }
            return ActionResult.PASS;
        });
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClient() && world.getBlockState(hit.getBlockPos()).isOf(Blocks.RESPAWN_ANCHOR))
                markNear(Vec3d.ofCenter(hit.getBlockPos()));
            return ActionResult.PASS;
        });
    }

    private static void markNear(Vec3d pos) {
        MinecraftClient mc = MinecraftClient.getInstance();
        for (PlayerEntity p : mc.world.getPlayers())
            if (p != mc.player && p.squaredDistanceTo(pos.x, pos.y, pos.z) < 49) targets.put(p.getUuid(), now);
    }

    public static void onStatus(Entity e, byte status) {
        if (!(e instanceof PlayerEntity p) || p == MinecraftClient.getInstance().player) return;
        UUID id = p.getUuid();
        Long hit = targets.get(id);
        if (hit == null || now - hit > 100) return;
        if (status == 35) { // Totem
            int n = now - lastPop.getOrDefault(id, -1000L) <= 40 ? pops.getOrDefault(id, 0) + 1 : 1;
            pops.put(id, n);
            lastPop.put(id, now);
            if (n == 2) fire(Event.DTAP, p);
            if (n == 3) fire(Event.TRIPLE, p);
        } else if (status == 3) { // Tod
            fire(Event.KILL, p);
            targets.remove(id);
            pops.remove(id);
        }
    }

    private static void fire(Event ev, Entity at) {
        if (Config.on[ev.ordinal()])
            Animations.play(Config.anim[ev.ordinal()], new Vec3d(at.getX(), at.getY(), at.getZ()));
    }

    public enum Event {
        KILL("Kill"), DTAP("D-Tap"), TRIPLE("Triple-Tap"), MACE("Mace-Hit");
        public final String label;
        Event(String l) { label = l; }
    }
}
