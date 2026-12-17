package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.Impl.DeveloperServiceImpl;
import com.devconnect.DevConnect.service.Impl.SkillResolver;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeveloperServiceImplTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @Mock
    private DeveloperRepository developerRepository;

    @Mock
    private SkillRepository skillRepository;

    private DeveloperServiceImpl developerService;

    private Skill javaSkill;
    private Skill springSkill;

    @BeforeAll
    static void initValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        if (validatorFactory != null) {
            validatorFactory.close();
        }
    }

    @BeforeEach
    void setUp() {
        SkillResolver skillResolver = new SkillResolver(skillRepository);
        developerService = new DeveloperServiceImpl(developerRepository, skillResolver, validator);

        javaSkill = new Skill("Java", "Language");
        javaSkill.setId(1L);
        springSkill = new Skill("Spring Boot", "Framework");
        springSkill.setId(2L);
    }

    @Test
    void createDeveloperPersistsAndMapsDto() {
        CreateDeveloperRequestDTO request = new CreateDeveloperRequestDTO();
        request.setName("Asha Rao");
        request.setEmail("asha@example.com");
        request.setPhoneNumber("+919876543210");
        request.setBio("Backend developer");
        request.setYearsOfExperience(3.0);
        request.setGithubUrl("https://github.com/asha");
        request.setLinkedInUrl("https://linkedin.com/in/asha");
        request.setSkillIds(List.of(1L, 2L, 1L));

        when(developerRepository.existsByEmailOrPhoneNumber("asha@example.com", "+919876543210"))
                .thenReturn(false);
        when(skillRepository.findAllById(Set.of(1L, 2L)))
                .thenReturn(List.of(springSkill, javaSkill));
        when(developerRepository.save(any(Developer.class))).thenAnswer(invocation -> {
            Developer d = invocation.getArgument(0);
            d.setDeveloperId(1L);
            d.setUpdatedAt(LocalDateTime.now());
            return d;
        });

        DeveloperResponseDTO response = developerService.createDeveloper(request);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getName()).isEqualTo("Asha Rao");
        assertThat(response.getEmail()).isEqualTo("asha@example.com");
        assertThat(response.getLinkedinUrl()).isEqualTo("https://linkedin.com/in/asha");
        assertThat(response.getSkills()).containsExactly("Java", "Spring Boot");
        assertThat(response.getActiveProjectCount()).isZero();
    }

    @Test
    void createDeveloperRejectsDuplicateEmailOrPhoneWithConflict() {
        CreateDeveloperRequestDTO request = new CreateDeveloperRequestDTO();
        request.setName("Asha Rao");
        request.setEmail("asha@example.com");
        request.setPhoneNumber("+919876543210");
        request.setBio("Backend developer");
        request.setYearsOfExperience(3.0);

        when(developerRepository.existsByEmailOrPhoneNumber("asha@example.com", "+919876543210"))
                .thenReturn(true);

        assertThatThrownBy(() -> developerService.createDeveloper(request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void createDeveloperRejectsUnknownSkillIdWithNotFound() {
        CreateDeveloperRequestDTO request = new CreateDeveloperRequestDTO();
        request.setName("Asha Rao");
        request.setEmail("asha@example.com");
        request.setPhoneNumber("+919876543210");
        request.setBio("Backend developer");
        request.setYearsOfExperience(3.0);
        request.setSkillIds(List.of(1L, 999L));

        when(developerRepository.existsByEmailOrPhoneNumber("asha@example.com", "+919876543210"))
                .thenReturn(false);
        when(skillRepository.findAllById(Set.of(1L, 999L)))
                .thenReturn(List.of(javaSkill));

        assertThatThrownBy(() -> developerService.createDeveloper(request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getDeveloperByIdThrowsNotFoundWhenMissing() {
        when(developerRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> developerService.getDeveloperById(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void replaceDeveloperClearsOmittedOptionalFieldsAndChecksConflictsAgainstOthers() {
        Developer existing = existingDeveloper(5L);
        existing.setGitHubURL("https://github.com/old");
        existing.setLinkedInURL("https://linkedin.com/in/old");
        existing.setSkills(List.of(javaSkill));

        UpdateDeveloperRequestDTO request = new UpdateDeveloperRequestDTO();
        request.setName("Asha Updated");
        request.setEmail("asha@example.com");
        request.setPhoneNumber("+919876543210");
        request.setBio("Updated bio");
        request.setYearsOfExperience(5.0);
        // githubUrl, linkedInUrl, skillIds intentionally omitted (null)

        when(developerRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(developerRepository.existsByEmailAndDeveloperIdNot("asha@example.com", 5L)).thenReturn(false);
        when(developerRepository.existsByPhoneNumberAndDeveloperIdNot("+919876543210", 5L)).thenReturn(false);
        when(developerRepository.saveAndFlush(any(Developer.class))).thenAnswer(inv -> inv.getArgument(0));

        DeveloperResponseDTO response = developerService.replaceDeveloper(5L, request);

        assertThat(response.getId()).isEqualTo(5L);
        assertThat(response.getName()).isEqualTo("Asha Updated");
        assertThat(response.getGithubUrl()).isNull();
        assertThat(response.getLinkedinUrl()).isNull();
        assertThat(response.getSkills()).isEmpty();
        assertThat(response.getActiveProjectCount()).isEqualTo(1);
    }

    @Test
    void patchDeveloperUpdatesOnlySuppliedFieldsAndExplicitNullClearsOptional() {
        Developer existing = existingDeveloper(5L);
        existing.setGitHubURL("https://github.com/asha");
        existing.setLinkedInURL("https://linkedin.com/in/asha");
        existing.setSkills(List.of(javaSkill));

        PatchDeveloperRequestDTO patch = new PatchDeveloperRequestDTO();
        patch.setBio("Patched bio");
        patch.setGithubUrl(null); // explicit null clears optional field

        when(developerRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(developerRepository.saveAndFlush(any(Developer.class))).thenAnswer(inv -> inv.getArgument(0));

        DeveloperResponseDTO response = developerService.updateDeveloper(5L, patch);

        assertThat(response.getBio()).isEqualTo("Patched bio");
        assertThat(response.getName()).isEqualTo("Asha Rao");
        assertThat(response.getGithubUrl()).isNull();
        assertThat(response.getLinkedinUrl()).isEqualTo("https://linkedin.com/in/asha");
        assertThat(response.getSkills()).containsExactly("Java");
        assertThat(response.getUpdatedAt()).isNotNull();
    }

    @Test
    void patchDeveloperRejectsExplicitNullOnRequiredField() {
        Developer existing = existingDeveloper(5L);
        PatchDeveloperRequestDTO patch = new PatchDeveloperRequestDTO();
        patch.setName(null);

        when(developerRepository.findById(5L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> developerService.updateDeveloper(5L, patch))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void patchDeveloperRejectsConflictingEmailFromAnotherDeveloper() {
        Developer existing = existingDeveloper(5L);
        PatchDeveloperRequestDTO patch = new PatchDeveloperRequestDTO();
        patch.setEmail("taken@example.com");

        when(developerRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(developerRepository.existsByEmailAndDeveloperIdNot("taken@example.com", 5L)).thenReturn(true);

        assertThatThrownBy(() -> developerService.updateDeveloper(5L, patch))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void searchDevelopersBySkillReturnsMatchesAndEmptyListForNoMatch() {
        Developer dev = existingDeveloper(1L);
        when(developerRepository.findBySkillName("java")).thenReturn(List.of(dev));
        when(developerRepository.findBySkillName("cobol")).thenReturn(List.of());

        assertThat(developerService.getDevelopersBySkill("  java  ")).hasSize(1);
        assertThat(developerService.getDevelopersBySkill("cobol")).isEmpty();
    }

    private Developer existingDeveloper(Long id) {
        Developer developer = new Developer("Asha Rao", "asha@example.com", "+919876543210");
        developer.setDeveloperId(id);
        developer.setBio("Backend developer");
        developer.setYearsOfExperience(3.0);
        developer.setProjectsOwned(List.of(new Project()));
        return developer;
    }
}
