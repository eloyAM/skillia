package io.skillia.ut.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.skillia.dto.main.SkillTagDto;
import io.skillia.restcontroller.SkillTagController;
import io.skillia.service.SkillService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SkillTagController.class)
class SkillTagControllerWebMvcTest {

    private static final String BASE_PATH = "/api/skillTag";
    private static final String BASE_SLASH = BASE_PATH + "/";

    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private SkillService skillService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @WithMockUser
    void getAll() throws Exception {
        when(skillService.getAllSkillTag()).thenReturn(List.of(
            SkillTagDto.builder().id(1L).name("skt1").build(),
            SkillTagDto.builder().id(2L).name("skt2").build()
        ));

        byte[] responseBytes = mockMvc.perform(get(BASE_PATH)
                .accept(APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$", hasSize(2)))
            .andDo(print())
            .andReturn().getResponse().getContentAsByteArray();
        List<SkillTagDto> listValuesResponse = objectMapper
            .readerForListOf(SkillTagDto.class).readValue(responseBytes);
        assertThat(listValuesResponse).hasSize(2)
            .extracting(SkillTagDto::getId, SkillTagDto::getName)
            .containsExactlyInAnyOrder(
                tuple(1L, "skt1"),
                tuple(2L, "skt2")
            );
    }

    @Test
    @WithMockUser
    void postCreate() throws Exception {
        final long id = 34L;
        when(skillService.saveSkillTag(any(SkillTagDto.class)))
            .thenAnswer(invocation -> {
                SkillTagDto arg = invocation.getArgument(0);
                arg.setId(id);
                return Optional.of(arg);
            });

        mockMvc.perform(post(BASE_PATH)
                .with(csrf())
                .accept(APPLICATION_JSON)
                .contentType(APPLICATION_JSON)
                .content("""
                    {"name" : "someName1"}"""))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", BASE_SLASH + id))
            .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
            .andExpect(jsonPath("$").isMap())
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.name").value("someName1"))
            .andDo(print());
    }

    @Test
    @WithMockUser
    void deleteById() throws Exception {
        final long id = 34L;
        mockMvc.perform(delete(BASE_SLASH + id)
                .with(csrf())
                .accept(APPLICATION_JSON))
            .andExpect(status().isNoContent())
            .andDo(print());
    }
}
