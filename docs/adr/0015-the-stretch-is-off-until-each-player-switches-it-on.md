# The Stretch is off until each player switches it on

A sneak-click with an item that stretches stored a **Stretch**'s start, always. In vanilla, sneaking while placing is how a player keeps from falling off the edge they build from, and a player reported that starting a stretch with that combination is annoying. Nothing in the game could switch it off: a pack could take items out of `groundworks:stretches`, but not one player for themselves, and not the items a **Consumer** stretches in code, such as belts and pipes.

**Decision.** A **Stretch Toggle**, one key per player, `N` by default, switches the Stretch on and off. It is off until the player presses it, and the player's own computer remembers it across worlds and servers. On, the gesture is what it was. Off, no click is the Stretch's, whichever Consumer's item is held. A stretch already started pauses, as one stored in another dimension does: its start and anchors stay on the stack and come back with the toggle.

ADR 0005 rejected shipping features switched off, because Groundworks alone would do nothing until someone wrote data. That holds for what a pack developer sets. Here the player switches one feature on with one key, and every other feature works from the start.

## Considered Options

- **The toggle on by default.** Rejected: every player would meet the clash with vanilla's sneak before learning there is a key against it.
- **A key held to start a stretch, instead of sneaking.** Rejected: the maintainer wants a toggle. It would have freed sneak even while stretching, at the price of a new gesture for every player.
- **A server setting.** Rejected: what a sneak-click should mean is each player's own habit, not the world's.
- **Only vanilla's items.** Rejected: a player sneaks at an edge with a belt or a pipe in hand too, and one sneak-click would mean two things.
- **Switching off clears the stretch.** Rejected: a player may switch off to sneak across a gap with the same blocks, then finish the line.

## Consequences

- It is a breaking change for players: after the update nothing stretches, belts and pipes included, until they press the key. The changelog says so.
- A Consumer's text that teaches the sneak-click, such as Beltworks' belt tooltips, has to name the toggle first.
- While the toggle is on, a sneak at an edge still starts a stretch. The start's outline shows it before the click.
- The click is decided on the server and the preview on the client, so the server has to know each player's toggle, and takes it as off until told.
