# Which thresholds does the build use?

## Decision Metadata

### Status

Accepted, amended by [ADR-028](028-minimums-of-pit-for-more-mutants.md), amended by
[ADR-030](030-line-length-inside-strings.md), amended by [ADR-031](031-tools-for-the-checks-of-text.md)

### Date

2026-11-25

### Involved

* Sebastian Baltes (decision)
* Claude Code (analysis)

## Context

The build fails at several thresholds: a size of a duplicate, a mutation score, two coverage ratios, and a line length.
Other numbers set the memory of the Gradle daemon and the wait times of tests. A review found that the repository gave
no reason for most of these numbers. Some of the numbers came from the coffee app of SE@UHD, which is larger. For other
numbers, only a commit message recorded the measurement, or nobody recorded it. Nobody can check a threshold without a
recorded measurement, and nobody knows when to change it.

The measurements below ran on 2026-11-25 on one developer machine (16 cores, macOS, JDK 25, Gradle 9.9.2) unless a row
names another date. No measurement ran on the CI runner.

## Considered Options

* Keep the numbers and add the reasons that the coffee app of SE@UHD gives.
* Measure each number on Coffee Kitty, keep the numbers that the measurement supports, remove the settings that show no
  effect, and record the measurement next to the number.

## Decision(s)

Every threshold has a measurement on Coffee Kitty (the second option). This ADR has the numbers and the dates of the
measurements, and a comment at each threshold points to it, such as `// ADR-010` in a Kotlin build script.

### Duplicates: 70 tokens (`build.gradle.kts`)

Number of duplicates that CPD reports in the production code for each limit, measured on 2026-11-23 and 2026-11-25 with
the same result from 40 tokens up:

| Limit in tokens | 30 | 40 | 50 | 60 | 61 | 70 | 80 | 100 |
|---|---|---|---|---|---|---|---|---|
| Duplicates | 13 | 6 | 2 | 1 | 0 | 0 | 0 | 0 |

The largest duplicate has 60 tokens in 6 lines: the `@Mapping` annotations that `CoffeeConsumptionEntityMapper` and
`PaymentEntityMapper` share. MapStruct needs these annotations at each function, so the build cannot extract them, and
the limit has to be above 60. The second largest has 53 tokens in 8 lines, in `RequestRejectedExceptionHandler` and
`SecurityConfig`.

A second measurement shows how large a copy of real code has to be before CPD reports it. The measurement ran CPD on
copies of the first lines of three domain functions. At 70 tokens, CPD reports the copy at 10 to 16 source lines
(`UserServiceImpl.create` 16, `undo` 10, `correctCount` 15). At 100 tokens, it reports the copy only at 13 to 17 lines
(measured on 2026-11-23). The limit is 70, the lowest multiple of ten above the largest duplicate that cannot be
extracted.

### Mutation testing: 90% (`pitest-conventions.gradle.kts`)

Only the domain module applies PIT, because its unit tests run without Spring and PostgreSQL. PIT changes only the
classes in `domain/.../implementation/`, which hold the business logic. The models are data classes without logic, and
the system tests of the application module execute them. PIT does not remove a call to `kotlin.jvm.internal`
(`avoidCallsTo`), such as a null check that the Kotlin compiler generates for a platform type. No test can detect such
a mutant, because the value is never null.

On 2026-11-26, the unit tests detected 32 of the 33 mutants in `domain/.../implementation/` (97.0%). The surviving
mutant is a condition in the inlined code of `any` in `createInitialAdmin`, which does not change the behavior. The
mutation score and the test strength have the same value, because the tests execute every mutant. With 33 mutants, each
mutant is 3.0 points, so a minimum of 90% lets the task pass with up to three undetected mutants and fail at the fourth.
The task fails when the mutation score or the test strength is below 90%. The mutation score also counts the mutants in
code that no unit test executes, so a domain function without a unit test lowers it. The test strength counts only the
mutants that a test executes and cannot detect such a function. On 2026-11-27, after the check of a stale count of a
correction (ADR 025), the unit tests detected 36 of 37 mutants (97.3%), and the same mutant survived. With the tests of
the undo status (FR-9), the unit tests detect 41 of 42 mutants (97.6%), and the same mutant survives. PIT rounds a
score to a whole percentage, so with 42 mutants, a minimum of 90% let the task pass with four undetected mutants (38 of
42 give 90%) and fail at the fifth. On 2026-12-10, both minimums rose to 91% (ADR 028), and the task fails at the fourth
undetected mutant again. The unit tests detect 41 of 42 mutants, which PIT reports as 98%. With the deposits and the
balances (FR-4, FR-10, FR-15, and FR-16), the unit tests detect 53 of 54 mutants (98%), and both minimums are 94% (ADR
028): 50 detected mutants give 93% and fail, and 51 give 94% and pass. On 2027-01-01, Kotlin 2.5.0 compiles the range
check of `recordDeposit` with one condition fewer, with PIT 1.30.2 and 1.31.0 alike. The unit tests detect 52 of 53
mutants (98%), and both minimums are 93%: 49 detected mutants give 92% and fail, and 50 give 94% and pass.

Two settings from the coffee app of SE@UHD are gone, because they showed no effect in 15 runs:

* `timeoutConstInMillis` 30,000: No mutant timed out with this value or with the PIT default of 4,000, and the results
  were identical. The slowest unit test takes 82 ms.
* `threads` 1: The value is the PIT default.

### Coverage: 90% of the lines and 80% of the branches (`coverage/build.gradle.kts`)

With the exclusions of the gate, the tests covered 695 of 715 lines (97.2%) and 142 of 166 branches (85.5%) in the first
measurement. 8 of the 24 missed branches belong to the three functions of the undo status, which have no tests until
2026-12-08. With these tests, the tests cover 150 of 166 branches (90.4%). A second measurement on 2026-11-25, after the
commits that declared the constraints on the domain models of the later features and required an acting user for every
endpoint, gave 700 of 721 lines (97.1%) and 148 of 174 branches (85.1%). A third measurement on 2026-11-26, after the
error responses of the OpenAPI definition, gave 754 of 774 lines (97.4%) and 180 of 212 branches (84.9%). A fourth
measurement on 2026-11-27, after the fixes and the rules of ADRs 023 to 025, gave 785 of 808 lines (97.2%) and 205 of
248 branches (82.7%). Most of the new branches that no test covers answer an error that a test cannot cause through the
REST API, such as a client that disconnects. With the tests of the undo status (FR-9), the tests cover 798 of 808 lines
(98.8%) and 213 of 248 branches (85.9%). A measurement on 2026-12-10 gave 796 of 806 lines (98.8%) and 203 of 238
branches (85.3%) without the deposits and the balances, and 875 of 885 lines (98.9%) and 219 of 256 branches (85.5%)
with them.

The minimums are on purpose about 7 and 5 points below the measured values. A minimum close to the measured value makes
developers write tests only to reach the number. Such tests check implementation details and are more than the code
needs, which the testing strategy of the project rules out. The minimums were 95% and 85% from 2026-11-24 to 2026-11-25.
A commit of 2026-11-24 raised them, because the ratio had not detected that the undo status had no test. The second rule
of the gate, which requires a test for every function of a domain service and of a controller, detects that case, so the
higher minimums added only the pressure described above. The second rule leaves out the functions that Kotlin generates
for a lambda, such as the lambda of `KotlinLogging.logger {}`, which only names the logger and never runs.

### Memory of the Gradle daemon: 2g of heap and 768m of metaspace (`gradle.properties`)

A full build without the caches (`gradle cleanTest build --no-build-cache --rerun-tasks` without the configuration
cache), each from a stopped daemon:

| Setting | Runs | Passed | Peak heap in MB | Peak metaspace in MB |
|---|---|---|---|---|
| Heap 2g, metaspace 768m (the setting) | 4 | 4 | 370 to 795 | 291 to 301 |
| Gradle defaults: heap 512m, metaspace 384m | 5 | 5 | 359 to 446 | 291 to 298 |
| Heap 1g, metaspace 768m | 4 | 4 | 357 to 484 | 291 to 296 |

No run failed with an `OutOfMemoryError`, so the measurement shows no need for the heap of 2g on this machine. The heap
stays at 2g to be conservative. With the default, a build used up to 87% of the heap. Nobody measured the build on the
CI runner or on the machines of students, and every CI build so far ran with 2g. The metaspace differs: One such build
uses about 300 MB, which is 78% of the default. With the default, the daemon printed "The Daemon will expire after the
build after running out of JVM Metaspace" in the third build in a row. With 768m, ten builds in a row printed no
warning, and the metaspace grew by about 16 MB per build.

`org.gradle.jvmargs` replaces the default flags of the daemon, so the line repeats the default
`-XX:+HeapDumpOnOutOfMemoryError` to keep it. The Kotlin daemon, which compiles the modules, takes `-Xmx` and
`-XX:MaxMetaspaceSize` from `org.gradle.jvmargs`, so `kotlin.daemon.jvmargs` sets neither.

### Line length: 120 characters (`.editorconfig`)

120 is the default right margin of IntelliJ IDEA. Without the setting, the code style `ktlint_official` allows 140.
On 2026-12-01, no line of the 207 Kotlin files and Gradle scripts had more than 120 characters, also inside strings,
and 110 lines had exactly 120.

### Length of a logged text: 500 characters (`GlobalExceptionHandler`)

The limit has to leave every text of a legitimate request whole. The longest path of the API has 71 characters, and the
longest message is the message of Jackson for a body of `CreateUserDto` with an unknown field, which has about 400
characters. Only a client causes a longer text, for example with a long path (ADR-015).

### Limits for text (ADR 013, ADR 016, ADR 018, ADR 031)

* KDoc: on 2026-11-25, 1,719 of the 4,564 lines of production Kotlin were KDoc. The 268 blocks had a median of 6 lines,
  a 90th percentile of 12, and a maximum of 23. The limits are 6 lines on a type and 3 elsewhere.
* Commit messages: the 82 subjects on `main` of 2026-11-26 had a median of 56 characters, a 90th percentile of 70, and a
  maximum of 79, and 78 of them had at most 72, the limit.
* `CHANGELOG.md`: on 2026-11-26, 55 bullets had more than 2 lines, the limit, and the longest had 8.
* ADRs: on 2026-11-26, the longest Context had 11 lines with text, the longest Decision(s) 24 apart from ADR 010, and
  the longest Consequences 15. The limits are 12, 30, and 15. The ADRs considered 2 to 4 options, and the limit is 2
  to 5.
* Requirements: FR-6 needs 101 lines to keep its meaning (ADR 018), and the limit is 110.
* OpenAPI texts: on 2026-11-26, the 9 summaries had at most 69 characters (90th percentile 68), and the 31 descriptions
  of parameters, schemas, request bodies, and tags at most 162 (90th percentile 83). The limits are 60 and 120.
* Since 2026-12-31, ADR 031 limits the words of a file instead of the lines of `CHANGELOG.md`, the ADRs, and the
  requirements above.
* Words of a document: on 2026-12-31, `README.md` had 1,653 words, FR-6 1,628, `CLAUDE.md` 1,491, FR-8 1,334, and every
  other requirement and rule file at most 971. The limit is 1,666.
* Words of an ADR: on 2026-12-31, the longest ADR apart from ADR 010 was ADR 001 with 854. The limit is 1,190.
* Words of a changelog bullet: on 2026-12-31, 18 bullets of 0.4.2 and older releases had more than 35, the limit. One
  bullet of a later change had more as well and was split.
* Words of a bullet of a commit message: on 2026-12-31, the 521 bullets in the 160 commits of `main` without those of
  Dependabot had a median of 20, a 90th percentile of 25, and a maximum of 28. The limit is 25, and 26 bullets had more.

### Wait times of tests

In 34 full builds, a whole concurrency test in `ConsumptionSystemTests` took at most 0.6 seconds, against a limit of 30
seconds for each request. In the lock test of `CrudDataServiceIntegrationTest`, the steps other than the deliberate wait
took at most 35 ms. The wait of 500 ms is therefore 14 times as long as the second transaction would need without the
lock. Only a step that hangs reaches the limit of 10 seconds.

The concurrency test of `BalanceDataServiceIntegrationTest` starts 10 threads, as many as the connection pool of Hikari
has by default. Each thread raises the balance of one user and the kitty balance by 100, each raise in a transaction of
its own. In one transaction, the lock of the balance of the user makes the transactions wait for each other, and no
raise of the kitty balance got lost without its lock. On 2026-12-10, a measurement ran 20 times for each number of
threads against a version of the data adapter that read and wrote a balance without a lock (ADR 029):

| Threads | 2 | 5 | 10 | 20 | 40 |
|---|---|---|---|---|---|
| Lost raises of the balance of the user | 0 | 3 | 8 | 14 to 17 | 26 to 34 |
| Lost raises of the kitty balance | 0 | 2 to 3 | 4 to 7 | 13 to 16 | 25 to 31 |

From 5 threads, every run lost raises of both balances. In 10 runs of the test, that version stored 200 and 400 or 500
instead of 1,000 and 1,000. With the `UPDATE`, the test took 18 to 25 ms in 10 runs, so only a thread that hangs reaches
the limit of 10 seconds. The test of a raise after a read in the same transaction runs the other transaction in the same
thread and needs no wait.

The two concurrency tests of `DepositSystemTests` send 40 deposits of 100 cents at the same time through the API, as
`ConsumptionSystemTests` sends 40 coffees. On 2026-12-10, each test ran 20 times. With the `UPDATE` of ADR 029, every
run passed, and a whole test took at most 0.13 seconds, against a limit of 30 seconds for each request. Against the
version of the data adapter without a lock, every run failed: The test of one user stored a balance of 400 to 1,000
instead of 4,000, and the test of several users a kitty balance of 1,300 to 2,000. With 10 deposits, every run failed as
well, with 200 instead of 1,000 and 400 or 500 instead of 1,000.

## Consequences

* Each threshold can be checked: Repeat the measurement, and compare the result with this ADR.
* Before someone changes a threshold or adds one, they measure and record the result and the date in this ADR. A
  changed decision gets a new ADR.
* The coverage minimums do not rise with the coverage. A function without a test fails the second rule of the gate,
  not the ratio.
* The measurements are from one fast machine. Before someone lowers the heap, they measure the build on the CI runner.
* PIT runs with its default timeout. If a slower machine reports a mutant as timed out, raise the constant and record
  the measurement.
* Raise both minimums of PIT when the number of mutants grows.
* Until 2026-12-08, the second rule of the coverage gate left out the three functions of the undo status (FR-9), and PIT
  left out its two domain functions, because their tests were the reference solution of assignment 7.
