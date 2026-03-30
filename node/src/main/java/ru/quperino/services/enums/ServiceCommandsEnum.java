package ru.quperino.services.enums;

public enum ServiceCommandsEnum {
    START("/start"), REGISTRATION("/registration"), CANCEL("/cancel"), HELP("/help");

    private final String command;

    ServiceCommandsEnum(String command) {
        this.command = command;
    }

    @Override
    public String toString() {
        return command;
    }

    public boolean equals(String command) {
        return this.toString().equals(command);
    }
}
