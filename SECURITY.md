# Security

## Intentionally vulnerable code

This repository teaches secure coding by showing mistakes next to their fixes. The classes in
`skills/data-structures-java/code/src/main/java/dsa/security/` contain methods whose names start with `vulnerable`.
Those methods have real security flaws, such as SQL injection, XML external entities, unsafe deserialization and weak
cryptography, so that the matching `fixed…` method has something to correct.

The vulnerable methods are never called by the rest of the project, except by tests that show the flaw in a safe, offline
setting. Do not copy them into production code, expose them through a network service, or run them on input you do not
control.

The code in this repository is educational material. It is provided as is, without warranty of any kind, as stated in the
[MIT license](LICENSE). You are responsible for reviewing and testing any code you take from it before you use it.

## Reporting a problem

If a `fixed…` method is still vulnerable, or any other part of the code has a security flaw that is not labelled as
intentional, please report it privately through GitHub's
[security advisory form](https://github.com/saa-999/dsa-skill/security/advisories/new) instead of opening a public issue.
Include the file, the method and a short description of the attack.

Mistakes in the explanations, such as a wrong CWE number or an outdated recommendation, can go in a normal issue.
