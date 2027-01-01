package com.fitness.activityservice.request;

import java.time.LocalDateTime;
import java.util.Map;
import com.fitness.activityservice.model.ActivityType;

import lombok.Data;

@Data
public class ActivityRequest {
	private String userId;
	private ActivityType type;
	private Integer duration;
	private Integer calroiesBurned;
	private LocalDateTime startTime;
	private Map<String, Object> additionalMetrics;
	
}
