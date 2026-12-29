// SPDX-FileCopyrightText: 2026 5thlayer
// SPDX-License-Identifier: MIT

package io.github._5thlayer.groundworks.gametest;

import io.github._5thlayer.groundworks.Groundworks;
import io.github._5thlayer.groundworks.PlacementPlan;
import io.github._5thlayer.groundworks.Placements;
import io.github._5thlayer.groundworks.StoredStretch;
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
 * The Stretch's own key (ADR 0015): its presses start, anchor and clear a stretch, and a sneak-click
 * is left to vanilla. A press goes through {@link Stretches#press}, as the key's payload does, and a
 * click through the server player's own {@code useItemOn} and {@code useItem}.
 */
final class StretchKeyTests {

    private static final int HELD = 16;
    /** The floor block each start is aimed at, so a block goes at {@code START.above()}. */
    private static final BlockPos START = new BlockPos(1, 0, 2);

    private StretchKeyTests() {
    }

    static void register(GroundworksGameTests.Registrar tests) {
        tests.test("stretch_key_a_sneak_click_places_the_block", 20,
                helper -> sneakPlaces(helper, Items.OAK_SLAB, Blocks.OAK_SLAB));
        tests.test("stretch_key_a_sneak_click_places_one_ladder", 20, helper -> {
            helper.setBlock(START.above().east(), Blocks.STONE);
            sneakPlaces(helper, Items.LADDER, Blocks.LADDER);
        });
        tests.test("stretch_key_a_sneak_click_places_a_consumer_s_item", 20,
                helper -> sneakPlaces(helper, GroundworksGameTests.STRETCHES_ARROWS.get(), LineOfArrows.ARROW));
        tests.test("stretch_key_the_plan_of_a_sneak_click_is_the_block_it_places", 20, StretchKeyTests::plannedAsPlaced);
        tests.test("stretch_key_presses_start_and_anchor_and_a_click_lays_the_line", 20, helper -> lays(helper, false));
        tests.test("stretch_key_a_sneak_click_lays_a_stretch_being_drawn", 20, helper -> lays(helper, true));
        tests.test("stretch_key_a_sneak_use_in_the_air_leaves_the_stretch_and_a_press_clears_it", 20,
                StretchKeyTests::clears);
        tests.test("stretch_key_in_the_air_with_nothing_started_does_nothing", 20, StretchKeyTests::nothingToClear);
        tests.test("stretch_key_does_nothing_with_an_item_that_does_not_stretch", 20, StretchKeyTests::doesNotStretch);
    }

    private static void sneakPlaces(GameTestHelper helper, ItemLike item, Block block) {
        ListeningPlayer player = holding(helper, item);
        click(helper, player, START, true);
        helper.assertBlockPresent(block, START.above());
        expectHeld(helper, player, HELD - 1);
        if (player.getMainHandItem().has(Groundworks.STRETCH.get())) {
            helper.fail("the sneak-click stored a stretch's start");
        }
        helper.succeed();
    }

    private static void plannedAsPlaced(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, Items.OAK_STAIRS);
        player.setShiftKeyDown(true);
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

    /** East to an anchor, then south to the aimed end: five blocks, whether or not the laying click sneaks. */
    private static void lays(GameTestHelper helper, boolean sneaking) {
        ListeningPlayer player = holding(helper, GroundworksGameTests.STRETCHES_ARROWS.get());
        BlockPos anchor = START.east(2);
        Stretches.press(player, onTop(helper, START));
        Stretches.press(player, onTop(helper, anchor));
        helper.assertBlockPresent(Blocks.AIR, START.above());
        expectHeld(helper, player, HELD);
        click(helper, player, anchor.south(2), sneaking);
        expectArrows(helper, START.above(), START.east().above(), anchor.above(), anchor.south().above(),
                anchor.south(2).above());
        expectHeld(helper, player, HELD - 5);
        helper.succeed();
    }

    /** A sneaking player who misses the block at an edge keeps the stretch. */
    private static void clears(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, GroundworksGameTests.STRETCHES_ARROWS.get());
        Stretches.press(player, onTop(helper, START));
        StoredStretch stored = player.getMainHandItem().get(Groundworks.STRETCH.get());
        player.setShiftKeyDown(true);
        player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
        helper.assertTrue(stored != null, "a start stored");
        helper.assertValueEqual(player.getMainHandItem().get(Groundworks.STRETCH.get()), stored, "the stretch kept");
        Stretches.press(player, null);
        helper.assertFalse(player.getMainHandItem().has(Groundworks.STRETCH.get()), "a stretch still stored");
        helper.succeed();
    }

    private static void nothingToClear(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, GroundworksGameTests.STRETCHES_ARROWS.get());
        Stretches.press(player, null);
        helper.assertTrue(player.heard.isEmpty(), "told nothing");
        helper.succeed();
    }

    private static void doesNotStretch(GameTestHelper helper) {
        ListeningPlayer player = holding(helper, Items.STONE);
        Stretches.press(player, onTop(helper, START));
        helper.assertFalse(player.getMainHandItem().has(Groundworks.STRETCH.get()), "a start stored on stone");
        helper.assertTrue(player.heard.isEmpty(), "told nothing");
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
