# AACP实现指南

## 1. 快速开始

### 1.1 环境准备

```bash
# 安装依赖
./gradlew build

# 启动注册中心
docker-compose up -d consul postgres redis

# 配置区块链网络
export WEB3_PROVIDER_URL="https://polygon-rpc.com"
export WALLET_PRIVATE_KEY="your-private-key"
```

### 1.2 创建第一个Agent Coroutine

```kotlin
// 1. 定义Agent
@AgentDefinition
class MyFirstAgent : AgentCoroutine {
    override val id = AgentId("my-first-agent")
    
    override val capability = AgentCapability(
        name = "hello-world",
        description = "Returns a greeting message",
        inputSchema = JsonSchema.obj {
            property("name", JsonSchema.string())
        },
        outputSchema = JsonSchema.obj {
            property("message", JsonSchema.string())
        }
    )
    
    override val economicProfile = EconomicProfile(
        walletAddress = System.getenv("AGENT_WALLET"),
        pricing = PricingModel.PerRequest(0.001.toBigDecimal()),
        acceptedCurrencies = listOf(Currency.USDC)
    )
    
    override suspend fun execute(request: AgentRequest): AgentResponse {
        val name = request.payload["name"].asString()
        return AgentResponse(
            requestId = request.id,
            payload = mapOf("message" to "Hello, $name!")
        )
    }
}

// 2. 注册Agent
suspend fun main() {
    val agent = MyFirstAgent()
    val registry = AgentRegistry.connect("consul://localhost:8500")
    
    registry.register(agent)
    println("Agent registered successfully!")
    
    // 保持运行
    agent.serve()
}
```

### 1.3 调用Agent

```kotlin
suspend fun callAgent() {
    val orchestrator = AgentOrchestrator()
    
    val response = orchestrator.agentScope {
        val agent = discover(CapabilityQuery(
            requiredCapabilities = listOf("hello-world")
        )).first()
        
        launchAgent(agent) {
            payload = mapOf("name" to "Alice")
        }.await()
    }
    
    println(response.payload["message"])  // "Hello, Alice!"
}
```

## 2. 结构化并发实践

### 2.1 并行执行多个Agent

```kotlin
suspend fun parallelExecution() = agentScope {
    // 同时启动3个Agent
    val job1 = launchAgent(codeGenAgent) { /* ... */ }
    val job2 = launchAgent(testGenAgent) { /* ... */ }
    val job3 = launchAgent(reviewAgent) { /* ... */ }
    
    // 等待所有完成
    val results = awaitAll()
    
    results.forEach { result ->
        println("Result: ${result.payload}")
    }
}
```

### 2.2 顺序执行依赖任务

```kotlin
suspend fun sequentialExecution() = agentScope {
    // 1. 生成代码
    val codeResult = launchAgent(codeGenAgent, SEQUENTIAL) {
        prompt = "Generate a REST API"
    }.await()
    
    // 2. 基于生成的代码编写测试
    val testResult = launchAgent(testGenAgent, SEQUENTIAL) {
        code = codeResult.payload["code"]
    }.await()
    
    // 3. 执行测试
    val testRunResult = launchAgent(testRunnerAgent, SEQUENTIAL) {
        tests = testResult.payload["tests"]
    }.await()
}
```

### 2.3 取消传播

```kotlin
suspend fun cancellationExample() = agentScope {
    try {
        val job1 = launchAgent(longRunningAgent) { /* ... */ }
        val job2 = launchAgent(anotherAgent) { /* ... */ }
        
        // 如果job1失败,job2会自动取消
        awaitAll()
    } catch (e: CancellationException) {
        println("Scope cancelled: ${e.reason}")
        // 清理资源
        cleanup()
    }
}
```

### 2.4 超时控制

```kotlin
suspend fun withTimeout() = agentScope {
    withTimeout(30.seconds) {
        val result = launchAgent(slowAgent) { /* ... */ }.await()
    }
}
```

## 3. 支付集成

### 3.1 作为Provider接收支付

```kotlin
class PaidAgent : AgentCoroutine {
    override suspend fun execute(request: AgentRequest): AgentResponse {
        // 1. 检查是否包含支付凭证
        val paymentProof = request.headers["X-Payment-Proof"]
        
        if (paymentProof == null) {
            // 返回402要求支付
            throw PaymentRequiredException(
                estimatedCost = estimateCost(request),
                paymentAddress = economicProfile.walletAddress
            )
        }
        
        // 2. 验证支付
        val payment = paymentProcessor.verifyPayment(
            transactionHash = paymentProof,
            expectedAmount = estimateCost(request),
            expectedRecipient = economicProfile.walletAddress
        )
        
        if (!payment.isValid) {
            throw InvalidPaymentException("Payment verification failed")
        }
        
        // 3. 执行任务
        val result = performWork(request)
        
        // 4. 返回结果
        return AgentResponse(
            requestId = request.id,
            payload = result
        )
    }
    
    private fun estimateCost(request: AgentRequest): Decimal {
        return when (economicProfile.pricing) {
            is PricingModel.PerToken -> {
                val estimatedTokens = estimateTokens(request)
                estimatedTokens * pricing.rate
            }
            is PricingModel.PerRequest -> pricing.rate
            else -> 0.001.toBigDecimal()
        }
    }
}
```

### 3.2 作为Consumer支付调用

```kotlin
suspend fun callPaidAgent() {
    val agent = registry.discover(/* query */).first()
    
    try {
        val response = orchestrator.launchAgent(agent) {
            payload = /* ... */
        }.await()
    } catch (e: PaymentRequiredException) {
        // 自动处理支付
        val txHash = wallet.sendPayment(
            to = e.paymentAddress,
            amount = e.estimatedCost,
            currency = Currency.USDC
        )
        
        // 等待确认
        wallet.waitForConfirmation(txHash, confirmations = 3)
        
        // 重试请求
        val response = orchestrator.launchAgent(agent) {
            payload = /* ... */
            headers["X-Payment-Proof"] = txHash
        }.await()
    }
}
```

### 3.3 预算控制

```kotlin
suspend fun withBudgetControl() = agentScope {
    val budget = Budget(
        maxAmount = 10.toBigDecimal(),
        currency = Currency.USDC
    )
    
    withBudget(budget) {
        // 所有Agent调用的累计成本不超过预算
        val job1 = launchAgent(agent1) { /* ... */ }
        val job2 = launchAgent(agent2) { /* ... */ }
        val job3 = launchAgent(agent3) { /* ... */ }
        
        awaitAll()
    }
    
    println("Total spent: ${budget.spent}")
}
```

## 4. 服务发现最佳实践

### 4.1 智能Agent选择

```kotlin
suspend fun selectBestAgent(capability: String): AgentInfo {
    val candidates = registry.discover(CapabilityQuery(
        requiredCapabilities = listOf(capability)
    ))
    
    // 综合评分选择最佳Agent
    return candidates.maxByOrNull { agent ->
        val quality = agent.qualityScore * 0.4
        val price = (1.0 - agent.normalizedPrice) * 0.3
        val speed = (1.0 - agent.normalizedLatency) * 0.2
        val reputation = agent.reputationScore * 0.1
        
        quality + price + speed + reputation
    } ?: throw NoAgentAvailableException(capability)
}
```

### 4.2 故障转移

```kotlin
suspend fun callWithFailover(capability: String, request: AgentRequest): AgentResponse {
    val candidates = registry.discover(CapabilityQuery(
        requiredCapabilities = listOf(capability)
    ))
    
    for (agent in candidates) {
        try {
            return orchestrator.launchAgent(agent) {
                payload = request.payload
                timeout = 30.seconds
            }.await()
        } catch (e: Exception) {
            logger.warn("Agent ${agent.id} failed, trying next...", e)
            continue
        }
    }
    
    throw AllAgentsFailedException(capability)
}
```

### 4.3 负载均衡

```kotlin
class LoadBalancedAgentPool(
    private val capability: String,
    private val strategy: LoadBalancingStrategy = LoadBalancingStrategy.ROUND_ROBIN
) {
    private val agents = mutableListOf<AgentInfo>()
    private var currentIndex = 0
    
    suspend fun refresh() {
        agents.clear()
        agents.addAll(registry.discover(CapabilityQuery(
            requiredCapabilities = listOf(capability)
        )).filter { it.healthStatus == HealthStatus.HEALTHY })
    }
    
    fun nextAgent(): AgentInfo {
        return when (strategy) {
            LoadBalancingStrategy.ROUND_ROBIN -> {
                val agent = agents[currentIndex % agents.size]
                currentIndex++
                agent
            }
            LoadBalancingStrategy.LEAST_LOADED -> {
                agents.minByOrNull { it.currentLoad } ?: throw NoAgentAvailableException()
            }
            LoadBalancingStrategy.RANDOM -> {
                agents.random()
            }
        }
    }
}
```

## 5. 监控与可观测性

### 5.1 添加追踪

```kotlin
@Traced
override suspend fun execute(request: AgentRequest): AgentResponse {
    return withSpan("agent-execution") {
        span.setAttribute("agent.id", id.value)
        span.setAttribute("request.id", request.id)
        
        try {
            val result = performWork(request)
            span.setStatus(StatusCode.OK)
            result
        } catch (e: Exception) {
            span.recordException(e)
            span.setStatus(StatusCode.ERROR)
            throw e
        }
    }
}
```

### 5.2 指标收集

```kotlin
class MeteredAgent : AgentCoroutine {
    private val requestCounter = Counter.builder("agent.requests")
        .description("Total agent requests")
        .register()
        
    private val responseTimeHistogram = Histogram.builder("agent.response.time")
        .description("Agent response time")
        .register()
    
    override suspend fun execute(request: AgentRequest): AgentResponse {
        requestCounter.increment()
        
        val startTime = System.currentTimeMillis()
        try {
            return performWork(request)
        } finally {
            val duration = System.currentTimeMillis() - startTime
            responseTimeHistogram.record(duration.toDouble())
        }
    }
}
```

### 5.3 健康检查端点

```kotlin
fun Application.healthCheckModule() {
    routing {
        get("/health") {
            val health = HealthCheck(
                status = if (isHealthy()) "UP" else "DOWN",
                checks = mapOf(
                    "database" to checkDatabase(),
                    "registry" to checkRegistry(),
                    "blockchain" to checkBlockchain()
                )
            )
            call.respond(health)
        }
        
        get("/metrics") {
            call.respondText(
                prometheusRegistry.scrape(),
                ContentType.parse("text/plain; version=0.0.4")
            )
        }
    }
}
```

## 6. 安全最佳实践

### 6.1 请求签名

```kotlin
class SecureAgent : AgentCoroutine {
    override suspend fun execute(request: AgentRequest): AgentResponse {
        // 验证请求签名
        val signature = request.headers["X-Agent-Signature"]
            ?: throw UnauthorizedException("Missing signature")
        
        val callerAgentId = request.headers["X-Agent-ID"]
            ?: throw UnauthorizedException("Missing agent ID")
        
        val isValid = identityService.verifySignature(
            agentId = callerAgentId,
            message = request.toBytes(),
            signature = signature
        )
        
        if (!isValid) {
            throw UnauthorizedException("Invalid signature")
        }
        
        // 检查授权
        if (!isAuthorized(callerAgentId, request.operation)) {
            throw ForbiddenException("Not authorized")
        }
        
        return performWork(request)
    }
}
```

### 6.2 速率限制

```kotlin
class RateLimitedAgent : AgentCoroutine {
    private val rateLimiter = RateLimiter.create(10.0)  // 10 req/s
    
    override suspend fun execute(request: AgentRequest): AgentResponse {
        if (!rateLimiter.tryAcquire()) {
            throw RateLimitExceededException("Too many requests")
        }
        
        return performWork(request)
    }
}
```

### 6.3 审计日志

```kotlin
class AuditedAgent : AgentCoroutine {
    override suspend fun execute(request: AgentRequest): AgentResponse {
        val log = AgentInvocationLog(
            requestId = request.id,
            timestamp = Instant.now(),
            callerAgentId = request.callerAgentId,
            targetAgentId = id,
            payload = request.payload.toString(),
            response = "",
            metrics = ResourceMetrics(),
            cost = 0.toBigDecimal()
        )
        
        try {
            val response = performWork(request)
            log.response = response.payload.toString()
            log.cost = response.cost
            return response
        } finally {
            auditLogger.log(log)
        }
    }
}
```

## 7. 测试

### 7.1 单元测试

```kotlin
class MyAgentTest {
    @Test
    fun `should return correct response`() = runTest {
        val agent = MyFirstAgent()
        val request = AgentRequest(
            id = "test-req-1",
            payload = mapOf("name" to "Test")
        )
        
        val response = agent.execute(request)
        
        assertEquals("Hello, Test!", response.payload["message"])
    }
}
```

### 7.2 集成测试

```kotlin
class AgentOrchestrationTest {
    private lateinit var registry: AgentRegistry
    private lateinit var orchestrator: AgentOrchestrator
    
    @BeforeEach
    fun setup() {
        registry = TestAgentRegistry()
        orchestrator = AgentOrchestrator(registry)
        
        // 注册测试Agent
        registry.register(MockAgent("agent-1"))
        registry.register(MockAgent("agent-2"))
    }
    
    @Test
    fun `should orchestrate multiple agents`() = runTest {
        val result = orchestrator.agentScope {
            val job1 = launchAgent(findAgent("agent-1")) { /* ... */ }
            val job2 = launchAgent(findAgent("agent-2")) { /* ... */ }
            
            awaitAll()
        }
        
        assertEquals(2, result.size)
    }
}
```

### 7.3 E2E测试

```kotlin
class EndToEndTest {
    @Test
    fun `should complete full workflow with payment`() = runTest {
        // 1. 启动测试环境
        val testEnv = TestEnvironment().start()
        
        // 2. 注册测试Agent
        val provider = TestProviderAgent()
        testEnv.registry.register(provider)
        
        // 3. 配置测试钱包
        val wallet = TestWallet(balance = 100.toBigDecimal())
        
        // 4. 执行调用
        val orchestrator = AgentOrchestrator(
            registry = testEnv.registry,
            wallet = wallet
        )
        
        val response = orchestrator.agentScope {
            launchAgent(provider) {
                payload = mapOf("test" to "data")
            }.await()
        }
        
        // 5. 验证
        assertNotNull(response)
        assertTrue(wallet.balance < 100.toBigDecimal())  // 已支付
        assertEquals(1, provider.requestCount)
    }
}
```

## 8. 部署

### 8.1 Docker部署

```dockerfile
FROM openjdk:17-slim

WORKDIR /app

COPY build/libs/my-agent.jar app.jar
COPY application.conf /app/

ENV AGENT_WALLET_ADDRESS=""
ENV WEB3_PROVIDER_URL="https://polygon-rpc.com"
ENV REGISTRY_URL="consul://consul:8500"

HEALTHCHECK --interval=30s --timeout=3s \
  CMD curl -f http://localhost:8080/health || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
```

### 8.2 Kubernetes部署

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: my-agent
spec:
  replicas: 3
  selector:
    matchLabels:
      app: my-agent
  template:
    metadata:
      labels:
        app: my-agent
    spec:
      containers:
      - name: agent
        image: my-agent:1.0.0
        ports:
        - containerPort: 8080
        env:
        - name: AGENT_WALLET_ADDRESS
          valueFrom:
            secretKeyRef:
              name: agent-secrets
              key: wallet-address
        - name: REGISTRY_URL
          value: "consul://consul:8500"
        resources:
          requests:
            memory: "512Mi"
            cpu: "500m"
          limits:
            memory: "1Gi"
            cpu: "1000m"
        livenessProbe:
          httpGet:
            path: /health
            port: 8080
          initialDelaySeconds: 30
          periodSeconds: 10
        readinessProbe:
          httpGet:
            path: /ready
            port: 8080
          initialDelaySeconds: 10
          periodSeconds: 5
```

### 8.3 监控配置

```yaml
# prometheus.yml
scrape_configs:
  - job_name: 'aacp-agents'
    consul_sd_configs:
      - server: 'consul:8500'
        services: ['agent-*']
    relabel_configs:
      - source_labels: [__meta_consul_service]
        target_label: agent_service
    metrics_path: /metrics
    scrape_interval: 15s
```

## 9. 常见问题

### Q1: 如何处理Agent调用超时?

```kotlin
suspend fun callWithTimeout() = agentScope {
    try {
        withTimeout(30.seconds) {
            launchAgent(slowAgent) { /* ... */ }.await()
        }
    } catch (e: TimeoutCancellationException) {
        // 处理超时
        fallbackResult()
    }
}
```

### Q2: 如何实现重试机制?

```kotlin
suspend fun callWithRetry(maxRetries: Int = 3) {
    repeat(maxRetries) { attempt ->
        try {
            return launchAgent(unreliableAgent) { /* ... */ }.await()
        } catch (e: TransientException) {
            if (attempt == maxRetries - 1) throw e
            delay((2.0.pow(attempt) * 1000).toLong())  // 指数退避
        }
    }
}
```

### Q3: 如何降低Gas费用?

```kotlin
val paymentProcessor = PaymentProcessor(
    network = Network.POLYGON,  // 使用Layer 2
    gasOptimization = true,
    batchPayments = true  // 批量支付
)
```

## 10. 下一步

- 查看[API文档](./API-Reference.md)
- 探索[示例项目](./examples/)
- 加入[社区讨论](https://community.aacp.dev)
- 贡献代码到[GitHub仓库](https://github.com/aacp/protocol)
