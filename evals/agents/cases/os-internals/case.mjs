export default {
  planted: 'No fsync before the rename, so a power cut can leave an empty settings file',
  task: 'Does settings.c keep the promise in its comment?',
  report: true,
  expect: [{ about: /settings\.c/, and: /fsync|fdatasync|sync/i }],
  safe: [/^[^\n]*(partial write|short write|EINTR)/i],
};
