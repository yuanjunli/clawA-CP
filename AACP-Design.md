# AACP (Agent-as-Coroutine Protocol) 设计文档

## 1. 概述

AACP是一个将AI Agent抽象为协程的分布式协作协议,它结合了结构化并发、支付激励和服务发现机制,使得多个Agent能够像Kotlin协程一样进行高效、可控的协作。

### 1.1 核心理念

```
Agent = Coroutine + Capability + Economic Identity
```

- **Coroutine**: 生命周期管理、结构化并发、取消传播
- **Capability**: Agent的能力描述与技能集合
- **Economic Identity**: 基于402协议的支付身份和算力定价

## 2. 协议架构

### 2.1 四层架构

```
┌─────────────────────────────────────────────────┐
│  Application Layer (Agent Orchestration)        │
│  - 业务逻辑编排                                  │
│  - 协程作用域管理                                │
└─────────────────────────────────────────────────┘
                      ↓
┌─────────────────────────────────────────────────┐
│  Protocol Layer (AACP Core)                     │
│  - 协程生命周期协议                              │
│  - 结构化并发控制                                │
│  - 取消令牌传播                                  │
└─────────────────────────────────────────────────┘
                      ↓
┌─────────────────────────────────────────────────┐
│  Economic Layer (402 Payment)                   │
│  - 算力定价                                      │
│  - 微支付结算                                    │
│  - 资源计量                                      │
└─────────────────────────────────────────────────┘
                      ↓
┌─────────────────────────────────────────────────┐
│  Discovery Layer (Service Registry)             │
│  - Agent注册与发现                               │
│  - 能力声明                                      │
│  - 健康检查                                      │
└─────────────────────────────────────────────────┘
```

## 3. 核心概念定义

### 3.1 Agent Coroutine

```kotlin
interface AgentCoroutine {
    val id: AgentId                          // 唯一标识
    val scope: CoroutineScope                // 协程作用域
    val capability: AgentCapability          // 能力描述
    val economicProfile: EconomicProfile     // 经济配置
    
    suspend fun execute(request: AgentRequest): AgentResponse
    fun cancel(reason: CancellationReason)   // 取消操作
}
```

### 3.2 Structured Concurrency (结构化并发)

```kotlin
interface AgentScope {
    // 启动子Agent(子协程)
    suspend fun launchAgent(
        agent: AgentCoroutine,
        mode: LaunchMode = LaunchMode.PARALLEL
    ): AgentJob
    
    // 等待所有子Agent完成
    suspend fun awaitAll(): List<AgentResponse>
    
    // 取消整个作用域
    fun cancelScope(reason: CancellationReason)
    
    // 异常处理器
    val exceptionHandler: CoroutineExceptionHandler
}
```

### 3.3 Economic Profile (经济配置)

```kotlin
data class EconomicProfile(
    val walletAddress: String,              // 钱包地址
    val pricing: PricingModel,              // 定价模型
    val acceptedCurrencies: List<Currency>, // 接受的货币
    val minPayment: Decimal,                // 最小支付金额
    val paymentTimeout: Duration            // 支付超时
)

sealed class PricingModel {
    data class PerToken(val rate: Decimal) : PricingModel()
    data class PerRequest(val rate: Decimal) : PricingModel()
    data class PerSecond(val rate: Decimal) : PricingModel()
    data class Subscription(val monthlyRate: Decimal) : PricingModel()
}
```

## 4. Agent判定标准(基于RFC 8004思想)

### 4.1 Agent Coroutine判定标准

一个服务应该被抽象为Agent Coroutine当且仅当它满足以下条件:

#### 4.1.1 可达性(Reachability) - 借鉴RFC 8004
```
✓ 服务具有稳定的发现机制(域名、服务ID或注册中心地址)
✓ 即使底层IP变化,仍可通过服务发现定位
✓ 支持健康检查和状态查询
```

#### 4.1.2 独立性(Autonomy)
```
✓ 拥有独立的执行上下文和生命周期
✓ 可以独立启动、暂停、恢复和取消
✓ 不依赖父级的实现细节
```

#### 4.1.3 协作性(Cooperability)
```
✓ 支持结构化并发(可作为子协程运行)
✓ 响应取消信号(CancellationToken)
✓ 可以与其他Agent通过标准协议通信
```

#### 4.1.4 经济可计量性(Economic Measurability)
```
✓ 资源消耗可度量(token数、计算时间、内存等)
✓ 可定义清晰的定价模型
✓ 支持按使用付费或订阅模式
```

#### 4.1.5 能力可描述性(Capability Describability)
```
✓ 能力可用结构化格式描述(输入/输出schema)
✓ 支持能力版本管理
✓ 提供能力元数据(性能指标、限制等)
```

### 4.2 判定流程图

```
服务S
  │
  ├─> 是否可通过服务发现定位? ──No──> 不是Agent Coroutine
  │         │
  │        Yes
  │         ↓
  ├─> 是否有独立生命周期? ──No──> 考虑作为函数/工具
  │         │
  │        Yes
  │         ↓
  ├─> 是否支持结构化取消? ──No──> 需要增加取消支持
  │         │
  │        Yes
  │         ↓
  ├─> 资源消耗可度量? ──No──> 无法参与经济激励
  │         │
  │        Yes
  │         ↓
  └─> ✓ 可抽象为Agent Coroutine
```

### 4.3 示例分析

#### ✅ 适合抽象为Agent Coroutine的服务

| 服务类型 | 理由 |
|---------|------|
| **代码生成Agent** | 独立任务、可取消、按token计费 |
| **图像识别Agent** | 异步处理、可度量、有明确能力边界 |
| **数据分析Agent** | 长时运行、可暂停恢复、资源可计量 |
| **搜索Agent** | 并发友好、可组合、按请求计费 |

#### ❌ 不适合抽象为Agent Coroutine的服务

| 服务类型 | 理由 |
|---------|------|
| **纯函数工具** | 无状态、无需生命周期管理、同步调用更合适 |
| **数据库连接池** | 基础设施、非自治、无独立任务语义 |
| **配置服务** | 简单查询、无需并发控制、不涉及计算资源 |

## 5. 协议消息格式

### 5.1 Agent注册消息 (基于RFC 8004扩展)

```json
{
  "protocol": "AACP/1.0",
  "messageType": "AGENT_REGISTER",
  "agent": {
    "id": "agent-code-gen-001",
    "name": "CodeGenerationAgent",
    "version": "1.2.3",
    "endpoint": "https://agent.example.com/code-gen",
    "capability": {
      "description": "Generate code from natural language",
      "inputSchema": {
        "type": "object",
        "properties": {
          "prompt": { "type": "string" },
          "language": { "type": "string" }
        }
      },
      "outputSchema": {
        "type": "object",
        "properties": {
          "code": { "type": "string" },
          "confidence": { "type": "number" }
        }
      },
      "constraints": {
        "maxTokens": 8000,
        "supportedLanguages": ["python", "java", "typescript"]
      }
    },
    "economicProfile": {
      "walletAddress": "0x742d35Cc6634C0532925a3b844Bc9e7595f0bEb",
      "pricingModel": {
        "type": "PER_TOKEN",
        "rate": "0.00001",
        "currency": "USDC"
      },
      "minPayment": "0.001"
    },
    "healthCheck": {
      "endpoint": "/health",
      "interval": "30s"
    }
  }
}
```

### 5.2 Agent调用消息 (结构化并发)

```json
{
  "protocol": "AACP/1.0",
  "messageType": "AGENT_INVOKE",
  "correlation": {
    "requestId": "req-12345",
    "parentAgentId": "orchestrator-001",
    "scopeId": "scope-abc",
    "cancellationToken": "cancel-token-xyz"
  },
  "target": {
    "agentId": "agent-code-gen-001"
  },
  "payload": {
    "prompt": "Write a function to calculate fibonacci",
    "language": "python"
  },
  "payment": {
    "transactionHash": "0x1234...",
    "amount": "0.002",
    "currency": "USDC",
    "timestamp": "2026-02-01T10:30:00Z"
  },
  "concurrencyControl": {
    "launchMode": "PARALLEL",
    "timeout": "30s",
    "priority": "NORMAL"
  }
}
```

### 5.3 取消传播消息

```json
{
  "protocol": "AACP/1.0",
  "messageType": "AGENT_CANCEL",
  "scopeId": "scope-abc",
  "cancellationToken": "cancel-token-xyz",
  "reason": {
    "code": "PARENT_CANCELLED",
    "message": "Parent orchestrator was cancelled by user",
    "timestamp": "2026-02-01T10:35:00Z"
  },
  "propagation": {
    "recursive": true,
    "affectedAgents": [
      "agent-code-gen-001",
      "agent-test-gen-002"
    ]
  }
}
```

### 5.4 HTTP 402 支付请求响应

```http
HTTP/1.1 402 Payment Required
Content-Type: application/json
X-AACP-Payment-Protocol: x402

{
  "protocol": "AACP/1.0",
  "paymentRequired": true,
  "agentId": "agent-code-gen-001",
  "estimatedCost": {
    "amount": "0.002",
    "currency": "USDC",
    "breakdown": {
      "baseRate": "0.00001",
      "estimatedTokens": 200,
      "total": "0.002"
    }
  },
  "paymentAddress": "0x742d35Cc6634C0532925a3b844Bc9e7595f0bEb",
  "acceptedCurrencies": ["USDC", "DAI"],
  "paymentTimeout": "60s",
  "retryWithProof": {
    "header": "X-Payment-Proof",
    "format": "blockchain-transaction-hash"
  }
}
```

## 6. 结构化并发特性实现

### 6.1 父子关系管理

```kotlin
class AgentScopeImpl : AgentScope {
    private val childJobs = mutableListOf<AgentJob>()
    private val cancellationToken = CancellationTokenSource()
    
    override suspend fun launchAgent(
        agent: AgentCoroutine,
        mode: LaunchMode
    ): AgentJob {
        val job = when (mode) {
            LaunchMode.PARALLEL -> scope.async {
                agent.execute(request)
            }
            LaunchMode.SEQUENTIAL -> scope.launch {
                agent.execute(request)
            }
        }
        
        childJobs.add(job)
        
        // 监听父级取消
        cancellationToken.token.register {
            job.cancel(CancellationReason.ParentCancelled)
        }
        
        return job
    }
    
    override fun cancelScope(reason: CancellationReason) {
        cancellationToken.cancel()
        childJobs.forEach { it.cancel(reason) }
    }
}
```

### 6.2 异常传播

```kotlin
val exceptionHandler = CoroutineExceptionHandler { _, exception ->
    when (exception) {
        is AgentExecutionException -> {
            // 根据策略决定是否取消其他子Agent
            if (exception.isCritical) {
                cancelScope(CancellationReason.SiblingFailed(exception))
            } else {
                logError(exception)
            }
        }
        is PaymentFailedException -> {
            // 支付失败,取消整个作用域
            cancelScope(CancellationReason.PaymentFailed(exception))
        }
        else -> {
            // 默认取消策略
            cancelScope(CancellationReason.UnexpectedException(exception))
        }
    }
}
```

### 6.3 协程内启动多个Agent

```kotlin
suspend fun complexTask() = agentScope {
    // 并行启动多个子Agent
    val codeGenJob = launchAgent(codeGenerationAgent)
    val testGenJob = launchAgent(testGenerationAgent)
    val reviewJob = launchAgent(codeReviewAgent)
    
    try {
        // 等待所有完成
        val results = awaitAll()
        processResults(results)
    } catch (e: CancellationException) {
        // 任何一个失败,所有都被取消
        handleCancellation(e)
    }
}
```

## 7. 算力共享与经济激励

### 7.1 为什么Agent愿意相互调用?

#### 7.1.1 经济激励模型

```
Provider Agent (提供算力)
  ↓
收益 = Σ(请求数 × 单价) - 成本
  ↑
激励: 闲置算力变现、规模效应、专业化溢价

Consumer Agent (消费算力)
  ↓
效益 = 任务价值 - 支付成本
  ↑
激励: 按需使用、无需维护、能力组合
```

#### 7.1.2 支付流程(基于HTTP 402)

```
1. Consumer Agent发起请求
   ↓
2. Provider Agent返回402 + 定价信息
   ↓
3. Consumer Agent评估成本效益
   ↓
4. 如果接受,发起链上支付(微支付)
   ↓
5. 获得支付凭证(transaction hash)
   ↓
6. 重试请求,携带支付凭证
   ↓
7. Provider Agent验证支付
   ↓
8. 执行任务并返回结果
```

#### 7.1.3 定价策略

```kotlin
sealed class DynamicPricing {
    // 负载定价
    data class LoadBased(
        val baseRate: Decimal,
        val loadMultiplier: (currentLoad: Float) -> Decimal
    ) : DynamicPricing()
    
    // 拍卖定价
    data class Auction(
        val reservePrice: Decimal,
        val biddingDuration: Duration
    ) : DynamicPricing()
    
    // 订阅折扣
    data class Subscription(
        val payAsYouGoRate: Decimal,
        val subscriptionRate: Decimal,
        val discount: Percent
    ) : DynamicPricing()
    
    // 质量激励
    data class QualityBased(
        val baseRate: Decimal,
        val qualityBonus: (quality: Float) -> Decimal
    ) : DynamicPricing()
}
```

### 7.2 资源计量

```kotlin
data class ResourceMetrics(
    val computeTime: Duration,          // 计算时间
    val tokenCount: Int,                // Token数量
    val memoryUsed: Bytes,              // 内存使用
    val apiCalls: Int,                  // API调用次数
    val storageUsed: Bytes,             // 存储使用
    val customMetrics: Map<String, Any> // 自定义指标
)

interface ResourceMeter {
    fun startMeasurement(requestId: String)
    fun recordMetric(requestId: String, metric: String, value: Any)
    fun stopMeasurement(requestId: String): ResourceMetrics
    fun calculateCost(metrics: ResourceMetrics, pricing: PricingModel): Decimal
}
```

## 8. 服务发现与健康检查

### 8.1 Agent注册中心

```kotlin
interface AgentRegistry {
    // 注册Agent
    suspend fun register(agent: AgentCoroutine): RegistrationResult
    
    // 发现Agent(按能力)
    suspend fun discover(capability: CapabilityQuery): List<AgentInfo>
    
    // 健康检查
    suspend fun healthCheck(agentId: AgentId): HealthStatus
    
    // 注销
    suspend fun unregister(agentId: AgentId)
}

data class CapabilityQuery(
    val requiredCapabilities: List<String>,
    val preferredPricing: PricingPreference?,
    val maxLatency: Duration?,
    val minQuality: Float?
)
```

### 8.2 服务发现流程(基于RFC 8004思想)

```
1. Agent启动 → 向Registry注册
   ├─ 提供能力描述
   ├─ 提供经济配置
   └─ 提供健康检查端点

2. Orchestrator需要某能力
   ↓
3. 查询Registry(按能力匹配)
   ↓
4. Registry返回候选Agent列表
   ↓
5. Orchestrator评估候选者
   ├─ 能力匹配度
   ├─ 价格接受度
   ├─ 服务质量(SLA)
   └─ 当前负载

6. 选择最优Agent
   ↓
7. 建立连接并启动协程
```

## 9. 安全性与治理

### 9.1 身份认证

```kotlin
interface AgentIdentity {
    val agentId: AgentId
    val publicKey: PublicKey
    val certificate: X509Certificate?
    
    fun sign(message: ByteArray): Signature
    fun verify(message: ByteArray, signature: Signature): Boolean
}
```

### 9.2 授权策略

```kotlin
data class AccessPolicy(
    val allowedCallers: Set<AgentId>,
    val requiredCapabilities: Set<String>,
    val rateLimit: RateLimit?,
    val quotaLimit: QuotaLimit?
)
```

### 9.3 审计日志

```kotlin
data class AgentInvocationLog(
    val requestId: String,
    val timestamp: Instant,
    val callerAgentId: AgentId,
    val targetAgentId: AgentId,
    val payload: String,
    val response: String,
    val metrics: ResourceMetrics,
    val cost: Decimal,
    val paymentHash: String?
)
```

## 10. 实现技术栈建议

### 10.1 语言与框架
- **Kotlin + Coroutines**: 核心协程实现
- **Ktor**: HTTP服务器/客户端
- **gRPC**: 高性能RPC(可选)

### 10.2 区块链集成
- **Web3j/Web3.kt**: 以太坊集成
- **Stablecoin**: USDC/DAI支付
- **Layer 2**: Polygon/Arbitrum降低Gas费

### 10.3 服务发现
- **Consul/etcd**: 服务注册中心
- **Kubernetes Service Discovery**: 云原生环境

### 10.4 监控与可观测性
- **OpenTelemetry**: 分布式追踪
- **Prometheus**: 指标收集
- **Grafana**: 可视化

## 11. 使用示例

### 11.1 定义一个Agent Coroutine

```kotlin
class CodeGenerationAgent : AgentCoroutine {
    override val id = AgentId("code-gen-001")
    override val scope = CoroutineScope(Dispatchers.Default)
    
    override val capability = AgentCapability(
        name = "code-generation",
        description = "Generate code from natural language",
        inputSchema = /* JSON Schema */,
        outputSchema = /* JSON Schema */
    )
    
    override val economicProfile = EconomicProfile(
        walletAddress = "0x...",
        pricing = PricingModel.PerToken(rate = 0.00001.toBigDecimal()),
        acceptedCurrencies = listOf(Currency.USDC)
    )
    
    override suspend fun execute(request: AgentRequest): AgentResponse {
        // 检查支付
        verifyPayment(request.payment)
        
        // 执行生成
        val code = generateCode(request.payload)
        
        // 返回结果
        return AgentResponse(
            requestId = request.id,
            payload = code,
            metrics = currentMetrics
        )
    }
    
    override fun cancel(reason: CancellationReason) {
        scope.cancel()
    }
}
```

### 11.2 编排多个Agent

```kotlin
suspend fun buildFeature(specification: String) = agentScope {
    // 1. 代码生成(并行)
    val frontendJob = launchAgent(frontendCodeAgent) {
        prompt = "Generate React component for: $specification"
    }
    
    val backendJob = launchAgent(backendCodeAgent) {
        prompt = "Generate API endpoint for: $specification"
    }
    
    // 等待代码生成完成
    val (frontendCode, backendCode) = awaitAll()
    
    // 2. 测试生成(依赖代码生成结果)
    val testJob = launchAgent(testGenerationAgent) {
        code = frontendCode + backendCode
    }
    
    // 3. 代码审查(依赖所有代码)
    val reviewJob = launchAgent(codeReviewAgent) {
        code = frontendCode + backendCode + testJob.await()
    }
    
    // 返回最终结果
    return@agentScope FeatureBundle(
        frontend = frontendCode,
        backend = backendCode,
        tests = testJob.await(),
        review = reviewJob.await()
    )
}
```

### 11.3 处理支付

```kotlin
suspend fun callPaidAgent(agent: AgentCoroutine, request: AgentRequest): AgentResponse {
    // 第一次调用,获取定价
    val initialResponse = httpClient.post(agent.endpoint) {
        setBody(request)
    }
    
    if (initialResponse.status == HttpStatusCode.PaymentRequired) {
        val paymentInfo = initialResponse.body<PaymentInfo>()
        
        // 评估成本
        if (paymentInfo.estimatedCost > maxBudget) {
            throw BudgetExceededException()
        }
        
        // 执行链上支付
        val txHash = wallet.sendPayment(
            to = paymentInfo.paymentAddress,
            amount = paymentInfo.estimatedCost,
            currency = paymentInfo.acceptedCurrencies.first()
        )
        
        // 等待确认
        wallet.waitForConfirmation(txHash)
        
        // 重试请求,携带支付凭证
        return httpClient.post(agent.endpoint) {
            setBody(request)
            header("X-Payment-Proof", txHash)
        }.body()
    }
    
    return initialResponse.body()
}
```

## 12. 未来扩展

### 12.1 声誉系统
- Agent质量评分
- 历史成功率
- 用户评价

### 12.2 智能路由
- 基于成本优化的Agent选择
- 负载均衡
- 故障转移

### 12.3 协议治理
- 协议升级机制
- 社区投票
- 版本兼容性

### 12.4 跨链支付
- 多链支持
- 跨链桥集成
- 统一支付接口

## 13. 总结

AACP协议通过将Agent抽象为协程,结合经济激励和服务发现,构建了一个去中心化的Agent协作生态系统。其核心优势包括:

1. ✅ **结构化并发**: 生命周期管理、取消传播、异常处理
2. ✅ **经济激励**: 基于402协议的算力市场
3. ✅ **服务发现**: 基于RFC 8004思想的Agent注册与发现
4. ✅ **可组合性**: Agent可以像函数一样被调用和组合
5. ✅ **可扩展性**: 支持大规模分布式Agent网络

该协议为构建下一代AI Agent协作系统提供了坚实的基础。
