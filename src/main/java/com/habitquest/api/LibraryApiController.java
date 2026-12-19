package com.habitquest.api;

import com.habitquest.api.dto.ApiDtos.BookCardDto;
import com.habitquest.api.dto.ApiDtos.LibraryDto;
import com.habitquest.api.dto.ApiDtos.LogReadingResult;
import com.habitquest.dto.BookForm;
import com.habitquest.dto.LogReadingForm;
import com.habitquest.model.AppUser;
import com.habitquest.model.UserBook;
import com.habitquest.service.LibraryService;
import com.habitquest.service.LibraryService.LogResult;
import com.habitquest.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/library")
@RequiredArgsConstructor
public class LibraryApiController {

    private final LibraryService libraryService;
    private final UserService userService;

    @GetMapping
    public LibraryDto library(@RequestParam(defaultValue = "all") String status,
                              @RequestParam(required = false) String q,
                              @RequestParam(defaultValue = "1") int page,
                              Principal principal) {
        AppUser user = userService.getByUsername(principal.getName());
        return LibraryDto.of(libraryService.view(user, status, q, page));
    }

    @GetMapping("/{id}")
    public BookCardDto one(@PathVariable Long id, Principal principal) {
        UserBook ub = libraryService.getOwned(userService.getByUsername(principal.getName()), id);
        return BookCardDto.of(ub);
    }

    @PostMapping
    public ResponseEntity<?> add(@Valid @RequestBody BookForm form, Principal principal) {
        AppUser user = userService.getByUsername(principal.getName());
        if (!libraryService.addBook(user, form)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Please check the form",
                    "errors", Map.of("title", "This book is already on your shelf")));
        }
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/{id}/start")
    public void start(@PathVariable Long id, Principal principal) {
        libraryService.startReading(userService.getByUsername(principal.getName()), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long id, Principal principal) {
        libraryService.remove(userService.getByUsername(principal.getName()), id);
    }

    @PostMapping("/{id}/log")
    public LogReadingResult log(@PathVariable Long id, @Valid @RequestBody LogReadingForm form, Principal principal) {
        AppUser user = userService.getByUsername(principal.getName());
        UserBook ub = libraryService.getOwned(user, id);
        if (form.getCurrentPage() > ub.getBook().getTotalPages()) {
            throw new BadRequestException("This book has only " + ub.getBook().getTotalPages() + " pages");
        }
        LogResult result = libraryService.logReading(user, id, form.getMinutes(), form.getCurrentPage());
        return new LogReadingResult(result.message(), result.unlocked());
    }
}
