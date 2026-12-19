package com.habitquest.api;

import com.habitquest.api.dto.QuizDtos.QuizDto;
import com.habitquest.api.dto.QuizDtos.QuizResultDto;
import com.habitquest.api.dto.QuizDtos.SubmitRequest;
import com.habitquest.service.QuizService;
import com.habitquest.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

/** The quiz that breaks the reading bottle of a finished book and awards a medal. */
@RestController
@RequestMapping("/api/library/{id}/quiz")
@RequiredArgsConstructor
public class QuizApiController {

    private final QuizService quizService;
    private final UserService userService;

    @GetMapping
    public QuizDto start(@PathVariable Long id, Principal principal) {
        return quizService.start(userService.getByUsername(principal.getName()), id);
    }

    @PostMapping
    public QuizResultDto submit(@PathVariable Long id, @RequestBody SubmitRequest request, Principal principal) {
        return quizService.submit(userService.getByUsername(principal.getName()), id, request.answers());
    }
}
