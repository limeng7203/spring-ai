package com.ai.enterprise.service;

import org.springframework.web.multipart.MultipartFile;

public interface RagService {

    String ask(String question);

    int uploadDocuments(MultipartFile[] files);
}
