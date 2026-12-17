package com.devconnect.DevConnect.dto;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.Skill;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class DtoAndValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeAll
    static void setupValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        if (validatorFactory != null) {
            validatorFactory.close();
        }
    }

    @Test
    void createDeveloperValidationAcceptsValidBoundariesAndRejectsInvalidValues() {
        CreateDeveloperRequestDTO valid = new CreateDeveloperRequestDTO();
        valid.setName("Asha Rao");
        valid.setEmail("asha@example.com");
        valid.setPhoneNumber("+919876543210");
        valid.setBio("Backend developer");
        valid.setYearsOfExperience(2.5);
        valid.setGithubUrl("https://github.com/asha");
        valid.setLinkedInUrl("https://linkedin.com/in/asha");
        valid.setSkillIds(List.of(1L, 2L));

        assertThat(validator.validate(valid)).isEmpty();

        valid.setYearsOfExperience(0.0);
        assertThat(validator.validate(valid)).isEmpty();

        valid.setYearsOfExperience(60.0);
        assertThat(validator.validate(valid)).isEmpty();

        valid.setYearsOfExperience(-1.0);
        Set<ConstraintViolation<CreateDeveloperRequestDTO>> negViolations = validator.validate(valid);
        assertThat(negViolations).isNotEmpty();

        valid.setYearsOfExperience(61.0);
        Set<ConstraintViolation<CreateDeveloperRequestDTO>> overViolations = validator.validate(valid);
        assertThat(overViolations).isNotEmpty();

        valid.setYearsOfExperience(2.0);
        valid.setPhoneNumber("9876543210");
        assertThat(validator.validate(valid)).isNotEmpty();

        valid.setPhoneNumber("+919876543210");
        valid.setGithubUrl("not-a-url");
        assertThat(validator.validate(valid)).isNotEmpty();

        valid.setGithubUrl("https://github.com/" + "a".repeat(250));
        assertThat(validator.validate(valid)).isNotEmpty();
    }

    @Test
    void createProjectValidationRejectsMissingRequiredFieldsAndInvalidUrl() {
        CreateProjectRequestDTO valid = new CreateProjectRequestDTO();
        valid.setTitle("DevConnect");
        valid.setDescription("Collaborator matcher");
        valid.setOwnerId(1L);
        valid.setGithubUrl("https://github.com/example/devconnect");
        assertThat(validator.validate(valid)).isEmpty();

        CreateProjectRequestDTO invalid = new CreateProjectRequestDTO();
        invalid.setTitle(" ");
        invalid.setDescription("");
        invalid.setGithubUrl("invalid-url");
        assertThat(validator.validate(invalid)).hasSizeGreaterThanOrEqualTo(4);
    }

    @Test
    void patchDeveloperTracksOmittedVsExplicitNull() {
        PatchDeveloperRequestDTO dto = objectMapper.readValue(
                "{\"bio\":\"Updated bio\",\"githubUrl\":null}",
                PatchDeveloperRequestDTO.class);

        assertThat(dto.has("bio")).isTrue();
        assertThat(dto.getBio()).isEqualTo("Updated bio");
        assertThat(dto.has("githubUrl")).isTrue();
        assertThat(dto.getGithubUrl()).isNull();
        assertThat(dto.has("name")).isFalse();
        assertThat(dto.has("linkedInUrl")).isFalse();
        assertThat(dto.has("skillIds")).isFalse();
    }

    @Test
    void patchProjectTracksOmittedVsExplicitNull() {
        PatchProjectRequestDTO dto = objectMapper.readValue(
                "{\"title\":\"New Title\",\"skillIds\":null}",
                PatchProjectRequestDTO.class);

        assertThat(dto.has("title")).isTrue();
        assertThat(dto.getTitle()).isEqualTo("New Title");
        assertThat(dto.has("skillIds")).isTrue();
        assertThat(dto.getSkillIds()).isNull();
        assertThat(dto.has("description")).isFalse();
        assertThat(dto.has("githubUrl")).isFalse();
    }

    @Test
    void developerResponseDtoOmitsPhoneNumberAndSortsSkills() throws Exception {
        Developer developer = new Developer("Asha Rao", "asha@example.com", "+919876543210");
        developer.setDeveloperId(10L);
        developer.setBio("Backend developer");
        developer.setYearsOfExperience(3.0);
        developer.setGitHubURL("https://github.com/asha");
        developer.setLinkedInURL("https://linkedin.com/in/asha");
        developer.setSkills(List.of(new Skill("Spring Boot", "Framework"), new Skill("Java", "Language")));
        developer.setProjectsOwned(List.of(new Project()));

        DeveloperResponseDTO response = DeveloperResponseDTO.from(developer);
        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(response));

        assertThat(json.get("id").asLong()).isEqualTo(10L);
        assertThat(json.get("name").asString()).isEqualTo("Asha Rao");
        assertThat(json.get("linkedinUrl").asString()).isEqualTo("https://linkedin.com/in/asha");
        assertThat(json.get("activeProjectCount").asInt()).isEqualTo(1);
        assertThat(json.has("phoneNumber")).isFalse();
        assertThat(response.getSkills()).containsExactly("Java", "Spring Boot");
    }

    @Test
    void projectResponseDtoUsesBoundedOwnerSummaryAndSortsTechStack() throws Exception {
        Developer owner = new Developer("Asha Rao", "asha@example.com", "+919876543210");
        owner.setDeveloperId(5L);

        Project project = new Project();
        project.setProjectId(20L);
        project.setProjectTitle("DevConnect");
        project.setDescription("Find collaborators");
        project.setGithubUrl("https://github.com/example/devconnect");
        project.setOwner(owner);
        project.setTechStack(List.of(new Skill("PostgreSQL", "Database"), new Skill("Docker", "DevOps")));
        project.setCreatedAt(LocalDateTime.of(2026, 12, 17, 12, 0));

        ProjectResponseDTO response = ProjectResponseDTO.from(project);
        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(response));

        assertThat(json.get("id").asLong()).isEqualTo(20L);
        assertThat(json.get("title").asString()).isEqualTo("DevConnect");
        assertThat(json.get("techStack").get(0).asString()).isEqualTo("Docker");
        assertThat(json.get("techStack").get(1).asString()).isEqualTo("PostgreSQL");
        assertThat(json.get("owner").size()).isEqualTo(2);
        assertThat(json.get("owner").get("id").asLong()).isEqualTo(5L);
        assertThat(json.get("owner").get("name").asString()).isEqualTo("Asha Rao");
        assertThat(json.has("members")).isFalse();
    }
}
