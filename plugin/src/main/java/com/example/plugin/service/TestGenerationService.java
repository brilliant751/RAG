package com.example.plugin.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 单元测试生成服务
 */
public class TestGenerationService {

    private final UnifiedLLMService llmService;

    public TestGenerationService() {
        this.llmService = new UnifiedLLMService();
    }

    /**
     * 根据代码和场景描述生成单元测试
     */
    public String generateUnitTest(String code, String scenario, String testFramework) throws IOException {
        List<UnifiedLLMService.Message> messages = new ArrayList<>();

        // 系统提示
        String systemPrompt = "You are an expert software testing engineer specializing in " + testFramework + ". " +
                "Your task is to generate comprehensive, production-quality unit tests based on the provided code and test scenarios. " +
                "Your generated tests should be:\n" +
                "- Complete and immediately runnable without modifications\n" +
                "- Well-organized with clear test method names that describe what is being tested\n" +
                "- Properly documented with comments explaining the test purpose\n" +
                "- Using best practices for " + testFramework + "\n" +
                "- Include proper setup and teardown if needed\n" +
                "- Use appropriate assertions and matchers\n" +
                "- Consider edge cases, boundary conditions, and error scenarios";
        messages.add(UnifiedLLMService.systemMessage(systemPrompt));

        // 用户提示
        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append("Generate ").append(testFramework).append(" unit tests based on the following:\n\n");
        userPrompt.append("**Test Requirements (Natural Language):**\n");
        userPrompt.append(scenario).append("\n\n");
        userPrompt.append("**Code to Test:**\n```java\n");
        userPrompt.append(code);
        userPrompt.append("\n```\n\n");
        userPrompt.append("**Implementation Requirements:**\n");
        userPrompt.append("1. Create a complete test class with package declaration and imports\n");
        userPrompt.append("2. Use ").append(testFramework).append(" annotations (@Test, @BeforeEach, @AfterEach, etc.)\n");
        userPrompt.append("3. Name test methods descriptively (e.g., testMethodName_WhenCondition_ThenExpectedResult)\n");
        userPrompt.append("4. Use appropriate assertions (assertEquals, assertTrue, assertThrows, etc.)\n");
        userPrompt.append("5. For each scenario mentioned:\n");
        userPrompt.append("   - Create specific test methods\n");
        userPrompt.append("   - Set up necessary test data\n");
        userPrompt.append("   - Add comments explaining what is being tested and why\n");
        userPrompt.append("6. Include edge cases: null values, empty collections, boundary values, etc.\n");
        userPrompt.append("7. If the code has dependencies, use mocking (Mockito) appropriately\n");
        userPrompt.append("8. Add test helper methods if needed to reduce code duplication\n\n");
        userPrompt.append("**Output Format:**\n");
        userPrompt.append("Provide ONLY the complete Java test class code, without any markdown formatting or explanations.\n");
        userPrompt.append("The code should be ready to compile and run.\n");

        messages.add(UnifiedLLMService.userMessage(userPrompt.toString()));

        // 调用 LLM
        return llmService.chat(messages);
    }

    /**
     * 生成基本的单元测试（无特定场景）
     */
    public String generateBasicTests(String code, String testFramework) throws IOException {
        String scenario = "Generate comprehensive unit tests covering all public methods, " +
                "including normal cases, edge cases, and error handling.";
        return generateUnitTest(code, scenario, testFramework);
    }

    /**
     * 为整个类生成测试
     */
    public String generateTestsForClass(String classCode) throws IOException {
        return generateBasicTests(classCode, "JUnit 5");
    }

    /**
     * 为特定方法生成测试
     */
    public String generateTestsForMethod(String methodCode, String scenario) throws IOException {
        return generateUnitTest(methodCode, scenario, "JUnit 5");
    }
}

