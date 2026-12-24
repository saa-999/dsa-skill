// Understanding one failed command: is it a real failure, and is it the same failure as one we saw before?
import crypto from 'node:crypto';
import { stripAnsi, toField } from './text.mjs';

/** These answer "no" with exit code 1. That is a result, not a failure. */
const EXIT_1_MEANS_NO = new Set(['grep', 'egrep', 'fgrep', 'rg', 'ag', 'findstr', 'diff', 'cmp', 'test', '[', '[[',
  'which', 'where', 'command', 'type', 'pgrep', 'false']);
const GIT_QUESTIONS = /\bgit\b.*(--exit-code|--quiet|--is-ancestor|check-ignore|config --get)/;

const LANGUAGE_OF_PROGRAM = {
  java: 'java', javac: 'java', mvn: 'java', mvnw: 'java', gradle: 'java', gradlew: 'java',
  python: 'python', python3: 'python', py: 'python', pytest: 'python', pip: 'python', pip3: 'python', uv: 'python',
  poetry: 'python', node: 'javascript', npm: 'javascript', npx: 'javascript', yarn: 'javascript', pnpm: 'javascript',
  bun: 'javascript', deno: 'javascript', tsc: 'typescript', go: 'go', cargo: 'rust', rustc: 'rust', gcc: 'c',
  'g++': 'cpp', clang: 'c', 'clang++': 'cpp', cmake: 'cpp', dotnet: 'csharp', dart: 'dart', flutter: 'dart',
  ruby: 'ruby', bundle: 'ruby', php: 'php', composer: 'php', swift: 'swift',
};

/** Returns null when the command did not really fail. */
export function describeFailure(command, error) {
  const output = stripAnsi(error).replace(/\r\n?/g, '\n').slice(0, 20_000);
  const exitCode = Number(/^Exit code (\d+)/.exec(output)?.[1] ?? NaN);
  // The shell reports the exit code of the last command in the line, so that is the one that failed.
  const program = programsIn(command).at(-1) ?? '';
  if (exitCode === 1 && (EXIT_1_MEANS_NO.has(program) || GIT_QUESTIONS.test(command))) {
    return null;
  }
  const { line, isSpecific } = mostTellingLine(output);
  // "expected 3 to be 4", a division by zero or an empty output can have any cause. Tie such failures to the command that
  // failed, so a lesson about one of them is not offered for all of them.
  const failedPart = splitOutsideQuotes(command).at(-1) ?? '';
  const key = isSpecific ? normalize(line) : `${normalize(failedPart)} | ${normalize(line)}`;
  return {
    fingerprint: crypto.createHash('sha256').update(key).digest('hex').slice(0, 12),
    headline: toField(line || `exit code ${exitCode}, no output`, 200),
    command: toField(command, 300),
    program,
    language: LANGUAGE_OF_PROGRAM[program] ?? null,
  };
}

/** The program each part of a command line runs: "cd a && node b.js | tail" gives cd, node, tail. */
export function programsIn(command) {
  return splitOutsideQuotes(command).map(programOf);
}

function programOf(segment) {
  const words = segment.match(/"[^"]*"|'[^']*'|\S+/g) ?? []; // a quoted path may contain spaces
  const first = words.find((word) => !/^\w+=/.test(word) && !['sudo', 'time', 'env', '('].includes(word)) ?? '';
  return first.replace(/^["']|["']$/g, '').split(/[\\/]/).at(-1).replace(/\.(exe|cmd|bat|ps1)$/i, '').toLowerCase();
}

function splitOutsideQuotes(command) {
  const segments = [''];
  let quote = null;
  for (const char of command) {
    if (quote) {
      quote = char === quote ? null : quote;
    } else if (char === '"' || char === "'") {
      quote = char;
    } else if (';|&\n'.includes(char)) {
      segments.push('');
      continue;
    }
    segments[segments.length - 1] += char;
  }
  return segments.filter((segment) => segment.trim() !== '');
}

const NAMED_ERROR = /^\s*(?:Uncaught |Exception in thread "[^"]*" |Caused by: )?[\w.$]*(?:Error|Exception|Panic)\b(?:\s*\[[^\]]*\])?\s*:/;
const COMPILER_ERROR = /(?:^|[\s:)])(?:fatal )?error(?:\[?\s*[A-Z]*\d+\]?)?\s*:/i;
const TOOL_ERROR = /^(?:fatal|panic|npm err!|npm error|err!|e:|failed|failure)\b/i;
const HINT_OF_ERROR = /\b(?:cannot|can't|could not|unable to|not found|no such|denied|refused|undefined|unresolved|invalid|timed out|not recognized|segmentation fault|conflict)\b/i;
const MAX_LINE = 1000; // a minified file can print one enormous line; its start is enough to recognise it
const VAGUE = /\bassert(?:ion)?|\bexpected\b.*\b(?:but|to|got|received|was)\b|\btests? failed\b|exit(?:ed with)? (?:code|status)|^npm (?:err!|error) (?:code|errno|a complete log)/i;
/** Real errors, but ones that name a symptom shared by many unrelated mistakes. */
const ANY_CAUSE = /ZeroDivisionError|ArithmeticException|division by zero|divide by zero|index out of (?:range|bounds)|IndexOutOfBounds|NullPointerException|null reference|nil pointer|Cannot read propert(?:y|ies) of|StackOverflow|RecursionError|Maximum call stack|OutOfMemory|segmentation fault/i;

function mostTellingLine(output) {
  const lines = output.split('\n').slice(0, 400).map((line) => line.slice(0, MAX_LINE).trim())
    .filter((line) => line !== '' && !/^Exit code \d+$/.test(line));
  // Python prints the cause last; compilers and most other tools print it first.
  const ordered = output.includes('Traceback (most recent call last)') ? [...lines].reverse() : lines;
  let best = { line: lines[0] ?? '', score: 0 };
  for (const line of ordered) {
    const score = scoreOf(line);
    if (score > best.score) {
      best = { line, score };
    }
  }
  return { line: best.line, isSpecific: best.score >= 2 && !ANY_CAUSE.test(best.line) };
}

function scoreOf(line) {
  if (VAGUE.test(line)) {
    return 1;
  }
  if (NAMED_ERROR.test(line)) {
    return 5;
  }
  if (COMPILER_ERROR.test(line)) {
    return 4;
  }
  if (TOOL_ERROR.test(line)) {
    return 3;
  }
  return HINT_OF_ERROR.test(line) ? 2 : 0;
}

/** Removes what differs between two runs of the same failure: folders, line numbers, addresses, times. */
function normalize(text) {
  return text.slice(0, MAX_LINE)
    .replace(/(?:[A-Za-z]:)?(?:[\\/]+[^\\/\s:"'()<>|]+)+[\\/]+/g, '') // keep the file name, drop its folders
    .replace(/\b[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}\b/gi, '#')
    .replace(/\b0x[0-9a-f]+\b|\b[0-9a-f]{12,}\b/gi, '#')
    .replace(/\d+/g, '#')
    .replace(/\s+/g, ' ')
    .trim()
    .toLowerCase();
}
