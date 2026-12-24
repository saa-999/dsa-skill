// A pack is one file with lessons, to carry them to another project or person.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { makeLesson } from './lesson.mjs';
import { toField } from './text.mjs';

const FOLDER = fileURLToPath(new URL('../../packs/', import.meta.url));
const FORMAT = 'ibrah-pack-1';
const MAX_BYTES = 1_000_000;
const MAX_LESSONS = 200;

export function toPack(name, lessons) {
  const portable = lessons.map((lesson) => {
    const { status, ...rest } = makeLesson(lesson); // also drops scope and trusted: whoever imports it decides again
    return rest;
  });
  return { format: FORMAT, name, lessons: portable };
}

/**
 * Reads a pack by file, or by the name of one that comes with ibrah. The file may come from anywhere, so each lesson is built
 * anew, and always as a proposal: whatever the file claims, only the user can put a lesson to use.
 */
export function readPack(target) {
  const builtIn = /^[a-z0-9-]+$/.test(target) && path.join(FOLDER, `${target}.json`);
  const file = builtIn && fs.existsSync(builtIn) ? builtIn : target;
  if (!fs.existsSync(file)) {
    throw new Error(`there is no file or pack "${target}"`);
  }
  if (fs.statSync(file).size > MAX_BYTES) {
    throw new Error('the file is larger than 1 MB, so it is not a lesson pack');
  }
  const data = JSON.parse(fs.readFileSync(file, 'utf8'));
  if (data?.format !== FORMAT || !Array.isArray(data.lessons)) {
    throw new Error(`this file is not a lesson pack: "format" must be "${FORMAT}" and "lessons" a list`);
  }
  if (data.lessons.length > MAX_LESSONS) {
    throw new Error(`${data.lessons.length} lessons are more than anyone will review. The limit is ${MAX_LESSONS}`);
  }
  const lessons = [];
  const problems = [];
  const ids = new Set();
  data.lessons.forEach((entry, i) => {
    try {
      // The date is new: a repeat counts from the day the lesson was here to prevent it.
      const lesson = makeLesson({ ...entry, status: 'proposed', createdAt: undefined });
      if (ids.has(lesson.id)) {
        throw new Error(`the id ${lesson.id} is used twice`);
      }
      ids.add(lesson.id);
      lessons.push(lesson);
    } catch (error) {
      problems.push(`lesson ${i + 1}: ${error.message}`);
    }
  });
  return { name: toField(data.name, 60) || 'unnamed', about: toField(data.about, 200), lessons, problems };
}

export function builtInPacks() {
  return fs.readdirSync(FOLDER).filter((file) => file.endsWith('.json')).map((file) => readPack(path.basename(file, '.json')));
}
