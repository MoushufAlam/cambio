package com.cambio.config;

import java.security.Principal;

/** Who is on a socket, as proven by their token when they connected. The name is unique across rooms. */
public record PlayerPrincipal(String roomCode, String playerId) implements Principal {

	@Override
	public String getName() {
		return roomCode + ":" + playerId;
	}
}
