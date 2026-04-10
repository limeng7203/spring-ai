package com.ai.enterprise.service.impl;

import com.ai.enterprise.service.ChatService;
import com.ai.enterprise.util.PromptTemplateUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 对话服务实现，包含普通对话、流式对话与多轮记忆能力。
 */
@Service
public class ChatServiceImpl implements ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatServiceImpl.class);

    private final ChatModel chatModel;

    @Value("${app.memory.max-history:20}")
    private int maxHistory;

    private final Map<String, Deque<Message>> memoryStore = new ConcurrentHashMap<>();

    public ChatServiceImpl(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    @Override
    public String chat(String message) {
        log.info("chat request, length={}", message.length());
        return chatModel.call(message);
    }

    @Override
    public Flux<String> stream(String message) {
        log.info("stream request, length={}", message.length());
        return chatModel.stream(message);
    }

    @Override
    public String memoryChat(String sessionId, String message) {
        Deque<Message> history = memoryStore.computeIfAbsent(sessionId, key -> new ArrayDeque<>());
        List<Message> messages = new ArrayList<>();
        messages.add(new SystemMessage("你是企业AI助手，请结合历史上下文连续回答。"));
        messages.addAll(history);
        messages.add(new UserMessage(message));

        String answer = chatModel.call(new Prompt(messages)).getResult().getOutput().getText();
        history.addLast(new UserMessage(message));
        history.addLast(new AssistantMessage(answer));
        while (history.size() > maxHistory) {
            history.pollFirst();
        }
        return answer;
    }

    @Override
    public String promptChat(String role, String message) {
        String rolePrompt = PromptTemplateUtil.getRolePrompt(role);
        Prompt prompt = new Prompt(List.of(
                new SystemMessage(rolePrompt),
                new UserMessage(message)
        ));
        return chatModel.call(prompt).getResult().getOutput().getText();
    }
}
