package io.skillia.it.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.skillia.dto.main.SkillDto;
import io.skillia.it.controller.testutils.ControllerTestUtils;
import io.skillia.it.testutils.CleanDbExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;

@ExtendWith(CleanDbExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SkillControllerTest {
    private final WebTestClient wtc;
    private final TestRestTemplate testRestTemplate;

    private String bearerToken = null;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    public SkillControllerTest(WebTestClient wtc, TestRestTemplate testRestTemplate) {
        this.wtc = wtc;
        this.testRestTemplate = testRestTemplate;
    }

    @BeforeEach
    void setUp() {
        bearerToken = ControllerTestUtils.getBearerToken(testRestTemplate);
    }

    @Test
    void crudScenario() throws Exception {
        final String skillName = "Git";
        // 1st step -> CREATE a skil
        final SkillDto createdSkill = createSkill(skillName, "some desc");
        // 2nd step -> RETRIEVE the created skill
        retrieveSkill(createdSkill, skillName);

        // 3rd step -> CREATE multiple skills in bulk
        createSkillsInBulk();
        // 4th step -> RETRIEVE all the existing skills
        retrieveAllSkills(skillName);

        // 5th step -> UPDATE the created skill
        updateSkill(createdSkill, "Git SCM");

        // 6th step -> DELETE the created skill
        deleteSkill(createdSkill);
        // 6th step continuation -> check that the skill can't be retrieved after deletion
        assertSkillDeleted(createdSkill);
    }

    // Steps

    private SkillDto createSkill(String skillName, String description) throws Exception {
        byte[] postSkillResponseBody = wtc.post().uri("/api/skill")
                .headers(h -> h.setBearerAuth(bearerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\": \"" + skillName + "\", \"description\": \"" + description + "\"}")
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectHeader().value("Location", v -> assertThat(v).startsWith("/api/skill/"))
                .expectBody()
                .jsonPath("$.name").isEqualTo(skillName)
                .jsonPath("$.id").isNumber()
                .jsonPath("$.description").isEqualTo(description)
                .consumeWith(System.out::println)
                .returnResult()
                .getResponseBody();
        final SkillDto createdSkill = objectMapper.readValue(postSkillResponseBody, SkillDto.class);
        assertThat(createdSkill.getName()).isEqualTo(skillName);
        assertThat(createdSkill.getId()).isGreaterThan(0);
        return createdSkill;
    }

    private void retrieveSkill(SkillDto createdSkill, String skillName) {
        wtc.get().uri("/api/skill/{id}", createdSkill.getId())
                .headers(h -> h.setBearerAuth(bearerToken))
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.name").isEqualTo(skillName)
                .jsonPath("$.id").isEqualTo(createdSkill.getId())
                .consumeWith(System.out::println);
    }

    private void createSkillsInBulk() throws Exception {
        byte[] responseBodyPostBulk = wtc.post().uri("/api/skill/bulk")
                .headers(h -> h.setBearerAuth(bearerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                    [
                      {"name": "Sk01", "description": "some desc 1"},
                      {"name": "Sk02", "description": "some desc 2"}
                    ]""")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$").isArray()
                .jsonPath("$").value(hasSize(2))
                .consumeWith(System.out::println)
                .returnResult()
                .getResponseBody();
        final List<SkillDto> bulkCreated = objectMapper.readerForListOf(SkillDto.class).readValue(responseBodyPostBulk);
        assertThat(bulkCreated).extracting(SkillDto::getName)
            .containsExactlyInAnyOrder("Sk01", "Sk02");
        assertThat(bulkCreated).extracting(SkillDto::getDescription)
            .containsExactlyInAnyOrder("some desc 1", "some desc 2");
        assertThat(bulkCreated).extracting(SkillDto::getId).allMatch(id -> id > 0);
    }

    private void retrieveAllSkills(String skillName) throws Exception {
        byte[] responseBodyGetAll = wtc.get().uri("/api/skill")
                .headers(h -> h.setBearerAuth(bearerToken))
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$").isArray()
                .jsonPath("$").value(hasSize(3))
                .consumeWith(System.out::println)
                .returnResult()
                .getResponseBody();
        final List<SkillDto> allSkills = objectMapper.readerForListOf(SkillDto.class).readValue(responseBodyGetAll);
        assertThat(allSkills).extracting(SkillDto::getName)
            .containsExactlyInAnyOrder("Sk01", "Sk02", skillName);
        assertThat(allSkills).extracting(SkillDto::getDescription)
            .containsExactlyInAnyOrder("some desc 1", "some desc 2", "some desc");
        assertThat(allSkills).extracting(SkillDto::getId).allMatch(id -> id > 0);
    }

    private void updateSkill(SkillDto createdSkill, String updatedSkillName) {
        wtc.patch().uri("/api/skill/{id}", createdSkill.getId())
                .headers(h -> h.setBearerAuth(bearerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\": \"" + updatedSkillName + "\"}")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.name").isEqualTo(updatedSkillName)
                .jsonPath("$.id").isEqualTo(createdSkill.getId())
                .consumeWith(System.out::println);
    }

    private void deleteSkill(SkillDto createdSkill) {
        wtc.delete().uri("/api/skill/{id}", createdSkill.getId())
                .headers(h -> h.setBearerAuth(bearerToken))
                .exchange()
                .expectStatus().isNoContent()
                .expectBody()
                .consumeWith(System.out::println)
                .isEmpty();
    }

    private void assertSkillDeleted(SkillDto createdSkill) {
        wtc.get().uri("/api/skill/{id}", createdSkill.getId())
                .headers(h -> h.setBearerAuth(bearerToken))
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .consumeWith(System.out::println)
                .isEmpty();
    }
}
