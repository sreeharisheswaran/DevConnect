package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public List<ProjectResponseDTO> getAll() {
        return projectService.getAllProjects();
    }

    @GetMapping("/{id}")
    public ProjectResponseDTO getById(@PathVariable Long id) {
        return projectService.getProjectById(id);
    }

    @GetMapping("/search")
    public List<ProjectResponseDTO> searchBySkill(@RequestParam String skill) {
        return projectService.getProjectsBySkill(skill);
    }

    @GetMapping("/developers/{developerId}")
    public List<ProjectResponseDTO> getByDeveloper(@PathVariable Long developerId) {
        return projectService.getProjectsByDeveloperId(developerId);
    }

    @PostMapping
    public ResponseEntity<ProjectResponseDTO> create(@Valid @RequestBody CreateProjectRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projectService.createProject(request));
    }

    @PutMapping("/{id}")
    public ProjectResponseDTO replace(@PathVariable Long id,
            @Valid @RequestBody UpdateProjectRequestDTO request) {
        return projectService.replaceProject(id, request);
    }

    @PatchMapping("/{id}")
    public ProjectResponseDTO update(@PathVariable Long id, @RequestBody PatchProjectRequestDTO request) {
        return projectService.updateProject(id, request);
    }
}
