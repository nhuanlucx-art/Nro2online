package nro.models.map.phoban;

import java.util.List;
import nro.models.clan.Clan;
import nro.models.consts.ConstMap;
import nro.models.item.Item;
import nro.models.map.Map;
import nro.models.map.Zone;
import nro.models.map.service.ChangeMapService;
import nro.models.player.Player;
import nro.models.server.Manager;
import nro.models.services_dungeon.TreasureUnderSeaService;
import nro.models.skill.NClass;

public final class TreasureEntryTest {
    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }

    public static void main(String[] args) {
        Manager.NCLASS.add(new NClass());
        Player p = new Player();
        p.id = 1;
        p.isPlayer = true;
        for (int i = 0; i < 11; i++) p.inventory.itemsBody.add(new Item());
        p.nPoint.power = 200_000_001L;
        check(BanDoKhoBau.entryError(p) != null, "no clan");
        p.clan = new Clan();
        p.clan.addClanMember(p, Clan.LEADER);
        long joined = p.clanMember.joinTime;
        check(BanDoKhoBau.entryError(p, joined + 86399) != null, "one second early");
        check(BanDoKhoBau.entryError(p, joined + 86400) == null, "exactly 24h");
        p.nPoint.power = 200_000_000L;
        check(BanDoKhoBau.entryError(p, joined + 86400) != null, "exactly 200M");
        p.nPoint.power++;
        p.clanMember.joinTime -= 86400;
        Zone z = new Map(135, "Test", (byte) 0, (byte) 1, (byte) 0, (byte) 0,
                ConstMap.MAP_NORMAL, new int[14][40], new int[]{1}, 1, 10, List.of()).zones.get(0);
        BanDoKhoBau raid = new BanDoKhoBau(0);
        raid.addZone(z);
        raid.isOpened = true;
        raid.clan = p.clan;
        p.clan.BanDoKhoBau = raid;
        ChangeMapService maps = ChangeMapService.gI();
        check(maps.checkMapCanJoin(p, z) == z, "eligible member");
        p.clan.removeClanMember(p.clanMember);
        p.clan = new Clan();
        p.clan.addClanMember(p, Clan.MEMBER);
        check(p.clanMember.joinTime >= joined && BanDoKhoBau.entryError(p) != null, "new clan resets timer");
        TreasureUnderSeaService.gI().openBanDoKhoBau(p, (byte) 1);
        check(p.clan.BanDoKhoBau == null, "cannot open");
        p.clan.BanDoKhoBau = raid;
        raid.clan = p.clan;
        maps.goToDBKB(p);
        check(!p.idMark.isGoToBDKB() && p.timesPerDayBDKB == 0, "cannot join or consume a turn");
        check(maps.checkMapCanJoin(p, z) == null, "cannot enter directly");
        System.out.println("PASS TreasureEntryTest");
    }
}
