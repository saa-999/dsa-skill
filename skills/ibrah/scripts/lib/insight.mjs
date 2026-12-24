// Questions asked of the lessons and the event log. Pure functions: no files, no clock, easy to test.
import { SEVERITIES } from './lesson.mjs';

/** After this many repeats a reminder is clearly not enough, and the lesson should become an automatic check. */
export const REPEATS_BEFORE_CHECK = 3;
const MAX_ASKS_PER_SESSION = 2;

export function usableLessons(lessons) {
  return lessons.filter((lesson) => lesson.status === 'active' && lesson.trusted);
}

/** Lessons that came from someone else, were edited by hand, or have no failure behind them. */
export function lessonsToReview(lessons) {
  return lessons.filter((lesson) => lesson.status === 'proposed' || (lesson.status === 'active' && !lesson.trusted));
}

/** Failures of the kind this lesson describes that happened after it was written. */
export function repeatsOf(lesson, events) {
  return events.filter((event) => event.type === 'failure' && lesson.fingerprints.includes(event.fingerprint)
    && event.at > lesson.createdAt).length;
}

export function sessionsShown(lesson, events) {
  return new Set(events.filter((event) => event.type === 'shown' && event.lessons?.includes(lesson.id))
    .map((event) => event.session)).size;
}

/** Failures that no lesson covers and nobody dismissed, one entry per kind, most frequent first. */
export function uncoveredFailures(lessons, events) {
  const covered = new Set(lessons.filter((lesson) => lesson.status !== 'retired' && (lesson.trusted
    || lesson.status === 'proposed')).flatMap((lesson) => lesson.fingerprints));
  for (const event of events) {
    if (event.type === 'dismissed') {
      covered.add(event.fingerprint);
    }
  }
  const kinds = new Map();
  for (const event of events) {
    if (event.type === 'failure' && !covered.has(event.fingerprint)) {
      const kind = kinds.get(event.fingerprint) ?? { count: 0, sessions: new Set() };
      kind.count++;
      kind.sessions.add(event.session);
      kind.last = event;
      kinds.set(event.fingerprint, kind);
    }
  }
  return [...kinds.values()].sort((a, b) => b.count - a.count || (a.last.at < b.last.at ? 1 : -1));
}

/** Uncovered failures of one conversation (a session, or one agent in it) that we have not asked about yet. */
export function failuresToAskAbout(lessons, events, { session, agent }) {
  const here = events.filter((event) => event.session === session && (event.agent ?? null) === (agent ?? null));
  return uncoveredFailures(lessons, events).flatMap((kind) => {
    const mine = here.filter((event) => event.type === 'failure' && event.fingerprint === kind.last.fingerprint);
    const asks = here.filter((event) => event.type === 'asked' && event.fingerprints.includes(kind.last.fingerprint));
    const last = mine.at(-1);
    const isNew = last && (asks.length === 0 || last.at > asks.at(-1).at);
    return isNew && asks.length < MAX_ASKS_PER_SESSION ? [{ failure: last, count: mine.length }] : [];
  });
}

/**
 * Most useful lessons first. A lesson learned in this project always applies here. A global one is left out when it is
 * for a language this project does not use; without a language (git, the shell, a way of working) it applies everywhere.
 */
export function rankLessons(lessons, events, { languages, agentType = '' }) {
  // A plugin's agent is called "plugin-name:debugger". Only its own name says what it does.
  const agentWords = new Set(agentType.split(':').at(-1).toLowerCase().split(/[^a-z0-9]+/).filter(Boolean));
  return usableLessons(lessons)
    .filter((lesson) => lesson.scope === 'project' || lesson.languages.length === 0
      || lesson.languages.some((name) => languages.has(name)))
    .map((lesson) => ({
      lesson,
      score: 2 * SEVERITIES.indexOf(lesson.severity)
        + 2 * Math.log2(1 + repeatsOf(lesson, events))
        + (lesson.scope === 'project' ? 2 : 0)
        + (lesson.tags.some((tag) => agentWords.has(tag)) ? 4 : 0),
    }))
    .sort((a, b) => b.score - a.score || (a.lesson.createdAt < b.lesson.createdAt ? 1 : -1))
    .map(({ lesson }) => lesson);
}
