// SPDX-FileCopyrightText: 2026 5thlayer
// SPDX-License-Identifier: MIT

package io.github._5thlayer.groundworks;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.ticks.BlackholeTickAccess;
import net.minecraft.world.ticks.LevelTickAccess;
import net.minecraft.world.ticks.ScheduledTick;
import net.minecraft.world.ticks.TickPriority;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import org.jspecify.annotations.Nullable;

/**
 * The Stretch: the blocks one drag of a held item lays, planned, charged, laid and refused whole.
 * The {@link LegBuilder}s are registered here, and Groundworks runs the gesture for every
 * stretch-able item alike.
 *
 * <p>A sneak-click with no start stored stores the start where the aim would place, at the held
 * height, and the look turned by the held turn, using both up. A sneak-click with a start stored
 * adds an anchor where the stretch would end, freezing the height into the leg ending there; a
 * refused stretch stores nothing, and an anchor at the same spot as the last is ignored. A click
 * lays the stretch. An item that stretches as a {@link Column} draws one instead of legs, as
 * {@link Column#drawn} has it, its length the height held since the start, and a sneak-click while
 * one is drawn is refused. A sneak-use in the air clears it. Laying and clearing reset the height, and
 * leave a turn pressed since the start for the next one. A click with nothing stored passes on, so
 * the item keeps its own placement. A stretch stored in another dimension is no stretch.
 *
 * <p>All of it is each player's to switch, off until they do ({@link StretchToggle}, ADR 0015). For
 * a player who has it off no click is the Stretch's, and a stretch stored on the stack is paused.
 *
 * <p>The aim picks only where an anchor lies seen from above; the stretch's height there is the
 * start's and each leg's rise before it (ADR 0004). The route is {@link StretchRoute}'s, and each
 * leg is its builder's, gone round what the builder refuses at a position by a {@link Detours
 * detour} when one clears it.
 *
 * <p>Laying charges one held item per placed block, nothing in creative, and hands back what
 * breaking each replaced block drops, as a {@link FastReplace} does, into the slot the charge freed
 * first, as its {@link Charge} has it. A stretch the inventory can't pay for, or has no room to
 * take back from, is refused whole. The drops are rolled on the server, so the preview draws a
 * stretch accepted for room. A plant that stood on a replaced block and breaks with it drops
 * nothing.
 */
public final class Stretches {

    static final String STARTED = "message.groundworks.stretch_started";
    static final String COLUMN_STARTED = "message.groundworks.column_started";
    static final String ANCHORED = "message.groundworks.stretch_anchored";
    static final String CLEARED = "message.groundworks.stretch_cleared";

    private static final List<LegBuilder> BUILDERS = new CopyOnWriteArrayList<>();

    /** The stretch stored on the held stack, in any dimension, drawn or paused. */
    private static final HeldValue<StoredStretch> STRETCH = new HeldValue<>(() -> Groundworks.STRETCH.get(), null);

    private Stretches() {
    }

    /**
     * Adds a builder. An item's legs are built by the first registered builder that claims it.
     *
     * <p>Called at mod construction, on both sides, since the preview asks on the client and the
     * click on the server. Mods are constructed in parallel, so this may be called from several
     * threads at once. The {@linkplain VanillaConsumer vanilla Consumer}'s builder alone is
     * registered after every mod is constructed, so it is asked after every Consumer mod's.
     */
    public static void register(LegBuilder builder) {
        BUILDERS.add(builder);
    }

    /**
     * The builder of this item's legs or {@linkplain Column Columns}, or {@code null} if none claims
     * it, and so it doesn't stretch.
     */
    public static @Nullable LegBuilder builderOf(Item item) {
        for (LegBuilder builder : BUILDERS) {
            if (builder.claims(item) || builder.claimsColumn(item)) {
                return builder;
            }
        }
        return null;
    }

    /** Whether this item stretches only as a {@link Column}, never in legs, so its start heads up or down. */
    public static boolean stretchesOnlyAsColumn(Item item) {
        LegBuilder builder = builderOf(item);
        return builder != null && builder.claimsColumn(item) && !builder.claims(item);
    }

    /**
     * The stretch stored on the stack, or {@code null} when none is, or it is in another dimension.
     * Whether its holder is drawing it, or has it paused, is {@link #drawnBy}'s to say.
     */
    public static @Nullable StoredStretch storedOn(Level level, ItemStack stack) {
        StoredStretch stored = STRETCH.get(stack);
        return stored != null && stored.dimension().equals(level.dimension()) ? stored : null;
    }

    /**
     * The stretch this player is drawing with the held stack: the one {@linkplain #storedOn stored
     * on it}, or {@code null} when none is, or while the player has the Stretch {@linkplain
     * StretchToggle off}, which pauses it.
     */
    public static @Nullable StoredStretch drawnBy(Level level, @Nullable Player player, ItemStack stack) {
        return StretchToggle.isOn(player) ? storedOn(level, stack) : null;
    }

    /**
     * Where a sneak-click at this hit would store the start, at the height held, or {@code null}
     * when it wouldn't: the player has the Stretch off or isn't sneaking, the stack doesn't stretch,
     * or a stretch is already being drawn with it. Such a click places nothing, so it has no plan, and the
     * preview draws the start instead, with the look it would store.
     */
    public static @Nullable BlockPos startAt(Level level, Player player, ItemStack stack, BlockHitResult hit) {
        StoredStretch started = startedAt(level, player, stack, hit);
        return started == null ? null : started.start();
    }

    /**
     * The stretch a sneak-click at this hit would store, its start and its look turned by the held
     * stack's {@linkplain Rotate#turnOf(ItemStack) turn}, or {@code null} when it wouldn't, as
     * {@link #startAt} has it.
     */
    public static @Nullable StoredStretch startedAt(Level level, Player player, ItemStack stack, BlockHitResult hit) {
        if (!StretchToggle.isOn(player) || !player.isShiftKeyDown() || builderOf(stack.getItem()) == null
                || storedOn(level, stack) != null) {
            return null;
        }
        return new StretchState(null, Raise.heightOf(player, stack), Rotate.turnOf(stack))
                .started(level.dimension(), spotOf(level, player, stack, hit), player.getDirection())
                .stored();
    }

    private static StretchState stateOf(Level level, Player player, ItemStack stack) {
        return new StretchState(drawnBy(level, player, stack), Raise.heightOf(player, stack), Rotate.turnOf(stack));
    }

    /**
     * What a click with the held stack at this hit would lay, or {@code null} when no stretch is
     * being drawn with it. Safe on either side, reading the world without touching it.
     */
    static @Nullable PlacementPlan planFor(Level level, @Nullable Player player, ItemStack stack, BlockHitResult hit) {
        Laying laying = laying(level, player, stack, hit);
        if (laying == null) {
            return null;
        }
        return builderOf(stack.getItem()).reshapesAgainstNeighbours() ? reshaped(level, laying.plan()) : laying.plan();
    }

    /**
     * The plan with each block reshaped against its neighbours, as the game reshapes a block when
     * one goes down beside it: the planned block where the stretch lays one, the world elsewhere.
     * Neighbours are read as planned, not as reshaped, as each is when the next goes down; a
     * Companion is a neighbour as planned, and is reshaped as a block is.
     */
    private static PlacementPlan reshaped(Level level, PlacementPlan plan) {
        Map<BlockPos, BlockState> planned = new LinkedHashMap<>();
        for (PlacementPlan.Placed placed : plan.blocks()) {
            planned.put(placed.pos(), placed.state());
        }
        for (PlacementPlan.Placed companion : plan.companions()) {
            planned.put(companion.pos(), companion.state());
        }
        return new PlacementPlan(reshaped(level, plan.blocks(), planned), plan.replaces(), plan.clears(),
                reshaped(level, plan.companions(), planned), plan.refusal());
    }

    private static List<PlacementPlan.Placed> reshaped(Level level, List<PlacementPlan.Placed> placing,
                                                       Map<BlockPos, BlockState> planned) {
        List<PlacementPlan.Placed> blocks = new ArrayList<>();
        for (PlacementPlan.Placed placed : placing) {
            BlockState state = placed.state();
            for (Direction direction : Direction.values()) {
                BlockPos beside = placed.pos().relative(direction);
                BlockState neighbour = planned.getOrDefault(beside, level.getBlockState(beside));
                state = state.updateShape(level, NO_TICKS, placed.pos(), direction, beside, neighbour, level.getRandom());
            }
            blocks.add(new PlacementPlan.Placed(placed.pos(), state));
        }
        return blocks;
    }

    /** Where a reshape in the preview schedules its ticks: nowhere, since the preview changes nothing. */
    private static final ScheduledTickAccess NO_TICKS = new ScheduledTickAccess() {
        @Override
        public <T> ScheduledTick<T> createTick(BlockPos pos, T type, int delay, TickPriority priority) {
            return new ScheduledTick<>(type, pos, 0, priority, 0);
        }

        @Override
        public <T> ScheduledTick<T> createTick(BlockPos pos, T type, int delay) {
            return new ScheduledTick<>(type, pos, 0, 0);
        }

        @Override
        public LevelTickAccess<Block> getBlockTicks() {
            return BlackholeTickAccess.emptyLevelList();
        }

        @Override
        public LevelTickAccess<Fluid> getFluidTicks() {
            return BlackholeTickAccess.emptyLevelList();
        }
    };

    /** The refusals a laying makes for a stretch. */
    private static final Laying.Reasons REASONS = new Laying.Reasons(Refusal.Stretch.MAY_NOT_BUILD,
            Refusal.Stretch.NOT_ENOUGH_ITEMS, Refusal.Stretch.NO_ROOM_TO_RETURN);

    private static @Nullable Laying laying(Level level, @Nullable Player player, ItemStack stack, BlockHitResult hit) {
        Item item = stack.getItem();
        LegBuilder builder = builderOf(item);
        StoredStretch stored = drawnBy(level, player, stack);
        // A stretch is drawn only by a player, so there is one from here on.
        if (builder == null || stored == null) {
            return null;
        }
        Column column = columnOf(level, player, stack, builder, stored, hit);
        if (column != null) {
            return charged(level, player, item, builder.buildColumn(level, item, column));
        }
        List<BlockPos> ends = new ArrayList<>(stored.anchorPositions());
        List<Integer> rises = new ArrayList<>(stored.anchors().stream().map(StoredStretch.Anchor::rise).toList());
        ends.add(spotOf(level, player, stack, hit));
        rises.add(Raise.heightOf(player, stack).blocks());
        Refusal refusal = null;
        boolean reachesEnd = true;
        List<List<Leg.Column>> route = StretchRoute.legs(stored.start(), stored.look(), ends);
        if (route == null) {
            // Behind the look, the stretch is drawn refused up to its last anchor, or at its start alone.
            refusal = Refusal.Stretch.BEHIND_THE_LOOK;
            reachesEnd = false;
            ends.removeLast();
            rises.removeLast();
            route = ends.isEmpty() ? null : StretchRoute.legs(stored.start(), stored.look(), ends);
            if (route == null) {
                route = List.of(List.of(new Leg.Column(stored.start().getX(), stored.start().getZ(), stored.look())));
                rises = List.of(0);
            }
        }

        List<PlacementPlan> legs = new ArrayList<>();
        for (Leg leg : Leg.ofStretch(stored.start(), route, rises, reachesEnd)) {
            legs.add(Detours.plan(leg, player.blockPosition(),
                    detour -> builder.build(level, item, detour)));
        }
        return charged(level, player, item, merged(legs, refusal));
    }

    /**
     * The stretch's plan from its legs' plans, in their order: a position an earlier leg takes, its
     * first anchor, becomes what a later leg makes of it, a block, replacing there where the later
     * leg's does, or a clear; refused for {@code refusal}, or else for the first leg's refusal. Each
     * leg's Companions are the stretch's, but where a block or a clear takes their position.
     */
    static PlacementPlan merged(List<PlacementPlan> legs, @Nullable Refusal refusal) {
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        Map<BlockPos, BlockState> companions = new LinkedHashMap<>();
        Set<BlockPos> replaces = new LinkedHashSet<>();
        Set<BlockPos> clears = new LinkedHashSet<>();
        Refusal first = refusal;
        for (PlacementPlan leg : legs) {
            for (BlockPos pos : leg.clears()) {
                blocks.remove(pos);
                replaces.remove(pos);
                clears.add(pos);
            }
            for (PlacementPlan.Placed placed : leg.blocks()) {
                blocks.put(placed.pos(), placed.state());
                clears.remove(placed.pos());
                if (leg.replaces().contains(placed.pos())) {
                    replaces.add(placed.pos());
                } else {
                    replaces.remove(placed.pos());
                }
            }
            for (PlacementPlan.Placed companion : leg.companions()) {
                companions.put(companion.pos(), companion.state());
            }
            if (first == null) {
                first = leg.refusal();
            }
        }
        companions.keySet().removeAll(blocks.keySet());
        companions.keySet().removeAll(clears);
        return new PlacementPlan(placed(blocks), List.copyOf(replaces), List.copyOf(clears), placed(companions), first);
    }

    private static List<PlacementPlan.Placed> placed(Map<BlockPos, BlockState> states) {
        return states.entrySet().stream()
                .map(entry -> new PlacementPlan.Placed(entry.getKey(), entry.getValue()))
                .toList();
    }

    /**
     * The Column a click at this hit would lay, or {@code null} when the stretch draws legs: its
     * start, the held height as its length, and the start's look (ADR 0006).
     */
    private static @Nullable Column columnOf(Level level, Player player, ItemStack stack,
            LegBuilder builder, StoredStretch stored, BlockHitResult hit) {
        if (!builder.claimsColumn(stack.getItem()) || !Column.drawn(builder.claims(stack.getItem()),
                stored.anchors().isEmpty(), stored.start(), spotOf(level, player, stack, hit))) {
            return null;
        }
        return new Column(stored.start(), Raise.heightOf(player, stack).blocks(), stored.look());
    }

    /** The stretch's plan, charged one held item for each block, refused in the laying's order. */
    private static Laying charged(Level level, @Nullable Player player, Item item, PlacementPlan plan) {
        Set<BlockPos> positions = new LinkedHashSet<>();
        plan.blocks().forEach(placed -> positions.add(placed.pos()));
        // What breaking each replaced block drops, rolled on the server alone, so the preview draws the stretch accepted for room.
        List<ItemStack> returned = new ArrayList<>();
        for (BlockPos pos : plan.replaces()) {
            returned.addAll(FastReplace.drops(level, player, pos, level.getBlockState(pos)));
        }
        return Laying.of(level, player, plan, Charge.of(player, item, positions.size(), returned), REASONS);
    }

    /**
     * Where a placement at this hit would go with no height: the aimed block if it is replaceable,
     * or one the stretch {@linkplain FastReplace#stretchesThrough goes through}, the spot across the
     * hit face otherwise, as vanilla has it. The context's own position is moved by the held stack's
     * height, which in a stretch is a leg's rise, so it is not asked.
     */
    private static BlockPos spotOf(Level level, @Nullable Player player, ItemStack stack, BlockHitResult hit) {
        BlockPlaceContext context = new BlockPlaceContext(level, player, InteractionHand.MAIN_HAND, stack, hit);
        return context.replacingClickedOnBlock() || FastReplace.stretchesThrough(stack, level.getBlockState(hit.getBlockPos()))
                ? hit.getBlockPos()
                : hit.getBlockPos().relative(hit.getDirection());
    }

    /** What a click on a block does, by whether it sneaks and whether a stretch is being drawn. */
    enum Click {
        START,
        ANCHOR,
        LAY,
        PASS;

        static Click of(boolean sneaking, boolean stored) {
            if (sneaking) {
                return stored ? ANCHOR : START;
            }
            return stored ? LAY : PASS;
        }
    }

    /**
     * Whether a click on a block with this stack is the Stretch's: by a player who has it on, with
     * the main hand, a stack that stretches, and a sneak, storing a start or an anchor, or a stretch being drawn.
     */
    static boolean takesClick(Level level, @Nullable Player player, InteractionHand hand, ItemStack stack) {
        return StretchToggle.isOn(player) && hand == InteractionHand.MAIN_HAND && builderOf(stack.getItem()) != null
                && Click.of(player.isShiftKeyDown(), storedOn(level, stack) != null) != Click.PASS;
    }

    /**
     * A click on a block with the main hand, or PASS where the Stretch has nothing to say and the
     * click goes on as it would. The main hand only, since that is the hand the preview draws.
     */
    static InteractionResult useOn(Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        Level level = player.level();
        if (!takesClick(level, player, hand, held)) {
            return InteractionResult.PASS;
        }
        StretchState state = stateOf(level, player, held);
        Click click = Click.of(player.isShiftKeyDown(), state.stored() != null);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        switch (click) {
            case START -> {
                store(held, state.started(level.dimension(), spotOf(level, player, held, hit), player.getDirection()));
                Laying.tell(player, Component.translatable(stretchesOnlyAsColumn(held.getItem()) ? COLUMN_STARTED : STARTED));
            }
            case ANCHOR -> {
                if (columnOf(level, player, held, builderOf(held.getItem()), state.stored(), hit) != null) {
                    Laying.tell(player, message(held, Refusal.Stretch.NO_ANCHOR_IN_A_COLUMN));
                    break;
                }
                StretchState anchored = state.anchored(spotOf(level, player, held, hit));
                if (anchored == state) {
                    break;
                }
                PlacementPlan plan = laying(level, player, held, hit).plan();
                if (plan.isRefused()) {
                    Laying.tell(player, message(held, plan.refusal()));
                } else {
                    store(held, anchored);
                    Laying.tell(player, Component.translatable(ANCHORED));
                }
            }
            default -> {
                Laying laying = laying(level, player, held, hit);
                laying.carryOut(level, player, refusal -> message(held, refusal),
                        () -> lay(laying, level, held, player, state.reset()));
            }
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * A use in the air: a sneak clears the stretch being drawn, and its height with it, but not the
     * turn. A paused stretch is left alone.
     */
    static InteractionResult use(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!StretchToggle.isOn(player) || hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown()
                || builderOf(held.getItem()) == null || STRETCH.get(held) == null) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide()) {
            store(held, stateOf(player.level(), player, held).reset());
            Laying.tell(player, Component.translatable(CLEARED));
        }
        return InteractionResult.SUCCESS;
    }

    /** What the player is told of a refusal: Groundworks' own, or the builder's, at a position or not. */
    static Component message(ItemStack held, Refusal refusal) {
        Refusal reason = Laying.reason(refusal);
        if (!(reason instanceof Refusal.Stretch stretch)) {
            return builderOf(held.getItem()).message(reason);
        }
        return switch (stretch) {
            case BEHIND_THE_LOOK -> Component.translatable("message.groundworks.stretch_behind_the_look");
            case NOT_ENOUGH_ITEMS -> Component.translatable("message.groundworks.stretch_not_enough_items",
                    held.getHoverName());
            case NO_ROOM_TO_RETURN -> Component.translatable("message.groundworks.stretch_no_room_to_return");
            case MAY_NOT_BUILD -> Component.translatable("message.groundworks.stretch_may_not_build");
            case NO_ANCHOR_IN_A_COLUMN -> Component.translatable("message.groundworks.stretch_no_anchor_in_a_column");
        };
    }

    // The state is reset before the charge, which may take the held stack's last item, and each
    // block laid is told it was placed with a copy of the stack as it stood before the charge.
    private static void lay(Laying laying, Level level, ItemStack held, Player player, StretchState reset) {
        store(held, reset);
        ItemStack placedWith = held.copyWithCount(1);
        // A plant breaking with a replaced block touches it: standing on it, or hanging on it, as cocoa does.
        Set<BlockPos> touching = new HashSet<>();
        Set<BlockPos> above = new HashSet<>();
        for (BlockPos pos : laying.plan().replaces()) {
            above.add(pos.above());
            for (Direction direction : Direction.values()) {
                touching.add(pos.relative(direction));
            }
        }
        Silenced previous = silenced;
        silenced = new Silenced(level, touching);
        try {
            laying.lay(level, player, placedWith);
        } finally {
            silenced = previous;
        }
        // A plant that breaks only on its next tick, as sugar cane does, is cleared now, and each piece of it above.
        for (BlockPos pos : above) {
            for (BlockPos at = pos; isPlant(level.getBlockState(at)) && !level.getBlockState(at).canSurvive(level, at); at = at.above()) {
                level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    /**
     * Whether a block is a plant a stretch clears from the blocks it replaces: vegetation, a block
     * a placement overwrites, such as a snow layer, sugar cane, a cactus, bamboo, or cocoa.
     */
    private static boolean isPlant(BlockState state) {
        Block block = state.getBlock();
        return block instanceof VegetationBlock || block instanceof SugarCaneBlock || block instanceof CactusBlock
                || block instanceof BambooStalkBlock || block instanceof CocoaBlock || !state.isAir() && state.canBeReplaced();
    }

    /** Where plants break with no drop while a stretch is laid: on and beside the blocks it replaces, in its level. */
    private record Silenced(Level level, Set<BlockPos> positions) {
    }

    /** The stretch being laid, on the server thread, or {@code null}. */
    private static @Nullable Silenced silenced;

    /**
     * Cancels the drops of a {@linkplain #isPlant plant} that a stretch being laid breaks by
     * replacing the block it stood or hung on, so it goes with no drop left on the road, as a placement
     * overwrites a plant in its way. Whether it can still stand is the plant's own to say, as it
     * breaks.
     */
    static void onBlockDrops(BlockDropsEvent event) {
        Silenced laid = silenced;
        if (laid != null && laid.level() == event.getLevel() && laid.positions().contains(event.getPos())
                && isPlant(event.getState())) {
            event.setCanceled(true);
        }
    }

    private static void store(ItemStack stack, StretchState state) {
        STRETCH.set(stack, state.stored());
        Raise.HEIGHT.set(stack, state.height());
        Rotate.TURN.set(stack, state.turn());
    }
}
