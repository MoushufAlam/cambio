package com.cambio.game.service;

import java.time.Clock;
import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.cambio.game.dto.ActionLogEntry;
import com.cambio.game.dto.EventView;
import com.cambio.game.model.GameSession;

import tools.jackson.databind.json.JsonMapper;

/** Writes one structured line per action and keeps it in the room's log (CLAUDE.md section 7). Only event names are noted, never cards. */
@Component
public class ActionLog {

	private static final Logger log = LoggerFactory.getLogger(ActionLog.class);

	private final Clock clock;
	private final JsonMapper json;

	public ActionLog(Clock clock, JsonMapper json) {
		this.clock = clock;
		this.json = json;
	}

	void record(String room, GameSession session, String actor, String action, Integer slot, String result, List<EventView> publicEvents) {
		String note = publicEvents.stream().map(EventView::type).collect(Collectors.joining(","));
		ActionLogEntry entry = new ActionLogEntry(clock.instant().toString(), room, session.game().roundNumber(),
				session.game().turnsPlayed() + 1, session.nextSeq(), actor, action, slot, result, note);
		session.addToLog(entry);
		log.info("{}", json.writeValueAsString(entry));
	}
}
