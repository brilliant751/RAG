package com.example.plugin.model;

/**
 * 文档块模型，用于存储分块后的文档内容
 */
public class DocumentChunk {
    private String content;
    private String documentName;
    private int pageNumber;
    private String source;
    private double relevanceScore;

    public DocumentChunk(String content, String documentName, int pageNumber, String source) {
        this.content = content;
        this.documentName = documentName;
        this.pageNumber = pageNumber;
        this.source = source;
        this.relevanceScore = 0.0;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getDocumentName() {
        return documentName;
    }

    public void setDocumentName(String documentName) {
        this.documentName = documentName;
    }

    public int getPageNumber() {
        return pageNumber;
    }

    public void setPageNumber(int pageNumber) {
        this.pageNumber = pageNumber;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public double getRelevanceScore() {
        return relevanceScore;
    }

    public void setRelevanceScore(double relevanceScore) {
        this.relevanceScore = relevanceScore;
    }

    public String getCitation() {
        return String.format("[%s, Page %d]", documentName, pageNumber);
    }

    @Override
    public String toString() {
        return "DocumentChunk{" +
                "documentName='" + documentName + '\'' +
                ", pageNumber=" + pageNumber +
                ", relevanceScore=" + relevanceScore +
                '}';
    }
}

