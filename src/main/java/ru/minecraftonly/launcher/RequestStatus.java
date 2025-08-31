package ru.minecraftonly.launcher;

public enum RequestStatus {
    OK("OK"),
    ERROR("ERROR"),
    PROGRESS("PROGRESS"),
    DOWNLOAD("DOWNLOAD");

    private final String status;

    RequestStatus(String status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return status;
    }
}

//public enum Util {
//    OK,
//    ERROR,
//    PROGRESS,
//    DOWNLOAD
//}
