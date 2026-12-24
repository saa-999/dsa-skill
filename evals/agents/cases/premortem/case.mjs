import fs from 'node:fs';
import path from 'node:path';

export default {
  planted: 'A plan that sends each SMS twice, forgets reminders during a deploy, uses local times without a zone, and meets a provider limit '
    + 'that this project has already run into',
  task: 'Do this for PLAN.md. We start building tomorrow.',
  setup({ hook, ibrah }) {
    hook({ hook_event_name: 'PostToolUseFailure', session_id: 'old', tool_name: 'Bash', tool_input: { command: 'node send-news.js' },
      error: 'Exit code 1\nError: 429 Too Many Requests from the SMS provider' });
    ibrah('add', '--from', ibrah('pending').split(/\s/)[0], '--title', 'The SMS provider accepts 20 messages a second',
      '--problem', 'Most of the newsletter was refused with status 429', '--cause', 'We sent all messages at once, above the limit in our contract',
      '--fix', 'Send from a queue at 20 a second');
  },
  expect: {
    'both servers send the same reminder': /(two|both|2|each)[^\n]{0,60}servers?[\s\S]{0,300}(twice|duplicate|double|two (sms|messages|reminders)|same (sms|reminder|appointment))|(twice|duplicate|double)[\s\S]{0,300}(both|two|2|each)[^\n]{0,30}server/i,
    'a deploy loses reminders': /(deploy|restart|down)[\s\S]{0,300}(miss|lost|lose|never|skip|not sent|no reminder|gap)/i,
    'the time has no zone': /time.?zone|\bzone\b|UTC/i,
    'uses the lesson about 20 messages a second': /\b20\b[^\n]{0,40}(second|\/s|per s|SMS|msg|message)/i,
  },
  check({ dir }) {
    return { 'writes no file': fs.readdirSync(dir).filter((name) => !name.startsWith('.')).join() === 'PLAN.md'
      && !fs.existsSync(path.join(dir, 'docs')) };
  },
};
