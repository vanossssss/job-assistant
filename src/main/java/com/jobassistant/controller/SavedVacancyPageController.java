package com.jobassistant.controller;

import com.jobassistant.entity.User;
import com.jobassistant.entity.VacancyStatus;
import com.jobassistant.utils.AuthUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class SavedVacancyPageController {

    private final AuthUtils authUtils;

    @GetMapping("/vacancies")
    public String viewVacancies(Model model) {
        User currentUser = authUtils.getCurrentUser();

        model.addAttribute("user", currentUser);
        model.addAttribute("statuses", VacancyStatus.values());

        return "vacancies";
    }
}
