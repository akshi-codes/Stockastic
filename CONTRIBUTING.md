# Contributing to Stockastic

Stockastic follows specification-driven development. Do not implement production behavior until
the relevant specification, contracts, plan, and tasks have been reviewed and approved.

Use the approved shared tracker for live ownership and delivery status. Repository planning files
are versioned evidence and must not be treated as a replacement for the live tracker.

## Branches

Use a branch per bounded change:

- `feature/<story-id>-<short-description>`
- `bugfix/<story-id>-<short-description>`
- `chore/<story-id>-<short-description>`

Use the stable story ID from the approved shared tracker. Keep branches focused and short-lived.
Create branches from the latest `main`. Do not commit or push changes directly to `main`; submit
them through a merge request and the required review process.

## Commits

Use concise imperative commit messages, for example:

```text
docs: define frontend integration contract
fix: reject duplicate wallet reservation
```

Each implementation task must record its relevant commit ID and merge-request reference in the
approved shared tracker or delivery record.

Keep commits focused. Do not mix unrelated cleanup, generated outputs, or another contributor's
work into the same commit.

## Merge requests

All changes must use a merge request targeting `main` and must use the repository merge-request
template. A merge request must identify the stable story ID, linked specification, scope,
verification evidence, contract and migration impact, security/audit impact, accessibility impact
where applicable, and rollback considerations.

Complete every applicable template section. When a check does not apply, state `N/A` and explain
why instead of leaving the section blank. UI changes must include screenshots or recordings when
they materially help reviewers verify the result.

Do not commit secrets, credentials, tokens, private documents, or local environment files.

## Specification workflow

Use the installed Spec Kit workflow for specification-driven work:

```text
specify → clarify → plan → checklist → tasks → analyze → implement → converge
```

The constitution, approved specifications, contracts, tasks, tests, and acceptance evidence must
remain consistent throughout the change.

## Validation before submission

Before opening a merge request:

1. Confirm the branch and working tree contain only intended changes.
2. Run the applicable unit, integration, contract, accessibility, security, and end-to-end tests.
3. Review API, event, database, audit, and migration impacts.
4. Update the approved shared tracker with status, commit IDs, merge-request reference, blockers,
   and evidence.
5. Complete the merge-request checklist.

Documentation-only or configuration-only changes still require proportionate validation. Record
which checks were run and explain why any omitted checks were not applicable.

## Review and merge

Do not merge until applicable validation checks pass, review comments are resolved, and the owning
service or frontend reviewers approve the change. Record Product Owner or designated acceptance
when the story requires it. Squash or preserve commits according to the repository's active GitLab
merge policy, and update the shared tracker with the final merge reference.
