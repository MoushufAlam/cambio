package com.cambio.room.dto;

/** A player as everyone in the lobby may see them. No token. */
public record PlayerInfo(String playerId, String name, boolean host, boolean connected) {
}
