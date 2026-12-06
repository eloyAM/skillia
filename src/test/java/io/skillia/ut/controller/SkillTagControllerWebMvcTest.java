package io.skillia.ut.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.skillia.dto.main.SkillTagDto;
import io.skillia.restcontroller.SkillTagController;
import io.skillia.service.SkillService;
import io.skillia.ut.testutils.StrictMockBeanExtension;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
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
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(StrictMockBeanExtension.class)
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
    @Tag("getAllSkillTag")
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
    @Tag("getSkillTagById")
    @WithMockUser
    void getById() throws Exception {
        long id = 1L;
        when(skillService.getSkillTagById(id)).thenReturn(
            Optional.of(SkillTagDto.builder().id(id).name("skt1").build())
        );

        mockMvc.perform(get(BASE_SLASH + id)
                .accept(APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
            .andExpect(jsonPath("$").isMap())
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.name").value("skt1"))
            .andDo(print());
    }

    @Test
    @Tag("getSkillTagById")
    @WithMockUser
    void getByIdNotFound() throws Exception {
        long id = 1L;
        when(skillService.getSkillTagById(id)).thenReturn(Optional.empty());

        mockMvc.perform(get(BASE_SLASH + id)
                .accept(APPLICATION_JSON))
            .andExpect(status().isNotFound())
            .andDo(print());
    }

    @Test
    @Tag("createSkillTag")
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
    @Tag("updateSkillTag")
    @WithMockUser
    void putUpdate() throws Exception {
        final long id = 1L;
        String newName = "newName";
        when(skillService.getSkillTagById(id)).thenReturn(
            Optional.of(SkillTagDto.builder().id(id).name("oldName1").build())
        );
        when(skillService.updateSkillTag(newName, id))
            .thenAnswer(invocation -> Optional.of(new SkillTagDto(id, newName)));

        mockMvc.perform(put(BASE_SLASH + id)
                .with(csrf())
                .accept(APPLICATION_JSON)
                .contentType(APPLICATION_JSON)
                .content("""
                    {"name" : "newName"}"""))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
            .andExpect(jsonPath("$").isMap())
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.name").value(newName))
            .andDo(print());
    }

    @Test
    @Tag("updateSkillTag")
    @WithMockUser
    void putUpdateNotFound() throws Exception {
        final long id = 1L;
        when(skillService.getSkillTagById(id)).thenReturn(Optional.empty());

        mockMvc.perform(put(BASE_SLASH + id)
                .with(csrf())
                .accept(APPLICATION_JSON)
                .contentType(APPLICATION_JSON)
                .content("""
                    {"name" : "newName"}"""))
            .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
            .andExpect(status().isNotFound())
            .andDo(print());

        Mockito.verify(skillService, never()).saveSkillTag(any(SkillTagDto.class));
    }

    @Test
    @Tag("updateSkillTag")
    @WithMockUser
    void putUpdateConflict() throws Exception {
        final long id = 1L;
        String newName = "newName";
        when(skillService.getSkillTagById(id)).thenReturn(
            Optional.of(SkillTagDto.builder().id(id).name("oldName1").build())
        );
        when(skillService.updateSkillTag(newName, id)).thenReturn(Optional.empty());

        mockMvc.perform(put(BASE_SLASH + id)
                .with(csrf())
                .accept(APPLICATION_JSON)
                .contentType(APPLICATION_JSON)
                .content("""
                    {"name" : "newName"}"""))
            .andExpect(status().isConflict())
            .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
            .andDo(print());

        verify(skillService, never()).saveSkillTag(any(SkillTagDto.class));
    }


    @Test
    @Tag("deleteSkillTag")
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
