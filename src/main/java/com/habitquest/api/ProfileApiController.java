package com.habitquest.api;

import com.habitquest.api.dto.AchievementDto;
import com.habitquest.api.dto.ProfileDto;
import com.habitquest.service.AchievementService;
import com.habitquest.service.ProfileService;
import com.habitquest.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ProfileApiController {

    private final ProfileService profileService;
    private final AchievementService achievementService;
    private final UserService userService;

    @GetMapping("/profile")
    public ProfileDto profile(Principal principal) {
        return profileService.profile(principal.getName());
    }

    @GetMapping("/achievements")
    public List<AchievementDto> achievements(Principal principal) {
        return achievementService.listFor(userService.getByUsername(principal.getName()));
    }
}
