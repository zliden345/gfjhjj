package com.yosip.client.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.yosip.client.hud.HudElement;
import com.yosip.client.hud.HudManager;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** JSON profiles in config/yosip/. */
public final class ConfigManager {
    private static final Logger LOG = LoggerFactory.getLogger("yosip");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path ROOT = FabricLoader.getInstance().getConfigDir().resolve("yosip");
    private static final Path PROFILES = ROOT.resolve("profiles");
    private static String current = "default";

    private ConfigManager() {}

    public static String current() { return current; }

    public static String sanitize(String name) {
        String clean = name.replaceAll("[^\\p{L}\\p{N}_ -]", "").trim();
        return clean.length() > 24 ? clean.substring(0, 24) : clean;
    }

    public static List<String> list() {
        List<String> names = new ArrayList<>();
        if (Files.isDirectory(PROFILES)) {
            try (Stream<Path> files = Files.list(PROFILES)) {
                files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".json"))
                        .forEach(n -> names.add(n.substring(0, n.length() - 5)));
            } catch (IOException e) {
                LOG.warn("Cannot list profiles", e);
            }
        }
        if (!names.contains(current)) names.add(current);
        names.sort(String::compareToIgnoreCase);
        return names;
    }

    public static void loadStartup() {
        Path pointer = ROOT.resolve("current.txt");
        try {
            if (Files.exists(pointer)) {
                String name = sanitize(Files.readString(pointer));
                if (!name.isEmpty()) current = name;
            }
        } catch (IOException e) {
            LOG.warn("Cannot read current profile", e);
        }
        load(current);
    }

    public static void save() { save(current); }

    public static void save(String name) {
        current = name;
        JsonObject root = new JsonObject();
        JsonObject modules = new JsonObject();
        for (Module m : ModuleManager.all()) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.isEnabled());
            o.addProperty("key", m.getKey());
            JsonObject settings = new JsonObject();
            for (Setting<?> s : m.settings) settings.add(s.name, s.save());
            o.add("settings", settings);
            modules.add(m.name, o);
        }
        root.add("modules", modules);
        JsonObject hud = new JsonObject();
        for (HudElement e : HudManager.elements()) {
            JsonObject o = new JsonObject();
            o.addProperty("x", e.x);
            o.addProperty("y", e.y);
            o.addProperty("visible", e.visible);
            hud.add(e.name, o);
        }
        root.add("hud", hud);
        JsonArray friends = new JsonArray();
        FriendManager.all().forEach(friends::add);
        root.add("friends", friends);
        try {
            Files.createDirectories(PROFILES);
            Path tmp = PROFILES.resolve(name + ".tmp");
            Files.writeString(tmp, GSON.toJson(root));
            Files.move(tmp, PROFILES.resolve(name + ".json"), StandardCopyOption.REPLACE_EXISTING);
            Files.writeString(ROOT.resolve("current.txt"), name);
        } catch (IOException e) {
            LOG.error("Cannot save profile {}", name, e);
        }
    }

    public static void load(String name) {
        current = name;
        Path file = PROFILES.resolve(name + ".json");
        if (!Files.exists(file)) {
            save(name);
            return;
        }
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            JsonObject modules = root.getAsJsonObject("modules");
            for (Module m : ModuleManager.all()) {
                JsonObject o = modules == null ? null : modules.getAsJsonObject(m.name);
                if (o == null) continue;
                JsonObject settings = o.getAsJsonObject("settings");
                for (Setting<?> s : m.settings) {
                    JsonElement v = settings == null ? null : settings.get(s.name);
                    if (v != null) s.load(v);
                }
                m.setKey(o.get("key").getAsInt());
                m.setEnabled(o.get("enabled").getAsBoolean());
            }
            JsonObject hud = root.getAsJsonObject("hud");
            for (HudElement e : HudManager.elements()) {
                JsonObject o = hud == null ? null : hud.getAsJsonObject(e.name);
                if (o == null) continue;
                e.x = o.get("x").getAsFloat();
                e.y = o.get("y").getAsFloat();
                e.visible = o.get("visible").getAsBoolean();
            }
            FriendManager.clear();
            if (root.has("friends")) root.getAsJsonArray("friends").forEach(f -> FriendManager.add(f.getAsString()));
            Files.writeString(ROOT.resolve("current.txt"), name);
        } catch (IOException | RuntimeException e) {
            LOG.error("Cannot load profile {}", name, e);
        }
    }

    public static void delete(String name) {
        try {
            Files.deleteIfExists(PROFILES.resolve(name + ".json"));
        } catch (IOException e) {
            LOG.warn("Cannot delete profile {}", name, e);
        }
        if (name.equals(current)) load("default");
    }
}
