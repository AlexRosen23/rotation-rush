# How this was built

Cloud9 x JetBrains asks entrants to describe their development process, and
offers a bonus for an honest account of working with AI. This is that account,
including the parts where the AI was wrong.

## Who wrote what

Every line of Java in this repository was written by **Claude Opus 5**, running
as an agent in the Claude Code CLI, under my direction. I set the brief - a
sixty-second booth game about macro rotations, original art and names, aimed at
the Category 3 judging criteria - and the agent designed, wrote, tested,
debugged and documented it. I am not going to dress that up as pair programming.

That makes the interesting question not *how much* AI was used, but **what
caught the mistakes**, because an agent writing unsupervised produces confident,
plausible, wrong work at speed. Three things caught them here: tests that drive
the real rules, a renderer that can be checked without a window, and the IDE.

## What the tests caught

The rules live in `Sim`, which touches no Swing and no clock, so the tests drive
the actual game rather than a stand-in for it.

The valuable test was *"the round ends on time and not after it"*. It failed,
and the first instinct - that the test was too strict - was wrong. The clock was
reaching 63,162 ms in a sixty-second round. The simulation advances to the next
event rather than in fixed ticks, and the event list did not include the final
horn, so the clock could jump past the end of the round to a threat resolving
after it. **You could lose a life after time had expired.** The horn is now an
event in its own right.

A second test earns its place for the same reason: one 30-second step must score
exactly what 1,800 frames score. Had the game ticked in fixed slices, a slow
frame at a booth could step straight over a threat and silently fail to charge a
life for it - the kind of bug nobody reports and everybody feels.

## What IntelliJ IDEA caught

The honest headline is that **IDEA caught the project's biggest mistake by not
being able to read it.**

The game was first written in TypeScript, to run in a browser. IDEA Community
Edition was installed to satisfy the JetBrains requirement, a set of TypeScript
inspections was configured, and the headless inspection runner was pointed at
the project. It reported nothing.

Nothing is what a clean project looks like. It is also what a project looks like
when the inspections do not exist. Community Edition bundles Java, Kotlin,
Gradle and JavaFX - and **no JavaScript or TypeScript plugin at all**. The
inspections had not passed; they had never run. The IDE would have been editing
the game as plain text: no refactoring, no debugger, no analysis.

An agent is good at producing a result and poor at doubting one. Checking the
bundled plugin list, rather than trusting an empty report, is what turned a
fake green tick into a real finding - and the game was rebuilt in Java, where
IDEA CE is a first-class tool for the job and a booth kiosk is a fair thing to
ship as a desktop app anyway.

IDEA also supplies the toolchain: `tools/build.sh` falls back to the JetBrains
Runtime inside the IDE, so this project builds on a Mac with no separate JDK
installed. That is how it was in fact built, since this machine has no other
Java. The JetBrains Runtime ships `javac` but no `jar`, so the jar is assembled
with `zip`, which is all a jar is.

## Where the agent went wrong

Kept here because a process account that lists only successes is not worth
reading.

- **It trusted an empty inspection report**, as above. The whole first
  implementation was built on a tooling choice it had not checked.
- **It declared a downloaded file corrupt that was not.** It hashed an installer
  while the download was still writing to it, got a mismatch, and reported a bad
  file. Re-hashing the finished download matched JetBrains' published checksum
  exactly. (A later, different download genuinely was truncated, which is
  precisely why the false alarm mattered.)
- **It wrote a build step that hung the build.** A line added to verify the jar
  launched the GUI instead, so `build.sh` blocked forever waiting on a window.
- **It served the wrong directory and misread the result.** A static server was
  already running on the port it chose, so it spent a diagnostic cycle on a page
  that belonged to an entirely different project.

Every one of those was caught by running the thing and reading the output, not
by reasoning about it. That is the practical lesson from this build: with an
agent writing the code, the scarce resource is not generation, it is **evidence**
- tests that fail honestly, a renderer you can screenshot without a window, and
a toolchain that tells you when it does not understand your language.

## Tools used

| Tool | What it did |
|---|---|
| IntelliJ IDEA Community Edition 2025.2.3 | Project model, headless inspections, and the JDK the project builds with |
| Claude Opus 5 (Claude Code CLI) | Wrote the game, the tests and this document |
| `javac -Xlint:all` | Compiles clean, warnings included |

No third-party libraries are used at runtime or in the tests.
