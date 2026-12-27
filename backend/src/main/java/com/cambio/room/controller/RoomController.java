package com.cambio.room.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cambio.room.dto.CreateRoomRequest;
import com.cambio.room.dto.HostRequest;
import com.cambio.room.dto.JoinRoomRequest;
import com.cambio.room.dto.LockRequest;
import com.cambio.room.dto.RoomAccessResponse;
import com.cambio.room.dto.RoomInfoResponse;
import com.cambio.room.dto.SettingsRequest;
import com.cambio.room.service.RoomService;

import jakarta.validation.Valid;

/** REST entry points for rooms. Maps requests to the service and back; no rules live here. */
@RestController
@RequestMapping("/api/rooms")
class RoomController {

	/** The secret token goes in this header, never in a URL (R-SEC-03). */
	static final String TOKEN_HEADER = "X-Player-Token";

	private final RoomService roomService;

	RoomController(RoomService roomService) {
		this.roomService = roomService;
	}

	@PostMapping
	ResponseEntity<RoomAccessResponse> create(@Valid @RequestBody CreateRoomRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(roomService.createRoom(request));
	}

	@PostMapping("/{code}/join")
	ResponseEntity<RoomAccessResponse> join(@PathVariable String code, @Valid @RequestBody JoinRoomRequest request) {
		return ResponseEntity.ok(roomService.joinRoom(code, request));
	}

	@GetMapping("/{code}")
	ResponseEntity<RoomInfoResponse> info(@PathVariable String code) {
		return ResponseEntity.ok(roomService.getRoom(code));
	}

	@PostMapping("/{code}/leave")
	ResponseEntity<Void> leave(@PathVariable String code, @RequestHeader(value = TOKEN_HEADER, required = false) String token) {
		roomService.leaveRoom(code, token);
		return ResponseEntity.noContent().build();
	}

	@PutMapping("/{code}/lock")
	ResponseEntity<RoomInfoResponse> lock(@PathVariable String code,
			@RequestHeader(value = TOKEN_HEADER, required = false) String token, @RequestBody LockRequest request) {
		return ResponseEntity.ok(roomService.setLocked(code, token, request.locked()));
	}

	@PutMapping("/{code}/host")
	ResponseEntity<RoomInfoResponse> handOverHost(@PathVariable String code,
			@RequestHeader(value = TOKEN_HEADER, required = false) String token, @Valid @RequestBody HostRequest request) {
		return ResponseEntity.ok(roomService.transferHost(code, token, request.playerId()));
	}

	@PutMapping("/{code}/settings")
	ResponseEntity<RoomInfoResponse> updateSettings(@PathVariable String code,
			@RequestHeader(value = TOKEN_HEADER, required = false) String token, @Valid @RequestBody SettingsRequest request) {
		return ResponseEntity.ok(roomService.updateSettings(code, token, request));
	}
}
