package com.fitness.userservice.services;
import org.springframework.stereotype.Service;

import com.fitness.userservice.model.User;
import com.fitness.userservice.repository.UserRepository;
import com.fitness.userservice.request.RegisterRequest;
import com.fitness.userservice.response.UserResponse;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@AllArgsConstructor
@Slf4j
public class UserService {
	
	private final UserRepository userRepository;

	public UserResponse register(RegisterRequest request) {
		if(userRepository.existsByEmail(request.getEmail())) {
			throw new RuntimeException("Email already exists");
		}
		User user = new User();
		user.setEmail(request.getEmail());
		user.setFirstName(request.getFirstName());
		user.setLastName(request.getLastName());
		user.setPassword(request.getPassword());
		
		User savedUser = userRepository.save(user);
	    UserResponse userResponse = new UserResponse();
	    userResponse.setId(savedUser.getId());
	    userResponse.setPassword(savedUser.getPassword());
	    userResponse.setEmail(savedUser.getEmail());
	    userResponse.setFirstName(savedUser.getFirstName());
	    userResponse.setLastName(savedUser.getLastName());
	    userResponse.setCreatedAt(savedUser.getCreatedAt());
	    userResponse.setUpdatedAt(savedUser.getUpdatedAt());
		return userResponse;
	}

	public UserResponse getUserProfile(String userId) {
	   User user = userRepository.findById(userId).orElseThrow(()-> new RuntimeException("User not exists"));
	   UserResponse userResponse = new UserResponse();
	    userResponse.setId(user.getId());
	    userResponse.setPassword(user.getPassword());
	    userResponse.setEmail(user.getEmail());
	    userResponse.setFirstName(user.getFirstName());
	    userResponse.setLastName(user.getLastName());
	    userResponse.setCreatedAt(user.getCreatedAt());
	    userResponse.setUpdatedAt(user.getUpdatedAt());
		return userResponse;
	}

    public Boolean existByUserId(String userId) {
      log.info("Calling User Service for {}", userId);
      return userRepository.existsById(userId);
    }
   
}
