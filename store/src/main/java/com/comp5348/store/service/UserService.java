package com.comp5348.store.service;

import com.comp5348.store.config.security.SecurityUtil;
import com.comp5348.store.model.LoginUser;
import com.comp5348.store.model.User;
import com.comp5348.store.dto.UserRequest;
import com.comp5348.store.repository.UserRepository;
import com.comp5348.store.util.JwtUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@AllArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
//    private final StringRedisTemplate redisTemplate;

    public void register(UserRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Username is already in use");
        }
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        userRepository.save(user);
    }

    public Map<String, String> login(UserRequest request) {

        UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword());
        Authentication authentication = authenticationManager.authenticate(authenticationToken);

        if (Objects.isNull(authentication)) {
            throw new RuntimeException("Invalid username or password");
        }

        LoginUser loginUser= (LoginUser) authentication.getPrincipal();
        String userId = loginUser.getUser().getId().toString();
        String jwt = JwtUtil.createJWT(userId);

//        try {
//            Map<String, Object> session = new HashMap<>();
//            session.put("userId", userId);
//            session.put("userName", loginUser.getUsername());
//            redisTemplate.opsForValue().set("login:" + userId, new ObjectMapper().writeValueAsString(session), 300, TimeUnit.MINUTES);
//        } catch (JsonProcessingException e) {
//            throw new RuntimeException(e);
//        }

        HashMap<String, String> map = new HashMap<>();
        map.put("token", jwt);

        log.info("user login success. Token: {}", jwt);
        return map;
    }

    public Map<String, String> getUserInformation() {
        HashMap<String, String> map = new HashMap<>();
        LoginUser currentUser = SecurityUtil.getCurrentUser();
        if (currentUser == null) {
            return map;
        }
        User user = currentUser.getUser();
        map.put("userId", user.getId().toString());
        map.put("username", user.getUsername());
        return map;
    }
}
