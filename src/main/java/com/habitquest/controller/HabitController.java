package com.habitquest.controller;

import com.habitquest.dto.HabitForm;
import com.habitquest.model.AppUser;
import com.habitquest.service.HabitService;
import com.habitquest.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.DayOfWeek;
import java.util.Arrays;
import java.util.List;

@Controller
@RequestMapping("/habits")
@RequiredArgsConstructor
public class HabitController {

    private final HabitService habitService;
    private final UserService userService;

    @ModelAttribute("allDays")
    public List<String> allDays() {
        return Arrays.stream(DayOfWeek.values()).map(Enum::name).toList();
    }

    @ModelAttribute("icons")
    public List<String> icons() {
        return List.of("book", "pen", "moon", "droplet", "heart", "sun", "dumbbell", "star");
    }

    @GetMapping
    public String list(Principal principal, Model model) {
        AppUser user = userService.getByUsername(principal.getName());
        model.addAttribute("habits", habitService.listFor(user));
        return "habits";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("habitForm", new HabitForm());
        model.addAttribute("formTitle", "Add a habit");
        model.addAttribute("formAction", "/habits");
        return "habit-form";
    }

    @PostMapping
    public String create(Principal principal,
                         @Valid @ModelAttribute("habitForm") HabitForm form,
                         BindingResult result, Model model) {
        validateDays(form, result);
        if (result.hasErrors()) {
            model.addAttribute("formTitle", "Add a habit");
            model.addAttribute("formAction", "/habits");
            return "habit-form";
        }
        habitService.create(userService.getByUsername(principal.getName()), form);
        return "redirect:/habits";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Principal principal, Model model) {
        AppUser user = userService.getByUsername(principal.getName());
        model.addAttribute("habitForm", habitService.toForm(habitService.getOwned(user, id)));
        model.addAttribute("formTitle", "Edit habit");
        model.addAttribute("formAction", "/habits/" + id);
        return "habit-form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, Principal principal,
                         @Valid @ModelAttribute("habitForm") HabitForm form,
                         BindingResult result, Model model) {
        validateDays(form, result);
        if (result.hasErrors()) {
            model.addAttribute("formTitle", "Edit habit");
            model.addAttribute("formAction", "/habits/" + id);
            return "habit-form";
        }
        habitService.update(userService.getByUsername(principal.getName()), id, form);
        return "redirect:/habits";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, Principal principal) {
        habitService.delete(userService.getByUsername(principal.getName()), id);
        return "redirect:/habits";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Long id, Principal principal) {
        habitService.toggleToday(userService.getByUsername(principal.getName()), id);
        return "redirect:/dashboard";
    }

    private void validateDays(HabitForm form, BindingResult result) {
        if (form.getDays() == null || form.getDays().isEmpty()) {
            result.rejectValue("days", "empty", "Pick at least one day");
        }
    }
}
