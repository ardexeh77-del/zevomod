package zevo.fx;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

public class FxScreen extends Screen {
    public FxScreen() { super(Text.literal("Zevo FX")); }

    @Override
    protected void init() {
        int x = width / 2 - 160;
        for (ZevoFx.Event ev : ZevoFx.Event.values()) {
            int i = ev.ordinal(), y = 50 + i * 26;
            add(ev.label + ": " + (Config.on[i] ? "§aAN" : "§cAUS"), x, y, 110, () -> {
                Config.on[i] = !Config.on[i];
                Config.save();
                clearAndInit();
            });
            add("§d" + Animations.NAMES[Config.anim[i]], x + 115, y, 130, () -> {
                Config.anim[i] = (Config.anim[i] + 1) % Animations.NAMES.length;
                Config.save();
                clearAndInit();
            });
            add("Vorschau", x + 250, y, 70, () -> preview(Config.anim[i]));
        }
        add("Fertig", width / 2 - 50, 162, 100, this::close);
    }

    private void add(String text, int x, int y, int w, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(text), b -> action.run()).dimensions(x, y, w, 20).build());
    }

    private void preview(int anim) {
        if (client.player == null) return;
        double yaw = Math.toRadians(client.player.getYaw());
        Vec3d pos = new Vec3d(client.player.getX() - Math.sin(yaw) * 6, client.player.getY(),
                client.player.getZ() + Math.cos(yaw) * 6);
        close();
        Animations.play(anim, pos);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, "§5§lZevo FX", width / 2, 25, 0xFFFFFFFF);
    }

    @Override
    public boolean shouldPause() { return false; }
}
