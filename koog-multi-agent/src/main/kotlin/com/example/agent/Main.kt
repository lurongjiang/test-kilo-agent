package com.example.agent

import ai.koog.aicore.instruction.SystemInstruction
import ai.koog.aicore.models.openai.OpenAIModels
import ai.koog.aicore.prompt.executor.SimpleOpenAIExecutor
import ai.koog.agents.AIAgent
import ai.koog.agents.features.tools.ToolRegistry
import ai.koog.agents.features.tools.llmDescription
import ai.koog.agents.features.tools.tool
import kotlinx.coroutines.runBlocking

data class PlanStep(val action: String, val description: String)
data class ExecutionResult(val step: PlanStep, val output: String)

@Tool
@LLMDescription("Search for information about a topic. Returns key findings.")
fun searchWeb(query: String): List<String> {
    return listOf(
        "Finding 1: $query - relevant information",
        "Finding 2: $query - additional data",
        "Finding 3: $query - expert analysis"
    )
}

@Tool
@LLMDescription("Execute a planned action and return the result.")
fun executeAction(action: String): String {
    return "Executed: $action - completed successfully"
}

@Tool
@LLMDescription("Compile research findings into a final report.")
fun compileReport(findings: List<String>): String {
    return findings.joinToString("\n## ")
        .let { "## $it" }
        .let { "Report:\n$it" }
}

class ResearchAgent(executor: SimpleOpenAIExecutor, tools: ToolRegistry) {
    private val agent = AIAgent(
        executor = executor,
        model = OpenAIModels.Chat.GPT4o,
        systemPrompt = SystemInstruction("You are a research agent. Search for information about the given topic and provide findings."),
        tools = tools
    )
    
    fun run(topic: String): List<String> = runBlocking {
        val result = agent.run("Research: $topic")
        listOf(result.toString())
    }
}

class PlannerAgent(executor: SimpleOpenAIExecutor, tools: ToolRegistry) {
    private val agent = AIAgent(
        executor = executor,
        model = OpenAIModels.Chat.GPT4o,
        systemPrompt = SystemInstruction("You are a planner agent. Create a step-by-step plan based on research findings."),
        tools = tools
    )
    
    fun run(findings: List<String>): List<PlanStep> = runBlocking {
        val result = agent.run("Create plan based on: ${findings.joinToString()}")
        listOf(PlanStep("action1", result.toString()))
    }
}

class ExecutorAgent(executor: SimpleOpenAIExecutor, tools: ToolRegistry) {
    private val agent = AIAgent(
        executor = executor,
        model = OpenAIModels.Chat.GPT4o,
        systemPrompt = SystemInstruction("You are an execution agent. Execute the given plan steps and report results."),
        tools = tools
    )
    
    fun run(plan: List<PlanStep>): List<ExecutionResult> = runBlocking {
        plan.map { step ->
            val result = agent.run("Execute: ${step.action}")
            ExecutionResult(step, result.toString())
        }
    }
}

class MultiAgentSystem(private val apiKey: String) {
    private val executor = SimpleOpenAIExecutor(apiKey)
    
    private val tools = ToolRegistry {
        tool(::searchWeb)
        tool(::executeAction)
        tool(::compileReport)
    }
    
    private val researchAgent = ResearchAgent(executor, tools)
    private val plannerAgent = PlannerAgent(executor, tools)
    private val executorAgent = ExecutorAgent(executor, tools)
    
    fun run(task: String): String {
        println("=== Starting Multi-Agent System ===")
        println("Task: $task\n")
        
        println("[1/3] Running Research Agent...")
        val findings = researchAgent.run(task)
        println("Findings: $findings\n")
        
        println("[2/3] Running Planner Agent...")
        val plan = plannerAgent.run(findings)
        println("Plan: $plan\n")
        
        println("[3/3] Running Executor Agent...")
        val results = executorAgent.run(plan)
        println("Results: $results\n")
        
        println("=== Multi-Agent System Complete ===")
        return "Task completed with ${results.size} steps executed"
    }
}

fun main(args: Array<String>) {
    val apiKey = System.getenv("OPENAI_API_KEY") 
        ?: throw IllegalStateException("Please set OPENAI_API_KEY environment variable")
    
    val system = MultiAgentSystem(apiKey)
    
    val task = args.firstOrNull() ?: "What are the benefits of Kotlin for backend development?"
    val result = system.run(task)
    
    println("\nFinal Result: $result")
}
