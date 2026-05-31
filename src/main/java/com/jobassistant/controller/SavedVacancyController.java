package com.jobassistant.controller;

import com.jobassistant.dto.request.SaveVacancyRequest;
import com.jobassistant.dto.request.UpdateSavedVacancyRequest;
import com.jobassistant.dto.result.SavedVacancyResponse;
import com.jobassistant.entity.User;
import com.jobassistant.entity.VacancyStatus;
import com.jobassistant.service.SavedVacancyService;
import com.jobassistant.utils.AuthUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/vacancies")
@RequiredArgsConstructor
public class SavedVacancyController {

    private final SavedVacancyService savedVacancyService;
    private final AuthUtils authUtils;

    @PostMapping
    public SavedVacancyResponse save(@RequestBody SaveVacancyRequest request) {
        User currentUser = authUtils.getCurrentUser();

        return savedVacancyService.save(currentUser, request);
    }

    @GetMapping
    public List<SavedVacancyResponse> findAll(
            @RequestParam(value = "status", required = false) VacancyStatus status
    ) {
        User currentUser = authUtils.getCurrentUser();

        return savedVacancyService.findAll(currentUser, status);
    }

    @PatchMapping("/{id}")
    public SavedVacancyResponse update(
            @PathVariable Long id,
            @RequestBody UpdateSavedVacancyRequest request
    ) {
        User currentUser = authUtils.getCurrentUser();

        return savedVacancyService.update(currentUser, id, request);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        User currentUser = authUtils.getCurrentUser();

        savedVacancyService.delete(currentUser, id);
    }
}
