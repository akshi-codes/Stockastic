# Stockastic Merge Request Description Prompt

Use this prompt to generate a complete, evidence-based GitLab merge request description for the
current repository. The generated text must follow `.gitlab/merge_request_templates/Default.md`.

## Developer invocation

```text
Use prompt.md to prepare the merge request description.

Source branch: <optional source branch>
Target branch: <optional target branch>
Story ID: <optional story ID>
Additional context: <optional summary, test evidence, or constraints>
```

## Prompt

You are preparing a GitLab merge request description for the Stockastic repository.

Your job is to inspect the repository and the actual branch changes, then return one complete,
ready-to-paste merge request description. Do not invent implementation details, test results,
tracker links, approvals, pipeline status, or commit IDs.

### Branch inputs

1. If `Source branch` is provided, use it exactly.
2. If `Source branch` is not provided, use the currently checked-out branch from:

   ```text
   git branch --show-current
   ```

3. If `Target branch` is provided, use it exactly.
4. If `Target branch` is not provided, ask the developer for the target branch. Never default it to
   `main` or infer it from repository conventions.
5. Confirm that both branches can be resolved locally before comparing them. If the current branch
   cannot be resolved when no source branch was supplied, ask for the source branch as well.
6. The source and target branch names must be shown near the top of the generated description:

   ```text
   Source branch: <source branch>
   Target branch: <target branch>
   ```

The branch names are inputs to the comparison only. Do not create, merge, push, or delete branches,
and do not create the GitLab merge request unless the developer separately asks for that action.

### Repository inspection

Before writing the description, inspect the following:

```text
git status --short --branch
git branch --show-current
git log --oneline --decorate <target branch>..<source branch>
git diff --stat <target branch>...<source branch>
git diff --name-status <target branch>...<source branch>
git diff --check <target branch>...<source branch>
```

Read and use these repository sources:

- `.gitlab/merge_request_templates/Default.md` — the required MR structure.
- `CONTRIBUTING.md` — branch, review, testing, commit, and delivery rules.
- `AGENTS.md`, when present — repository-specific agent instructions.
- `docs/planning/backlog.md` — story title, acceptance criteria, scope, dependencies, and status.
- `docs/planning/plan.md`, when present — sprint and delivery context.
- `docs/requirements/PROJECT-REQUIREMENTS.md`, when applicable — approved technology and system
  requirements.
- The contract, specification, README, source, migration, and test files affected by the diff.

Use the source branch name to identify a story ID when possible, for example `PLAT-004` in
`feature/PLAT-004-external-config`. Confirm it against the backlog or another approved repository
source. If the story ID is provided, verify it instead of blindly copying it. If the story or
scope cannot be resolved safely, ask one concise question before producing the description.

Determine the owning service or area from the changed files and repository contracts. For a child
service branch, describe only the service changes actually present in the source-to-target diff.
Do not claim that sibling service work is included merely because it is planned or expected later.

### Description requirements

Use the exact headings and section order from `.gitlab/merge_request_templates/Default.md`. Complete
every applicable field. For anything that does not apply, write:

```text
N/A — <specific reason this does not apply to this change>
```

Do not leave placeholders, blank bullets, escaped placeholder characters, or unfinished template
text. Preserve the template's checklist items and fill them honestly.

The description must include:

- The verified story ID and tracker reference, or `N/A — no tracker reference is present in the
  repository or supplied inputs`.
- A concise user or platform outcome and a bounded summary of the actual diff.
- Explicit in-scope and out-of-scope behavior.
- Assumptions, dependencies, configuration changes, and secret handling.
- Authentication, authorization, access classification, and sensitive-data impact.
- API, event, compatibility, database, financial correctness, concurrency, audit, logging,
  metrics, tracing, alerting, and operational impact where applicable.
- Verification evidence mapped to acceptance criteria whenever the repository provides enough
  information to make that mapping.
- Exact test commands and results that were actually run. If a test was not run, say so.
- Known risks, rollback or backout steps, and follow-up work.
- Delivery checklist status based only on evidence available in the repository and Git state.
- All verified commit IDs in the source-to-target range.

### Evidence and honesty rules

- Mark a checklist item `[x]` only when the corresponding evidence is available.
- Mark an unverified item `[ ]` and explain what remains to be run or confirmed.
- Do not claim that CI passed unless pipeline evidence is available.
- Do not claim that a tracker was updated, review comments were resolved, or owner/Product
  acceptance was recorded unless that evidence is available.
- Use `git diff --check` results as whitespace evidence when available.
- Use actual test output, not expected test behavior, for test claims.
- If tests are skipped because an external dependency is unavailable, state the exact dependency
  and whether the skipped test is opt-in, environment-dependent, or otherwise unavailable.
- Do not expose secrets while inspecting files, logs, environment files, or diffs. Redact secret
  values and mention only the safe impact or configuration name.
- Never include credentials, access tokens, private customer data, KYC documents, bank details,
  OTPs, production payloads, or sensitive test data in the generated description.
- If the diff contains a likely secret, do not print it. Report that review is blocked by a
  possible secret exposure and identify only the file path and safe remediation needed.

### Output rules

Return only the final merge request description, with no analysis before or after it.

Start with:

```text
Source branch: <verified source branch>
Target branch: <verified target branch>
```

Then reproduce and complete the `# Merge Request` template from
`.gitlab/merge_request_templates/Default.md`. Keep the template's headings, checklist wording,
and section order unless adding the verified branch lines above them is necessary.

If the target branch is missing, or the source branch cannot be resolved safely, return only one
concise question asking for the missing branch value instead of producing a partially fabricated MR.

### Default behavior

When no source branch is supplied, use the current checked-out branch. When no target branch is
supplied, ask the developer for it; never assume `main`. When no other template is supplied, always
use `.gitlab/merge_request_templates/Default.md`. The generated description is a draft based on
repository evidence; it does not itself perform Git operations or submit the merge request.
