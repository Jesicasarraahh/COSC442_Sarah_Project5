package game;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class WorldTest {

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
}
