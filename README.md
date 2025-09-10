# MCP框架 Agent平台

基于Spring Boot的简易MCP (Model-Controller-Processor)框架Agent平台，用于构建LLM应用。

## 项目结构

```
mcp/
├── src/main/java/com/mcp/
│   ├── agent/              // Agent相关
│   │   ├── registry/       // 工具注册
│   │   ├── service/        // Agent服务
│   │   └── tool/           // 工具接口和实现
│   ├── common/             // 通用组件
│   ├── config/             // 配置类
│   ├── controller/         // 控制器
│   ├── model/              // 数据模型
│   │   ├── agent/          // Agent相关模型
│   │   └── llm/            // LLM相关模型
│   └── service/            // 服务接口和实现
└── src/main/resources/
    ├── application.yml     // 应用配置
    └── static/             // 前端静态资源
        ├── css/            // 样式文件
        ├── js/             // JavaScript文件
        └── index.html      // 前端页面
```

## 主要功能

1. LLM服务：封装了与大模型API的交互
2. Agent控制：处理与Agent的交互，使用Plan-and-Execute执行模式
3. 工具注册与调用：支持注册自定义工具，提供统一的调用接口
4. 示例工具：提供了几个简单的工具示例
5. 前端界面：提供了完整的Web交互界面

## Plan-and-Execute执行模式

该框架采用Plan-and-Execute执行模式，执行流程如下：

1. **计划阶段(Plan)**: 系统首先分析用户查询，生成一个详细的执行计划，包含一系列需要执行的步骤
2. **执行阶段(Execute)**: 系统按照计划逐步执行每个步骤，可能包括思考步骤或工具调用步骤
3. **重新规划阶段(Replan)**: 如果执行过程中某个步骤失败，系统会自动重新规划后续步骤
4. **生成回答阶段**: 所有步骤执行完成后，系统汇总结果并生成最终的回答

这种模式的优势：
- 将复杂问题分解为小步骤，更容易处理
- 可以应对执行过程中的错误，通过重新规划保证任务完成
- 思路清晰，每个步骤都有明确的目的

## 示例工具

1. `weather`：天气查询工具（模拟数据）
2. `calculator`：计算器工具
3. `current_time`：当前时间工具

## 前端界面

项目内置了完整的前端界面，包括：

1. **智能代理交互**：可以与Agent进行对话，支持流式响应和普通响应两种模式
2. **工具管理**：查看所有可用工具，查看工具参数定义，测试工具执行
3. **系统设置**：配置LLM API相关参数

### 使用方法

1. 启动应用后，访问 `http://localhost:8080/mcp/` 即可打开前端界面
2. 在智能代理页面输入问题并发送，观察Agent的回答
3. 在工具管理页面可以查看和测试所有注册的工具
4. 在系统设置页面可以配置LLM相关参数

### 界面功能

- **新建会话**：清除当前会话并开始新会话
- **流式响应**：开启/关闭流式响应模式
- **执行计划查看**：查看Agent生成的执行计划和每个步骤的执行状态
- **工具测试**：选择工具并输入参数进行测试

## API接口

### Agent相关

- `POST /mcp/api/agent/send`: 发送消息给Agent，同步返回响应（使用Plan-and-Execute模式）
- `POST /mcp/api/agent/stream`: 发送消息给Agent，流式返回响应（使用Plan-and-Execute模式）
- `GET /mcp/api/agent/plan/{sessionId}`: 获取指定会话的执行计划

### 工具相关

- `GET /mcp/api/tools`: 获取所有可用工具列表
- `GET /mcp/api/tools/schema/{toolName}`: 获取工具参数Schema
- `POST /mcp/api/tools/execute`: 执行指定工具
- `GET /mcp/api/tools/description`: 获取工具描述（用于构建系统提示词）

## 配置说明

在`application.yml`中配置LLM API相关参数：

```yaml
llm:
  api:
    url: http://your-llm-api-endpoint.com/v1/chat
    timeout: 120000
    oa: admin
    token: your-token-here
```

## 如何扩展工具

1. 创建一个类，继承`AbstractAgentTool`
2. 实现必要的方法：`getName()`, `getDescription()`, `getParameterSchema()`, `doExecute()`
3. 在类上添加`@Component`注解，使其自动注册到工具注册表

示例：

```java
@Component
public class MyTool extends AbstractAgentTool {
    @Override
    public String getName() {
        return "my_tool";
    }

    @Override
    public String getDescription() {
        return "这是我的自定义工具";
    }

    @Override
    public String getParameterSchema() {
        return "{\n" +
               "  \"type\": \"object\",\n" +
               "  \"properties\": {\n" +
               "    \"param1\": {\n" +
               "      \"type\": \"string\",\n" +
               "      \"description\": \"参数1的说明\"\n" +
               "    }\n" +
               "  },\n" +
               "  \"required\": [\"param1\"]\n" +
               "}";
    }

    @Override
    protected Object doExecute(Map<String, Object> parameters) throws Exception {
        // 实现工具逻辑
        return buildSuccessResponse("结果");
    }
}
```

## 启动应用

使用Maven构建并启动应用：

```bash
mvn clean package
java -jar target/mcp-0.0.1-SNAPSHOT.jar
```

或直接在IDE中运行`McpApplication`类。

启动后，访问 `http://localhost:8080/mcp/` 打开前端界面。

## 测试接口

可以使用Postman或curl测试接口：

```bash
# 发送消息给Agent（使用Plan-and-Execute模式）
curl -X POST http://localhost:8080/mcp/api/agent/send \
  -H "Content-Type: application/json" \
  -d '{"userMessage":"请帮我查询北京的天气，并告诉我现在的时间"}'

# 获取指定会话的执行计划
curl -X GET http://localhost:8080/mcp/api/agent/plan/your-session-id

# 执行工具
curl -X POST http://localhost:8080/mcp/api/tools/execute \
  -H "Content-Type: application/json" \
  -d '{"toolName":"weather","parameters":{"city":"北京"}}'
```