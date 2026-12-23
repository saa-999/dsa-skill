// The one place that reads Claude Code's transcript. Its format is not a public contract, so when it cannot be
// understood the answer is "maybe solved": the worst case is then one question too many, not a lost lesson.
import fs from 'node:fs';
import { programsIn } from './failure.mjs';

const MAX_TAIL_BYTES = 4_000_000; // long sessions reach many megabytes, and what matters is at the end

/** True when the program that failed has run successfully since. */
export function wasSolved(transcriptPath, failure) {
  const results = shellResults(transcriptPath);
  const failedAt = results.findIndex(({ id }) => id === failure.toolUse);
  return failedAt === -1
    || results.slice(failedAt + 1).some(({ ok, command }) => ok && programsIn(command).includes(failure.program));
}

/** Finished shell commands in order, as { id, command, ok }. */
function shellResults(transcriptPath) {
  const commands = new Map();
  const results = [];
  for (const line of readTail(transcriptPath).split('\n')) {
    for (const block of contentOf(line)) {
      if (block.type === 'tool_use' && typeof block.input?.command === 'string' && !block.input.run_in_background) {
        commands.set(block.id, block.input.command);
      } else if (block.type === 'tool_result' && commands.has(block.tool_use_id)) {
        results.push({ id: block.tool_use_id, command: commands.get(block.tool_use_id), ok: block.is_error !== true });
      }
    }
  }
  return results;
}

function contentOf(line) {
  try {
    const content = JSON.parse(line).message?.content;
    return Array.isArray(content) ? content : [];
  } catch {
    return []; // the first line of a tail is usually cut in half
  }
}

function readTail(file) {
  if (!file || !fs.existsSync(file)) {
    return '';
  }
  const handle = fs.openSync(file, 'r');
  try {
    const { size } = fs.fstatSync(handle);
    const buffer = Buffer.alloc(Math.min(size, MAX_TAIL_BYTES));
    fs.readSync(handle, buffer, 0, buffer.length, size - buffer.length);
    return buffer.toString('utf8');
  } finally {
    fs.closeSync(handle);
  }
}
