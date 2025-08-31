package ru.minecraftonly.launcher;

import ru.minecraftonly.launcher.gui.frames.main.popup.WarningPopup;
import ru.minecraftonly.launcher.gui.frames.main.popup.WarningPopup1;
import ru.minecraftonly.launcher.gui.frames.main.popup.WarningPopup2;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;

public class JavaChecker {
    private static int cachedMajorVersion = -1;

    static void checkJavaVersion() {
        promptJavaUpdateAndExit();
    }

    public static boolean validateJavaVersion() {
        String additional;
        WarningPopup2[] buttons;
        int type = Environment.currentServer.memoryRequirement;
        if ((type == 3 || type == 4) && getJavaMajorVersion() < 7 && !Main.devenv) {
            if (Util.detectOperatingSystem() == OperatingSystem.WINDOWS) {
                additional = "Лаунчер поддерживает автоматическое обновление. Для его запуска нажмите кнопку \"Обновить Java\"<br/>и запустите лаунчер снова после его закрытия.";
                buttons = new WarningPopup2[]{new WarningPopup2("Закрыть", "return"), new WarningPopup2("Обновить Java", "update")};
            } else {
                additional = "Инструкции по обновлению Java для Linux/MacOS<br/>вы можете найти на нашем форуме в разделе<br/>\"Проблемы со входом в игру\".";
                buttons = new WarningPopup2[]{new WarningPopup2("Закрыть", "return"), new WarningPopup2("Открыть форум", "forum")};
            }
            Main.mainLauncherFrame.G(new WarningPopup("java", "Используемая Вами версия Java устарела. Для данного сервера требуется Java 7+.", additional, buttons, new WarningPopup1() {
                @Override
                public void G(String action) {
                    if (action.equals("forum")) {
                        Main.mainLauncherFrame.G(Main.siteHost + "/forum/forumdisplay.php?291");
                    } else if (action.equals("update")) {
                        JavaChecker.promptJavaUpdateAndExit();
                    }
                }
            }));
            return false;
        }
        return true;
    }

    public static int getJavaMajorVersion() {
        if (cachedMajorVersion == -1) {
            String s = System.getProperty("java.version");
            cachedMajorVersion = Integer.parseInt(s.substring(s.indexOf(".") + 1, s.indexOf(".") + 2));
        }
        return cachedMajorVersion;
    }

    public static void promptJavaUpdateAndExit() {
        try {
            File f = new File(Util.getWorkingDirectory() + "/starter.txt");
            BufferedWriter bufferedWriter = new BufferedWriter(new FileWriter(f));
            bufferedWriter.write("startup-type=10\r\n");
            bufferedWriter.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
        Main.exitLauncher();
    }
}
