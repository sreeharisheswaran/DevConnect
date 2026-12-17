package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.service.DeveloperService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/developers")
public class DeveloperController {

    private final DeveloperService developerService;

    public DeveloperController(DeveloperService developerService) {
        this.developerService = developerService;
    }

    @GetMapping
    public List<DeveloperResponseDTO> getAll() {
        return developerService.getAllDevelopers();
    }

    @GetMapping("/{id}")
    public DeveloperResponseDTO getById(@PathVariable Long id) {
        return developerService.getDeveloperById(id);
    }

    @GetMapping("/search")
    public List<DeveloperResponseDTO> searchBySkill(@RequestParam String skill) {
        return developerService.getDevelopersBySkill(skill);
    }

    @PostMapping
    public ResponseEntity<DeveloperResponseDTO> create(@Valid @RequestBody CreateDeveloperRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(developerService.createDeveloper(request));
    }

    @PutMapping("/{id}")
    public DeveloperResponseDTO replace(@PathVariable Long id,
            @Valid @RequestBody UpdateDeveloperRequestDTO request) {
        return developerService.replaceDeveloper(id, request);
    }

    @PatchMapping("/{id}")
    public DeveloperResponseDTO update(@PathVariable Long id, @RequestBody PatchDeveloperRequestDTO request) {
        return developerService.updateDeveloper(id, request);
    }
}
