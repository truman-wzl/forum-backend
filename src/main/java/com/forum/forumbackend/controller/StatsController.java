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

/**
 * 榜单统计接口（需 Token）。
 */
@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    /**
     * 榜单查询。
     *
     * @param scope     site（全站，默认）/ mine（我的帖子）
     * @param window    day（近24h）/ week（近7天）/ all（累计，默认）
     * @param dimension heat（默认）/ like / comment
     */
    @GetMapping("/ranking")
    public ApiResult<List<RankingItem>> ranking(
            @RequestParam(defaultValue = "site") String scope,
            @RequestParam(defaultValue = "all") String window,
            @RequestParam(defaultValue = "heat") String dimension,
            @RequestParam(defaultValue = "20") int limit) {
        return ApiResult.ok(statsService.ranking(scope, window, dimension, limit));
    }
}
