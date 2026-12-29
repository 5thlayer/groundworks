# The Stretch has a key of its own

A sneak-click with an item that stretches stored a **Stretch**'s start or an **Anchor**, and a sneak-use in the air cleared it. In vanilla, sneaking while placing is how a player keeps from falling off the edge they build from, and a player reported that starting a stretch with that combination is annoying. Nothing in the game could switch it off, for vanilla's items or for those a **Consumer** stretches in code, such as belts and pipes.

**Decision.** The Stretch has one key, `N` by default. A press at a block stores the start, a press with a start stored adds an Anchor, and a press in the air clears the stretch. A click lays it, sneaking or not. With no start stored no click is the Stretch's, so a sneak-click places a block as vanilla does. It holds for everything that stretches, every Consumer's items and **Columns** included.

The key works as **Raise** and **Lower** do: a press acts on the held stack where the player aims, the server decides it, and there is no mode to remember.

## Considered Options

- **A toggle, off by default, that gives the sneak-click to the Stretch while it is on.** Built and tried in the game first, then rejected. It is a mode to remember, and while it is on a sneak at an edge still starts a stretch. It also needed a saved setting, a state for each player on the server, and a rule for a stretch half drawn when it is switched off.
- **A key held while clicking.** Rejected: `N` is awkward to hold while walking.
- **A server setting.** Rejected: what a sneak-click should mean is each player's own habit, not the world's.
- **Only vanilla's items.** Rejected: a player sneaks at an edge with a belt or a pipe in hand too.
- **A sneak-click that places one block while a stretch is being drawn.** Rejected: the preview would swap between the stretch and one block as the player sneaks. A press in the air clears the stretch first.

## Consequences

- It is a breaking change for players: a sneak-click no longer starts a stretch. The changelog says so.
- A Consumer's text that teaches the sneak-click, such as Beltworks' belt tooltips, has to name the key, and its game tests start a stretch through `Stretches.press`.
- Nothing marks the start before the press. The **Placement Preview** already draws the held block at the aim, which is the start's spot but at a block of its **Replace group**, and the start is outlined once stored.
- The game reports a block out of reach as a miss, as it does the sky. The client looks up to 16 blocks away before it calls a press one in the air, so an end aimed a little too far is refused rather than clearing the stretch, and one can still be cleared underground, with no sky to aim at.
- It supersedes the sneak-click in ADR 0004, ADR 0006 and ADR 0012: where they say a sneak-click stores a start or an Anchor, a press of this key does.
- **Rotate** checks every turn against the drawn plan until a start is stored (ADR 0012), since nothing says beforehand that a start is meant. A log lying on the ground looks the same whichever way it is turned, so its start can't be turned by Rotate, only by where the player looks.
- The sneak-clicks of the **Dismantle** and the **Sheet** stay: neither is held to place blocks at an edge.
