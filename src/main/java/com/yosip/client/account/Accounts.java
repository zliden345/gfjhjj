package com.yosip.client.account;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.yosip.client.mixin.SessionAccessor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.ProfileKeys;
import net.minecraft.client.session.Session;
import net.minecraft.util.Uuids;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Offline nicknames that can be switched from the main menu, plus the account the launcher started with.
 * Only names are stored, never tokens.
 */
public final class Accounts {
    private static final Logger LOG = LoggerFactory.getLogger("yosip");
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("yosip").resolve("accounts.json");
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");
    private static final List<String> NAMES = new ArrayList<>();
    private static Session launcherSession;
    private static ProfileKeys launcherKeys;
    /** Empty means the launcher account. */
    private static String selected = "";

    private Accounts() {}

    public static List<String> names() { return NAMES; }
    public static String selected() { return selected; }
    public static String launcherName() { return launcherSession.getUsername(); }
    public static boolean valid(String name) { return NAME.matcher(name).matches(); }

    public static void load() {
        MinecraftClient mc = MinecraftClient.getInstance();
        launcherSession = mc.getSession();
        launcherKeys = ((SessionAccessor) mc).yosip$getProfileKeys();
        if (!Files.exists(FILE)) return;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            root.getAsJsonArray("accounts").forEach(e -> {
                String name = e.getAsString();
                if (valid(name) && !NAMES.contains(name)) NAMES.add(name);
            });
            String last = root.get("selected").getAsString();
            if (NAMES.contains(last)) use(last);
        } catch (IOException | RuntimeException e) {
            LOG.error("Cannot read accounts", e);
        }
    }

    public static boolean add(String name) {
        if (!valid(name) || NAMES.contains(name)) return false;
        NAMES.add(name);
        use(name);
        return true;
    }

    public static void remove(String name) {
        NAMES.remove(name);
        if (name.equals(selected)) use("");
        else save();
    }

    /** Switches the session; an empty name returns to the launcher account. */
    public static void use(String name) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world != null) return;
        SessionAccessor access = (SessionAccessor) mc;
        if (name.isEmpty()) {
            access.yosip$setSession(launcherSession);
            access.yosip$setProfileKeys(launcherKeys);
        } else {
            access.yosip$setSession(new Session(name, Uuids.getOfflinePlayerUuid(name), "0",
                    Optional.empty(), Optional.empty(), Session.AccountType.LEGACY));
            access.yosip$setProfileKeys(ProfileKeys.MISSING);
        }
        selected = name;
        save();
    }

    private static void save() {
        JsonObject root = new JsonObject();
        JsonArray list = new JsonArray();
        NAMES.forEach(list::add);
        root.add("accounts", list);
        root.addProperty("selected", selected);
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, new Gson().toJson(root));
        } catch (IOException e) {
            LOG.error("Cannot save accounts", e);
        }
    }
}
