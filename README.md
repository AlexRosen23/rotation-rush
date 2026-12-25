# Rotation Rush

A sixty-second macro game for a Cloud9 booth. Three objectives, one squad, and
a rotation that takes 2.6 seconds and cannot be cancelled.

**Category 3** (Event Mini Game), Cloud9 x JetBrains: Sky's The Limit Hackathon.

![The board mid-round](screenshots/board.png)

## The idea

Most booth games are reflex tests. This one deliberately is not, because Cloud9
is a coaching organisation and reflexes are the least interesting thing a coach
teaches.

Rotation Rush is about **where five people are**. You do not aim, and you cannot
shoot. You decide where your squad should be standing in four seconds' time, and
then you live with it:

- **A rotation takes 2.6 seconds and cannot be cancelled.** Committing is the
  whole decision. Changing your mind is not an option the game offers.
- **Pressure announces itself once, then goes dark.** A new threat flashes its
  value and its timer for 1.3 seconds wherever it appears. After that the node
  shows only `?`: you know it is contested, you no longer know how long you have.
  The live timer is visible only where you stand and where you are heading, so
  the clock you are racing is the one in your head.
- **Arriving early pays double.** Scraping in at the last instant still scores,
  but at face value. The game pays for reading a threat before it is obvious.
- **Three lives.** Concede a node and the combo resets to one.

A stranger at a booth can be taught this in one sentence - *be standing on the
circle before it closes* - and still lose to the real mechanic, which is triage
under incomplete information.

The balance is measured rather than guessed at. `tools/film/.../Balance.java`
plays 300 rounds headlessly: the reference player reaches the horn in 100% of
them with a median score of 22,350, while a player who never rotates is dead
after 21 seconds with 200. Skill shows up in the score, not in survival, which
is what you want when a stranger has one try and a queue behind them.

## Running it

It needs a JDK (21 or newer) and nothing else. No Gradle, no Maven, no network.

```sh
./tools/build.sh          # compiles, runs the tests, writes out/rotation-rush.jar
java -jar out/rotation-rush.jar
```

`tools/build.sh` will use `JAVA_HOME`, then a `javac` on the path, and finally
the JetBrains Runtime inside IntelliJ IDEA CE - so a machine with IDEA installed
needs no separate JDK at all.

Keys `1` `2` `3` rotate to a node, or click one. `F` toggles full screen, which
is how it would stand at an event. Scores go to `~/.rotation-rush-scores`.

## How it is put together

| Path | What it is |
|---|---|
| `src/main/java/rotationrush/Sim.java` | The entire game. No Swing, no clock. |
| `src/main/java/rotationrush/Board.java` | Draws a `Sim` onto a panel. Reads state, never changes it. |
| `src/main/java/rotationrush/RotationRush.java` | Window, game loop, start and end screens. |
| `src/main/java/rotationrush/Scores.java` | The booth leaderboard, in a text file. |
| `src/test/java/rotationrush/SimTest.java` | Twelve tests, no test framework needed. |
| `tools/shot/rotationrush/Shot.java` | Renders the board to a PNG headlessly. |

The split is the point. Because `Sim` depends on nothing, the tests drive the
actual game rather than a stand-in for it, and a scoring rule can be asserted in
three lines. `Shot` exists for the same reason: the renderer can be checked, and
the screenshots in this README regenerated, without a window ever opening.

**The simulation advances to the next event, not by fixed ticks.** Each step
jumps to whichever happens soonest - an arrival, a spawn, a threat resolving, the
final horn - and handles it there. That is why one 30-second step scores
identically to 1,800 individual frames, which the tests assert. Had it ticked in
fixed slices, a slow frame could step straight over a threat and silently fail to
charge a life for it.

That design caught a genuine bug: the clock could jump past the final horn to a
threat resolving after it, so you could lose a life after time had expired. The
round's end is now an event in its own right.

## Original work

All names, art and presentation are original. The game uses no third-party game
assets, no Riot Games content and no GRID data. Everything on screen is drawn at
runtime with Java2D: there are no image files in the source.

## AI use and JetBrains tools

The code was written by an AI coding agent working under my direction, and
IntelliJ IDEA Community Edition's inspections were run over it headlessly.
[AI_SHOWCASE.md](AI_SHOWCASE.md) sets out what each of them did and what each one
caught, including the places the agent was wrong.

## Licence

MIT. See [LICENSE](LICENSE).
