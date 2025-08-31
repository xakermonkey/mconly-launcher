package ru.minecraftonly.launcher;

public enum OperatingSystem {
    LINUX("linux"),
    SOLARIS("solaris"),
    WINDOWS("windows"),
    MACOS("macos"),
    UNKNOWN("unknown");

    private final String osName;

    OperatingSystem(String osName) {
        this.osName = osName;
    }

    @Override
    public String toString() {
        return osName;
    }
}
