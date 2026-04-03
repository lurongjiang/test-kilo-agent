package com.example.agent

// 导入 Koog 框架的核心类
import ai.koog.aicore.instruction.SystemInstruction
import ai.koog.aicore.models.openai.OpenAIModels
import ai.koog.aicore.prompt.executor.SimpleOpenAIExecutor
import ai.koog.agents.AIAgent
import ai.koog.agents.features.tools.ToolRegistry
import ai.koog.agents.features.tools.llmDescription
import ai.koog.agents.features.tools.tool
import kotlinx.coroutines.runBlocking

/**
 * 表示计划中的一个步骤
 * @param action 动作描述
 * @param description 步骤详细说明
 */
data class PlanStep(val action: String, val description: String)

/**
 * 表示执行结果
 * @param step 执行的计划步骤
 * @param stepOutput 步骤输出内容
 */
data class ExecutionResult(val step: PlanStep, val output: String)

/**
 * 搜索工具 - 用于搜索网上信息
 * 使用 @Tool 注解标记为 Koog 工具
 * @param query 搜索查询关键词
 * @return 搜索结果列表
 */
@Tool
@LLMDescription("Search for information about a topic. Returns key findings.")
fun searchWeb(query: String): List<String> {
    return listOf(
        "Finding 1: $query - relevant information",
        "Finding 2: $query - additional data",
        "Finding 3: $query - expert analysis"
    )
}

/**
 * 执行工具 - 执行指定的动作
 * @param action 要执行的动作描述
 * @return 执行结果
 */
@Tool
@LLMDescription("Execute a planned action and return the result.")
fun executeAction(action: String): String {
    return "Executed: $action - completed successfully"
}

/**
 * 报告生成工具 - 将研究发现编译成最终报告
 * @param findings 研究发现列表
 * @return 格式化后的报告
 */
@Tool
@LLMDescription("Compile research findings into a final report.")
fun compileReport(findings: List<String>): String {
    return findings.joinToString("\n## ")
        .let { "## $it" }
        .let { "Report:\n$it" }
}

/**
 * 研究 Agent - 负责搜索和研究给定主题
 * @param executor LLM 执行器
 * @param tools 工具注册表
 */
class ResearchAgent(executor: SimpleOpenAIExecutor, tools: ToolRegistry) {
    private val agent = AIAgent(
        executor = executor,
        model = OpenAIModels.Chat.GPT4o,
        systemPrompt = SystemInstruction("You are a research agent. Search for information about the given topic and provide findings."),
        tools = tools
    )
    
    /**
     * 运行研究 Agent
     * @param topic 研究主题
     * @return 研究发现列表
     */
    fun run(topic: String): List<String> = runBlocking {
        val result = agent.run("Research: $topic")
        listOf(result.toString())
    }
}

/**
 * 规划 Agent - 负责根据研究发现制定计划
 * @param executor LLM 执行器
 * @param tools 工具注册表
 */
class PlannerAgent(executor: SimpleOpenAIExecutor, tools: ToolRegistry) {
    private val agent = AIAgent(
        executor = executor,
        model = OpenAIModels.Chat.GPT4o,
        systemPrompt = SystemInstruction("You are a planner agent. Create a step-by-step plan based on research findings."),
        tools = tools
    )
    
    /**
     * 运行规划 Agent
     * @param findings 研究发现列表
     * @return 计划步骤列表
     */
    fun run(findings: List<String>): List<PlanStep> = runBlocking {
        val result = agent.run("Create plan based on: ${findings.joinToString()}")
        listOf(PlanStep("action1", result.toString()))
    }
}

/**
 * 执行 Agent - 负责执行计划步骤并报告结果
 * @param executor LLM 执行器
 * @param tools 工具注册表
 */
class ExecutorAgent(executor: SimpleOpenAIExecutor, tools: ToolRegistry) {
    private val agent = AIAgent(
        executor = executor,
        model = OpenAIModels.Chat.GPT4o,
        systemPrompt = SystemInstruction("You are an execution agent. Execute the given plan steps and report results."),
        tools = tools
    )
    
    /**
     * 运行执行 Agent
     * @param plan 计划步骤列表
     * @return 执行结果列表
     */
    fun run(plan: List<PlanStep>): List<ExecutionResult> = runBlocking {
        plan.map { step ->
            val result = agent.run("Execute: ${step.action}")
            ExecutionResult(step, result.toString())
        }
    }
}

/**
 * 多 Agent 系统 - 协调三个 Agent 协同工作
 * 工作流程: 研究 -> 规划 -> 执行
 * @param apiKey OpenAI API 密钥
 */
class MultiAgentSystem(private val apiKey: String) {
    // 创建 LLM 执行器
    private val executor = SimpleOpenAIExecutor(apiKey)
    
    // 创建工具注册表并注册所有工具
    private val tools = ToolRegistry {
        tool(::searchWeb)
        tool(::executeAction)
        tool(::compileReport)
    }
    
    // 初始化三个 Agent
    private val researchAgent = ResearchAgent(executor, tools)
    private val plannerAgent = PlannerAgent(executor, tools)
    private val executorAgent = ExecutorAgent(executor, tools)
    
    /**
     * 运行完整的多 Agent 系统
     * @param task 用户输入的任务
     * @return 最终结果描述
     */
    fun run(task: String): String {
        println("=== Starting Multi-Agent System ===")
        println("Task: $task\n")
        
        // 第一步: 运行研究 Agent
        println("[1/3] Running Research Agent...")
        val findings = researchAgent.run(task)
        println("Findings: $findings\n")
        
        // 第二步: 运行规划 Agent
        println("[2/3] Running Planner Agent...")
        val plan = plannerAgent.run(findings)
        println("Plan: $plan\n")
        
        // 第三步: 运行执行 Agent
        println("[3/3] Running Executor Agent...")
        val results = executorAgent.run(plan)
        println("Results: $results\n")
        
        println("=== Multi-Agent System Complete ===")
        return "Task completed with ${results.size} steps executed"
    }
}

/**
 * 程序入口点
 * @param args 命令行参数，第一个参数为任务描述
 */
fun main(args: Array<String>) {
    // 从环境变量获取 OpenAI API 密钥
    val apiKey = System.getenv("OPENAI_API_KEY") 
        ?: throw IllegalStateException("Please set OPENAI_API_KEY environment variable")
    
    // 创建多 Agent 系统实例
    val system = MultiAgentSystem(apiKey)
    
    // 获取用户任务，默认研究 Kotlin 后端开发优势
    val task = args.firstOrNull() ?: "What are the benefits of Kotlin for backend development?"
    val result = system.run(task)
    
    println("\nFinal Result: $result")
}
