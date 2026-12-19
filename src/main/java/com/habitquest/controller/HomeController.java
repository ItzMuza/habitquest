package com.habitquest.controller;

import com.habitquest.model.AppUser;
import com.habitquest.service.HabitService;
import com.habitquest.service.LibraryService;
import com.habitquest.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final HabitService habitService;
    private final LibraryService libraryService;
    private final UserService userService;

    @GetMapping("/")
    public String home() {
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model) {
        AppUser user = userService.getByUsername(principal.getName());
        model.addAttribute("d", habitService.dashboard(principal.getName()));
        model.addAttribute("reading", libraryService.summary(user));
        return "dashboard";
    }

    // Pages that come in the next parts of the project
    @GetMapping({"/arena", "/feed", "/profile"})
    public String comingSoon() {
        return "coming-soon";
    }
}
