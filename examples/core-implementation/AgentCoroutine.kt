package dev.aacp.core

import kotlinx.coroutines.*
import java.util.UUID
import kotlin.coroutines.CoroutineContext

/**
 * Agent唯一标识
 */
@JvmInline
value class AgentId(val value: String) {
    companion object {
        fun generate() = AgentId("agent-${UUID.randomUUID()}")
    }
}

/**
 * Agent请求
 */
data class AgentRequest(
    val id: String = UUID.randomUUID().toString(),
    val callerAgentId: AgentId? = null,
    val payload: Map<String, Any>,
    val headers: Map<String, String> = emptyMap(),
    val payment: PaymentInfo? = null,
    val concurrencyControl: ConcurrencyControl = ConcurrencyControl()
)

/**
 * Agent响应
 */
data class AgentResponse(
    val requestId: String,
    val payload: Map<String, Any>,
    val metrics: ResourceMetrics = ResourceMetrics(),
    val cost: java.math.BigDecimal = java.math.BigDecimal.ZERO
)

/**
 * 支付信息
 */
data class PaymentInfo(
    val transactionHash: String,
    val amount: java.math.BigDecimal,
    val currency: Currency,
    val timestamp: java.time.Instant
)

/**
 * 并发控制
 */
data class ConcurrencyControl(
    val launchMode: LaunchMode = LaunchMode.PARALLEL,
    val timeout: kotlin.time.Duration = kotlin.time.Duration.INFINITE,
    val priority: Priority = Priority.NORMAL
)

/**
 * 启动模式
 */
enum class LaunchMode {
    PARALLEL,    // 并行执行
    SEQUENTIAL   // 顺序执行
}

/**
 * 优先级
 */
enum class Priority {
    LOW, NORMAL, HIGH
}

/**
 * 货币类型
 */
enum class Currency {
    USDC, DAI, ETH
}

/**
 * 资源指标
 */
data class ResourceMetrics(
    val computeTime: kotlin.time.Duration = kotlin.time.Duration.ZERO,
    val tokenCount: Int = 0,
    val memoryUsed: Long = 0L,
    val apiCalls: Int = 0,
    val storageUsed: Long = 0L,
    val customMetrics: Map<String, Any> = emptyMap()
)

/**
 * Agent能力描述
 */
data class AgentCapability(
    val name: String,
    val description: String,
    val version: String = "1.0.0",
    val inputSchema: Any? = null,
    val outputSchema: Any? = null,
    val constraints: Map<String, Any> = emptyMap()
)

/**
 * 经济配置
 */
data class EconomicProfile(
    val walletAddress: String,
    val pricing: PricingModel,
    val acceptedCurrencies: List<Currency> = listOf(Currency.USDC),
    val minPayment: java.math.BigDecimal = java.math.BigDecimal("0.001"),
    val paymentTimeout: kotlin.time.Duration = kotlin.time.Duration.parse("60s")
)

/**
 * 定价模型
 */
sealed class PricingModel {
    data class PerToken(val rate: java.math.BigDecimal) : PricingModel()
    data class PerRequest(val rate: java.math.BigDecimal) : PricingModel()
    data class PerSecond(val rate: java.math.BigDecimal) : PricingModel()
    data class Subscription(val monthlyRate: java.math.BigDecimal) : PricingModel()
}

/**
 * 取消原因
 */
sealed class CancellationReason {
    data class ParentCancelled(val parentId: AgentId) : CancellationReason()
    data class TimeoutExceeded(val timeout: kotlin.time.Duration) : CancellationReason()
    data class SiblingFailed(val exception: Exception) : CancellationReason()
    data class PaymentFailed(val exception: Exception) : CancellationReason()
    data class UserRequested(val reason: String) : CancellationReason()
    data class ResourceExhausted(val resource: String) : CancellationReason()
    data class UnexpectedException(val exception: Exception) : CancellationReason()
}

/**
 * Agent Coroutine核心接口
 * 
 * 每个Agent都是一个协程,具有独立的生命周期和能力
 */
interface AgentCoroutine {
    /**
     * Agent唯一标识
     */
    val id: AgentId
    
    /**
     * 协程作用域
     */
    val scope: CoroutineScope
    
    /**
     * Agent能力描述
     */
    val capability: AgentCapability
    
    /**
     * 经济配置
     */
    val economicProfile: EconomicProfile
    
    /**
     * 执行Agent任务
     */
    suspend fun execute(request: AgentRequest): AgentResponse
    
    /**
     * 取消Agent执行
     */
    fun cancel(reason: CancellationReason)
}

/**
 * Agent Job - 代表一个正在执行的Agent任务
 */
interface AgentJob {
    val jobId: String
    val agentId: AgentId
    val status: JobStatus
    
    suspend fun await(): AgentResponse
    fun cancel(reason: CancellationReason)
}

/**
 * Job状态
 */
enum class JobStatus {
    PENDING,
    RUNNING,
    COMPLETED,
    FAILED,
    CANCELLED
}

/**
 * Agent Scope - 结构化并发的作用域
 */
interface AgentScope {
    /**
     * 在作用域内启动一个子Agent
     */
    suspend fun launchAgent(
        agent: AgentCoroutine,
        mode: LaunchMode = LaunchMode.PARALLEL,
        block: AgentRequestBuilder.() -> Unit = {}
    ): AgentJob
    
    /**
     * 等待所有子Agent完成
     */
    suspend fun awaitAll(): List<AgentResponse>
    
    /**
     * 取消整个作用域
     */
    fun cancelScope(reason: CancellationReason)
}

/**
 * Agent请求构建器
 */
class AgentRequestBuilder {
    var payload: Map<String, Any> = emptyMap()
    var headers: Map<String, String> = emptyMap()
    var timeout: kotlin.time.Duration = kotlin.time.Duration.INFINITE
    var priority: Priority = Priority.NORMAL
    
    fun build(callerAgentId: AgentId? = null): AgentRequest {
        return AgentRequest(
            callerAgentId = callerAgentId,
            payload = payload,
            headers = headers,
            concurrencyControl = ConcurrencyControl(
                timeout = timeout,
                priority = priority
            )
        )
    }
}

/**
 * Agent作用域构建器
 */
suspend fun <R> agentScope(
    context: CoroutineContext = Dispatchers.Default,
    block: suspend AgentScope.() -> R
): R = coroutineScope {
    val scope = AgentScopeImpl(this)
    scope.block()
}

/**
 * Agent Scope实现
 */
class AgentScopeImpl(
    private val parentScope: CoroutineScope
) : AgentScope {
    private val jobs = mutableListOf<AgentJobImpl>()
    private val cancellationTokenSource = CancellationTokenSource()
    
    override suspend fun launchAgent(
        agent: AgentCoroutine,
        mode: LaunchMode,
        block: AgentRequestBuilder.() -> Unit
    ): AgentJob {
        val requestBuilder = AgentRequestBuilder().apply(block)
        val request = requestBuilder.build()
        
        val job = when (mode) {
            LaunchMode.PARALLEL -> {
                parentScope.async {
                    executeAgent(agent, request)
                }
            }
            LaunchMode.SEQUENTIAL -> {
                parentScope.async {
                    executeAgent(agent, request)
                }
            }
        }
        
        val agentJob = AgentJobImpl(
            jobId = UUID.randomUUID().toString(),
            agentId = agent.id,
            deferred = job,
            cancellationToken = cancellationTokenSource.token
        )
        
        jobs.add(agentJob)
        
        // 监听父级取消
        cancellationTokenSource.token.register {
            job.cancel()
        }
        
        return agentJob
    }
    
    private suspend fun executeAgent(
        agent: AgentCoroutine,
        request: AgentRequest
    ): AgentResponse {
        return try {
            agent.execute(request)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw AgentExecutionException(agent.id, e)
        }
    }
    
    override suspend fun awaitAll(): List<AgentResponse> {
        return jobs.map { it.await() }
    }
    
    override fun cancelScope(reason: CancellationReason) {
        cancellationTokenSource.cancel()
        jobs.forEach { it.cancel(reason) }
    }
}

/**
 * Agent Job实现
 */
class AgentJobImpl(
    override val jobId: String,
    override val agentId: AgentId,
    private val deferred: Deferred<AgentResponse>,
    private val cancellationToken: CancellationToken
) : AgentJob {
    
    override val status: JobStatus
        get() = when {
            deferred.isCancelled -> JobStatus.CANCELLED
            deferred.isCompleted -> JobStatus.COMPLETED
            deferred.isActive -> JobStatus.RUNNING
            else -> JobStatus.PENDING
        }
    
    override suspend fun await(): AgentResponse {
        return deferred.await()
    }
    
    override fun cancel(reason: CancellationReason) {
        deferred.cancel()
    }
}

/**
 * 取消令牌
 */
class CancellationToken {
    private val callbacks = mutableListOf<() -> Unit>()
    @Volatile
    private var isCancelled = false
    
    fun register(callback: () -> Unit) {
        if (isCancelled) {
            callback()
        } else {
            callbacks.add(callback)
        }
    }
    
    internal fun cancel() {
        if (!isCancelled) {
            isCancelled = true
            callbacks.forEach { it() }
        }
    }
    
    fun isCancelled() = isCancelled
}

/**
 * 取消令牌源
 */
class CancellationTokenSource {
    val token = CancellationToken()
    
    fun cancel() {
        token.cancel()
    }
}

/**
 * Agent执行异常
 */
class AgentExecutionException(
    val agentId: AgentId,
    cause: Throwable,
    val isCritical: Boolean = false
) : Exception("Agent $agentId execution failed", cause)

/**
 * 支付失败异常
 */
class PaymentFailedException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

/**
 * 支付要求异常(HTTP 402)
 */
class PaymentRequiredException(
    val estimatedCost: java.math.BigDecimal,
    val paymentAddress: String,
    val acceptedCurrencies: List<Currency> = listOf(Currency.USDC)
) : Exception("Payment required: $estimatedCost")

/**
 * Agent注解
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class AgentDefinition(
    val name: String = "",
    val version: String = "1.0.0",
    val description: String = ""
)
