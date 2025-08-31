package ru.minecraftonly.launcher;

import ru.minecraftonly.launcher.minecraft.Minecraft;
import ru.minecraftonly.launcher.n.DataCache;
import ru.minecraftonly.launcher.n.MultiThreadLoader1;

import javax.swing.*;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;

public class ServerManager {
    public static final String SERVER_DESCRIPTIONS_URL = Main.authHost + "/launcher/descriptions/desc2.php";
    public static LinkedHashMap<String, GameServer> serversMap = new LinkedHashMap<>();
    public static ArrayList<ServerGroup> serverGroups = new ArrayList<>();

    public static boolean loadServers() {
        try {
            ArrayList<String> getServers = Util.httpGet(Main.authHost + "/launcher/getServers.php", "");
            int i = 1;
            int i2 = 1;
            while (i < getServers.size()) {
                String[] data = getServers.get(i2).split(":");
                i2++;
                Environment.setMemory(data[0], Integer.parseInt(data[1]));
                i = i2;
            }
            String[] s = getServers.get(0).split(":");
            int i3 = 0;
            int i4 = 0;
            while (i3 < s.length) {
                String[] data2 = s[i4].split(",");
                if (data2.length != 0) {
                    GameServer srv = new GameServer(data2);
                    serversMap.put(srv.serverName, srv);
                    if (Environment.currentServer == null) {
                        Environment.currentServer = srv;
                    }
                }
                i4++;
                i3 = i4;
            }
            if (getServerByName(Environment.serverAddress) != null) {
                Environment.currentServer = getServerByName(Environment.serverAddress);
            }
            String catUrl = Main.authHost + "/launcher/descriptions/servers.php";
            ArrayList<String> lines = Util.httpGet(catUrl, "");
            HashMap<String, ServerGroup> subCategories = new HashMap<>();
            for (String line : lines) {
                String[] data3 = line.split(":");
                URL icon = buildURL(catUrl, data3[4]);
                String str = data3[0];
                String catName = str;
                boolean startsWith = str.startsWith("#");
                if (startsWith) {
                    catName = catName.substring(1);
                }
                int time = Integer.parseInt(data3[2]);
                ServerGroup category = new ServerGroup(catName, data3[3], icon, Integer.parseInt(data3[1]), time);
                if (startsWith) {
                    category.activate();
                }
                if (startsWith) {
                    subCategories.put(data3[0], category);
                } else {
                    serverGroups.add(category);
                }
                String[] split = data3[5].split(",");
                int length = split.length;
                int i5 = 0;
                int i6 = 0;
                while (i5 < length) {
                    String name = split[i6];
                    if (name.startsWith("#")) {
                        if (subCategories.containsKey(name)) {
                            subCategories.get(name).parentServer = category;
                            category.subServerGroups.add(subCategories.get(name));
                        }
                    } else {
                        GameServer server = getServerByName(name);
                        if (server != null) {
                            category.subServers.add(server);
                            server.parentServer = category;
                        }
                    }
                    i6++;
                    i5 = i6;
                }
            }
            for (String ltype : Util.httpGet(Main.authHost + "/launcher/launch-types.conf", "")) {
                int index = ltype.indexOf(58);
                if (index == -1) {
                } else {
                    int type = Integer.parseInt(ltype.substring(0, index));
                    Minecraft.A.put(type, ltype.substring(index + 1));
                }
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static int getDefaultMemory(String type) {
        return Environment.DEFAULT_MEMORY_MB;
    }

    public static void startMonitoring() {
        new SwingWorker<Void, ArrayList<String>>() {
            @Override
            protected Void doInBackground() throws Exception {
                while (Main.minecraft == null || !Main.minecraft.GG()) {
                    publish(Util.httpGet(Main.authHost + "/getMonitoring.php", ""));
                    try {
                        Thread.sleep(120000L);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return null;
                    }
                }
                return null;
            }

            public void process(List<ArrayList<String>> list) {
                for (String string : list.get(0)) {
                    String[] status = string.split(":");
                    GameServer s = ServerManager.getServerByName(status[0]);
                    if (s != null) {
                        s.setPlayerCounts(status[1]);
                    }
                }
                try {
                    SwingUtilities.invokeLater(() -> {
                        if (Main.mainLauncherFrame != null) {
                            Main.mainLauncherFrame.J.g();
                        }
                    });
                } catch (Exception ignored) {
                }
            }
        }.execute();
    }

    public static GameServer getServerByName(String name) {
        return serversMap.get(name);
    }

    public static GameServer getServerByIp(String ip) {
        for (GameServer s : serversMap.values()) {
            if ((s.status + ":" + s.serverType).equals(ip)) {
                return s;
            }
            for (String r_ip : s.ipList) {
                if ((r_ip + ":" + s.serverType).equals(ip)) {
                    return s;
                }
            }
        }
        return null;
    }

    public static URL buildURL(String script, String path) {
        if (path == null || path.isEmpty()) {
            return null;
        }
        try {
            return new URL(new URL(script), path);
        } catch (Exception e) {
            return null;
        }
    }

    public static void loadServerResources() {
        ArrayList<ServerGroup> request = new ArrayList<>();
        for (ServerGroup cat : serverGroups) {
            cacheServerStatus(request, cat);
            for (ServerGroup sub : cat.subServerGroups) {
                cacheServerStatus(request, sub);
            }
        }
        try {
            DataCache.j(request);
        } catch (Exception e) {
            e.printStackTrace();
        }
        MultiThreadLoader1 loader = new MultiThreadLoader1();
        for (ServerGroup cat2 : serverGroups) {
            loader.G(cat2.loadResources());
            for (ServerGroup sub2 : cat2.subServerGroups) {
                loader.G(sub2.loadResources());
            }
        }
        if (Environment.isNewsEnabled) {
            loader.G();
        }
    }

    private static void cacheServerStatus(ArrayList<ServerGroup> arrayList, ServerGroup cat) {
        cat.statusText = DataCache.e(cat);
        if (cat.statusText == null) {
            arrayList.add(cat);
        }
    }
}
