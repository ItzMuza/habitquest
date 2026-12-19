package com.habitquest.api;

import com.habitquest.model.Book;
import com.habitquest.model.DropRule;
import com.habitquest.model.DropSource;
import com.habitquest.model.QuizQuestion;
import com.habitquest.repository.BookRepository;
import com.habitquest.repository.DropRuleRepository;
import com.habitquest.repository.QuizQuestionRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Admin only (see SecurityConfig): manage the question pool of a book. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminApiController {

    private final BookRepository bookRepository;
    private final QuizQuestionRepository questionRepository;
    private final DropRuleRepository dropRuleRepository;

    @Getter
    @Setter
    public static class QuestionForm {
        @NotBlank(message = "Enter the question")
        @Size(max = 300, message = "Keep the question under 300 characters")
        private String text;

        /** 2 to 4 answer options. */
        private List<String> options = new ArrayList<>();

        private int correctIndex;
    }

    /** Drop chances of items, in percent. */
    @GetMapping("/drops")
    public List<DropRule> drops() {
        return dropRuleRepository.findAll();
    }

    public record DropForm(int chancePercent) {}

    @PutMapping("/drops/{source}")
    public DropRule setDrop(@PathVariable DropSource source, @RequestBody DropForm form) {
        if (form.chancePercent() < 0 || form.chancePercent() > 100) {
            throw new BadRequestException("The chance must be between 0 and 100");
        }
        DropRule rule = dropRuleRepository.findBySource(source).orElseGet(() -> new DropRule(source, 0));
        rule.setChancePercent(form.chancePercent());
        return dropRuleRepository.save(rule);
    }

    @GetMapping("/books/{bookId}/questions")
    public Map<String, Object> count(@PathVariable Long bookId) {
        return Map.of("bookId", bookId, "questions", questionRepository.countByBookId(bookId));
    }

    @PostMapping("/books/{bookId}/questions")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> add(@PathVariable Long bookId, @Valid @RequestBody QuestionForm form) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new IllegalArgumentException("Book not found"));
        List<String> options = form.getOptions() == null ? List.of()
                : form.getOptions().stream().map(String::trim).filter(s -> !s.isEmpty()).toList();
        if (options.size() < 2 || options.size() > 4) {
            throw new BadRequestException("Give 2 to 4 answer options");
        }
        if (form.getCorrectIndex() < 0 || form.getCorrectIndex() >= options.size()) {
            throw new BadRequestException("The correct answer must be one of the options");
        }
        QuizQuestion q = new QuizQuestion();
        q.setBook(book);
        q.setText(form.getText().trim());
        q.setOptions(new ArrayList<>(options));
        q.setCorrectIndex(form.getCorrectIndex());
        questionRepository.save(q);
        return Map.of("id", q.getId(), "questionsInPool", questionRepository.countByBookId(bookId));
    }

    @DeleteMapping("/questions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        questionRepository.deleteById(id);
    }
}
