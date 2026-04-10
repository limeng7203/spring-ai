package com.ai.enterprise.util;

import java.util.Map;

/**
 * 提示词模板工具类。
 */
public final class PromptTemplateUtil {

    private static final Map<String, String> ROLE_PROMPTS = Map.of(
            "customer", "你是一名专业客服，请礼貌、清晰地解决用户问题。",
            "tech", "你是一名资深技术助手，请给出准确、可执行的技术建议。",
            "interviewer", "你是一名技术面试官，请提出有深度的问题并给出点评。"
    );

    private PromptTemplateUtil() {
    }

    public static String getRolePrompt(String role) {
        if (role == null || role.isBlank()) {
            return ROLE_PROMPTS.get("tech");
        }
        return ROLE_PROMPTS.getOrDefault(role.toLowerCase(), ROLE_PROMPTS.get("tech"));
    }
}
