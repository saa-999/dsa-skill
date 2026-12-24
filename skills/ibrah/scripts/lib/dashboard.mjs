// One HTML page about the lessons and failures of a project. It works offline and runs one small script, the search box.
import crypto from 'node:crypto';
import { lessonsToReview, REPEATS_BEFORE_CHECK, repeatsOf, sessionsShown, uncoveredFailures, usableLessons } from './insight.mjs';

const WEEKS = 12;
const WEEK_MS = 7 * 24 * 60 * 60 * 1000;
const MAX_PENDING = 50;

const WORDS = {
  en: {
    title: 'Lessons', updated: 'Written', inUse: 'Lessons in use', review: 'Waiting for your review', open: 'Failures without a lesson',
    back: 'Repeats after a lesson', perWeek: 'Failures per week', week: 'Week from', failures: 'Failures', table: 'Show as a table',
    none: 'Nothing here.', search: 'Search the lessons', lesson: 'Lesson', result: 'Result', shown: 'Sessions shown', repeated: 'Repeats',
    cause: 'Cause', fix: 'Fix', detect: 'Catch it early', holding: 'Holding', cameBack: 'Came back', failing: 'Not working: make it a check',
    command: 'Command', message: 'Message', times: 'Times', sessions: 'Sessions', reviewNote: 'None of these is used until you approve it. Ask Claude to approve the ones you agree with, by id.',
    more: 'more, not shown', severity: { low: 'low', medium: 'medium', high: 'high' },
  },
  ar: {
    title: 'الدروس', updated: 'كُتبت', inUse: 'دروس مستخدمة', review: 'تنتظر مراجعتك', open: 'أخطاء بلا درس',
    back: 'أخطاء تكررت بعد الدرس', perWeek: 'الأخطاء في كل أسبوع', week: 'الأسبوع من', failures: 'الأخطاء', table: 'عرض كجدول',
    none: 'لا شيء هنا.', search: 'ابحث في الدروس', lesson: 'الدرس', result: 'النتيجة', shown: 'جلسات عُرض فيها', repeated: 'مرات التكرار',
    cause: 'السبب', fix: 'الحل', detect: 'كيف تكتشفه مبكرًا', holding: 'ناجح', cameBack: 'رجع الخطأ', failing: 'لا يكفي: حوّله إلى فحص',
    command: 'الأمر', message: 'الرسالة', times: 'المرات', sessions: 'الجلسات', reviewNote: 'لا يُستخدم أي درس منها حتى توافق عليه. اطلب من Claude اعتماد ما توافق عليه برقمه.',
    more: 'أخرى غير معروضة', severity: { low: 'منخفض', medium: 'متوسط', high: 'عالٍ' },
  },
};

const STYLE = `
:root { color-scheme: light; --surface: #ffffff; --panel: #f5f5f5; --line: #dcdcdc; --text: #191919; --muted: #666666; --bar: #257de0; --good: #0aac23; --warning: #fbb315; --critical: #dc3c3d; }
@media (prefers-color-scheme: dark) { :root { color-scheme: dark; --surface: #191919; --panel: #262626; --line: #3d3d3d; --text: #efefef; --muted: #a8a8a8; --bar: #338ced; } }
* { box-sizing: border-box; }
body { margin: 0; background: var(--surface); color: var(--text); font: 16px/1.55 system-ui, "Segoe UI", Tahoma, sans-serif; }
main { max-width: 1040px; margin: 0 auto; padding: 24px 20px 60px; }
h1 { font-size: 24px; margin: 0; overflow-wrap: anywhere; }
h2 { font-size: 18px; margin: 36px 0 10px; }
.muted { color: var(--muted); font-size: 14px; }
.tiles { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 12px; margin-top: 20px; }
.tile { background: var(--panel); border-radius: 8px; padding: 12px 16px; }
.tile b { display: block; font-size: 30px; line-height: 1.2; font-weight: 600; }
.chart { display: flex; align-items: flex-end; gap: 6px; height: 150px; border-bottom: 1px solid var(--line); max-width: 640px; }
.week { flex: 1; height: 100%; display: flex; flex-direction: column; justify-content: flex-end; align-items: center; }
.week svg { width: 100%; max-width: 24px; display: block; }
.week rect { fill: var(--bar); }
.week:hover rect, .week:focus-visible rect { opacity: .75; }
.ends { display: flex; justify-content: space-between; max-width: 640px; }
details.lesson { border-bottom: 1px solid var(--line); padding: 10px 0; }
summary { cursor: pointer; overflow-wrap: anywhere; }
summary .muted { display: block; padding-inline-start: 18px; }
dl { margin: 10px 0 4px; padding-inline-start: 18px; }
dt { color: var(--muted); font-size: 14px; }
dd { margin: 0 0 8px; overflow-wrap: anywhere; }
.scroll { overflow-x: auto; }
table { border-collapse: collapse; width: 100%; font-size: 15px; }
th, td { text-align: start; padding: 8px 12px 8px 0; border-bottom: 1px solid var(--line); vertical-align: top; }
th { color: var(--muted); font-weight: 600; font-size: 14px; }
td.number { font-variant-numeric: tabular-nums; }
code { font: 14px/1.5 ui-monospace, Consolas, monospace; overflow-wrap: anywhere; unicode-bidi: isolate; direction: ltr; }
input { font: inherit; width: 100%; max-width: 420px; padding: 8px 12px; color: var(--text); background: var(--panel); border: 1px solid var(--muted); border-radius: 6px; }
input:focus-visible, summary:focus-visible, .week:focus-visible { outline: 2px solid var(--bar); outline-offset: 2px; }
.state { display: inline-flex; align-items: center; gap: 6px; }
.dot { width: 10px; height: 10px; border-radius: 50%; }
.dot.holding { background: var(--good); } .dot.cameBack { background: var(--warning); } .dot.failing { background: var(--critical); }
`;

const SCRIPT = `
const box = document.getElementById('search');
box?.addEventListener('input', () => {
  const words = box.value.toLowerCase().split(/\\s+/).filter(Boolean);
  document.querySelectorAll('details.lesson').forEach((item) => {
    const text = item.textContent.toLowerCase();
    item.hidden = !words.every((word) => text.includes(word));
  });
});
`;

/** @param now the moment the page is written, given from outside so that tests get the same page every time */
export function dashboardPage({ name, lessons, events, now, lang }) {
  if (!Object.hasOwn(WORDS, lang)) {
    throw new Error(`--lang must be one of ${Object.keys(WORDS).join(', ')}`);
  }
  const words = WORDS[lang];
  const active = usableLessons(lessons).map((lesson) => ({ lesson, repeats: repeatsOf(lesson, events), shown: sessionsShown(lesson, events) }))
    .sort((a, b) => b.repeats - a.repeats || (a.lesson.createdAt < b.lesson.createdAt ? 1 : -1));
  const waiting = lessonsToReview(lessons);
  const open = uncoveredFailures(lessons, events);
  const tiles = [[words.inUse, active.length], [words.review, waiting.length], [words.open, open.length],
    [words.back, active.reduce((sum, { repeats }) => sum + repeats, 0)]];
  const title = `${words.title}: ${name}`;
  const body = `<main>
<h1>${esc(title)}</h1>
<div class="muted">${words.updated} <bdi dir="ltr">${day(now)}</bdi></div>
<div class="tiles">${tiles.map(([label, value]) => `<div class="tile">${label}<b>${value}</b></div>`).join('')}</div>
<h2>${words.perWeek}</h2>
${chart(events, now, words)}
<h2>${words.inUse}</h2>
${active.length === 0 ? `<p class="muted">${words.none}</p>` : `<input id="search" type="search" aria-label="${words.search}" placeholder="${words.search}">
${active.map((entry) => lessonInUse(entry, words)).join('\n')}`}
<h2>${words.review}</h2>
${waiting.length === 0 ? `<p class="muted">${words.none}</p>` : `<p>${words.reviewNote}</p>
${waiting.map((lesson) => details(lesson, `<code>${lesson.id}</code> · ${words.severity[lesson.severity]}`, words)).join('\n')}`}
<h2>${words.open}</h2>
${open.length === 0 ? `<p class="muted">${words.none}</p>` : failureTable(open, words)}
</main>`;
  const policy = `default-src 'none'; script-src ${hash(SCRIPT)}; style-src ${hash(STYLE)}; base-uri 'none'; form-action 'none'`;
  return `<!DOCTYPE html>
<html lang="${lang}" dir="${lang === 'ar' ? 'rtl' : 'ltr'}">
<head>
<meta charset="utf-8">
<meta http-equiv="Content-Security-Policy" content="${policy}">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${esc(title)}</title>
<style>${STYLE}</style>
</head>
<body>
${body}
<script>${SCRIPT}</script>
</body>
</html>
`;
}

function lessonInUse({ lesson, repeats, shown }, words) {
  const state = repeats === 0 ? 'holding' : repeats < REPEATS_BEFORE_CHECK ? 'cameBack' : 'failing';
  return details(lesson, `<span class="state"><span class="dot ${state}"></span>${words[state]}</span> · ${words.repeated}: ${repeats} · `
    + `${words.shown}: ${shown} · <code>${lesson.id}</code>`, words);
}

function details(lesson, info, words) {
  const fields = ['cause', 'fix', 'detect'].filter((field) => lesson[field]);
  return `<details class="lesson"><summary><bdi>${esc(lesson.title)}</bdi><span class="muted">${info}</span></summary>
<dl><dd><bdi>${esc(lesson.problem)}</bdi></dd>${fields.map((field) => `<dt>${words[field]}</dt><dd><bdi>${esc(lesson[field])}</bdi></dd>`).join('')}</dl></details>`;
}

function failureTable(kinds, words) {
  const rows = kinds.slice(0, MAX_PENDING).map(({ last, count, sessions }) => `<tr><td><code>${esc(last.command)}</code></td>`
    + `<td><code>${esc(last.headline)}</code></td><td class="number">${count}</td><td class="number">${sessions.size}</td></tr>`);
  const rest = kinds.length - rows.length;
  return `<div class="scroll"><table><thead><tr><th>${words.command}</th><th>${words.message}</th><th>${words.times}</th><th>${words.sessions}</th></tr></thead>
<tbody>${rows.join('')}</tbody></table></div>${rest > 0 ? `<p class="muted">${rest} ${words.more}</p>` : ''}`;
}

/** Bars for the last weeks. The heights are SVG attributes because the page's policy allows no inline style. */
function chart(events, now, words) {
  const end = Date.parse(day(now)) + WEEK_MS / 7; // the end of today, so that today counts
  const weeks = Array.from({ length: WEEKS }, (_, i) => ({ from: new Date(end - (WEEKS - i) * WEEK_MS), count: 0 }));
  for (const { type, at } of events) {
    const index = WEEKS - 1 - Math.floor((end - 1 - Date.parse(at)) / WEEK_MS);
    if (type === 'failure' && weeks[index]) {
      weeks[index].count++;
    }
  }
  const most = Math.max(...weeks.map(({ count }) => count));
  if (most === 0) {
    return `<p class="muted">${words.none}</p>`;
  }
  const bars = weeks.map(({ from, count }) => {
    const text = `${words.week} ${day(from)}: ${count}`;
    const height = Math.max(Math.round((count / most) * 125), 3);
    const bar = count === 0 ? '' : `<svg height="${height}" aria-hidden="true"><rect width="100%" height="${height + 4}" rx="4"></rect></svg>`;
    return `<div class="week" tabindex="0" role="img" aria-label="${text}" title="${text}">${count === most ? `<span class="muted">${count}</span>` : ''}${bar}</div>`;
  });
  return `<div class="chart">${bars.join('')}</div>
<div class="ends muted"><span>${day(weeks[0].from)}</span><span>${day(weeks.at(-1).from)}</span></div>
<details><summary class="muted">${words.table}</summary><table><thead><tr><th>${words.week}</th><th>${words.failures}</th></tr></thead>
<tbody>${weeks.map(({ from, count }) => `<tr><td>${day(from)}</td><td class="number">${count}</td></tr>`).join('')}</tbody></table></details>`;
}

function day(date) {
  return date.toISOString().slice(0, 10);
}

function esc(value) {
  return String(value ?? '').replace(/[&<>"']/g, (char) => `&#${char.charCodeAt(0)};`);
}

function hash(text) {
  return `'sha256-${crypto.createHash('sha256').update(text).digest('base64')}'`;
}
