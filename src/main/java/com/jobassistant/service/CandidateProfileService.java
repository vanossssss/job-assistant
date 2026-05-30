package com.jobassistant.service;

import com.jobassistant.dto.request.CandidateProfileRequest;
import com.jobassistant.dto.WorkFormat;
import com.jobassistant.entity.CandidateProfile;
import com.jobassistant.entity.User;
import com.jobassistant.repository.CandidateProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CandidateProfileService {

    private final CandidateProfileRepository candidateProfileRepository;

    @Transactional
    public CandidateProfile getOrCreateProfile(User user) {
        return candidateProfileRepository.findByUser(user)
                .orElseGet(() -> {
                    CandidateProfile profile = new CandidateProfile();
                    profile.setUser(user);
                    profile.setPreferredWorkFormat(WorkFormat.UNKNOWN);
                    profile.setRequiredSkills(new ArrayList<>());
                    profile.setOptionalSkills(new ArrayList<>());
                    profile.setExcludedKeywords(new ArrayList<>());
                    return candidateProfileRepository.save(profile);
                });
    }

    @Transactional
    public CandidateProfile updateProfile(User user, CandidateProfileRequest request) {
        CandidateProfile profile = getOrCreateProfile(user);

        profile.setDesiredPosition(request.getDesiredPosition());
        profile.setLevel(request.getLevel());
        profile.setLocation(request.getLocation());
        profile.setPreferredWorkFormat(resolveWorkFormat(request.getPreferredWorkFormat()));
        profile.setExpectedSalary(request.getExpectedSalary());
        profile.setRemoteRequired(request.isRemoteRequired());
        profile.setSalaryRequired(request.isSalaryRequired());

        replaceList(profile.getRequiredSkills(), parseValues(request.getRequiredSkills()));
        replaceList(profile.getOptionalSkills(), parseValues(request.getOptionalSkills()));
        replaceList(profile.getExcludedKeywords(), parseValues(request.getExcludedKeywords()));

        return profile;
    }

    public CandidateProfileRequest toRequest(CandidateProfile profile) {
        CandidateProfileRequest request = new CandidateProfileRequest();

        request.setDesiredPosition(profile.getDesiredPosition());
        request.setLevel(profile.getLevel());
        request.setLocation(profile.getLocation());
        request.setPreferredWorkFormat(resolveWorkFormat(profile.getPreferredWorkFormat()));
        request.setExpectedSalary(profile.getExpectedSalary());
        request.setRemoteRequired(profile.isRemoteRequired());
        request.setSalaryRequired(profile.isSalaryRequired());

        request.setRequiredSkills(String.join(", ", safeList(profile.getRequiredSkills())));
        request.setOptionalSkills(String.join(", ", safeList(profile.getOptionalSkills())));
        request.setExcludedKeywords(String.join(", ", safeList(profile.getExcludedKeywords())));

        return request;
    }

    public boolean isProfileFilled(CandidateProfile profile) {
        return profile.getDesiredPosition() != null
                && !profile.getDesiredPosition().isBlank()
                && profile.getRequiredSkills() != null
                && !profile.getRequiredSkills().isEmpty();
    }

    private List<String> parseValues(String value) {
        if (value == null || value.isBlank()) {
            return new ArrayList<>();
        }

        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(item -> !item.isBlank())
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private void replaceList(List<String> target, List<String> source) {
        target.clear();
        target.addAll(source);
    }

    private List<String> safeList(List<String> values) {
        return values == null ? new ArrayList<>() : values;
    }

    private WorkFormat resolveWorkFormat(WorkFormat workFormat) {
        return workFormat == null ? WorkFormat.UNKNOWN : workFormat;
    }
}