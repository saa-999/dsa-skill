# Changelog

## 2.0.0

The skill started as a Java reference. It now covers any language, brings agents and tools, and learns from failures.

**New**

- **Any language.** The rules, the agents and the answers follow the language of your project. Java stays the language of the examples.
- **Twenty specialist agents** and `/java-dsa-skill:team`, which picks three to six of them and gives one checked report.
- **ibrah**, which records failed commands, keeps the lesson behind each one and shows it again when it matters. It has a dashboard, export
  and import, and a starter pack of 25 lessons. Lessons from others wait for your approval.
- **Four tools**: `premortem`, `attack-lab`, `big-o` and `graph-view`.
- **Graphs**: a modelling guide, sixteen types, five representations and 23 algorithms.
- **Operating systems**: eight simulators and a guide.
- **Ideas and habits**: the philosophy of structuring data, thinking like an engineer, and clean code.

**Changed**

- The repository moved to `saa-999/dsa-skill`. The old address still leads here. The plugin keeps the name `java-dsa-skill`, so existing
  installs and commands go on working.
- The skill speaks to whoever uses it. It used to address its author by name.
- The descriptions say when to use each skill, so that an ordinary question is more likely to start the right one.
- ibrah, `big-o` and `graph-view` need Node.js 20 or newer. The rest needs nothing new.

## 1.1.0

- The design phase before any code, design approaches, case studies and worked examples.
