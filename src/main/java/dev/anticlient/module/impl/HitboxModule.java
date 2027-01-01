package dev.anticlient.module.impl;

import dev.anticlient.module.Module;
import dev.anticlient.module.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class HitboxModule extends Module {
    private final Setting.Bool players = add(new Setting.Bool("players", "Gracze", true));
    private final Setting.Bool mobs = add(new Setting.Bool("mobs", "Moby", true));
    private final Setting.Bool others = add(new Setting.Bool("others", "Pozostałe obiekty", false));
    private final Setting.Slider line = add(new Setting.Slider("line", "Grubość linii", 2, 1, 6, 0.5));
    private final Setting.Color boxColor = add(new Setting.Color("color", "Kolor", 0x7C5CFF));
    private final Setting.Slider opacity = add(new Setting.Slider("opacity", "Krycie", 1, 0.1, 1, 0.05));

    public HitboxModule() { super("hitbox", "Hitboxy", false, true); }

    public void emit() {
        Minecraft mc = Minecraft.getInstance();
        if (!enabled() || mc.level == null || mc.player == null) return;

        int color = (int) (opacity.get() * 255) << 24 | boxColor.value;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        double max = mc.options.getEffectiveRenderDistance() * 16.0;

        for (Entity e : mc.level.entitiesForRendering()) {
            if (e.isInvisible()) continue;
            if (Math.abs(e.getX() - mc.player.getX()) > max || Math.abs(e.getZ() - mc.player.getZ()) > max) continue;
            if (e == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson()) continue;
            boolean show = e instanceof Player ? players.value
                    : e instanceof LivingEntity ? mobs.value : others.value;
            if (!show) continue;

            Gizmos.cuboid(e.getBoundingBox().move(e.getPosition(partial).subtract(e.position())),
                    GizmoStyle.stroke(color, (float) line.get()));
        }
    }
}