// SPDX-FileCopyrightText: 2026 5thlayer
// SPDX-License-Identifier: MIT

package io.github._5thlayer.groundworks.gametest;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import io.github._5thlayer.groundworks.Groundworks;
import io.github._5thlayer.groundworks.Height;
import io.github._5thlayer.groundworks.PlacementPlan;
import io.github._5thlayer.groundworks.Placements;
import io.github._5thlayer.groundworks.QuarterTurn;
import io.github._5thlayer.groundworks.Raise;
import io.github._5thlayer.groundworks.Refusal;
import io.github._5thlayer.groundworks.Rotate;
import io.github._5thlayer.groundworks.StoredStretch;
import io.github._5thlayer.groundworks.StretchToggle;
import io.github._5thlayer.groundworks.Stretches;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Stretch on the tests' own stretch-able item, whose legs are a {@linkplain LineOfArrows line
 * of arrows} and whose rise climbs straight up in place. Every click goes through the server
 * player's own {@code useItemOn} and {@code useItem}, so through the events Groundworks answers,
 * and every press through {@link Raise#press} or {@link Rotate#press}, as the keys' payloads do.
 * The preview's markers are checked by hand, but for the start a sneak-click would store, whose
 * look the marker draws.
 *
 * <p>Each stretch starts on the floor at {@link #START}, looking east, and so lays from one block
 * above it, and each end is aimed at the floor's top.
 */
final class StretchTests {

    private static final BlockPos START = new BlockPos(1, 0, 2);

    private StretchTests() {
    }

    static void register(GroundworksGameTests.Registrar tests) {
        tests.test("a_flat_stretch_lays_exactly_the_preview_s_plan_and_charges_one_item_per_block", 20,
                StretchTests::flat);
        tests.test("raise_twice_after_the_start_climbs_2_right_after_it_then_runs_level", 20,
                StretchTests::climbAfterTheStart);
        tests.test("a_start_stored_at_3_starts_the_stretch_3_up_in_mid_air", 20, StretchTests::startInMidAir);
        tests.test("a_second_leg_starts_level_after_its_anchor_and_its_own_lower_descends_right_after_it", 20,
                StretchTests::secondLeg);
        tests.test("an_end_aimed_at_a_wall_at_the_stretch_s_height_is_refused_and_nothing_is_laid_or_charged", 20,
                StretchTests::intoAWall);
        tests.test("a_block_on_the_line_is_detoured_on_the_player_s_side_as_the_preview_drew", 20,
                StretchTests::detour);
        tests.test("a_stretch_blocked_across_the_band_is_refused_whole_at_the_first_obstacle", 20,
                StretchTests::blockedAcrossTheBand);
        tests.test("an_end_behind_the_look_is_refused", 20, StretchTests::behindTheLook);
        tests.test("not_enough_items_refuses_the_stretch_whole", 20, StretchTests::notEnoughItems);
        tests.test("an_adventure_mode_player_s_stretch_is_refused_whole", 20, StretchTests::adventureMode);
        tests.test("a_stretch_reaching_a_position_the_player_may_not_interact_with_is_refused_whole", 20,
                StretchTests::mayNotInteract);
        tests.test("a_stretch_over_a_claimed_position_is_refused_whole_on_the_click", 20, StretchTests::claimed);
        tests.test("a_replaced_block_is_returned_to_the_inventory", 20, StretchTests::returned);
        tests.test("a_leg_plan_s_clears_are_emptied_as_the_stretch_is_laid", 20, StretchTests::clearsAreEmptied);
        tests.test("no_room_to_return_refuses_the_stretch_whole", 20, StretchTests::noRoomToReturn);
        tests.test("a_stretch_that_empties_the_held_stack_hands_back_into_the_held_slot", 20,
                StretchTests::returnedIntoTheFreedSlot);
        tests.test("a_stretch_charges_the_held_stack_before_another_of_the_same_item", 20,
                StretchTests::chargedFromTheHeldStackFirst);
        tests.test("a_stretch_whose_only_room_to_return_is_the_slot_it_empties_is_laid", 20,
                StretchTests::onlyRoomIsTheFreedSlot);
        tests.test("a_replaced_block_merges_into_a_stack_of_its_own_before_an_empty_slot", 20,
                StretchTests::returnedOntoItsOwnStack);
        tests.test("laying_resets_the_stored_stretch_and_the_height", 20, StretchTests::layingResets);
        tests.test("clearing_resets_the_stored_stretch_and_the_height_and_keeps_the_turn", 20, StretchTests::clearingResets);
        tests.test("with_no_stretch_stored_a_click_places_one_block_as_planned", 20, StretchTests::single);
        tests.test("rotate_then_a_sneak_click_stores_a_start_looking_a_quarter_clockwise_and_uses_up_the_turn", 20,
                StretchTests::rotatedStart);
        tests.test("reverse_rotate_then_a_sneak_click_stores_a_start_looking_a_quarter_back", 20,
                StretchTests::reverseRotatedStart);
        tests.test("rotate_with_a_start_stored_leaves_the_stretch_alone_and_turns_the_next_start", 20,
                StretchTests::rotateWithAStartStored);
    }

    /** The start drawn before the sneak-click, the start it stores, and the stretch laid, all run south. */
    private static void rotatedStart(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, 16);
        // Sneaking, as the sneak-click that stores the start will: the press turns that start.
        player.setShiftKeyDown(true);
        Rotate.press(player, onTop(helper, START), false);
        StoredStretch drawn = Stretches.startedAt(player.level(), player, player.getMainHandItem(), onTop(helper, START));
        player.setShiftKeyDown(false);
        if (drawn == null || drawn.look() != Direction.SOUTH) {
            helper.fail("the start drawn before the sneak-click was " + drawn + ", not looking south");
        }
        start(helper, player);
        expectStartLooking(helper, player, Direction.SOUTH);
        expectTurn(helper, player, QuarterTurn.NONE);
        List<BlockPos> laid = layAsPlanned(helper, player, new BlockPos(1, 0, 5));
        expectLaid(helper, laid, List.of(new BlockPos(1, 1, 2), new BlockPos(1, 1, 3), new BlockPos(1, 1, 4),
                new BlockPos(1, 1, 5)));
        helper.succeed();
    }

    private static void reverseRotatedStart(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, 16);
        BlockPos start = new BlockPos(1, 0, 5);
        player.setShiftKeyDown(true);
        Rotate.press(player, onTop(helper, start), true);
        player.setShiftKeyDown(false);
        click(helper, player, start, true);
        expectStartLooking(helper, player, Direction.NORTH);
        expectTurn(helper, player, QuarterTurn.NONE);
        helper.succeed();
    }

    /** A press after the start turns only the held stack: the laid stretch runs east, the next start south. */
    private static void rotateWithAStartStored(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, 16);
        start(helper, player);
        BlockPos end = new BlockPos(5, 0, 2);
        PlacementPlan before = plan(helper, player, end);
        Rotate.press(player, null, false);
        expectStartLooking(helper, player, Direction.EAST);
        PlacementPlan after = plan(helper, player, end);
        if (after == null || !after.equals(before)) {
            helper.fail("the press changed the plan from " + before + " to " + after, end);
        }
        expectTurn(helper, player, QuarterTurn.of(1));
        List<BlockPos> laid = layAsPlanned(helper, player, end);
        expectLaid(helper, laid, line(1, 5, 1, 2));
        expectTurn(helper, player, QuarterTurn.of(1));
        click(helper, player, new BlockPos(7, 0, 2), true);
        expectStartLooking(helper, player, Direction.SOUTH);
        expectTurn(helper, player, QuarterTurn.NONE);
        helper.succeed();
    }

    private static void flat(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, 16);
        start(helper, player);
        BlockPos end = new BlockPos(5, 0, 2);
        List<BlockPos> laid = layAsPlanned(helper, player, end);
        expectLaid(helper, laid, line(1, 5, 1, 2));
        expectHeld(helper, player, 11);
        helper.succeed();
    }

    private static void climbAfterTheStart(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, 16);
        start(helper, player);
        press(player, 2);
        List<BlockPos> laid = layAsPlanned(helper, player, new BlockPos(5, 0, 2));
        List<BlockPos> expected = new ArrayList<>(List.of(new BlockPos(1, 1, 2), new BlockPos(1, 2, 2)));
        expected.addAll(line(1, 5, 3, 2));
        expectLaid(helper, laid, expected);
        expectHeld(helper, player, 9);
        helper.succeed();
    }

    private static void startInMidAir(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, 16);
        press(player, 3);
        start(helper, player);
        if (!Raise.heightOf(player, player.getMainHandItem()).equals(Height.NONE)) {
            helper.fail("storing the start left the height at " + Raise.heightOf(player, player.getMainHandItem()));
        }
        List<BlockPos> laid = layAsPlanned(helper, player, new BlockPos(4, 0, 2));
        expectLaid(helper, laid, line(1, 4, 4, 2));
        helper.succeed();
    }

    /** Raise 2 on the first leg, an anchor, then Lower 1 on the second, which turns south at the anchor. */
    private static void secondLeg(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, 32);
        start(helper, player);
        press(player, 2);
        click(helper, player, new BlockPos(4, 0, 2), true);
        StoredStretch stored = player.getMainHandItem().get(Groundworks.STRETCH.get());
        if (stored == null || !stored.anchorPositions().equals(List.of(helper.absolutePos(new BlockPos(4, 3, 2))))
                || !Raise.heightOf(player, player.getMainHandItem()).equals(Height.NONE)) {
            helper.fail("the anchor stored " + stored + " at height " + Raise.heightOf(player, player.getMainHandItem()));
        }
        press(player, -1);
        List<BlockPos> laid = layAsPlanned(helper, player, new BlockPos(4, 0, 5));
        List<BlockPos> expected = new ArrayList<>(List.of(new BlockPos(1, 1, 2), new BlockPos(1, 2, 2)));
        expected.addAll(line(1, 4, 3, 2));
        expected.add(new BlockPos(4, 2, 2));
        for (int z = 3; z <= 5; z++) {
            expected.add(new BlockPos(4, 2, z));
        }
        expectLaid(helper, laid, expected);
        helper.succeed();
    }

    private static void intoAWall(GameTestHelper helper) {
        BlockPos wall = new BlockPos(5, 1, 2);
        helper.setBlock(wall, Blocks.STONE);
        helper.setBlock(wall.above(), Blocks.STONE);
        ListeningPlayer player = holding(helper, 16);
        start(helper, player);
        // Aimed at the wall's top, which picks the wall's column; the stretch's height there is the wall's lower block.
        BlockPos top = wall.above();
        PlacementPlan plan = plan(helper, player, top);
        if (plan == null || !(plan.refusal() instanceof Refusal.At at) || !at.pos().equals(helper.absolutePos(wall))) {
            helper.fail("the plan was " + plan + ", not refused at the wall", wall);
        }
        click(helper, player, top, true);
        click(helper, player, top, false);
        expectNothingLaidOrCharged(helper, player, 16, line(1, 4, 1, 2));
        if (!player.getMainHandItem().get(Groundworks.STRETCH.get()).anchors().isEmpty()) {
            helper.fail("a refused sneak-click stored an anchor");
        }
        if (!player.heard.equals(List.of("message.groundworks.stretch_started", "message.groundworks.gametest_blocked",
                "message.groundworks.gametest_blocked"))) {
            helper.fail("the player was told " + player.heard);
        }
        helper.succeed();
    }

    /** The player stands north of the line, at the platform's corner, so the detour goes north. */
    private static void detour(GameTestHelper helper) {
        BlockPos stone = new BlockPos(3, 1, 2);
        helper.setBlock(stone, Blocks.STONE);
        ListeningPlayer player = holding(helper, 16);
        start(helper, player);
        List<BlockPos> laid = layAsPlanned(helper, player, new BlockPos(5, 0, 2));
        expectLaid(helper, laid, List.of(new BlockPos(1, 1, 2), new BlockPos(2, 1, 2), new BlockPos(2, 1, 1),
                new BlockPos(3, 1, 1), new BlockPos(4, 1, 1), new BlockPos(4, 1, 2), new BlockPos(5, 1, 2)));
        if (!helper.getBlockState(stone).is(Blocks.STONE)) {
            helper.fail("the detour replaced the stone with " + helper.getBlockState(stone), stone);
        }
        expectHeld(helper, player, 9);
        helper.succeed();
    }

    /** A wall across the line, as far to either side as a detour may stray. */
    private static void blockedAcrossTheBand(GameTestHelper helper) {
        for (int z = 1; z <= 7; z++) {
            helper.setBlock(new BlockPos(4, 1, z), Blocks.STONE);
        }
        ListeningPlayer player = holding(helper, 16);
        click(helper, player, new BlockPos(1, 0, 4), true);
        BlockPos end = new BlockPos(6, 0, 4);
        PlacementPlan plan = plan(helper, player, end);
        Refusal wall = new Refusal.At(LineOfArrows.Blocked.BLOCKED, helper.absolutePos(new BlockPos(4, 1, 4)));
        if (plan == null || !wall.equals(plan.refusal())) {
            helper.fail("the plan was " + plan + ", not refused at the wall on the line", end);
        }
        click(helper, player, end, false);
        expectNothingLaidOrCharged(helper, player, 16, List.of());
        expectLaid(helper, List.of(), List.of());
        helper.succeed();
    }

    private static void behindTheLook(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, 16);
        BlockPos start = new BlockPos(4, 0, 2);
        click(helper, player, start, true);
        BlockPos behind = new BlockPos(2, 0, 2);
        expectRefused(helper, player, behind, Refusal.Stretch.BEHIND_THE_LOOK);
        click(helper, player, behind, false);
        expectNothingLaidOrCharged(helper, player, 16, line(2, 4, 1, 2));
        helper.succeed();
    }

    private static void notEnoughItems(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, 4);
        start(helper, player);
        BlockPos end = new BlockPos(5, 0, 2);
        expectRefused(helper, player, end, Refusal.Stretch.NOT_ENOUGH_ITEMS);
        click(helper, player, end, false);
        expectNothingLaidOrCharged(helper, player, 4, line(1, 5, 1, 2));
        helper.succeed();
    }

    private static void adventureMode(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, 16);
        start(helper, player);
        player.setGameMode(GameType.ADVENTURE);
        BlockPos end = new BlockPos(5, 0, 2);
        expectRefused(helper, player, end, Refusal.Stretch.MAY_NOT_BUILD);
        click(helper, player, end, false);
        expectNothingLaidOrCharged(helper, player, 16, line(1, 5, 1, 2));
        helper.succeed();
    }

    /**
     * The world border is drawn in just short of the end, so the stretch's last block lies where the
     * player may not interact. The border is the whole level's, so it is put back before the test returns.
     */
    private static void mayNotInteract(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, 16);
        start(helper, player);
        BlockPos end = new BlockPos(5, 0, 2);
        WorldBorder border = helper.getLevel().getWorldBorder();
        double centerX = border.getCenterX();
        double centerZ = border.getCenterZ();
        double size = border.getSize();
        BlockPos last = helper.absolutePos(new BlockPos(5, 1, 2));
        BlockPos before = helper.absolutePos(new BlockPos(4, 1, 2));
        try {
            // A border 100 wide whose near edge falls between the last block and the one before it.
            border.setCenter((last.getX() + before.getX() + 1) / 2.0 + (before.getX() < last.getX() ? -50 : 50),
                    last.getZ() + 0.5);
            border.setSize(100);
            expectRefused(helper, player, end, Refusal.Stretch.MAY_NOT_BUILD);
            click(helper, player, end, false);
        } finally {
            border.setCenter(centerX, centerZ);
            border.setSize(size);
        }
        expectNothingLaidOrCharged(helper, player, 16, line(1, 5, 1, 2));
        helper.succeed();
    }

    /**
     * A claim mod cancels the place event at one position on the line. The preview fires no event,
     * so it draws the stretch accepted; the click asks each position and lays nothing.
     */
    private static void claimed(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, 16);
        start(helper, player);
        BlockPos end = new BlockPos(5, 0, 2);
        BlockPos claimed = helper.absolutePos(new BlockPos(3, 1, 2));
        RotateInPlaceTests.CLAIMED.add(claimed);
        try {
            PlacementPlan plan = plan(helper, player, end);
            if (plan == null || plan.isRefused()) {
                helper.fail("the plan was " + plan + ", not drawn accepted", end);
            }
            click(helper, player, end, false);
        } finally {
            RotateInPlaceTests.CLAIMED.remove(claimed);
        }
        expectNothingLaidOrCharged(helper, player, 16, line(1, 5, 1, 2));
        if (!player.heard.getLast().equals("message.groundworks.stretch_may_not_build")) {
            helper.fail("the player was told " + player.heard);
        }
        helper.succeed();
    }

    private static void returned(GameTestHelper helper) {
        BlockPos replaced = new BlockPos(3, 1, 2);
        helper.setBlock(replaced, LineOfArrows.REPLACED);
        ListeningPlayer player = holding(helper, 16);
        start(helper, player);
        List<BlockPos> laid = layAsPlanned(helper, player, new BlockPos(5, 0, 2));
        expectLaid(helper, laid, line(1, 5, 1, 2));
        expectHeld(helper, player, 11);
        if (!player.getInventory().hasAnyMatching(stack -> stack.is(Items.LIGHT_BLUE_GLAZED_TERRACOTTA))) {
            helper.fail("the replaced block was not returned", replaced);
        }
        helper.succeed();
    }

    private static void clearsAreEmptied(GameTestHelper helper) {
        BlockPos cleared = new BlockPos(3, 2, 2);
        helper.setBlock(cleared, LineOfArrows.CLEARED);
        ListeningPlayer player = holding(helper, 16);
        start(helper, player);
        PlacementPlan plan = plan(helper, player, new BlockPos(5, 0, 2));
        if (plan == null || !plan.clears().equals(List.of(helper.absolutePos(cleared)))) {
            helper.fail("the plan clears " + (plan == null ? null : plan.clears()) + ", expected the glass", cleared);
        }
        List<BlockPos> laid = layAsPlanned(helper, player, new BlockPos(5, 0, 2));
        expectLaid(helper, laid, line(1, 5, 1, 2));
        helper.assertBlockPresent(Blocks.AIR, cleared);
        expectHeld(helper, player, 11);
        helper.succeed();
    }

    private static void noRoomToReturn(GameTestHelper helper) {
        BlockPos replaced = new BlockPos(3, 1, 2);
        helper.setBlock(replaced, LineOfArrows.REPLACED);
        ListeningPlayer player = holding(helper, 16);
        var inventory = player.getInventory().getNonEquipmentItems();
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (inventory.get(slot).isEmpty()) {
                inventory.set(slot, new ItemStack(Items.DIRT, 64));
            }
        }
        start(helper, player);
        BlockPos end = new BlockPos(5, 0, 2);
        expectRefused(helper, player, end, Refusal.Stretch.NO_ROOM_TO_RETURN);
        click(helper, player, end, false);
        expectNothingLaidOrCharged(helper, player, 16, List.of(new BlockPos(1, 1, 2), new BlockPos(2, 1, 2)));
        if (!helper.getBlockState(replaced).is(LineOfArrows.REPLACED)) {
            helper.fail("the refused stretch replaced the light blue terracotta with " + helper.getBlockState(replaced), replaced);
        }
        helper.succeed();
    }

    /** Five arrows held in hotbar slot 3, slot 0 empty: the stretch of five takes them all. */
    private static void returnedIntoTheFreedSlot(GameTestHelper helper) {
        BlockPos replaced = new BlockPos(3, 1, 2);
        helper.setBlock(replaced, LineOfArrows.REPLACED);
        ListeningPlayer player = holdingIn(helper, 3, 5);
        start(helper, player);
        expectLaid(helper, layAsPlanned(helper, player, new BlockPos(5, 0, 2)), line(1, 5, 1, 2));
        expectSlot(helper, player, 3, Items.LIGHT_BLUE_GLAZED_TERRACOTTA, 1);
        expectSlot(helper, player, 0, Items.AIR, 0);
        helper.succeed();
    }

    /** Five arrows held in slot 3 and five more in slot 1: the held five pay, and slot 3 takes the return. */
    private static void chargedFromTheHeldStackFirst(GameTestHelper helper) {
        BlockPos replaced = new BlockPos(3, 1, 2);
        helper.setBlock(replaced, LineOfArrows.REPLACED);
        ListeningPlayer player = holdingIn(helper, 3, 5);
        player.getInventory().setItem(1, new ItemStack(GroundworksGameTests.STRETCHES_ARROWS.get(), 5));
        start(helper, player);
        expectLaid(helper, layAsPlanned(helper, player, new BlockPos(5, 0, 2)), line(1, 5, 1, 2));
        expectSlot(helper, player, 1, GroundworksGameTests.STRETCHES_ARROWS.get(), 5);
        expectSlot(helper, player, 3, Items.LIGHT_BLUE_GLAZED_TERRACOTTA, 1);
        helper.succeed();
    }

    /** Every other slot full of dirt: the slot the stretch empties is the only room for what it replaces. */
    private static void onlyRoomIsTheFreedSlot(GameTestHelper helper) {
        BlockPos replaced = new BlockPos(3, 1, 2);
        helper.setBlock(replaced, LineOfArrows.REPLACED);
        ListeningPlayer player = holdingIn(helper, 3, 5);
        var inventory = player.getInventory().getNonEquipmentItems();
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (inventory.get(slot).isEmpty()) {
                inventory.set(slot, new ItemStack(Items.DIRT, 64));
            }
        }
        start(helper, player);
        expectLaid(helper, layAsPlanned(helper, player, new BlockPos(5, 0, 2)), line(1, 5, 1, 2));
        expectSlot(helper, player, 3, Items.LIGHT_BLUE_GLAZED_TERRACOTTA, 1);
        helper.succeed();
    }

    /** The held stack keeps items, so what comes back joins the light blue terracotta in slot 6, not empty slot 0. */
    private static void returnedOntoItsOwnStack(GameTestHelper helper) {
        BlockPos replaced = new BlockPos(3, 1, 2);
        helper.setBlock(replaced, LineOfArrows.REPLACED);
        ListeningPlayer player = holdingIn(helper, 3, 16);
        player.getInventory().setItem(6, new ItemStack(Items.LIGHT_BLUE_GLAZED_TERRACOTTA, 10));
        start(helper, player);
        expectLaid(helper, layAsPlanned(helper, player, new BlockPos(5, 0, 2)), line(1, 5, 1, 2));
        expectSlot(helper, player, 6, Items.LIGHT_BLUE_GLAZED_TERRACOTTA, 11);
        expectSlot(helper, player, 0, Items.AIR, 0);
        helper.succeed();
    }

    private static void expectSlot(GameTestHelper helper, ListeningPlayer player, int slot, Item item, int count) {
        ItemStack there = player.getInventory().getItem(slot);
        if (!there.is(item) || there.getCount() != count) {
            helper.fail("slot " + slot + " holds " + there + ", expected " + count + " " + item);
        }
    }

    private static void layingResets(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, 16);
        start(helper, player);
        click(helper, player, new BlockPos(3, 0, 2), true);
        press(player, 1);
        click(helper, player, new BlockPos(3, 0, 5), false);
        expectReset(helper, player);
        helper.succeed();
    }

    /** A turn pressed with the start stored is left for the next start. */
    private static void clearingResets(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, 16);
        start(helper, player);
        press(player, 1);
        Rotate.press(player, null, false);
        player.setShiftKeyDown(true);
        player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
        expectReset(helper, player);
        expectTurn(helper, player, QuarterTurn.of(1));
        if (!player.heard.getLast().equals("message.groundworks.stretch_cleared")) {
            helper.fail("the player was told " + player.heard);
        }
        helper.succeed();
    }

    /** The item places as any block item does until a start is stored, and its block still names vanilla's item. */
    private static void single(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, 16);
        BlockPos floor = new BlockPos(4, 0, 4);
        PlacementPlan plan = plan(helper, player, floor);
        click(helper, player, floor, false);
        BlockPos placed = helper.absolutePos(floor.above());
        if (plan == null || !plan.blocks().equals(List.of(new PlacementPlan.Placed(placed, LineOfArrows.pointing(Direction.EAST))))
                || !helper.getBlockState(floor.above()).equals(LineOfArrows.pointing(Direction.EAST))) {
            helper.fail("the plan was " + plan + ", the click placed " + helper.getBlockState(floor.above()), floor.above());
        }
        expectHeld(helper, player, 15);
        if (LineOfArrows.ARROW.asItem() != Items.MAGENTA_GLAZED_TERRACOTTA) {
            helper.fail("magenta glazed terracotta names " + LineOfArrows.ARROW.asItem() + " as their item");
        }
        helper.succeed();
    }

    /**
     * Lays the stretch to an end aimed at {@code floor}'s top and answers where the plan asked first
     * put arrows, failing unless the click laid exactly that. The positions are absolute, since
     * {@code GameTestHelper#relativePos} turns even an unrotated test half round.
     */
    private static List<BlockPos> layAsPlanned(GameTestHelper helper, ListeningPlayer player, BlockPos floor) {
        PlacementPlan plan = plan(helper, player, floor);
        if (plan == null || plan.isRefused()) {
            helper.fail("the plan was " + plan, floor);
        }
        click(helper, player, floor, false);
        List<BlockPos> laid = new ArrayList<>();
        for (PlacementPlan.Placed placed : plan.blocks()) {
            BlockState there = helper.getLevel().getBlockState(placed.pos());
            if (!there.equals(placed.state())) {
                helper.fail("the plan put " + placed.state() + " at " + placed.pos() + ", the click laid " + there);
            }
            laid.add(placed.pos());
        }
        return laid;
    }

    private static void expectLaid(GameTestHelper helper, List<BlockPos> laid, List<BlockPos> expected) {
        Set<BlockPos> wanted = new LinkedHashSet<>(expected.stream().map(helper::absolutePos).toList());
        if (!new LinkedHashSet<>(laid).equals(wanted) || laid.size() != wanted.size()) {
            helper.fail("the stretch laid " + laid + ", expected " + wanted);
        }
        for (int x = 0; x < 9; x++) {
            for (int y = 1; y < 5; y++) {
                for (int z = 0; z < 9; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (helper.getBlockState(pos).is(LineOfArrows.ARROW) && !wanted.contains(helper.absolutePos(pos))) {
                        helper.fail("a arrow was laid outside the plan", pos);
                    }
                }
            }
        }
    }

    private static void expectRefused(GameTestHelper helper, ListeningPlayer player, BlockPos floor, Refusal refusal) {
        PlacementPlan plan = plan(helper, player, floor);
        if (plan == null || plan.refusal() != refusal) {
            helper.fail("the plan was " + plan + ", not refused " + refusal, floor);
        }
    }

    private static void expectNothingLaidOrCharged(GameTestHelper helper, ListeningPlayer player, int held,
                                                   List<BlockPos> unlaid) {
        for (BlockPos pos : unlaid) {
            if (helper.getBlockState(pos).is(LineOfArrows.ARROW)) {
                helper.fail("a refused stretch laid a arrow", pos);
            }
        }
        expectHeld(helper, player, held);
        if (!player.getMainHandItem().has(Groundworks.STRETCH.get())) {
            helper.fail("a refused stretch dropped the stretch being drawn");
        }
    }

    private static void expectHeld(GameTestHelper helper, ListeningPlayer player, int held) {
        int count = player.getMainHandItem().getCount();
        if (count != held) {
            helper.fail("the player holds " + count + ", expected " + held);
        }
    }

    private static void expectStartLooking(GameTestHelper helper, ListeningPlayer player, Direction look) {
        StoredStretch stored = player.getMainHandItem().get(Groundworks.STRETCH.get());
        if (stored == null || stored.look() != look) {
            helper.fail("the stretch stored is " + stored + ", not looking " + look);
        }
    }

    private static void expectTurn(GameTestHelper helper, ListeningPlayer player, QuarterTurn turn) {
        QuarterTurn held = Rotate.turnOf(player.getMainHandItem());
        if (!held.equals(turn)) {
            helper.fail("the stack is turned " + held + ", expected " + turn);
        }
    }

    private static void expectReset(GameTestHelper helper, ListeningPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.has(Groundworks.STRETCH.get()) || stack.has(Groundworks.HEIGHT.get())) {
            helper.fail("the stack kept " + stack.getComponentsPatch());
        }
    }

    /** Arrows from {@code fromX} to {@code toX} at height {@code y}, in row {@code z}. */
    private static List<BlockPos> line(int fromX, int toX, int y, int z) {
        List<BlockPos> line = new ArrayList<>();
        for (int x = fromX; x <= toX; x++) {
            line.add(new BlockPos(x, y, z));
        }
        return line;
    }

    private static void start(GameTestHelper helper, ListeningPlayer player) {
        click(helper, player, START, true);
    }

    private static @Nullable PlacementPlan plan(GameTestHelper helper, ListeningPlayer player, BlockPos pos) {
        return Placements.planFor(player.level(), player, InteractionHand.MAIN_HAND, player.getMainHandItem(), onTop(helper, pos));
    }

    private static void click(GameTestHelper helper, ListeningPlayer player, BlockPos pos, boolean sneaking) {
        player.setShiftKeyDown(sneaking);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                onTop(helper, pos));
        player.setShiftKeyDown(false);
    }

    /** Presses Raise {@code height} times, or Lower as many times if it is negative. */
    private static void press(ListeningPlayer player, int height) {
        for (int press = 0; press < Math.abs(height); press++) {
            Raise.press(player, height < 0);
        }
    }

    private static ListeningPlayer holding(GameTestHelper helper, int count) {
        return holdingIn(helper, 0, count);
    }

    private static ListeningPlayer holdingIn(GameTestHelper helper, int hotbarSlot, int count) {
        ListeningPlayer player = new ListeningPlayer(helper, new BlockPos(0, 1, 0));
        StretchToggle.set(player, true);
        player.getInventory().setSelectedSlot(hotbarSlot);
        player.setYRot(Direction.EAST.toYRot());
        player.setYHeadRot(Direction.EAST.toYRot());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GroundworksGameTests.STRETCHES_ARROWS.get(), count));
        return player;
    }

    private static BlockHitResult onTop(GameTestHelper helper, BlockPos pos) {
        BlockPos absolute = helper.absolutePos(pos);
        return new BlockHitResult(Vec3.atCenterOf(absolute).relative(Direction.UP, 0.5), Direction.UP, absolute, false);
    }
}
