package com.psyra.service;

import com.psyra.dto.MusicRecommendationDto;
import com.psyra.entity.Assessment;
import com.psyra.entity.EmotionCategory;
import com.psyra.repository.AssessmentRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Provides curated, mood-aware external music playlist recommendations (Spotify and YouTube links).
 */
@Service
public class MusicService {

    private static final List<MusicTrackTemplate> CATALOG = List.of(
        new MusicTrackTemplate(
            "happy-1",
            "Morning Sunshine & Good Vibes",
            "Upbeat Acoustic & Feel-Good Pop",
            "HAPPY_UPLIFTING",
            "Happy and Uplifting",
            "Bright, warm rhythms to celebrate your positive momentum and lift the room.",
            "https://open.spotify.com/search/happy%20uplifting%20feel%20good%20playlist",
            "https://www.youtube.com/results?search_query=uplifting+feel+good+acoustic+playlist"
        ),
        new MusicTrackTemplate(
            "happy-2",
            "Golden Hour Indie Breeze",
            "Warm Indie & Soul",
            "HAPPY_UPLIFTING",
            "Happy and Uplifting",
            "Breezy, cheerful melodies ideal for creative expression or a sunny walk.",
            "https://open.spotify.com/search/golden%20hour%20happy%20indie%20vibes",
            "https://www.youtube.com/results?search_query=happy+indie+good+mood+mix"
        ),
        new MusicTrackTemplate(
            "relax-1",
            "Soft Tea & Warm Rain",
            "Ambient Lo-Fi & Gentle Piano",
            "RELAXING",
            "Relaxing",
            "Unwind at your own pace with mellow lo-fi textures and soothing acoustic tones.",
            "https://open.spotify.com/search/relaxing%20chill%20lofi%20warm%20tea",
            "https://www.youtube.com/results?search_query=relaxing+lofi+rain+gentle+piano+mix"
        ),
        new MusicTrackTemplate(
            "relax-2",
            "Evening Horizon Soundscapes",
            "Calm Instrumental",
            "RELAXING",
            "Relaxing",
            "Slow-moving harmonic pads to help your mind settle gently after a busy day.",
            "https://open.spotify.com/search/peaceful%20instrumental%20evening%20relaxation",
            "https://www.youtube.com/results?search_query=peaceful+calm+instrumental+music+relaxation"
        ),
        new MusicTrackTemplate(
            "stress-1",
            "Deep Breath & Ocean Tides",
            "Guided Calm & Nature Acoustics",
            "STRESS_RELIEF",
            "Stress Relief",
            "Steady, unhurried tempos paired with soft nature ambience to ease tension.",
            "https://open.spotify.com/search/stress%20relief%20calming%20nature%20music",
            "https://www.youtube.com/results?search_query=calming+stress+relief+ocean+waves+piano"
        ),
        new MusicTrackTemplate(
            "stress-2",
            "Slow Exhale Meditation",
            "Soft Harp & Warm Drone",
            "STRESS_RELIEF",
            "Stress Relief",
            "Minimalist meditative tones designed to pair well with 4-4-6 breathing exercises.",
            "https://open.spotify.com/search/anxiety%20stress%20relief%20ambient%20calm",
            "https://www.youtube.com/results?search_query=deep+breathing+relaxing+meditation+music"
        ),
        new MusicTrackTemplate(
            "focus-1",
            "Quiet Study & Gentle Clarity",
            "Lofi Beats & Minimal Piano",
            "FOCUS_CONCENTRATION",
            "Focus and Concentration",
            "Distraction-free instrumental beats to support gentle organization and clear thinking.",
            "https://open.spotify.com/search/deep%20focus%20study%20lofi%20instrumental",
            "https://www.youtube.com/results?search_query=lofi+hip+hop+beats+to+study+and+focus"
        ),
        new MusicTrackTemplate(
            "focus-2",
            "Warm Library Acoustics",
            "Classical & Modern Cello",
            "FOCUS_CONCENTRATION",
            "Focus and Concentration",
            "Warm acoustic strings that create a calm, steady anchor while you work or journal.",
            "https://open.spotify.com/search/warm%20acoustic%20focus%20classical%20study",
            "https://www.youtube.com/results?search_query=warm+cello+piano+focus+reading+music"
        ),
        new MusicTrackTemplate(
            "comfort-1",
            "Warm Blanket Lullabies",
            "Soft Felt Piano",
            "COMFORT_PEACEFUL",
            "Comfort and Peaceful Music",
            "Tender, gentle piano notes that offer quiet companionship on softer or heavier days.",
            "https://open.spotify.com/search/soft%20felt%20piano%20comforting%20peaceful",
            "https://www.youtube.com/results?search_query=soft+felt+piano+comforting+peaceful+music"
        ),
        new MusicTrackTemplate(
            "comfort-2",
            "Starlight Acoustic Comfort",
            "Gentle Guitar & Warm Strings",
            "COMFORT_PEACEFUL",
            "Comfort and Peaceful Music",
            "Unhurried acoustic melodies that hold space quietly without demanding anything from you.",
            "https://open.spotify.com/search/comforting%20peaceful%20acoustic%20guitar",
            "https://www.youtube.com/results?search_query=peaceful+acoustic+guitar+comfort+music"
        )
    );

    private final AssessmentRepository assessmentRepository;
    private final AssessmentScoringService scoringService;

    public MusicService(AssessmentRepository assessmentRepository, AssessmentScoringService scoringService) {
        this.assessmentRepository = assessmentRepository;
        this.scoringService = scoringService;
    }

    public MusicPayload getRecommendations(String userId, String categoryFilter) {
        EmotionCategory latestEmotion = assessmentRepository.findTopByUserIdOrderByCreatedAtDesc(userId)
            .map(Assessment::getEmotionCategory)
            .orElse(null);

        String recommendedCategory = latestEmotion != null
            ? scoringService.getGuidance(latestEmotion).recommendedMusicCategory()
            : "RELAXING";

        List<MusicRecommendationDto> items = CATALOG.stream()
            .filter(t -> categoryFilter == null || categoryFilter.isBlank() || "ALL".equalsIgnoreCase(categoryFilter)
                || t.category().equalsIgnoreCase(categoryFilter.trim()))
            .map(t -> new MusicRecommendationDto(
                t.id(),
                t.title(),
                t.subtitle(),
                t.category(),
                t.categoryLabel(),
                t.description(),
                t.spotifyUrl(),
                t.youtubeUrl(),
                t.category().equals(recommendedCategory)
            ))
            .toList();

        return new MusicPayload(latestEmotion, recommendedCategory, items);
    }

    public record MusicPayload(
        EmotionCategory latestEmotion,
        String recommendedCategory,
        List<MusicRecommendationDto> recommendations
    ) {}

    private record MusicTrackTemplate(
        String id,
        String title,
        String subtitle,
        String category,
        String categoryLabel,
        String description,
        String spotifyUrl,
        String youtubeUrl
    ) {}
}
