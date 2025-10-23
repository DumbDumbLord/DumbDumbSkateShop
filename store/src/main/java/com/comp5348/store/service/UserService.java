package com.comp5348.store.service;

import com.comp5348.store.model.request.UserRequest;

import java.util.Map;

public interface UserService {
    void register(UserRequest request);

    Map login(UserRequest request);
}
