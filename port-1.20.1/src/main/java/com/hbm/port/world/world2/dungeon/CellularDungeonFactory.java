package com.hbm.port.world.world2.dungeon;

import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoom;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomArrow;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomArrowFire;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomFire;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomMagic;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomMine;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomPillar;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomPoison;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomRad;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomRubble;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomSlowness;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomSpiders;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomSpikes;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomWeakness;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomWeb;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomZombie;

/**
 * Port of {@code com.hbm.world.generator.CellularDungeonFactory}: the single {@code jungle}
 * singleton with the original constructor arguments (width 5, height 5, 25 x 25 cells, 700
 * tries, 6 branches) and the original 25-room list (ten plain rooms followed by the fifteen
 * themed rooms in source order).
 */
public final class CellularDungeonFactory {
    public static JungleDungeon jungle;

    private CellularDungeonFactory() { }

    public static void init() {
        jungle = new JungleDungeon(5, 5, 25, 25, 700, 6);
        for (int i = 0; i < 10; i++) jungle.rooms.add(new JungleDungeonRoom(jungle));
        jungle.rooms.add(new JungleDungeonRoomArrow(jungle));
        jungle.rooms.add(new JungleDungeonRoomArrowFire(jungle));
        jungle.rooms.add(new JungleDungeonRoomFire(jungle));
        jungle.rooms.add(new JungleDungeonRoomMagic(jungle));
        jungle.rooms.add(new JungleDungeonRoomMine(jungle));
        jungle.rooms.add(new JungleDungeonRoomPillar(jungle));
        jungle.rooms.add(new JungleDungeonRoomPoison(jungle));
        jungle.rooms.add(new JungleDungeonRoomRad(jungle));
        jungle.rooms.add(new JungleDungeonRoomRubble(jungle));
        jungle.rooms.add(new JungleDungeonRoomSlowness(jungle));
        jungle.rooms.add(new JungleDungeonRoomSpiders(jungle));
        jungle.rooms.add(new JungleDungeonRoomSpikes(jungle));
        jungle.rooms.add(new JungleDungeonRoomWeakness(jungle));
        jungle.rooms.add(new JungleDungeonRoomWeb(jungle));
        jungle.rooms.add(new JungleDungeonRoomZombie(jungle));
    }

    /** The lazily initialised original singleton. */
    public static JungleDungeon jungle() {
        if (jungle == null) init();
        return jungle;
    }
}
