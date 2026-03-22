package tech.aurasoftware.peeklib.player;

import tech.aurasoftware.peeklib.database.annotation.Transient;

import java.util.UUID;

public abstract class PlayerData {

    @Transient
    private UUID uuid;

    protected PlayerData() {
    }

    protected PlayerData(UUID uuid) {
        this.uuid = uuid;
    }

    public UUID getUuid() {
        return uuid;
    }
}
