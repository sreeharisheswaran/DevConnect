package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Developer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DeveloperRepository extends JpaRepository<Developer, Long> {

    boolean existsByEmailOrPhoneNumber(String email, String phoneNumber);

    boolean existsByEmailAndDeveloperIdNot(String email, Long developerId);

    boolean existsByPhoneNumberAndDeveloperIdNot(String phoneNumber, Long developerId);

    @Query("SELECT DISTINCT d FROM Developer d JOIN d.skills s WHERE LOWER(s.name) = LOWER(:skillName)")
    List<Developer> findBySkillName(@Param("skillName") String skillName);
}
