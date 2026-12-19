package com.habitquest.api;

import com.habitquest.api.dto.ApiDtos.DashboardDto;
import com.habitquest.api.dto.ApiDtos.ToggleResult;
import com.habitquest.dto.HabitForm;
import com.habitquest.model.AppUser;
import com.habitquest.service.HabitService;
import com.habitquest.service.ItemService;
import com.habitquest.service.PenaltyService;
import com.habitquest.service.LibraryService;
import com.habitquest.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class HabitApiController {

    private final HabitService habitService;
    private final LibraryService libraryService;
    private final UserService userService;
    private final PenaltyService penaltyService;
    private final ItemService itemService;

    @GetMapping("/dashboard")
    public DashboardDto dashboard(Principal principal) {
        AppUser user = userService.getByUsername(principal.getName());
        penaltyService.settle(user); // take XP for habits missed on days that are over
        return DashboardDto.of(habitService.dashboard(principal.getName()), libraryService.summary(user),
                itemService.summary(user), penaltyService.protectable(user));
    }

    @PostMapping("/habits")
    @ResponseStatus(HttpStatus.CREATED)
    public void create(Principal principal, @Valid @RequestBody HabitForm form) {
        if (form.getDays() == null || form.getDays().isEmpty()) {
            throw new BadRequestException("Pick at least one day");
        }
        habitService.create(userService.getByUsername(principal.getName()), form);
    }

    @DeleteMapping("/habits/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Principal principal) {
        habitService.delete(userService.getByUsername(principal.getName()), id);
    }

    @PostMapping("/habits/{id}/toggle")
    public ToggleResult toggle(@PathVariable Long id, Principal principal) {
        return habitService.toggleToday(userService.getByUsername(principal.getName()), id);
    }
}
