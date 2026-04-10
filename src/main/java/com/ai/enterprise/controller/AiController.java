package com.ai.enterprise.controller;

import com.ai.enterprise.service.AdvancedAiService;
import com.ai.enterprise.service.ChatService;
import com.ai.enterprise.service.RagService;
import com.ai.enterprise.vo.ApiResponse;
import com.ai.enterprise.vo.TextRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

/**
 * AI 聚合接口控制器。
 */
@Validated
@RestController
public class AiController {

    private static final Logger log = LoggerFactory.getLogger(AiController.class);

    private final ChatService chatService;
    private final RagService ragService;
    private final AdvancedAiService advancedAiService;

    public AiController(ChatService chatService, RagService ragService, AdvancedAiService advancedAiService) {
        this.chatService = chatService;
        this.ragService = ragService;
        this.advancedAiService = advancedAiService;
    }

    @GetMapping("/ai/chat")
    public ApiResponse<String> chat(@RequestParam(defaultValue = "你好，请介绍一下你自己。") String message) {
        return ApiResponse.success(chatService.chat(message));
    }

    @GetMapping(value = "/ai/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> stream(@RequestParam(defaultValue = "请用流式方式介绍RAG。") String message) {
        return chatService.stream(message).map(part -> ServerSentEvent.builder(part).build());
    }

    @GetMapping("/ai/chat/memory")
    public ApiResponse<String> memoryChat(@RequestParam(defaultValue = "default-session") String sessionId,
                                          @RequestParam(defaultValue = "你好，请记住我说的话。") String message) {
        return ApiResponse.success(chatService.memoryChat(sessionId, message));
    }

    @GetMapping("/ai/rag")
    public ApiResponse<String> rag(@RequestParam(defaultValue = "请介绍知识库中的内容。") String question) {
        return ApiResponse.success(ragService.ask(question));
    }

    @PostMapping(value = "/ai/rag/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<String> uploadRag(@RequestParam("files") MultipartFile[] files) {
        int chunks = ragService.uploadDocuments(files);
        return ApiResponse.success("上传完成，新增分片数：" + chunks);
    }

    @GetMapping("/ai/structured")
    public ApiResponse<Map<String, Object>> structured(@RequestParam(defaultValue = "请总结企业AI项目上线风险") String message) {
        return ApiResponse.success(advancedAiService.structured(message));
    }

    @PostMapping("/ai/embedding")
    public ApiResponse<List<Float>> embedding(@Valid @RequestBody TextRequest request) {
        return ApiResponse.success(advancedAiService.embedding(request.getText()));
    }

    @GetMapping("/ai/function")
    public ApiResponse<String> function(@RequestParam(defaultValue = "查询上海今天天气") String question) {
        return ApiResponse.success(advancedAiService.functionCall(question));
    }

    @PostMapping("/ai/moderation")
    public ApiResponse<Map<String, Object>> moderation(@Valid @RequestBody TextRequest request) {
        log.info("moderation request length={}", request.getText().length());
        return ApiResponse.success(advancedAiService.moderation(request.getText()));
    }

    @GetMapping("/ai/prompt")
    public ApiResponse<String> prompt(@RequestParam(defaultValue = "tech") String role,
                                      @RequestParam(defaultValue = "请给我一个学习Spring AI的路线。") String message) {
        return ApiResponse.success(chatService.promptChat(role, message));
    }
}
