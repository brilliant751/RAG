package com.example.plugin.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 代码解释和优化服务（创意功能）
 */
public class CodeAnalysisService {

    private final UnifiedLLMService llmService;

    public CodeAnalysisService() {
        this.llmService = new UnifiedLLMService();
    }

    /**
     * 解释代码
     */
    public String explainCode(String code) throws IOException {
        List<UnifiedLLMService.Message> messages = new ArrayList<>();

        String systemPrompt = "You are an expert programming educator. " +
                "Your task is to explain code in a clear, educational manner. " +
                "Break down complex concepts and provide insights into how the code works.";
        messages.add(UnifiedLLMService.systemMessage(systemPrompt));

        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append("Please explain the following code in detail:\n\n");
        userPrompt.append("```java\n");
        userPrompt.append(code);
        userPrompt.append("\n```\n\n");
        userPrompt.append("Include:\n");
        userPrompt.append("1. Overview of what the code does\n");
        userPrompt.append("2. Explanation of key components and logic\n");
        userPrompt.append("3. Any notable patterns or techniques used\n");
        userPrompt.append("4. Potential use cases\n");

        messages.add(UnifiedLLMService.userMessage(userPrompt.toString()));

        return llmService.chat(messages);
    }

    /**
     * 代码优化建议
     */
    public String suggestOptimizations(String code) throws IOException {
        List<UnifiedLLMService.Message> messages = new ArrayList<>();

        String systemPrompt = "You are an expert code reviewer and optimization specialist. " +
                "Analyze code for potential improvements in performance, readability, and best practices.";
        messages.add(UnifiedLLMService.systemMessage(systemPrompt));

        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append("Analyze the following code and provide optimization suggestions:\n\n");
        userPrompt.append("```java\n");
        userPrompt.append(code);
        userPrompt.append("\n```\n\n");
        userPrompt.append("Consider:\n");
        userPrompt.append("1. Performance improvements\n");
        userPrompt.append("2. Code readability and maintainability\n");
        userPrompt.append("3. Best practices and design patterns\n");
        userPrompt.append("4. Potential bugs or issues\n");
        userPrompt.append("5. Security considerations\n\n");
        userPrompt.append("Provide specific, actionable suggestions with code examples where appropriate.");

        messages.add(UnifiedLLMService.userMessage(userPrompt.toString()));

        return llmService.chat(messages);
    }

    /**
     * 查找代码中的潜在问题
     */
    public String findIssues(String code) throws IOException {
        List<UnifiedLLMService.Message> messages = new ArrayList<>();

        String systemPrompt = "You are an expert code reviewer specialized in finding bugs, " +
                "security vulnerabilities, and code quality issues.";
        messages.add(UnifiedLLMService.systemMessage(systemPrompt));

        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append("Review the following code for potential issues:\n\n");
        userPrompt.append("```java\n");
        userPrompt.append(code);
        userPrompt.append("\n```\n\n");
        userPrompt.append("Look for:\n");
        userPrompt.append("1. Potential bugs or logical errors\n");
        userPrompt.append("2. Security vulnerabilities\n");
        userPrompt.append("3. Memory leaks or resource management issues\n");
        userPrompt.append("4. Exception handling problems\n");
        userPrompt.append("5. Thread safety issues (if applicable)\n");

        messages.add(UnifiedLLMService.userMessage(userPrompt.toString()));

        return llmService.chat(messages);
    }

    /**
     * 生成代码文档
     */
    public String generateDocumentation(String code) throws IOException {
        List<UnifiedLLMService.Message> messages = new ArrayList<>();

        String systemPrompt = "You are an expert at writing clear, comprehensive code documentation.";
        messages.add(UnifiedLLMService.systemMessage(systemPrompt));

        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append("Generate JavaDoc documentation for the following code:\n\n");
        userPrompt.append("```java\n");
        userPrompt.append(code);
        userPrompt.append("\n```\n\n");
        userPrompt.append("Include:\n");
        userPrompt.append("1. Class/method description\n");
        userPrompt.append("2. @param tags for all parameters\n");
        userPrompt.append("3. @return tag if applicable\n");
        userPrompt.append("4. @throws tags for exceptions\n");
        userPrompt.append("5. Usage examples if helpful\n");

        messages.add(UnifiedLLMService.userMessage(userPrompt.toString()));

        return llmService.chat(messages);
    }
}
