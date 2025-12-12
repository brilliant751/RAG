# RAG Teaching Assistant（IntelliJ 插件）

智能 RAG 助教插件，集成到 IntelliJ IDEA。插件支持索引课程/项目资料，结合 LLM 进行问答、代码解析、单元测试生成与提交信息生成，适配智谱、OpenAI 兼容以及本地 Ollama 模型。

## 功能特性
- 工具窗口：Chat、Unit Test Generator、Commit Message 三个标签页
- 课程资料检索：支持 PDF、DOCX、TXT/Markdown 及常见代码文件的分块索引与相似度检索
- 代码侧边动作：选中代码可右键触发提问、解释、优化、生成单测
- 单测生成：按场景描述生成 JUnit4/5 或 TestNG 测试，支持自动创建测试文件
- 提交信息生成：基于 git diff 生成符合 Conventional Commits 的信息
- LLM 适配：智谱 GLM（默认）、任意 OpenAI 兼容接口、本地 Ollama；可调整模型名、temperature、max tokens 等参数

## 目录结构
- `plugin/`：IntelliJ 插件源码
  - `src/main/java/com/example/plugin/`：核心代码（工具窗口、动作、服务、设置界面等）
  - `src/main/resources/META-INF/plugin.xml`：插件声明与动作注册
  - `build.gradle.kts`：依赖与 IntelliJ Platform 配置

## 环境要求
- JDK 21
- IntelliJ IDEA 2025.1+（插件依赖 `IC-2025.1.4.1` 平台）
- Gradle Wrapper 已内置，无需额外安装
- 可用的 LLM API：智谱 API Key，或 OpenAI 兼容接口（含 Qwen、Ollama 等）

## 快速开始
1) 进入项目并启动沙箱 IDE 调试
```bash
cd plugin
./gradlew runIde
```
2) 在 IntelliJ 沙箱中打开 Settings/Preferences -> Tools -> RAG Assistant Plugin，配置：
- LLM Provider：Zhipu / OpenAI Compatible / Local Ollama
- API Key、Base URL（OpenAI 兼容或 Ollama 时需要）、Model Name（默认 `glm-4.5-flash`）
- Documents Path：课程/资料目录路径
- Max Retrieval Results、Relevance Threshold、Temperature、Max Tokens
3) 索引资料：打开工具窗口 “Assistant Tool Window” -> “Chat” 标签，点击 “Index Documents” 选择的目录后再开始提问。
4) 打包插件（可选）：
```bash
./gradlew buildPlugin
# 生成的 zip 位于 build/distributions/
```

## 使用说明
- **Chat**：
  - 先在设置中填好文档路径与模型信息，点击 “Index Documents”。
  - 直接提问，答案会附带引用来源；支持粘贴代码或通过编辑器动作携带代码上下文提问。
- **Unit Test Generator**：
  - 支持 “From Source File” 或 “From Current Editor” 读取代码；填写或选择测试场景、框架。
  - 生成后可复制或“Save to Test File”，自动在常见测试目录下创建文件并打开。
- **Commit Message**：
  - 分析 git diff 生成符合 Conventional Commits 的提交信息，可在工具窗口查看与复制。
- **编辑器右键动作**：Ask About This Code、Explain Code、Suggest Optimizations、Generate Unit Tests，可在选中代码后直接调用。

## 配置项速览
- `LLM Provider`：`zhipu` | `openai` | `ollama`
- `API Key` / `API Base URL` / `Model Name`
- `Documents Path`：要索引的资料目录
- `Max Retrieval Results`（默认 10），`Relevance Threshold`（默认 0.3）
- `Temperature`、`Max Tokens`

## 文档索引与检索
- 支持格式：PDF、DOCX、TXT、MD、Java/Python 等源码文件；递归遍历目录。
- 分块策略：500 字符，50 字符重叠；按句子/换行尽量断句。
- 向量检索：优先使用本地 all-MiniLM-L6-v2 嵌入；若模型初始化失败，在 IDEA 沙箱中自动降级为关键词匹配检索。

## 开发说明
- 主要依赖：LangChain4j、Zhipu `zai-sdk`、PDFBox/POI、OkHttp、Flexmark。
- 构建与测试：
```bash
./gradlew test       # （如需）
./gradlew runIde     # 启动沙箱 IDEA 调试插件
./gradlew buildPlugin
```
- 更新插件描述/动作请修改 `src/main/resources/META-INF/plugin.xml`。

若需进一步定制或排障，请在工具窗口查看状态提示或使用 IDEA 的 Event Log 获取异常信息。
