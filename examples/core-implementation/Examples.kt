package dev.aacp.examples

import dev.aacp.core.*
import kotlinx.coroutines.*
import java.math.BigDecimal
import kotlin.time.Duration.Companion.seconds

/**
 * 示例1: 简单的Hello World Agent
 */
@AgentDefinition(
    name = "greeting-agent",
    description = "A simple greeting agent"
)
class GreetingAgent : AgentCoroutine {
    override val id = AgentId("greeting-agent-001")
    
    override val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    
    override val capability = AgentCapability(
        name = "greeting",
        description = "Generates personalized greetings"
    )
    
    override val economicProfile = EconomicProfile(
        walletAddress = "0x742d35Cc6634C0532925a3b844Bc9e7595f0bEb",
        pricing = PricingModel.PerRequest(BigDecimal("0.001"))
    )
    
    override suspend fun execute(request: AgentRequest): AgentResponse {
        // 模拟处理时间
        delay(100)
        
        val name = request.payload["name"] as? String ?: "World"
        
        return AgentResponse(
            requestId = request.id,
            payload = mapOf("greeting" to "Hello, $name! 👋"),
            metrics = ResourceMetrics(
                computeTime = 100.seconds,
                tokenCount = 10
            )
        )
    }
    
    override fun cancel(reason: CancellationReason) {
        scope.cancel()
    }
}

/**
 * 示例2: 需要支付的Agent
 */
@AgentDefinition(
    name = "premium-translator",
    description = "Premium translation service"
)
class PremiumTranslatorAgent : AgentCoroutine {
    override val id = AgentId("premium-translator-001")
    override val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    
    override val capability = AgentCapability(
        name = "translation",
        description = "High-quality translation service"
    )
    
    override val economicProfile = EconomicProfile(
        walletAddress = "0x742d35Cc6634C0532925a3b844Bc9e7595f0bEb",
        pricing = PricingModel.PerToken(BigDecimal("0.00002"))
    )
    
    override suspend fun execute(request: AgentRequest): AgentResponse {
        // 检查支付
        val paymentProof = request.headers["X-Payment-Proof"]
        
        if (paymentProof == null) {
            // 估算成本
            val text = request.payload["text"] as? String ?: ""
            val estimatedTokens = text.split(" ").size * 2
            val estimatedCost = estimatedTokens.toBigDecimal() * BigDecimal("0.00002")
            
            throw PaymentRequiredException(
                estimatedCost = estimatedCost,
                paymentAddress = economicProfile.walletAddress
            )
        }
        
        // 验证支付 (简化版)
        // 在实际应用中,这里应该调用区块链验证
        println("Verifying payment: $paymentProof")
        
        // 执行翻译
        delay(500)
        
        val text = request.payload["text"] as String
        val targetLang = request.payload["targetLang"] as String
        
        return AgentResponse(
            requestId = request.id,
            payload = mapOf(
                "translatedText" to "[Translated to $targetLang]: $text",
                "confidence" to 0.95
            ),
            metrics = ResourceMetrics(
                computeTime = 500.seconds,
                tokenCount = text.split(" ").size * 2
            ),
            cost = BigDecimal("0.01")
        )
    }
    
    override fun cancel(reason: CancellationReason) {
        scope.cancel()
    }
}

/**
 * 示例3: 代码生成Agent
 */
@AgentDefinition(
    name = "code-generator",
    description = "Generates code from natural language"
)
class CodeGeneratorAgent : AgentCoroutine {
    override val id = AgentId("code-gen-001")
    override val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    
    override val capability = AgentCapability(
        name = "code-generation",
        description = "Generate code from prompts"
    )
    
    override val economicProfile = EconomicProfile(
        walletAddress = "0x742d35Cc6634C0532925a3b844Bc9e7595f0bEb",
        pricing = PricingModel.PerToken(BigDecimal("0.00001"))
    )
    
    override suspend fun execute(request: AgentRequest): AgentResponse {
        val prompt = request.payload["prompt"] as String
        val language = request.payload["language"] as? String ?: "kotlin"
        
        // 模拟代码生成
        delay(1000)
        
        val generatedCode = when (language) {
            "kotlin" -> """
                fun fibonacci(n: Int): Int {
                    return if (n <= 1) n
                    else fibonacci(n - 1) + fibonacci(n - 2)
                }
            """.trimIndent()
            
            "python" -> """
                def fibonacci(n):
                    if n <= 1:
                        return n
                    return fibonacci(n - 1) + fibonacci(n - 2)
            """.trimIndent()
            
            else -> "// Unsupported language"
        }
        
        return AgentResponse(
            requestId = request.id,
            payload = mapOf(
                "code" to generatedCode,
                "language" to language,
                "confidence" to 0.92
            ),
            metrics = ResourceMetrics(
                computeTime = 1000.seconds,
                tokenCount = 200
            )
        )
    }
    
    override fun cancel(reason: CancellationReason) {
        scope.cancel()
    }
}

/**
 * 示例4: 测试生成Agent
 */
@AgentDefinition(
    name = "test-generator",
    description = "Generates unit tests for code"
)
class TestGeneratorAgent : AgentCoroutine {
    override val id = AgentId("test-gen-001")
    override val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    
    override val capability = AgentCapability(
        name = "test-generation",
        description = "Generate unit tests"
    )
    
    override val economicProfile = EconomicProfile(
        walletAddress = "0x742d35Cc6634C0532925a3b844Bc9e7595f0bEb",
        pricing = PricingModel.PerRequest(BigDecimal("0.002"))
    )
    
    override suspend fun execute(request: AgentRequest): AgentResponse {
        val code = request.payload["code"] as String
        
        // 模拟测试生成
        delay(800)
        
        val tests = """
            @Test
            fun testFibonacci() {
                assertEquals(0, fibonacci(0))
                assertEquals(1, fibonacci(1))
                assertEquals(1, fibonacci(2))
                assertEquals(2, fibonacci(3))
                assertEquals(5, fibonacci(5))
            }
        """.trimIndent()
        
        return AgentResponse(
            requestId = request.id,
            payload = mapOf(
                "tests" to tests,
                "testCount" to 5,
                "coverage" to 0.95
            ),
            metrics = ResourceMetrics(
                computeTime = 800.seconds,
                tokenCount = 150
            )
        )
    }
    
    override fun cancel(reason: CancellationReason) {
        scope.cancel()
    }
}

/**
 * 示例5: 代码审查Agent
 */
@AgentDefinition(
    name = "code-reviewer",
    description = "Reviews code quality and suggests improvements"
)
class CodeReviewerAgent : AgentCoroutine {
    override val id = AgentId("code-review-001")
    override val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    
    override val capability = AgentCapability(
        name = "code-review",
        description = "Review code quality"
    )
    
    override val economicProfile = EconomicProfile(
        walletAddress = "0x742d35Cc6634C0532925a3b844Bc9e7595f0bEb",
        pricing = PricingModel.PerRequest(BigDecimal("0.003"))
    )
    
    override suspend fun execute(request: AgentRequest): AgentResponse {
        val code = request.payload["code"] as String
        
        // 模拟代码审查
        delay(1200)
        
        val review = """
            Code Review Results:
            
            ✓ Good naming conventions
            ✓ Proper indentation
            ⚠ Consider adding input validation
            ⚠ Recursive solution may cause stack overflow for large n
            
            Suggestions:
            1. Add memoization for better performance
            2. Consider iterative approach for large inputs
            3. Add documentation comments
            
            Overall Score: 7.5/10
        """.trimIndent()
        
        return AgentResponse(
            requestId = request.id,
            payload = mapOf(
                "review" to review,
                "score" to 7.5,
                "issues" to listOf(
                    mapOf("type" to "warning", "message" to "Add input validation"),
                    mapOf("type" to "warning", "message" to "Stack overflow risk")
                ),
                "suggestions" to listOf(
                    "Add memoization",
                    "Use iterative approach",
                    "Add documentation"
                )
            ),
            metrics = ResourceMetrics(
                computeTime = 1200.seconds,
                tokenCount = 300
            )
        )
    }
    
    override fun cancel(reason: CancellationReason) {
        scope.cancel()
    }
}

/**
 * 使用示例: 单个Agent调用
 */
suspend fun example1_SimpleCall() {
    println("\n=== Example 1: Simple Agent Call ===")
    
    val greetingAgent = GreetingAgent()
    
    val response = greetingAgent.execute(AgentRequest(
        payload = mapOf("name" to "Alice")
    ))
    
    println("Response: ${response.payload["greeting"]}")
}

/**
 * 使用示例: 并行执行多个Agent
 */
suspend fun example2_ParallelExecution() {
    println("\n=== Example 2: Parallel Execution ===")
    
    val codeGenAgent = CodeGeneratorAgent()
    val testGenAgent = TestGeneratorAgent()
    
    agentScope {
        // 并行启动
        val codeJob = launchAgent(codeGenAgent) {
            payload = mapOf(
                "prompt" to "Write a fibonacci function",
                "language" to "kotlin"
            )
        }
        
        val testJob = launchAgent(testGenAgent) {
            payload = mapOf(
                "code" to "fun fibonacci(n: Int): Int = ..."
            )
        }
        
        // 等待所有完成
        val results = awaitAll()
        
        println("Generated ${results.size} results")
        results.forEach { result ->
            println("- ${result.payload.keys}")
        }
    }
}

/**
 * 使用示例: 顺序执行依赖任务
 */
suspend fun example3_SequentialExecution() {
    println("\n=== Example 3: Sequential Workflow ===")
    
    val codeGenAgent = CodeGeneratorAgent()
    val testGenAgent = TestGeneratorAgent()
    val reviewAgent = CodeReviewerAgent()
    
    agentScope {
        // 1. 生成代码
        println("Step 1: Generating code...")
        val codeJob = launchAgent(codeGenAgent, LaunchMode.SEQUENTIAL) {
            payload = mapOf(
                "prompt" to "Write a fibonacci function",
                "language" to "kotlin"
            )
        }
        val codeResult = codeJob.await()
        val generatedCode = codeResult.payload["code"] as String
        println("Generated: ${generatedCode.take(50)}...")
        
        // 2. 生成测试
        println("\nStep 2: Generating tests...")
        val testJob = launchAgent(testGenAgent, LaunchMode.SEQUENTIAL) {
            payload = mapOf("code" to generatedCode)
        }
        val testResult = testJob.await()
        val generatedTests = testResult.payload["tests"] as String
        println("Generated ${testResult.payload["testCount"]} tests")
        
        // 3. 代码审查
        println("\nStep 3: Reviewing code...")
        val reviewJob = launchAgent(reviewAgent, LaunchMode.SEQUENTIAL) {
            payload = mapOf("code" to "$generatedCode\n\n$generatedTests")
        }
        val reviewResult = reviewJob.await()
        val review = reviewResult.payload["review"] as String
        println("Review:\n$review")
    }
}

/**
 * 使用示例: 取消传播
 */
suspend fun example4_Cancellation() {
    println("\n=== Example 4: Cancellation Propagation ===")
    
    val codeGenAgent = CodeGeneratorAgent()
    val testGenAgent = TestGeneratorAgent()
    val reviewAgent = CodeReviewerAgent()
    
    try {
        withTimeout(500) {  // 只给500ms
            agentScope {
                // 这些任务总共需要约3秒
                launchAgent(codeGenAgent) {
                    payload = mapOf("prompt" to "Write code", "language" to "kotlin")
                }
                launchAgent(testGenAgent) {
                    payload = mapOf("code" to "...")
                }
                launchAgent(reviewAgent) {
                    payload = mapOf("code" to "...")
                }
                
                awaitAll()
            }
        }
    } catch (e: TimeoutCancellationException) {
        println("❌ Timeout! All agents were cancelled automatically")
        println("This demonstrates structured concurrency: when parent is cancelled, all children are cancelled too")
    }
}

/**
 * 使用示例: 异常处理
 */
suspend fun example5_ExceptionHandling() {
    println("\n=== Example 5: Exception Handling ===")
    
    // 创建一个会失败的Agent
    val failingAgent = object : AgentCoroutine {
        override val id = AgentId("failing-agent")
        override val scope = CoroutineScope(Dispatchers.Default)
        override val capability = AgentCapability("test", "Test agent")
        override val economicProfile = EconomicProfile(
            "0x...",
            PricingModel.PerRequest(BigDecimal.ZERO)
        )
        
        override suspend fun execute(request: AgentRequest): AgentResponse {
            delay(100)
            throw Exception("Simulated failure!")
        }
        
        override fun cancel(reason: CancellationReason) {}
    }
    
    try {
        agentScope {
            launchAgent(failingAgent) {
                payload = emptyMap()
            }.await()
        }
    } catch (e: AgentExecutionException) {
        println("❌ Agent ${e.agentId} failed: ${e.cause?.message}")
        println("The exception was properly caught and wrapped")
    }
}

/**
 * 主函数 - 运行所有示例
 */
suspend fun main() {
    println("==============================================")
    println("  AACP Protocol Examples")
    println("  Agent-as-Coroutine Protocol Demo")
    println("==============================================")
    
    example1_SimpleCall()
    delay(100)
    
    example2_ParallelExecution()
    delay(100)
    
    example3_SequentialExecution()
    delay(100)
    
    example4_Cancellation()
    delay(100)
    
    example5_ExceptionHandling()
    
    println("\n==============================================")
    println("  All examples completed!")
    println("==============================================")
}

/**
 * Kotlin入口点
 */
fun main() = runBlocking {
    main()
}
