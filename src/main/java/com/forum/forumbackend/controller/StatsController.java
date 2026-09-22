package com.forum.forumbackend.controller;

import com.forum.forumbackend.common.result.ApiResult;
import com.forum.forumbackend.dto.RankingItem;
import com.forum.forumbackend.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {
    private final StatsService statsService;

    @GetMapping("/ranking")
    public ApiResult<List<RankingItem>> ranking(
            @RequestParam(defaultValue = "site") String scope,
            @RequestParam(defaultValue = "all") String window,
            @RequestParam(defaultValue = "heat") String dimension,
            @RequestParam(defaultValue = "20") int limit) {
        return ApiResult.ok(statsService.ranking(scope, window, dimension, limit));
    }
}
