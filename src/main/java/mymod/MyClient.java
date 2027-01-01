package mymod;

import com.google.gson.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.*;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import java.nio.file.*;
import java.time.LocalTime;
import java.util.*;

public class MyClient implements ClientModInitializer {
    public static final List<Module> MODULES = new ArrayList<>();
    public static int background = 2, accent = 0, opacity = 85, hudX = 4, hudY = 4, oldFov = -1;
    public static boolean waves = true;
    private static boolean wasOnGround = true, gaveVision = false, wasRaining = false;
    private static Object lastWorld = null;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("myclient.json");

    static {
        add(new Module("Render", "Fullbright", "Karanlikta gorus"));
        add(new Module("Render", "No Rain", "Yagmuru gizler"));
        add(new Module("Render", "Time Changer", "Gorunen saati degistirir", "Saat", 6, 0, 23, 1));
        add(new Module("Render", "Low Health Warning", "Can azalinca kirmizi cerceve", "Can", 8, 2, 18, 2));
        add(new Module("Visuals", "Custom Crosshair", "Ek nisangah", "Boyut", 4, 2, 12, 1));
        add(new Module("Visuals", "Custom FOV", "Gorus acisi", "FOV", 90, 30, 110, 5));
        add(new Module("Visuals", "Jump Particles", "Ziplayinca parcacik", "Adet", 16, 4, 48, 4));
        add(new Module("Render", "Block Overlay", "Baktigin blogu renkli cizer"));
        add(new Module("Render", "Color Tint", "Ekrana renk tonu", "Yogunluk", 10, 5, 40, 5));
        add(new Module("Visuals", "Hit Particles", "Vurunca parcacik", "Adet", 12, 4, 32, 4));
        add(new Module("Visuals", "Jump Circles", "Yere inince halka", "Adet", 24, 8, 48, 8));
        add(new Module("Visuals", "Aura Particles", "Etrafinda donen parcacik"));
        add(new Module("Misc", "Weather Notifier", "Yagmur baslayip bitince haber verir"));
        add(new Module("HUD", "Ping", "Sunucu gecikmesi"));
        add(new Module("HUD", "Speed", "Hizin (blok/sn)"));
        add(new Module("HUD", "Direction", "Baktigin yon"));
        add(new Module("HUD", "Memory", "RAM kullanimi"));
        add(new Module("HUD", "Potion Effects", "Aktif efektler"));
        add(new Module("HUD", "Hotkeys", "Tus atanmis moduller"));
        add(new Module("Movement", "Toggle Sprint", "Surekli kosma tusu basili"));
        add(new Module("HUD", "Watermark", "Client adi"));
        add(new Module("HUD", "FPS", "Kare hizi"));
        add(new Module("HUD", "Coordinates", "Konumun"));
        add(new Module("HUD", "Clock", "Gercek saat"));
        add(new Module("HUD", "Keystrokes", "Basilan hareket tuslari"));
        add(new Module("HUD", "Armor HUD", "Giydigin zirh"));
        add(new Module("HUD", "Module List", "Acik modullerin listesi"));
    }

    private static void add(Module m) { MODULES.add(m); }

    public static Module get(String name) {
        for (Module m : MODULES) if (m.name.equals(name)) return m;
        throw new IllegalArgumentException(name);
    }

    @Override
    public void onInitializeClient() {
        load();
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Menuyu Ac", InputUtil.Type.KEYSYM, 344, "My Client")); // 344 = Sag Shift
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (open.wasPressed()) if (mc.currentScreen == null) mc.setScreen(new MenuScreen());
            tick(mc);
        });
        HudRenderCallback.EVENT.register((ctx, counter) -> hud(ctx));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            Module m = get("Hit Particles");
            if (world.isClient && m.on) for (int i = 0; i < m.value; i++) {
                double a = Math.PI * 2 * i / m.value;
                world.addParticle(ParticleTypes.CRIT, entity.getX(), entity.getY() + entity.getHeight() / 2,
                        entity.getZ(), Math.cos(a) * 0.4, 0.1, Math.sin(a) * 0.4);
            }
            return ActionResult.PASS;
        });

        WorldRenderEvents.BLOCK_OUTLINE.register((context, outline) -> {
            if (!get("Block Overlay").on) return true;
            BlockPos p = outline.blockPos();
            Box box = new Box(p).expand(0.002).offset(-outline.cameraX(), -outline.cameraY(), -outline.cameraZ());
            int c = accentColor();
            WorldRenderer.drawBox(context.matrixStack(), context.consumers().getBuffer(RenderLayer.getLines()), box,
                    (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1f);
            return false;
        });
    }

    private static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        for (Module m : MODULES) {
            boolean down = m.key >= 0 && InputUtil.isKeyPressed(mc.getWindow().getHandle(), m.key);
            if (down && !m.held && mc.currentScreen == null) { m.on = !m.on; save(); }
            m.held = down;
        }
        if (get("Fullbright").on) {
            mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
            gaveVision = true;
        } else if (gaveVision) {
            mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            gaveVision = false;
        }
        if (get("No Rain").on) mc.world.setRainGradient(0);
        if (get("Time Changer").on) mc.world.setTimeOfDay(((get("Time Changer").value + 18) % 24) * 1000L);
        if (get("Toggle Sprint").on) mc.options.sprintKey.setPressed(true);

        Module fov = get("Custom FOV");
        if (fov.on) {
            if (oldFov < 0) { oldFov = mc.options.getFov().getValue(); save(); }
            mc.options.getFov().setValue(fov.value);
        } else if (oldFov >= 0) {
            mc.options.getFov().setValue(oldFov);
            oldFov = -1;
            save();
        }

        boolean ground = mc.player.isOnGround();
        Module jump = get("Jump Particles");
        if (jump.on && wasOnGround && !ground && mc.player.getVelocity().y > 0) {
            for (int i = 0; i < jump.value; i++) {
                double a = Math.PI * 2 * i / jump.value;
                mc.world.addParticle(ParticleTypes.END_ROD, mc.player.getX(), mc.player.getY() + 0.1,
                        mc.player.getZ(), Math.cos(a) * 0.12, 0, Math.sin(a) * 0.12);
            }
        }
        Module circle = get("Jump Circles");
        if (circle.on && !wasOnGround && ground) {
            for (int i = 0; i < circle.value; i++) {
                double a = Math.PI * 2 * i / circle.value;
                mc.world.addParticle(ParticleTypes.END_ROD, mc.player.getX() + Math.cos(a), mc.player.getY() + 0.05,
                        mc.player.getZ() + Math.sin(a), 0, 0, 0);
            }
        }
        wasOnGround = ground;

        if (get("Aura Particles").on) {
            double a = mc.player.age * 0.25;
            mc.world.addParticle(ParticleTypes.WITCH, mc.player.getX() + Math.cos(a) * 0.8, mc.player.getY() + 1,
                    mc.player.getZ() + Math.sin(a) * 0.8, 0, 0, 0);
        }

        boolean raining = mc.world.isRaining();
        if (lastWorld == mc.world && raining != wasRaining && get("Weather Notifier").on)
            mc.player.sendMessage(Text.literal(raining ? "Yagmur basladi" : "Yagmur durdu"), true);
        lastWorld = mc.world;
        wasRaining = raining;
    }

    public static int accentColor() {
        int[] c = {0xFF8B5CF6, 0xFF3B82F6, 0xFF10B981, 0xFFEF4444, 0xFFF59E0B, 0xFFEC4899, 0xFF000000};
        if (accent >= c.length) {
            float hue = (System.currentTimeMillis() % 5000) / 5000f;
            return 0xFF000000 | net.minecraft.util.math.MathHelper.hsvToRgb(hue, 0.7f, 0.9f);
        }
        return c[accent];
    }

    private static void hud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        List<String> lines = new ArrayList<>();
        if (get("Watermark").on) lines.add("My Client");
        if (get("FPS").on) lines.add("FPS: " + mc.getCurrentFps());
        if (get("Coordinates").on) lines.add("XYZ: " + mc.player.getBlockPos().toShortString());
        if (get("Clock").on) lines.add(String.format("%02d:%02d", LocalTime.now().getHour(), LocalTime.now().getMinute()));
        if (get("Keystrokes").on) {
            var o = mc.options;
            lines.add((o.forwardKey.isPressed() ? "[W]" : " W ") + (o.leftKey.isPressed() ? "[A]" : " A ")
                    + (o.backKey.isPressed() ? "[S]" : " S ") + (o.rightKey.isPressed() ? "[D]" : " D "));
        }
        if (get("Ping").on && mc.getNetworkHandler() != null) {
            var entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (entry != null) lines.add("Ping: " + entry.getLatency() + " ms");
        }
        if (get("Speed").on) {
            double dx = mc.player.getX() - mc.player.prevX, dz = mc.player.getZ() - mc.player.prevZ;
            lines.add(String.format("Hiz: %.1f b/s", Math.sqrt(dx * dx + dz * dz) * 20));
        }
        if (get("Direction").on) lines.add("Yon: " + mc.player.getHorizontalFacing().asString());
        if (get("Memory").on) {
            Runtime r = Runtime.getRuntime();
            lines.add("RAM: " + (r.totalMemory() - r.freeMemory()) / 1048576 + " / " + r.maxMemory() / 1048576 + " MB");
        }
        if (get("Potion Effects").on) for (StatusEffectInstance e : mc.player.getStatusEffects()) {
            String time = e.isInfinite() ? "sonsuz" : String.format("%d:%02d", e.getDuration() / 1200, e.getDuration() / 20 % 60);
            lines.add(e.getEffectType().value().getName().getString() + " " + (e.getAmplifier() + 1) + " (" + time + ")");
        }
        if (get("Hotkeys").on) for (Module m : MODULES) if (m.key >= 0)
            lines.add(m.name + " [" + InputUtil.fromKeyCode(m.key, 0).getLocalizedText().getString() + "]");
        if (get("Color Tint").on)
            ctx.fill(0, 0, w, h, (get("Color Tint").value * 255 / 100) << 24 | (accentColor() & 0xFFFFFF));
        int y = hudY;
        for (String s : lines) { ctx.drawText(mc.textRenderer, s, hudX, y, accentColor() | 0x00303030, true); y += 11; }
        if (get("Armor HUD").on) {
            int x = hudX;
            for (ItemStack item : mc.player.getArmorItems()) { ctx.drawItem(item, x, y); x += 18; }
        }
        if (get("Module List").on) {
            int ry = 4;
            for (Module m : MODULES) if (m.on) {
                ctx.drawText(mc.textRenderer, m.name, w - mc.textRenderer.getWidth(m.name) - 4, ry, 0xFFFFFFFF, true);
                ry += 10;
            }
        }
        if (get("Custom Crosshair").on) {
            int s = get("Custom Crosshair").value, cx = w / 2, cy = h / 2, c = accentColor() | 0x00404040;
            ctx.fill(cx - s, cy, cx + s + 1, cy + 1, c);
            ctx.fill(cx, cy - s, cx + 1, cy + s + 1, c);
        }
        Module low = get("Low Health Warning");
        if (low.on && mc.player.getHealth() <= low.value) {
            int c = 0x88FF0000;
            ctx.fill(0, 0, w, 4, c); ctx.fill(0, h - 4, w, h, c);
            ctx.fill(0, 4, 4, h - 4, c); ctx.fill(w - 4, 4, w, h - 4, c);
        }
    }

    static class Data {
        int background, accent, opacity, hudX, hudY, oldFov;
        boolean waves;
        Map<String, int[]> modules = new HashMap<>();
    }

    public static void save() {
        Data d = new Data();
        d.background = background; d.accent = accent; d.opacity = opacity;
        d.hudX = hudX; d.hudY = hudY; d.oldFov = oldFov; d.waves = waves;
        for (Module m : MODULES) d.modules.put(m.name, new int[]{m.on ? 1 : 0, m.key, m.value});
        try { Files.writeString(FILE, new Gson().toJson(d)); }
        catch (Exception e) { e.printStackTrace(); }
    }

    private static void load() {
        try {
            if (!Files.exists(FILE)) return;
            Data d = new Gson().fromJson(Files.readString(FILE), Data.class);
            background = d.background; accent = d.accent; opacity = d.opacity;
            hudX = d.hudX; hudY = d.hudY; oldFov = d.oldFov; waves = d.waves;
            for (Module m : MODULES) {
                int[] v = d.modules.get(m.name);
                if (v != null) { m.on = v[0] == 1; m.key = v[1]; m.value = v[2]; }
            }
        } catch (Exception e) { e.printStackTrace(); }
    }
}
