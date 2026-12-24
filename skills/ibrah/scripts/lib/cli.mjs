// The commands a person, or Claude on their behalf, can run.
import fs from 'node:fs';
import path from 'node:path';
import { parseArgs } from 'node:util';
import { dashboardPage } from './dashboard.mjs';
import { lessonsToReview, REPEATS_BEFORE_CHECK, repeatsOf, sessionsShown, uncoveredFailures, usableLessons } from './insight.mjs';
import { makeLesson } from './lesson.mjs';
import { builtInPacks, readPack, toPack } from './pack.mjs';
import { detectLanguages, openProject } from './project.mjs';
import { appendEvent, readEvents, readLessons, readOwnErrors, saveLesson } from './store.mjs';

export const HELP = `ibrah: lessons from failures, so the same mistake is not made twice.

  list [--all]          lessons in use (--all: also proposed, unapproved and retired)
  show <lesson>         one lesson in full
  pending               failures that have no lesson yet
  add --from <failure> --title --problem --cause --fix [--detect] [--tags a,b] [--languages a,b] [--severity ...]
      [--file <json>]   record a lesson; without --from it waits for your approval
  dismiss <failure>     stop asking about this kind of failure
  review                lessons waiting for your approval
  approve <lesson>...   trust lessons in this project
  promote <lesson>      use a lesson in all your projects
  retire <lesson>       stop showing a lesson; the file stays
  stats                 which lessons work and which mistakes keep coming back
  dashboard [--lang ar] the same and more as one offline HTML page [--out <file>]
  export <file> [<lesson>...]   write lessons in use to a file that others can import
  import <file or pack> [--all]   take over lessons; each one waits for your approval. Without a name: the packs that come
                        with ibrah. Lessons for languages this project does not use are left out, except with --all

  --project <folder>    the project to work on (default: the current folder)`;

const OPTIONS = {
  project: { type: 'string' }, all: { type: 'boolean' }, from: { type: 'string', multiple: true },
  file: { type: 'string' }, title: { type: 'string' }, problem: { type: 'string' }, cause: { type: 'string' },
  fix: { type: 'string' }, detect: { type: 'string' }, tags: { type: 'string' }, languages: { type: 'string' },
  severity: { type: 'string' }, lang: { type: 'string' }, out: { type: 'string' }, force: { type: 'boolean' },
};
const COMMANDS = { list, show, pending, add, dismiss, review, approve, promote, retire, stats,
  dashboard, export: exportLessons, import: importLessons };

/** Returns the text to print. Throws an Error with a message for the user when the request cannot be done. */
export function runCommand(argv) {
  // The command comes first, always: the hook that asks the user before "approve" and "promote" relies on it.
  const [name = 'help', ...rest] = argv;
  if (name === 'help') {
    return HELP;
  }
  if (!Object.hasOwn(COMMANDS, name)) {
    throw new Error(`unknown command "${name}"\n\n${HELP}`);
  }
  const { values, positionals } = parseArgs({ args: rest, options: OPTIONS, allowPositionals: true });
  const project = openProject(values.project ?? process.cwd());
  return COMMANDS[name]({ project, values, target: positionals[0], targets: positionals, events: readEvents(project), ...readLessons(project) });
}

function list({ lessons, values, events, invalid }) {
  const chosen = values.all ? lessons : lessons.filter((lesson) => lesson.status === 'active' && lesson.trusted);
  const lines = chosen.map((lesson) => summary(lesson, events));
  if (lines.length === 0) {
    lines.push(values.all ? 'No lessons yet.' : 'No lessons in use yet. "list --all" also shows the ones that wait for review.');
  }
  return [...lines, ...invalid.map(({ file, reason }) => `Skipped ${file}: ${reason}`)].join('\n');
}

function summary(lesson, events) {
  const state = lesson.status === 'active' && !lesson.trusted ? 'not approved' : lesson.status;
  return `${lesson.id}  ${state}, ${lesson.scope}, ${lesson.severity}, repeated ${repeatsOf(lesson, events)}x  ${lesson.title}`;
}

function show({ lessons, target, events }) {
  const lesson = find(lessons, target);
  return [
    summary(lesson, events),
    ...['problem', 'cause', 'fix', 'detect'].map((field) => `${field}: ${lesson[field] || '-'}`),
    `tags: ${lesson.tags.join(', ') || '-'}   languages: ${lesson.languages.join(', ') || 'any'}   written: ${lesson.createdAt}`,
  ].join('\n');
}

function pending({ lessons, events }) {
  const kinds = uncoveredFailures(lessons, events);
  return kinds.length === 0 ? 'Every recorded failure has a lesson or was dismissed.'
    : kinds.map(({ last, count, sessions }) =>
      `${last.id}  ${count}x in ${sessions.size} session(s)  ${last.command} => ${last.headline}`).join('\n');
}

function add({ project, values, lessons, events }) {
  const fromFile = values.file ? JSON.parse(fs.readFileSync(values.file, 'utf8')) : {};
  const failures = (values.from ?? []).map((id) => findFailure(events, id));
  const fingerprints = [...new Set(failures.map((failure) => failure.fingerprint))];
  const existing = lessons.find((lesson) => lesson.status !== 'retired'
    && lesson.fingerprints.some((fingerprint) => fingerprints.includes(fingerprint)));
  if (existing) {
    throw new Error(`${existing.id} already covers this failure: "${existing.title}". `
      + 'Retire it first if the new lesson is better.');
  }
  const { title, problem, cause, fix, detect, tags, severity } = { ...fromFile, ...values };
  const languages = values.languages ?? fromFile.languages ?? failures.map((failure) => failure.language).filter(Boolean);
  // A lesson with a real failure behind it can be used right away. Without one it is only a claim, possibly planted by
  // a web page or a file that Claude read, so a person has to approve it.
  const status = failures.length > 0 ? 'active' : 'proposed';
  const { lesson, file } = saveLesson(project,
    makeLesson({ title, problem, cause, fix, detect, tags, severity, languages, fingerprints, status }), 'project');
  return `Saved ${lesson.id} (${lesson.status}): ${lesson.title}\n${file}`
    + (status === 'proposed' ? '\nIt has no recorded failure behind it, so it is not used until the user approves it.' : '');
}

function dismiss({ project, events, target }) {
  const failure = findFailure(events, target);
  appendEvent(project, { type: 'dismissed', fingerprint: failure.fingerprint });
  return `Dismissed: ${failure.headline}`;
}

function review({ lessons, events }) {
  const waiting = lessonsToReview(lessons);
  return waiting.length === 0 ? 'Nothing to review.'
    : waiting.map((lesson) => show({ lessons, target: lesson.id, events })).join('\n\n');
}

function approve({ project, lessons, targets }) {
  // All are looked up first, so that a mistyped id approves nothing.
  const chosen = (targets.length > 0 ? targets : [undefined]).map((id) => find(lessons, id));
  return chosen.map((lesson) => {
    saveLesson(project, { ...lesson, status: 'active' }, lesson.scope);
    return `Approved ${lesson.id}: ${lesson.title}`;
  }).join('\n');
}

function promote({ project, lessons, target }) {
  const lesson = find(lessons, target);
  if (lesson.status !== 'active' || !lesson.trusted) {
    throw new Error(`${lesson.id} must be approved in this project before it is used everywhere`);
  }
  saveLesson(project, lesson, 'global');
  if (lesson.scope === 'project') {
    saveLesson(project, { ...lesson, status: 'retired' }, 'project'); // otherwise it would be shown twice here
  }
  return `${lesson.id} is now used in all your projects: ${lesson.title}`;
}

function retire({ project, lessons, target }) {
  const lesson = find(lessons, target);
  saveLesson(project, { ...lesson, status: 'retired' }, lesson.scope);
  return `Retired ${lesson.id}: ${lesson.title}`;
}

function stats({ project, lessons, events, invalid }) {
  const active = lessons.filter((lesson) => lesson.status === 'active' && lesson.trusted);
  const ownErrors = readOwnErrors();
  const lines = [
    `Project ${project.root}`,
    `${active.length} lesson(s) in use, ${lessonsToReview(lessons).length} to review, `
      + `${uncoveredFailures(lessons, events).length} kind(s) of failure without a lesson`,
    ...active.map((lesson) => {
      const repeats = repeatsOf(lesson, events);
      const verdict = repeats === 0 ? 'holding' : repeats < REPEATS_BEFORE_CHECK ? 'came back' : 'NOT WORKING: make it a check';
      return `${lesson.id}  shown in ${sessionsShown(lesson, events)} session(s), repeated ${repeats}x  ${verdict}  ${lesson.title}`;
    }),
  ];
  if (invalid.length > 0) {
    lines.push(`${invalid.length} lesson file(s) could not be read; "list" says why`);
  }
  if (ownErrors.length > 0) {
    lines.push(`ibrah itself failed ${ownErrors.length} time(s). Last: ${ownErrors.at(-1).error.split('\n')[0]}`);
  }
  return lines.join('\n');
}

function dashboard({ project, lessons, events, values }) {
  const page = dashboardPage({ name: path.basename(project.root), lessons, events, now: new Date(), lang: values.lang ?? 'en' });
  // By default next to the raw failures in the home folder: the page shows commands, which do not belong in a repository.
  const file = values.out ? path.resolve(values.out) : path.join(project.stateDir, 'dashboard.html');
  writeNew(file, page, values.force || !values.out);
  return `Open this file in a browser:\n${file}`;
}

function exportLessons({ lessons, targets: [file, ...ids], values }) {
  if (!file) {
    throw new Error('which file? For example: export team-lessons.json');
  }
  const chosen = ids.length > 0 ? ids.map((id) => find(lessons, id)) : usableLessons(lessons);
  if (chosen.length === 0) {
    throw new Error('there are no lessons in use to export');
  }
  const target = path.resolve(file);
  writeNew(target, `${JSON.stringify(toPack(path.basename(file, '.json'), chosen), null, 2)}\n`, values.force);
  return `Wrote ${chosen.length} lesson(s). Read the file before you share it: secrets are removed by pattern only.\n${target}`;
}

function importLessons({ project, lessons, target, values }) {
  if (!target) {
    return ['Packs that come with ibrah:', ...builtInPacks().map(({ name, about, lessons: all }) => `${name}  ${all.length} lessons. ${about}`)].join('\n');
  }
  const pack = readPack(target);
  const known = new Set(lessons.flatMap((lesson) => [lesson.id, lesson.title.toLowerCase()]));
  const fresh = pack.lessons.filter((lesson) => !known.has(lesson.id) && !known.has(lesson.title.toLowerCase()));
  const used = detectLanguages(project.root);
  const fitting = fresh.filter(({ languages }) => values.all || languages.length === 0 || languages.some((name) => used.has(name)));
  fitting.forEach((lesson) => saveLesson(project, lesson, 'project'));
  return [
    `Imported ${fitting.length} lesson(s) from "${pack.name}". None is used until the user approves it: see "review".`,
    ...fitting.map(({ id, title }) => `${id}  ${title}`),
    ...(fresh.length < pack.lessons.length ? [`Left out ${pack.lessons.length - fresh.length} that you already have.`] : []),
    ...(fitting.length < fresh.length ? [`Left out ${fresh.length - fitting.length} for languages this project does not use (--all takes them too).`] : []),
    ...pack.problems.map((problem) => `Skipped ${problem}`),
  ].join('\n');
}

function writeNew(file, text, replace) {
  fs.mkdirSync(path.dirname(file), { recursive: true });
  try {
    fs.writeFileSync(file, text, { flag: replace ? 'w' : 'wx' });
  } catch (error) {
    throw error.code === 'EEXIST' ? new Error(`${file} exists. Choose another name, or add --force`) : error;
  }
}

function find(lessons, id) {
  // A promoted lesson exists twice, retired in the project and active globally: prefer the one in use.
  const matches = lessons.filter((lesson) => lesson.id === id);
  const lesson = matches.find((candidate) => candidate.status !== 'retired') ?? matches[0];
  if (!lesson) {
    throw new Error(id ? `no lesson ${id}` : 'which lesson? Give its id, for example L-20260101-1a2b3c');
  }
  return lesson;
}

function findFailure(events, id) {
  const failure = events.find((event) => event.type === 'failure' && event.id === id);
  if (!failure) {
    throw new Error(id ? `no recorded failure ${id} in this project` : 'which failure? "pending" lists their ids');
  }
  return failure;
}
