
package com.fitness.aiservice.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fitness.aiservice.model.Activity;
import com.fitness.aiservice.model.Recommendation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class ActivityAiService {

    private final GeminiService geminiService;

    public Recommendation generateRecommendation(Activity activity) {

        String prompt = createPromptForActivity(activity);

        String response = geminiService.getRecommendations(prompt);

        log.info("RESPONSE FROM AI: {}", response);

        return processAiResponse(activity, response);
    }

    public Recommendation processAiResponse(Activity activity, String response) {

        try {
            ObjectMapper mapper = new ObjectMapper();

            JsonNode rootNode = mapper.readTree(response);
            JsonNode steps = rootNode.path("steps");

            String jsonContent = null;

            // Extract generated text from Gemini Interactions API
            for (JsonNode step : steps) {

                if ("model_output".equals(step.path("type").asText())) {

                    for (JsonNode item : step.path("content")) {

                        if ("text".equals(item.path("type").asText())) {
                            jsonContent = item.path("text").asText();
                            break;
                        }
                    }
                }

                if (jsonContent != null) {
                    break;
                }
            }

            if (jsonContent == null || jsonContent.isBlank()) {
                throw new RuntimeException(
                        "No generated text found in Gemini response"
                );
            }

            // Remove Markdown code fences if present
            jsonContent = jsonContent
                    .replaceAll("(?s)^```json\\s*", "")
                    .replaceAll("(?s)```\\s*$", "")
                    .trim();

            JsonNode analysisJson = mapper.readTree(jsonContent);

            JsonNode analysisNode = analysisJson.path("analysis");

            StringBuilder fullAnalysis = new StringBuilder();

            addAnalysisSection(
                    fullAnalysis,
                    analysisNode,
                    "overall",
                    "Overall: "
            );

            addAnalysisSection(
                    fullAnalysis,
                    analysisNode,
                    "pace",
                    "Pace: "
            );

            addAnalysisSection(
                    fullAnalysis,
                    analysisNode,
                    "heartRate",
                    "Heart Rate: "
            );

            addAnalysisSection(
                    fullAnalysis,
                    analysisNode,
                    "caloriesBurned",
                    "Calories: "
            );

            List<String> improvements =
                    extractImprovements(analysisJson.path("improvements"));

            List<String> suggestions =
                    extractSuggestions(analysisJson.path("suggestions"));

            List<String> safety =
                    extractSafety(analysisJson.path("safety"));

            // Create Recommendation object using Lombok Builder
            Recommendation recommendation = Recommendation.builder()
                    .userId(activity.getUserId())
                    .activityId(activity.getId())
                    .type(activity.getType().toString())
                    .recommendation(fullAnalysis.toString())
                    .improvements(improvements)
                    .suggestions(suggestions)
                    .safety(safety)
                    .createdAt(LocalDateTime.now())
                    .build();

            return recommendation;

        } catch (Exception e) {

            log.error("Error processing Gemini AI response", e);
            return createDefaultRecommendation(activity);
        }
    }

    private Recommendation createDefaultRecommendation(Activity activity) {
    	 return Recommendation.builder()
    	            .userId(activity.getUserId())
    	            .activityId(activity.getId())
    	            .type(activity.getType().toString())
    	            .recommendation("Unable to generate detailed analysis")
    	            .improvements(Collections.singletonList(
    	                    "Continue with your current routine"
    	            ))
    	            .suggestions(Collections.singletonList(
    	                    "No workout suggestions available"
    	            ))
    	            .safety(Collections.singletonList(
    	                    "Follow proper safety precautions during exercise"
    	            ))
    	            .createdAt(LocalDateTime.now())
    	            .build();
	}

	// Extract improvements from AI response
    private List<String> extractImprovements(JsonNode improvementsNode) {

        List<String> improvements = new ArrayList<>();

        if (improvementsNode.isArray()) {

            improvementsNode.forEach(improvement -> {

                String area = improvement.path("area").asText();

                String recommendation =
                        improvement.path("recommendation").asText();

                improvements.add(
                        String.format("%s: %s", area, recommendation)
                );
            });
        }

        return improvements.isEmpty()
                ? Collections.singletonList(
                        "No specific improvements provided"
                )
                : improvements;
    }

    // Extract workout suggestions from AI response
    private List<String> extractSuggestions(JsonNode suggestionsNode) {

        List<String> suggestions = new ArrayList<>();

        if (suggestionsNode.isArray()) {

            suggestionsNode.forEach(suggestion -> {

                String workout = suggestion.path("workout").asText();

                String description =
                        suggestion.path("description").asText();

                suggestions.add(
                        String.format("%s: %s", workout, description)
                );
            });
        }

        return suggestions.isEmpty()
                ? Collections.singletonList(
                        "No specific suggestions provided"
                )
                : suggestions;
    }

    // Extract safety points from AI response
    private List<String> extractSafety(JsonNode safetyNode) {

        List<String> safety = new ArrayList<>();

        if (safetyNode.isArray()) {

            safetyNode.forEach(item -> safety.add(item.asText()));
        }

        return safety.isEmpty()
                ? Collections.singletonList(
                        "No specific safety points provided"
                )
                : safety;
    }

    // Build complete activity analysis
    private void addAnalysisSection(
            StringBuilder fullAnalysis,
            JsonNode analysisNode,
            String key,
            String prefix
    ) {

        if (!analysisNode.path(key).isMissingNode()
                && !analysisNode.path(key).isNull()) {

            fullAnalysis.append(prefix)
                    .append(analysisNode.path(key).asText())
                    .append("\n\n");
        }
    }

    // Create prompt for Gemini AI
    private String createPromptForActivity(Activity activity) {

        return String.format("""
                Analyze this fitness activity and provide detailed recommendations.

                Return the response in the following JSON format:

                {
                  "analysis": {
                    "overall": "Overall analysis here",
                    "pace": "Pace analysis here",
                    "heartRate": "Heart rate analysis here",
                    "caloriesBurned": "Calories analysis here"
                  },
                  "improvements": [
                    {
                      "area": "Area name",
                      "recommendation": "Detailed recommendation"
                    }
                  ],
                  "suggestions": [
                    {
                      "workout": "Workout name",
                      "description": "Detailed workout description"
                    }
                  ],
                  "safety": [
                    "Safety point 1",
                    "Safety point 2"
                  ]
                }

                Analyze this activity:

                Activity Type: %s
                Duration: %d minutes
                Calories Burned: %d
                Additional Metrics: %s

                Provide detailed analysis focusing on performance,
                improvements, next workout suggestions, and safety guidelines.

                Return ONLY valid JSON without Markdown code blocks.
                """,
                activity.getType(),
                activity.getDuration(),
                activity.getCaloriesBurned(),
                activity.getAdditionalMetrics()
        );
    }
}
