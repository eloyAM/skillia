package io.skillia.it.controller;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {
    @Autowired
    private MockMvc mvc;
    private static final String JWT_REGEX = "^[A-Za-z0-9_-]{2,}(?:\\.[A-Za-z0-9_-]{2,}){2}$";

    @Test
    void loginWithValidCredentialsOkReturnsToken() throws Exception {
        mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username": "hugo.reyes", "password": "1234"}""")
            )
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.token").isString())
            .andExpect(jsonPath("$.token").value(Matchers.matchesRegex(JWT_REGEX)))
            .andDo(print());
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
                .content("""
                    {"username": "hugo.reyes", "password": "1234"}""")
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
}
