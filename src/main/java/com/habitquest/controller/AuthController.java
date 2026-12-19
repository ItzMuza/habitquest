package com.habitquest.controller;

import com.habitquest.dto.RegisterForm;
import com.habitquest.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("registerForm", new RegisterForm());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registerForm") RegisterForm form,
                           BindingResult result) {
        if (!result.hasFieldErrors("username") && userService.usernameTaken(form.getUsername().trim())) {
            result.rejectValue("username", "taken", "This username is already taken");
        }
        if (!result.hasFieldErrors("email") && userService.emailTaken(form.getEmail().trim().toLowerCase())) {
            result.rejectValue("email", "taken", "This email is already registered");
        }
        if (result.hasErrors()) {
            return "register";
        }
        userService.register(form);
        return "redirect:/login?registered";
    }
}
