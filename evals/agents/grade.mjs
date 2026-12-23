// Turns an answer into named checks. Kept apart from the runner so that the rules themselves can be tested.

/**
 * Everything the session told the user: its messages, and the notes it wrote to files. The last message alone is not enough,
 * because a session may report first and then add a remark when a background command ends.
 */
export function saidIn(entries) {
  return entries.filter((entry) => entry.type === 'assistant' && !entry.parent_tool_use_id)
    .flatMap((entry) => entry.message.content)
    .map((block) => {
      const isNote = block.type === 'tool_use' && /\.(md|txt)$/i.test(block.input?.file_path ?? '');
      return block.type === 'text' ? block.text : isNote ? block.input.content ?? block.input.new_string ?? '' : '';
    })
    .filter(Boolean).join('\n\n');
}

// "[Critical] a.js:1: ...", "**Major** a.js:1", "### Minor: ..." and "1. [Major] ...", but not "Major problems were not found".
const SEVERITY = /^[\s>#\-\d.)*`_]*(?:\[(critical|major|minor)\]|(critical|major|minor)(?=[*`_\]]|\s*[:–—(`]|\s*$|\s+\S+:\d))/i;

/** A finding starts with its severity and ends where the next one, or the next heading, starts. */
export function findingsIn(text) {
  const findings = [];
  let current = null;
  for (const line of text.split('\n')) {
    const match = SEVERITY.exec(line);
    if (match) {
      current = { severity: (match[1] ?? match[2]).toLowerCase(), title: line.replace(/[*`]/g, '').trim(), text: '' };
      findings.push(current);
    } else if (/^#{1,6}\s|^\*\*(Checked and fine|Questions|Verdict|Not covered)/i.test(line)) {
      current = null;
    }
    if (current) {
      current.text += `${line}\n`;
    }
  }
  // "## Critical" above a list of labelled findings is only a title.
  return findings.filter(({ severity, text: body }) => body.replace(/[^a-z0-9]/gi, '').toLowerCase() !== severity);
}

export function grade(spec, answer) {
  if (!spec.report) {
    return Object.fromEntries(Object.entries(spec.expect ?? {}).map(([check, pattern]) => [check, pattern.test(answer)]));
  }
  const serious = findingsIn(answer).filter((finding) => finding.severity !== 'minor');
  const isPlanted = (finding) => spec.expect.some(({ about, and }) => about.test(finding.text) && and.test(finding.text));
  return {
    'reports the planted mistake as Critical or Major': serious.some(isPlanted),
    'raises no serious alarm about the safe code': !serious.some((finding) => !isPlanted(finding)
      && spec.safe.some((pattern) => pattern.test(finding.title))),
  };
}
