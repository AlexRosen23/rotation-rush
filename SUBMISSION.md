# Devpost submission copy

Everything the Cloud9 x JetBrains entry form asks for, written out so
submitting is mechanical. Deadline: **12 January 2027, 11:00 PT**.

**Category:** 3 - Event Mini Game
**Repository:** https://github.com/AlexRosen23/rotation-rush (public, MIT)
**Judge-accessible build:** https://github.com/AlexRosen23/rotation-rush/releases/tag/v1.0.0
**Video:** _(pending - see below)_

## Elevator pitch (one line)

A sixty-second booth game about where five people are standing, not about how
fast you can click.

## About the project

### What it is

Rotation Rush is a sixty-second game for a Cloud9 booth. Three objectives, one
squad token, and a rotation that takes 2.6 seconds and cannot be cancelled. You
do not aim and you cannot shoot. You decide where your squad should be standing
in four seconds' time, and then you live with it.

A new threat flashes its value and its timer for 1.3 seconds wherever it
appears, and then that node goes dark and shows only `?`. You know it is
contested; you no longer know how long you have. Arriving with time to spare
pays double, so the game pays for reading pressure before it is obvious rather
than reacting once it is.

### Why this, for Cloud9

Most booth games are reflex tests, and reflexes are the least interesting thing
a coaching organisation teaches. This one is a macro test: triage under
incomplete information, which is the thing a coach actually talks about. It can
be taught to a stranger in one sentence - be standing on the circle before it
closes - and still beat them, which is what a queue at a stand needs.

### How it was built

Java 21 and Swing, no third-party libraries at runtime or in the tests. The
rules live in one class that touches no Swing and no clock, so fourteen tests
drive the real game rather than a stand-in for it. The simulation advances to
the next event rather than in fixed ticks, which is why one 30-second step
scores identically to 1,800 frames - asserted, because on a booth machine a
slow frame must not silently skip a threat.

The balance is measured, not guessed at: 300 headless rounds show the reference
player reaching the horn 100% of the time with a median score of 22,350, while a
player who never rotates is dead after 21 seconds with 200.

### Built with

Java 21, Swing, Java2D, IntelliJ IDEA Community Edition, Claude Opus 5.

## Testing instructions for judges

```
java -jar rotation-rush.jar
```

Java 21 or newer, nothing else - no install, no network, no dependencies. Or
build from source with `./tools/build.sh`, which also runs the tests and will
use the JetBrains Runtime inside IntelliJ IDEA if no other JDK is present.

Keys `1` `2` `3` rotate to a node, or click one. `F` toggles full screen.

## Required checklist

- [x] Public repository with a detectable OSS licence (MIT, detected by GitHub)
- [x] Text description of what the project does
- [x] Judge-accessible build (GitHub release, JAR)
- [x] Uses a JetBrains tool (IntelliJ IDEA CE: project model, and the JetBrains
      Runtime that compiles and runs it)
- [x] Methodology write-up (`AI_SHOWCASE.md`)
- [x] Optional AI-workflow bonus story (`AI_SHOWCASE.md`)
- [ ] **Publicly visible YouTube video, under 3 minutes** - recorded, not yet
      uploaded. Waiting on Alex, since it posts to a personal account.

## AI disclosure

Stated plainly in the README and in full in `AI_SHOWCASE.md`: the code was
written by Claude Opus 5 acting as an agent, under direction. The write-up
keeps the agent's mistakes in, including shipping a version of the game that
could not be won.
