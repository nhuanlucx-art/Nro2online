package nro.models.boss.doanh_trai;

import java.util.Arrays;
import java.util.List;
import nro.models.clan.Clan;
import nro.models.map.Map;
import nro.models.map.Zone;
import nro.models.map.phoban.RedRibbonHQ;
import nro.models.player.Player;
import nro.models.player_system.Template.ItemTemplate;
import nro.models.server.Manager;
import nro.models.task.SubTaskMain;
import nro.models.task.TaskMain;

public class TrungUyTrangClanTaskTest {

    public static void main(String[] args) throws Exception {
        for (short id = 0; id <= 928; id++) {
            Manager.ITEM_TEMPLATES.add(new ItemTemplate(id, (byte) 12, (byte) 3, "Item", "",
                    (short) 0, (short) -1, true, 0));
        }
        Zone bossZone = zone(59);
        Zone otherRoom = zone(53);
        Zone outside = zone(21);
        Clan clan = new Clan();
        Clan otherClan = new Clan();
        RedRibbonHQ camp = new RedRibbonHQ(1);
        camp.addZone(bossZone);
        camp.addZone(otherRoom);
        clan.doanhTrai = camp;

        Player killer = member(clan, bossZone, 16, 4);
        killer.id = 100;
        Player nearby = member(clan, bossZone, 16, 4);
        Player anotherRoom = member(clan, otherRoom, 16, 4);
        Player tooEarly = member(clan, bossZone, 16, 3);
        Player tooLate = member(clan, bossZone, 16, 5);
        Player outsideCamp = member(clan, outside, 16, 4);
        Player otherGuild = member(otherClan, bossZone, 16, 4);

        TrungUyTrang boss = new TrungUyTrang(bossZone, 100, 1000);
        boss.location.x = boss.location.y = 240;
        boss.reward(killer);

        expectIndex(killer, 5);
        expectIndex(nearby, 5);
        expectIndex(anotherRoom, 5);
        expectIndex(tooEarly, 3);
        expectIndex(tooLate, 5);
        expectIndex(outsideCamp, 4);
        expectIndex(otherGuild, 4);
        System.out.println("PASS TrungUyTrangClanTaskTest");
    }

    private static Zone zone(int mapId) {
        int[][] tiles = new int[14][40];
        Arrays.fill(tiles[10], 1);
        return new Map(mapId, "Test", (byte) 0, (byte) 1, (byte) 0, (byte) 0, (byte) 0,
                tiles, new int[]{1}, 1, 10, List.of()).zones.get(0);
    }

    private static Player member(Clan clan, Zone zone, int taskId, int index) {
        Player player = new Player();
        player.isPlayer = true;
        player.clan = clan;
        player.zone = zone;
        TaskMain task = new TaskMain();
        task.id = taskId;
        task.index = index;
        task.name = "Task";
        task.detail = "Task";
        for (int i = 0; i < 6; i++) {
            SubTaskMain step = new SubTaskMain();
            step.name = "Task";
            step.notify = "";
            step.maxCount = 1;
            task.subTasks.add(step);
        }
        player.playerTask.taskMain = task;
        zone.getPlayers().add(player);
        return player;
    }

    private static void expectIndex(Player player, int expected) {
        if (player.playerTask.taskMain.index != expected) {
            throw new AssertionError("Expected task index " + expected + ", got "
                    + player.playerTask.taskMain.index);
        }
    }
}
