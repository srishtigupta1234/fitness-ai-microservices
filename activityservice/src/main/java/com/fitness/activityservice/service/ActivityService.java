package com.fitness.activityservice.service;

import org.jspecify.annotations.Nullable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.fitness.activityservice.model.Activity;
import com.fitness.activityservice.repository.ActivityRepository;
import com.fitness.activityservice.request.ActivityRequest;
import com.fitness.activityservice.response.ActivityResponse;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;

@Service
@RequiredArgsConstructor
public class ActivityService {
	
	private final ActivityRepository activityRepository;
	private final UserValidationService userValidationService;
	private final KafkaTemplate<String, Activity> kafkaTemplate;
	
	@Value("${kafka.topic.name}")
	private String topicName;
	
	public ActivityResponse trackActivity(ActivityRequest request) {
		Boolean isValidUser = userValidationService.validateUser(request.getUserId());
		if(!isValidUser) {
			throw new RuntimeException("Invalid User: "+ request.getUserId());
		}
		Activity activity = Activity.builder()
				.userId(request.getUserId())
				.type(request.getType())
				.duration(request.getDuration())
				.caloriesBurned(request.getCalroiesBurned())
				.startTime(request.getStartTime())
				.additionalMetrics(request.getAdditionalMetrics())
				.build();
		Activity savedActivity = activityRepository.save(activity);
		try {
			kafkaTemplate.send(topicName, savedActivity.getUserId(),savedActivity);
		}catch(Exception e) {
			e.printStackTrace();
		}
		return mapToResponse(savedActivity);
	}

	private ActivityResponse mapToResponse(Activity savedActivity) {
		ActivityResponse response = new ActivityResponse();
		response.setId(savedActivity.getId());
		response.setUserId(savedActivity.getUserId());
		response.setType(savedActivity.getType());
		response.setDuration(savedActivity.getDuration());
		response.setCalaroriesBurned(savedActivity.getCaloriesBurned());
		response.setStartTime(savedActivity.getStartTime());
		response.setAdditionalMetrics(savedActivity.getAdditionalMetrics());
		response.setCreatedAt(savedActivity.getCreatedAt());
		response.setUpdatedAt(savedActivity.getUpdatedAt());
		return response;
	}

}
