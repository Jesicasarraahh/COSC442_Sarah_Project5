package game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class WorldBuilderTest {

    @Test
    void placesExitStairsAtTheOnlySurfaceFloorTile() {
        Tile[][][] tiles = {{{Tile.FLOOR}}};

        WorldBuilder.placeExitStairs(tiles);

        assertEquals(Tile.STAIRS_UP, tiles[0][0][0]);
    }

    @Test
    void exitStairPlacementThrowsWithoutChangingTilesWhenNoSurfaceFloorExists() {
        Tile[][][] tiles = {{{Tile.WALL}}};

        assertThrows(IllegalStateException.class, () -> WorldBuilder.placeExitStairs(tiles));

        assertEquals(Tile.WALL, tiles[0][0][0]);
    }

    @Test
    void caveGenerationFailsAfterBoundedAttemptsWhenNoSurfaceFloorCanRemain() {
        assertThrows(IllegalStateException.class, () -> new WorldBuilder(1, 1, 1).makeCaves());
    }
}
