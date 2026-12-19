package com.habitquest.api;

import com.habitquest.api.dto.ApiDtos.UserDto;
import com.habitquest.dto.RegisterForm;
import com.habitquest.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.Map;

/** Registration and "who am I". Login and logout are handled by Spring Security (POST /login, /logout). */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthApiController {

    private final UserService userService;

    @GetMapping("/me")
    public UserDto me(Principal principal) {
        return UserDto.of(userService.getByUsername(principal.getName()));
    }

    @PostMapping("/auth/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterForm form) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (userService.usernameTaken(form.getUsername().trim())) {
            errors.put("username", "This username is already taken");
        }
        if (userService.emailTaken(form.getEmail().trim().toLowerCase())) {
            errors.put("email", "This email is already registered");
        }
        if (!errors.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Please check the form", "errors", errors));
        }
        userService.register(form);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
