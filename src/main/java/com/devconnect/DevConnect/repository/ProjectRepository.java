package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    @Query("SELECT DISTINCT p FROM Project p JOIN p.techStack s WHERE LOWER(s.name) = LOWER(:skillName)")
    List<Project> findBySkillName(@Param("skillName") String skillName);

    /** Projects the developer owns or is a member of. */
    @Query("SELECT DISTINCT p FROM Project p LEFT JOIN p.members m "
            + "WHERE p.owner.developerId = :developerId OR m.developer.developerId = :developerId")
    List<Project> findByDeveloper(@Param("developerId") Long developerId);
}
