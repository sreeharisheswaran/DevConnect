package com.devconnect.DevConnect.dto.developer;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * PATCH contract. Jackson calls a setter only when the property is in the JSON,
 * so "omitted" (leave unchanged) can be told apart from "explicit null".
 */
public class PatchDeveloperRequestDTO {

    private final Set<String> present = new HashSet<>();

    private String name;
    private String email;
    private String phoneNumber;
    private String bio;
    private String githubUrl;
    private String linkedInUrl;
    private Double yearsOfExperience;
    private List<Long> skillIds;

    public boolean has(String field) {
        return present.contains(field);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        present.add("name");
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        present.add("email");
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
        present.add("phoneNumber");
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
        present.add("bio");
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
        present.add("githubUrl");
    }

    public String getLinkedInUrl() {
        return linkedInUrl;
    }

    public void setLinkedInUrl(String linkedInUrl) {
        this.linkedInUrl = linkedInUrl;
        present.add("linkedInUrl");
    }

    public Double getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Double yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
        present.add("yearsOfExperience");
    }

    public List<Long> getSkillIds() {
        return skillIds;
    }

    public void setSkillIds(List<Long> skillIds) {
        this.skillIds = skillIds;
        present.add("skillIds");
    }
}
