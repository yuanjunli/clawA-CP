aacp-protocol/
├── README.md                          # 项目总览
├── AACP-Design.md                     # 完整设计文档
├── AACP-Implementation-Guide.md       # 实现指南
├── PROTOCOL.md                        # 协议规范
├── CONTRIBUTING.md                    # 贡献指南
├── LICENSE                            # MIT许可证
│
├── docs/                              # 文档目录
│   ├── architecture/                  # 架构文档
│   │   ├── overview.md
│   │   ├── concurrency-model.md
│   │   ├── payment-layer.md
│   │   └── discovery-mechanism.md
│   │
│   ├── guides/                        # 使用指南
│   │   ├── getting-started.md
│   │   ├── advanced-orchestration.md
│   │   ├── payment-integration.md
│   │   └── security-best-practices.md
│   │
│   ├── api/                           # API文档
│   │   ├── agent-coroutine.md
│   │   ├── orchestrator.md
│   │   ├── registry.md
│   │   └── payment-processor.md
│   │
│   └── examples/                      # 示例代码
│       ├── hello-world/
│       ├── multi-agent-workflow/
│       ├── paid-service/
│       └── production-deployment/
│
├── skills/                            # Skill集合
│   ├── agent-registry/
│   │   ├── skill.yaml
│   │   ├── README.md
│   │   └── src/
│   │
│   ├── agent-orchestrator/
│   │   ├── skill.yaml
│   │   ├── README.md
│   │   └── src/
│   │
│   ├── payment-processor/
│   │   ├── skill.yaml
│   │   ├── README.md
│   │   └── src/
│   │
│   ├── resource-meter/
│   │   ├── skill.yaml
│   │   ├── README.md
│   │   └── src/
│   │
│   ├── cancellation-manager/
│   │   ├── skill.yaml
│   │   ├── README.md
│   │   └── src/
│   │
│   ├── agent-identity/
│   │   ├── skill.yaml
│   │   ├── README.md
│   │   └── src/
│   │
│   ├── agent-health-monitor/
│   │   ├── skill.yaml
│   │   ├── README.md
│   │   └── src/
│   │
│   └── agent-reputation/
│       ├── skill.yaml
│       ├── README.md
│       └── src/
│
├── protocol/                          # 协议核心库
│   ├── aacp-core/                     # 核心协议
│   │   ├── build.gradle.kts
│   │   └── src/
│   │       ├── main/kotlin/
│   │       │   └── dev/aacp/core/
│   │       │       ├── AgentCoroutine.kt
│   │       │       ├── AgentScope.kt
│   │       │       ├── Cancellation.kt
│   │       │       └── Messages.kt
│   │       └── test/
│   │
│   ├── aacp-payment/                  # 支付模块
│   │   ├── build.gradle.kts
│   │   └── src/
│   │       ├── main/kotlin/
│   │       │   └── dev/aacp/payment/
│   │       │       ├── PaymentProcessor.kt
│   │       │       ├── Http402Handler.kt
│   │       │       ├── Web3Integration.kt
│   │       │       └── PricingModels.kt
│   │       └── test/
│   │
│   ├── aacp-registry/                 # 注册中心
│   │   ├── build.gradle.kts
│   │   └── src/
│   │       ├── main/kotlin/
│   │       │   └── dev/aacp/registry/
│   │       │       ├── AgentRegistry.kt
│   │       │       ├── ServiceDiscovery.kt
│   │       │       ├── HealthCheck.kt
│   │       │       └── CapabilityMatcher.kt
│   │       └── test/
│   │
│   ├── aacp-orchestrator/             # 编排引擎
│   │   ├── build.gradle.kts
│   │   └── src/
│   │       ├── main/kotlin/
│   │       │   └── dev/aacp/orchestrator/
│   │       │       ├── AgentOrchestrator.kt
│   │       │       ├── ScopeManager.kt
│   │       │       ├── JobScheduler.kt
│   │       │       └── ExceptionHandler.kt
│   │       └── test/
│   │
│   └── aacp-observability/            # 可观测性
│       ├── build.gradle.kts
│       └── src/
│           ├── main/kotlin/
│           │   └── dev/aacp/observability/
│           │       ├── Tracing.kt
│           │       ├── Metrics.kt
│           │       └── Logging.kt
│           └── test/
│
├── examples/                          # 完整示例
│   ├── hello-world-agent/
│   │   ├── build.gradle.kts
│   │   ├── src/
│   │   └── README.md
│   │
│   ├── code-generation-workflow/
│   │   ├── build.gradle.kts
│   │   ├── src/
│   │   │   ├── CodeGeneratorAgent.kt
│   │   │   ├── TestGeneratorAgent.kt
│   │   │   ├── ReviewerAgent.kt
│   │   │   └── Orchestrator.kt
│   │   └── README.md
│   │
│   ├── marketplace-example/
│   │   ├── provider/
│   │   │   └── ImageGenerationAgent.kt
│   │   ├── consumer/
│   │   │   └── ConsumerApp.kt
│   │   └── README.md
│   │
│   └── production-setup/
│       ├── docker-compose.yml
│       ├── kubernetes/
│       │   ├── agent-deployment.yaml
│       │   ├── registry-deployment.yaml
│       │   └── monitoring-stack.yaml
│       └── README.md
│
├── infrastructure/                    # 基础设施
│   ├── registry-server/               # 注册中心服务器
│   │   ├── build.gradle.kts
│   │   ├── src/
│   │   └── Dockerfile
│   │
│   ├── payment-gateway/               # 支付网关
│   │   ├── build.gradle.kts
│   │   ├── src/
│   │   └── Dockerfile
│   │
│   └── monitoring/                    # 监控栈
│       ├── prometheus/
│       ├── grafana/
│       └── jaeger/
│
├── tools/                             # 工具
│   ├── aacp-cli/                      # 命令行工具
│   │   ├── build.gradle.kts
│   │   └── src/
│   │       └── main/kotlin/
│   │           └── AacpCli.kt
│   │
│   ├── agent-generator/               # Agent生成器
│   │   └── templates/
│   │
│   └── testing-utils/                 # 测试工具
│       ├── TestAgentRegistry.kt
│       ├── TestWallet.kt
│       └── MockAgents.kt
│
├── specs/                             # 规范文档
│   ├── message-format.md
│   ├── payment-protocol.md
│   ├── discovery-protocol.md
│   └── security-model.md
│
├── scripts/                           # 脚本
│   ├── setup-dev-env.sh
│   ├── run-tests.sh
│   ├── deploy-to-k8s.sh
│   └── benchmark.sh
│
├── benchmarks/                        # 性能测试
│   ├── throughput-test/
│   ├── latency-test/
│   └── scalability-test/
│
├── build.gradle.kts                   # Gradle根配置
├── settings.gradle.kts
├── gradle.properties
└── .github/
    ├── workflows/
    │   ├── ci.yml
    │   ├── release.yml
    │   └── docs-deploy.yml
    └── ISSUE_TEMPLATE/

## 关键文件说明

### 协议核心
- **AACP-Design.md**: 完整的协议设计,包含架构、消息格式、判定标准等
- **AACP-Implementation-Guide.md**: 从入门到精通的实现指南
- **PROTOCOL.md**: 协议规范,可用于互操作性实现

### Skills集合
每个skill包含:
- **skill.yaml**: Skill元数据、能力描述、定价模型
- **README.md**: Skill使用文档
- **src/**: Skill实现代码

### 核心库模块
- **aacp-core**: 协程抽象、作用域管理、取消传播
- **aacp-payment**: HTTP 402实现、Web3集成、定价模型
- **aacp-registry**: 服务发现、健康检查、能力匹配
- **aacp-orchestrator**: 编排引擎、调度器、异常处理
- **aacp-observability**: 追踪、指标、日志

### 示例项目
- **hello-world-agent**: 最简单的Agent实现
- **code-generation-workflow**: 多Agent协作的实际场景
- **marketplace-example**: 完整的算力市场示例
- **production-setup**: 生产环境部署配置

### 基础设施
- **registry-server**: 独立部署的注册中心
- **payment-gateway**: 支付网关服务
- **monitoring**: Prometheus + Grafana + Jaeger监控栈

这个项目结构完整覆盖了AACP协议的所有方面,从设计文档到实现代码,从基础skill到完整示例,从开发工具到生产部署。
