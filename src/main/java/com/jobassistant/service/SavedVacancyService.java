package com.jobassistant.service;

import com.jobassistant.dto.request.SaveVacancyRequest;
import com.jobassistant.dto.request.UpdateSavedVacancyRequest;
import com.jobassistant.dto.result.JobSearchResult;
import com.jobassistant.dto.result.MatchResult;
import com.jobassistant.dto.result.SavedVacancyResponse;
import com.jobassistant.entity.SavedVacancy;
import com.jobassistant.entity.User;
import com.jobassistant.entity.VacancyStatus;
import com.jobassistant.repository.SavedVacancyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SavedVacancyService {

    private final SavedVacancyRepository savedVacancyRepository;

    @Transactional
    public SavedVacancyResponse save(User user, SaveVacancyRequest request) {
        if (request == null || request.vacancy() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Вакансия не передана");
        }

        JobSearchResult source = request.vacancy();

        if (source.sourceUrl() == null || source.sourceUrl().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "У вакансии отсутствует ссылка");
        }

        SavedVacancy vacancy = savedVacancyRepository
                .findByUserAndSourceUrl(user, source.sourceUrl())
                .orElseGet(() -> {
                    SavedVacancy created = new SavedVacancy();
                    created.setUser(user);
                    created.setSourceUrl(source.sourceUrl());
                    created.setStatus(VacancyStatus.SAVED);
                    return created;
                });

        fillVacancy(vacancy, source, request.match());

        SavedVacancy saved = savedVacancyRepository.save(vacancy);

        return SavedVacancyResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<SavedVacancyResponse> findAll(User user, VacancyStatus status) {
        List<SavedVacancy> vacancies = status == null
                ? savedVacancyRepository.findByUserOrderBySavedAtDesc(user)
                : savedVacancyRepository.findByUserAndStatusOrderBySavedAtDesc(user, status);

        return vacancies.stream()
                .map(SavedVacancyResponse::from)
                .toList();
    }

    @Transactional
    public SavedVacancyResponse update(User user, Long id, UpdateSavedVacancyRequest request) {
        SavedVacancy vacancy = savedVacancyRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Вакансия не найдена"));

        if (request.status() != null) {
            vacancy.setStatus(request.status());
        }

        vacancy.setNotes(request.notes());
        vacancy.setNextActionAt(request.nextActionAt());

        return SavedVacancyResponse.from(vacancy);
    }

    @Transactional
    public void delete(User user, Long id) {
        SavedVacancy vacancy = savedVacancyRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Вакансия не найдена"));

        savedVacancyRepository.delete(vacancy);
    }

    private void fillVacancy(SavedVacancy target, JobSearchResult source, MatchResult match) {
        target.setExternalId(source.externalId());
        target.setSource(source.source());
        target.setSourceUrl(source.sourceUrl());
        target.setPosition(source.position());
        target.setCompanyName(source.companyName());
        target.setLocation(source.location());
        target.setRemote(source.remote());
        target.setWorkFormat(source.workFormat());
        target.setSalaryFrom(source.salaryFrom());
        target.setSalaryTo(source.salaryTo());
        target.setCurrency(source.currency());
        target.setSalaryGross(source.salaryGross());
        target.setExperience(source.experience());
        target.setEmployment(source.employment());
        target.setSchedule(source.schedule());
        target.setRequirements(source.requirements());
        target.setResponsibilities(source.responsibilities());
        target.setDescription(source.description());

        replaceList(target.getSkills(), source.skills());

        if (match != null) {
            target.setMatchScore(BigDecimal.valueOf(match.score()));
            target.setMatchCategory(match.category());
        }
    }

    private void replaceList(List<String> target, List<String> source) {
        target.clear();

        if (source == null || source.isEmpty()) {
            return;
        }

        target.addAll(new ArrayList<>(source));
    }
}
