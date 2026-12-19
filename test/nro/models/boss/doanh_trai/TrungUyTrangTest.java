package nro.models.boss.doanh_trai;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import nro.models.boss.Boss;
import nro.models.boss.BossID;
import nro.models.map.Map;
import nro.models.player.Player;
import nro.models.player_system.Template.ItemTemplate;
import nro.models.server.Manager;
import nro.models.utils.Util;

public class TrungUyTrangTest {
    public static void main(String[] args) throws Exception {
        for (short id = 0; id <= 928; id++) {
            Manager.ITEM_TEMPLATES.add(new ItemTemplate(id, (byte) 12, (byte) 3, "Item", "",
                    (short) 0, (short) -1, true, 0));
        }
        int[][] tiles = new int[14][40];
        Arrays.fill(tiles[10], 1);
        var zone = new Map(59, "Test", (byte) 0, (byte) 1, (byte) 0, (byte) 0, (byte) 0,
                tiles, new int[]{1}, 1, 10, List.of()).zones.get(0);
        var boss = new TrungUyTrang(zone, 100, 1000);
        boss.location.x = boss.location.y = 240;
        Player killer = new Player();
        killer.id = 123;
        killer.isBot = true; // Bỏ qua nhiệm vụ tài khoản trong kiểm thử phần thưởng.
        var random = Util.class.getDeclaredField("rand");
        random.setAccessible(true);
        ((Random) random.get(null)).setSeed(928);
        int iceBalls = 0;
        for (int i = 0; i < 10_000; i++) {
            boss.reward(killer);
            if (zone.items.size() != 1) throw new AssertionError("Expected exactly one drop");
            var item = zone.items.get(0);
            if (item.quantity != 1 || item.playerId != killer.id) {
                throw new AssertionError("Invalid drop");
            }
            switch (item.itemTemplate.id) {
                case 18 -> {}
                case 928 -> iceBalls++;
                default -> throw new AssertionError(item.itemTemplate.id);
            }
            zone.items.clear();
        }
        if (iceBalls < 4750 || iceBalls > 5250) throw new AssertionError(iceBalls);
        System.out.println("PASS TrungUyTrangTest: ice=" + iceBalls + ", regular=" + (10000 - iceBalls));

        var green = new TrungUyXanhLo(zone, 100, 1000);
        var steel = new TrungUyThep(zone, 100, 1000);
        green.location.x = green.location.y = steel.location.y = 240;
        for (int x : new int[]{0, 480, zone.map.mapWidth - 1}) {
            steel.location.x = x;
            for (int i = 0; i < 100; i++) {
                green.reward(killer);
                var map = zone.items.get(0);
                if (zone.items.size() != 1 || map.itemTemplate.id != 611 || map.quantity != 1) {
                    throw new AssertionError("Treasure map");
                }
                zone.items.clear();
                steel.reward(killer);
                if (zone.items.size() != 10 || zone.items.stream().map(item -> item.x).distinct().count() != 10) {
                    throw new AssertionError("Expected ten separate gold piles");
                }
                for (var pile : zone.items) {
                    if (pile.itemTemplate.id != 189 || pile.quantity < 2000 || pile.quantity > 3000
                            || pile.x < 24 || pile.x > zone.map.mapWidth - 24 || pile.y != 240 || pile.playerId != killer.id) {
                        throw new AssertionError("Invalid gold pile");
                    }
                }
                zone.items.clear();
            }
        }
        var ninja = new NinjaAoTim(zone, null, 100, 1000);
        checkDragonBalls(ninja, killer);
        int[] ids = {BossID.NINJA_AO_TIM1, BossID.NINJA_AO_TIM2, BossID.NINJA_AO_TIM3,
                BossID.NINJA_AO_TIM4, BossID.NINJA_AO_TIM5, BossID.NINJA_AO_TIM6};
        for (int size : new int[]{4, 6}) {
            var parent = new NinjaAoTim(zone, null, 100, 1000);
            NinjaClone[] clones = new NinjaClone[size];
            for (int i = 0; i < size; i++) {
                clones[i] = new NinjaClone(zone, parent, 100, 1000, ids[i]);
                clones[i].location.x = clones[i].location.y = 240;
            }
            Arrays.stream(clones).parallel().forEach(clone -> clone.reward(killer));
            if (zone.items.size() != 1) throw new AssertionError("One shared clone drop");
            var ball = zone.items.get(0);
            if (ball.quantity != 1 || (ball.itemTemplate.id != 19 && ball.itemTemplate.id != 20)) {
                throw new AssertionError("Invalid clone reward");
            }
            zone.items.clear();
            clones[0].reward(killer);
            if (!zone.items.isEmpty()) throw new AssertionError("Duplicate clone drop");
            checkDragonBalls(parent, killer);
        }
        for (int i = 0; i < 4; i++) {
            checkDragonBalls(new RobotVeSi(zone, i, 100, 1000), killer);
        }
        System.out.println("PASS Doanh trai rewards");
    }

    private static void checkDragonBalls(Boss boss, Player killer) {
        boss.location.x = boss.location.y = 240;
        int sixStars = 0;
        for (int i = 0; i < 1000; i++) {
            boss.reward(killer);
            var drops = boss.zone.items;
            if (drops.size() != 1) throw new AssertionError("Expected one dragon ball");
            var ball = drops.get(0);
            if (ball.quantity != 1 || ball.playerId != killer.id) throw new AssertionError("Invalid ball");
            if (ball.itemTemplate.id == 19) sixStars++;
            else if (ball.itemTemplate.id != 20) throw new AssertionError(ball.itemTemplate.id);
            drops.clear();
        }
        if (sixStars < 400 || sixStars > 600) throw new AssertionError(sixStars);
    }
}
