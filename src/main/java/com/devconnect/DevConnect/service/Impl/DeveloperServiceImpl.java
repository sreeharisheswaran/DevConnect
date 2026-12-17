package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import jakarta.validation.Validator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillResolver skillResolver;
    private final Validator validator;

    public DeveloperServiceImpl(DeveloperRepository developerRepository,
                                SkillResolver skillResolver,
                                Validator validator) {
        this.developerRepository = developerRepository;
        this.skillResolver = skillResolver;
        this.validator = validator;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll().stream().map(DeveloperResponseDTO::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperById(Long id) {
        return DeveloperResponseDTO.from(find(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        String normalized = skill == null ? "" : skill.trim();
        return developerRepository.findBySkillName(normalized).stream().map(DeveloperResponseDTO::from).toList();
    }

    @Override
    public DeveloperResponseDTO createDeveloper(CreateDeveloperRequestDTO request) {
        if (developerRepository.existsByEmailOrPhoneNumber(request.getEmail(), request.getPhoneNumber())) {
            throw conflict("Email or phone number already in use");
        }
        Developer developer = new Developer();
        apply(developer, request);
        return DeveloperResponseDTO.from(developerRepository.save(developer));
    }

    @Override
    public DeveloperResponseDTO replaceDeveloper(Long id, UpdateDeveloperRequestDTO request) {
        Developer developer = find(id);
        checkEmailFree(request.getEmail(), id);
        checkPhoneFree(request.getPhoneNumber(), id);
        apply(developer, request);
        return save(developer);
    }

    @Override
    public DeveloperResponseDTO updateDeveloper(Long id, PatchDeveloperRequestDTO request) {
        Developer developer = find(id);

        if (request.has("name")) {
            validate("name", request.getName());
            developer.setName(request.getName());
        }
        if (request.has("email")) {
            validate("email", request.getEmail());
            checkEmailFree(request.getEmail(), id);
            developer.setEmail(request.getEmail());
        }
        if (request.has("phoneNumber")) {
            validate("phoneNumber", request.getPhoneNumber());
            checkPhoneFree(request.getPhoneNumber(), id);
            developer.setPhoneNumber(request.getPhoneNumber());
        }
        if (request.has("bio")) {
            validate("bio", request.getBio());
            developer.setBio(request.getBio());
        }
        if (request.has("githubUrl")) {
            validate("githubUrl", request.getGithubUrl());
            developer.setGitHubURL(request.getGithubUrl());
        }
        if (request.has("linkedInUrl")) {
            validate("linkedInUrl", request.getLinkedInUrl());
            developer.setLinkedInURL(request.getLinkedInUrl());
        }
        if (request.has("yearsOfExperience")) {
            validate("yearsOfExperience", request.getYearsOfExperience());
            developer.setYearsOfExperience(request.getYearsOfExperience());
        }
        if (request.has("skillIds")) {
            developer.setSkills(skillResolver.resolve(request.getSkillIds()));
        }
        return save(developer);
    }

    private void apply(Developer developer, CreateDeveloperRequestDTO request) {
        developer.setName(request.getName());
        developer.setEmail(request.getEmail());
        developer.setPhoneNumber(request.getPhoneNumber());
        developer.setBio(request.getBio());
        developer.setGitHubURL(request.getGithubUrl());
        developer.setLinkedInURL(request.getLinkedInUrl());
        developer.setYearsOfExperience(request.getYearsOfExperience());
        developer.setSkills(skillResolver.resolve(request.getSkillIds()));
    }

    private DeveloperResponseDTO save(Developer developer) {
        // Set here too: changing only the skills does not fire @PreUpdate.
        developer.setUpdatedAt(LocalDateTime.now());
        return DeveloperResponseDTO.from(developerRepository.saveAndFlush(developer));
    }

    private Developer find(Long id) {
        return developerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", id));
    }

    /** Applies the create DTO's constraints to a single patched field. */
    private void validate(String field, Object value) {
        var violations = validator.validateValue(CreateDeveloperRequestDTO.class, field, value);
        if (!violations.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    field + ": " + violations.iterator().next().getMessage());
        }
    }

    private void checkEmailFree(String email, Long id) {
        if (developerRepository.existsByEmailAndDeveloperIdNot(email, id)) {
            throw conflict("Email already in use");
        }
    }

    private void checkPhoneFree(String phoneNumber, Long id) {
        if (developerRepository.existsByPhoneNumberAndDeveloperIdNot(phoneNumber, id)) {
            throw conflict("Phone number already in use");
        }
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
