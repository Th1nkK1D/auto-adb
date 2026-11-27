# Agent notes

## Commits

Use [Conventional Commits](https://www.conventionalcommits.org/): `<type>(<optional scope>): <summary>`

- Types: `feat`, `fix`, `refactor`, `perf`, `docs`, `build`, `chore`, `test`, `ci`, `style`, `revert`.
- Summary in imperative mood, lowercase, no trailing period, at most 72 characters.
- Breaking changes: add `!` after the type (`feat!: …`) and a `BREAKING CHANGE:` footer.

Examples:

```
feat: reopen port 5555 at boot
fix(job): wait for wi-fi behind a vpn
build: pin build-tools to 36.0.0
```

## Build

```
nix develop -c gradle assembleRelease
```
