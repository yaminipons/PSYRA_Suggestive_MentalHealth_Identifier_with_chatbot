package com.psyra.controller;

import com.psyra.service.MusicService;
import com.psyra.service.MusicService.MusicPayload;
import com.psyra.util.SecurityUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint serving mood-aware external music playlist links.
 */
@RestController
@RequestMapping("/api/music")
public class MusicController {

    private final MusicService musicService;

    public MusicController(MusicService musicService) {
        this.musicService = musicService;
    }

    @GetMapping("/recommendations")
    public ResponseEntity<MusicPayload> getRecommendations(
        @RequestParam(name = "category", required = false) String category
    ) {
        String userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(musicService.getRecommendations(userId, category));
    }
}
