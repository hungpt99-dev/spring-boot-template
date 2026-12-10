package com.company.template.actuator;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Pins the actuator health contract. The app enables Kubernetes health probes and exposes
 * {@code /actuator/health/**} publicly, so a future config or security change that breaks
 * {@code GET /actuator/health} (or the liveness/readiness groups) must fail here instead
 * of silently.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HealthEndpointTest {

	private static final JsonMapper MAPPER = new JsonMapper();

	private final HttpClient client = HttpClient.newHttpClient();

	@LocalServerPort
	private int port;

	@Test
	void healthEndpointIsUp() throws Exception {
		assertUp("/actuator/health");
	}

	@Test
	void livenessProbeGroupIsUp() throws Exception {
		assertUp("/actuator/health/liveness");
	}

	@Test
	void readinessProbeGroupIsUp() throws Exception {
		assertUp("/actuator/health/readiness");
	}

	private void assertUp(String path) throws Exception {
		HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + this.port + path)).GET().build();
		HttpResponse<String> response = this.client.send(request, HttpResponse.BodyHandlers.ofString());
		assertThat(response.statusCode()).as("HTTP status of GET %s", path).isEqualTo(200);
		JsonNode body = MAPPER.readTree(response.body());
		assertThat(body.path("status").asString()).as("status in body of GET %s", path).isEqualTo("UP");
	}

}
