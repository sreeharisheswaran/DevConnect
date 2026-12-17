package com.devconnect.DevConnect;

import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class DevConnectPostgresIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DeveloperRepository developerRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Test
    void fullEndToEndCrudSearchAndRelationshipFlowAgainstPostgres() throws Exception {
        String unique = String.valueOf(System.nanoTime()).substring(0, 10);

        MvcResult ownerRes = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Asha Rao",
                                  "email": "asha%s@example.com",
                                  "phoneNumber": "+91%s",
                                  "bio": "Backend developer",
                                  "yearsOfExperience": 3.5,
                                  "githubUrl": "https://github.com/asha",
                                  "linkedInUrl": "https://linkedin.com/in/asha",
                                  "skillIds": [1, 2]
                                }
                                """.formatted(unique, unique)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.skills.length()").value(2))
                .andExpect(jsonPath("$.phoneNumber").doesNotExist())
                .andReturn();

        long ownerId = objectMapper.readTree(ownerRes.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate email/phone -> 409
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Asha Duplicate",
                                  "email": "asha%s@example.com",
                                  "phoneNumber": "+91%s",
                                  "bio": "Backend developer",
                                  "yearsOfExperience": 2
                                }
                                """.formatted(unique, unique)))
                .andExpect(status().isConflict());

        // PUT omits linkedInUrl -> clears it
        mockMvc.perform(put("/api/v1/developers/" + ownerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Asha Rao",
                                  "email": "asha%s@example.com",
                                  "phoneNumber": "+91%s",
                                  "bio": "Senior backend developer",
                                  "yearsOfExperience": 4,
                                  "githubUrl": "https://github.com/asha",
                                  "skillIds": [1, 2]
                                }
                                """.formatted(unique, unique)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.linkedinUrl").value(nullValue()));

        // PATCH updates bio, explicit null clears githubUrl, other fields preserved
        mockMvc.perform(patch("/api/v1/developers/" + ownerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bio\":\"Patched bio\",\"githubUrl\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Patched bio"))
                .andExpect(jsonPath("$.githubUrl").value(nullValue()))
                .andExpect(jsonPath("$.skills.length()").value(2));

        // Create project owned by ownerId
        MvcResult projRes = mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "DevConnect",
                                  "description": "Collaborator platform",
                                  "githubUrl": "https://github.com/example/devconnect",
                                  "skillIds": [1, 2],
                                  "ownerId": %d
                                }
                                """.formatted(ownerId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.owner.id").value(ownerId))
                .andReturn();

        long projectId = objectMapper.readTree(projRes.getResponse().getContentAsString()).get("id").asLong();

        // Owner activeProjectCount reflects owned project
        mockMvc.perform(get("/api/v1/developers/" + ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeProjectCount").value(1));

        // Projects by developer returns 1 distinct project even though owner is also in project_members
        mockMvc.perform(get("/api/v1/projects/developers/" + ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(projectId));

        // PUT project ignores ownerId and clears omitted optional fields
        mockMvc.perform(put("/api/v1/projects/" + projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "DevConnect Updated",
                                  "description": "Updated description",
                                  "ownerId": 999999
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owner.id").value(ownerId))
                .andExpect(jsonPath("$.githubUrl").value(nullValue()))
                .andExpect(jsonPath("$.techStack.length()").value(0));

        // PATCH project preserves untouched fields and rejects explicit null on required fields
        mockMvc.perform(patch("/api/v1/projects/" + projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"DevConnect 2\",\"skillIds\":[1,2]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("DevConnect 2"))
                .andExpect(jsonPath("$.description").value("Updated description"))
                .andExpect(jsonPath("$.techStack.length()").value(2));

        mockMvc.perform(patch("/api/v1/projects/" + projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/v1/developers/" + ownerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":null}"))
                .andExpect(status().isBadRequest());

        // Skill searches (case-insensitive + nonmatching)
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(ownerId));
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(projectId));
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "cobol"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        // Additional member relationship verification via repository
        Developer contributor = new Developer("Contributor", "contrib" + unique + "@example.com", "+92" + unique);
        contributor.setBio("Frontend");
        contributor.setYearsOfExperience(1.0);
        Developer savedContributor = developerRepository.save(contributor);

        // Developer exists with 0 projects -> 200 []
        mockMvc.perform(get("/api/v1/projects/developers/" + savedContributor.getDeveloperId()))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        transactionTemplate.executeWithoutResult(status -> {
            Project managedProject = projectRepository.findById(projectId).orElseThrow();
            managedProject.addMembers(List.of(new ProjectMember(savedContributor, managedProject, ProjectMemberRole.CONTRIBUTOR)));
            projectRepository.saveAndFlush(managedProject);
        });

        MvcResult contribProjects = mockMvc.perform(get("/api/v1/projects/developers/" + savedContributor.getDeveloperId()))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode contribArray = objectMapper.readTree(contribProjects.getResponse().getContentAsString());
        assertThat(contribArray.size()).isEqualTo(1);
        assertThat(contribArray.get(0).get("id").asLong()).isEqualTo(projectId);

        // Unknown IDs -> 404
        mockMvc.perform(get("/api/v1/developers/999999")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/projects/999999")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/projects/developers/999999")).andExpect(status().isNotFound());
    }
}
