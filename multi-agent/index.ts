import { Agent, run, handoff, RunContext, tool } from '@openai/agents';
import * as readline from 'readline';
import { z } from 'zod/v4';

function askUser(question: string): Promise<string> {
  return new Promise((resolve) => {
    const rl = readline.createInterface({
      input: process.stdin,
      output: process.stdout,
    });
    rl.question(question, (answer) => {
      rl.close();
      resolve(answer);
    });
  });
}

const researcherAgent = new Agent({
  name: 'researcher',
  instructions: `你是一个专业的研究员，负责收集和分析信息。
你的任务：
1. 理解用户需求
2. 收集相关信息
3. 提供研究报告

你只能提供信息和建议，不能直接执行操作。`,
});

const executorAgent = new Agent({
  name: 'executor',
  instructions: `你是一个专业的执行者，负责执行具体的操作任务。
你可以通过各种工具来完成任务。

在执行任何可能产生影响的操作之前，必须先征得用户确认。
使用 ask_confirmation 请求确认。`,
  tools: [
    tool({
      name: 'ask_confirmation',
      description: '请求用户确认后再继续执行',
      parameters: z.object({
        message: z.string().describe('需要确认的信息'),
        action: z.string().describe('要执行的操作描述'),
      }),
      execute: async (args) => {
        const { message, action } = args as { message: string; action: string };
        const confirmed = await askForConfirmation(message, action);
        if (!confirmed) {
          throw new Error('用户拒绝了操作');
        }
        return '用户已确认，继续执行';
      },
    }),
  ],
});

const reviewerAgent = new Agent({
  name: 'reviewer',
  instructions: `你是一个专业的审核员，负责审核执行结果。
你需要：
1. 检查执行结果是否符合要求
2. 识别潜在的问题
3. 提供改进建议

你只能提供审核意见，不能直接修改或执行操作。`,
});

const coordinatorAgent = new Agent({
  name: 'coordinator',
  instructions: `你是一个智能任务协调者，负责分解和分配任务给子agent。

工作流程：
1. 理解用户请求
2. 将任务分解为子任务
3. 根据子任务类型分配给合适的agent：
   - 需要收集信息 → researcher
   - 需要执行操作 → executor (执行前需确认)
   - 需要审核结果 → reviewer

在关键步骤需要请求人工确认：
- 执行敏感操作前
- 完成主要阶段后

使用 ask_confirmation 工具请求用户确认。`,
  handoffs: [
    handoff(researcherAgent),
    handoff(executorAgent),
    handoff(reviewerAgent),
  ],
  tools: [
    tool({
      name: 'ask_confirmation',
      description: '请求用户确认后再继续执行',
      parameters: z.object({
        message: z.string().describe('需要确认的信息'),
        action: z.string().describe('要执行的操作描述'),
      }),
      execute: async (args) => {
        const { message, action } = args as { message: string; action: string };
        const confirmed = await askForConfirmation(message, action);
        if (!confirmed) {
          throw new Error('用户拒绝了操作');
        }
        return '用户已确认，继续执行';
      },
    }),
  ],
});

function askForConfirmation(message: string, action: string): Promise<boolean> {
  return new Promise((resolve) => {
    console.log('\n' + '='.repeat(50));
    console.log('需要确认');
    console.log('-'.repeat(50));
    console.log(message);
    console.log('-'.repeat(50));
    console.log(`操作: ${action}`);
    console.log('='.repeat(50));

    const rl = readline.createInterface({
      input: process.stdin,
      output: process.stdout,
    });
    rl.question('\n确认执行? (y/n): ', (answer) => {
      rl.close();
      const confirmed = answer.toLowerCase().startsWith('y');
      if (confirmed) {
        console.log('✓ 已确认\n');
      } else {
        console.log('✗ 已拒绝\n');
      }
      resolve(confirmed);
    });
  });
}

async function main() {
  console.log('=== 多Agent协作系统 (带人工确认) ===');
  console.log('输入任务，系统将协调多个agent完成工作');
  console.log('在关键步骤需要人工确认\n');

  if (!process.env.OPENAI_API_KEY) {
    console.log('请设置 OPENAI_API_KEY 环境变量');
    console.log('示例: export OPENAI_API_KEY="sk-..."');
    process.exit(1);
  }

  const task = await askUser('请输入任务: ');
  console.log('\n处理中...\n');

  const result = await run(coordinatorAgent, task);

  console.log('\n' + '='.repeat(50));
  console.log('=== 最终结果 ===');
  console.log('='.repeat(50));
  console.log(result.finalOutput);
}

main().catch(console.error);