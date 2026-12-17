package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.Impl.SkillResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SkillResolverTest {

    @Mock
    private SkillRepository skillRepository;

    private SkillResolver skillResolver;

    @BeforeEach
    void setUp() {
        skillResolver = new SkillResolver(skillRepository);
    }

    @Test
    void resolveReturnsEmptyListWhenIdsNull() {
        assertThat(skillResolver.resolve(null)).isEmpty();
        verifyNoInteractions(skillRepository);
    }

    @Test
    void resolveRejectsNullElementWithBadRequest() {
        assertThatThrownBy(() -> skillResolver.resolve(Arrays.asList(1L, null)))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void resolveDeduplicatesIdsAndThrowsNotFoundForMissingSkill() {
        Skill java = new Skill("Java", "Language");
        java.setId(1L);
        when(skillRepository.findAllById(Set.of(1L))).thenReturn(List.of(java));

        assertThat(skillResolver.resolve(List.of(1L, 1L))).containsExactly(java);

        when(skillRepository.findAllById(Set.of(1L, 999L))).thenReturn(List.of(java));
        assertThatThrownBy(() -> skillResolver.resolve(List.of(1L, 999L)))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
