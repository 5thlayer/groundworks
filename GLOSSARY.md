# Groundworks

A mod for mass placement and **Dismantle**: it plans what a click would lay or take up, shows the plan before the click, and carries it out. It works in a vanilla game with no other mod: vanilla is a **Consumer** like any other, built into Groundworks, and tags a pack developer can change set which vanilla blocks and items it reaches (ADR 0005). Mods such as Beltworks, and packs such as FactoryWorks, add **Consumers** of their own, so that everything on one screen places, previews and dismantles one way (ADR 0002). Adding them is the pack developer's choice. Groundworks doesn't depend on them to be useful.

## Language

### Parties

**Groundworks**:
This library. It owns the plan, the drawing, the hooks, **Rotate**, **Fast Replace**, the **Stretch** and the **Dismantle**, and nothing about any particular block. Formerly placementpreview, which only drew **Placement Plans** (ADR 0002).
_Avoid_: placementpreview (its old name), preview lib, the renderer, Groundwork

**Consumer**:
Whatever plans its items' placements through Groundworks and draws its own additions through its hooks. Vanilla is one, built into Groundworks: what its blocks do is vanilla's own, and tags set which blocks and items it reaches. Beltworks and the Pack are others, added by whoever builds the pack.
_Avoid_: client (collides with the game's client side), dependent, integration

### Plans

**Placement Plan**:
What a held item would do at an aimed spot: the blocks it would put down (each a position and a blockstate), the positions among them it replaces, the positions apart from them it clears, as an **Assembly** clears the grass from its empty positions, its **Companions**, and a **Refusal** or none. Placing executes a plan and the preview draws one, so both ask one rule. A refused plan still carries its blocks, because a refusal is drawn where they would have gone; no plan at all means nothing to draw.
_Avoid_: ghost, build plan, preview state, placement context (vanilla's own type, one input to a plan)

**Companion**:
A block a **Placement Plan**'s placed block puts down itself once it is placed: a door's upper half, a bed's head, a tall plant's top. The **Placement Preview** draws it with its plan, but nothing that lays a plan places it or charges for it. A **Vanilla Plan** names them from the placed state's own properties, and where a Companion's spot is taken, as a door's with no room above, refuses its block whole there rather than drawing nothing.
_Avoid_: other half, second part

**Refusal**:
Why a **Placement Plan**, or a **Dismantle**'s span, would not go through. Refusals are open: the library names only the **Vanilla** one and a span's "not the same kind", and each **Consumer** names its own. A plan refused for several reasons is told by one, in the same order for every click that lays: the player may not build there, whatever else refuses it; then the plan's own reason; then the items it lacks; then no room for what it hands back. A claim mod is asked last, on the click alone, before anything is laid.
_Avoid_: error, failure, rejection

**Vanilla Plan**:
The **Placement Plan** of an item that places as vanilla does, asked of the game rather than restated. It is drawn only for blocks a **Consumer** has **opted in**.
_Avoid_: default plan, generic plan

**Opt-in**:
A **Consumer**'s statement of which plain blocks get a **Vanilla Plan**. An item that plans its own placement needs none; it is always drawn. The library keeps no list of mods.
_Avoid_: whitelist, allowlist

### Drawing

**Placement Preview**:
What the player sees while holding a planning item and aiming at a spot: the plan's blocks drawn translucent, blue where they replace, red where the plan is refused. Always on, with no toggle. It changes nothing in the world.
_Avoid_: ghost (Factorio's ghost is an entity left for robots to build), hologram, blueprint preview

**Overlay**:
A **Consumer**'s addition drawn with a **Placement Plan**, given the plan and its tint: a pole's supply area, a splitter's belt surface.
_Avoid_: decoration, extra

**Takeover**:
A preview that replaces the **Placement Preview** for a frame, such as a **Dismantle**'s span, which Groundworks draws ahead of any **Consumer**'s. The first to draw wins; then no other Takeover draws and no plan is asked for.
_Avoid_: frame hook, override

**Marker**:
A **Consumer**'s drawing that shows whatever the aim, even while a **Takeover** draws, such as a belt stretch's stored start.
_Avoid_: always hook, indicator

**Outline**:
A red outline round given block positions, which Groundworks and **Consumers** use to mark what a **Takeover** would take up, such as a **Dismantle**'s span. The **Placement Preview** draws one in amber round each block a **Placement Plan** clears, in the shape of the block that goes.
_Avoid_: dismantle outline, highlight

### Rotating

**Rotate**:
One action on one key (`R` by default) that turns a quarter at a time. It **Rotates the Plan** when the main hand holds a rotatable item -- its plan is drawn and the block it places has a facing, an axis or a rotation, or it is a **Key** whose **Assembly** is drawn, or a sheet holding a **Blueprint** -- and otherwise, whether the main hand is empty or holds anything else, **Rotates in Place** the block under the crosshair. That is Factorio's rule for which target the key takes, and to the player it is one verb.
_Avoid_: rotate key, turn, wrench rotate

**Reverse Rotate**:
**Rotate** the other way (`Shift+R` by default), on both targets. A separate action rather than a modifier, so it can be rebound alone.
_Avoid_: counter-rotate, rotate back

**Rotate the Plan**:
**Rotate** on the held item: its next placement turns a quarter from the way the player looks, and the **Placement Preview** redraws with it. The turn is relative to the look, not a compass direction, because the player's camera turns. It stays with the held stack until the stack's last item is placed, or until a **Stretch**'s start takes it: the start stores the look turned by it and uses it up, as it uses up the height. With a start stored, it leaves the stretch alone and turns the held stack for the next start or placement. It applies only where a **Placement Preview** is drawn, so it never turns a placement the player cannot see: a press with nothing aimed, or one that would leave the drawn plan as it is, is refused with its reason and the stack keeps its turn. A press passes over a turn whose plan would be refused, unless the drawn plan is refused already. With a start stored, or with one a sneak-click at the aim would store, that check is skipped, since the turn is for that start. It turns the face the placement is made against as well as the look, when that face is a side, so a block that faces the face it is placed on turns too; a block that hangs on that face keeps hanging on it.
_Avoid_: rotate the preview (the preview only follows the plan), rotate the ghost, held rotate

**Rotate in Place**:
**Rotate** on a placed block, while the main hand holds nothing or an item that isn't rotatable: the block under the crosshair turns, and what turning means is the block's own -- a belt tile turns, a machine keeps its contents. A block that cannot take the turn is refused with its reason and nothing changes; there is no preview of it. It turns only blocks a **Consumer** has stated it turns, a statement separate from **Opt-in**: Beltworks states its own blocks, the Pack states every block.
_Avoid_: placed rotate, wrench rotate

### Replacing

**Fast Replace**:
A plain click with a block item on a placed block of a **Replace group** puts the held block in its place: one held item is charged however many blocks the replace spans, and what breaking the replaced block drops, with the correct tool and never silk touch, is handed back, the first of it into the slot the charge freed, or the click is refused with its reason when there is no room. A group's builder may name another hand-back. A sneak-click places beside instead, and takes any height **Raise** or **Lower** holds: a replace ignores the height and leaves it on the stack. A turn **Rotate** holds re-orients the replace; without one the new block keeps the replaced block's orientation. The **Placement Plan** names what it replaces and the **Placement Preview** draws that in the replace tint, and the click carries out the plan the preview showed. What becomes of the replaced block's contents is the block's own. A creative player is neither charged nor handed anything.
_Avoid_: upgrade, swap, replace click

**Replace group**:
A kind of block that a **Fast Replace** swaps for another block of the same kind, such as one tier of belt tile for another. A **Consumer** states each group, as it states its **Opt-in** and what it **Rotates in Place**; a block belongs to at most one, and a block is never replaced by itself unless the **Consumer** that states the group says it is. A replace may span several blocks, a splitter's two halves or a machine's footprint, and the **Consumer** says which, and what the new blocks are and what comes back. Vanilla's groups are block tags under `groundworks:replace_group/`, one group per tag, which a pack developer fills; Groundworks ships none.
_Avoid_: replace list, upgrade path

### Stretching

**Stretch**:
The blocks one drag of a held item lays, planned, charged, laid and refused whole. Its route passes through every **Anchor**, one **Leg** after another. It never changes height by itself: only **Raise** and **Lower** do. Its **Placement Preview** draws each block as it will stand once the whole stretch is laid, joined to its planned neighbours and to the world beside it. A block of the held item's own **Replace group** is no obstacle to it: a stretch replaces it in place, at the stretch's own height, drawn in the replace tint and handed back as a **Fast Replace** hands back what it replaces, and a start, anchor or end aimed at one lies in it rather than beside it, so a road is laid into the ground and Raised to lie on top. A plant the replace leaves with nothing to stand or hang on goes with it, dropping nothing, as a placement overwrites one in its way. A block that already is the held block stays as it stands, neither charged nor handed back. Outside any group, a block the held item adds to takes it as a player's placement would, charged one: a slab of its kind becomes a double slab. A group whose replace spans several blocks is always an obstacle; whether a group's replace does is its **Consumer**'s to say. Each replaced block keeps none of its orientation: the stretch's look sets it.
_Avoid_: run, zoop, drag (the gesture, not what it lays)

**Stretch Toggle**:
Each player's own switch for the **Stretch**, on one key (`N` by default), off until they press it and remembered as the game's own options are. On, a sneak-click with an item that stretches is the **Stretch**'s; off, it places the block as vanilla does, so a player sneaking at an edge never starts one. It covers everything that stretches, every **Consumer**'s items and **Columns** included. A **Stretch** already started pauses while it is off: neither drawn nor laid, it keeps its **Anchors** on the held stack and comes back when it is on again. It leaves the **Placement Preview**, **Rotate**, **Raise** and **Lower** as they are, and the sneak-clicks of the **Dismantle** and the **Sheet**.
_Avoid_: stretch mode, stretch key, disable stretch

**Anchor**:
A point of a **Stretch**'s route that the player fixed: its start, each point a sneak-click adds, and the aimed end. The aim picks only where it lies seen from above; its height is the stretch's height there, never the aimed block's. Only the start takes a height of its own, from **Raise** and **Lower**.
_Avoid_: corner (a block's shape, not a point of a route), waypoint, node

**Leg**:
The part of a **Stretch** from one **Anchor** to the next. It rises or falls by the height the player set right after its first anchor, however far past the player's reach, along its first direction, then runs level to the next anchor. Seen from above it is one straight line or two joined by one turn. What a rise is built of is the item's: slopes for a belt, a straight climb for a pipe.
_Avoid_: segment, section

**Column**:
A **Stretch** that goes only straight up or down from its start, with no **Leg**: a ladder up a wall, a chain down a shaft. It is drawn by clicking the start's own column seen from above, or anywhere for an item that stretches only as a column; the aim sets nothing else. Its length is the height **Raise** and **Lower** set after the start is stored, capped only by the world's build height, never by the player's reach. Every block is placed with the look stored with the start, turned by **Rotate**, as if clicked on the block before it, so a chain stands upright and a ladder faces off the wall. It has no anchors between its ends, so a sneak-click is refused, and it never joins level legs. Items in `groundworks:stretches_vertically` stretch as a column; an item also in `groundworks:stretches` draws legs when the end is aimed off the start's column.
_Avoid_: vertical leg, climb (what a pipe's rise is built of), shaft

**Raise** / **Lower**:
The two actions (`G` and `B` by default) that move the held item's next placement one block up or down, wherever a **Placement Preview** is drawn. The height is capped by the player's reach, in whole blocks, until a **Stretch**'s start is stored; from then on only by the world's build height. On a single placement it moves the block straight up or down from where it would go, and it stays with the held stack until the stack's last item is placed. Storing a **Stretch**'s start uses it up as the start's height. From then on they set the rise of the **Leg** being drawn, one net height per leg, which the next stored anchor freezes into it.
_Avoid_: height gesture (the pair's old working name), elevate, lift

**Detour**:
The way a **Leg** goes round an obstacle at its own height, flat, on the side of the leg the player stands on, and never far from the straight line. It leaves and meets the leg's **Anchors** the way the leg does, so the rise stays put and the next leg heads the same way; an obstacle right beside an anchor is not gone round. What is an obstacle is the item's to say; a leg that no detour clears is refused.
_Avoid_: pathfinding, reroute, go-around

### Footprints

**Footprint**:
A block that stands on several positions, placed and broken whole: one **Origin** and a **Part** at each of its other positions, set by its shape. One item places it, facing the player, or nothing when any of its positions is taken, and the **Placement Preview** draws it whole. Breaking any of its blocks breaks the **Origin** as the player would, so what the origin drops comes back once, and takes every part with it. **Rotate in Place** on any of its blocks turns it whole about its **Origin**, which keeps what it holds, or refuses with its reason when the turned shape doesn't fit. Groundworks has none of its own: a **Consumer** declares each, by its shape, and its machines stand on one.
_Avoid_: multiblock (an **Assembly**), machine (what a Consumer builds on a footprint)

**Origin**:
The block of a **Footprint** that every other is placed relative to: it holds the block entity and the facing, and is the Consumer's own block.
_Avoid_: anchor (a **Stretch**'s), controller, core, key (an **Assembly**'s)

**Part**:
A block of a **Footprint** other than its **Origin**. It is not drawn, holds nothing and is never placed alone; it answers for its origin, to a click, to a lookup of energy, fluid or items, and to a look at it.
_Avoid_: slave, dummy block

### Assemblies

**Assembly**:
A shape of real blocks, each its own item, placed in one step from its **Key** and then standing block by block: breaking one breaks only that block, and nothing remembers they were placed together. It rests on the aimed face, facing the player, with its other blocks taken from the inventory, all or none, free in creative, or nothing when any of its positions is taken, by a block or by an entity other than the placing player, whom the click lifts straight up out of the shape, or the Key would not stand on the shape laid round it, as a cactus won't beside a block, and the **Placement Preview** draws it whole, refused or not. A position may take any block of a tag, filled as uniformly as the inventory allows; one that already holds a block it takes keeps it, uncharged. A position may instead be one that stays empty, such as a portal's inside, refused when taken. A Key may have several Assemblies, such as a beacon's four pyramids, and the held stack keeps which one it places, chosen by **Next Choice**. The Key is placed last, so vanilla's own rules, such as a golem's, see the finished shape; its placement is asked beforehand of the world as the shape will stand, so a torch hangs on a wall the shape builds, and a door with a block of the shape over it refuses the whole. Should vanilla still refuse the Key once the rest is laid, for what the plan can't see, as a golem the shape spawns in its way, the click takes back what it laid, and only what is gone is paid for. **Rotate in Place** turns its blocks one by one, never the whole. Each is declared as data, by a **Consumer** or a pack: vanilla's beacon pyramid, conduit frame, nether portal frame and iron, snow and copper golems are Assemblies.
_Avoid_: multiblock, structure (vanilla's villages and templates), kit

**Key**:
The block of an **Assembly** it is placed from: the held item that places it is the Key's own, and the shape is set in the Key's frame. A block is a Key only where a **Consumer** has stated it one, as the vanilla Consumer does through a tag. Sneak-placing it places the Key alone, as vanilla would. It may be a block the shape uses at other positions too: a nether portal's frame is keyed by its obsidian, and is placed unlit.
_Avoid_: core (a Consumer's own name, such as the Void Well's), origin (a **Footprint**'s), controller

**Next Choice**:
One action on one key (`V` by default) that steps the held item's choice, and round; **Reverse Next Choice** (`Shift+V` by default) steps back. For a held **Key** it chooses the next **Assembly**, or the Key alone; the **Placement Preview** redraws with either, and a fresh stack starts on the Key's first Assembly, or on the Key alone when its declaration says so, as obsidian's does. For a blank sheet it chooses **Copy** or **Cut**; for a sheet holding a **Blueprint**, whether its air is skipped or pasted.
_Avoid_: Next Assembly (its old name), cycle size, next level

### Dismantling

**Dismantle**:
Taking up a span of one **Dismantle family** from a start to an end, both included, with a tool the start's family accepts, by default one in `groundworks:dismantles`: a sneak-click on a member stores the start on the held stack, and a click names the end. A sneak-click with a start stored queues the span to the clicked block and clears the start, or is refused and leaves the start where it is. A click on a member confirms the queued spans, and the span it ends if a start is stored, as one pass: each is planned again, and the pass goes through whole or not at all. A pass may take spans of several families, at most two spans, and takes a position two spans share once. A click on a block no family claims is never the Dismantle's, whatever is stored: it passes on to the tool's and the block's own use, with no message, and leaves the start and the queue as they are, so another mod's tool keeps its gesture on its own blocks (ADR 0010). A sneak-use in the air clears the start and the queue. A start whose block is gone, whose family no longer counts it the same start, or that is in another dimension, is no start. An end outside the start's family is refused as not the same kind. What the span takes goes to the inventory, and what doesn't fit drops at the player's feet; a creative player is handed nothing. While a start or a queued span is stored the preview outlines every queued span and the span to the aim, or only the starts when the pass would be refused; an aim outside every family draws the start alone.
_Avoid_: deconstruct, mass mine, unstretch

**Dismantle family**:
A kind of connected block that a **Dismantle** takes up as one span, with its own rule for which blocks a span follows between its two ends and what the span takes. A **Consumer** supplies each one: Beltworks' belt family follows one transport line and takes the tiles' wedges and items with them, and the Pack's pipe family takes the shortest joined path. Vanilla's families are block tags under `groundworks:dismantle_family/`, one family per tag, shipped as fences, walls, bars and rails: a span takes the shortest joined path through one tag's blocks, where two touching blocks are joined if the block's own sides say they connect, or simply by touching for a block with no sides to say, and only with the tool vanilla breaks every one of them with. Groundworks runs the gesture for every family alike, and a span never crosses from one family to another.
_Avoid_: dismantle group, connected type

### Blueprints

**Sheet**:
The item that holds at most one **Blueprint**: paper by default, or whatever item a pack names. A blank Sheet stacks and may hold a **Corner**; a stamped Sheet holds its Blueprint, is named Blueprint, glints, stands alone in its stack, and says on its tooltip whether it is a **Copy** or a **Cut** and what it holds, until it is blank again.
_Avoid_: template, redprint, paper (once stamped)

**Blueprint**:
A box of blocks the player captured from the world onto one **Sheet**, to paste elsewhere: each block with its full state, at its place in the box. A Sheet holds one Blueprint and stands alone in its stack, so a Blueprint is never split or merged. It is a **Copy** or a **Cut**. Pasting it is planned as an **Assembly** is, without a **Key**: it rests on the aimed face, drawn whole by the **Placement Preview**, laid all or none, refused whole when a position it places is taken, and remembered by nothing once laid. It keeps the orientation it was captured in; **Rotate the Plan** turns it and **Raise** and **Lower** move it. Air in the box is skipped by default, or, when the sheet is set to paste air, clears what stands there as the player would break it, handed back as a **Dismantle** hands back what it takes; a block there the player could not break refuses the paste. Whoever holds the sheet may paste it, in any dimension.
_Avoid_: template, schematic, structure (vanilla's), clipboard

**Copy**:
A **Blueprint** that leaves the world as it was. It holds its blocks' states but not what they hold: a pasted chest is empty, a pasted sign blank, a waterlogged block dry, and a fluid source or a block with no item of its own is pasted only in creative. Each paste is charged from the inventory, all or none, each block the item a player would pick it with, and free in creative; a block of it that cannot stand where it lands is left out, uncharged; the sheet keeps the Copy for the next paste, until a sneak-use in the air clears it.
_Avoid_: clone, duplicate

**Undo Paste**:
One action on one key (`U` by default) that takes back the last paste of the held sheet's **Copy**, up to ten pastes deep: it takes up only the blocks still standing as the paste laid them, leaves what was placed or changed since, and hands back what they drop as a **Dismantle** hands back what it takes; a creative player is handed nothing. What the paste cleared or replaced is not restored. It is refused whole, with its reason, in another dimension than the paste's or over a chunk not loaded, and has no preview. A **Cut** has no undo, neither of its capture nor of its paste; clearing a Copy clears its history.
_Avoid_: undo (alone, too wide: nothing else in Groundworks is undone), revert

**Cut**:
A **Blueprint** that takes its blocks out of the world onto the sheet, silently, with everything they hold: a chest moves with its contents. What stood outside the box on them falls or breaks as vanilla says. It is pasted once, uncharged, and the sheet is blank again; a block of it that cannot stand where it lands drops as an item at the player's feet, with what it held; it is never cleared, and its sheet survives fire and lava and never despawns.
_Avoid_: move, cut-paste

**Corner**:
One of the two blocks that bound a **Selection**, both included. A sneak-click with a blank sheet stores the first; a sneak-use in the air clears it, and one in another dimension is no Corner. Not an **Anchor**, which is a point of a **Stretch**'s route.
_Avoid_: bound, endpoint, anchor

**Selection**:
The box between two **Corners** that a blank sheet captures as a **Blueprint**, capped in size by the server. The capture leaves out, with a message, what it cannot take whole: a block standing partly outside the box, as a door half in it, and for a **Cut**, a block the player could not break; and it leaves out, silently, blocks a pack denies Blueprints, such as bedrock. Entities are never captured.
_Avoid_: region, area, volume
