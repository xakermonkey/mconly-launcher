package ru.minecraftonly.launcher;

public class UpdateFile {
    public int updateType;
    public String hash;
    public String fileName;

    public UpdateFile(String name, String hash, int type) {
        this.fileName = name;
        this.hash = hash;
        this.updateType = type;
    }
}
