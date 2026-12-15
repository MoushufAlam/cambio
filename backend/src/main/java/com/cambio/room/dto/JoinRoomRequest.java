package com.cambio.room.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** R-ROOM-03: a name of 1 to 20 characters once trimmed (the length is checked again after trimming). */
public record JoinRoomRequest(@NotBlank @Size(max = 60) String name) {
}
