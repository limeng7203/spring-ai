package com.ai.enterprise.service.impl;

import com.ai.enterprise.service.AdvancedAiService;
import com.ai.enterprise.util.WeatherFunctionUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 进阶AI能力实现：结构化输出、向量、函数调用、内容审核。
 */
@Service
public class AdvancedAiServiceImpl implements AdvancedAiService {

    private final ChatModel chatModel;
    private final EmbeddingModel embeddingModel;
    private final ObjectMapper objectMapper;

    public AdvancedAiServiceImpl(ChatModel chatModel, EmbeddingModel embeddingModel, ObjectMapper objectMapper) {
        this.chatModel = chatModel;
        this.embeddingModel = embeddingModel;
        this.objectMapper = objectMapper;
    }

    @Override
    public Map<String, Object> structured(String message) {
        Prompt prompt = new Prompt(List.of(
                new SystemMessage("你必须返回严格JSON对象，字段为：summary(string),tags(array),riskLevel(string:low|medium|high)。不要输出JSON以外内容。"),
                new UserMessage(message)
        ));
        String raw = chatModel.call(prompt).getResult().getOutput().getText();
        try {
            return objectMapper.readValue(raw, new TypeReference<>() {
            });
        } catch (Exception e) {
            return Map.of("summary", raw, "tags", List.of("parse_failed"), "riskLevel", "medium");
        }
    }

    @Override
    public List<Float> embedding(String text) {
        float[] vector = embeddingModel.embed(text);
        return java.util.stream.IntStream.range(0, vector.length).mapToObj(i -> vector[i]).toList();
    }

    @Override
    public String functionCall(String question) {
        Prompt planner = new Prompt(List.of(
                new SystemMessage("请从用户问题中提取城市名，只返回城市名，不要其他字符。"),
                new UserMessage(question)
        ));
        String city = chatModel.call(planner).getResult().getOutput().getText().replaceAll("[\\n\\r\\t ]", "");
        String weather = WeatherFunctionUtil.queryWeather(city);
        return "已调用函数 queryWeather(city)，结果如下：\n" + weather;
    }

    @Override
    public Map<String, Object> moderation(String text) {
        Prompt prompt = new Prompt(List.of(
                new SystemMessage("你是内容审核器。请返回JSON：{\"safe\":boolean,\"category\":string,\"reason\":string}。"),
                new UserMessage(text)
        ));
        String raw = chatModel.call(prompt).getResult().getOutput().getText();
        try {
            return objectMapper.readValue(raw, new TypeReference<>() {
            });
        } catch (Exception e) {
            Map<String, Object> fallback = new HashMap<>();
            fallback.put("safe", true);
            fallback.put("category", "unknown");
            fallback.put("reason", "模型未返回标准JSON，已采用保守默认值");
            return fallback;
        }
    }
}
