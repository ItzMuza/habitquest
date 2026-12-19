package com.habitquest.service;

import com.habitquest.dto.RegisterForm;
import com.habitquest.model.AppUser;
import com.habitquest.model.Role;
import com.habitquest.repository.UserRepository;
import com.habitquest.util.LevelUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public boolean usernameTaken(String username) {
        return userRepository.existsByUsername(username);
    }

    public boolean emailTaken(String email) {
        return userRepository.existsByEmail(email);
    }

    public AppUser register(RegisterForm form) {
        AppUser user = new AppUser();
        user.setUsername(form.getUsername().trim());
        user.setEmail(form.getEmail().trim().toLowerCase());
        user.setPassword(passwordEncoder.encode(form.getPassword()));
        user.setRole(Role.USER);
        return userRepository.save(user);
    }

    public AppUser getByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("User not found: " + username));
    }

    /** Adds (or removes, if negative) XP and recalculates the level. XP never goes below zero. */
    @Transactional
    public void addXp(Long userId, int delta) {
        AppUser user = userRepository.findById(userId).orElseThrow();
        user.setXp(Math.max(0, user.getXp() + delta));
        user.setLevel(LevelUtil.levelFor(user.getXp()));
        userRepository.save(user);
    }
}
