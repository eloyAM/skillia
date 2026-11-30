package io.skillia.ut.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.skillia.dto.main.PersonDto;
import io.skillia.restcontroller.PersonController;
import io.skillia.service.PersonService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PersonController.class)
class PersonControllerWebMvcTest {
    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private PersonService personService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @WithMockUser
    void returnsListOfPerson() throws Exception {
        when(personService.findAllPerson()).thenReturn(List.of(
            new PersonDto("user1"), new PersonDto("user2")));

        byte[] responseBytes = mockMvc.perform(get("/api/person")
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$", hasSize(2)))
            .andDo(print())
            .andReturn().getResponse().getContentAsByteArray();
        List<PersonDto> listValuesResponse = objectMapper
            .readerForListOf(PersonDto.class).readValue(responseBytes);
        assertThat(listValuesResponse).hasSize(2)
            .extracting(PersonDto::getUsername)
            .containsExactlyInAnyOrder("user1", "user2");
    }

    @Test
    @WithMockUser
    void returnsErrorWhenException() throws Exception {
        when(personService.findAllPerson()).thenThrow(new RuntimeException("Some error"));

        mockMvc.perform(get("/api/person"))
            .andExpect(status().isInternalServerError())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.detail").value("Some error"))
            .andDo(print());
    }
}
