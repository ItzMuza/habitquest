package com.habitquest.controller;

import com.habitquest.service.HabitService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final HabitService habitService;

    @GetMapping("/")
    public String home() {
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model) {
        model.addAttribute("d", habitService.dashboard(principal.getName()));
        return "dashboard";
    }

    // Pages that come in the next parts of the project
    @GetMapping({"/library", "/arena", "/feed", "/profile"})
    public String comingSoon() {
        return "coming-soon";
    }
}
