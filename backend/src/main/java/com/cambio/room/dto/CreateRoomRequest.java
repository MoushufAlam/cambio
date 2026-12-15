package com.cambio.room.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** R-ROOM-01: the host's name and the rules of the party; the number of rounds is required (R-SETUP-05). */
public record CreateRoomRequest(
		@NotBlank @Size(max = 60) String name,
		@NotNull @Valid SettingsRequest settings) {
}
