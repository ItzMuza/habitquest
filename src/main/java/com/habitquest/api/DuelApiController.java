package com.habitquest.api;

import com.habitquest.api.dto.DuelDtos.*;
import com.habitquest.model.AppUser;
import com.habitquest.service.DuelService;
import com.habitquest.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

/** The Duel Arena. All rules live in DuelService. */
@RestController
@RequestMapping("/api/duels")
@RequiredArgsConstructor
public class DuelApiController {

    private final DuelService duelService;
    private final UserService userService;

    private AppUser me(Principal principal) {
        return userService.getByUsername(principal.getName());
    }

    @GetMapping
    public DuelsDto overview(Principal principal) {
        return duelService.overview(me(principal));
    }

    @GetMapping("/rivals")
    public List<PlayerDto> rivals(Principal principal) {
        return duelService.rivals(me(principal));
    }

    @GetMapping("/options")
    public DuelOptionsDto options(Principal principal) {
        return duelService.options(me(principal));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DuelDto challenge(@RequestBody ChallengeRequest request, Principal principal) {
        return duelService.challenge(me(principal), request);
    }

    @GetMapping("/{id}")
    public DuelDto get(@PathVariable Long id, Principal principal) {
        return duelService.get(me(principal), id);
    }

    @PostMapping("/{id}/respond")
    public DuelDto respond(@PathVariable Long id, @RequestBody RespondRequest request, Principal principal) {
        return duelService.respond(me(principal), id, request);
    }

    @PostMapping("/{id}/pick")
    public DuelDto pick(@PathVariable Long id, @RequestBody PickRequest request, Principal principal) {
        return duelService.pick(me(principal), id, request.bookId());
    }

    @GetMapping("/{id}/play")
    public DuelQuizDto start(@PathVariable Long id, Principal principal) {
        return duelService.start(me(principal), id);
    }

    @PostMapping("/{id}/play")
    public DuelPlayResultDto submit(@PathVariable Long id, @RequestBody DuelSubmitRequest request, Principal principal) {
        return duelService.submit(me(principal), id, request.answers());
    }
}
