package vn.edu.ptit.npoj.web.admin;

import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;
import vn.edu.ptit.npoj.application.leaderboard.LeaderboardService;
import vn.edu.ptit.npoj.domain.leaderboard.LeaderboardModels.*;

/** The entire namespace is protected by hasRole(ADMIN) in SecurityConfiguration. */
@RestController
@RequestMapping("/api/v1/admin/leaderboards")
public class AdminLeaderboardController {
    private final LeaderboardService service;
    public AdminLeaderboardController(LeaderboardService service) { this.service = service; }
    @GetMapping("/practice")
    Page<PracticeRow> practice(@RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        return service.practice(keyword, page, size);
    }
    @GetMapping("/practice/users/{userId}")
    PracticeDetail practiceUser(@PathVariable UUID userId, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) { return service.practiceUser(userId, page, size); }
    @GetMapping("/contests")
    List<ContestSummary> contests() { return service.contests(); }
    @GetMapping("/contests/{contestId}")
    ContestBoard contest(@PathVariable UUID contestId, @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        return service.contest(contestId, keyword, page, size);
    }
}
