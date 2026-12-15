package com.cambio.room.service;

import java.security.SecureRandom;
import java.util.random.RandomGenerator;

import org.springframework.stereotype.Service;

/** Makes room codes: 5 characters from an alphabet without 0, O, 1, I and L (R-ROOM-02). Callers check for collisions. */
@Service
public class RoomCodeGenerator {

	static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
	static final int LENGTH = 5;

	private final RandomGenerator random;

	public RoomCodeGenerator(SecureRandom random) {
		this.random = random;
	}

	public String next() {
		StringBuilder code = new StringBuilder(LENGTH);
		for (int i = 0; i < LENGTH; i++) {
			code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
		}
		return code.toString();
	}
}
