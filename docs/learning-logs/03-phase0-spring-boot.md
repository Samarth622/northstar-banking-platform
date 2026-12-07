# Learning Log 03 — Phase 0, Assignment 3: Spring Boot skeleton

## Step 1: Generating, building and running the project

| Field | Value |
|-------|-------|
| Phase | 0 — Engineering workspace and Java refresh |
| Branches | `feature/NRB-18-spring-boot-skeleton` (project skeleton, merged in PR #3) and `docs/e00-skeleton-evidence` (Step 1 documentation) |
| Started | November 2026 |
| Completed | 2026-11-23 |
| Time spent | Not recorded |

---

## 1. Spring Initializr decisions

| Setting | What I chose | Why |
|---|---|---|
| Project | Maven | The blueprint uses the Maven Wrapper (`mvnw`) for every build. |
| Language | Java | |
| Spring Boot version | 4.1.2 | A **GA** (general availability) release. **SNAPSHOT** = nightly build that changes daily; **M** (milestone) = early preview; **RC** (release candidate) = almost final but not released. None of those are safe for a long-running project. |
| Group | `com.northstar` | Organisation identity, written as a reversed domain name. |
| Artifact | `northstar-banking-platform` | Becomes the JAR file name; matches the repository name. |
| Package name | `com.northstar.bank` | Required by the blueprint (section 3.4). Initializr suggested a longer name built from group + artifact, so I changed it. |
| Packaging | Jar | Spring Boot runs with an embedded Tomcat inside the JAR. **War** is for deploying into an external Tomcat server — the `provided` scope case from Log 01 — which this project does not do. |
| Configuration | YAML | The blueprint uses YAML configuration; nesting keeps related settings readable. |
| Java | 21 | Matches ADR-000. Initializr only offers Java versions supported by the chosen Spring Boot version — a free compatibility check. |
| Dependencies | Spring Web only | **Minimal dependencies** (blueprint ticket 2). Each dependency is added only when the step that uses it begins. Database dependencies would stop the app from starting until a database is configured (Assignment 4). |

---

## 2. What each generated file is

| File / folder | In my own words |
|---|---|
| `pom.xml` | The project's build definition: who the project is (group, artifact, version), which Java version it uses, which libraries it needs and which plugins build it. Maven reads this file for every build. |
| `mvnw` | Maven Wrapper script for Linux, macOS and Git Bash. Downloads the exact Maven version this project needs, then runs it. |
| `mvnw.cmd` | The same wrapper script for Windows (PowerShell / CMD). |
| `.mvn/wrapper/maven-wrapper.properties` | Records which Maven version the wrapper downloads. Changing Maven's version means editing this file in a reviewed commit. |
| `src/main/java/com/northstar/bank/…Application.java` | The only Java file: the program's entry point with the `main` method. |
| `src/main/resources/application.yml` / `.yaml` | Application configuration. Currently only the application name. |
| `src/main/resources/static/` | For static web files (HTML, CSS, images). Not needed for an API backend. It is empty, so Git does not track it. |
| `src/main/resources/templates/` | For server-rendered HTML templates. Not needed either; also empty and untracked. |
| `src/test/java/com/northstar/bank/…ApplicationTests.java` | One generated test that checks the application can start. |
| `.gitignore`, `.gitattributes` | Initializr's versions were **merged into mine** rather than copied over them. |
| `HELP.md` | Links to documentation. Not committed — my `.gitignore` ignores it. |

**Folder convention:** Maven expects `src/main/java` (application code), `src/main/resources` (configuration and other non-code files), `src/test/java` (test code) and `src/test/resources` (test-only configuration). Following the convention means no extra build configuration is needed.

---

## 3. Inside `pom.xml`

### 3.1 `<parent>` — the Spring Boot BOM

The project inherits from `spring-boot-starter-parent` at version 4.1.2. The parent provides:

- **dependency management (the BOM):** a tested list of library versions that work together, so my dependencies need no `<version>`;
- sensible defaults: Java version handling, UTF-8 encoding, resource filtering and plugin configuration.

Upgrading Spring Boot later means changing this one version number, and every managed library moves together.

### 3.2 Project identity

- `<groupId>com.northstar</groupId>`
- `<artifactId>northstar-banking-platform</artifactId>`
- `<version>0.0.1-SNAPSHOT</version>`

In **my own project's** version, `SNAPSHOT` simply means "still in development, not a release". It is different from choosing a Spring Boot SNAPSHOT, which would mean depending on someone else's unfinished build.

### 3.3 `<java.version>`

Value: `21`. The parent uses this property to configure the compiler. Recorded in ADR-000.

### 3.4 `<dependencies>`

| Dependency | What it brings | Scope |
|---|---|---|
| Web starter: `spring-boot-starter-webmvc` | Spring MVC for REST controllers, an embedded Tomcat server, and JSON conversion | compile (default) |
| Test starter: `spring-boot-starter-webmvc-test` | Testing tools: JUnit, AssertJ assertions, Mockito, Spring's test support and more | `test` — used only for tests, never packaged into the application JAR |

A **starter** is a single dependency that pulls in a tested group of libraries for one purpose. Neither starter has a `<version>` — the parent BOM decides it.

**Spring Boot 4 detail:** Spring Boot 4 split its starters into technology-specific modules. The 3.x `spring-boot-starter-web` became `spring-boot-starter-webmvc` (making it explicit that this is Spring MVC, not WebFlux), and each technology has a matching test starter, such as `spring-boot-starter-webmvc-test`, which brings in the core testing libraries. Tutorials written for Spring Boot 3 still use the old names — one more reason to check which version a tutorial targets. _(Names as generated by Initializr for 4.x; confirm against `pom.xml`.)_

### 3.5 `<build><plugins>`

`spring-boot-maven-plugin` does two jobs:

- `spring-boot:run` — starts the application directly from the compiled classes;
- `repackage` (runs automatically during `package`) — turns the normal JAR into an executable **fat JAR** that contains my classes, every dependency and a small launcher.

If `pom.xml` also configures `maven-compiler-plugin`, Initializr added it deliberately (for example for annotation processing on newer JDKs). It stays as generated.

---

## 4. The main class, line by line

| Line | Meaning |
|---|---|
| `package com.northstar.bank;` | The root package. Component scanning starts here and covers every package below it, so every future module (`identity`, `account`, `ledger`…) must live under `com.northstar.bank`. |
| `@SpringBootApplication` | A shortcut for three annotations: `@SpringBootConfiguration` (this class is a configuration source), `@EnableAutoConfiguration` (let Spring Boot set things up based on what's on the classpath) and `@ComponentScan` (find annotated classes in this package and below). |
| `public static void main(String[] args)` | A normal Java entry point, exactly like any Java program. |
| `SpringApplication.run(…Application.class, args);` | Starts Spring: prepares configuration, creates the container (ApplicationContext), creates beans and starts Tomcat. `args` passes command-line arguments through to Spring. |

**Rename:** No. I kept the class names Initializr generated for the main class and its test class.

---

## 5. The generated test

`contextLoads()` is an empty test annotated with `@SpringBootTest`. It starts the whole application context. If Spring cannot create a bean or read the configuration, the context fails to start and the test fails. It is a cheap safety net that runs on every `mvnw verify`.

---

## 6. The configuration file

- It contains `spring.application.name: northstar-banking-platform`.
- Initializr generates `application.yaml`; the blueprint uses `application.yml`. Both extensions work — what matters is keeping only one.
- **Only one main configuration file.** If `application.properties` and a YAML file both exist, Spring Boot loads both, and where they conflict the properties file wins — confusing and easy to miss.

---

## 7. Building: `.\mvnw.cmd clean verify`

**What happened, in order:**

1. **First run only:** the wrapper downloaded Maven into `%USERPROFILE%\.m2\wrapper\dists\`. (This answers the open question from Log 01.)
2. **`clean`** deleted any old `target/` folder.
3. **Compile** — main and test code compiled into `target/classes` and `target/test-classes`.
4. **`test`** — the Surefire plugin ran `contextLoads()`. Reports went to `target/surefire-reports/`.
5. **`package`** — built the JAR; `spring-boot-maven-plugin` repackaged it into a fat JAR.
6. **`verify`** — final checks; nothing extra configured yet.

**My output:**

- Tests line: `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0`
- Result: `BUILD SUCCESS`
- Build time: Expected — a few seconds once dependencies are cached. The very first build is much slower because Maven downloads Spring Boot and its dependencies into `%USERPROFILE%\.m2\repository`.

**What `target/` contains:**

| Item | Meaning |
|---|---|
| `classes/` | Compiled application code and copied resources |
| `test-classes/` | Compiled test code |
| `surefire-reports/` | Test results |
| `northstar-banking-platform-0.0.1-SNAPSHOT.jar` | The executable fat JAR — what would be shipped |
| `northstar-banking-platform-0.0.1-SNAPSHOT.jar.original` | The plain JAR from before repackaging |

`target/` is ignored by Git: it is rebuilt from source on every build.

---

## 8. Running: reading the startup log

How I ran it: `.\mvnw.cmd spring-boot:run`

| Log line (expected format) | What it means |
|---|---|
| `Starting NorthstarBankingPlatformApplication using Java 21 with PID <pid> (…)` | Which JDK actually ran the app and the process ID. **It must say Java 21, matching ADR-000.** |
| `No active profile set, falling back to 1 default profile: "default"` | No profile was activated, so Spring uses the built-in profile named `default`. Profiles come in a later step. |
| `Tomcat started on port 8080 (http) with context path '/'` | The embedded web server is listening for HTTP requests on port 8080. |
| `Started NorthstarBankingPlatformApplication in <n> seconds (process running for <n>)` | Startup is complete; the application is ready to handle requests. |

Each log line may also show `[northstar-banking-platform]`; that comes from `spring.application.name`.

**These lines map to the startup sequence:** prepare environment (profile line) → create container and beans → start Tomcat (port line) → application ready ("Started" line).

---

## 9. Why the browser showed a 404 — and why that is correct

Opening `http://localhost:8080` showed a **Whitelabel Error Page** with status **404 Not Found**.

- **The server is working:** something answered the request. If the app were not running, the browser would say it could not connect at all.
- **404 means "nothing here":** there are no controllers yet, so no code handles the path `/`, and there is no `index.html`.
- **"Whitelabel" is Spring Boot's default error page,** a fallback shown when no custom error handling exists.

**Northstar lesson:** a real API should answer errors with consistent JSON (RFC 9457 Problem Details, blueprint 6.9), not an HTML page. That comes later.

**Preview:** if Spring Security were on the classpath, the browser would show a **login page** instead of a 404, because Spring Security locks every endpoint by default (Phase 1).

---

## 10. Stopping the application

| How I stopped it | What I observed |
|---|---|
| Ctrl+C in the terminal | Expected: Spring logs a graceful shutdown; because `mvnw.cmd` is a batch script, Windows then asks `Terminate batch job (Y/N)?` and answering `Y` returns to the prompt. |

Ctrl+C asks the app to shut down **gracefully**: Spring closes the container and stops Tomcat cleanly, and the log shows shutdown messages.

**Windows detail:** because `mvnw.cmd` is a batch script, Windows may ask `Terminate batch job (Y/N)?` after Ctrl+C. That prompt comes from Windows, not from Spring. Answer `Y`.

---

## 11. Making sure nothing unwanted was committed

**Check:**

```powershell
git ls-files target .idea HELP.md
```

**Expected:** no output — none of these are tracked by Git.

**My result:** Expected — no output. `.gitignore` excludes `target/`, `.idea/` and `HELP.md`, and pull request #3 contained only source and build files.

---

## 12. Git branch hygiene I learned in this step

| Command | What it does | When I used it |
|---|---|---|
| `git branch -d <branch>` | Deletes a local branch **only if** its commits are already safe elsewhere | Removing merged branches and the AI tool's empty branch |
| `git branch -D <branch>` | Force-deletes a branch even if its commits would be lost | Not needed — `-d` is the safe default |
| `git branch -f main origin/main` | Moves local `main` to exactly where GitHub's `main` is | Fixing local `main` after I committed on it by mistake |
| `git push origin --delete <branch>` | Deletes a branch on GitHub | Removing merged remote branches |
| `git fetch --prune` | Removes local references to branches deleted on GitHub | Keeping `git log --all` tidy |

---

## Mistakes I made and what they taught me

1. **I committed the skeleton while local `main` was checked out.** My local `main` moved ahead of GitHub's `main` without a pull request. Fixed with `git branch -f main origin/main`; the commit was safe on the feature branch. **Lesson:** create the branch *before* committing; `main` only moves when a pull request is merged.
2. **An AI upgrade tool created a branch (`appmod/java-upgrade-java25`) and a checkpoint commit** without a deliberate decision to change Java versions. Nothing was changed, and I deleted the branch. **Lesson:** a version change is an ADR decision, not a side effect. Check `git status` and `git branch` before starting work, and review what tools do.
3. **Two review-tooling commits were pushed directly to `main`** instead of through a pull request. **Lesson:** every change goes through a pull request, even small ones.
4. **Pull request #3 contained only the code, not the documentation,** so a follow-up documentation PR was needed. **Lesson:** a step is done when code *and* its documentation are merged — ideally in the same pull request.

## Open questions

- What exactly is inside the fat JAR? (Open it with any zip tool and look at `BOOT-INF/` and `META-INF/MANIFEST.MF`.)
- What is the practical difference between `spring-boot:run` and `java -jar target\…jar`?
- What happens if port 8080 is already in use, and how would I change the port?
- Where do Maven's downloaded libraries live? (Hint: `%USERPROFILE%\.m2\repository`.)
- Should the project move to Java 25 (the current LTS)? To be decided deliberately and recorded in ADR-000.

## Explain-back check

Tick only when you can explain it out loud without notes.

- [ ] Why GA, not SNAPSHOT / M / RC
- [ ] Why Jar packaging, not War
- [ ] What each generated file is for
- [ ] What the parent BOM does, and why starters have no version
- [ ] What a starter is
- [ ] What `@SpringBootApplication` combines, and why the main class sits in the root package
- [ ] What `SpringApplication.run` does
- [ ] What `contextLoads()` proves
- [ ] What happens during `mvnw clean verify`
- [ ] The four startup log lines
- [ ] Why the 404 means the server is working
- [ ] When to use `git branch -d`, `-f`, `--delete` and `fetch --prune`

---

## Step 2: First configuration value

| Field | Value |
|-------|-------|
| Branch | `feature/e00-first-config-value` |
| Completed | 2026-11-23 |
| Time spent | Not recorded |

### 2.1 What I built

- A custom property in `application.yml`: `northstar.bank.display-name: Northstar Retail Bank`.
- A bean, `com.northstar.bank.config.WelcomeLogger`, that receives the property through its constructor and logs `Welcome to Northstar Retail Bank` once the application has started.

---

### 2.2 Concepts in my own words

**Externalized configuration** — values that may change between environments (laptop, test, production), change over time, or must stay secret are kept outside the code. The same JAR can then run with different settings without being rebuilt.

**YAML property names** — indentation builds the name. Each level adds a part, separated by dots:

```yaml
northstar:
  bank:
    display-name: Northstar Retail Bank   # property: northstar.bank.display-name
```

Rules: use our own prefix (`northstar`) so we never clash with Spring's `spring.*`, `server.*` or `logging.*`; use kebab-case names; indent with spaces, never tabs; put a space after the colon.

**Spring reads its own properties, not mine** — Spring Boot's auto-configuration knows names like `server.port` and reads them automatically. My `northstar.*` properties mean nothing to Spring until my code asks for them. Spring does **not** warn about properties nobody reads — even a typo such as `server.prot` is silently ignored.

**Why the configuration file is copied to `target/classes`** — the running application never reads from `src/`. Maven's `process-resources` phase copies `src/main/resources` into `target/classes`, which is on the classpath and is packed into the JAR (as `BOOT-INF/classes/application.yml`). On another machine there is no `src/` folder; the JAR carries its own copy.

**The Environment** — at startup Spring Boot gathers properties from several sources (configuration files, environment variables, command-line arguments, …) into one place. When the same property is set in several sources, the higher-priority source wins.

**Bean** — an object that Spring creates and manages, instead of my code calling `new`. By default Spring creates one instance (a singleton) and names it after the class with a lowercase first letter: `welcomeLogger`.

**`@ComponentScan` vs `@Component`**

| Annotation | Where it goes | Job |
|---|---|---|
| `@ComponentScan` | On a configuration class (already included in `@SpringBootApplication`) | Decides **where** Spring searches: the main class's package and everything below it |
| `@Component` | On each class I want managed | Marks the class: "create and manage this one" |

Analogy: a security guard walks a fixed route through certain floors (`@ComponentScan`) and only registers people wearing a badge (`@Component`). A class needs both: to be on a scanned floor **and** to wear the badge.

**Constructor injection** — the class declares what it needs as constructor parameters; Spring supplies them when it creates the bean. The field can be `final`, so it is set once and never changes, and a plain unit test can create the object with `new` without starting Spring.

**`@Value` and placeholders** — `@Value("${northstar.bank.display-name}")` tells Spring to look up that property in the Environment and pass its value into the constructor. `${…}` is a placeholder. Text after a colon is a default: `${northstar.bank.display-name:Default Bank}`.

**Fail fast** — if a property is missing and no default is given, Spring **refuses to create the bean and the application does not start**. It does **not** inject `null`. Failing at startup with a clear message is far safer than failing later during a customer's request.

**Constructor vs startup hook** — a constructor should only set up the object (store and check its inputs). Work that should happen at startup belongs in a startup hook such as `CommandLineRunner`, whose `run()` method Spring calls once, after the whole application is ready.

**Logging** — I use SLF4J's `Logger` (`org.slf4j.Logger`), never `System.out.println`. Log lines carry a timestamp, level and class name, and can be filtered or sent elsewhere. `log.info("Welcome to {}", bankName)` uses a placeholder; the message is only built if INFO logging is enabled.

---

### 2.3 Startup order I observed

```
Tomcat initialized with port 8080     ← server created, not yet accepting requests
WelcomeLogger constructor runs        ← beans are created
Tomcat started on port 8080           ← server now accepts requests
Started … in X seconds                ← application ready
Welcome to Northstar Retail Bank      ← CommandLineRunner.run()
```

Tomcat accepts requests only after **every** bean is ready, so a request can never reach a half-built application.

---

### 2.4 Experiments

| Mini-step | Experiment | Expected behaviour | Result |
|---|---|---|---|
| 2.1 | Run with the property but no code reading it | Nothing about the bank name appears | ✅ Observed: no name appeared |
| 2.1 | Look in `target/classes` and inside the JAR | `application.yml` is in both | ⏳ Not yet run |
| 2.2 | Class without `@Component` | Constructor never runs; no log line | ✅ Observed: no log line |
| 2.2 | Build with `mvnw clean verify` | Build succeeds — compiling is not the same as being used | ✅ Observed: build succeeded |
| 2.3 | Add `@Component` | Constructor runs once, before "Tomcat started" | ✅ Observed: ran before Tomcat started |
| 2.3 | Count the log lines | Exactly one — Spring creates one instance | ⏳ Not yet run |
| 2.3 | Move the class to `com.northstar.tools` | Not created — outside the scanned packages | ⏳ Not yet run |
| 2.3 | Run the tests | The constructor runs during `contextLoads()` too | ⏳ Not yet run |
| 2.4 | Read the property with `@Value` | Log shows the YAML value | ✅ Observed: YAML value used |
| 2.4 | Change the YAML value | New value appears with no Java change | ✅ Observed: new value appeared |
| 2.4 | Typo in the placeholder name | Startup fails: "Error creating bean with name 'welcomeLogger'" and "Could not resolve placeholder" | ⏳ Not yet run |
| 2.5 | Move the log into `run()` | Appears after "Started … in X seconds" | ✅ Observed: appeared after startup |
| 2.5 | Run the tests | `run()` executes during the test as well | ⏳ Not yet run |
| 2.6 | Property commented out, no default | Startup fails (fail fast) | ⏳ Not yet run |
| 2.6 | Property missing, default `Default Bank` | "Welcome to Default Bank" | ⏳ Not yet run |
| 2.6 | Property present and default | YAML value wins over the default | ⏳ Not yet run |
| 2.6 | Command-line argument | "Command Line Bank" | ⏳ Not yet run |
| 2.6 | Environment variable `NORTHSTAR_BANK_DISPLAYNAME` | "Environment Bank" | ⏳ Not yet run |
| 2.6 | Environment variable and command-line argument | Command line wins | ⏳ Not yet run |

**Priority order (highest first):**

1. Command-line argument (`--northstar.bank.display-name=…`)
2. Environment variable (`NORTHSTAR_BANK_DISPLAYNAME`)
3. `application.yml`
4. Default inside `@Value` (`${…:Default Bank}`)

Environment variable names follow a fixed mapping: dots become underscores, dashes are removed, everything is upper case. This works with `@Value` because the placeholder uses the kebab-case name.

---

### 2.5 Answers to the thinking questions

**Why does it matter that changing the YAML needed no Java change?** The same JAR can be deployed to different environments with different settings, without rebuilding, re-testing the build or redeploying new code.

**Silent default or startup failure?** For important settings — a transfer limit, a database address — a startup failure is better. A silent default hides a configuration mistake until it causes harm, possibly with real money. Defaults are acceptable only for harmless values that genuinely have a sensible fallback.

**Why can't `@Value` on a field be `final`?** A `final` field must be assigned when the object is constructed. Field injection happens *after* construction, so the field cannot be `final`. The constructor version is also easier to test: a plain unit test can call `new WelcomeLogger("Test Bank")` without starting Spring.

**Why must startup hooks stay light?** `run()` also executes when tests start the application (`contextLoads()`). Slow or risky work there — calling an external system, for example — would slow down or break every test run.

---

### 2.6 Mistakes I made and what they taught me

1. **I thought `@ComponentScan` was missing from my class.** The scan was already active through `@SpringBootApplication`; what was missing was `@Component` on the class. Lesson: `@ComponentScan` decides *where* to search; `@Component` marks *what* to manage.
2. **I thought a missing property would be injected as `null`.** It is not — the application refuses to start. Lesson: Spring fails fast on missing configuration unless a default is given, and that is a safety feature.
3. **I moved on before running several experiments** (marked ⏳ above) and, for the missing-property case, predicted the result instead of observing it — and the prediction was wrong. Lesson: a prediction is not evidence; running the experiment is what turns a guess into knowledge.

---

### 2.7 Open questions

- With 20 settings, `@Value` on every constructor parameter becomes long, repetitive and easy to mistype — and nothing groups related settings together or validates them. Is there a better way? *(Step 4: typed configuration.)*
- How does the same application use different settings on my laptop and in tests? *(Step 3: profiles.)*

---

### 2.8 Explain-back check

Tick only when you can explain it out loud without notes.

- [ ] Externalized configuration, and why banks need it
- [ ] How YAML builds a property name
- [ ] Why `application.yml` ends up in `target/classes` and inside the JAR
- [ ] What a bean is
- [ ] `@ComponentScan` vs `@Component`
- [ ] Constructor injection, and why the field can be `final`
- [ ] How `@Value` resolves a placeholder, and what happens when the property is missing
- [ ] Why work belongs in `run()`, not in the constructor
- [ ] The startup order: beans, Tomcat started, "Started", `run()`
- [ ] The priority order between command line, environment variable, YAML and default

---

## Step 3: Profiles

| Field | Value |
|-------|-------|
| Branch | `feature/e00-profiles` |
| Completed | 2026-11-23 |
| Time spent | Not recorded |

### 3.1 What I built

- `src/main/resources/application-local.yml` — overrides the bank name for my own machine: `Northstar Retail Bank (local)`.
- `src/test/resources/application-test.yml` — overrides the bank name for automated tests: `Northstar Retail Bank (test)`.
- `@ActiveProfiles("test")` on the generated test class, so tests always run with the `test` profile.
- An IntelliJ run configuration with `SPRING_PROFILES_ACTIVE=local` for daily development. It lives in `.idea/`, which Git ignores, so it is not committed.

---

### 3.2 Concepts in my own words

**Profile** — a named set of settings (`local`, `test`, `prod`, …) that is switched on when the application starts. It lets the same JAR behave correctly on a laptop, in tests and on a server.

**Layering** — Spring Boot always loads `application.yml`. When a profile is active, it also loads `application-{profile}.yml` and lays it on top: a property set in both files takes the profile file's value; a property set only in the base file stays as it is. So a profile file holds **only the differences**. I proved the base file is still loaded: with `local` active, `[northstar-banking-platform]` (from `spring.application.name`, which exists only in the base file) still appeared in the log.

**File naming** — the profile file must be named exactly `application-{profile}.yml`. Always use lower case: Windows ignores case, but JAR files and Linux servers do not.

**The `default` profile** — when no profile is chosen, Spring uses a built-in profile named `default`. The startup log says so: `No active profile set, falling back to 1 default profile: "default"`.

**Profiles must be switched on explicitly** — creating `application-local.yml` does **not** activate it. This is a safety feature: profile files are packed into the JAR, and if they activated automatically, a production server could silently run with laptop settings. Choosing a profile is a deliberate decision by whoever starts the application.

**`spring.profiles.active`** — the property that holds the active profile(s). Like any property it can come from different sources:

| Way | Example | Best for |
|---|---|---|
| Maven plugin argument | `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"` | Quick runs with Maven |
| JAR argument | `java -jar app.jar --spring.profiles.active=local` | Running the built JAR, as servers do |
| Environment variable | `$env:SPRING_PROFILES_ACTIVE = "local"` | Servers, containers, one terminal session |
| IntelliJ run configuration | Environment variable `SPRING_PROFILES_ACTIVE=local` (Community) or "Active profiles" field (Ultimate) | Daily development — set once, click ▶ |

**Never set the profile inside `application.yml`** — that file ships inside the JAR to every environment, so every server, including production, would run with that profile unless someone remembered to override it.

**Never set the profile inside a profile file** — Spring Boot rejects `spring.profiles.active` in `application-local.yml` and refuses to start ("… is invalid in a profile specific resource"). A profile file cannot switch profiles on.

**A test profile** — tests must give the same result on every machine (blueprint 7.7). Two parts:

1. `application-test.yml` lives in `src/test/resources`, which is available only while tests run and is **never packed into the JAR**;
2. `@ActiveProfiles("test")` on the test class switches the profile on, so nobody has to remember to.

Without `@ActiveProfiles`, a test picks up whatever happens to be set in the terminal — for example `SPRING_PROFILES_ACTIVE=local` — and behaves differently on different machines.

**What is shipped** — `application.yml` and `application-local.yml` are inside the JAR; `application-test.yml` is not. Shipping a harmless display name is fine, but **secrets must never go in any profile file**, because every packaged file travels with the JAR. Secrets come from environment variables.

**Misspelled profile** — starting with `locl` instead of `local` causes **no error and no warning**. Spring reports `locl` as the active profile (it does **not** switch to `default`); because no `application-locl.yml` exists, only `application.yml` applies. The startup profile line is the only clue — so I always read it.

**Several profiles at once** — profiles can be combined with commas (`local,demo`). When two profile files set the same property, the profile listed **last** wins.

**Profile files vs other sources** — profile files are still configuration files, so environment variables and command-line arguments override them.

---

### 3.3 Experiments

| Mini-step | Experiment | Expected behaviour | Result |
|---|---|---|---|
| 3.1 | Run without choosing a profile | Profile line says `default`; welcome line shows the base name | ✅ Observed: default profile, base name |
| 3.1 | Run with `-Dspring-boot.run.profiles=local` | Profile line says `local`; welcome line shows `(local)` | ✅ Observed: local profile used |
| 3.1 | Look for `[northstar-banking-platform]` with `local` active | Still present — the base file is still loaded | ⏳ Not yet run |
| 3.2 | JAR with `--spring.profiles.active=local` | `local` active | ⏳ Not yet run |
| 3.2 | `SPRING_PROFILES_ACTIVE=local`, no argument | `local` active | ⏳ Not yet run |
| 3.2 | IntelliJ run configuration | `local` active when clicking ▶ | ⏳ Not yet run |
| 3.2 | `spring.profiles.active: local` inside `application.yml` | `local` active with no argument — dangerous in production | ⏳ Not yet run |
| 3.2 | `spring.profiles.active` inside `application-local.yml` | Startup fails: "invalid in a profile specific resource" | ⏳ Not yet run |
| 3.3 | Tests with `@ActiveProfiles("test")` | Test output shows profile `test` and `Welcome to Northstar Retail Bank (test)` | ⏳ Not yet run |
| 3.3 | List the JAR contents | `application.yml` and `application-local.yml` present; `application-test.yml` absent | ⏳ Not yet run |
| 3.3 | Remove `@ActiveProfiles`, set `SPRING_PROFILES_ACTIVE=local` | The test runs with the `local` name — behaviour depends on the terminal | ⏳ Not yet run |
| 3.4 | Profile `locl` (misspelled) | `locl` reported active, base values used, no error | ✅ Observed: `locl` taken, no file, base values used |
| 3.4 | Profiles `local,demo` | `Northstar Demo Bank` (last wins) | ⏳ Not yet run |
| 3.4 | Profiles `demo,local` | `Northstar Retail Bank (local)` (last wins) | ⏳ Not yet run |
| 3.4 | Environment variable plus `local` profile | Environment variable wins | ⏳ Not yet run |

---

### 3.4 The complete priority order

| Priority | Source | Example |
|---|---|---|
| 1 (highest) | Command-line argument | `--northstar.bank.display-name=…` |
| 2 | Environment variable | `NORTHSTAR_BANK_DISPLAYNAME` |
| 3 | Profile file | `application-local.yml` |
| 4 | Base configuration file | `application.yml` |
| 5 (lowest) | Default inside `@Value` | `${northstar.bank.display-name:Default Bank}` |

---

### 3.5 Answers to the thinking questions

**What happens in production if `application.yml` sets `spring.profiles.active: local`?** The production server runs with laptop settings — in later phases that could mean a local database address, debug logging or test values — unless someone remembers to override it. Profiles must be chosen from outside the JAR.

**Why is a misspelled profile dangerous, and what is the only clue?** The application starts normally with the wrong settings and gives no warning. The only clue is the startup profile line.

**Why do tests need their own profile?** So they produce the same result on every machine and are not affected by environment variables or IntelliJ settings on a developer's laptop. Test-only settings (later, a throwaway test database) belong in `src/test/resources`, which is never shipped.

**Why must a password never go in `application-local.yml`?** That file is packed into the JAR. Anyone with the JAR — and anyone reading the Git history — could read it. Secrets come from environment variables at runtime.

---

### 3.6 Mistakes I made and what they taught me

1. **I thought it was a problem that my new profile wasn't used automatically.** It is the intended behaviour: profiles are switched on deliberately, which protects production from accidentally running with laptop settings.
2. **I described a misspelled profile as "using the default profile".** Spring actually reports the misspelled profile (`locl`) as active; it just has no file, so only the base configuration applies. The `default` profile is not used.
3. **I again moved on before running most experiments** (marked ⏳). The pattern from Step 2 repeated; running them is what turns predictions into evidence.

---

### 3.7 Open questions

- Could the application refuse to start with an unknown profile instead of silently running with the base settings? (One idea: check the active profiles against an allowed list at startup.)
- As settings grow, repeating `@Value("${…}")` everywhere becomes long and fragile, and nothing groups or validates related settings. *(Step 4: typed, validated configuration.)*

---

### 3.8 Explain-back check

Tick only when you can explain it out loud without notes.

- [ ] What a profile is, and how a profile file is layered on top of `application.yml`
- [ ] Why profiles must be switched on explicitly
- [ ] Four ways to switch a profile on, and which one I use daily
- [ ] Why `spring.profiles.active` must never be in `application.yml`, and why it is rejected in a profile file
- [ ] Why the test profile lives in `src/test/resources`, and what `@ActiveProfiles` does
- [ ] Which configuration files are inside the JAR, and why secrets never go in any of them
- [ ] What happens with a misspelled profile, and the only clue
- [ ] Which profile wins when several are active
- [ ] The complete five-level priority order

---

## Step 4: Typed, validated configuration

| Field | Value |
|-------|-------|
| Branch | `feature/e00-typed-config` |
| Completed | 2026-11-23 |
| Time spent | Not recorded |

### 4.1 What I built

- `com.northstar.bank.config.NorthstarProperties` — one immutable record holding all `northstar.*` settings, with a nested record per YAML group: `Bank`, `Money`, `Transfer`.
- `@ConfigurationPropertiesScan` on the main class, so every `@ConfigurationProperties` class under `com.northstar.bank` is registered automatically.
- `WelcomeLogger` now receives `NorthstarProperties` through its constructor instead of an `@Value` string, and logs all three settings.
- New settings: `northstar.money.currency: INR` and `northstar.transfer.max-per-transaction: "100000.00"`.
- `spring-boot-starter-validation` added to `pom.xml` by hand (no version — the Spring Boot BOM manages it), and validation rules on every setting.

```yaml
northstar:
  bank:
    display-name: Northstar Retail Bank
  money:
    currency: INR
  transfer:
    max-per-transaction: "100000.00"
```

---

### 4.2 Concepts in my own words

**Why `@Value` does not scale** — with many settings, property names become strings scattered across classes; a typo is found only when the app runs; nothing groups related settings; and nothing checks that values make sense (a negative transfer limit is accepted).

**Typed configuration** — one class that describes a group of settings. Spring fills it automatically from configuration. Its shape mirrors the YAML:

```
northstar                        →  NorthstarProperties
  bank.display-name              →    bank().displayName()
  money.currency                 →    money().currency()
  transfer.max-per-transaction   →    transfer().maxPerTransaction()
```

**Relaxed binding** — YAML's kebab-case (`display-name`) maps to Java's camelCase (`displayName`) automatically. The same mapping lets environment variables such as `NORTHSTAR_BANK_DISPLAYNAME` override it.

**Records and constructor binding** — a record has `final` components and no setters, so Spring fills it through its constructor and nobody can change the settings while the app runs.

**`@ConfigurationProperties` alone is not enough** — it describes *how* to fill the class (`prefix = "northstar"`) but does not register it with Spring. Registration happens through `@ConfigurationPropertiesScan` (scans for every such class, like component scanning) or `@EnableConfigurationProperties(SomeClass.class)` (lists each class by hand). Plain `@Component` does not work for records, because constructor binding requires one of those two registrations.

**Injecting objects** — constructor injection works for whole objects, not just values: `WelcomeLogger(NorthstarProperties properties)` receives the filled configuration bean.

**Typos in Java are caught by the compiler** — `properties.bank().displayName()` is a normal method call, so a typo such as `displayNam()` is flagged immediately by IntelliJ and fails the build — unlike a typo inside an `@Value("${…}")` string, found only at runtime.

**A missing property without validation becomes `null`** — unlike `@Value`, typed configuration does not stop with "Could not resolve placeholder". A missing setting is silently bound as `null`, which shows up later as `Welcome to null` or a `NullPointerException` that does not say which setting is missing.

**Money in YAML is quoted** — unquoted, YAML reads `100000.00` as a number first and the trailing zeros are lost (`100000`). Quoted, YAML passes the exact text `"100000.00"`, which becomes `BigDecimal("100000.00")` with scale 2. `100000` and `100000.00` are not equal as `BigDecimal`s (Log 02, A3), so money is always quoted.

**Types check the format** — a value that cannot be converted (`"one lakh"` for a `BigDecimal`) stops the app at startup. But types do not check meaning: `"-500.00"` is a valid number and was accepted.

**Bean Validation (Jakarta Validation)** — a Java standard for describing rules as annotations. `spring-boot-starter-validation` brings in **Hibernate Validator**, the library that checks them. After adding a dependency: **Load Maven Changes** (Ctrl+Shift+O) in IntelliJ, and confirm with `.\mvnw.cmd dependency:tree`.

| Annotation | Rule | Used on |
|---|---|---|
| `@Validated` | Check this configuration class at startup | `NorthstarProperties` |
| `@NotNull` | Must be present | each group; `maxPerTransaction` |
| `@NotBlank` | Text must be present and not just spaces | `displayName`, `currency` |
| `@Pattern(regexp = "INR")` | Text must match | `currency` (ADR-002: INR only) |
| `@Positive` | Greater than zero | `maxPerTransaction` |
| `@Digits(integer = 17, fraction = 2)` | At most 17 digits before and 2 after the decimal point | `maxPerTransaction` (future column `NUMERIC(19,2)`) |

**Validation fails fast, before any code runs** — validation happens when Spring creates the configuration bean, long before `WelcomeLogger.run()`. A broken rule stops the app with a clear report instead of a later `NullPointerException`.

**Reading the failure report** — Spring Boot prints an `APPLICATION FAILED TO START` block:

| Line | Tells me |
|---|---|
| `Property` | Which setting is wrong (e.g. `northstar.transfer.maxPerTransaction`) |
| `Value` | What it was set to (e.g. `"-500.00"`) |
| `Origin` | Where it came from — file, line and column |
| `Reason` | Which rule it broke (e.g. `must be greater than 0`) |

**`@Valid` and cascading validation** — the validator checks the rules on the record it is given. It looks **inside** a nested record (`Bank`, `Money`, `Transfer`) only when that component carries `@Valid`. Without `@Valid`, `@NotNull` still checks that the group exists, but every rule inside it is silently ignored. Forgetting `@Valid` is one of the most common configuration mistakes; real projects guard it with a test that expects startup to fail on a bad value (Phase 2).

---

### 4.3 Experiments

| Mini-step | Experiment | Expected behaviour | Result |
|---|---|---|---|
| 4.1 | Build with the new record | Compiles; test passes | ✅ Observed: compiled successfully |
| 4.1 | Run without registering it | Nothing changes — not registered and not used | ✅ Observed: ran as before |
| 4.2 | Run with `local` after switching to typed configuration | `Welcome to Northstar Retail Bank (local)` — profiles still apply | ⏳ Not yet run |
| 4.2 | Typo in Java: `displayNam()` | IntelliJ flags it immediately; the build fails | ⏳ Not yet run |
| 4.2 | Typo in YAML: `display-nam` | No clear error: `Welcome to null` or a `NullPointerException` | ⏳ Not yet run |
| 4.3 | Run with `local` and three settings | Name from `application-local.yml`; currency and limit from `application.yml` | ✅ Observed: currency and limit came from the base file |
| 4.3 | Limit without quotes | Trailing zeros lost | ✅ Observed: printed `100000` |
| 4.3 | Limit `"one lakh"` | `APPLICATION FAILED TO START` — cannot convert to `BigDecimal` | ✅ Observed: failed to start |
| 4.3 | Limit `"-500.00"` (before validation) | App starts with a negative limit | ✅ Observed: app started normally |
| 4.4 | Valid values with validation | Starts normally | ✅ Observed |
| 4.4 | Limit `"-500.00"` | Fails: `must be greater than 0` | ✅ Observed: refused to start with a validation message |
| 4.4 | Limit `"100.555"` | Fails: `numeric value out of bounds (<17 digits>.<2 digits> expected)` | ✅ Observed: refused to start with a validation message |
| 4.4 | Currency `USD` | Fails: `only INR is supported in the first release` | ✅ Observed: refused to start with a validation message |
| 4.4 | `display-name` removed | Fails with a validation message naming the bank setting — not a `NullPointerException` | ✅ Observed: refused to start with a validation message |
| 4.5 | `@Valid` removed from `transfer`, limit `"-500.00"` | App starts — the negative limit slips through | ⏳ Not yet run |
| 4.5 | `@Valid` restored | Fails again | ⏳ Not yet run |
| 4.5 | `@Valid` removed from all groups, currency `USD` | App starts — `@Pattern` ignored | ⏳ Not yet run |
| 4.5 | `@Valid` removed, whole `transfer` block deleted | Fails — `@NotNull` still catches a missing group | ⏳ Not yet run |

---

### 4.4 Comparison: three ways of reading configuration

| Situation | `@Value` | Typed configuration | Typed + validated |
|---|---|---|---|
| Property missing | Clear startup error ("Could not resolve placeholder") | Silent `null` → later `NullPointerException` | Clear startup error naming the property |
| Typo in the property name (Java side) | Found at runtime | Found by the compiler | Found by the compiler |
| Wrong type (`"one lakh"`) | Startup error | Startup error | Startup error |
| Nonsense value (`"-500.00"`) | Accepted | Accepted | Clear startup error with the rule broken |
| All settings visible in one place | No | Yes | Yes |

---

### 4.5 Answers to the thinking questions

**Why is a negative transfer limit dangerous?** It is a valid number, so types accept it, but it makes no business sense. In Phase 7, any check like "is this amount within the limit?" would behave nonsensically, and nothing would warn us. Validation turns that silent danger into a startup failure.

**Why is a validation error better than a `NullPointerException`?** The validation report names the exact property, its value, the file and line it came from, and the rule broken. A `NullPointerException` only says something was `null`, somewhere, later.

**What does `@Valid` do?** It tells the validator to look inside a nested object and check its rules too.

---

### 4.6 Mistakes I made and what they taught me

1. **I predicted a `NullPointerException` when the bank name was missing after adding validation.** With validation, the app stops earlier — when the configuration bean is created — with a clear message naming the property. Lesson: validation moves failures to startup and makes them readable.
2. **I described errors in general terms ("an exception and a message come") instead of recording the property and reason.** Lesson: a diagnosis needs specifics — which property, which value, which rule.
3. **I skipped the 4.2 typo experiments and the 4.5 nested-validation experiments** (marked ⏳). The `@Valid` trap is exactly the kind of silent failure worth seeing with my own eyes.

---

### 4.7 Open questions

- The transfer settings will move into the `limits` module when it exists (Phase 7). How do several modules each own their configuration?
- How do I write a test that proves the app refuses to start with an invalid value? (Phase 2.)
- The currency is a plain `String` for now. How will it relate to the `Money` value object in Phase 5?

---

### 4.8 Explain-back check

Tick only when you can explain it out loud without notes.

- [ ] Four problems with `@Value` at scale
- [ ] How a configuration record mirrors the YAML, and relaxed binding
- [ ] Why `@ConfigurationProperties` alone is not enough, and how `@ConfigurationPropertiesScan` registers it
- [ ] Why a typo in an accessor is safer than a typo in an `@Value` string
- [ ] Why typed configuration without validation gives `null` for a missing property
- [ ] Why money in YAML is quoted
- [ ] The difference between a type check and a validation rule
- [ ] Adding a dependency by hand, and why it has no version
- [ ] Each validation annotation and what it protects
- [ ] How to read an `APPLICATION FAILED TO START` report
- [ ] What `@Valid` does, and what happens without it

---

## Step 5: More about beans

| Field | Value |
|-------|-------|
| Branch | `feature/e00-clock-bean` |
| Scratch branches (never merged) | `scratch/two-beans`, `scratch/lifecycle`, `scratch/singleton` |
| Completed | 2026-12-07 |
| Time spent | Not recorded |

### 5.1 What I built

- `com.northstar.bank.config.ClockConfig` — a `@Configuration` class with a `@Bean` method that returns `Clock.systemUTC()`.
- `WelcomeLogger` now receives the `Clock` through its constructor (alongside `NorthstarProperties`) and logs the startup time as `startedAt=Instant.now(clock)`.
- Experiments for two beans of the same type, the bean lifecycle and singleton scope were planned on scratch branches, which are deleted rather than merged.

Example log line (expected format):

```
Welcome to Northstar Retail Bank (local) | currency=INR | maxPerTransaction=100000.00 | startedAt=2026-12-07T05:48:30.123456Z
```

---

### 5.2 Concepts in my own words

**`@Component` vs `@Bean`**

| | `@Component` | `@Configuration` + `@Bean` |
|---|---|---|
| Used for | My own classes, which I can annotate | Classes I cannot edit (JDK, libraries), or beans that need setup code |
| Bean type | The annotated class | The method's return type |
| Bean name | Class name, first letter lowercase (`welcomeLogger`) | Method name (`clock`) |

Both annotations are needed for a `@Bean` method to work: `@Configuration` so component scanning finds the class, and `@Bean` so Spring calls the method once and registers what it returns.

**Why time comes from an injected `Clock`** — code that calls `Instant.now()` directly cannot be told what "now" is, so time-based rules cannot be tested without waiting. With an injected `Clock`, production uses `Clock.systemUTC()`, while a test can pass a fixed or shifted clock:

```java
Clock addedAt = Clock.fixed(Instant.parse("2026-11-23T10:00:00Z"), ZoneOffset.UTC);
Clock oneDayLater = Clock.offset(addedAt, Duration.ofHours(25));
```

A rule such as "a beneficiary can receive money only 24 hours after being added" can then be tested in milliseconds, with the same result every time (Log 02, experiment C-3).

**Reading an ISO 8601 timestamp** — `2026-12-07T05:48:30.123456Z`

| Part | Meaning |
|---|---|
| `2026-12-07` | Date (year-month-day) |
| `T` | Separator between date and time |
| `05:48:30` | Time, 24-hour clock |
| `.123456` | Fraction of a second |
| `Z` | UTC |

India Standard Time is UTC + 05:30, so `05:48Z` is 11:18 on my computer's clock — the same moment written for a different place. Northstar stores and calculates in UTC and converts to Indian time only for display (Log 02, C2).

**Reading "could not be found"** — without `@Bean`, no `Clock` bean exists. Spring reports which constructor parameter it could not fill (`Parameter 1` = the **second** parameter, because counting starts at 0) and suggests the fix in the **Action** line.

**Several dependencies** — a constructor can ask for as many beans as it needs; Spring supplies each one. More than four or five parameters usually means the class is doing too much.

**Two beans of the same type**

| Beans of the requested type | What Spring does |
|---|---|
| None | Fails: "required a bean of type … that could not be found" |
| Exactly one | Injects it |
| Two or more | Fails: "required a single bean, but 2 were found" |

Two fixes:

- **`@Primary`** on one bean — "use this one unless someone asks for another";
- **`@Qualifier("beanName")`** at the injection point — "I want this specific bean".

When both are present, `@Qualifier` wins: an explicit request beats a default.

**The bean lifecycle**

| Stage | What happens | Hook |
|---|---|---|
| Created | Constructor runs; dependencies passed in | Constructor |
| Initialized | One-time setup checks | `@PostConstruct` (`jakarta.annotation`) |
| Ready | The whole application has started | `CommandLineRunner`, `ApplicationReadyEvent` |
| Destroyed | The application is stopping | `@PreDestroy` (`jakarta.annotation`) |

Expected startup order: constructor → `@PostConstruct` → `Tomcat started` → `Started … in X seconds` → `CommandLineRunner` (my `Welcome to …` line) → `ApplicationReadyEvent`.

`@PostConstruct` must stay quick, because it delays startup. `@PreDestroy` runs only on a **graceful** shutdown (Ctrl+C); a forced kill (`Stop-Process -Force`) or a crash skips it.

**Never rely on shutdown code for correctness** — if a transfer's safety depended on `@PreDestroy`, a crash would leave it half done. A transfer must be safe at the moment its database transaction commits: before the commit, nothing happened; after the commit, everything is saved (Phase 6).

**Singleton scope** — by default Spring creates **one** instance of each bean and gives that same object to everyone. In a web application many requests run at the same time on different threads, all through the same service object.

| Kind of field | Safe in a singleton? |
|---|---|
| `final` dependencies set once (`Clock`, `NorthstarProperties`) | ✅ Yes |
| Per-request data (current customer, amount) | ❌ Never |
| Running totals or counters | ❌ Never |

Per-request data lives in method parameters and local variables (each request has its own copy). Permanent data lives in the database. `System.identityHashCode(object)` shows whether two references point to the same object: the same number means the same object.

**Scratch branches** — experiments go on a `scratch/…` branch that is never merged. Untracked files follow me when I switch branches, so I commit the experiment on the scratch branch, switch away, and delete it with `git branch -D` (force-delete is needed because its commit exists nowhere else — and throwing it away is the point).

---

### 5.3 Experiments

| Mini-step | Experiment | Expected behaviour | Result |
|---|---|---|---|
| 5.1 | Run with the `Clock` bean | `startedAt=…Z`, 5 h 30 min behind my computer's clock | ✅ Observed: timestamp shown (I learned to read the format afterwards) |
| 5.1 | Remove `@Bean` | Fails: `WelcomeLogger` "required a bean of type 'java.time.Clock' that could not be found" | ✅ Observed: failed to start |
| 5.1 | Remove `@Configuration` | Fails the same way — the class is never scanned, so its `@Bean` method is never called | ✅ Observed: did not work |
| 5.2 | Two `NotificationSender` beans | Fails: "required a single bean, but 2 were found"; Action suggests `@Primary` or `@Qualifier` | ⏳ Not yet run |
| 5.2 | `@Primary` on the log sender | `log` injected | ⏳ Not yet run |
| 5.2 | `@Qualifier("inboxNotificationSender")` | `inbox` injected | ⏳ Not yet run |
| 5.2 | `@Primary` and `@Qualifier` together | `inbox` injected — the explicit request wins | ⏳ Not yet run |
| 5.3 | Order of lifecycle lines | Constructor, `@PostConstruct`, Tomcat started, Started, Welcome, `ApplicationReadyEvent` | ⏳ Not yet run |
| 5.3 | Ctrl+C | `@PreDestroy` line appears | ⏳ Not yet run |
| 5.3 | `Stop-Process -Id <pid> -Force` | No `@PreDestroy` line | ⏳ Not yet run |
| 5.3 | IntelliJ Stop button (optional) | Depends on IntelliJ and the operating system | ⏳ Not yet run |
| 5.4 | Two beans log the `Clock` they received | Both print the same number — one shared instance | ⏳ Not yet run |

---

### 5.4 Code review: a stateful `TransferService`

```java
@Service
public class TransferService {
    private final Clock clock;                          // field A
    private String currentCustomerId;                   // field B
    private BigDecimal todayTotal = BigDecimal.ZERO;    // field C

    public void transfer(String customerId, BigDecimal amount) {
        this.currentCustomerId = customerId;
        this.todayTotal = todayTotal.add(amount);
        // ... a few milliseconds of work ...
        debit(currentCustomerId, amount);
    }
}
```

1. **Field B, two customers at once:** customer A's request sets `currentCustomerId = A`; before it reaches `debit`, customer B's request overwrites the shared field with `B`. A's request then debits **B's account** with A's amount. One customer's money moves because of another customer's request.
2. **Field C:** it is one total for **all** customers, not per customer; `add` followed by assignment is not atomic, so two simultaneous requests can lose an update; it resets to zero on every restart; and with two running instances each has its own total. A daily total belongs in the database, calculated per customer for the Indian calendar day (Log 02, C3) and checked inside the transfer's transaction.
3. **Field A is safe:** it is `final`, set once at startup, and `Clock` holds no per-request data.
4. **Fix:** remove fields B and C. Use the customer value only as a local variable or parameter — and in Northstar it comes from the authenticated user, never from the request body (blueprint 5.6). Calculate today's total from the database inside the transaction.

---

### 5.5 Mistakes I made and what they taught me

1. **I could not read the `startedAt` timestamp.** It is ISO 8601; `Z` means UTC, and IST is UTC + 05:30. Lesson: logs and APIs use UTC; convert only for display.
2. **I did not know why time should come from an injected `Clock`.** Lesson: injected time makes time-based rules testable in milliseconds instead of waiting real hours.
3. **I skipped the 5.2–5.4 experiments** (marked ⏳). The singleton and lifecycle behaviours are worth seeing with my own eyes before the Phase 0 gate.

---

### 5.6 Open questions

- How does a test replace the real `Clock` bean with a fixed one? (Phase 2.)
- What does `@Configuration(proxyBeanMethods = false)` change, and when does it matter?
- How does Spring Boot let in-flight requests finish during a graceful shutdown?

---

### 5.7 Explain-back check

Tick only when you can explain it out loud without notes.

- [ ] When to use `@Component` and when to use `@Configuration` + `@Bean`
- [ ] Why both `@Configuration` and `@Bean` are needed
- [ ] Why Northstar injects a `Clock` instead of calling `Instant.now()`
- [ ] How to read an ISO 8601 timestamp, and why Northstar stores UTC
- [ ] What Spring does with zero, one or two beans of a requested type
- [ ] `@Primary` vs `@Qualifier`, and which wins
- [ ] The bean lifecycle and the startup order
- [ ] When `@PreDestroy` runs and when it does not, and why correctness must never depend on it
- [ ] Singleton scope, and which fields are safe in a service
- [ ] How to run and throw away a scratch-branch experiment


---

## Assignment 3 summary

### What `main` contains after Assignment 3

```
src/main/java/com/northstar/bank/
├── NorthstarBankingPlatformApplication.java   @SpringBootApplication + @ConfigurationPropertiesScan
└── config/
    ├── ClockConfig.java                        Clock bean (UTC)
    ├── NorthstarProperties.java                typed, validated northstar.* settings
    └── WelcomeLogger.java                      startup summary (CommandLineRunner)
src/main/resources/
├── application.yml                             base settings (Initializr's name may be application.yaml)
└── application-local.yml                       local profile overrides
src/test/
├── java/com/northstar/bank/
│   └── NorthstarBankingPlatformApplicationTests.java   @SpringBootTest + @ActiveProfiles("test")
└── resources/
    └── application-test.yml                    test profile overrides
```

Class names are as generated by Spring Initializr.

### The ideas, one line each

| Step | Idea |
|---|---|
| 1 | `SpringApplication.run` prepares configuration, creates beans, starts Tomcat, then reports "Started". |
| 2 | Beans come from component scanning plus `@Component`; they receive values through constructor injection. |
| 2 | Configuration lives outside the code; command line beats environment variable beats configuration files. |
| 3 | Profiles layer `application-{profile}.yml` over `application.yml`, and must be switched on deliberately. |
| 4 | One immutable, validated record holds all settings; invalid configuration stops the app at startup. |
| 5 | `@Bean` registers classes I cannot edit; beans are shared singletons, so services must hold no per-request data. |

### Before the Phase 0 gate

The experiments marked ⏳ across Steps 2–5 are still worth running and changing to ✅. The most valuable: the `@Valid` trap (4.5), the YAML typo (4.2), two beans of one type (5.2) and the forced kill (5.3).