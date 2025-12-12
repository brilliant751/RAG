package com.example.plugin.service;

import com.example.plugin.model.DocumentChunk;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 向量存储服务，用于存储和检索文档向量
 */
public class VectorStoreService {

    private EmbeddingModel embeddingModel;
    private final Map<String, DocumentChunk> chunkStore;
    private final Map<String, Embedding> embeddingStore;
    private boolean modelInitialized = false;
    private boolean initializationAttempted = false;

    public VectorStoreService() {
        this.chunkStore = new ConcurrentHashMap<>();
        this.embeddingStore = new ConcurrentHashMap<>();
    }

    /**
     * 延迟初始化嵌入模型
     */
    private void initializeModel() {
        if (initializationAttempted) {
            return; // 已经尝试过，不再重试
        }

        initializationAttempted = true;

        try {
            // 使用本地嵌入模型，无需 API 密钥
            this.embeddingModel = new AllMiniLmL6V2EmbeddingModel();
            this.modelInitialized = true;
            System.out.println("✅ Embedding model initialized successfully");
        } catch (Throwable e) {
            // 捕获所有错误，包括 ExceptionInInitializerError
            System.err.println("⚠️  Warning: Failed to initialize embedding model");
            System.err.println("   Reason: " + e.getClass().getSimpleName());
            System.err.println("   Vector search disabled. Documents will be stored without similarity scoring.");
            System.err.println("   This is normal in the IntelliJ plugin environment.");
            this.modelInitialized = false;
            this.embeddingModel = null;
        }
    }

    /**
     * 添加文档块到向量存储
     */
    public void addChunk(DocumentChunk chunk) {
        String id = UUID.randomUUID().toString();
        chunkStore.put(id, chunk);

        // 尝试初始化模型（只会尝试一次）
        initializeModel();

        // 生成嵌入向量（如果模型已初始化）
        if (modelInitialized && embeddingModel != null) {
            try {
                Embedding embedding = embeddingModel.embed(chunk.getContent()).content();
                embeddingStore.put(id, embedding);
            } catch (Exception e) {
                System.err.println("⚠️  Warning: Failed to generate embedding: " + e.getMessage());
            }
        }
    }

    /**
     * 批量添加文档块
     */
    public void addChunks(List<DocumentChunk> chunks) {
        for (DocumentChunk chunk : chunks) {
            addChunk(chunk);
        }
    }

    /**
     * 检索相关文档块
     */
    public List<DocumentChunk> retrieve(String query, int maxResults, double threshold) {
        if (chunkStore.isEmpty()) {
            return new ArrayList<>();
        }

        // 初始化模型（如果还没有）
        initializeModel();

        // 如果模型未初始化，使用基于文本的降级检索策略
        if (!modelInitialized || embeddingModel == null) {
            return fallbackRetrieveWithQuery(query, maxResults);
        }

        // 生成查询的嵌入向量
        Embedding queryEmbedding;
        try {
            queryEmbedding = embeddingModel.embed(query).content();
        } catch (Exception e) {
            System.err.println("⚠️  Warning: Failed to generate query embedding: " + e.getMessage());
            System.err.println("   Falling back to text-based retrieval");
            return fallbackRetrieveWithQuery(query, maxResults);
        }

        // 计算相似度并排序
        List<ScoredChunk> scoredChunks = new ArrayList<>();

        for (Map.Entry<String, Embedding> entry : embeddingStore.entrySet()) {
            String id = entry.getKey();
            Embedding embedding = entry.getValue();

            double similarity = cosineSimilarity(queryEmbedding, embedding);

            if (similarity >= threshold) {
                DocumentChunk chunk = chunkStore.get(id);
                chunk.setRelevanceScore(similarity);
                scoredChunks.add(new ScoredChunk(chunk, similarity));
            }
        }

        // 按相似度降序排序
        scoredChunks.sort((a, b) -> Double.compare(b.score, a.score));

        // 返回前 maxResults 个结果
        List<DocumentChunk> results = new ArrayList<>();
        for (int i = 0; i < Math.min(maxResults, scoredChunks.size()); i++) {
            results.add(scoredChunks.get(i).chunk);
        }

        System.out.println("ℹ️  Vector-based retrieval returned " + results.size() + " results");
        if (!results.isEmpty()) {
            System.out.println("ℹ️  Score range: " + String.format("%.3f", results.get(results.size()-1).getRelevanceScore()) +
                             " to " + String.format("%.3f", results.get(0).getRelevanceScore()));
        }

        return results;
    }

    /**
     * 基于文本的相似度检索（带查询）
     */
    private List<DocumentChunk> fallbackRetrieveWithQuery(String query, int maxResults) {
        // 预处理查询：转小写，分词
        String queryLower = query.toLowerCase();
        String[] queryTerms = queryLower.split("\\s+");

        // 计算所有chunk的相似度分数
        List<ScoredChunk> scoredChunks = new ArrayList<>();

        for (Map.Entry<String, DocumentChunk> entry : chunkStore.entrySet()) {
            DocumentChunk chunk = entry.getValue();
            double score;

            if (query.isEmpty()) {
                // 如果没有查询，使用基于位置的分数（前面的chunk分数更高）
                score = calculatePositionBasedScore(chunk);
            } else {
                // 计算基于文本的相似度分数
                score = calculateTextSimilarity(chunk, queryLower, queryTerms);
            }

            chunk.setRelevanceScore(score);
            scoredChunks.add(new ScoredChunk(chunk, score));
        }

        // 按相似度降序排序
        scoredChunks.sort((a, b) -> Double.compare(b.score, a.score));

        // 返回前 maxResults 个结果
        List<DocumentChunk> results = new ArrayList<>();
        for (int i = 0; i < Math.min(maxResults, scoredChunks.size()); i++) {
            results.add(scoredChunks.get(i).chunk);
        }

        System.out.println("ℹ️  Fallback retrieval returned " + results.size() + " results");
        if (!results.isEmpty()) {
            System.out.println("ℹ️  Score range: " + String.format("%.3f", results.get(results.size()-1).getRelevanceScore()) +
                             " to " + String.format("%.3f", results.get(0).getRelevanceScore()));
        }

        return results;
    }

    /**
     * 计算基于位置的分数（文档开头的chunk分数更高）
     */
    private double calculatePositionBasedScore(DocumentChunk chunk) {
        // 基础分数
        double baseScore = 0.6;

        // 页码越小，分数越高（假设重要内容在前面）
        int pageNum = chunk.getPageNumber();
        double pageBonus = Math.max(0, 0.3 - (pageNum * 0.01));

        return Math.min(0.95, baseScore + pageBonus);
    }

    /**
     * 计算基于文本的相似度分数（关键词匹配 + TF-IDF风格）
     */
    private double calculateTextSimilarity(DocumentChunk chunk, String queryLower, String[] queryTerms) {
        String contentLower = chunk.getContent().toLowerCase();

        if (contentLower.isEmpty() || queryTerms.length == 0) {
            return 0.1;
        }

        double score = 0.0;
        int matchedTerms = 0;

        // 1. 关键词匹配评分
        for (String term : queryTerms) {
            if (term.isEmpty()) continue;

            // 完整词匹配
            if (contentLower.contains(term)) {
                matchedTerms++;

                // 计算词频
                int occurrences = countOccurrences(contentLower, term);

                // TF-IDF 风格：词频的对数 + 1
                double termScore = Math.log(occurrences + 1) / Math.log(10);
                score += termScore;
            }
        }

        // 2. 匹配度奖励（匹配的关键词占比）
        if (queryTerms.length > 0) {
            double matchRatio = (double) matchedTerms / queryTerms.length;
            score += matchRatio * 0.5;
        }

        // 3. 文档长度归一化（避免长文档占优）
        int contentLength = contentLower.length();
        if (contentLength > 0) {
            score = score / Math.log(contentLength / 100.0 + 2);
        }

        // 4. 页码奖励（前面的页面可能更重要）
        int pageNum = chunk.getPageNumber();
        double pageBonus = Math.max(0, 0.1 - (pageNum * 0.005));
        score += pageBonus;

        // 归一化到 0-1 范围
        score = Math.min(0.99, Math.max(0.01, score));

        return score;
    }

    /**
     * 计算子字符串在字符串中出现的次数
     */
    private int countOccurrences(String text, String substring) {
        int count = 0;
        int index = 0;

        while ((index = text.indexOf(substring, index)) != -1) {
            count++;
            index += substring.length();
        }

        return count;
    }

    /**
     * 计算余弦相似度
     */
    private double cosineSimilarity(Embedding e1, Embedding e2) {
        float[] v1 = e1.vector();
        float[] v2 = e2.vector();

        if (v1.length != v2.length) {
            throw new IllegalArgumentException("Vectors must have the same length");
        }

        double dotProduct = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;

        for (int i = 0; i < v1.length; i++) {
            dotProduct += v1[i] * v2[i];
            norm1 += v1[i] * v1[i];
            norm2 += v2[i] * v2[i];
        }

        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }

    /**
     * 清空向量存储
     */
    public void clear() {
        chunkStore.clear();
        embeddingStore.clear();
    }

    /**
     * 获取存储的文档块数量
     */
    public int size() {
        return chunkStore.size();
    }

    /**
     * 内部类用于存储评分的文档块
     */
    private static class ScoredChunk {
        DocumentChunk chunk;
        double score;

        ScoredChunk(DocumentChunk chunk, double score) {
            this.chunk = chunk;
            this.score = score;
        }
    }
}

