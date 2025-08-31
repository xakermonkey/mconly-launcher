package ru.minecraftonly.launcher;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class GameServer implements IServers {
    public final String serverName;
    public final int memoryRequirement;
    public final String serverType;
    public final String serverId;
    public final List<String> ipList;
    public final String status;
    public ServerGroup parentServer;
    public boolean isNewJava;
    public int version;
    public int currentPlayers = 0;
    public int maxPlayers = -2;

    public GameServer(String[] data) {
        this.isNewJava = false;
        this.version = 8;
        this.serverName = data[0];
        this.serverId = data[1];
        this.status = data[2];
        this.ipList = new ArrayList<>(Arrays.asList(data[3].split(";")));
        this.serverType = data[4];
        this.memoryRequirement = Integer.parseInt(data[5]);
        if (data.length >= 7 && data[6].equalsIgnoreCase("newjava")) {
            this.isNewJava = true;
        }
        if (data.length >= 8) {
            this.version = Integer.parseInt(data[7]);
        }
        Environment.getMemory(this.serverId);
    }

    public void setPlayerCounts(String s) {
        try {
            this.currentPlayers = Integer.parseInt(s.substring(0, s.indexOf(47)));
            this.maxPlayers = Integer.parseInt(s.substring(s.indexOf(47) + 1));
        } catch (Exception e) {
            this.currentPlayers = 0;
            this.maxPlayers = -1;
        }
    }

    @Override
    public String getName() {
        return this.serverName;
    }

    @Override
    public BufferedImage getIcon() {
        return this.parentServer.getIcon();
    }

    @Override
    public int getMaxPlayers() {
        return this.currentPlayers;
    }

    @Override
    public int getActivePlayers() {
        return this.maxPlayers;
    }
}
