// The shape of a lesson, and the rules every lesson must meet before it is stored or shown.
import crypto from 'node:crypto';
import { toField } from './text.mjs';

export const SEVERITIES = ['low', 'medium', 'high'];
const STATUSES = ['active', 'proposed', 'retired'];
const TEXT_LIMITS = { title: 120, problem: 500, cause: 500, fix: 600, detect: 400 };
const REQUIRED = ['title', 'problem', 'cause', 'fix'];

/**
 * Builds a clean lesson from untrusted input (command-line flags, a file, or a lesson pulled from git).
 * Every text field is redacted and cut to its limit here, so no other code needs to remember to do it.
 *
 * @throws {Error} listing everything that is wrong, so the caller can fix it in one go
 */
export function makeLesson(input) {
  const lesson = {};
  const problems = [];
  for (const [field, limit] of Object.entries(TEXT_LIMITS)) {
    lesson[field] = toField(input[field], limit);
    if (REQUIRED.includes(field) && lesson[field].length < 5) {
      problems.push(`"${field}" is missing or too short`);
    }
  }
  lesson.severity = input.severity ?? 'medium';
  if (!SEVERITIES.includes(lesson.severity)) {
    problems.push(`"severity" must be one of ${SEVERITIES.join(', ')}`);
  }
  lesson.status = input.status ?? 'proposed';
  if (!STATUSES.includes(lesson.status)) {
    problems.push(`"status" must be one of ${STATUSES.join(', ')}`);
  }
  lesson.id = input.id ?? newLessonId();
  if (!/^L-\d{8}-[0-9a-f]{6}$/.test(lesson.id)) {
    problems.push('"id" is not a lesson id'); // the id becomes a file name, so its shape matters
  }
  const createdAt = new Date(input.createdAt ?? Date.now());
  if (Number.isNaN(createdAt.getTime())) {
    problems.push('"createdAt" is not a date');
  } else {
    lesson.createdAt = createdAt.toISOString(); // one format, so dates can be compared as text
  }
  lesson.tags = toWords(input.tags);
  lesson.languages = toWords(input.languages);
  lesson.fingerprints = toWords(input.fingerprints).filter((word) => /^[0-9a-f]{12}$/.test(word));
  if (problems.length > 0) {
    throw new Error(`not a valid lesson: ${problems.join('; ')}`);
  }
  return lesson;
}

function newLessonId() {
  const day = new Date().toISOString().slice(0, 10).replaceAll('-', '');
  return `L-${day}-${crypto.randomBytes(3).toString('hex')}`;
}

function toWords(value) {
  const list = Array.isArray(value) ? value : String(value ?? '').split(',');
  const words = list.map((word) => toField(word, 40).toLowerCase()).filter(Boolean);
  return [...new Set(words)].slice(0, 12);
}

/** Changes when any field changes. Approval is tied to this value, so an edited lesson must be approved again. */
export function contentHash(lesson) {
  const canonical = JSON.stringify(lesson, Object.keys(lesson).sort());
  return crypto.createHash('sha256').update(canonical).digest('hex');
}
