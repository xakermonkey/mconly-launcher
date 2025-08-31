package net.minecraft;

public class ProtectLoader extends ClassLoader {
    public String getSessionKey(String authHash, String launcherHash, String checkh, String checkhHash) {
        return this.loadClassData(authHash, launcherHash, checkh, checkhHash);
    }

    private native String loadClassData(String authHash, String launcherHash, String checkh, String checkhHash);

    public native String getHWID();
}
