package me.cheat;

import java.util.Map;

public final class Labels {
    private static final Map<String, String[]> ALL = Map.ofEntries(
            e("Range", "Range", "Activation distance"),
            e("Turn", "Turn", "Camera turn speed, 0 = off"),
            e("Sort", "Target", "Nearest or lowest HP"),
            e("Mobs", "Mobs", "Attack mobs too"),
            e("Sword", "Sword", "Auto select sword"),
            e("Speed", "Speed", "Working speed"),
            e("FOV", "FOV", "Target search angle"),
            e("Delay", "Delay", "Pause in ticks (20 = 1 s)"),
            e("MinHP", "Min HP", "Stop when HP is lower"),
            e("HP", "HP", "Triggers at this HP or lower"),
            e("Crystal", "Crystal", "Take totem if a crystal is closer"),
            e("Mode", "Mode", "Smart: by HP, Always: any HP"),
            e("Radius", "Radius", "Mining and crystal distance"),
            e("SelfDist", "Self dist", "Minimum blast distance from you"),
            e("SaveRes", "Save res", "Only when enemy is in web"),
            e("Count", "Count", "Webs around the enemy"),
            e("NoSelf", "No self", "Do not web yourself"),
            e("Charge", "Charge", "Release point, 20 = full"),
            e("Food", "Food", "Eat at this hunger or lower"),
            e("Effect", "Effect", "Particles around players"),
            e("Color", "Color", "Outline when visible"),
            e("Wall", "Wall", "Outline behind walls"),
            e("Health", "Health", "Show player health"),
            e("Armor", "Armor", "Show armor points"),
            e("Items", "Items", "Show held item and offhand"),
            e("Rank", "Rank", "Show server-provided team prefix/suffix"),
            e("Distance", "Distance", "Show distance in blocks"),
            e("Time", "Time", "Notification seconds"),
            e("Height", "Height", "Notification distance from bottom"),
            e("X", "X", "Widget position"),
            e("Y", "Y", "Widget position"),
            e("Size", "Size", "Widget size"));

    private static Map.Entry<String, String[]> e(String key, String name, String help) {
        return Map.entry(key, new String[]{name, help});
    }

    static String name(String key) {
        return ALL.containsKey(key) ? ALL.get(key)[0] : key;
    }

    static String help(String key) {
        return ALL.containsKey(key) ? ALL.get(key)[1] : "";
    }
}
