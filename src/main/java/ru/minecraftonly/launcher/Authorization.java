package ru.minecraftonly.launcher;

import net.minecraft.ProtectLoader;
import ru.minecraftonly.launcher.gui.frames.main.popup.WarningPopup;
import ru.minecraftonly.launcher.gui.frames.main.popup.WarningPopup1;
import ru.minecraftonly.launcher.gui.frames.main.popup.WarningPopup2;
import ru.minecraftonly.launcher.minecraft.Minecraft;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLEncoder;
import java.util.List;
import java.util.Random;

public class Authorization extends SwingWorker<AuthResult, AuthResult> {
    public static final BufferedImage defaultAvatar = Util.loadResourceImage("/resources/head.png");
    public static String sessionId = null;
    public static String secretSalt = "jiiwijr9124bbuabyIAW";
    private static BufferedImage userAvatar;
    private static String sessionKey;
    private static ProtectLoader protectLoader;
    private static AuthResult lastAuthResult;
    private static Authorization currentWorker = null;
    private static int coinsBalance = 0;
    private static String[] authResponseData = null;
    private static String libsVersionHash = null;
    private static int authAttempts = 0;
    private static int backgroundAuthAttempts = 0;
    private static String hwidFull = null;
    private static int emailAttempts = 0;
    private static boolean isBanned = false;

    public static void autoLoginFromEnv() {
        if (Environment.username == null || Environment.username.isEmpty()) {
            return;
        }
        lastAuthResult = login(Environment.username, Environment.password, true);
    }

    public static String buildCaptchaHash(String additionalParams) {
        String captcha = String.valueOf(new Random().nextLong());
        String params = additionalParams == null ? "" : additionalParams + "|";
        return "&ch=" + Util.getStringMd5(params + secretSalt + "|" + captcha) + "&c=" + captcha;
    }

    public static String buildSessionHash() {
        String hash = Util.getStringMd5(secretSalt + "|" + sessionId);
        return "&sh=" + hash;
    }

    public static String buildOSHash() {
        String hash = Util.getStringMd5((Util.detectOperatingSystem() == OperatingSystem.WINDOWS) + "|" + secretSalt + "|" + sessionId);
        return "&oh=" + hash;
    }

    public static String extractSessionFromResponse(String response) {
        int s = response.indexOf("[");
        int e = response.indexOf("]");
        if (s == -1 || e == -1) {
            return response;
        }
        sessionId = response.substring(s + 1, e);
        return response.substring(0, s);
    }

    public static String getSessionKey(String response) {
        try {
            int s = response.indexOf("[");
            int e = response.indexOf("]");
            String h = response.substring(s + 1, e);
            String str = response.substring(0, s);
            if (!Util.getStringMd5(str + "|" + secretSalt + "|" + sessionId).equals(h)) {
                return null;
            }
            return str;
        } catch (Exception e2) {
            return null;
        }
    }

    public static AuthResult login(String login, String password, boolean z) {
        AuthResult hwidStatus;
        if (login.isEmpty() || password.isEmpty()) {
            return new AuthResult(RequestStatus.ERROR, "Необходимо ввести логин и пароль!");
        }
        authAttempts++;
        emailAttempts = 0;
        long stime = System.currentTimeMillis();
        if (Util.detectOperatingSystem() == OperatingSystem.WINDOWS && (hwidStatus = initHWID()) != null) {
            return hwidStatus;
        }
        try {
            String answer = extractSessionFromResponse(Util.httpGetFirstLine(Main.authHost + "/serverauth/getcoins.php", "user=" + URLEncoder.encode(login, "UTF-8") + "&password=" + URLEncoder.encode(password, "UTF-8") + "&hwidfull=" + URLEncoder.encode(new StringBuilder().insert(0, hwidFull).toString(), "UTF-8") + buildCaptchaHash(new StringBuilder().insert(0, URLEncoder.encode(login, "UTF-8") + URLEncoder.encode(password, "UTF-8")).toString())));
            long a = 2000 - (System.currentTimeMillis() - stime);
            if (authAttempts > 1 && a > 0) {
                sleepDelay(a);
            }
            if (answer.equals("Bad login")) {
                return new AuthResult(RequestStatus.ERROR, "Указан неверный логин или пароль!");
            }
            if (answer.equals("Unknown login")) {
                return new AuthResult(RequestStatus.ERROR, "Аккаунт отсутствует или Почта не подтверждена!");
            }
            if (answer.equals("No Activation")) {
                return new AuthResult(RequestStatus.ERROR, "Подтверждение регистрации!").withNextAction(AccountAction.ACTIVATION);
            }
            if (answer.equals("Change Password")) {
                return new AuthResult(RequestStatus.ERROR, "Обновите пароль в личном кабинете!").withNextAction(AccountAction.PASSWORD);
            }
            if (answer.startsWith("Require validation")) {
                String data = answer.substring(answer.indexOf(":") + 1).trim();
                return new AuthResult(RequestStatus.ERROR, "Требуется подтвердить новое устройство!").withNextAction(AccountAction.VALIDATION).withExtraData(data);
            }
            if (answer.startsWith("Unknown Email")) {
                String[] split = answer.split("\\:");
                String data2 = split[1].trim();
                answer = split[2].trim();
                try {
                    int attemps = Integer.parseInt(data2);
                    if (attemps < 1) {
                        return new AuthResult(RequestStatus.ERROR, "Смените почту в личном кабинете!").withNextAction(AccountAction.EMAIL_CHANGE_0).withExtraData("");
                    }
                    if (attemps >= 1) {
                        emailAttempts = attemps;
                    }
                } catch (Exception e) {
                    return new AuthResult(RequestStatus.ERROR, "Неизвестная ошибка");
                }
            }
            AuthResult hard = validateHWID(login);
            if (hard != null) {
                return hard;
            }
            if (Util.detectOperatingSystem() != OperatingSystem.WINDOWS && detectVirtualMachine() != null) {
                return new AuthResult(RequestStatus.ERROR, "Лаунчер не поддерживает данный ПК");
            }
            try {
                coinsBalance = Integer.parseInt(answer);
                userAvatar = loadUserAvatar(login);
                Environment.setUserData(login, password, z);
                return new AuthResult(RequestStatus.OK);
            } catch (Exception e2) {
                return new AuthResult(RequestStatus.ERROR, answer);
            }
        } catch (Exception e3) {
            return new AuthResult(RequestStatus.ERROR, "Ошибка! Попробуйте позже.");
        }
    }

    private static AuthResult initHWID() {
        if (hwidFull == null) {
            try {
                hwidFull = loadProtectLibs().getHWID();
                return null;
            } catch (Exception e) {
                return new AuthResult(RequestStatus.ERROR, "Ошибка загрузки библиотек защиты!");
            } catch (UnsatisfiedLinkError e2) {
                e2.printStackTrace();
                Util.showExceptionDialog(new Exception(e2));
                return new AuthResult(RequestStatus.ERROR, "Ошибка при включении библиотек защиты!");
            }
        }
        return null;
    }

    private static AuthResult validateHWID(String login) {
        String check;
        String sesshash = buildSessionHash();
        String oshash = buildOSHash();
        try {
            if (Util.detectOperatingSystem() == OperatingSystem.WINDOWS) {
                AuthResult s = initHWID();
                if (s != null) {
                    return s;
                }
                check = Util.httpGetFirstLine(Main.authHost + "/serverauth/hwids.php", "username=" + URLEncoder.encode(login, "UTF-8") + "&hwid=" + URLEncoder.encode(Util.getStringMd5(hwidFull), "UTF-8") + "&hwidfull=" + URLEncoder.encode(hwidFull, "UTF-8") + sesshash + oshash);
            } else {
                check = Util.httpGetFirstLine(Main.authHost + "/serverauth/hwids.php", "username=" + URLEncoder.encode(login, "UTF-8") + sesshash + oshash);
            }
            String check2 = getSessionKey(check);
            if (check2 == null) {
                return new AuthResult(RequestStatus.ERROR, "Ошибка! Перезапустите лаунчер.");
            }
            if (!check2.equals("ok")) {
                isBanned = true;
                return new AuthResult(RequestStatus.ERROR, "Ваш компьютер забанен.");
            }
            return null;
        } catch (Exception e) {
            return new AuthResult(RequestStatus.ERROR, "Повторите попытку позже...");
        }
    }

    private static String detectVirtualMachine() {
        String[] cmd;
        try {
            String[] deny = {"vmware", "virtual", "kvm", "qemu", "virt"};
            if (Util.detectOperatingSystem() == OperatingSystem.MACOS) {
                cmd = new String[]{"/bin/sh", "-c", "ioreg -l | grep -e Manufacturer -e 'Vendor Name'"};
            } else {
                cmd = new String[]{"/bin/sh", "-c", "dmesg | grep -i DMI"};
            }
            Process process = Runtime.getRuntime().exec(cmd);
            StringBuilder output = new StringBuilder();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
            if (process.waitFor() == 0) {
                int length = deny.length;
                int i = 0;
                int i2 = 0;
                while (i < length) {
                    String d = deny[i2];
                    if (output.toString().toLowerCase().contains(d)) {
                        return d;
                    }
                    i2++;
                    i = i2;
                }
                return null;
            }
            return "process error";
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
            return null;
        }
    }

    public static void startBackgroundAuth() {
        if (currentWorker != null) {
            currentWorker.cancel(true);
        }
        currentWorker = new Authorization();
        currentWorker.execute();
    }

    private static ProtectLoader loadProtectLibs() throws Exception {
        String[] libs;
        if (protectLoader != null) {
            return protectLoader;
        }
        switch (Util.detectOperatingSystem().ordinal()) {
            case 2:
                libs = new String[]{"protect.dll", "client.dll"};
                break;
            case 3:
                libs = new String[]{"libprotect.dylib", "libclient.dylib"};
                break;
            default:
                libs = new String[]{"libprotect.so", "libclient.so"};
                break;
        }
        if (!Environment.noUpdate) {
            boolean m401G = needsLibUpdate(libs[0], 0);
            boolean m401G2 = needsLibUpdate(libs[1], 1);
            int total = 0;
            if (m401G) {
                total = Util.getRemoteFileSize(buildLibUrl(libs[0]));
            }
            if (m401G2) {
                total += Util.getRemoteFileSize(buildLibUrl(libs[1]));
            }
            int readed = 0;
            if (m401G) {
                readed = Util.downloadLibrary(libs[0], total, 0);
            }
            if (m401G2) {
                Util.downloadLibrary(libs[1], total, readed);
            }
        }
        System.load(Util.getWorkingDirectory() + "/" + libs[0]);
        ProtectLoader protectLoader = new ProtectLoader();
        Authorization.protectLoader = protectLoader;
        return protectLoader;
    }

    private static void showRegistryError(String error) {
        String primary;
        if (error.startsWith("reg_open_error_")) {
            primary = "При попытке открытия ключа реестра произошла ошибка.";
        } else if (error.startsWith("reg_read_error_")) {
            primary = "При попытке чтения ключа реестра произошла ошибка.";
        } else {
            primary = "Недопустимое значение ключа реестра,<br/>он должен быть пустым.";
        }
        String additional = "HKEY_LOCAL_MACHINE\\SOFTWARE\\" + (error.endsWith("64") ? "Wow6432Node\\" : "") + "<br/>Microsoft\\Windows NT\\CurrentVersion\\Windows<br/>Ключ AppInit_DLLs. Подробная информация на форуме.";
        WarningPopup2[] buttons = {new WarningPopup2("Закрыть", "return"), new WarningPopup2("Открыть форум", "forum")};
        Main.mainLauncherFrame.G(new WarningPopup("reg", primary, additional, buttons, new WarningPopup1() {
            @Override
            public void G(String action) {
                if (action.equals("forum")) {
                    Main.mainLauncherFrame.G(Main.siteHost + "/forum/showthread.php?212988");
                }
            }
        }));
    }

    private static boolean needsLibUpdate(String libname, int n2) throws Exception {
        File lib = new File(Util.getWorkingDirectory() + "/" + libname);
        boolean z = false;
        if (!lib.exists()) {
            return true;
        }
        if (libsVersionHash == null) {
            libsVersionHash = Util.httpGetFirstLine(Main.authHost + "/serverauth/getlibver.php?os=" + Util.getOsShortName() + "&arch=" + System.getProperty("os.arch"), "");
        }
        if (!Util.getFileMd5(lib).equals(libsVersionHash.split(";")[n2])) {
            z = true;
        }
        return z;
    }

    public static String buildLibUrl(String libname) {
        return Main.updateHost + "/serverauth/updates/protectlib/" + Util.getOsShortName() + "/" + System.getProperty("os.arch") + "/" + libname;
    }

    public static void sleepDelay(long time) {
        try {
            Thread.sleep(time);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static BufferedImage loadUserAvatar(String nick) {
        if (nick != null) {
            try {
                Image scaled = Util.downloadImage(new URL(Main.downloadHost + "/renderskin.php?user=" + nick)).getSubimage(60, 0, 120, 120).getScaledInstance(32, 32, 4);
                BufferedImage result = new BufferedImage(32, 32, 2);
                Graphics2D g = result.createGraphics();
                g.drawImage(scaled, 0, 0, null);
                g.dispose();
                return result;
            } catch (Exception e) {
                e.printStackTrace();
                BufferedImage bufferedImage = new BufferedImage(32, 32, 2);
                bufferedImage.createGraphics().dispose();
                return bufferedImage;
            }
        }
        return defaultAvatar;
    }

    public static AuthResult getLastAuthResult() {
        return lastAuthResult;
    }

    public static int getCoinsBalance() {
        return coinsBalance;
    }

    public static BufferedImage getUserAvatar() {
        return userAvatar;
    }

    public static String getSessionKey() {
        return sessionKey;
    }

    public static String getAuthServer() {
        return authResponseData[2];
    }

    public static String getLauncherVersion() {
        return authResponseData[3];
    }

    public static String getUserRights() {
        return authResponseData[5];
    }

    public static String getLauncherToken() {
        return authResponseData[6];
    }

    public static int getEmailAttempts() {
        return emailAttempts;
    }

    protected void process(List<AuthResult> list) {
        for (AuthResult s : list) {
            Main.mainLauncherFrame.I.b.G(s);
        }
    }

    protected void done() {
        try {
            AuthResult s = get();
            Main.mainLauncherFrame.I.b.G(s);
            if (s.status != RequestStatus.OK) {
                Main.mainLauncherFrame.I.C.setEnabled(true);
                return;
            }
            Main.mainLauncherFrame.setVisible(false);
            Main.minecraft = new Minecraft(Environment.currentServer, Environment.username);
            Main.minecraft.start();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public AuthResult doInBackground() {
        if (Main.debug) {
            if (!Main.disableUpdater) {
                AuthResult result = Updater.checkForUpdates(this);
                if (result != null) {
                    return result;
                }
                Updater.updateServerDat();
                return new AuthResult(RequestStatus.ERROR, "ТЕСТ");
            }
            Environment.setUserData("Goodie", "", true);
            authResponseData = "test:test:test:test:test:test:test".split(":");
            return new AuthResult(RequestStatus.OK);
        }
        publish(new AuthResult(RequestStatus.PROGRESS, "Выполняется авторизация..."));
        if (isBanned) {
            return new AuthResult(RequestStatus.ERROR, "Ваш компьютер забанен.");
        }
        if (Environment.username.isEmpty()) {
            return new AuthResult(RequestStatus.ERROR, "Необходимо ввести логин и пароль!");
        }
        backgroundAuthAttempts++;
        long stime = System.currentTimeMillis();
        try {
            String answer = Util.httpGetFirstLine(Main.authHost + "/serverauth/a.php", "user=" + URLEncoder.encode(Environment.username, "UTF-8") + "&password=" + URLEncoder.encode(Environment.password, "UTF-8") + "&servertype=" + Environment.currentServer.serverId + "&checkh=" + URLEncoder.encode(Main.checkh, "UTF-8") + "&version=0" + buildSessionHash());
            long a = 2000 - (System.currentTimeMillis() - stime);
            if (backgroundAuthAttempts > 1 && a > 0) {
                sleepDelay(a);
            }
            if (!answer.contains(":")) {
                if (answer.equals("Bad login")) {
                    return new AuthResult(RequestStatus.ERROR, "Указан неверный логин или пароль!");
                }
                if (answer.equals("Old version")) {
                    return new AuthResult(RequestStatus.ERROR, "Текущая версия лаунчера устарела!");
                }
                return new AuthResult(RequestStatus.ERROR, answer);
            }
            authResponseData = answer.split(":");

            if (!Environment.noUpdate) {
                AuthResult result = Updater.checkForUpdates(this);
                if (result != null) {
                    return result;
                }
                if (!Environment.noUpdate) {
                    Updater.updateServerDat();
                }
            }
            AuthResult s3 = initProtectAndGame();
            return s3 != null ? s3 : new AuthResult(RequestStatus.OK);
        } catch (Exception e) {
            return new AuthResult(RequestStatus.ERROR, "Ошибка! Перезапустите лаунчер.");
        }
    }

    private AuthResult initProtectAndGame() {
        publish(new AuthResult(RequestStatus.PROGRESS, "Выполняется загрузка библиотек..."));
        try {
            ProtectLoader pl = loadProtectLibs();
            publish(new AuthResult(RequestStatus.PROGRESS, "Выполняется запуск игры..."));
            new File(Util.getWorkingDirectory() + "/" + Environment.currentServer.serverId + "/bin/minecraft.jar").setWritable(false);
            try {
                String launcherHash = authResponseData[7];
                if (Environment.currentServer.isNewJava) {
                    launcherHash = "newJava";
                }
                sessionKey = pl.getSessionKey(authResponseData[6], launcherHash, Main.checkh, authResponseData[8]);
                if (sessionKey.startsWith("reg")) {
                    showRegistryError(sessionKey);
                    return new AuthResult(RequestStatus.ERROR, "Ошибка чтения реестра!");
                }
                return null;
            } catch (UnsatisfiedLinkError e) {
                e.printStackTrace();
                Util.showExceptionDialog(new Exception(e));
                return new AuthResult(RequestStatus.ERROR, "Ошибка при включении библиотек защиты!");
            }
        } catch (Exception e2) {
            e2.printStackTrace();
            return new AuthResult(RequestStatus.ERROR, "Ошибка загрузки библиотек защиты!");
        } catch (UnsatisfiedLinkError e3) {
            e3.printStackTrace();
            Util.showExceptionDialog(new Exception(e3));
            return new AuthResult(RequestStatus.ERROR, "Ошибка при включении библиотек защиты!");
        }
    }

    public void publishStatus(AuthResult status) {
        publish(status);
    }
}
