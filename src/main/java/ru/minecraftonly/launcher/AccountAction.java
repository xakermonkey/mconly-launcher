package ru.minecraftonly.launcher;

public enum AccountAction {
    PASSWORD("PASSWORD"),
    VALIDATION("VALIDATION"),
    ACTIVATION("ACTIVATION"),
    EMAIL_CHANGE("EMAIL_CHANGE"),
    EMAIL_CHANGE_0("EMAIL_CHANGE_0");

    private final String action;

    AccountAction(String action) {
        this.action = action;
    }

    @Override
    public String toString() {
        return action;
    }
}
