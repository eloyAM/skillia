package io.skillia.it.controller;

import io.skillia.dto.main.SkillDto;
import io.skillia.it.controller.testutils.ControllerTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SkillControllerTest extends ControllerTestBase {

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

    private void createSkillsInBulk() {
        List<SkillDto> bulkCreated = wtc.post().uri("/api/skill/bulk")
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
            .expectBodyList(SkillDto.class)
            .consumeWith(System.out::println)
            .returnResult()
            .getResponseBody();
        assertThat(bulkCreated).hasSize(2);
        assertThat(bulkCreated).extracting(SkillDto::getName)
            .containsExactlyInAnyOrder("Sk01", "Sk02");
        assertThat(bulkCreated).extracting(SkillDto::getDescription)
            .containsExactlyInAnyOrder("some desc 1", "some desc 2");
        assertThat(bulkCreated).extracting(SkillDto::getId).allMatch(id -> id > 0);
    }

    private void retrieveAllSkills(String skillName) {
        List<SkillDto> allSkills = wtc.get().uri("/api/skill")
            .headers(h -> h.setBearerAuth(bearerToken))
            .exchange()
            .expectStatus().isOk()
            .expectHeader().contentType(MediaType.APPLICATION_JSON)
            .expectBodyList(SkillDto.class)
            .consumeWith(System.out::println)
            .returnResult()
            .getResponseBody();
        assertThat(allSkills).hasSize(3);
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
