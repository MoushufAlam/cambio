package com.cambio.game.controller;

import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.cambio.game.dto.ActionLogEntry;
import com.cambio.game.service.GameService;

/** A room's action log, for bug reports. Exists only under dev and test (R-SEC-05). */
@RestController
@Profile({"dev", "test"})
class DevEventLogController {

	private final GameService games;

	DevEventLogController(GameService games) {
		this.games = games;
	}

	@GetMapping("/dev/rooms/{code}/events")
	ResponseEntity<List<ActionLogEntry>> events(@PathVariable String code) {
		return ResponseEntity.ok(games.actionLog(code));
	}
}
