package io.skillia.it.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.skillia.security.jwt.JwtProperties;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {
    private static final String JWT_REGEX = "^[A-Za-z0-9_-]{2,}(?:\\.[A-Za-z0-9_-]{2,}){2}$";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JwtDecoder jwtDecoder;
    @Autowired
    private JwtProperties jwtProperties;

    @ParameterizedTest
    @CsvSource({
        "hugo.reyes, HR",
        "jacob.smith, "
    })
    void loginWithValidCredentialsOkReturnsToken(String username, String role) throws Exception {
        byte[] responseBodyBytes = mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginRequestBody(username, "1234"))
            )
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.token").isString())
            .andExpect(jsonPath("$.token").value(Matchers.matchesRegex(JWT_REGEX)))
            .andDo(print())
            .andReturn()
            .getResponse().getContentAsByteArray();
        String tokenStr = objectMapper.readTree(responseBodyBytes).path("token").asText();

        Jwt jwtObject = jwtDecoder.decode(tokenStr);
        assertEquals(username, jwtObject.getSubject());
        assertEquals(jwtProperties.issuer(), jwtObject.getClaimAsString("iss"));
        if (role != null) {
            assertThat(jwtObject.getClaimAsStringList("roles")).contains(role);
        }
    }

    @Test
    void loginWithInvalidCredentialsKo401() throws Exception {
        mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username": "invented.user", "password": "randomPassword"}""")
            )
            .andExpect(status().isUnauthorized())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail").value("Invalid credentials"))
            .andDo(print());
    }

    @Test
    void loginWithInvalidBodySchemaIncludingSomeValidPropKo400() throws Exception {
        mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"user": "invented.user", "password":  "randomPassword"}""")
            )
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.message").isNotEmpty())
            .andDo(print());
    }

    @Test
    void loginWithInvalidBodySchemaKo400() throws Exception {
        mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"randomprop1": "monday", "randomprop2":  "tuesday"}""")
            )
            .andExpect(status().is4xxClientError())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.message").isNotEmpty())
            .andDo(print());
    }

    @Test
    void loginWithContentTypeMissingBodyKo400() throws Exception {
        mvc.perform(post("/api/auth/login")
                // no content
                .contentType(MediaType.APPLICATION_JSON)
            )
            .andExpect(status().isBadRequest())
            .andDo(print());
    }

    @Test
    void loginWithBodyMissingContentTypeKo415() throws Exception {
        mvc.perform(post("/api/auth/login")
                // no content type
                .content(loginRequestBody("hugo.reyes", "1234"))
            )
            .andExpect(status().isUnsupportedMediaType())
            .andDo(print());
    }

    @Test
    void loginMissingContentTypeAndBodyKo400() throws Exception {
        mvc.perform(post("/api/auth/login"))
            // no content
            // no content type
            .andExpect(status().isBadRequest())
            .andDo(print());
    }

    private static String loginRequestBody(String username, String password) {
        return """
            {"username": "%s", "password": "%s"}""".formatted(username, password);
    }
}
