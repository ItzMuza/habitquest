package com.habitquest.api;

import com.habitquest.api.dto.DuelDtos.PlayerDto;
import com.habitquest.api.dto.StreakDuelDtos.*;
import com.habitquest.model.AppUser;
import com.habitquest.service.StreakDuelService;
import com.habitquest.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

/** Streak Duel (bonus mode): the same habit race for 7 days. Rules live in StreakDuelService. */
@RestController
@RequestMapping("/api/streak-duels")
@RequiredArgsConstructor
public class StreakDuelApiController {

    private final StreakDuelService service;
    private final UserService userService;

    private AppUser me(Principal principal) {
        return userService.getByUsername(principal.getName());
    }

    @GetMapping
    public StreakDuelsDto overview(Principal principal) {
        return service.overview(me(principal));
    }

    @GetMapping("/players")
    public List<PlayerDto> players(Principal principal) {
        return service.players(me(principal));
    }

    @GetMapping("/habits")
    public List<HabitOptionDto> habits(Principal principal) {
        return service.habits(me(principal));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StreakDuelDto challenge(@RequestBody StreakChallengeRequest request, Principal principal) {
        return service.challenge(me(principal), request);
    }

    @GetMapping("/{id}")
    public StreakDuelDto get(@PathVariable Long id, Principal principal) {
        return service.get(me(principal), id);
    }

    @PostMapping("/{id}/respond")
    public StreakDuelDto respond(@PathVariable Long id, @RequestBody StreakRespondRequest request, Principal principal) {
        return service.respond(me(principal), id, request);
    }
}
