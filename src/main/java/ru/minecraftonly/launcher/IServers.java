package ru.minecraftonly.launcher;

import java.awt.image.BufferedImage;

public interface IServers {
    BufferedImage getIcon();

    String getName();

    int getActivePlayers();

    int getMaxPlayers();
}
