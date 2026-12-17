package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.service.DeveloperService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DeveloperController.class)
class DeveloperControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DeveloperService developerService;

    @Test
    void createReturns201AndResponseDto() throws Exception {
        DeveloperResponseDTO response = sampleDeveloper(1L, "Asha Rao", List.of("Java", "Spring Boot"));
        when(developerService.createDeveloper(any(CreateDeveloperRequestDTO.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Asha Rao",
                                  "email": "asha@example.com",
                                  "phoneNumber": "+919876543210",
                                  "bio": "Backend developer",
                                  "yearsOfExperience": 2,
                                  "skillIds": [1, 2]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Asha Rao"))
                .andExpect(jsonPath("$.skills[0]").value("Java"))
                .andExpect(jsonPath("$.phoneNumber").doesNotExist());
    }

    @Test
    void createReturns400OnInvalidInputAnd409OnDuplicate() throws Exception {
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "email": "not-an-email",
                                  "phoneNumber": "12345",
                                  "bio": "",
                                  "yearsOfExperience": -1
                                }
                                """))
                .andExpect(status().isBadRequest());

        when(developerService.createDeveloper(any(CreateDeveloperRequestDTO.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Email or phone number already in use"));

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Asha Rao",
                                  "email": "asha@example.com",
                                  "phoneNumber": "+919876543210",
                                  "bio": "Backend developer",
                                  "yearsOfExperience": 2
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void listAndGetAndSearchReturnExpectedStatuses() throws Exception {
        when(developerService.getAllDevelopers()).thenReturn(List.of());
        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        when(developerService.getDeveloperById(1L)).thenReturn(sampleDeveloper(1L, "Asha Rao", List.of("Java")));
        mockMvc.perform(get("/api/v1/developers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        when(developerService.getDeveloperById(999L)).thenThrow(new ResourceNotFoundException("Developer", "id", 999L));
        mockMvc.perform(get("/api/v1/developers/999"))
                .andExpect(status().isNotFound());

        when(developerService.getDevelopersBySkill("java")).thenReturn(List.of(sampleDeveloper(1L, "Asha Rao", List.of("Java"))));
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));

        when(developerService.getDevelopersBySkill("cobol")).thenReturn(List.of());
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "cobol"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        mockMvc.perform(get("/api/v1/developers/search"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void replaceAndPatchBindDtosProperly() throws Exception {
        when(developerService.replaceDeveloper(eq(1L), any(UpdateDeveloperRequestDTO.class)))
                .thenReturn(sampleDeveloper(1L, "Asha Updated", List.of("Java")));

        mockMvc.perform(put("/api/v1/developers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Asha Updated",
                                  "email": "asha@example.com",
                                  "phoneNumber": "+919876543210",
                                  "bio": "Backend developer",
                                  "yearsOfExperience": 3,
                                  "skillIds": [1]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Asha Updated"));

        when(developerService.updateDeveloper(eq(1L), any(PatchDeveloperRequestDTO.class)))
                .thenReturn(sampleDeveloper(1L, "Asha Updated", List.of("Java")));

        mockMvc.perform(patch("/api/v1/developers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "bio": "New bio",
                                  "githubUrl": null
                                }
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<PatchDeveloperRequestDTO> captor = ArgumentCaptor.forClass(PatchDeveloperRequestDTO.class);
        verify(developerService).updateDeveloper(eq(1L), captor.capture());
        PatchDeveloperRequestDTO captured = captor.getValue();
        assertThat(captured.has("bio")).isTrue();
        assertThat(captured.getBio()).isEqualTo("New bio");
        assertThat(captured.has("githubUrl")).isTrue();
        assertThat(captured.getGithubUrl()).isNull();
        assertThat(captured.has("name")).isFalse();
    }

    private DeveloperResponseDTO sampleDeveloper(Long id, String name, List<String> skills) {
        DeveloperResponseDTO dto = new DeveloperResponseDTO();
        dto.setId(id);
        dto.setName(name);
        dto.setEmail("asha@example.com");
        dto.setBio("Backend developer");
        dto.setYearsOfExperience(2.0);
        dto.setSkills(skills);
        dto.setActiveProjectCount(0);
        dto.setCreatedAt(LocalDateTime.of(2026, 12, 17, 12, 0));
        dto.setUpdatedAt(LocalDateTime.of(2026, 12, 17, 12, 0));
        return dto;
    }
}
