package io.skillia.ut.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.skillia.dto.main.SkillDto;
import io.skillia.dto.main.SkillGroupDto;
import io.skillia.restcontroller.SkillGroupController;
import io.skillia.service.SkillService;
import io.skillia.ut.testutils.StrictMockBeanExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.util.Set;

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

@ExtendWith(StrictMockBeanExtension.class)
@WebMvcTest(controllers = SkillGroupController.class)
class SkillGroupControllerWebMvcTest {

    private static final String BASE_PATH = "/api/skillGroup";
    private static final String BASE_SLASH = BASE_PATH + "/";

    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private SkillService skillService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @WithMockUser
    void getById() throws Exception {
        long id = 34L;
        SkillGroupDto group1 = SkillGroupDto.builder().id(id).name("g1").description("desc for g1")
            .skills(Set.of(SkillDto.builder().id(88L).name("sk1").description("sk1desc").build()))
            .build();
        when(skillService.getGroupById(id)).thenReturn(Optional.of(group1));

        byte[] responseBytes = mockMvc.perform(get(BASE_SLASH + id)
                .accept(APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
            .andExpect(jsonPath("$").isNotEmpty())
            .andDo(print())
            .andReturn().getResponse().getContentAsByteArray();

        SkillGroupDto response = objectMapper.readValue(responseBytes, SkillGroupDto.class);
        assertThat(response.getId()).isEqualTo(id);
        assertThat(response.getName()).isEqualTo("g1");
        assertThat(response.getDescription()).isEqualTo("desc for g1");
        assertThat(response.getSkills()).hasSize(1)
            .extracting(SkillDto::getName, SkillDto::getDescription)
            .containsExactlyInAnyOrder(tuple("sk1", "sk1desc"));
    }

    @Test
    @WithMockUser
    void getAll() throws Exception {
        when(skillService.getAllGroups()).thenReturn(List.of(
            SkillGroupDto.builder().id(1L).name("g1").description("desc for g1").build(),
            SkillGroupDto.builder().id(2L).name("g2").description("desc for g2").build()
        ));

        byte[] responseBytes = mockMvc.perform(get(BASE_PATH)
                .accept(APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$", hasSize(2)))
            .andDo(print())
            .andReturn().getResponse().getContentAsByteArray();
        List<SkillGroupDto> listValuesResponse = objectMapper
            .readerForListOf(SkillGroupDto.class).readValue(responseBytes);
        assertThat(listValuesResponse).hasSize(2)
            .extracting(SkillGroupDto::getName)
            .containsExactlyInAnyOrder("g1", "g2");
    }

    @Test
    @WithMockUser
    void postCreate() throws Exception {
        long id = 34L;
        SkillGroupDto group1 = SkillGroupDto.builder().id(id).name("g1").description("desc for g1").build();
        when(skillService.saveGroup(any(SkillGroupDto.class)))
            .thenReturn(Optional.of(group1));

        byte[] responseBytes = mockMvc.perform(post(BASE_PATH)
                .with(csrf())
                .accept(APPLICATION_JSON)
                .contentType(APPLICATION_JSON)
                .content("""
                    {"name" : "g1"}"""))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", BASE_SLASH + id))
            .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
            .andExpect(jsonPath("$").isNotEmpty())
            .andDo(print())
            .andReturn().getResponse().getContentAsByteArray();

        SkillGroupDto response = objectMapper.readValue(responseBytes, SkillGroupDto.class);
        assertThat(response.getName()).isEqualTo("g1");
        assertThat(response.getId()).isEqualTo(id);
    }

    @Test
    @WithMockUser
    void putUpdate() throws Exception {
        long id = 34L;
        SkillGroupDto group1 = SkillGroupDto.builder().id(id).name("g1").description("desc for g1").build();
        when(skillService.getGroupById(id)).thenReturn(Optional.of(group1));
        when(skillService.saveGroup(any(SkillGroupDto.class)))
            .thenReturn(Optional.of(group1));

        byte[] responseBytes = mockMvc.perform(put(BASE_SLASH + id)
                .with(csrf())
                .accept(APPLICATION_JSON)
                .contentType(APPLICATION_JSON)
                .content("""
                    {"name" : "g1"}"""))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
            .andExpect(jsonPath("$").isNotEmpty())
            .andDo(print())
            .andReturn().getResponse().getContentAsByteArray();

        SkillGroupDto response = objectMapper.readValue(responseBytes, SkillGroupDto.class);
        assertThat(response.getName()).isEqualTo("g1");
        assertThat(response.getId()).isEqualTo(id);
    }


    @Test
    @WithMockUser
    void deleteById() throws Exception {
        long id = 34L;
        mockMvc.perform(delete(BASE_SLASH + id)
                .with(csrf())
                .accept(APPLICATION_JSON))
            .andExpect(status().isNoContent())
            .andDo(print());
    }
}
