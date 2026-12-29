package com.cambio.chat.dto;

/** Why a chat message was not sent, told to the sender alone. */
public record ChatError(String commandId, String code) {
}
