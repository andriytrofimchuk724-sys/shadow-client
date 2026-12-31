package me.cheat;

import java.util.ArrayList;
import java.util.List;

public class Module {
    public static final List<Module> ALL = new ArrayList<>();

    public static class Setting {
        public final String name;
        public final float min, max, step;
        public float value;
        public String[] options;
        public boolean open;

        Setting(String name, float value, float min, float max, float step) {
            this.name = name;
            this.value = value;
            this.min = min;
            this.max = max;
            this.step = step;
        }

        public void change(int direction) {
            value = Math.max(min, Math.min(max, value + direction * step));
        }
    }

    public final String name, category;
    public final List<Setting> settings = new ArrayList<>();
    public boolean on, keyWasDown, expanded;
    public int key = -1;

    Module(String category, String name) {
        this.category = category;
        this.name = name;
        ALL.add(this);
    }

    Module set(String name, float value, float min, float max, float step) {
        settings.add(new Setting(name, value, min, max, step));
        return this;
    }

    void choices(String setting, String... options) {
        for (Setting s : settings) if (s.name.equals(setting)) s.options = options;
    }

    public float get(String name) {
        for (Setting s : settings) if (s.name.equals(name)) return s.value;
        return 0;
    }
}
