package io.skillia.ut.controller;

import io.skillia.dto.main.PersonDto;
import io.skillia.restcontroller.PersonController;
import io.skillia.service.PersonService;
import io.skillia.ut.testutils.StrictMockBeanExtension;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.List;

@ExtendWith(StrictMockBeanExtension.class)
@WebMvcTest(PersonController.class)
class PersonControllerTest {
    @Autowired
    private WebTestClient wtc;
    @MockBean
    private PersonService personService;

    @Test
    @WithMockUser
    void someResultAfterDbInit() {
        Mockito.when(personService.findAllPerson()).thenReturn(List.of(
            PersonDto.builder().username("usr.1").build(),
            PersonDto.builder().username("usr.2").build()
        ));

        wtc.get().uri("/api/person")
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus().isOk()
            .expectHeader().contentType(MediaType.APPLICATION_JSON)
            .expectBody()
            .jsonPath("$").isArray()
            .jsonPath("$").value(Matchers.hasSize(2))
            .jsonPath("$[0].username").isEqualTo("usr.1")
            .jsonPath("$[1].username").isEqualTo("usr.2")
            .consumeWith(System.out::println);
    }

}
