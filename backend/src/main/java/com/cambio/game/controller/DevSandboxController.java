package com.cambio.game.controller;

import jakarta.validation.Valid;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cambio.game.dto.SandboxCards;
import com.cambio.game.dto.SandboxRequest;
import com.cambio.game.dto.SandboxResponse;
import com.cambio.game.service.SandboxService;

/** REST side of the sandbox page. Exists only under dev and test (R-SEC-05). */
@RestController
@Profile({"dev", "test"})
class DevSandboxController {

	private final SandboxService sandbox;

	DevSandboxController(SandboxService sandbox) {
		this.sandbox = sandbox;
	}

	@PostMapping("/dev/sandbox")
	ResponseEntity<SandboxResponse> create(@Valid @RequestBody SandboxRequest request) {
		return ResponseEntity.ok(sandbox.create(request));
	}

	@GetMapping("/dev/sandbox/{code}/cards")
	ResponseEntity<SandboxCards> cards(@PathVariable String code) {
		return ResponseEntity.ok(sandbox.cards(code));
	}

	@PostMapping("/dev/sandbox/{code}/time-up")
	ResponseEntity<Void> timeUp(@PathVariable String code) {
		sandbox.timeUp(code);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/dev/sandbox/{code}/next-card")
	ResponseEntity<Void> nextCard(@PathVariable String code, @RequestParam String rank) {
		sandbox.nextCard(code, rank);
		return ResponseEntity.noContent().build();
	}
}
