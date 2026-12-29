package com.cambio.game.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class GameSettingsTest {

	private static GameSettings with(int minCircles, int peek, int stack, int power, int turn) {
		return new GameSettings(3, minCircles, peek, stack, power, turn, 20, 10, 50);
	}

	@Test
	@DisplayName("RULES defaults: peek 8 s, stack 5 s, power 12 s, turn 60 s, 1 circle, +20, +10, +50")
	void defaultsMatchRulesMd() {
		GameSettings s = GameSettings.defaults(4);

		assertThat(s.rounds()).isEqualTo(4);
		assertThat(s.minCircles()).isEqualTo(1);          // R-CAMBIO-02
		assertThat(s.peekSeconds()).isEqualTo(8);         // R-PEEK-02
		assertThat(s.stackSeconds()).isEqualTo(5);        // R-STACK-07
		assertThat(s.powerSeconds()).isEqualTo(12);       // R-POWER-05
		assertThat(s.turnSeconds()).isEqualTo(60);        // R-TURN-09
		assertThat(s.wrongCambioPenalty()).isEqualTo(20); // R-SCORE-03
		assertThat(s.correctCambioOthersBonus()).isEqualTo(10); // R-SCORE-04
		assertThat(s.undealtPenaltyPoints()).isEqualTo(50);     // R-PEN-02
	}

	@ParameterizedTest
	@ValueSource(ints = {3, 8, 15})
	@DisplayName("R-PEEK-02 peek window 3 to 15 seconds is accepted")
	void r_peek_02_peekRangeAccepted(int seconds) {
		assertThatCode(() -> with(1, seconds, 5, 12, 60)).doesNotThrowAnyException();
	}

	@ParameterizedTest
	@ValueSource(ints = {-1, 0, 2, 16})
	@DisplayName("R-PEEK-02 peek window outside 3 to 15 seconds is refused")
	void r_peek_02_peekRangeRefused(int seconds) {
		assertThatThrownBy(() -> with(1, seconds, 5, 12, 60)).isInstanceOf(InvalidGameSetupException.class);
	}

	@ParameterizedTest
	@ValueSource(ints = {3, 5, 10})
	@DisplayName("R-STACK-07 stack window 3 to 10 seconds is accepted")
	void r_stack_07_stackRangeAccepted(int seconds) {
		assertThatCode(() -> with(1, 8, seconds, 12, 60)).doesNotThrowAnyException();
	}

	@ParameterizedTest
	@ValueSource(ints = {0, 2, 11})
	@DisplayName("R-STACK-07 stack window outside 3 to 10 seconds is refused")
	void r_stack_07_stackRangeRefused(int seconds) {
		assertThatThrownBy(() -> with(1, 8, seconds, 12, 60)).isInstanceOf(InvalidGameSetupException.class);
	}

	@ParameterizedTest
	@ValueSource(ints = {0, 3})
	@DisplayName("R-CAMBIO-02 minimum circles must be 1 or 2")
	void r_cambio_02_circlesRangeRefused(int circles) {
		assertThatThrownBy(() -> with(circles, 8, 5, 12, 60)).isInstanceOf(InvalidGameSetupException.class);
		assertThatCode(() -> with(2, 8, 5, 12, 60)).doesNotThrowAnyException();
	}

	@Test
	@DisplayName("R-TURN-09 turn timer 0 means off; a negative timer is refused")
	void r_turn_09_turnTimerZeroIsOff() {
		assertThatCode(() -> with(1, 8, 5, 12, 0)).doesNotThrowAnyException();
		assertThatThrownBy(() -> with(1, 8, 5, 12, -1)).isInstanceOf(InvalidGameSetupException.class);
	}

	@ParameterizedTest
	@ValueSource(ints = {5, 12, 30})
	@DisplayName("R-POWER-05 power time 5 to 30 seconds is accepted")
	void r_power_05_powerRangeAccepted(int seconds) {
		assertThatCode(() -> with(1, 8, 5, seconds, 60)).doesNotThrowAnyException();
	}

	@ParameterizedTest
	@ValueSource(ints = {-1, 0, 4, 31})
	@DisplayName("R-POWER-05 power time outside 5 to 30 seconds is refused")
	void r_power_05_powerRangeRefused(int seconds) {
		assertThatThrownBy(() -> with(1, 8, 5, seconds, 60)).isInstanceOf(InvalidGameSetupException.class);
	}

	@Test
	@DisplayName("R-SETUP-07 a game must name its seating; the 9-number form means join order")
	void r_setup_07_seatingIsRequired() {
		assertThatThrownBy(() -> new GameSettings(3, 1, 8, 5, 12, 60, 20, 10, 50, null)).isInstanceOf(InvalidGameSetupException.class);
		assertThat(new GameSettings(3, 1, 8, 5, 12, 60, 20, 10, 50).seating()).isEqualTo(Seating.JOIN_ORDER);
		assertThat(GameSettings.defaults(3).withSeating(Seating.RANDOM_START).seating()).isEqualTo(Seating.RANDOM_START);
	}

	@org.junit.jupiter.params.ParameterizedTest
	@org.junit.jupiter.params.provider.ValueSource(ints = {30, 60, 300, 600})
	@DisplayName("R-ROOM-04 the time to come back after a disconnect: 30 to 600 seconds is accepted")
	void r_room_04_reconnectRangeAccepted(int seconds) {
		assertThatCode(() -> new GameSettings(3, 1, 8, 5, 12, 60, 20, 10, 50, Seating.JOIN_ORDER, seconds)).doesNotThrowAnyException();
	}

	@org.junit.jupiter.params.ParameterizedTest
	@org.junit.jupiter.params.provider.ValueSource(ints = {-1, 0, 29, 601, 5000})
	@DisplayName("R-ROOM-04 the time to come back outside 30 to 600 seconds is refused")
	void r_room_04_reconnectRangeRefused(int seconds) {
		assertThatThrownBy(() -> new GameSettings(3, 1, 8, 5, 12, 60, 20, 10, 50, Seating.JOIN_ORDER, seconds))
				.isInstanceOf(InvalidGameSetupException.class);
	}

	@Test
	@DisplayName("R-ROOM-04 the time to come back defaults to 60 seconds")
	void r_room_04_reconnectDefaultIsSixty() {
		assertThat(GameSettings.defaults(3).reconnectSeconds()).isEqualTo(60);
		assertThat(new GameSettings(3, 1, 8, 5, 12, 60, 20, 10, 50).reconnectSeconds()).isEqualTo(60);
		assertThat(GameSettings.defaults(3).withSeating(Seating.RANDOM_START).reconnectSeconds()).isEqualTo(60);
	}

	@Test
	@DisplayName("R-SCORE-03/04, R-PEN-02 penalty values cannot be negative")
	void penaltyValuesCannotBeNegative() {
		assertThatThrownBy(() -> new GameSettings(3, 1, 8, 5, 12, 60, -1, 10, 50))
				.isInstanceOf(InvalidGameSetupException.class);
		assertThatThrownBy(() -> new GameSettings(3, 1, 8, 5, 12, 60, 20, -1, 50))
				.isInstanceOf(InvalidGameSetupException.class);
		assertThatThrownBy(() -> new GameSettings(3, 1, 8, 5, 12, 60, 20, 10, -1))
				.isInstanceOf(InvalidGameSetupException.class);
	}

	@Test
	@DisplayName("R-POWER-10, R-STACK-08, R-PEN-04 viewing times default to 10, 5 and 3 seconds")
	void r_power_10_viewingTimeDefaults() {
		GameSettings s = GameSettings.defaults(3);
		assertThat(s.viewSeconds()).isEqualTo(10);
		assertThat(s.lookSeconds()).isEqualTo(5);
		assertThat(s.flashSeconds()).isEqualTo(3);
	}

	@Test
	@DisplayName("R-POWER-10, R-STACK-08, R-PEN-04 viewing times outside their ranges are refused")
	void r_power_10_viewingTimesOutOfRange() {
		for (int[] bad : new int[][] { { 2, 5, 3 }, { 21, 5, 3 }, { 10, 2, 3 }, { 10, 21, 3 }, { 10, 5, 1 }, { 10, 5, 11 } }) {
			assertThatThrownBy(() -> new GameSettings(3, 1, 8, 5, 12, 60, 20, 10, 50, Seating.JOIN_ORDER, 60, bad[0], bad[1], bad[2]))
					.isInstanceOf(InvalidGameSetupException.class);
		}
	}
}
