package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.Impl.ProjectServiceImpl;
import com.devconnect.DevConnect.service.Impl.SkillResolver;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceImplTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private DeveloperRepository developerRepository;

    @Mock
    private SkillRepository skillRepository;

    private ProjectServiceImpl projectService;

    private Developer owner;
    private Skill javaSkill;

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
        projectService = new ProjectServiceImpl(projectRepository, developerRepository, skillResolver, validator);

        owner = new Developer("Asha Rao", "asha@example.com", "+919876543210");
        owner.setDeveloperId(1L);

        javaSkill = new Skill("Java", "Language");
        javaSkill.setId(1L);
    }

    @Test
    void createProjectResolvesOwnerAndSkillsAndRegistersOwnerMember() {
        CreateProjectRequestDTO request = new CreateProjectRequestDTO();
        request.setTitle("DevConnect");
        request.setDescription("Find collaborators");
        request.setGithubUrl("https://github.com/example/devconnect");
        request.setOwnerId(1L);
        request.setSkillIds(List.of(1L));

        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(skillRepository.findAllById(Set.of(1L))).thenReturn(List.of(javaSkill));
        when(projectRepository.save(any(Project.class))).thenAnswer(invocation -> {
            Project saved = invocation.getArgument(0);
            saved.setProjectId(10L);
            saved.setCreatedAt(LocalDateTime.now());
            assertThat(saved.getMembers()).hasSize(1);
            assertThat(saved.getMembers().get(0).getRole()).isEqualTo(ProjectMemberRole.OWNER);
            assertThat(saved.getMembers().get(0).getDeveloper()).isSameAs(owner);
            return saved;
        });

        ProjectResponseDTO response = projectService.createProject(request);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.title()).isEqualTo("DevConnect");
        assertThat(response.techStack()).containsExactly("Java");
        assertThat(response.owner().id()).isEqualTo(1L);
        assertThat(response.owner().name()).isEqualTo("Asha Rao");
    }

    @Test
    void createProjectThrowsNotFoundWhenOwnerMissing() {
        CreateProjectRequestDTO request = new CreateProjectRequestDTO();
        request.setTitle("DevConnect");
        request.setDescription("Find collaborators");
        request.setOwnerId(999L);

        when(developerRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.createProject(request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void replaceProjectPreservesOwnerAndClearsOmittedOptionalFields() {
        Project existing = existingProject(10L);
        existing.setGithubUrl("https://github.com/old");
        existing.setTechStack(List.of(javaSkill));

        UpdateProjectRequestDTO request = new UpdateProjectRequestDTO();
        request.setTitle("DevConnect Replaced");
        request.setDescription("New description");

        when(projectRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(projectRepository.saveAndFlush(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectResponseDTO response = projectService.replaceProject(10L, request);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.title()).isEqualTo("DevConnect Replaced");
        assertThat(response.githubUrl()).isNull();
        assertThat(response.techStack()).isEmpty();
        assertThat(response.owner().id()).isEqualTo(1L);
    }

    @Test
    void patchProjectUpdatesSuppliedFieldsAndExplicitNullClearsOptional() {
        Project existing = existingProject(10L);
        existing.setGithubUrl("https://github.com/example/devconnect");
        existing.setTechStack(List.of(javaSkill));

        PatchProjectRequestDTO patch = new PatchProjectRequestDTO();
        patch.setTitle("DevConnect 2");
        patch.setGithubUrl(null);
        patch.setSkillIds(null);

        when(projectRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(projectRepository.saveAndFlush(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectResponseDTO response = projectService.updateProject(10L, patch);

        assertThat(response.title()).isEqualTo("DevConnect 2");
        assertThat(response.description()).isEqualTo("Find collaborators");
        assertThat(response.githubUrl()).isNull();
        assertThat(response.techStack()).isEmpty();
    }

    @Test
    void patchProjectRejectsExplicitNullOnRequiredFields() {
        Project existing = existingProject(10L);
        PatchProjectRequestDTO patch = new PatchProjectRequestDTO();
        patch.setTitle(null);

        when(projectRepository.findById(10L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> projectService.updateProject(10L, patch))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void getProjectsByDeveloperIdChecksDeveloperExists() {
        when(developerRepository.existsById(999L)).thenReturn(false);

        assertThatThrownBy(() -> projectService.getProjectsByDeveloperId(999L))
                .isInstanceOf(ResourceNotFoundException.class);

        when(developerRepository.existsById(1L)).thenReturn(true);
        when(projectRepository.findByDeveloper(1L)).thenReturn(List.of(existingProject(10L)));

        assertThat(projectService.getProjectsByDeveloperId(1L)).hasSize(1);
    }

    private Project existingProject(Long id) {
        Project project = new Project();
        project.setProjectId(id);
        project.setProjectTitle("DevConnect");
        project.setDescription("Find collaborators");
        project.setOwner(owner);
        project.setCreatedAt(LocalDateTime.now());
        return project;
    }
}
