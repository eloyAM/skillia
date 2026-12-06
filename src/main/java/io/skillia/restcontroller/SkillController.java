package io.skillia.restcontroller;

import io.skillia.dto.main.SkillDto;
import io.skillia.service.SkillService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;

import static org.springframework.http.ResponseEntity.created;

@Tag(name = "Skill")
@Validated
@RestController
@RequestMapping("/api/skill")
public class SkillController {
    private final SkillService skillService;

    public SkillController(SkillService skillService) {
        this.skillService = skillService;
    }

    @Operation(description = "Find all skills")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Existing skills")
    })
    @GetMapping("")
    public List<SkillDto> findAllSkill() {
        return skillService.getAllSkill();
    }

    @Operation(description = "Get a skill by id")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Skill found"),
            @ApiResponse(responseCode = "404", description = "Skill not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<SkillDto> getSkill(@PathVariable Long id) {
        return skillService.getSkillById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(description = "Create a skill with the given name")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Skill created"),
            @ApiResponse(responseCode = "204", description = "Skill already exists")
    })
    @PostMapping("")
    public ResponseEntity<SkillDto> createSkill(@RequestBody @Valid SkillBody body) {
        SkillDto toSave = SkillDto.builder().name(body.name).description(body.description).build();
        return skillService.saveSkill(toSave)
                .map(skill -> created(URI.create("/api/skill/" + skill.getId())).body(skill))
                .orElse(ResponseEntity.noContent().build());
    }

    @Operation(description = "Create the skills with the given names")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Skills created"),
            @ApiResponse(responseCode = "409", ref = "ConflictProblem")
    })
    @PostMapping("/bulk")
    public List<SkillDto> createSkillAll(@RequestBody @Valid @NotEmpty List<SkillBody> body) {
        List<SkillDto> dtoList = body.stream()
            .map(s -> SkillDto.builder().name(s.name).description(s.description).build())
            .toList();
        List<SkillDto> saved = skillService.saveSkill(dtoList);
        if (saved.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Some skill already exists. No element created");
        }
        return saved;
    }

    @Operation(description = "Update a skill (name) by id")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Skill updated"),
            @ApiResponse(responseCode = "400", ref = "BadRequestProblem"),
            @ApiResponse(responseCode = "404", ref = "NotFoundProblem"),    // description not overridable
            @ApiResponse(responseCode = "409",  description = "There is already a skill with the same name", content = @Content(
                schema = @Schema(implementation = ProblemDetail.class),
                mediaType = "application/problem+json"
            ))
    })
    @PatchMapping("/{id}")
    public SkillDto updateSkillName(@PathVariable Long id, @Valid @NotNull @RequestBody SkillBody body) {
        var updatedSkill = skillService.updateSkillName(id, body.name);
        if (updatedSkill == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "There is already a skill with the same name");
        }
        return updatedSkill
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "No skill found to update with the given id " + id));
    }

    @Operation(description = "Delete the skill with the given id. No error thrown if the skill doesn't exist")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Deleted (or not found)")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSkill(@PathVariable Long id) {
        skillService.deleteSkillById(id);
        return ResponseEntity.noContent().build();
    }

    public record SkillBody(
        @NotBlank String name,
        String description
    ) {
    }
}
