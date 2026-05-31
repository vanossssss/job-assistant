package com.jobassistant.repository;

import com.jobassistant.entity.SavedVacancy;
import com.jobassistant.entity.User;
import com.jobassistant.entity.VacancyStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SavedVacancyRepository extends JpaRepository<SavedVacancy, Long> {

    List<SavedVacancy> findByUserOrderBySavedAtDesc(User user);

    List<SavedVacancy> findByUserAndStatusOrderBySavedAtDesc(User user, VacancyStatus status);

    Optional<SavedVacancy> findByIdAndUser(Long id, User user);

    Optional<SavedVacancy> findByUserAndSourceUrl(User user, String sourceUrl);
}
