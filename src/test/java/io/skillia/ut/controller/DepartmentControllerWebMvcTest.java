package io.skillia.ut.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.skillia.dto.main.DepartmentDto;
import io.skillia.restcontroller.DepartmentController;
import io.skillia.service.DepartmentService;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(StrictMockBeanExtension.class)
@WebMvcTest(controllers = DepartmentController.class)
class DepartmentControllerWebMvcTest {
    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private DepartmentService departmentService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @WithMockUser
    void getAll() throws Exception {
        when(departmentService.findAllDepartment()).thenReturn(List.of(
            DepartmentDto.builder().name("dept1").build(),
            DepartmentDto.builder().name("dept2").build()
        ));

        byte[] responseBytes = mockMvc.perform(get("/api/department")
                .accept(APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$", hasSize(2)))
            .andDo(print())
            .andReturn().getResponse().getContentAsByteArray();
        List<DepartmentDto> listValuesResponse = objectMapper
            .readerForListOf(DepartmentDto.class).readValue(responseBytes);
        assertThat(listValuesResponse).hasSize(2)
            .extracting(DepartmentDto::getName)
            .containsExactlyInAnyOrder("dept1", "dept2");
    }

    @Test
    @WithMockUser
    void getByName() throws Exception {
        when(departmentService.findDepartmentByName("dept1"))
            .thenReturn(Optional.of(DepartmentDto.builder().name("dept1").build()));

        byte[] responseBytes = mockMvc.perform(get("/api/department/name/dept1")
                .accept(APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
            .andDo(print())
            .andReturn().getResponse().getContentAsByteArray();
        DepartmentDto response = objectMapper.readValue(responseBytes, DepartmentDto.class);
        assertThat(response.getName()).isEqualTo("dept1");
    }

    @Test
    @WithMockUser
    void getById() throws Exception {
        Long deptId = 37L;
        DepartmentDto dept = DepartmentDto.builder().id(deptId).name("name for " + deptId).build();
        when(departmentService.findDepartmentById(deptId)).thenReturn(Optional.of(dept));

        byte[] responseBytes = mockMvc.perform(get("/api/department/" + deptId)
                .accept(APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
            .andDo(print())
            .andReturn().getResponse().getContentAsByteArray();
        DepartmentDto response = objectMapper.readValue(responseBytes, DepartmentDto.class);
        assertThat(response.getId()).isEqualTo(deptId);
        assertThat(response.getName()).isEqualTo("name for " + deptId);
    }

    @Test
    @WithMockUser
    void putSkills() throws Exception {
        Long deptId = 37L;
        DepartmentDto dept = DepartmentDto.builder().id(deptId).name("name for " + deptId).build();
        when(departmentService.findDepartmentById(deptId)).thenReturn(Optional.of(dept));
        when(departmentService.saveDepartment(dept)).thenReturn(Optional.of(dept));

        byte[] responseBytes = mockMvc.perform(put("/api/department/{deptId}/skillGroups", deptId)
                .with(csrf())
                .accept(APPLICATION_JSON)
                .contentType(APPLICATION_JSON)
                .content("""
                    [1, 2, 3]"""))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
            .andDo(print())
            .andReturn().getResponse().getContentAsByteArray();
        DepartmentDto response = objectMapper.readValue(responseBytes, DepartmentDto.class);
        assertThat(response.getId()).isEqualTo(deptId);
        assertThat(response.getSkillGroups()).hasSize(3)
            .extracting("id")
            .containsExactlyInAnyOrder(1L, 2L, 3L);
    }
}