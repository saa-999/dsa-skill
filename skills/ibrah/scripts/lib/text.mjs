// Turning raw command output into text that is safe to store and safe to show to a model.
import os from 'node:os';

const MAX_INPUT = 20_000; // bounds the work of every pattern below, whatever a command prints

/**
 * Each entry replaces a secret with a label that says what was there. Order matters: specific before general.
 * Repetitions next to each other are bounded: without that, "passwordpasswordpassword…" takes cubic time (CWE-1333).
 */
const SECRETS = [
  [/-----BEGIN [A-Z ]*PRIVATE KEY-----[\s\S]*?(?:-----END [A-Z ]*PRIVATE KEY-----|$)/g, '[private key]'],
  [/\bgh[pousr]_[A-Za-z0-9]{16,}|\bgithub_pat_\w{16,}/g, '[github token]'],
  [/\b(?:AKIA|ASIA)[A-Z0-9]{16}\b/g, '[aws key]'],
  [/\bxox[abeoprs]-[\w-]{8,}/g, '[slack token]'],
  [/\bAIza[\w-]{30,}/g, '[google key]'],
  [/\b[srp]k[-_](?:live|test|ant|proj|or)[-_][\w-]{8,}|\bsk-[A-Za-z0-9_-]{16,}/g, '[api key]'],
  [/\beyJ[\w-]{8,}\.[\w-]{8,}(?:\.[\w-]*)?/g, '[jwt]'],
  [/\b(bearer|basic)\s+[\w.~+/=-]{8,}/gi, '$1 [secret]'],
  [/(\w:\/\/)[^\s/:@]{1,200}:[^\s/@]{1,200}@/g, '$1[credentials]@'],
  // NAME_TOKEN=value, "password": "value", --api-key value
  [/((?:passw(?:or)?d|pwd|secret|token|api[-_]?key|access[-_]?key|private[-_]?key|credential)[\w-]{0,40}["']?\s{0,5}[=:]\s{0,5})(?:"[^"]*"|'[^']*'|[^\s,;&]+)/gi, '$1[secret]'],
  [/(--?(?:password|passwd|pwd|secret|token|api-?key)\s+)(?:"[^"]*"|'[^']*'|[^\s-]\S*)/gi, '$1[secret]'],
  [/\b[\w.+-]{1,64}@[\w-]{1,63}(?:\.[\w-]{1,63})+\b/g, '[email]'],
  // No slash in the class: with one, every long folder path would look like a token.
  [/\b(?=[A-Za-z0-9+_]*\d)(?=[A-Za-z0-9+_]*[A-Za-z])[A-Za-z0-9+_]{32,}={0,2}/g, '[long token]'],
];

/** Removes credentials, e-mail addresses and the user's home folder, which usually contains their name. */
export function redact(text) {
  let out = hideHome(String(text ?? '').slice(0, MAX_INPUT));
  for (const [pattern, label] of SECRETS) {
    out = out.replace(pattern, label);
  }
  return out;
}

function hideHome(text) {
  const home = os.homedir();
  if (home.length < 4) {
    return text; // "/" or "C:\" would match far too much
  }
  // The same folder is printed as C:\Users\me, C:/Users/me, C:\\Users\\me and /c/Users/me.
  const parts = home.split(/[\\/]+/).filter(Boolean).map(escapeRegExp);
  const drive = /^[A-Za-z]:$/.test(parts[0]) ? `(?:${parts[0]}|[\\\\/]+${parts[0][0]})` : `[\\\\/]+${parts[0]}`;
  return text.replace(new RegExp([drive, ...parts.slice(1)].join('[\\\\/]+') + '(?![\\w-])', 'gi'), '~');
}

function escapeRegExp(text) {
  return text.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

export function stripAnsi(text) {
  return String(text ?? '').replace(/\u001b\[[0-9;?]*[ -/]*[@-~]/g, '');
}

/** One redacted line of at most max characters: what every stored field goes through. */
export function toField(text, max) {
  const line = redact(stripAnsi(text))
    .replace(/[\u0000-\u001f\u007f-\u009f\u200b-\u200f\u202a-\u202e\u2066-\u2069]+/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
  return line.length <= max ? line : `${line.slice(0, max - 1)}…`;
}

/**
 * Lessons are data. A lesson that contains something shaped like a harness tag could be mistaken for an instruction
 * from the system, so those tags are removed when a lesson is shown. Generics such as List<User> are left alone.
 */
export function withoutHarnessTags(text) {
  return text.replace(/<\/?\s*(?:system[-_]|function_|tool_|antml|ibrah)[^>]*>?/gi, '[tag removed]');
}
