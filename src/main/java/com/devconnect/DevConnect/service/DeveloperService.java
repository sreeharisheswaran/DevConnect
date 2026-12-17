package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;

import java.util.List;

public interface DeveloperService {

    List<DeveloperResponseDTO> getAllDevelopers();

    DeveloperResponseDTO getDeveloperById(Long id);

    List<DeveloperResponseDTO> getDevelopersBySkill(String skill);

    DeveloperResponseDTO createDeveloper(CreateDeveloperRequestDTO request);

    DeveloperResponseDTO replaceDeveloper(Long id, UpdateDeveloperRequestDTO request);

    DeveloperResponseDTO updateDeveloper(Long id, PatchDeveloperRequestDTO request);
}
