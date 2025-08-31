package ru.minecraftonly.launcher;

public class AuthResult {
    public final int code;
    public final String message;
    public final String details;
    public final RequestStatus status;
    private String extraData;
    private AccountAction nextAction;

    public AuthResult(RequestStatus status) {
        this(status, null);
    }

    public AuthResult(RequestStatus status, String details) {
        this(status, details, "", 0);
    }

    public AuthResult(RequestStatus status, String details, String message, int code) {
        this.extraData = null;
        this.nextAction = null;
        this.status = status;
        this.details = details;
        this.message = message;
        this.code = code;
    }

    public AuthResult withNextAction(AccountAction type) {
        this.nextAction = type;
        return this;
    }

    public AccountAction getNextAction() {
        return this.nextAction;
    }

    public AuthResult withExtraData(String extraData) {
        this.extraData = extraData;
        return this;
    }

    public String getExtraData() {
        return this.extraData;
    }
}
