import { Agent, run, handoff } from '@openai/agents';
import * as readline from 'readline';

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
使用 ask_user_confirmation 请求确认。`,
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
   - 需要执行操作 → executor
   - 需要审核结果 → reviewer

在关键步骤需要请求人工确认：
- 执行敏感操作前
- 完成主要阶段后`,
  handoffs: [
    handoff(researcherAgent),
    handoff(executorAgent),
    handoff(reviewerAgent),
  ],
});

function createReadline(): readline.Interface {
  return readline.createInterface({
    input: process.stdin,
    output: process.stdout,
  });
}

function askUser(question: string): Promise<string> {
  return new Promise((resolve) => {
    const rl = createReadline();
    rl.question(question, (answer) => {
      rl.close();
      resolve(answer);
    });
  });
}

async function main() {
  console.log('=== 多Agent协作系统 ===');
  console.log('输入任务，系统将协调多个agent完成工作');
  console.log('在关键步骤需要人工确认');
  console.log('');

  const task = await askUser('请输入任务: ');
  console.log('');

  const result = await run(coordinatorAgent, task);
  console.log('\n=== 结果 ===');
  console.log(result.finalOutput);
}

main().catch(console.error);