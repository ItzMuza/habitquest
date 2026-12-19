package com.habitquest.api;

import com.habitquest.api.dto.FeedDtos.*;
import com.habitquest.model.AppUser;
import com.habitquest.service.FeedService;
import com.habitquest.service.LeaderboardService;
import com.habitquest.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

/** Community feed: posts, cheers (likes), comments, sharing a medal or a duel win, weekly leaderboard. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class FeedApiController {

    private final FeedService feedService;
    private final LeaderboardService leaderboardService;
    private final UserService userService;

    private AppUser me(Principal principal) {
        return userService.getByUsername(principal.getName());
    }

    @GetMapping("/feed")
    public FeedDto feed(@RequestParam(defaultValue = "all") String scope,
                        @RequestParam(defaultValue = "0") int page, Principal principal) {
        return feedService.list(me(principal), scope, page);
    }

    @PostMapping("/feed/posts")
    @ResponseStatus(HttpStatus.CREATED)
    public PostDto create(@RequestBody PostForm form, Principal principal) {
        return feedService.create(me(principal), form.text());
    }

    @PostMapping("/feed/share")
    @ResponseStatus(HttpStatus.CREATED)
    public PostDto share(@RequestBody ShareForm form, Principal principal) {
        return feedService.share(me(principal), form);
    }

    @DeleteMapping("/feed/posts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePost(@PathVariable Long id, Principal principal) {
        feedService.deletePost(me(principal), id);
    }

    @PostMapping("/feed/posts/{id}/like")
    public LikeDto like(@PathVariable Long id, Principal principal) {
        return feedService.toggleLike(me(principal), id);
    }

    @GetMapping("/feed/posts/{id}/comments")
    public List<CommentDto> comments(@PathVariable Long id, Principal principal) {
        return feedService.comments(me(principal), id);
    }

    @PostMapping("/feed/posts/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentDto comment(@PathVariable Long id, @RequestBody CommentForm form, Principal principal) {
        return feedService.comment(me(principal), id, form.text());
    }

    @DeleteMapping("/feed/comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(@PathVariable Long id, Principal principal) {
        feedService.deleteComment(me(principal), id);
    }

    @GetMapping("/leaderboard/weekly")
    public LeaderboardDto weekly(Principal principal) {
        return leaderboardService.weekly(me(principal));
    }
}
