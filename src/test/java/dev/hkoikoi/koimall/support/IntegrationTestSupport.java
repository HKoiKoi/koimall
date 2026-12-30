package dev.hkoikoi.koimall.support;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import dev.hkoikoi.koimall.TestcontainersConfiguration;
import dev.hkoikoi.koimall.common.security.JwtTokenProvider;

@Import({TestcontainersConfiguration.class, DatabaseCleaner.class})
@SpringBootTest
@AutoConfigureMockMvc
public abstract class IntegrationTestSupport {

	@Autowired
	protected MockMvcTester mockMvcTester;

	@Autowired
	protected DatabaseCleaner databaseCleaner;

	@Autowired
	private JwtTokenProvider jwtTokenProvider;

	protected String adminAuthorization() {
		return "Bearer " + jwtTokenProvider.issue(1L, "ADMIN").value();
	}
}
