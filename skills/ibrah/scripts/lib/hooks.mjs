// What ibrah does at each Claude Code event. Every handler takes the event's input and returns the hook output,
// or null to stay silent.
import crypto from 'node:crypto';
import { describeFailure } from './failure.mjs';
import { failuresToAskAbout, lessonsToReview, rankLessons, usableLessons } from './insight.mjs';
import { AGENT_BUDGET, askForLessons, lessonDigest, reviewNotice, seenBefore, SESSION_BUDGET, unexplainedRepeat }
  from './messages.mjs';
import { detectLanguages, openProject } from './project.mjs';
import { appendEvent, readEvents, readLessons, rotateEvents } from './store.mjs';
import { toField } from './text.mjs';
import { wasSolved } from './transcript.mjs';

const MAX_FAILURES_PER_QUESTION = 5;
const EARLIER_FAILURES_WORTH_A_WARNING = 2;

const HANDLERS = {
  SessionStart: onSessionStart,
  SubagentStart: onSubagentStart,
  PostToolUseFailure: onCommandFailure,
  Stop: onStop,
  SubagentStop: onStop,
  PreToolUse: onShellCommand,
};

export function handleHook(input) {
  const handler = HANDLERS[input.hook_event_name];
  if (!handler) {
    return null;
  }
  const output = handler(input, openProject(process.env.CLAUDE_PROJECT_DIR || input.cwd || process.cwd()));
  return output && { hookSpecificOutput: { hookEventName: input.hook_event_name, ...output } };
}

function onSessionStart(input, project) {
  rotateEvents(project);
  const { lessons } = readLessons(project);
  const toReview = lessonsToReview(lessons).length;
  const parts = [
    showLessons(input, project, lessons, { budget: SESSION_BUDGET, heading: 'Lessons from earlier work on this project.' }),
    toReview > 0 ? reviewNotice(project, toReview) : '',
  ].filter(Boolean);
  return parts.length > 0 ? { additionalContext: parts.join('\n\n') } : null;
}

function onSubagentStart(input, project) {
  const { lessons } = readLessons(project);
  const text = showLessons(input, project, lessons,
    { budget: AGENT_BUDGET, heading: 'Lessons from earlier work, most relevant to you first.' });
  return text ? { additionalContext: text } : null;
}

function showLessons(input, project, lessons, { budget, heading }) {
  if (usableLessons(lessons).length === 0) {
    return ''; // the common case in a new project: do not scan the folder for nothing
  }
  const events = readEvents(project);
  const ranked = rankLessons(lessons, events,
    { languages: detectLanguages(project.root), agentType: input.agent_type });
  const { text, shown } = lessonDigest(ranked, events, { budget, heading });
  if (shown.length > 0) {
    appendEvent(project, { type: 'shown', session: input.session_id, lessons: shown });
  }
  return text;
}

function onCommandFailure(input, project) {
  const command = input.tool_input?.command ?? '';
  const isOurs = command.includes('ibrah.mjs'); // a mistyped "add" is not something to learn from
  const failure = input.is_interrupt || isOurs ? null : describeFailure(command, input.error ?? '');
  if (!failure) {
    return null;
  }
  const { lessons } = readLessons(project);
  const events = readEvents(project);
  appendEvent(project, {
    type: 'failure',
    id: `F-${crypto.randomBytes(4).toString('hex')}`,
    session: input.session_id,
    toolUse: input.tool_use_id,
    ...(input.agent_id && { agent: input.agent_id, agentType: toField(input.agent_type, 80) }),
    ...failure,
  });
  const lesson = usableLessons(lessons).find((candidate) => candidate.fingerprints.includes(failure.fingerprint));
  if (lesson) {
    return { additionalContext: seenBefore(lesson, events) };
  }
  const earlier = events.filter((event) => event.type === 'failure' && event.fingerprint === failure.fingerprint
    && event.session !== input.session_id).length;
  const isDismissed = events.some((event) => event.type === 'dismissed' && event.fingerprint === failure.fingerprint);
  return earlier >= EARLIER_FAILURES_WORTH_A_WARNING && !isDismissed
    ? { additionalContext: unexplainedRepeat(earlier) } : null;
}

/**
 * Runs when the main conversation or one agent finishes. Each is asked only about its own failures, and only once they
 * are solved: a question about an open problem costs a turn and can only be answered with a guess.
 */
function onStop(input, project) {
  const isInternalAgent = input.hook_event_name === 'SubagentStop' && !input.agent_type;
  if (input.stop_hook_active || isInternalAgent) {
    return null;
  }
  const agent = input.hook_event_name === 'SubagentStop' ? input.agent_id : null;
  const events = readEvents(project);
  if (!events.some((event) => event.type === 'failure' && event.session === input.session_id)) {
    return null;
  }
  const transcript = agent ? input.agent_transcript_path : input.transcript_path;
  const items = failuresToAskAbout(readLessons(project).lessons, events, { session: input.session_id, agent })
    .filter(({ failure }) => wasSolved(transcript, failure))
    .slice(0, MAX_FAILURES_PER_QUESTION);
  if (items.length === 0) {
    return null;
  }
  appendEvent(project, {
    type: 'asked',
    session: input.session_id,
    ...(agent && { agent }),
    fingerprints: items.map(({ failure }) => failure.fingerprint),
  });
  return { additionalContext: askForLessons(project, items, { onlyLastMessageCounts: agent !== null || isScripted() }) };
}

/** True for "claude -p" and the Agent SDK. They return the last message as the answer, just as an agent does. */
function isScripted() {
  return (process.env.CLAUDE_CODE_ENTRYPOINT ?? '').startsWith('sdk');
}

/** Making a lesson trusted, or global, is the user's decision, so those two commands always ask them. */
function onShellCommand(input) {
  const action = /ibrah\.mjs["']?\s+["']?(approve|promote)\b/.exec(input.tool_input?.command ?? '')?.[1];
  if (!action) {
    return null;
  }
  return {
    permissionDecision: 'ask',
    permissionDecisionReason: action === 'approve'
      ? 'ibrah: an approved lesson is shown to Claude in every later session of this project. Only the user can confirm '
        + 'this, here or by running the command in their own terminal.'
      : 'ibrah: a promoted lesson is shown to Claude in all of the user\'s projects. Only the user can confirm this, here '
        + 'or by running the command in their own terminal.',
  };
}
