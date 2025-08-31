package ru.minecraftonly.launcher;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.lang.reflect.Method;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class Util {
    private static boolean javafxChecked = false;
    private static boolean javafxAvailable = false;
    private static String workingDirectoryPath;

    public static boolean isProgramFilesX86Present() {
        return System.getenv("ProgramFiles(x86)") != null;
    }

    public static OperatingSystem detectOperatingSystem() {
        String osName = System.getProperty("os.name").toLowerCase();
        if (osName.contains("win")) {
            return OperatingSystem.WINDOWS;
        }
        if (osName.contains("mac")) {
            return OperatingSystem.MACOS;
        }
        if (!osName.contains("solaris") && !osName.contains("sunos")) {
            if (!osName.contains("linux") && !osName.contains("unix")) {
                return OperatingSystem.UNKNOWN;
            }
            return OperatingSystem.LINUX;
        }
        return OperatingSystem.SOLARIS;
    }

    public static String getOsShortName() {
        String osName = System.getProperty("os.name").toLowerCase();
        return osName.contains("win") ? "win" : osName.contains("mac") ? "mac" : (osName.contains("solaris") || osName.contains("sunos")) ? "solaris" : (!osName.contains("linux") && osName.contains("unix")) ? "linux" : "linux";
    }

    public static String getWorkingDirectory() {
        File file;
        File dir;
        if (workingDirectoryPath == null) {
            String userHome = System.getProperty("user.home", ".");
            switch (detectOperatingSystem()) {
                case LINUX:
                case SOLARIS:
                    file = new File(userHome, ".minecraftonly/");
                    dir = file;
                    break;
                case WINDOWS:
                    String applicationData = System.getenv("APPDATA");
                    if (applicationData != null) {
                        file = new File(applicationData, ".minecraftonly/");
                        dir = file;
                        break;
                    } else {
                        file = new File(userHome, ".minecraftonly/");
                        dir = file;
                        break;
                    }
                case MACOS:
                    file = new File(userHome, "Library/Application Support/minecraftonly");
                    dir = file;
                    break;
                default:
                    file = new File(userHome, "minecraftonly/");
                    dir = file;
                    break;
            }
            if (!file.exists() && !dir.mkdirs()) {
                throw new RuntimeException("The working directory could not be created: " + workingDirectoryPath);
            }
            workingDirectoryPath = dir.toString();
        }
        return workingDirectoryPath;
    }

    public static void deleteDirectoryRecursively(String path) {
        File d = new File(path);
        if (d.isDirectory()) {
            String[] files = d.list();
            int i = 0;
            int i2 = 0;
            while (i < files.length) {
                File f = new File(d.getAbsolutePath() + "/" + files[i2]);
                if (f.isDirectory()) {
                    deleteDirectoryRecursively(f.toString());
                } else {
                    f.delete();
                }
                i2++;
                i = i2;
            }
        }
        d.delete();
    }

    public static String httpGetFirstLine(String url, String params) throws Exception {
        return httpGet(url, params).get(0);
    }

    public static ArrayList<String> httpGet(String url, String params) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);
        conn.setDoOutput(true);
        OutputStreamWriter outputStreamWriter = new OutputStreamWriter(conn.getOutputStream());
        outputStreamWriter.write(params);
        outputStreamWriter.flush();
        outputStreamWriter.close();
        ArrayList<String> response = new ArrayList<>();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                response.add(line);
            }
        }
        return response;
    }

    public static BufferedImage downloadImage(URL url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestProperty("User-Agent", "Mozilla/5.0");
        conn.setConnectTimeout(3000);
        conn.setReadTimeout(3000);
        return ImageIO.read(conn.getInputStream());
    }

    public static String getFileMd5(File f) {
        try {
            FileInputStream in = new FileInputStream(f);
            MessageDigest md = MessageDigest.getInstance("MD5");
            md.reset();
            byte[] bytes = new byte[2048];
            int numBytes;
            while ((numBytes = in.read(bytes)) != -1) {
                md.update(bytes, 0, numBytes);
            }
            in.close();
            StringBuilder result = new StringBuilder();
            byte[] digest = md.digest();
            int i = 0;
            int i2 = 0;
            while (i < digest.length) {
                Byte valueOf = Byte.valueOf(digest[i2]);
                i2++;
                result.append(String.format("%02x", valueOf));
                i = i2;
            }
            return result.toString();
        } catch (Exception e) {
            return "";
        }
    }

    public static String getStringMd5(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            md.reset();
            byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
            StringBuilder result = new StringBuilder();
            byte[] digest = md.digest(bytes);
            int i = 0;
            int i2 = 0;
            while (i < digest.length) {
                Byte valueOf = Byte.valueOf(digest[i2]);
                i2++;
                result.append(String.format("%02x", valueOf));
                i = i2;
            }
            return result.toString();
        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }

    public static void unzip(String path, String to) throws IOException {
        ZipFile zip = new ZipFile(path);
        Enumeration<? extends ZipEntry> entries = zip.entries();
        LinkedList<ZipEntry> zfiles = new LinkedList<>();
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            if (entry.isDirectory()) {
                new File(to + "/" + entry.getName()).mkdirs();
            } else {
                zfiles.add(entry);
            }
        }
        for (ZipEntry entry2 : zfiles) {
            File outFile = new File(to, entry2.getName());
            if (outFile.getParentFile() != null) {
                outFile.getParentFile().mkdirs();
            }

            try (InputStream in = zip.getInputStream(entry2);
                 OutputStream out = Files.newOutputStream(outFile.toPath())) {

                byte[] buffer = new byte[Environment.DEFAULT_MEMORY_MB];
                int len;
                while ((len = in.read(buffer)) != -1) {
                    out.write(buffer, 0, len);
                }
            }
        }
        zip.close();
    }

    public static int getRemoteFileSize(String adress) throws Exception {
        URLConnection openConnection = new URL(adress).openConnection();
        int size = openConnection.getContentLength();
        ((HttpURLConnection) openConnection).disconnect();
        return size;
    }

    public static int downloadLibrary(String lib, int total, int readed) throws Exception {
        String from = Authorization.buildLibUrl(lib);
        File to = new File(getWorkingDirectory() + "/" + lib);
        InputStream reader = new URL(from).openConnection().getInputStream();
        int percents = 0;
        to.createNewFile();
        FileOutputStream writer = new FileOutputStream(to);

        byte[] buffer = new byte[Environment.DEFAULT_MEMORY_MB];
        int bytesRead;
        while ((bytesRead = reader.read(buffer)) != -1) {
            writer.write(buffer, 0, bytesRead);

            readed += bytesRead;
            int np = (int) ((readed / (double) total) * 100);
            if (np != percents) {
                percents = np;
            }
        }
        return readed;
    }

    public static String escapeJson(String str) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        int i2 = 0;
        while (i < str.length()) {
            char charAt = str.charAt(i2);
            switch (charAt) {
                case '\b':
                    sb.append("\\b");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\"':
                    sb.append("\\\"");
                    break;
                case '/':
                    sb.append("\\/");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                default:
                    sb.append(charAt);
                    break;
            }
            i2++;
            i = i2;
        }
        return sb.toString();
    }

    public static String getCurrentTimestamp() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
    }

    public static String joinStrings(ArrayList<String> arrayList, String separator) {
        Iterator<String> i = arrayList.iterator();
        int first = 1;
        StringBuilder sb = new StringBuilder();
        while (i.hasNext()) {
            if (first == 0) {
                sb.append(separator);
            }
            sb.append(i.next());
            first = 0;
        }
        return sb.toString();
    }

    public static void showExceptionDialog(Exception e) {
        StringWriter sw = new StringWriter();
        e.printStackTrace(new PrintWriter(sw));
        String exString = sw.toString();
        JTextArea area = new JTextArea(20, 70);
        area.setText(exString);
        area.setWrapStyleWord(true);
        area.setLineWrap(true);
        area.setCaretPosition(0);
        area.setEditable(false);
        JOptionPane.showMessageDialog(Main.mainLauncherFrame, new JScrollPane(area), "StackTrace", 1);
    }

    public static boolean isInteger(String s) {
        try {
            Integer.parseInt(s);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static boolean isProcessFinished(Process process) {
        if (process != null) {
            try {
                process.exitValue();
            } catch (IllegalThreadStateException e) {
                return false;
            }
        }
        return true;
    }

    public static void copyDirectory(Path from, Path to) throws IOException {
        Files.walk(from, new FileVisitOption[0]).forEach(source -> {
            try {
                Files.copy(source, to.resolve(from.relativize(source)), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    public static void deleteDirectory(Path path) throws IOException {
        if (path.toFile().exists()) {
            FileVisitor<Path> visitor = new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    Files.delete(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exc) throws IOException {
                    Files.delete(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                    if (exc != null) {
                        throw exc;
                    }
                    Files.delete(dir);
                    return FileVisitResult.CONTINUE;
                }
            };
            Files.walkFileTree(path, visitor);
        }
    }

    public static BufferedImage loadResourceImage(String path) {
        try {
            return ImageIO.read(Objects.requireNonNull(Util.class.getResourceAsStream(path)));
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static BufferedImage downloadImageOrDefault(URL url, String defaultPath) {
        try {
            URLConnection urlConn = url.openConnection();
            urlConn.connect();
            urlConn.setReadTimeout(3000);
            urlConn.setConnectTimeout(3000);
            return ImageIO.read(urlConn.getInputStream());
        } catch (Exception e1) {
            e1.printStackTrace();
            try {
                return ImageIO.read(Objects.requireNonNull(Util.class.getResourceAsStream(defaultPath)));
            } catch (Exception e) {
                return null;
            }
        }
    }

    public static BufferedImage resizeImage(BufferedImage original, int width, int height) {
        return resizeImageWithType(original, width, height, 2);
    }

    public static BufferedImage resizeImageWithType(BufferedImage original, int width, int height, int type) {
        BufferedImage newImage = new BufferedImage(width, height, type);
        Graphics2D g = (Graphics2D) newImage.getGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(original, 0, 0, width, height, null);
        g.dispose();
        return newImage;
    }

    public static boolean isJavaFxSupported() {
        if (!javafxChecked) {
            javafxChecked = true;
            javafxAvailable = checkJavaFxPresence();
        }
        return javafxAvailable;
    }

    private static boolean checkJavaFxPresence() {
        if (isJavaFxAvailable()) {
            return true;
        }
        File jfxrt = new File(new File(System.getProperty("java.home")), "lib/jfxrt.jar");
        if (jfxrt.exists() && addJarToSystemClassLoader(jfxrt)) {
            return isJavaFxAvailable();
        }
        return false;
    }

    private static boolean isJavaFxAvailable() {
        try {
            Class.forName("javafx.embed.swing.JFXPanel");
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean addJarToSystemClassLoader(File file) {
        try {
            Method declaredMethod = URLClassLoader.class.getDeclaredMethod("addURL", URL.class);
            declaredMethod.setAccessible(true);
            declaredMethod.invoke(ClassLoader.getSystemClassLoader(), file.toURI().toURL());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static String pluralize(int n2, String form1, String form2, String form5) {
        int n3 = Math.abs(n2) % 100;
        int n1 = n3 % 10;
        return (n3 <= 10 || n3 >= 20) ? (n1 <= 1 || n1 >= 5) ? n1 == 1 ? form1 : form5 : form2 : form5;
    }

    public static String urlEncode(String url) {
        try {
            return URLEncoder.encode(url, "UTF-8");
        } catch (Exception e) {
            e.printStackTrace();
            return url;
        }
    }

    public static int getSystemMemoryMb() {
        com.sun.management.OperatingSystemMXBean os = (com.sun.management.OperatingSystemMXBean)
                java.lang.management.ManagementFactory.getOperatingSystemMXBean();
        long physicalMemorySize = os.getTotalPhysicalMemorySize();
        return (int) ((physicalMemorySize / 1024) / 1024);
    }
}
