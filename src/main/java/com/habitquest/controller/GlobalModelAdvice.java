package com.habitquest.controller;

import com.habitquest.model.AppUser;
import com.habitquest.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.Principal;

/** Makes the logged-in user available as ${me} on every page (used by the top navigation). */
@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModelAdvice {

    private final UserService userService;

    @ModelAttribute("me")
    public AppUser me(Principal principal) {
        return principal == null ? null : userService.getByUsername(principal.getName());
    }
}
