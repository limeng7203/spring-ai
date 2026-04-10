package com.ai.enterprise.service.impl;

import com.ai.enterprise.service.RagService;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * RAG 服务：加载文档、切分向量化、检索增强回答、支持动态上传。
 */
@Service
public class RagServiceImpl implements RagService {

    private static final Logger log = LoggerFactory.getLogger(RagServiceImpl.class);

    private final ChatModel chatModel;
    private final VectorStore vectorStore;

    @Value("${app.rag.documents-path:classpath:documents/*}")
    private String documentsPath;

    @Value("${app.rag.upload-dir:./data/rag-documents}")
    private String uploadDir;

    @Value("${app.rag.max-file-size-mb:10}")
    private int maxFileSizeMb;

    @Value("${app.rag.deduplicate-by-sha256:true}")
    private boolean deduplicateBySha256;

    @Value("${app.rag.top-k:4}")
    private int topK;

    private final Set<String> indexedHashes = new HashSet<>();

    public RagServiceImpl(ChatModel chatModel, VectorStore vectorStore) {
        this.chatModel = chatModel;
        this.vectorStore = vectorStore;
    }

    @PostConstruct
    public void initDocuments() {
        try {
            List<Document> documents = new ArrayList<>();
            documents.addAll(loadClasspathDocuments());
            documents.addAll(loadExternalDocuments());
            int chunks = addDocumentsToVectorStore(documents);
            log.info("RAG initialization complete, docs={}, chunks={}", documents.size(), chunks);
        } catch (Exception e) {
            log.error("RAG initialization failed", e);
        }
    }

    @Override
    public String ask(String question) {
        List<Document> retrieved = vectorStore.similaritySearch(
                SearchRequest.builder().query(question).topK(topK).build()
        );
        String context = retrieved.isEmpty()
                ? "未检索到相关文档，请明确告知用户当前知识库暂无数据。"
                : retrieved.stream()
                .map(doc -> "【来源：" + doc.getMetadata().getOrDefault("source", "unknown") + "】\n" + doc.getText())
                .collect(Collectors.joining("\n\n"));

        Prompt prompt = new Prompt(List.of(
                new SystemMessage("你是企业知识库助手，必须优先基于检索到的文档回答，严禁臆造。"),
                new UserMessage("用户问题：\n" + question + "\n\n检索上下文：\n" + context)
        ));
        return chatModel.call(prompt).getResult().getOutput().getText();
    }

    @Override
    public int uploadDocuments(MultipartFile[] files) {
        ensureUploadDir();
        List<Document> documents = new ArrayList<>();
        if (files == null) {
            return 0;
        }
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                continue;
            }
            String name = file.getOriginalFilename();
            if (name == null || (!name.endsWith(".txt") && !name.endsWith(".md"))) {
                continue;
            }
            if (file.getSize() > maxFileSizeMb * 1024L * 1024L) {
                log.warn("Skip large file: {}", name);
                continue;
            }
            try {
                String content = new String(file.getBytes(), StandardCharsets.UTF_8);
                if (content.isBlank()) {
                    continue;
                }
                String hash = sha256(content);
                if (deduplicateBySha256 && indexedHashes.contains(hash)) {
                    continue;
                }
                Path target = buildTargetPath(name, hash);
                Files.writeString(target, content, StandardCharsets.UTF_8);
                documents.add(new Document(content, Map.of("source", name, "sha256", hash)));
            } catch (Exception e) {
                log.warn("Skip invalid file: {}", name, e);
            }
        }
        return addDocumentsToVectorStore(documents);
    }

    private List<Document> loadClasspathDocuments() throws IOException {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        Resource[] resources = resolver.getResources(documentsPath);
        List<Document> docs = new ArrayList<>();
        for (Resource resource : resources) {
            if (!resource.exists()) {
                continue;
            }
            String filename = resource.getFilename();
            if (filename == null || (!filename.endsWith(".txt") && !filename.endsWith(".md"))) {
                continue;
            }
            String content;
            try (InputStream inputStream = resource.getInputStream()) {
                content = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            }
            if (content.isBlank()) {
                continue;
            }
            String hash = sha256(content);
            if (deduplicateBySha256 && indexedHashes.contains(hash)) {
                continue;
            }
            docs.add(new Document(content, Map.of("source", filename, "sha256", hash)));
        }
        return docs;
    }

    private List<Document> loadExternalDocuments() throws IOException {
        ensureUploadDir();
        List<Document> docs = new ArrayList<>();
        try (var stream = Files.list(Paths.get(uploadDir))) {
            for (Path path : stream.filter(Files::isRegularFile).toList()) {
                String name = path.getFileName().toString();
                if (!name.endsWith(".txt") && !name.endsWith(".md")) {
                    continue;
                }
                String content = Files.readString(path, StandardCharsets.UTF_8);
                if (content.isBlank()) {
                    continue;
                }
                String hash = sha256(content);
                if (deduplicateBySha256 && indexedHashes.contains(hash)) {
                    continue;
                }
                docs.add(new Document(content, Map.of("source", name, "sha256", hash)));
            }
        }
        return docs;
    }

    private int addDocumentsToVectorStore(List<Document> documents) {
        if (documents.isEmpty()) {
            return 0;
        }
        TokenTextSplitter splitter = TokenTextSplitter.builder()
                .withChunkSize(500)
                .withMinChunkSizeChars(180)
                .build();
        List<Document> chunks = splitter.apply(documents);
        vectorStore.add(chunks);
        for (Document document : documents) {
            Object hash = document.getMetadata().get("sha256");
            if (hash != null) {
                indexedHashes.add(hash.toString());
            }
        }
        return chunks.size();
    }

    private void ensureUploadDir() {
        try {
            Files.createDirectories(Paths.get(uploadDir));
        } catch (IOException e) {
            throw new RuntimeException("Create upload dir failed: " + uploadDir, e);
        }
    }

    private Path buildTargetPath(String filename, String hash) {
        String safe = filename.replaceAll("[^a-zA-Z0-9._-]", "_");
        String ext = safe.endsWith(".md") ? ".md" : ".txt";
        String stem = safe.endsWith(ext) ? safe.substring(0, safe.length() - ext.length()) : safe;
        return Paths.get(uploadDir).resolve(stem + "_" + hash.substring(0, 8) + ext);
    }

    private String sha256(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("sha256 failed", e);
        }
    }
}
