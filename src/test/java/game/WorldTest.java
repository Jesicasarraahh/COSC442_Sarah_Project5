package game;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class WorldTest {

    @Test
    void placesCreatureAtTheOnlyValidTile() {
        World world = worldWithOnlyFloor();
        Creature creature = new Creature(world, 'c', Color.RED, "creature", 10, 1, 0);

        world.addAtEmptyLocation(creature, 0);

        assertAll(
                () -> assertEquals(1, creature.x),
                () -> assertEquals(1, creature.y),
                () -> assertEquals(0, creature.z),
                () -> assertSame(creature, world.creature(1, 1, 0)));
    }

    @Test
    void creaturePlacementThrowsWithoutChangingCreatureWhenAllTilesAreWalls() {
        World world = new World(allWallTiles());
        Creature creature = new Creature(world, 'c', Color.RED, "creature", 10, 1, 0);
        creature.x = 2;
        creature.y = 1;
        creature.z = 0;

        assertThrows(IllegalStateException.class, () -> world.addAtEmptyLocation(creature, 0));

        assertAll(
                () -> assertEquals(2, creature.x),
                () -> assertEquals(1, creature.y),
                () -> assertEquals(0, creature.z),
                () -> assertNull(world.creature(2, 1, 0)));
    }

    @Test
    void creaturePlacementThrowsWhenEveryFloorTileIsOccupied() {
        World world = worldWithOnlyFloor();
        Creature occupant = new Creature(world, 'o', Color.BLACK, "occupant", 10, 1, 0);
        occupant.x = 1;
        occupant.y = 1;
        world.add(occupant);
        Creature creature = new Creature(world, 'c', Color.RED, "creature", 10, 1, 0);
        creature.x = 2;
        creature.y = 2;

        assertThrows(IllegalStateException.class, () -> world.addAtEmptyLocation(creature, 0));

        assertAll(
                () -> assertSame(occupant, world.creature(1, 1, 0)),
                () -> assertEquals(2, creature.x),
                () -> assertEquals(2, creature.y),
                () -> assertNull(world.creature(2, 2, 0)));
    }

    @Test
    void placesItemAtTheOnlyValidTile() {
        World world = worldWithOnlyFloor();
        Item item = new Item('!', Color.RED, "item", null);

        world.addAtEmptyLocation(item, 0);

        assertSame(item, world.item(1, 1, 0));
    }

    @Test
    void itemPlacementThrowsWhenAllTilesAreWalls() {
        World world = new World(allWallTiles());
        Item item = new Item('!', Color.RED, "item", null);

        assertThrows(IllegalStateException.class, () -> world.addAtEmptyLocation(item, 0));

        assertNull(world.item(1, 1, 0));
    }

    @Test
    void itemPlacementThrowsWhenEveryFloorTileContainsAnItem() {
        World world = worldWithOnlyFloor();
        Item occupant = new Item('o', Color.BLACK, "occupant", null);
        Item item = new Item('!', Color.RED, "item", null);
        world.addAtEmptyLocation(occupant, 0);

        assertThrows(IllegalStateException.class, () -> world.addAtEmptyLocation(item, 0));

        assertSame(occupant, world.item(1, 1, 0));
    }

    @Test
    void removeItemByReferenceRemovesOnlyThatItem() {
        World world = worldWithTwoFloorTiles();
        Item other = new Item('o', Color.BLACK, "other", null);
        Item target = new Item('!', Color.RED, "target", null);
        Item absent = new Item('?', Color.BLUE, "absent", null);
        assertTrue(world.addAtEmptySpace(other, 0, 0, 0));
        assertTrue(world.addAtEmptySpace(target, 2, 2, 0));

        world.remove(target);

        assertAll(
                () -> assertNull(world.item(2, 2, 0)),
                () -> assertSame(other, world.item(0, 0, 0)));

        world.remove(absent);

        assertSame(other, world.item(0, 0, 0));
    }

    @Test
    void removeItemByCoordinatesLeavesOtherItemsUntouched() {
        World world = worldWithTwoFloorTiles();
        Item target = new Item('!', Color.RED, "target", null);
        Item other = new Item('o', Color.BLACK, "other", null);
        assertTrue(world.addAtEmptySpace(target, 0, 0, 0));
        assertTrue(world.addAtEmptySpace(other, 2, 2, 0));

        world.remove(0, 0, 0);

        assertAll(
                () -> assertNull(world.item(0, 0, 0)),
                () -> assertSame(other, world.item(2, 2, 0)));
    }

    @Test
    void creatureKilledBeforeItsTurnDoesNotUpdate() {
        Tile[][][] tiles = new Tile[3][3][1];
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                tiles[x][y][0] = Tile.FLOOR;
            }
        }

        World world = new World(tiles);
        Creature killer = new Creature(world, 'k', Color.BLACK, "killer", 10, 1, 0);
        AtomicInteger victimUpdateCalls = new AtomicInteger();
        Creature victim = new Creature(world, 'v', Color.RED, "victim", 1, 1, 0) {
            @Override
            public void update() {
                victimUpdateCalls.incrementAndGet();
                super.update();
            }
        };
        killer.x = 0;
        killer.y = 0;
        victim.x = 1;
        victim.y = 0;

        AtomicInteger victimAiUpdates = new AtomicInteger();
        new CreatureAi(killer) {
            @Override
            public void onUpdate() {
                victim.modifyHp(-victim.hp(), "Test attack");
            }
        };
        new CreatureAi(victim) {
            @Override
            public void onUpdate() {
                victimAiUpdates.incrementAndGet();
            }
        };

        world.add(killer);
        world.add(victim);
        world.update();

        assertAll(
                () -> assertTrue(victim.hp() < 1),
                () -> assertNull(world.creature(victim.x, victim.y, victim.z)),
                () -> assertEquals(0, victimAiUpdates.get()),
                () -> assertEquals(0, victimUpdateCalls.get()));
    }

    private static World worldWithOnlyFloor() {
        Tile[][][] tiles = allWallTiles();
        tiles[1][1][0] = Tile.FLOOR;
        return new World(tiles);
    }

    private static World worldWithTwoFloorTiles() {
        Tile[][][] tiles = allWallTiles();
        tiles[0][0][0] = Tile.FLOOR;
        tiles[2][2][0] = Tile.FLOOR;
        return new World(tiles);
    }

    private static Tile[][][] allWallTiles() {
        Tile[][][] tiles = new Tile[3][3][1];
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                tiles[x][y][0] = Tile.WALL;
            }
        }
        return tiles;
    }
}
