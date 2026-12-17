package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.DeveloperSummaryDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProjectController.class)
class ProjectControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

    @Test
    void createReturns201AndBoundedOwnerSummary() throws Exception {
        when(projectService.createProject(any(CreateProjectRequestDTO.class)))
                .thenReturn(sampleProject(10L, "DevConnect"));

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "DevConnect",
                                  "description": "Find collaborators",
                                  "githubUrl": "https://github.com/example/devconnect",
                                  "skillIds": [1, 2],
                                  "ownerId": 1
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.owner.id").value(1))
                .andExpect(jsonPath("$.owner.name").value("Asha Rao"));
    }

    @Test
    void createReturns400OnMissingRequiredFieldsAnd404OnUnknownOwner() throws Exception {
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "",
                                  "description": ""
                                }
                                """))
                .andExpect(status().isBadRequest());

        when(projectService.createProject(any(CreateProjectRequestDTO.class)))
                .thenThrow(new ResourceNotFoundException("Developer", "id", 999L));

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "DevConnect",
                                  "description": "Find collaborators",
                                  "ownerId": 999
                                }
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void listGetSearchAndByDeveloperEndpointsReturnExpectedStatuses() throws Exception {
        when(projectService.getAllProjects()).thenReturn(List.of());
        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        when(projectService.getProjectById(10L)).thenReturn(sampleProject(10L, "DevConnect"));
        mockMvc.perform(get("/api/v1/projects/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));

        when(projectService.getProjectById(999L)).thenThrow(new ResourceNotFoundException("Project", "id", 999L));
        mockMvc.perform(get("/api/v1/projects/999"))
                .andExpect(status().isNotFound());

        when(projectService.getProjectsBySkill("java")).thenReturn(List.of(sampleProject(10L, "DevConnect")));
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));

        when(projectService.getProjectsByDeveloperId(1L)).thenReturn(List.of(sampleProject(10L, "DevConnect")));
        mockMvc.perform(get("/api/v1/projects/developers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));

        when(projectService.getProjectsByDeveloperId(999L))
                .thenThrow(new ResourceNotFoundException("Developer", "id", 999L));
        mockMvc.perform(get("/api/v1/projects/developers/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void replaceAndPatchIgnoreOwnerIdAndTrackExplicitNull() throws Exception {
        when(projectService.replaceProject(eq(10L), any(UpdateProjectRequestDTO.class)))
                .thenReturn(sampleProject(10L, "Replaced Title"));

        mockMvc.perform(put("/api/v1/projects/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Replaced Title",
                                  "description": "Updated description",
                                  "ownerId": 999
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Replaced Title"));

        when(projectService.updateProject(eq(10L), any(PatchProjectRequestDTO.class)))
                .thenReturn(sampleProject(10L, "DevConnect 2"));

        mockMvc.perform(patch("/api/v1/projects/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "DevConnect 2",
                                  "githubUrl": null
                                }
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<PatchProjectRequestDTO> captor = ArgumentCaptor.forClass(PatchProjectRequestDTO.class);
        verify(projectService).updateProject(eq(10L), captor.capture());
        PatchProjectRequestDTO captured = captor.getValue();
        assertThat(captured.has("title")).isTrue();
        assertThat(captured.getTitle()).isEqualTo("DevConnect 2");
        assertThat(captured.has("githubUrl")).isTrue();
        assertThat(captured.getGithubUrl()).isNull();
        assertThat(captured.has("description")).isFalse();
    }

    private ProjectResponseDTO sampleProject(Long id, String title) {
        return new ProjectResponseDTO(
                id,
                title,
                "Find collaborators",
                "https://github.com/example/devconnect",
                List.of("Java", "Spring Boot"),
                new DeveloperSummaryDTO(1L, "Asha Rao"),
                LocalDateTime.of(2026, 12, 17, 12, 0));
    }
}
