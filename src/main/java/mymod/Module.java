package mymod;

public class Module {
    public final String name, category, desc, label;
    public final int min, max, step;
    public boolean on;
    public int key = -1, value;
    public transient boolean held;

    Module(String category, String name, String desc) { this(category, name, desc, null, 0, 0, 0, 0); }

    Module(String category, String name, String desc, String label, int def, int min, int max, int step) {
        this.category = category; this.name = name; this.desc = desc; this.label = label;
        this.value = def; this.min = min; this.max = max; this.step = step;
    }
}
