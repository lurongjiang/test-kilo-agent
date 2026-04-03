# Koog Multi-Agent Project

A Kotlin-based multi-agent system built with JetBrains Koog framework.

## Project Structure

```
koog-multi-agent/
├── settings.gradle.kts
├── build.gradle.kts
└── src/main/kotlin/com/example/agent/
    └── Main.kt
```

## Prerequisites

- JDK 21+
- Gradle 8.x
- OpenAI API Key

## Setup

1. **Clone or download this project**

2. **Set your OpenAI API key:**
   ```bash
   export OPENAI_API_KEY=your_api_key_here
   ```

3. **Build the project:**
   ```bash
   gradle build
   ```

4. **Run:**
   ```bash
   gradle run --args="Your task here"
   ```

## Architecture

This project implements a **three-agent system**:

1. **Research Agent** - Searches for information about the given topic
2. **Planner Agent** - Creates a step-by-step plan based on research
3. **Executor Agent** - Executes the plan and returns results

Each agent is an independent Koog AI Agent with its own tools and system prompt. They communicate through a shared workflow where output from one agent feeds into the next.

## Customization

- Add more tools by creating new functions with `@Tool` and `@LLMDescription` annotations
- Modify system prompts to change agent behavior
- Add more agents to the system for complex workflows
- Enable persistence for fault-tolerant execution
