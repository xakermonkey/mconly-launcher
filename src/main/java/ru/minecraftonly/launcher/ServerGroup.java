package ru.minecraftonly.launcher;

import ru.minecraftonly.launcher.gui.n.DescriptionPane1;
import ru.minecraftonly.launcher.n.DataCache;
import ru.minecraftonly.launcher.n.MultiThreadLoader;

import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.ArrayList;

public class ServerGroup implements IServers {
    public final int pingTime;
    public final String displayName;
    public final int maxPlayers;
    public final String serverKey;
    public final ArrayList<GameServer> subServers = new ArrayList<>();
    public final ArrayList<ServerGroup> subServerGroups = new ArrayList<>();
    public DescriptionPane1 descriptionPane;
    public URL serverURL;
    public ServerGroup parentServer = null;
    public BufferedImage icon = null;
    public String statusText = null;
    public boolean isActive = false;

    public ServerGroup(String serverKey, String displayName, URL serverURL, int maxPlayers, int pingTime) {
        this.serverKey = serverKey;
        this.displayName = displayName;
        this.serverURL = serverURL;
        this.maxPlayers = maxPlayers;
        this.pingTime = pingTime;
    }

    public void activate() {
        this.isActive = true;
    }

    public String getFormattedName() {
        return this.isActive ? "#" + this.serverKey : this.serverKey;
    }

    @Override
    public String getName() {
        return this.serverKey;
    }

    @Override
    public BufferedImage getIcon() {
        return this.icon == null ? Util.loadResourceImage("/resources/question.png") : this.icon;
    }

    @Override
    public int getMaxPlayers() {
        int total = 0;
        for (GameServer s : this.subServers) {
            total += s.currentPlayers;
        }
        for (ServerGroup c : this.subServerGroups) {
            total += c.getMaxPlayers();
        }
        return total;
    }

    @Override
    public int getActivePlayers() {
        int total = 0;
        int f = 0;
        for (GameServer s : this.subServers) {
            if (s.maxPlayers >= 0) {
                total += s.maxPlayers;
                f = 1;
            }
        }
        for (ServerGroup servers5 : this.subServerGroups) {
            int ct = servers5.getActivePlayers();
            if (ct >= 0) {
                total += ct;
                f = 1;
            }
        }
        if (f != 0) {
            return total;
        }
        return -1;
    }

    public MultiThreadLoader loadResources() {
        this.icon = DataCache.k(this.serverURL, "/resources/question.png");
        this.descriptionPane = new DescriptionPane1(this);
        return this.descriptionPane.G();
    }
}
