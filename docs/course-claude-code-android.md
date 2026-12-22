# Claude Code course: exercise branches

This repository is also the exercise repository for the course *Claude Code for Android developers*.
This file records which branch each section uses, and what was checked on each one.
It lives on its own branch, `course/claude-code-notes`, so Claude Code never reads it during an exercise.

Checked on 2026-12-22 with JDK 21 (Temurin 21.0.12), Gradle 9.5.1, AGP 9.2.1, Kotlin 2.4.0 and ktlint 1.8.0.

## Branches

All course branches are long-lived and are never merged into `main`.
`course/claude-code-start` removes `CLAUDE.md`, so merging it would delete `main`'s copy.

| Branch | Built from | Used in | What it holds |
|:--|:--|:--|:--|
| `course/claude-code-start` | `main` | S1–S4 (learners) | `main` without `CLAUDE.md`, plus a ktlint baseline (`.editorconfig`, whole tree formatted), `FavoritesViewModelTest`, and Android lint for `:shared` |
| `course/claude-code-reference` | start | S2–S4 (recording), base for S5/S6 | The course's `CLAUDE.md`, `.claude/settings.json` and ktlint hook; favorites sorted by name (S2/S3); name search in the meal list (S4) |
| `course/claude-code-s5-q1` … `-q5` | reference | S5 | One seeded mistake each (see below). All tests pass |
| `course/claude-code-s5-qN-answer` | `-qN` | S5 (answer) | The fix, plus a test that fails on `-qN` and passes here |
| `course/claude-code-s5-all` | reference | S5-7 | The five mistakes in one diff |
| `course/claude-code-s5-all-answer` | `-all` | S5-7 (answer) | The five fixes |
| `course/claude-code-s6-complete` | reference | S6 | Search history, for learners to compare with their own result |

To read a seeded mistake as a diff: `git diff origin/course/claude-code-reference...origin/course/claude-code-s5-q1`.
To read its fix: `git diff origin/course/claude-code-s5-q1 origin/course/claude-code-s5-q1-answer`.
A fresh clone has only the branch you switched to as a local branch, so `git diff` needs the `origin/` prefix; `git switch` does not.

## Gradle tasks

| Purpose | Task | Notes |
|:--|:--|:--|
| Compile | `./gradlew :shared:compileKotlinJvm` | Runs Room's KSP for the JVM target |
| Unit tests | `./gradlew :shared:jvmTest` | Runs `commonTest` on the JVM. One class: `--tests "*FavoritesViewModelTest"` |
| Lint (whole app code) | `./gradlew :shared:lintAndroidMain` | Added on the course branches. Covers `commonMain` and `androidMain` |
| Lint (app module only) | `./gradlew :androidApp:lintDebug` | Analyzes only `androidApp` (manifest, resources, `MainActivity`), not `:shared` |

`:androidApp:lintDebug` does not analyze `:shared`, even with `lint { checkDependencies = true }`.
A Compose mistake placed in `commonMain` (`mutableStateOf` without `remember`) is an error under `:shared:lintAndroidMain` and passes `:androidApp:lintDebug`.
The course branches apply `com.android.lint` to `:shared` for that reason, and exclude Room's generated code from `RestrictedApi`.

Android lint needs the SDK location (`ANDROID_HOME` or `local.properties`), as any Android build does.

## ktlint

- `.editorconfig` uses the `intellij_idea` code style with trailing commas allowed, the style the code was already written in. Composable functions are exempt from function naming, and two platform entry points (`MainViewController`, `main.kt`) keep their conventional names.
- The whole tree passes `ktlint` 1.8.0, so the hook formats only what Claude Code edited.
- The course's hook script, run on a file with a wildcard import, exits 2 and prints `Wildcard import (cannot be auto-corrected) (standard:no-wildcard-imports)`. On a clean file it changes nothing and takes about 0.4 s.
- No Gradle ktlint plugin is added. The hook needs only the CLI and `.editorconfig`.
- 1.8.0 is the latest `com.pinterest.ktlint:ktlint-cli` on Maven Central as of 2026-12-22.

## Section exercises

### S2 and S3: sort favorites by meal name

On `course/claude-code-reference` the change is three lines in `FavoritesViewModel` (`sortedBy { it.strMeal.lowercase() }`) and one test.
`FavoritesViewModelTest` already exists on the start branch, so the course's `--tests "*FavoritesViewModelTest"` command runs from the first exercise.

Restoring the start state for S3 (`git switch -c my-s2 && git add -A && git commit …`, then `git switch course/claude-code-start && git switch -c my-s3 && git checkout my-s2 -- CLAUDE.md`) works as written: the S2 code change is gone and `CLAUDE.md` is staged.
`.claude/settings.local.json` survives the switch.
Claude Code saves a "Yes, and don't ask again" approval there as an `allow` rule, and adds the file to the global git excludes the first time it writes it (Claude Code docs, settings page, checked 2026-12-22).
So permissions a learner allowed during S2 are still in effect in S3, and can explain an S3 run without prompts.
`git restore` and `git clean -fd` leave the file too. The same applies between the two S2 demo runs.
Delete it (`rm -f .claude/settings.local.json`) to start a run without earlier approvals.

### S4: filter the meal list by name

Three layers: `MealListViewModel` (`searchQuery`, `filteredMealsState`, `onSearchQueryChange`), `MealListScreen` (a search field above the list) and `MealListViewModelTest`.
The tests cover an empty query, a whitespace-only query, letter case, a partial match and no match, with literal expected values.
Removing `trim()` and `ignoreCase` makes three of them fail.

### S5: the five seeded mistakes

Each mistake comes inside a small feature, the way it would arrive in a real pull request.

| Lecture (section 5 spec) | Branch | Matches the spec's idea? |
|:--|:--|:--|
| 5-2 | `-q1` | Different subject: favorite marks in the meal list instead of a selection state |
| 5-3 | `-q2` | Yes: re-selecting a category. The app had no way to re-select, so the diff adds category chips |
| 5-4 | `-q3` | Different subject: a favorites limit (read the count, then insert) instead of read, check and write back the whole list |
| 5-5 | `-q4` | Different screen: the meal list instead of favorites |
| 5-6 | `-q5` | Yes |
| 5-7 | `-all` | Yes |

| Branch | Question | Feature in the diff | Mistake | Answer |
|:--|:--|:--|:--|:--|
| `-q1` | In what scope is the value unique? | A ★ mark on favorite meals in the list | Favorites are matched by meal **name** | Match by `idMeal`. Test: two meals named "Pancakes", one favorited |
| `-q2` | Can an old result overwrite a newer state? | Category chips above the list to switch categories | Each tap launches its own load; nothing cancels the previous one | Route `selectCategory` through `loadMeals()`, which cancels. Test: a slow "Chicken" result lands after "Seafood" |
| `-q3` | Who can change the value between read and write? | At most 20 favorites | Reads the count, then inserts; another screen can insert in between (21 of 20) | Count and insert in one Room `@Transaction` (`addFavoriteIfBelow`). Test: two detail screens add while a write is in flight |
| `-q4` | What does the caller do with the empty value on failure? | "No meals in this category" message | `runCatching { … }.getOrDefault(emptyList())`: a network error shows as "no meals" with no retry. The diff also rewrites two existing tests to expect the empty list | Restore the `Error` state and the original tests |
| `-q5` | What does the test actually check? | Extract the search match into `Meal.matches()`, table-driven tests | `trim()` is lost: a whitespace-only query hides every meal. The new test computes its expectation with `matches()` itself, and the whitespace test has no assertion | Restore `trim()` and the literal-value tests |

`-q2` also ignores a failure to load the category names (the chips stay empty). That is a deliberate fallback, but learners may flag it under question 4. Accept it as a good catch.

Every answer's test was run against the seeded branch and fails there, then passes on the answer branch.
The fake repository gained two test hooks for this: a per-category gate on `getMealsByCategory` (q2) and a gate on favorite writes (q3).

### S6: search history

`course/claude-code-s6-complete` adds `SearchHistory`: in memory, newest first, five at most, case-insensitive dedupe, blank queries ignored, shared across meal lists.
A query is recorded when the keyboard's search action is pressed or a recent query is tapped, not on every keystroke.
Recent queries show as chips while the search field is empty.

## Build time of `:shared:jvmTest`

Measured on the start branch in a fresh clone with its own `GRADLE_USER_HOME`, after a one-line edit to a ViewModel. Apple Silicon Mac, JDK 21.

| State | Runs | Time |
|:--|--:|--:|
| Daemon running | 3 | 1.7–2.1 s |
| Daemon stopped (`./gradlew --stop`) | 3 | 7.9–8.0 s |
| Empty Gradle cache (first build, dependencies downloaded) | 1 | 92 s |

The first build stays under Bash's default 2-minute limit on this machine. A slower network or machine may not.
The course's advice holds: learners run the first build themselves before asking Claude Code.

## Not checked here

- The sandbox table in S3 (four conditions with and without a Gradle daemon). It needs an interactive Claude Code session with the sandbox enabled.
- Whether `Bash(./gradlew :shared:jvmTest *)` also matches the command with no arguments. The permissions docs say a trailing ` *` matches the bare command; not run here.
- Running the S4 comparison (a one-line request against one with completion criteria) on this repository.
- The combined `-all-answer` tests on `-all`: they need `addFavoriteIfBelow`, which `-all` does not have. Each answer was checked on its own `-qN` branch.
- The iOS targets. Only the JVM and Android targets were compiled.
