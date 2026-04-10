package com.ai.enterprise.service;

import java.util.List;
import java.util.Map;

public interface AdvancedAiService {

    Map<String, Object> structured(String message);

    List<Float> embedding(String text);

    String functionCall(String question);

    Map<String, Object> moderation(String text);
}
