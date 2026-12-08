package io.skillia.it.controller.testutils;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.skillia.it.testutils.CleanDbExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.test.web.reactive.server.WebTestClient;

@ExtendWith(CleanDbExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class ControllerTestBase {
    @Autowired
    protected WebTestClient wtc;
    @Autowired
    protected TestRestTemplate testRestTemplate;
    @Autowired
    protected ObjectMapper objectMapper;

    protected String bearerToken = null;

    @BeforeEach
    protected void baseSetUp() {
        bearerToken = ControllerTestUtils.getBearerToken(testRestTemplate);
    }
}
