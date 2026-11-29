package com.agoria.app.ui.office.world

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM tests for [OfficeGrid]: walkability and breadth-first routing.
 * Grid rows use '.' for a walkable tile and '#' for a blocked one. One tile is 32 px; a tile's
 * foot point is (tx * 32 + 16, ty * 32 + 26).
 */
class OfficeGridTest {

    private fun foot(tx: Int, ty: Int) = Pair(tx * 32f + 16f, ty * 32f + 26f)

    @Test
    fun reportsSizeAndWalkability() {
        val grid = OfficeGrid(arrayOf(".#.", "..."))
        assertEquals(3, grid.cols)
        assertEquals(2, grid.rowCount)
        assertTrue(grid.walkable(0, 0))
        assertFalse(grid.walkable(1, 0))
        assertTrue(grid.walkable(2, 1))
    }

    @Test
    fun tilesOutsideTheGridAreNotWalkable() {
        val grid = OfficeGrid(arrayOf("...", "..."))
        assertFalse(grid.walkable(-1, 0))
        assertFalse(grid.walkable(0, -1))
        assertFalse(grid.walkable(3, 0))
        assertFalse(grid.walkable(0, 2))
    }

    @Test
    fun walkableAtUsesWorldPixels() {
        val grid = OfficeGrid(arrayOf(".#."))
        assertTrue(grid.walkableAt(10f, 10f))
        assertFalse(grid.walkableAt(40f, 10f))
        assertFalse(grid.walkableAt(-1f, 10f))
        assertFalse(grid.walkableAt(10f, -1f))
    }

    @Test
    fun routeToTheTileYouAreOnIsEmpty() {
        val grid = OfficeGrid(arrayOf(".....", ".....", "....."))
        val (x, y) = foot(0, 0)
        assertTrue(grid.route(x, y, 0, 0).isEmpty())
    }

    @Test
    fun routeToABlockedTileIsEmpty() {
        val grid = OfficeGrid(arrayOf("..#", "..."))
        val (x, y) = foot(0, 0)
        assertTrue(grid.route(x, y, 2, 0).isEmpty())
    }

    @Test
    fun routeToAnUnreachableTileIsEmpty() {
        val grid = OfficeGrid(arrayOf(".#.", ".#."))
        val (x, y) = foot(0, 0)
        assertTrue(grid.route(x, y, 2, 0).isEmpty())
    }

    @Test
    fun routeInOpenSpaceEndsOnTheGoalFootPoint() {
        val grid = OfficeGrid(arrayOf(".....", ".....", "....."))
        val (x, y) = foot(0, 0)
        val route = grid.route(x, y, 4, 0)
        assertTrue(route.isNotEmpty())
        val (gx, gy) = foot(4, 0)
        assertEquals(gx, route.last().x, 0.001f)
        assertEquals(gy, route.last().y, 0.001f)
    }

    @Test
    fun routeGoesAroundAWallAndOnlyUsesWalkablePoints() {
        // A wall in column 2 for rows 0 and 1 forces the path through row 2.
        val grid = OfficeGrid(arrayOf("..#..", "..#..", "....."))
        val (x, y) = foot(0, 0)
        val route = grid.route(x, y, 4, 0)
        // The straight line is blocked, so smoothing cannot collapse the route to one point.
        assertTrue(route.size >= 2)
        for (p in route) {
            assertTrue("waypoint ${p.x},${p.y} must be walkable", grid.walkableAt(p.x, p.y))
        }
        val (gx, gy) = foot(4, 0)
        assertEquals(gx, route.last().x, 0.001f)
        assertEquals(gy, route.last().y, 0.001f)
    }

    @Test
    fun routeCanStartFromABlockedTileLikeADesk() {
        // The agent sits on blocked tile (1, 0) and leaves through its walkable neighbours.
        val grid = OfficeGrid(arrayOf(".#.", "..."))
        val (x, y) = foot(1, 0)
        val route = grid.route(x, y, 2, 1)
        assertTrue(route.isNotEmpty())
        val (gx, gy) = foot(2, 1)
        assertEquals(gx, route.last().x, 0.001f)
        assertEquals(gy, route.last().y, 0.001f)
    }
}
