package com.devconnect.DevConnect.dto.project;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * PATCH contract. Jackson calls a setter only when the property is in the JSON,
 * so "omitted" (leave unchanged) can be told apart from "explicit null".
 */
public class PatchProjectRequestDTO {

    private final Set<String> present = new HashSet<>();

    private String title;
    private String description;
    private String githubUrl;
    private List<Long> skillIds;

    public boolean has(String field) {
        return present.contains(field);
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
        present.add("title");
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        present.add("description");
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
        present.add("githubUrl");
    }

    public List<Long> getSkillIds() {
        return skillIds;
    }

    public void setSkillIds(List<Long> skillIds) {
        this.skillIds = skillIds;
        present.add("skillIds");
    }
}
