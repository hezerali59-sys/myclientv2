package mymod;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import java.util.*;

public class MenuScreen extends Screen {
    private static final String[] CATS = {"Render", "Visuals", "Movement", "HUD", "Misc"};
    private static final String[] TABS = {"Modules", "HUD", "Theme", "Config"};
    private static final String[] BGS = {"Karartma", "Duz Siyah", "Liquid Glass", "Dalgalar", "Aurora", "Yildizlar", "Matrix"};
    private static final String[] COLORS = {"Mor", "Mavi", "Yesil", "Kirmizi", "Turuncu", "Pembe", "Siyah", "RGB"};
    private static final int W = 112, ROW = 15;
    private static final int[][] pos = {{8, 8}, {126, 8}, {244, 8}, {362, 8}, {244, 60}};
    private static final boolean[] closed = new boolean[5];

    private int tab, drag = -1, dx, dy;
    private boolean dragHud, binding;
    private String search = "";
    private Module selected;

    public MenuScreen() { super(Text.literal("My Client")); }

    @Override public boolean shouldPause() { return false; }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private List<Module> list(String cat) {
        return MyClient.MODULES.stream().filter(m -> m.category.equals(cat)
                && m.name.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))).toList();
    }

    private void text(DrawContext c, String s, int x, int y) { c.drawText(textRenderer, s, x, y, 0xFFFFFFFF, false); }

    private void button(DrawContext c, String s, int x, int y, int w, boolean active) {
        c.fill(x, y, x + w, y + ROW - 1, active ? MyClient.accentColor() : 0xCC262626);
        text(c, s, x + 5, y + 3);
    }

    private void background(DrawContext c, float delta) {
        long t = System.currentTimeMillis();
        int rgb = MyClient.accentColor() & 0xFFFFFF;
        switch (MyClient.background) {
            case 1 -> c.fill(0, 0, width, height, 0xF0000000);
            case 2 -> {
                applyBlur(delta);
                c.fillGradient(0, 0, width, height, 0x30FFFFFF, 0x50000000 | rgb);
            }
            case 3 -> {
                c.fill(0, 0, width, height, 0xB0000000);
                for (int x = 0; x < width; x += 3) for (int i = 0; i < 4; i++) {
                    int y = (int) (height * (0.3 + i * 0.18) + Math.sin(x * 0.02 + t * 0.001 + i) * 25);
                    c.fill(x, y, x + 3, y + 2, 0x90000000 | rgb);
                }
            }
            case 4 -> {
                c.fill(0, 0, width, height, 0xC0050510);
                for (int x = 0; x < width; x += 8) {
                    int len = (int) (height * 0.45 + Math.sin(x * 0.015 + t * 0.0007) * height * 0.2);
                    c.fillGradient(x, 0, x + 8, len, 0x80000000 | rgb, 0);
                }
            }
            case 5, 6 -> {
                c.fill(0, 0, width, height, 0xD0000000);
                boolean matrix = MyClient.background == 6;
                for (int i = 0; i < 140; i++) {
                    int x = (i * 97) % Math.max(width, 1);
                    int y = (int) ((i * 53 + t / (matrix ? 8 : 40) * (1 + i % 3) / 2) % Math.max(height, 1));
                    if (matrix) c.fillGradient(x, y - 22, x + 2, y, 0x0000FF66, 0xFF00FF66);
                    else c.fill(x, y, x + 1 + i % 2, y + 1 + i % 2, 0xFFFFFFFF);
                }
            }
            default -> c.fill(0, 0, width, height, 0x90000000);
        }
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        background(c, delta);
        int panel = (MyClient.opacity * 255 / 100) << 24 | 0x1E1E1E;
        String tip = null;
        if (tab == 0) {
            for (int p = 0; p < CATS.length; p++) {
                int x = pos[p][0], y = pos[p][1];
                List<Module> mods = closed[p] ? List.of() : list(CATS[p]);
                c.fill(x, y, x + W, y + 18 + mods.size() * ROW + 2, panel);
                text(c, CATS[p], x + 6, y + 5);
                text(c, closed[p] ? ">" : "v", x + W - 10, y + 5);
                for (int i = 0; i < mods.size(); i++) {
                    Module m = mods.get(i);
                    int ry = y + 18 + i * ROW;
                    boolean hover = in(mx, my, x, ry, W, ROW);
                    if (m.on) c.fill(x + 3, ry, x + W - 3, ry + ROW - 1, MyClient.accentColor());
                    else if (hover) c.fill(x + 3, ry, x + W - 3, ry + ROW - 1, 0x40FFFFFF);
                    if (MyClient.waves) for (int k = 4; k < W - 4; k += 4)
                        c.fill(x + k, ry + 11 + (int) (Math.sin(k * 0.06 + i) * 2), x + k + 4,
                                ry + 12 + (int) (Math.sin(k * 0.06 + i) * 2), 0x18FFFFFF);
                    text(c, m.name, x + 6, ry + 3);
                    if (hover) tip = m.desc + " (sag tik: ayar)";
                }
            }
            button(c, search.isEmpty() ? "Ara: yaz..." : "Ara: " + search, width / 2 - 70, height - 44, 140, false);
        } else if (tab == 1) {
            text(c, "HUD yazilarinin yerini surukleyerek degistir", 10, height / 2);
            c.fill(MyClient.hudX, MyClient.hudY, MyClient.hudX + 90, MyClient.hudY + 40, 0x80FFFFFF);
            text(c, "HUD", MyClient.hudX + 4, MyClient.hudY + 4);
        } else if (tab == 2) {
            text(c, "Arka plan", 20, 20);
            for (int i = 0; i < BGS.length; i++) button(c, BGS[i], 20, 34 + i * ROW, 100, MyClient.background == i);
            text(c, "Renk", 135, 20);
            for (int i = 0; i < COLORS.length; i++) button(c, COLORS[i], 135, 34 + i * ROW, 80, MyClient.accent == i);
            button(c, "Panel: %" + MyClient.opacity, 230, 34, 110, false);
            button(c, "Dalga cizgileri", 230, 34 + ROW, 110, MyClient.waves);
        } else {
            button(c, "Ayarlari kaydet", 20, 30, 140, false);
            button(c, "Tum modulleri kapat", 20, 30 + ROW, 140, false);
        }
        for (int i = 0; i < TABS.length; i++) button(c, TABS[i], width / 2 - 110 + i * 56, height - 22, 54, tab == i);
        if (selected != null) {
            int x = width / 2 - 70, y = height / 2 - 30;
            c.fill(x - 4, y - 18, x + 144, y + 34, 0xF0101010);
            text(c, selected.name, x, y - 12);
            String key = binding ? "bir tusa bas..." : selected.key < 0 ? "yok"
                    : InputUtil.fromKeyCode(selected.key, 0).getLocalizedText().getString();
            button(c, "Tus: " + key, x, y, 140, binding);
            if (selected.label != null) button(c, selected.label + ": " + selected.value + "  (sol +, sag -)", x, y + ROW, 140, false);
        } else if (tip != null) {
            int tx = Math.min(mx + 8, width - textRenderer.getWidth(tip) - 6);
            c.fill(tx - 3, my + 8, tx + textRenderer.getWidth(tip) + 3, my + 22, 0xF0000000);
            text(c, tip, tx, my + 11);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        if (selected != null) {
            int x = width / 2 - 70, y = height / 2 - 30;
            if (in(mx, my, x, y, 140, ROW)) binding = true;
            else if (selected.label != null && in(mx, my, x, y + ROW, 140, ROW)) {
                int v = selected.value + (b == 1 ? -selected.step : selected.step);
                selected.value = v > selected.max ? selected.min : v < selected.min ? selected.max : v;
            } else { selected = null; binding = false; }
            MyClient.save();
            return true;
        }
        for (int i = 0; i < TABS.length; i++)
            if (in(mx, my, width / 2 - 110 + i * 56, height - 22, 54, ROW)) { tab = i; return true; }
        if (tab == 0) {
            for (int p = CATS.length - 1; p >= 0; p--) {
                int x = pos[p][0], y = pos[p][1];
                if (in(mx, my, x, y, W, 18)) {
                    if (b == 1) closed[p] = !closed[p];
                    else if (mx > x + W - 16) closed[p] = !closed[p];
                    else { drag = p; dx = (int) mx - x; dy = (int) my - y; }
                    return true;
                }
                if (closed[p]) continue;
                List<Module> mods = list(CATS[p]);
                for (int i = 0; i < mods.size(); i++) if (in(mx, my, x, y + 18 + i * ROW, W, ROW)) {
                    if (b == 1) selected = mods.get(i);
                    else { mods.get(i).on = !mods.get(i).on; MyClient.save(); }
                    return true;
                }
            }
        } else if (tab == 1) {
            dragHud = true;
        } else if (tab == 2) {
            for (int i = 0; i < BGS.length; i++) if (in(mx, my, 20, 34 + i * ROW, 100, ROW)) MyClient.background = i;
            for (int i = 0; i < COLORS.length; i++) if (in(mx, my, 135, 34 + i * ROW, 80, ROW)) MyClient.accent = i;
            if (in(mx, my, 230, 34, 110, ROW)) MyClient.opacity = MyClient.opacity >= 100 ? 40 : MyClient.opacity + 15;
            if (in(mx, my, 230, 34 + ROW, 110, ROW)) MyClient.waves = !MyClient.waves;
            MyClient.save();
        } else {
            if (in(mx, my, 20, 30, 140, ROW)) MyClient.save();
            if (in(mx, my, 20, 30 + ROW, 140, ROW)) { MyClient.MODULES.forEach(m -> m.on = false); MyClient.save(); }
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int b, double ddx, double ddy) {
        if (drag >= 0) { pos[drag][0] = (int) mx - dx; pos[drag][1] = (int) my - dy; }
        if (dragHud) {
            MyClient.hudX = Math.max(0, Math.min((int) mx, width - 90));
            MyClient.hudY = Math.max(0, Math.min((int) my, height - 40));
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int b) {
        drag = -1;
        if (dragHud) { dragHud = false; MyClient.save(); }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (binding) { // ESC veya Delete tusu atamayi siler
            selected.key = key == 256 || key == 261 ? -1 : key;
            selected.held = true;
            binding = false;
            MyClient.save();
            return true;
        }
        if (key == 259 && !search.isEmpty()) { search = search.substring(0, search.length() - 1); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean charTyped(char ch, int mods) {
        if (tab == 0 && selected == null && search.length() < 20) search += ch;
        return true;
    }
}
