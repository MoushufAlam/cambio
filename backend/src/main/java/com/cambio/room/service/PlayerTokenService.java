package com.cambio.room.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

import org.springframework.stereotype.Service;

/**
 * Issues and checks player tokens (R-ROOM-03, R-SEC-03): 128 random bits, kept only as a SHA-256 hash,
 * compared in constant time.
 */
@Service
public class PlayerTokenService {

	private final SecureRandom random;

	public PlayerTokenService(SecureRandom random) {
		this.random = random;
	}

	public String newToken() {
		byte[] bytes = new byte[16];
		random.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	public byte[] hash(String token) {
		try {
			return MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 is always available", e);
		}
	}

	/** Constant-time comparison of a presented token with a stored hash. */
	public boolean matches(byte[] storedHash, String presentedToken) {
		return presentedToken != null && MessageDigest.isEqual(storedHash, hash(presentedToken));
	}
}
