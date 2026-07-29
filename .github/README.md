# Build & Release Workflow

This workflow builds and pushes **only the services that changed**.

## When does it run?

### Option 1 - Commit Message

Push to `master` with **`[build]`** in the commit message.

Example:

```text
feat(auth): add JWT refresh [build]
```

or

```text
Merge feature/auth into master [build]
```

---

### Option 2 - Pull Request

Merge a PR into `master` with the label:

```text
build
```

The workflow runs after the PR is merged.

---

## What does it build?

Only the folders that changed.

Examples:

| Changed Folder | Built Image |
|---------------|------------|
| `api-gateway/` | `api-gateway` |
| `expense-service/` | `expense-service` |
| `frontend/expense-tracker-frontend/` | `frontend` |

If both `auth-service` and `frontend` changed, only those two images are built and pushed.

---

## Docker Tags

Each image is pushed with two tags:

```text
<service>
```

Example:

```text
diptishegar/expense-tracker:auth-service
```

and

```text
<service>-<short-git-sha>
```

Example:

```text
diptishegar/expense-tracker:auth-service-a1b2c3d
```