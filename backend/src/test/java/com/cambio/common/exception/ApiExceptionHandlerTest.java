package com.cambio.common.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;

class ApiExceptionHandlerTest {

	@Test
	@DisplayName("R-SEC-07 an unexpected error gives the client a plain message and a code, never the exception text")
	void r_sec_07_unexpectedErrorsHideTheirDetails() {
		var response = new ApiExceptionHandler().handleUnexpected(new IllegalStateException("secret internal detail at com.cambio.X"));

		ProblemDetail body = response.getBody();
		assertThat(response.getStatusCode().value()).isEqualTo(500);
		assertThat(body.getDetail()).isEqualTo("Something went wrong");
		assertThat(body.getProperties()).containsEntry("code", "INTERNAL_ERROR");
		assertThat(body.toString()).doesNotContain("secret internal detail");
	}

	@Test
	@DisplayName("Every named error has a stable code and a status; none maps to 500")
	void everyErrorCodeHasAStatus() {
		for (ErrorCode code : ErrorCode.values()) {
			if (code == ErrorCode.INTERNAL_ERROR) {
				continue;
			}
			var response = new ApiExceptionHandler().handleNamed(new CambioException(code, "x") { });
			assertThat(response.getStatusCode().is4xxClientError()).as(code.name()).isTrue();
			assertThat(response.getBody().getProperties()).containsEntry("code", code.name());
		}
	}
}
