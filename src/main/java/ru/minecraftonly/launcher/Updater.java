package ru.minecraftonly.launcher;

import net.n.n.*;
import ru.minecraftonly.launcher.gui.frames.main.n.Mod;
import ru.minecraftonly.launcher.gui.frames.main.n.Mods;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLDecoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;

public class Updater {
    private static final String[] ALLOWED_EXTENSIONS = {".jar", ".zip", ".class", ".litemod", ".txt"};
    private static final HashMap<String, ArrayList<UpdateFile>> cachedUpdates = new HashMap<>();
    private static boolean isLauncherUpToDate;

    public static AuthResult checkForUpdates(Authorization auth) {
        auth.publishStatus(new AuthResult(RequestStatus.PROGRESS, "Проверка наличия обновлений..."));
        GameServer server = Environment.currentServer;

        try {
            ArrayList<UpdateFile> client = getUpdatesForServer(server.serverId);
            File gamePath = new File(Util.getWorkingDirectory(), server.serverId + "/");

            String[] folders = {"mods", "coremods", "mod", "libraries"};
            for (String folder : folders) {
                scanAndValidateFiles(gamePath, folder, client);
            }

            ArrayList<String> updateList = new ArrayList<>();

            if (server.isNewJava) {
                File jvmPath = new File(Util.getWorkingDirectory(), "jvm" + server.version);
                if (!jvmPath.exists() && Util.detectOperatingSystem().equals(OperatingSystem.WINDOWS)) {
                    AuthResult javaResult = downloadJava(auth, server.version);
                    if (javaResult != null) return javaResult;
                }
            }

            Resources.loadHashes(server.serverId);

            for (UpdateFile file : client) {
                File local = new File(gamePath, file.fileName);
                boolean needsUpdate = false;

                if (Resources.rf.containsKey(file.fileName)) {
                    needsUpdate = Environment.redownloadClient || !Resources.rf.get(file.fileName).equals(file.hash);
                } else {
                    if (file.updateType <= 1) {
                        needsUpdate = Environment.redownloadClient || !local.exists() || (!Util.getFileMd5(local).equals(file.hash) && file.updateType != 0);
                    } else if (file.updateType == 2) {
                        String localMd5 = local.exists() ? Util.getFileMd5(local) : null;
                        for (Mod mod : Mods.e) {
                            if (mod.b.equalsIgnoreCase(file.fileName) && mod.I) {
                                if (Environment.redownloadClient || !local.exists() || (localMd5 != null && !localMd5.equals(file.hash) && file.updateType != 0)) {
                                    needsUpdate = true;
                                    updateList.addAll(mod.L);
                                }
                            }
                        }
                    }
                }

                if (needsUpdate) updateList.add(file.fileName);
            }

            if (!updateList.isEmpty()) {
                for (int i = 0; i < updateList.size(); i++) {
                    String fileName = updateList.get(i);
                    AuthResult result = downloadFile(auth, fileName, server.serverId, i + 1, updateList.size());
                    if (result != null) return result;
                }
            }

            return null;

        } catch (Exception e) {
            e.printStackTrace();
            return new AuthResult(RequestStatus.ERROR, "Информация об обновлениях недоступна!");
        }
    }

    private static ArrayList<UpdateFile> getUpdatesForServer(String type) throws Exception {
        if (cachedUpdates.containsKey(type)) {
            return cachedUpdates.get(type);
        }

        int launch = Environment.currentServer.memoryRequirement;
        String url = Main.authHost + "/serverauth/updates.php?type=" + type;
        ArrayList<String> files = Util.httpGet(url, "");
        ArrayList<UpdateFile> client = new ArrayList<>();

        for (String file : files) {
            if (!file.contains(":")) continue;

            String[] data = file.split(":");
            String name = data[0];

            if (data.length > 3) {
                name += ":" + String.join(":", Arrays.copyOfRange(data, 1, data.length - 2));
            }

            String path = name.contains("/") ? name.substring(0, name.lastIndexOf("/")) : "";

            if (!path.equals("bin/natives") || isSystemLibrary(name, launch)) {
                String typeStr = data[data.length - 2].toLowerCase();
                int updateType = Integer.parseInt(data[data.length - 1]);
                client.add(new UpdateFile(name, typeStr, updateType));
            }
        }

        cachedUpdates.put(type, client);
        return client;
    }

    public static String getPrimaryModFile(String client) {
        try {
            for (UpdateFile f : getUpdatesForServer(client)) {
                if (f.updateType == 2) {
                    return f.fileName;
                }
            }
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private static void scanAndValidateFiles(File root, String folder, ArrayList<UpdateFile> arrayList) {
        File dir = new File(root, folder);
        if (!dir.exists()) return;

        File[] files = dir.listFiles();
        if (files == null) return;

        for (File nw : files) {
            String name = folder + "/" + nw.getName();

            if (nw.isDirectory()) {
                if (!name.equals("mods/VoxelMods/voxelMap/cache")) {
                    scanAndValidateFiles(root, name, arrayList);

                    File[] inner = nw.listFiles();
                    if (inner == null || inner.length == 0) {
                        nw.delete();
                    }
                }
            } else {
                boolean allowed = false;
                for (String ext : ALLOWED_EXTENSIONS) {
                    if (name.endsWith(ext)) {
                        allowed = true;
                        break;
                    }
                }
                if (!allowed) continue;

                UpdateFile uf = findUpdateByName(arrayList, name);
                if (uf == null) {
                    nw.delete();
                    continue;
                }

                if (uf.updateType == 2) {
                    for (Mod mod : Mods.e) {
                        if (uf.fileName.equalsIgnoreCase(mod.b) && !mod.I) {
                            nw.delete();
                            for (String dependency : mod.L) {
                                File depFile = new File(dir, dependency.replace("mods/", ""));
                                depFile.delete();
                            }
                        }
                    }
                }
            }
        }
    }

    private static UpdateFile findUpdateByName(ArrayList<UpdateFile> arrayList, String name) {
        for (UpdateFile uf : arrayList) {
            if (uf.fileName.equals(name)) {
                return uf;
            }
        }
        return null;
    }

    private static AuthResult downloadJava(Authorization auth, int javaVersion) {
        String fname;
        if (javaVersion >= 21) {
            fname = "jvm" + javaVersion + ".zip";
        } else {
            fname = "jvm" + javaVersion + (Util.isProgramFilesX86Present() ? "_64.zip" : "_32.zip");
        }

        String progress = "0%";
        String text = "Файл " + fname;
        auth.publishStatus(new AuthResult(RequestStatus.DOWNLOAD, text, progress, 0));

        File out = new File(Util.getWorkingDirectory(), fname);
        try {
            URL url = new URL(Main.updateHost + "/files/Java" + javaVersion + "/" + fname);
            URLConnection connection = url.openConnection();
            int length = connection.getContentLength();

            if (out.exists()) out.delete();
            out.createNewFile();

            try (InputStream reader = connection.getInputStream(); FileOutputStream writer = new FileOutputStream(out)) {
                byte[] buffer = new byte[Environment.DEFAULT_MEMORY_MB];
                int totalBytesRead = 0;
                long startTime = System.currentTimeMillis();
                int downloaded = 0;
                String speedStr = "";

                int bytesRead;
                while ((bytesRead = reader.read(buffer)) != -1) {
                    writer.write(buffer, 0, bytesRead);
                    totalBytesRead += bytesRead;
                    downloaded += bytesRead;

                    int percents = (int) ((totalBytesRead / (float) length) * 100);

                    if (System.currentTimeMillis() - startTime >= 500) {
                        float speed = downloaded / 1024.0f; // Kb/s
                        speedStr = ", " + String.format("%.2f Kb/s", speed);
                        downloaded = 0;
                        startTime = System.currentTimeMillis();
                    }

                    String nprogress = percents + "%" + speedStr;
                    if (!nprogress.equals(progress)) {
                        progress = nprogress;
                        auth.publishStatus(new AuthResult(RequestStatus.DOWNLOAD, text, progress, percents));
                    }
                }
            }

            auth.publishStatus(new AuthResult(RequestStatus.DOWNLOAD, "Обработка файла " + fname, "", -1));

            File jvmDir = new File(Util.getWorkingDirectory(), "jvm" + javaVersion);
            jvmDir.mkdirs();
            Util.unzip(out.toString(), jvmDir.toString());
            out.delete();

            return null;

        } catch (MalformedURLException e) {
            e.printStackTrace();
            return new AuthResult(RequestStatus.ERROR, fname + " - Неверный формат ссылки");
        } catch (IOException e) {
            e.printStackTrace();
            Util.showExceptionDialog(e);
            return new AuthResult(RequestStatus.ERROR, fname + " - Ошибка ввода/вывода");
        }
    }

    private static AuthResult downloadFile(Authorization auth, String file, String type, int n2, int s) {
        String name = file.contains("/") ? file.substring(file.lastIndexOf("/") + 1) : file;

        FontMetrics metrics = Main.mainLauncherFrame.I.b.G();
        name = truncateFileName(name, metrics, 185);

        String text = "Файл " + n2 + "/" + s + " - " + name;
        String progress = "0%";
        auth.publishStatus(new AuthResult(RequestStatus.DOWNLOAD, text, progress, 0));

        try {
            String fileUrl = file.replaceAll(" ", "%20");
            URL url = new URL(Main.updateHost + "/serverauth/updates/" + type + "/" + fileUrl);
            URLConnection conn = url.openConnection();

            int length = conn.getContentLength();
            auth.publishStatus(new AuthResult(RequestStatus.DOWNLOAD, text + " - " + formatFileSize(length), progress, 0));

            File dir = new File(Util.getWorkingDirectory(), type + "/" + (file.contains("/") ? file.substring(0, file.lastIndexOf("/")) : ""));
            dir.mkdirs();
            File out = new File(Util.getWorkingDirectory(), type + "/" + file);
            if (out.exists()) out.delete();
            out.createNewFile();

            try (InputStream reader = conn.getInputStream(); FileOutputStream writer = new FileOutputStream(out)) {
                byte[] buffer = new byte[Environment.DEFAULT_MEMORY_MB];
                int totalBytesRead = 0;
                long startTime = System.currentTimeMillis();
                int downloaded = 0;
                String speedStr = "";

                int bytesRead;
                while ((bytesRead = reader.read(buffer)) != -1) {
                    writer.write(buffer, 0, bytesRead);
                    totalBytesRead += bytesRead;
                    downloaded += bytesRead;

                    int percents = (int) ((totalBytesRead / (float) length) * 100);

                    if (System.currentTimeMillis() - startTime >= 500) {
                        float speed = downloaded / 1024.0f; // Kb/s
                        speedStr = ", " + String.format("%.2f Kb/s", speed);
                        downloaded = 0;
                        startTime = System.currentTimeMillis();
                    }

                    String nprogress = percents + "%" + speedStr;
                    if (!nprogress.equals(progress)) {
                        progress = nprogress;
                        auth.publishStatus(new AuthResult(RequestStatus.DOWNLOAD, text + " - " + formatFileSize(length), progress, percents));
                    }
                }
            }

            if (Resources.rf.containsKey(file)) {
                auth.publishStatus(new AuthResult(RequestStatus.DOWNLOAD, "Обработка файла " + file, "", -1));
                try {
                    File targetDir = new File(Util.getWorkingDirectory(), type);
                    targetDir.mkdirs();
                    Util.unzip(out.toString(), targetDir.toString());
                    Resources.rf.put(file, Util.getFileMd5(out));
                    Resources.saveHashes(type);
                    out.delete();
                } catch (IOException e) {
                    e.printStackTrace();
                    return new AuthResult(RequestStatus.ERROR, file + " - Ошибка при обработке файла");
                }
            }

            return null;

        } catch (MalformedURLException e) {
            e.printStackTrace();
            return new AuthResult(RequestStatus.ERROR, name + " - Неверный формат ссылки");
        } catch (IOException e) {
            e.printStackTrace();
            Util.showExceptionDialog(e);
            return new AuthResult(RequestStatus.ERROR, name + " - Ошибка ввода/вывода");
        }
    }

    private static String truncateFileName(String name, FontMetrics metrics, int maxWidth) {
        if (SwingUtilities.computeStringWidth(metrics, name) <= maxWidth) return name;

        int len = (int) (name.length() * 0.65);
        String truncated = name.substring(0, len - 2) + "..." + name.substring(len + 1);

        while (SwingUtilities.computeStringWidth(metrics, truncated) > maxWidth && len > 3) {
            len--;
            truncated = name.substring(0, len - 2) + "..." + name.substring(len + 1);
        }
        return truncated;
    }

    private static String formatFileSize(int size) {
        if (size < 1024) {
            return size + "б";
        }
        if (size < 1048576) {
            return new BigDecimal(size / 1024.0d).setScale(1, RoundingMode.UP).doubleValue() + "Кб";
        }
        return BigDecimal.valueOf((size / 1024.0d) / 1024.0d).setScale(2, RoundingMode.UP).doubleValue() + "Мб";
    }

    private static boolean isSystemLibrary(String lib, int type) {
        String name = lib.substring(lib.lastIndexOf("/") + 1);
        String osname = Util.getOsShortName();
        String[] libLinux = {"libjinput-linux.so", "libjinput-linux64.so", "liblwjgl.so", "liblwjgl64.so", "libopenal.so", "libopenal64.so"};
        String[] libWin = {"jinput-dx8_64.dll", "jinput-raw_64.dll", "lwjgl64.dll", "OpenAL32.dll", "jinput-dx8.dll", "jinput-raw.dll", "lwjgl.dll", "OpenAL64.dll"};
        String[] libMac = {"libjinput-osx.jnilib", "liblwjgl.jnilib", "libopenal.dylib", "openal.dylib", "libjinput-osx.dylib", "liblwjgl.dylib"};
        if (osname.equals("linux") && Arrays.asList(libLinux).contains(name)) {
            return true;
        }
        if (osname.equals("win") && Arrays.asList(libWin).contains(name)) {
            return true;
        }
        return osname.equals("mac") && Arrays.asList(libMac).contains(name);
    }

    public static boolean verifyLauncherChecksum() {
        try {
            String md5 = Util.getFileMd5(new File(URLDecoder.decode(Updater.class.getProtectionDomain().getCodeSource().getLocation().getPath(), "UTF-8")));
            String post = Util.httpGetFirstLine(Main.authHost + "/serverauth/getVersion.php?type=launcher", "");
            String chk = post.substring(post.indexOf(":") + 1);
            return md5.equals(chk);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean isLauncherUpToDate() {
        return isLauncherUpToDate;
    }

    public static void updateServerDat() {
        NBTTagCompound tag;
        GameServer selected = Environment.currentServer;
        File dat = new File(Util.getWorkingDirectory() + "/" + selected.serverId + "/servers.dat");
        ArrayList<GameServer> projectServers = new ArrayList<>();
        ArrayList<NBTTagCompound> playerServers = new ArrayList<>();
        if (dat.exists() && (tag = NBTTools.G(dat)) != null) {
            NBTTagList list = (NBTTagList) tag.G("servers");
            int i = 0;
            int j = 0;
            while (i < list.G()) {
                NBTTagCompound t = (NBTTagCompound) list.G(j);
                String name = ((NBTTagString) t.G("name")).g();
                String ip = ((NBTTagString) t.G("ip")).g();
                GameServer h2 = ServerManager.getServerByName(name);
                if (h2 == null && ServerManager.getServerByIp(ip) == null && !name.contains("Доп.")) {
                    playerServers.add(t);
                }
                j++;
                i = j;
            }
        }
        if (1 != 0) {
            for (GameServer s : ServerManager.serversMap.values()) {
                if (s.serverId.equals(selected.serverId) && !projectServers.contains(s)) {
                    projectServers.add(s);
                }
            }
        }
        if (!projectServers.contains(selected)) {
            projectServers.add(selected);
        }
        NBTTagList l = new NBTTagList("servers");
        for (GameServer projectServer : projectServers) {
            NBTTagCompound server = new NBTTagCompound("");
            server.G(new NBTTagString("name", projectServer.serverName));
            server.G(new NBTTagString("ip", projectServer.status + ":" + projectServer.serverType));
            server.G(new NBTTagByte("hideAddress", (byte) 0));
            l.G(server);
        }
        for (GameServer s : projectServers) {
            if (!s.ipList.contains(s.status)) {
                int c = 1;
                for (String r_ip : s.ipList) {
                    String name2;
                    if (c < 2) {
                        name2 = s.serverName + " (Доп. IP)";
                    } else {
                        name2 = s.serverName + " (Доп. IP " + c + ")";
                    }

                    NBTTagCompound server2 = new NBTTagCompound("");
                    server2.G(new NBTTagString("name", name2));
                    server2.G(new NBTTagString("ip", r_ip + ":" + s.serverType));
                    server2.G(new NBTTagByte("hideAddress", (byte) 0));

                    l.G(server2);
                    c++;
                }
            }
        }

        for (NBTTag playerServer : playerServers) {
            l.G(playerServer);
        }
        NBTTagCompound root = new NBTTagCompound("");
        root.G(l);
        NBTTagCompound.G(root, "");
        NBTTools.G(dat, root);
    }
}
