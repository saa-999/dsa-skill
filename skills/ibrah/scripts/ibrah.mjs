// Entry point. "ibrah.mjs hook" is called by Claude Code with an event on stdin; anything else is a command.
import { runCommand } from './lib/cli.mjs';
import { handleHook } from './lib/hooks.mjs';
import { logOwnError } from './lib/store.mjs';

if (process.argv[2] === 'hook') {
  await runHook();
} else {
  try {
    console.log(runCommand(process.argv.slice(2)));
  } catch (error) {
    console.error(`ibrah: ${error.message}`);
    process.exitCode = 1;
  }
}

/** A learning tool must never get in the way of the work, so a bug here is logged for "stats" and not raised. */
async function runHook() {
  if (process.env.IBRAH_DISABLE) {
    return;
  }
  let event = 'unknown';
  try {
    let text = '';
    for await (const chunk of process.stdin.setEncoding('utf8')) {
      text += chunk;
    }
    const input = JSON.parse(text);
    event = input.hook_event_name;
    const output = handleHook(input);
    if (output) {
      console.log(JSON.stringify(output));
    }
  } catch (error) {
    try {
      logOwnError(event, error);
    } catch {
      // The home folder is not writable: there is nowhere left to report to.
    }
  }
}
