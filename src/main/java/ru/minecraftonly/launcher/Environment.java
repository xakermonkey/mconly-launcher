package ru.minecraftonly.launcher;

import ru.minecraftonly.launcher.gui.frames.main.n.Mod;
import ru.minecraftonly.launcher.gui.frames.main.n.Mods;

import javax.crypto.*;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.PBEParameterSpec;
import java.io.*;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public class Environment {
    public static final int DEFAULT_MEMORY_MB = 1024;
    private static final File userdataFile = new File(Util.getWorkingDirectory(), "userdata");
    public static String username = "";
    public static String password = "";
    public static String serverAddress = null;
    public static GameServer currentServer = null;
    public static boolean noUpdate = false;
    public static int selectedMemoryMb = -1;
    public static HashMap<String, MemoryProfile> memoryProfiles = new HashMap<>();
    public static boolean isMonitoringEnabled = true;
    public static boolean autoLogin = true;
    public static boolean fullscreen = true;
    public static boolean consoleEnabled = false;
    public static boolean isNewsEnabled = true;
    public static boolean hideWarnings = false;
    public static boolean clientOptimize = false;
    public static boolean clientOptimize2 = false;
    public static boolean savePassword = true;
    public static boolean redownloadClient = false;
    public static int themeId = 0;
    private static String userSalt = null;

    public static void setUserData(String login, String pass, boolean z) {
        username = login;
        password = pass;
        savePassword = z;
        saveUserData();
    }

    public static void toggleNoUpdate() {
        noUpdate = !noUpdate;
        saveUserData();
    }

    private static Cipher createCipher(int opmode) throws Exception {
        byte[] salt = new byte[8];
        new Random(43287234L).nextBytes(salt);
        SecretKey key = SecretKeyFactory.getInstance("PBEWithMD5AndDES").generateSecret(new PBEKeySpec(getUserSalt().toCharArray()));
        Cipher cipher = Cipher.getInstance("PBEWithMD5AndDES");
        cipher.init(opmode, key, new PBEParameterSpec(salt, 5));
        return cipher;
    }

    public static void loadUserData() {
        if (!userdataFile.exists()) return;

        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(
                        new CipherInputStream(Files.newInputStream(userdataFile.toPath()), createCipher(2))
                )
        )) {
            String line;
            while ((line = in.readLine()) != null) {
                if (!line.contains(":")) continue;
                String key = line.substring(0, line.indexOf(":"));
                String value = line.substring(line.indexOf(":") + 1);
                switch (key) {
                    case "username":
                        username = value;
                        break;
                    case "password":
                        password = value;
                        break;
                    case "server":
                        serverAddress = value;
                        break;
                    case "noupdate":
                        noUpdate = value.equals("true");
                        break;
                    case "autologin":
                        autoLogin = value.equals("true");
                        break;
                    case "fullscreen":
                        fullscreen = value.equals("true");
                        break;
                    case "console":
                        consoleEnabled = value.equals("true");
                        break;
                    case "hidewarn":
                        hideWarnings = value.equals("true");
                        break;
                    case "clientOptimize":
                        clientOptimize = value.equals("true");
                        break;
                    case "clientOptimize2":
                        clientOptimize2 = value.equals("true");
                        break;
                    case "themeId":
                        themeId = Integer.parseInt(value);
                        break;
                    case "defaultMemory":
                        if ("true".equals(value)) selectedMemoryMb = -2;
                        break;
                    case "memory":
                        if (selectedMemoryMb != -2) selectedMemoryMb = Integer.parseInt(value);
                        break;
                }
                for (Mod mod : Mods.e) {
                    if (key.equals(mod.A)) {
                        mod.I = value.equals("true");
                    }
                }
                if (key.startsWith("memoryType")) {
                    memoryProfiles.put(key.split("-")[1], new MemoryProfile(value));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void saveUserData() {
        try {
            new File(Util.getWorkingDirectory()).mkdirs();
            if (!userdataFile.exists()) {
                userdataFile.createNewFile();
            }
            BufferedWriter out = new BufferedWriter(new OutputStreamWriter(new CipherOutputStream(Files.newOutputStream(userdataFile.toPath()), createCipher(1))));
            writeString(out, "username", savePassword ? username : "");
            writeString(out, "password", savePassword ? password : "");
            writeString(out, "server", currentServer.serverName);
            writeBoolean(out, "noupdate", noUpdate);
            writeBoolean(out, "autologin", autoLogin);
            writeBoolean(out, "fullscreen", fullscreen);
            writeBoolean(out, "console", consoleEnabled);
            writeBoolean(out, "clientOptimize", clientOptimize);
            writeBoolean(out, "clientOptimize2", clientOptimize2);
            writeBoolean(out, "hidewarn", hideWarnings);
            writeInt(out, "themeId", themeId);
            for (Mod mod : Mods.e) {
                writeBoolean(out, mod.A, mod.I);
            }
            for (Map.Entry<String, MemoryProfile> e : memoryProfiles.entrySet()) {
                writeString(out, "memoryType-" + e.getKey(), e.getValue().toString());
            }
            out.close();
        } catch (Exception e2) {
            e2.printStackTrace();
        }
    }

    private static void writeInt(BufferedWriter out, String key, int value) throws IOException {
        writeString(out, key, value + "");
    }

    private static void writeBoolean(BufferedWriter out, String key, boolean z) throws IOException {
        writeString(out, key, z ? "true" : "false");
    }

    private static void writeString(BufferedWriter out, String key, String value) throws IOException {
        out.write(key + ":" + value + "\n");
    }

    private static String getUserSalt() {
        if (userSalt == null) {
            userSalt = "SomePasswordSalt;";
            try {
                userSalt = userSalt + URLEncoder.encode(System.getProperty("user.name"), "UTF-8");
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return userSalt;
    }

    public static void setMemory(String type, int value) {
        getOrCreateMemoryProfile(type, true).minMemoryMb = value;
    }

    public static int getMemory(String type) {
        return getOrCreateMemoryProfile(type, false).getMemoryMb();
    }

    public static int getMinMemory(String type) {
        return getOrCreateMemoryProfile(type, false).minMemoryMb;
    }

    public static void setCurrentMemory(int memory) {
        getOrCreateMemoryProfile(currentServer.serverId, false).setAllocatedMemoryMb(memory);
    }

    private static MemoryProfile getOrCreateMemoryProfile(String type, boolean z) {
        if (memoryProfiles.containsKey(type)) {
            return memoryProfiles.get(type);
        }
        MemoryProfile mem = new MemoryProfile(z);
        memoryProfiles.put(type, mem);
        return mem;
    }
}
