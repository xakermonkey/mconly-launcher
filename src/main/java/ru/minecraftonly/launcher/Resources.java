package ru.minecraftonly.launcher;

import java.io.*;
import java.util.HashMap;

public class Resources {

    public static HashMap<String, String> rf = new HashMap<String, String>() {
        {
            put("resources.zip", "");
            put("configs.zip", "");
        }
    };

    public static void loadHashes(String server) {
        try {
            FileInputStream inputStream = new FileInputStream(Util.getWorkingDirectory() + "/" + server + "/hashes.dat");
            ObjectInputStream obj = new ObjectInputStream(inputStream);
            rf = (HashMap<String, String>) obj.readObject();
            obj.close();
            inputStream.close();
        } catch (IOException | ClassNotFoundException ignored) {
        }
    }

    public static void saveHashes(String server) throws IOException {
        FileOutputStream outputStream = new FileOutputStream(Util.getWorkingDirectory() + "/" + server + "/hashes.dat");
        ObjectOutputStream obj = new ObjectOutputStream(outputStream);
        obj.writeObject(rf);
        obj.close();
        outputStream.close();
    }
}
