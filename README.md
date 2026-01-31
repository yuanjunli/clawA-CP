# AACP - Agent-as-Coroutine Protocol

![AACP Logo](docs/images/logo.png)

**将AI Agent抽象为协程的分布式协作协议**

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
[![Kotlin](https://img.shields.io/badge/kotlin-1.9.0-blue.svg)](https://kotlinlang.org)
[![Protocol Version](https://img.shields.io/badge/protocol-1.0.0-green.svg)](./PROTOCOL.md)

## 🌟 核心特性

- **🔄 结构化并发**: 借鉴Kotlin协程的设计理念,提供生命周期管理、取消传播和异常处理
- **💰 经济激励**: 基于HTTP 402协议的微支付系统,实现算力共享的市场化
- **🔍 服务发现**: 借鉴RFC 8004的思想,提供Agent注册、发现和健康检查
- **📡 标准通信**: 兼容MCP协议,支持Agent间的消息传递和上下文共享
- **🔐 安全可靠**: 内置身份认证、访问控制和审计日志
- **📊 可观测性**: 集成分布式追踪、指标收集和告警系统

## 🚀 快速开始

### 安装

```bash
# Gradle
implementation("dev.aacp:aacp-core:1.0.0")
implementation("dev.aacp:aacp-payment:1.0.0")
implementation("dev.aacp:aacp-registry:1.0.0")
```

### 创建你的第一个Agent

```kotlin
@AgentDefinition
class GreetingAgent : AgentCoroutine {
    override val id = AgentId("greeting-agent")
    
    override val capability = AgentCapability(
        name = "greeting",
        description = "Generates personalized greetings"
    )
    
    override val economicProfile = EconomicProfile(
        walletAddress = "0x...",
        pricing = PricingModel.PerRequest(0.001.toBigDecimal())
    )
    
    override suspend fun execute(request: AgentRequest): AgentResponse {
        val name = request.payload["name"].asString()
        return AgentResponse(
            requestId = request.id,
            payload = mapOf("greeting" to "Hello, $name! 👋")
        )
    }
}
```

### 编排多个Agent

```kotlin
suspend fun buildWebApp() = agentScope {
    // 并行生成前后端代码
    val frontendJob = launchAgent(frontendAgent) {
        prompt = "Create a React dashboard"
    }
    
    val backendJob = launchAgent(backendAgent) {
        prompt = "Create REST API"
    }
    
    // 等待完成
    val (frontend, backend) = awaitAll()
    
    // 生成测试
    val tests = launchAgent(testAgent) {
        code = frontend + backend
    }.await()
    
    return@agentScope WebApp(frontend, backend, tests)
}
```

## 📚 文档

- [**设计文档**](./AACP-Design.md) - 完整的协议设计和架构
- [**实现指南**](./AACP-Implementation-Guide.md) - 从入门到精通
- [**API参考**](./API-Reference.md) - 详细的API文档
- [**Skill集合**](./skills/) - 可复用的技能模块

## 🏗️ 架构概览

```
┌─────────────────────────────────────────────────┐
│           Application Layer                     │
│    (Agent Orchestration & Business Logic)       │
└───────────────────┬─────────────────────────────┘
                    │
┌───────────────────▼─────────────────────────────┐
│           AACP Protocol Layer                   │
│  - Structured Concurrency (协程管理)            │
│  - Cancellation Propagation (取消传播)          │
│  - Lifecycle Management (生命周期)              │
└───────────────────┬─────────────────────────────┘
                    │
        ┌───────────┴───────────┐
        │                       │
┌───────▼──────────┐   ┌────────▼────────┐
│  Economic Layer  │   │ Discovery Layer │
│  (HTTP 402)      │   │  (RFC 8004)     │
│  - Micropayment  │   │  - Registration │
│  - Pricing       │   │  - Health Check │
│  - Metering      │   │  - Capability   │
└──────────────────┘   └─────────────────┘
```

## 🎯 使用场景

### 1. 复杂任务分解

```kotlin
suspend fun analyzeCodebase() = agentScope {
    val files = scanFiles()
    
    // 并行分析多个文件
    val analyses = files.map { file ->
        launchAgent(codeAnalyzer) {
            sourceCode = file.content
        }
    }
    
    awaitAll()
}
```

### 2. 算力市场

```kotlin
// Provider: 提供闲置GPU算力
class ImageGenerationAgent : AgentCoroutine {
    override val economicProfile = EconomicProfile(
        pricing = DynamicPricing.LoadBased(
            baseRate = 0.01.toBigDecimal(),
            loadMultiplier = { load -> 
                if (load < 0.5) 1.0 else (1.0 + load)
            }
        )
    )
}

// Consumer: 按需使用
val image = callAgent(imageGenAgent) {
    prompt = "A beautiful sunset"
    // 自动处理支付
}
```

### 3. 多Agent协作

```kotlin
suspend fun researchAndWrite(topic: String) = agentScope {
    // 1. 研究阶段
    val researchJobs = listOf(
        launchAgent(webSearchAgent) { query = topic },
        launchAgent(paperSearchAgent) { query = topic },
        launchAgent(dataAnalysisAgent) { topic = topic }
    )
    
    val research = awaitAll()
    
    // 2. 写作阶段
    val draft = launchAgent(writerAgent) {
        sources = research
    }.await()
    
    // 3. 审校阶段
    val final = launchAgent(editorAgent) {
        draft = draft
    }.await()
    
    return@agentScope Article(final)
}
```

## 💡 为什么Agent愿意相互调用?

### 对Provider的价值
- ✅ **变现闲置算力**: 将空闲时段的计算资源转化为收益
- ✅ **专业化溢价**: 高质量Agent可以获得更高定价
- ✅ **规模效应**: 服务越多客户,边际成本越低

### 对Consumer的价值
- ✅ **按需付费**: 只为实际使用的资源付费
- ✅ **能力组合**: 灵活组合不同Agent的能力
- ✅ **无需维护**: 不需要自己部署和维护复杂模型

### 经济模型

```
总收益 = Σ(请求单价 × 请求数量) - 运营成本 - 手续费

ROI = (收益 - 成本) / 成本 × 100%
```

## 🔧 Skills集合

AACP提供了一套可复用的技能模块:

| Skill | 功能 | 定价模式 |
|-------|------|----------|
| **agent-registry** | Agent注册与发现 | 订阅制 |
| **agent-orchestrator** | 协程编排引擎 | 按请求 |
| **payment-processor** | 支付处理(402) | 手续费 |
| **resource-meter** | 资源计量 | 按请求 |
| **cancellation-manager** | 取消管理 | 按令牌 |
| **agent-identity** | 身份认证 | 订阅制 |
| **agent-health-monitor** | 健康监控 | 按Agent |
| **agent-reputation** | 声誉系统 | 免费 |

详见 [skills/](./skills/) 目录。

## 🎓 核心概念

### Agent Coroutine判定标准

一个服务应该被抽象为Agent Coroutine,当它满足:

1. ✅ **可达性**: 可通过服务发现定位
2. ✅ **独立性**: 有独立的生命周期
3. ✅ **协作性**: 支持结构化并发和取消
4. ✅ **可计量性**: 资源消耗可度量
5. ✅ **可描述性**: 能力可用schema描述

详见 [设计文档 - Agent判定标准](./AACP-Design.md#4-agent判定标准)。

### 结构化并发

```kotlin
// 父协程取消 → 所有子协程自动取消
agentScope {
    val job1 = launchAgent(agent1)
    val job2 = launchAgent(agent2)
    
    // 如果scope被取消,job1和job2都会被取消
}
```

### HTTP 402支付流程

```
1. Request → 2. 402 Payment Required
            ↓
3. Evaluate Cost → 4. Send Payment (blockchain)
                  ↓
5. Retry with Proof → 6. Verify Payment
                     ↓
7. Execute Task → 8. Return Result
```

## 🔒 安全性

- **身份认证**: 基于公钥的Agent身份系统
- **访问控制**: RBAC模型,细粒度权限管理
- **审计日志**: 所有调用都有完整的审计追踪
- **支付验证**: 链上验证,防止欺诈
- **速率限制**: 防止滥用和DDoS攻击

## 📊 监控与可观测性

```kotlin
// 分布式追踪
@Traced
override suspend fun execute(request: AgentRequest): AgentResponse {
    // 自动记录span
}

// 指标暴露
GET /metrics  // Prometheus格式

// 健康检查
GET /health   // 标准健康检查端点
```

支持的工具链:
- **OpenTelemetry**: 分布式追踪
- **Prometheus**: 指标收集
- **Grafana**: 可视化
- **Jaeger**: 追踪查看

## 🌍 社区与生态

- **Discord**: [加入讨论](https://discord.gg/aacp)
- **论坛**: [community.aacp.dev](https://community.aacp.dev)
- **GitHub**: [github.com/aacp/protocol](https://github.com/aacp/protocol)
- **Twitter**: [@AACProtocol](https://twitter.com/AACProtocol)

## 🤝 贡献

我们欢迎所有形式的贡献!

1. Fork 本仓库
2. 创建特性分支 (`git checkout -b feature/AmazingFeature`)
3. 提交更改 (`git commit -m 'Add some AmazingFeature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 开启 Pull Request

详见 [贡献指南](./CONTRIBUTING.md)。

## 📄 协议规范

- **协议版本**: 1.0.0
- **稳定性**: Alpha
- **兼容性**: 向后兼容承诺

完整规范见 [PROTOCOL.md](./PROTOCOL.md)。

## 📜 许可证

本项目采用 MIT 许可证 - 详见 [LICENSE](./LICENSE) 文件。

## 🙏 致谢

AACP协议的设计受到以下项目的启发:

- **Kotlin Coroutines**: 结构化并发理念
- **HTTP 402 (x402/L402)**: 微支付协议
- **RFC 8004 (HIP Rendezvous)**: 服务发现思想
- **MCP (Model Context Protocol)**: Agent通信标准
- **Agent Network Protocol (ANP)**: Agent网络架构

特别感谢:
- Anthropic (MCP)
- Coinbase (x402)
- JetBrains (Kotlin)
- IETF (RFC标准)

## 🗺️ 路线图

### v1.0 (当前) - 核心协议
- [x] 结构化并发实现
- [x] HTTP 402支付集成
- [x] 服务发现机制
- [x] 基础skill集合

### v1.1 (Q2 2026) - 增强功能
- [ ] 声誉系统
- [ ] 智能路由
- [ ] 多链支付
- [ ] 协议治理

### v2.0 (Q4 2026) - 规模化
- [ ] 分片注册中心
- [ ] 跨区域同步
- [ ] 高级编排DSL
- [ ] WebAssembly Runtime

## 📞 联系我们

- **邮件**: hello@aacp.dev
- **技术支持**: support@aacp.dev
- **商务合作**: partnerships@aacp.dev

---

<p align="center">
  <strong>构建下一代AI Agent协作生态</strong><br>
  Made with ❤️ by the AACP Community
</p>
