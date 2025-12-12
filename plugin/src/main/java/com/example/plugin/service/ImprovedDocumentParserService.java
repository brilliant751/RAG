package com.example.plugin.service;

import com.example.plugin.model.DocumentChunk;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * 改进的文档解析服务
 * 直接使用 PDFBox 和 POI，避免 Tika 的 XPathFactory 问题
 */
public class ImprovedDocumentParserService {

    private static final int CHUNK_SIZE = 500;
    private static final int CHUNK_OVERLAP = 50;

    /**
     * 解析文档并分块
     */
    public List<DocumentChunk> parseDocument(File file) throws IOException {
        String fileName = file.getName().toLowerCase();

        if (fileName.endsWith(".pdf")) {
            return parsePDF(file);
        } else if (fileName.endsWith(".docx")) {
            return parseDOCX(file);
        } else if (fileName.endsWith(".txt") || fileName.endsWith(".md") ||
                   fileName.endsWith(".java") || fileName.endsWith(".py")) {
            return parseTextFile(file);
        } else {
            System.err.println("Unsupported file format: " + fileName);
            return new ArrayList<>();
        }
    }

    /**
     * 解析 PDF 文件
     */
    private List<DocumentChunk> parsePDF(File file) throws IOException {
        try (PDDocument document = PDDocument.load(file)) {
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);
            return chunkDocument(text, file.getName());
        } catch (Exception e) {
            System.err.println("Error parsing PDF: " + file.getName() + " - " + e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * 解析 DOCX 文件
     */
    private List<DocumentChunk> parseDOCX(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file);
             XWPFDocument document = new XWPFDocument(fis)) {

            StringBuilder content = new StringBuilder();
            for (XWPFParagraph paragraph : document.getParagraphs()) {
                String text = paragraph.getText();
                if (text != null && !text.trim().isEmpty()) {
                    content.append(text).append("\n");
                }
            }

            return chunkDocument(content.toString(), file.getName());
        } catch (Exception e) {
            System.err.println("Error parsing DOCX: " + file.getName() + " - " + e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * 解析文本文件
     */
    private List<DocumentChunk> parseTextFile(File file) throws IOException {
        String content = Files.readString(file.toPath());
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
    public List<DocumentChunk> parseDirectory(File directory) throws IOException {
        List<DocumentChunk> allChunks = new ArrayList<>();

        if (!directory.isDirectory()) {
            return allChunks;
        }

        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isFile()) {
                    try {
                        List<DocumentChunk> chunks = parseDocument(file);
                        allChunks.addAll(chunks);
                        System.out.println("Parsed: " + file.getName() + " (" + chunks.size() + " chunks)");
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
     * 获取支持的文件扩展名
     */
    public static String[] getSupportedExtensions() {
        return new String[]{".pdf", ".docx", ".txt", ".md", ".java", ".py", ".xml", ".json", ".html", ".css"};
    }
}

