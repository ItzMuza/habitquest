package com.habitquest.controller;

import com.habitquest.dto.BookForm;
import com.habitquest.dto.LogReadingForm;
import com.habitquest.model.AppUser;
import com.habitquest.model.UserBook;
import com.habitquest.service.LibraryService;
import com.habitquest.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/library")
@RequiredArgsConstructor
public class LibraryController {

    private final LibraryService libraryService;
    private final UserService userService;

    @GetMapping
    public String library(@RequestParam(defaultValue = "all") String status,
                          @RequestParam(required = false) String q,
                          @RequestParam(defaultValue = "1") int page,
                          Principal principal, Model model) {
        AppUser user = userService.getByUsername(principal.getName());
        model.addAttribute("lib", libraryService.view(user, status, q, page));
        model.addAttribute("status", status);
        model.addAttribute("q", q == null ? "" : q);
        return "library";
    }

    // ----- add a book -----

    @GetMapping("/add")
    public String addForm(Model model) {
        model.addAttribute("bookForm", new BookForm());
        return "book-form";
    }

    @PostMapping("/add")
    public String add(@Valid @ModelAttribute("bookForm") BookForm form, BindingResult result,
                      Principal principal, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return "book-form";
        }
        AppUser user = userService.getByUsername(principal.getName());
        if (!libraryService.addBook(user, form)) {
            result.rejectValue("title", "duplicate", "This book is already on your shelf");
            return "book-form";
        }
        redirect.addFlashAttribute("toast", "Added \"" + form.getTitle().trim() + "\" to your shelf.");
        return "redirect:/library";
    }

    // ----- shelf actions -----

    @PostMapping("/{id}/start")
    public String start(@PathVariable Long id, Principal principal) {
        libraryService.startReading(userService.getByUsername(principal.getName()), id);
        return "redirect:/library";
    }

    @PostMapping("/{id}/delete")
    public String remove(@PathVariable Long id, Principal principal) {
        libraryService.remove(userService.getByUsername(principal.getName()), id);
        return "redirect:/library";
    }

    // ----- log reading -----

    @GetMapping("/{id}/log")
    public String logForm(@PathVariable Long id, Principal principal, Model model) {
        UserBook ub = libraryService.getOwned(userService.getByUsername(principal.getName()), id);
        LogReadingForm form = new LogReadingForm();
        form.setCurrentPage(ub.getCurrentPage());
        model.addAttribute("ub", ub);
        model.addAttribute("logForm", form);
        return "log-reading";
    }

    @PostMapping("/{id}/log")
    public String log(@PathVariable Long id, Principal principal,
                      @Valid @ModelAttribute("logForm") LogReadingForm form, BindingResult result,
                      Model model, RedirectAttributes redirect) {
        AppUser user = userService.getByUsername(principal.getName());
        UserBook ub = libraryService.getOwned(user, id);
        if (!result.hasFieldErrors("currentPage") && form.getCurrentPage() != null
                && form.getCurrentPage() > ub.getBook().getTotalPages()) {
            result.rejectValue("currentPage", "max", "This book has only " + ub.getBook().getTotalPages() + " pages");
        }
        if (result.hasErrors()) {
            model.addAttribute("ub", ub);
            return "log-reading";
        }
        String message = libraryService.logReading(user, id, form.getMinutes(), form.getCurrentPage());
        redirect.addFlashAttribute("toast", message);
        return "redirect:/dashboard";
    }
}
