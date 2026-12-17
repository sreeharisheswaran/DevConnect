package com.devconnect.DevConnect.dto.project;

/** Bounded view of a project owner; avoids nesting the Developer entity. */
public record DeveloperSummaryDTO(Long id, String name) {
}
