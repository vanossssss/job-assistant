package com.jobassistant.controller;

import com.jobassistant.dto.request.CandidateProfileRequest;
import com.jobassistant.dto.WorkFormat;
import com.jobassistant.entity.CandidateProfile;
import com.jobassistant.entity.User;
import com.jobassistant.service.CandidateProfileService;
import com.jobassistant.utils.AuthUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequiredArgsConstructor
@RequestMapping("/profile")
public class CandidateProfileController {

    private final CandidateProfileService candidateProfileService;
    private final AuthUtils authUtils;

    @GetMapping
    public String viewProfile(Model model) {
        User currentUser = authUtils.getCurrentUser();
        CandidateProfile profile = candidateProfileService.getOrCreateProfile(currentUser);

        model.addAttribute("user", currentUser);
        model.addAttribute("profile", candidateProfileService.toRequest(profile));
        model.addAttribute("workFormats", WorkFormat.values());

        return "profile";
    }

    @PostMapping
    public String saveProfile(@ModelAttribute("profile") CandidateProfileRequest request) {
        User currentUser = authUtils.getCurrentUser();

        candidateProfileService.updateProfile(currentUser, request);

        return "redirect:/profile?success";
    }
}
