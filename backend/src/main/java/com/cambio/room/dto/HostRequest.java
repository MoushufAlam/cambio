package com.cambio.room.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The host hands the host role to another player in the room (R-ROOM-11). */
public record HostRequest(@NotBlank @Size(max = 64) String playerId) {
}
