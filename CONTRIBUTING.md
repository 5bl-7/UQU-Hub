# Contributing to UQU-Hub

The course requires a shared repository with meaningful commits and visible code review. This workflow produces that evidence naturally — it must come from real work, never be created afterwards.

## Setting up the shared repository (once, by one member)

1. Install Git (https://git-scm.com) and sign in to GitHub.
2. On GitHub create a **private** repository named `UQU-Hub` (no README, no `.gitignore`: the project already has them).
3. *Settings → Collaborators*: invite every team member (and the instructor if requested).
4. In the project folder, check that `.env` is **not** listed by `git status` before the first commit, then:

   ```bash
   git init
   git add .
   git status            # .env must not appear here
   git commit -m "chore: import UQU-Hub project"
   git branch -M main
   git remote add origin https://github.com/<owner>/UQU-Hub.git
   git push -u origin main
   ```

5. *Settings → Branches → Add rule* for `main`: require a pull request with at least 1 approval before merging.
6. *Projects → New project → Board*: add one card per story in `docs/SPRINT-BACKLOG.md`, with its owner and sprint.

## Working on a task (every member, from their own GitHub account)

```bash
git clone https://github.com/<owner>/UQU-Hub.git   # first time only
git checkout main && git pull                      # start from the latest main
git checkout -b feature/<short-name>               # one branch per task
# ...edit, run mvn test...
git add <changed files>
git commit -m "feat: <what changed>"
git push -u origin feature/<short-name>
```

Then open a pull request on GitHub, fill in the template, and ask a teammate to review. Merge only after approval, then delete the branch.

## Branching

- `main` always builds and passes `mvn test`.
- One branch per task: `feature/<short-name>`, `fix/<short-name>`, `docs/<short-name>`.
- No direct pushes to `main`: open a pull request (PR).

## Commits

Small commits with a clear message in the form `type: what changed`, for example `feat: lock account after repeated failed logins`, `fix: reject slots that already started`, `test: add booking workflow tests`, `docs: update test plan`.

## Pull requests and review

1. Link the PR to the backlog item / task it completes.
2. Fill in the PR template (what changed, how it was tested).
3. At least one teammate who did **not** write the change reviews it, leaves comments where needed, and approves before merge.
4. The author answers comments with commits; do not merge with failing tests.

## Definition of done

- Acceptance criteria met, with server-side role and ownership checks.
- Invalid input and error cases handled.
- Automated tests added or updated for the behaviour.
- `mvn test` passes locally.
- Reviewed and approved by a teammate.

## Backlog and sprints

Keep the product backlog and sprint board (GitHub Projects, Trello or Jira) up to date as work happens: story, owner, status, sprint. Screenshots of the real board at the end of each sprint are the evidence for the Agile criterion.
