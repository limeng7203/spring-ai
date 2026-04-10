package com.ai.enterprise.vo;

import jakarta.validation.constraints.NotBlank;

/**
 * 通用文本请求体。
 */
public class TextRequest {

    @NotBlank(message = "text 不能为空")
    private String text;

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }
}
