import assert from 'node:assert/strict';
import test from 'node:test';
import { describeFailure } from '../scripts/lib/failure.mjs';

const failure = (command, output, code = 1) => describeFailure(command, `Exit code ${code}\n${output}`);

test('finds the telling line in the output of many languages', () => {
  const cases = [
    ['java', 'javac A.java', 'A.java:3: error: cannot find symbol\n  foo();\n  ^\n  symbol: method foo()', 'cannot find symbol'],
    ['java', 'java Main', 'Exception in thread "main" java.lang.NullPointerException: Cannot invoke "String.length()"\n\tat Main.main(Main.java:5)', 'NullPointerException'],
    ['python', 'python app.py', 'Traceback (most recent call last):\n  File "app.py", line 1, in <module>\n    import requests\nModuleNotFoundError: No module named \'requests\'', 'ModuleNotFoundError'],
    ['javascript', 'node app.js', 'node:internal/modules:1\n  throw err;\n  ^\n\nError: Cannot find module \'express\'\n    at x', "Cannot find module 'express'"],
    ['typescript', 'tsc', "src/a.ts(4,7): error TS2322: Type 'string' is not assignable to type 'number'.", 'TS2322'],
    ['go', 'go build ./...', '# app\n./main.go:7:2: undefined: foo', 'undefined: foo'],
    ['rust', 'cargo build', '   Compiling app v0.1.0\nerror[E0382]: borrow of moved value: `s`\n --> src/main.rs:4:20', 'E0382'],
    ['cpp', 'g++ a.cpp', "a.cpp: In function 'int main()':\na.cpp:3:5: error: 'x' was not declared in this scope", 'not declared'],
    ['csharp', 'dotnet build', "Program.cs(5,9): error CS0103: The name 'x' does not exist in the current context", 'CS0103'],
    [null, 'git push', 'To github.com:a/b\nfatal: unable to access: Could not resolve host: github.com', 'fatal'],
  ];
  for (const [language, command, output, expected] of cases) {
    const result = failure(command, output);
    assert.ok(result.headline.includes(expected), `${command}: ${result.headline}`);
    assert.equal(result.language, language, command);
  }
});

test('the same failure is recognised in another folder, line and run', () => {
  const a = failure('cd /home/a/app && javac src/A.java', '/home/a/app/src/A.java:3: error: cannot find symbol');
  const b = failure('javac A.java', 'C:\\work\\src\\A.java:97: error: cannot find symbol');
  assert.equal(a.fingerprint, b.fingerprint);
});

test('different causes are different failures', () => {
  const of = (name) => failure('python a.py', `Traceback (most recent call last):\nModuleNotFoundError: No module named '${name}'`);
  assert.notEqual(of('requests').fingerprint, of('numpy').fingerprint);
});

test('vague failures are tied to their command', () => {
  const output = 'AssertionError: expected 3 to be 4';
  assert.notEqual(failure('npm test -- cart', output).fingerprint, failure('npm test -- login', output).fingerprint);
  assert.equal(failure('npm test -- cart', output).fingerprint, failure('npm test -- cart', output).fingerprint);
  assert.notEqual(failure('make a', '').fingerprint, failure('make b', '').fingerprint);
});

test('an error that can have any cause is tied to the command that failed', () => {
  const output = 'Traceback (most recent call last):\nZeroDivisionError: integer division or modulo by zero';
  const report = failure('python report.py', output);
  assert.match(report.headline, /ZeroDivisionError/);
  assert.notEqual(report.fingerprint, failure('python other.py', output).fingerprint);
  assert.equal(report.fingerprint, failure('cd "/work/a b" && python report.py', output).fingerprint);
});

test('hostile output is handled quickly', () => {
  const start = process.cpuUsage(); // Not the clock: a busy computer is not slow code.
  for (const piece of ['/', '/a', 'expected ', 'a.', 'Error', '"', 'error 1 ']) {
    failure(piece.repeat(100_000), piece.repeat(100_000));
  }
  assert.ok(process.cpuUsage(start).user < 4_000_000, 'microseconds');
});

test('commands that answer "no" are not failures', () => {
  for (const command of ['grep x file', 'cat a | grep "a;b"', 'cd src && rg todo', 'diff a b', 'which mvn', 'git diff --exit-code',
    'git merge-base --is-ancestor a b', '"C:/Program Files/Git/usr/bin/grep.exe" x y']) {
    assert.equal(failure(command, ''), null, command);
  }
  assert.ok(failure('grep x missing', 'grep: missing: No such file or directory', 2), 'exit code 2 is an error');
  assert.ok(failure('grep x file && npm test', 'Error: Cannot find module \'a\''), 'the last command decides');
});
