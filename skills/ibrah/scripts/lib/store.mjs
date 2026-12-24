// Reading and writing files. Several agents run at once, so every write here is safe without a lock:
// an event is one append of one line, and a lesson is one file replaced by an atomic rename.
import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { contentHash, makeLesson } from './lesson.mjs';
import { ibrahHome } from './project.mjs';

const MAX_LOG_BYTES = 1_000_000;

// ---- Events: what happened, in order. Counts are computed from them, so there is no counter to corrupt. ----

export function appendEvent(project, event) {
  appendLine(path.join(project.stateDir, 'events.jsonl'), { at: new Date().toISOString(), ...event });
}

export function readEvents(project) {
  return ['events.old.jsonl', 'events.jsonl'].flatMap((name) => readLines(path.join(project.stateDir, name)));
}

/** Keeps at most two log files of about 1 MB each. */
export function rotateEvents(project) {
  const current = path.join(project.stateDir, 'events.jsonl');
  if (fs.existsSync(current) && fs.statSync(current).size > MAX_LOG_BYTES) {
    fs.renameSync(current, path.join(project.stateDir, 'events.old.jsonl'));
  }
}

function appendLine(file, value) {
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.appendFileSync(file, `${JSON.stringify(value)}\n`);
}

function readLines(file) {
  if (!fs.existsSync(file)) {
    return [];
  }
  return fs.readFileSync(file, 'utf8').split('\n').flatMap((line) => {
    try {
      const value = JSON.parse(line);
      return value && typeof value === 'object' ? [value] : [];
    } catch {
      return []; // the empty last line, or a line cut short by a crash: the other lines are still good
    }
  });
}

// ---- Lessons ----

/**
 * All lessons for a project. A lesson file inside a repository may have been written by anyone who can push to it,
 * so it carries trusted: false until this user approves that exact content on this machine.
 */
export function readLessons(project) {
  const approved = new Set(readLines(trustFile(project)).map((entry) => entry.hash));
  const invalid = [];
  const load = (dir, scope) => lessonFiles(dir).flatMap((file) => {
    try {
      const lesson = makeLesson(JSON.parse(fs.readFileSync(file, 'utf8')));
      if (`${lesson.id}.json` !== path.basename(file)) {
        throw new Error('the id does not match the file name');
      }
      return [{ ...lesson, scope, trusted: scope === 'global' || approved.has(contentHash(lesson)) }];
    } catch (error) {
      invalid.push({ file, reason: error.message });
      return [];
    }
  });
  const lessons = [...load(project.lessonsDir, 'project'), ...load(project.globalLessonsDir, 'global')];
  return { lessons, invalid };
}

function lessonFiles(dir) {
  if (!fs.existsSync(dir)) {
    return [];
  }
  return fs.readdirSync(dir).filter((name) => name.endsWith('.json')).sort().map((name) => path.join(dir, name));
}

/** Stores a lesson that this user, or an agent working for them on this machine, just wrote or approved. */
export function saveLesson(project, lesson, scope) {
  const clean = makeLesson(lesson); // also drops scope and trusted, which describe this machine, not the lesson
  const dir = scope === 'global' ? project.globalLessonsDir : project.lessonsDir;
  const file = path.join(dir, `${clean.id}.json`);
  fs.mkdirSync(dir, { recursive: true });
  const temporary = `${file}.${process.pid}.${crypto.randomBytes(3).toString('hex')}.tmp`;
  fs.writeFileSync(temporary, `${JSON.stringify(clean, null, 2)}\n`);
  fs.renameSync(temporary, file);
  if (scope === 'project') {
    appendLine(trustFile(project), { at: new Date().toISOString(), id: clean.id, hash: contentHash(clean) });
  }
  return { lesson: clean, file };
}

/** Approvals are kept apart from the event log because they must never be rotated away. */
function trustFile(project) {
  return path.join(project.stateDir, 'trust.jsonl');
}

// ---- Errors of ibrah itself ----

function errorFile() {
  return path.join(ibrahHome(), 'hook-errors.jsonl');
}

export function logOwnError(where, error) {
  appendLine(errorFile(), { at: new Date().toISOString(), where, error: String(error?.stack ?? error).slice(0, 2000) });
}

export function readOwnErrors() {
  return readLines(errorFile());
}
