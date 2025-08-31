package ru.minecraftonly.launcher;

import javafx.application.Platform;
import net.n.h.JsonObject;
import net.n.h.JsonParser;
import ru.minecraftonly.launcher.gui.frames.ConsoleFrame1;
import ru.minecraftonly.launcher.gui.frames.LoadingFrame2;
import ru.minecraftonly.launcher.gui.frames.main.MainLauncherFrame4;
import ru.minecraftonly.launcher.gui.frames.main.n.n.News9;
import ru.minecraftonly.launcher.gui.frames.main.popup.PopupPanel;
import ru.minecraftonly.launcher.gui.frames.main.popup.WarningPopup;
import ru.minecraftonly.launcher.gui.frames.main.popup.WarningPopup1;
import ru.minecraftonly.launcher.gui.frames.main.popup.WarningPopup2;
import ru.minecraftonly.launcher.minecraft.CommandRun;
import ru.minecraftonly.launcher.minecraft.InstanceJsonParser;
import ru.minecraftonly.launcher.minecraft.Minecraft;
import ru.minecraftonly.launcher.n.DataCache;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.net.URLEncoder;
import java.util.Timer;
import java.util.TimerTask;

public class Main extends TimerTask {
    public static final String applicationTitle = "MinecraftOnly";
    public static MainLauncherFrame4 mainLauncherFrame;
    public static String checkh;
    public static boolean devenv;
    public static ConsoleFrame1 consoleFrame;
    public static LoadingFrame2 loadingFrame;
    public static boolean debug = false;
    public static boolean disableLauncherUpdater = false;
    public static boolean disableUpdater = false;
    public static Minecraft minecraft = null;
    public static String authHost = "http://auth.mconly.net";
    public static String updateHost = "http://update.mconly.net";
    public static String downloadHost = "http://download.mconly.net";
    public static String siteHost = "http://minecraftonly.com";

    public static void main(String[] args) {
        if (args.length > 0) {
            if (args[0].equals("parse")) {
                new CommandRun(null, "C:\\Downloads\\_for_remove\\" + args[1], args[1]).G();
                return;
            }
            if (args[0].equals("command-run")) {
                new CommandRun(args[1], args[2], args[3]).start();
                return;
            }
            if (args[0].equals("copy-libs")) {
                new CommandRun(args[1], args[2], args[3]).G(true);
                return;
            } else if (args[0].equals("copy-all-libs")) {
                new CommandRun(args[1], args[2], args[3]).G(false);
                return;
            } else {
                if (args[0].equals("parseInstance")) {
                    new InstanceJsonParser();
                    return;
                }
                return;
            }
        }
        checkh = args.length == 1 ? args[0] : "0";
        devenv = Boolean.parseBoolean(System.getProperty("launcher.devenv", "false"));
        Environment.loadUserData();
        loadingFrame = new LoadingFrame2();
        loadingFrame.setText("Получаем информацию о серверах...");
        loadingFrame.setVisible(true);
        if (Util.detectOperatingSystem().equals(OperatingSystem.WINDOWS)) {
            try {
                JsonObject starterJson = JsonParser.G(Util.httpGetFirstLine(authHost + "/files/getFiles.php?ver=" + URLEncoder.encode(Util.isProgramFilesX86Present() ? "64" : "32"), ""));
                File javaw = new File(Util.getWorkingDirectory() + "/Java/bin/javaw.exe");
                File java = new File(Util.getWorkingDirectory() + "/Java/bin/java.exe");
                if (!java.exists() || !javaw.exists()) {
                    loadingFrame.setText("Удалите папку %APPDATA%/.minecraftonly", Color.decode("#ff4d4d"));
                    return;
                }
                String javaMd5 = Util.getFileMd5(java);
                String javawMd5 = Util.getFileMd5(javaw);
                if (starterJson.isEmpty()) {
                    loadingFrame.setText("Отсутствует соединение с сервером!", Color.decode("#ff4d4d"));
                    return;
                } else if (!starterJson.getJsonObject("java.exe").getString("md5").equalsIgnoreCase(javaMd5) || !starterJson.getJsonObject("javaw.exe").getString("md5").equalsIgnoreCase(javawMd5)) {
                    loadingFrame.setText("Cкачайте новый лаунчер с сайта " + siteHost, Color.decode("#ff4d4d"));
                    return;
                }
            } catch (Exception e) {
                e.printStackTrace();
                loadingFrame.setText("Сервер недоступен. Попробуйте позже!", Color.decode("#ff4d4d"));
                return;
            }
        }
        consoleFrame = new ConsoleFrame1();
        UIManager.put("MenuItem.selectionBackground", Color.decode("#494949"));
        UIManager.put("PopupMenu.consumeEventOnClose", true);
        if (Util.isJavaFxSupported()) {
            Platform.setImplicitExit(false);
        }
        if (!ServerManager.loadServers() || !Updater.verifyLauncherChecksum()) {
            showOfflineWindow();
            return;
        }
        if (!debug) {
            loadingFrame.setText("Пытаемся авторизовать игрока...");
            Authorization.autoLoginFromEnv();
        }
        if (Environment.isMonitoringEnabled) {
            ServerManager.startMonitoring();
        }
        if (Environment.isNewsEnabled) {
            loadingFrame.setText("Загружаем описания серверов...");
        }
        ServerManager.loadServerResources();
        if (Environment.isNewsEnabled) {
            loadingFrame.setText("Загружаем и обрабатываем новости...");
            News9.G();
        }
        DataCache.f();
        loadingFrame.setText("Формируем пользовательский интерфейс...");
        mainLauncherFrame = new MainLauncherFrame4();
        if (debug) {
            Timer timer = new Timer();
            timer.schedule(new Main(), 1000L, 3000L);
        }
        SwingUtilities.invokeLater(() -> {
            Main.loadingFrame.setVisible(false);
            Main.mainLauncherFrame.setVisible(true);
        });
    }

    public static void showOfflineWindow() {
        loadingFrame.setVisible(false);
        WarningPopup2[] bt = {new WarningPopup2("Играть оффлайн", "offline", false), new WarningPopup2("Выйти из лаунчера", "exit")};
        PopupPanel.G(new WarningPopup("network", "Невозможно запустить лаунчер, так как недоступен список серверов.", "Возможно отсутствует соединение с сетью, либо сервера проекта недоступны. Попробуйте запустить игру снова спустя некоторое время.", bt, new WarningPopup1() {
            @Override
            public void G(String action) {
                if (action.equals("exit")) {
                    System.exit(0);
                }
            }
        }));
    }

    public static void exitLauncher() {
        System.exit(0);
    }

    @Override
    public void run() {

    }
}
