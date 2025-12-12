package com.example.plugin.service;

import com.example.plugin.model.DocumentChunk;
import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.apache.tika.metadata.Metadata;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 文档解析服务，使用 Apache Tika 解析各种格式的文档
 */
public class DocumentParserService {

    private final Tika tika;
    private static final int CHUNK_SIZE = 500; // 每个块的字符数
    private static final int CHUNK_OVERLAP = 50; // 块之间的重叠字符数

    public DocumentParserService() {
        this.tika = new Tika();
    }

    /**
     * 解析文档并分块
     */
    public List<DocumentChunk> parseDocument(File file) throws IOException, TikaException {
        Metadata metadata = new Metadata();
        String content;

        try (FileInputStream inputStream = new FileInputStream(file)) {
            content = tika.parseToString(inputStream, metadata);
        }

        return chunkDocument(content, file.getName());
    }

    /**
     * 将文档内容分块
     */
    private List<DocumentChunk> chunkDocument(String content, String documentName) {
        List<DocumentChunk> chunks = new ArrayList<>();

        if (content == null || content.trim().isEmpty()) {
            return chunks;
        }

        // 简单分块策略：按字符数分块，保持重叠
        int start = 0;
        int pageNumber = 1;

        while (start < content.length()) {
            int end = Math.min(start + CHUNK_SIZE, content.length());

            // 尝试在句子边界处断开
            if (end < content.length()) {
                int lastPeriod = content.lastIndexOf('.', end);
                int lastNewline = content.lastIndexOf('\n', end);
                int breakPoint = Math.max(lastPeriod, lastNewline);

                if (breakPoint > start + CHUNK_SIZE / 2) {
                    end = breakPoint + 1;
                }
            }

            String chunkContent = content.substring(start, end).trim();
            if (!chunkContent.isEmpty()) {
                DocumentChunk chunk = new DocumentChunk(
                        chunkContent,
                        documentName,
                        pageNumber,
                        documentName
                );
                chunks.add(chunk);
            }

            start = end - CHUNK_OVERLAP;
            if (start >= content.length() - CHUNK_OVERLAP) {
                break;
            }

            pageNumber++;
        }

        return chunks;
    }

    /**
     * 批量解析目录下的所有文档
     */
    public List<DocumentChunk> parseDirectory(File directory) throws IOException, TikaException {
        List<DocumentChunk> allChunks = new ArrayList<>();

        if (!directory.isDirectory()) {
            return allChunks;
        }

        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isFile() && isSupportedFile(file)) {
                    try {
                        List<DocumentChunk> chunks = parseDocument(file);
                        allChunks.addAll(chunks);
                    } catch (Exception e) {
                        System.err.println("Error parsing file: " + file.getName() + " - " + e.getMessage());
                    }
                } else if (file.isDirectory()) {
                    allChunks.addAll(parseDirectory(file));
                }
            }
        }

        return allChunks;
    }

    /**
     * 检查文件是否支持解析
     */
    private boolean isSupportedFile(File file) {
        String name = file.getName().toLowerCase();
        return name.endsWith(".pdf") ||
                name.endsWith(".docx") ||
                name.endsWith(".doc") ||
                name.endsWith(".txt") ||
                name.endsWith(".pptx") ||
                name.endsWith(".ppt") ||
                name.endsWith(".html") ||
                name.endsWith(".md");
    }
}
