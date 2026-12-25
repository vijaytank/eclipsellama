# NakshAstra Architectural Report

> **Generated at**: Antigravity IDE mapping

## 🏆 High-Impact Files
These files have the highest centrality (PageRank) and are critical to the system architecture.

- [src/com/eclipsellama/plugin/preferences/EclipseLlamaPreferences.java](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/preferences/EclipseLlamaPreferences.java) (Score: 0.0333)
- [src/com/eclipsellama/plugin/ui/chat/ChatView.java](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/ui/chat/ChatView.java) (Score: 0.0311)
- [src/com/eclipsellama/plugin/core/ClientProvider.java](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/core/ClientProvider.java) (Score: 0.0225)
- [src/com/eclipsellama/plugin/core/ChatMessage.java](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/core/ChatMessage.java) (Score: 0.0223)
- [src/com/eclipsellama/plugin/search/SearchResult.java](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/search/SearchResult.java) (Score: 0.0212)
- [src/com/eclipsellama/plugin/mcp/McpServerConfig.java](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/mcp/McpServerConfig.java) (Score: 0.0211)
- [src/com/eclipsellama/plugin/core/OllamaClient.java](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/core/OllamaClient.java) (Score: 0.0209)
- [src/com/eclipsellama/plugin/core/OpenAIClient.java](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/core/OpenAIClient.java) (Score: 0.0207)
- [src/com/eclipsellama/plugin/core/LLMClient.java](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/core/LLMClient.java) (Score: 0.0206)
- [src/com/eclipsellama/plugin/search/parser/DuckDuckGoHtmlParser.java](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/search/parser/DuckDuckGoHtmlParser.java) (Score: 0.0206)

## 🧬 High-Impact Symbols
These class and function abstractions are the key logical hubs of the system.

- [load](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/preferences/EclipseLlamaPreferences.java#L82-L117) (method in `src/com/eclipsellama/plugin/preferences/EclipseLlamaPreferences.java` · Score: 1.0000)
- [getConfigFile](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/preferences/EclipseLlamaPreferences.java#L75-L77) (method in `src/com/eclipsellama/plugin/preferences/EclipseLlamaPreferences.java` · Score: 0.9161)
- [getConfigDir](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/preferences/EclipseLlamaPreferences.java#L68-L70) (method in `src/com/eclipsellama/plugin/preferences/EclipseLlamaPreferences.java` · Score: 0.8222)
- [execute](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/api/RetryPolicy.java#L39-L69) (method in `src/com/eclipsellama/plugin/api/RetryPolicy.java` · Score: 0.3430)
- [RetryPolicy](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/api/RetryPolicy.java#L11-L70) (class in `src/com/eclipsellama/plugin/api/RetryPolicy.java` · Score: 0.3386)
- [EclipseLlamaPreferences](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/preferences/EclipseLlamaPreferences.java#L15-L430) (class in `src/com/eclipsellama/plugin/preferences/EclipseLlamaPreferences.java` · Score: 0.3325)
- [ChatMessage](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/core/ChatMessage.java#L6-L66) (class in `src/com/eclipsellama/plugin/core/ChatMessage.java` · Score: 0.2601)
- [dispose](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/ui/chat/ChatStyles.java#L265-L293) (method in `src/com/eclipsellama/plugin/ui/chat/ChatStyles.java` · Score: 0.2425)
- [getEndpoint](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/preferences/EclipseLlamaPreferences.java#L143-L146) (method in `src/com/eclipsellama/plugin/preferences/EclipseLlamaPreferences.java` · Score: 0.2137)
- [root](file:///E:/Projects/eclipsellama/src/com/eclipsellama/plugin/security/SecurePrefsStore.java#L152-L157) (method in `src/com/eclipsellama/plugin/security/SecurePrefsStore.java` · Score: 0.1755)

## 📦 Module Communities (Louvain)
The following clusters represent tightly-coupled functional modules detected in the graph.

### Module 1: src Cluster
- **Size**: 18 nodes
- **Key Files**: src/com/eclipsellama/plugin/core/ChatMessage.java, src/com/eclipsellama/plugin/handlers/DocumentCodeHandler.java, src/com/eclipsellama/plugin/handlers/GenerateTestsHandler.java, src/com/eclipsellama/plugin/search/WebSearchRouter.java, src/com/eclipsellama/plugin/handlers/ConvertCodeHandler.java...

### Module 2: test Cluster
- **Size**: 17 nodes
- **Key Files**: test/com/eclipsellama/plugin/context/ModelRouterTest.java, test/com/eclipsellama/plugin/context/CodeContextCollectorTest.java, test/com/eclipsellama/plugin/mcp/McpServerRegistryTest.java, test/com/eclipsellama/plugin/security/SecurePrefsStoreTest.java, test/com/eclipsellama/plugin/mcp/McpProviderTest.java...

### Module 3: src Cluster
- **Size**: 13 nodes
- **Key Files**: src/com/eclipsellama/plugin/api/RetryPolicy.java, src/com/eclipsellama/plugin/preferences/McpServerStore.java, src/com/eclipsellama/plugin/api/LlmProvider.java, src/com/eclipsellama/plugin/api/LlmException.java, src/com/eclipsellama/plugin/core/OllamaClient.java...

### Module 4: src Cluster
- **Size**: 11 nodes
- **Key Files**: src/com/eclipsellama/plugin/setup/SetupWizardDialog.java, src/com/eclipsellama/plugin/preferences/EclipseLlamaPreferences.java, src/com/eclipsellama/plugin/handlers/GenerateCommitHandler.java, src/com/eclipsellama/plugin/mcp/SseMcpConnection.java, src/com/eclipsellama/plugin/preferences/EclipseLlamaPreferencePage.java...

### Module 5: src Cluster
- **Size**: 5 nodes
- **Key Files**: src/com/eclipsellama/plugin/search/BuiltInSearchProvider.java, test/com/eclipsellama/plugin/search/BuiltInSearchProviderTest.java, test/com/eclipsellama/plugin/search/parser/DuckDuckGoHtmlParserTest.java, src/com/eclipsellama/plugin/search/SearchResult.java, src/com/eclipsellama/plugin/search/parser/DuckDuckGoHtmlParser.java


## ⚠️ Blast Radius Warnings
Modifying the 'God Nodes' listed above will impact the majority of the modules listed in this report. Exercise caution.

---
*Report generated by NakshAstraMCP Knowledge Mapping Engine.*