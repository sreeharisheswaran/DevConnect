package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Turns skill IDs from a request into managed Skill entities. */
@Component
public class SkillResolver {

    private final SkillRepository skillRepository;

    public SkillResolver(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    public List<Skill> resolve(List<Long> ids) {
        if (ids == null) {
            return new ArrayList<>();
        }
        if (ids.stream().anyMatch(Objects::isNull)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "skillIds must not contain null");
        }
        Set<Long> unique = new LinkedHashSet<>(ids);
        List<Skill> skills = new ArrayList<>(skillRepository.findAllById(unique));
        if (skills.size() != unique.size()) {
            throw new ResourceNotFoundException("Skill", "ids", unique);
        }
        return skills;
    }
}
