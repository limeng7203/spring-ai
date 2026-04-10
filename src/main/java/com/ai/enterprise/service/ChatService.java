package com.ai.enterprise.service;

import reactor.core.publisher.Flux;

public interface ChatService {

    String chat(String message);

    Flux<String> stream(String message);

    String memoryChat(String sessionId, String message);

    String promptChat(String role, String message);
}
