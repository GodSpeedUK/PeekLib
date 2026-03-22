package tech.aurasoftware.peeklib.player;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface PlayerDataProvider<T extends PlayerData> {

    CompletableFuture<T> load(UUID uuid);

    CompletableFuture<Void> save(T data);

    T create(UUID uuid);
}
