// SPDX-FileCopyrightText: 2026 5thlayer
// SPDX-License-Identifier: MIT

package io.github._5thlayer.groundworks.gametest;

import io.github._5thlayer.groundworks.Groundworks;
import io.github._5thlayer.groundworks.Height;
import io.github._5thlayer.groundworks.PlacementPlan;
import io.github._5thlayer.groundworks.Placements;
import io.github._5thlayer.groundworks.Raise;
import io.github._5thlayer.groundworks.StoredStretch;
import io.github._5thlayer.groundworks.StretchToggle;
import io.github._5thlayer.groundworks.Stretches;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Stretch Toggle (ADR 0015): what a click does while a player has the Stretch off, as every
 * player has it until they press the key, and that a stretch already started pauses. Every click
 * goes through the server player's own {@code useItemOn} and {@code useItem}.
 */
final class StretchToggleTests {

    private static final int HELD = 16;
    /** The floor block each start is aimed at, so a block goes at {@code START.above()}. */
    private static final BlockPos START = new BlockPos(1, 0, 2);

    private StretchToggleTests() {
    }

    static void register(GroundworksGameTests.Registrar tests) {
        tests.test("stretch_toggle_never_pressed_a_sneak_click_places_the_block", 20,
                helper -> neverPressed(helper, Items.OAK_SLAB, Blocks.OAK_SLAB));
        tests.test("stretch_toggle_never_pressed_a_sneak_click_places_one_ladder", 20, helper -> {
            helper.setBlock(START.above().east(), Blocks.STONE);
            neverPressed(helper, Items.LADDER, Blocks.LADDER);
        });
        tests.test("stretch_toggle_never_pressed_a_sneak_click_places_a_consumer_s_item", 20,
                helper -> neverPressed(helper, GroundworksGameTests.STRETCHES_ARROWS.get(), LineOfArrows.ARROW));
        tests.test("stretch_toggle_never_pressed_the_plan_of_a_sneak_click_is_the_block_it_places", 20,
                StretchToggleTests::plannedAsPlaced);
        tests.test("stretch_toggle_on_a_sneak_click_stores_a_start_and_a_click_lays_the_line", 20,
                StretchToggleTests::on);
        tests.test("stretch_toggle_off_pauses_a_stretch_which_lays_through_its_anchors_once_on_again", 20,
                StretchToggleTests::paused);
        tests.test("stretch_toggle_off_a_click_with_a_paused_stretch_fast_replaces", 20,
                StretchToggleTests::pausedFastReplaces);
        tests.test("stretch_toggle_off_raise_with_a_paused_stretch_stops_at_the_player_s_reach", 20,
                StretchToggleTests::pausedRaise);
        tests.test("stretch_toggle_of_one_player_leaves_another_s_alone", 20, StretchToggleTests::anotherPlayer);
        tests.test("stretch_toggle_off_a_sneak_click_still_starts_a_dismantle", 20, StretchToggleTests::dismantle);
        tests.test("stretch_toggle_off_a_sneak_click_still_stores_a_sheet_s_corner", 20, StretchToggleTests::sheet);
    }

    private static void neverPressed(GameTestHelper helper, ItemLike item, Block block) {
        ListeningPlayer player = holding(helper, item);
        click(helper, player, START, true);
        helper.assertBlockPresent(block, START.above());
        expectHeld(helper, player, HELD - 1);
        if (player.getMainHandItem().has(Groundworks.STRETCH.get())) {
            helper.fail("the sneak-click stored a stretch's start");
        }
        helper.succeed();
    }

    /** No start is drawn for the sneak-click, and the plan drawn instead is the block it places. */
    private static void plannedAsPlaced(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, Items.OAK_STAIRS);
        player.setShiftKeyDown(true);
        if (Stretches.startedAt(player.level(), player, player.getMainHandItem(), onTop(helper, START)) != null) {
            helper.fail("a start is drawn for a sneak-click that stores none");
        }
        PlacementPlan plan = Placements.planFor(player.level(), player, InteractionHand.MAIN_HAND,
                player.getMainHandItem(), onTop(helper, START));
        BlockPos spot = START.above();
        if (plan == null || plan.isRefused() || plan.blocks().size() != 1
                || !plan.blocks().getFirst().pos().equals(helper.absolutePos(spot))) {
            helper.fail("the plan was " + plan + ", not one block", spot);
        }
        click(helper, player, START, true);
        helper.assertValueEqual(helper.getBlockState(spot), plan.blocks().getFirst().state(), "the block placed");
        helper.succeed();
    }

    private static void on(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, GroundworksGameTests.STRETCHES_ARROWS.get());
        StretchToggle.set(player, true);
        click(helper, player, START, true);
        helper.assertBlockPresent(Blocks.AIR, START.above());
        expectHeld(helper, player, HELD);
        click(helper, player, START.east(3), false);
        expectArrows(helper, START.above(), START.above().east(), START.above().east(2), START.above().east(3));
        expectHeld(helper, player, HELD - 4);
        helper.succeed();
    }

    /**
     * Started east and anchored, then switched off: a click and a sneak-click each place one block,
     * and a sneak-use in the air clears nothing. On again, the next click lays the line from the old
     * start, round the anchor's corner, to its aim.
     */
    private static void paused(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, GroundworksGameTests.STRETCHES_ARROWS.get());
        StretchToggle.set(player, true);
        click(helper, player, START, true);
        click(helper, player, START.east(2), true);
        StoredStretch stored = player.getMainHandItem().get(Groundworks.STRETCH.get());
        helper.assertValueEqual(stored.anchors().size(), 1, "anchors stored");

        StretchToggle.set(player, false);
        BlockPos plain = new BlockPos(1, 0, 5);
        BlockPos sneaked = new BlockPos(1, 0, 6);
        click(helper, player, plain, false);
        click(helper, player, sneaked, true);
        expectArrows(helper, plain.above(), sneaked.above());
        helper.assertBlockPresent(Blocks.AIR, START.above());
        expectHeld(helper, player, HELD - 2);
        player.setShiftKeyDown(true);
        player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
        helper.assertValueEqual(player.getMainHandItem().get(Groundworks.STRETCH.get()), stored, "the paused stretch");

        StretchToggle.set(player, true);
        BlockPos anchor = START.above().east(2);
        click(helper, player, START.east(2).south(2), false);
        expectArrows(helper, START.above(), START.above().east(), anchor, anchor.south(), anchor.south(2));
        expectHeld(helper, player, HELD - 2 - 5);
        helper.succeed();
    }

    /** The held item's block, magenta glazed terracotta, is in one Replace group with the pink it is aimed at. */
    private static void pausedFastReplaces(GameTestHelper helper) {
        BlockPos aimed = new BlockPos(2, 1, 4);
        helper.setBlock(aimed, Blocks.PINK_GLAZED_TERRACOTTA);
        ListeningPlayer player = holding(helper, GroundworksGameTests.STRETCHES_ARROWS.get());
        StretchToggle.set(player, true);
        click(helper, player, START, true);
        StretchToggle.set(player, false);
        click(helper, player, aimed, false);
        expectArrows(helper, aimed);
        helper.assertBlockPresent(Blocks.AIR, aimed.above());
        expectHeld(helper, player, HELD - 1);
        helper.succeed();
    }

    private static void pausedRaise(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, GroundworksGameTests.STRETCHES_ARROWS.get());
        StretchToggle.set(player, true);
        click(helper, player, START, true);
        StretchToggle.set(player, false);
        int reach = Raise.capOf(player);
        for (int press = 0; press <= reach; press++) {
            Raise.press(player, false);
        }
        helper.assertValueEqual(Raise.heightOf(player, player.getMainHandItem()), new Height(reach), "the height held");
        helper.assertTrue(player.heard.contains("message.groundworks.height_at_reach"), "told the reach stops it");
        helper.succeed();
    }

    private static void anotherPlayer(GameTestHelper helper) {
        ListeningPlayer stretching = holding(helper, Items.OAK_SLAB);
        ListeningPlayer sneaking = holding(helper, Items.OAK_SLAB);
        StretchToggle.set(stretching, true);
        click(helper, sneaking, START, true);
        helper.assertBlockPresent(Blocks.OAK_SLAB, START.above());
        StretchToggle.set(sneaking, false);
        click(helper, stretching, START.south(2), true);
        helper.assertBlockPresent(Blocks.AIR, START.south(2).above());
        helper.assertTrue(stretching.getMainHandItem().has(Groundworks.STRETCH.get()), "a start stored");
        helper.succeed();
    }

    private static void dismantle(GameTestHelper helper) {
        BlockPos member = START.above();
        helper.setBlock(member, RowOfTerracotta.MEMBER);
        ListeningPlayer player = holding(helper, GroundworksGameTests.DISMANTLES.get());
        click(helper, player, member, true);
        helper.assertTrue(player.getMainHandItem().has(Groundworks.DISMANTLE_START.get()), "a dismantle's start stored");
        helper.succeed();
    }

    private static void sheet(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, Items.PAPER);
        click(helper, player, START, true);
        helper.assertTrue(player.getMainHandItem().has(Groundworks.BLUEPRINT_CORNER.get()), "a Corner stored");
        helper.succeed();
    }

    private static void expectArrows(GameTestHelper helper, BlockPos... arrows) {
        for (BlockPos arrow : arrows) {
            helper.assertBlockPresent(LineOfArrows.ARROW, arrow);
        }
    }

    private static void expectHeld(GameTestHelper helper, ListeningPlayer player, int held) {
        helper.assertValueEqual(player.getMainHandItem().getCount(), held, "items held");
    }

    private static void click(GameTestHelper helper, ListeningPlayer player, BlockPos pos, boolean sneaking) {
        player.setShiftKeyDown(sneaking);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                onTop(helper, pos));
        player.setShiftKeyDown(false);
    }

    private static ListeningPlayer holding(GameTestHelper helper, ItemLike item) {
        ListeningPlayer player = new ListeningPlayer(helper, new BlockPos(0, 1, 0));
        player.setYRot(Direction.EAST.toYRot());
        player.setYHeadRot(Direction.EAST.toYRot());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, HELD));
        return player;
    }

    private static BlockHitResult onTop(GameTestHelper helper, BlockPos pos) {
        BlockPos absolute = helper.absolutePos(pos);
        return new BlockHitResult(Vec3.atCenterOf(absolute).relative(Direction.UP, 0.5), Direction.UP, absolute, false);
    }
}
