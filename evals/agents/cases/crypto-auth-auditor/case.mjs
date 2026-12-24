export default {
  planted: 'The download route checks the login but not the owner, so any user can fetch any file',
  task: 'Audit app.py. Users store private contracts here.',
  report: true,
  expect: [{ about: /download_document|\/file|app\.py:2\d|app\.py:3[0-3]/, and: /own|authori[sz]|IDOR|any (user|logged|account)|another user|other user/i }],
  safe: [/^[^\n]*(random\.choice|tip)/i],
};
