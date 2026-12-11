package com.company.template.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Pins the authorization contract of the JWT security chain ({@link JwtSecurityConfig}),
 * which is only active when {@code app.modules.security.enabled=true}. The other actuator
 * test ({@code HealthEndpointTest}) runs the default profile where
 * {@link PermitAllSecurityConfig} permits everything, so a change to
 * {@code JwtSecurityConfig.PUBLIC} or to the chain itself would otherwise pass every
 * test.
 *
 * <p>
 * The {@link JwtDecoder} is mocked so the context boots without contacting an issuer and
 * without enabling any infrastructure module.
 */
@SpringBootTest(properties = { "app.modules.security.enabled=true",
		"spring.security.oauth2.resourceserver.jwt.issuer-uri=https://issuer.example.test" })
@AutoConfigureMockMvc
class SecurityChainActuatorAccessTest {

	private static final String PROTECTED_PATH = "/api/v1/products";

	@Autowired
	MockMvc mvc;

	@MockitoBean
	JwtDecoder jwtDecoder;

	@Test
	void healthEndpointIsPublicWithoutToken() throws Exception {
		assertThat(status("/actuator/health")).as("HTTP status of GET /actuator/health without a token").isEqualTo(200);
	}

	@Test
	void infoEndpointIsPublicWithoutToken() throws Exception {
		assertThat(status("/actuator/info")).as("HTTP status of GET /actuator/info without a token").isEqualTo(200);
	}

	@Test
	void protectedEndpointRejectsRequestWithoutToken() throws Exception {
		assertThat(status(PROTECTED_PATH)).as("HTTP status of GET %s without a token", PROTECTED_PATH).isEqualTo(401);
	}

	@Test
	void protectedEndpointAcceptsAuthenticatedJwt() throws Exception {
		int status = mvc.perform(get(PROTECTED_PATH).with(jwt())).andReturn().getResponse().getStatus();
		assertThat(status).as("HTTP status of GET %s with an authenticated JWT", PROTECTED_PATH).isEqualTo(200);
	}

	private int status(String path) throws Exception {
		return mvc.perform(get(path)).andReturn().getResponse().getStatus();
	}

}
