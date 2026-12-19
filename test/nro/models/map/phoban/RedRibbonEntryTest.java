package nro.models.map.phoban;

import java.util.List;
import java.time.LocalDate;
import java.time.ZoneId;
import nro.models.clan.Clan;
import nro.models.consts.ConstMap;
import nro.models.item.Item;
import nro.models.map.Map;
import nro.models.map.Zone;
import nro.models.map.service.ChangeMapService;
import nro.models.player.Player;
import nro.models.server.Manager;
import nro.models.services_dungeon.RedRibbonHQService;
import nro.models.skill.NClass;

public final class RedRibbonEntryTest {
    private static void check(boolean ok, String label) {
        if (!ok) {
            throw new AssertionError(label);
        }
    }

    private static Zone zone(int id) {
        return new Map(id, "Test", (byte) 0, (byte) 1, (byte) 0, (byte) 0, ConstMap.MAP_NORMAL,
                new int[14][40], new int[]{1}, 1, 10, List.of()).zones.get(0);
    }

    private static Player member(Clan clan, Zone zone, int id) {
        Player p = new Player() {
            @Override public boolean isActive() { return true; }
        };
        p.id = id;
        p.isPlayer = true;
        p.nPoint.hp = 100;
        p.nPoint.dameg = 300;
        p.zone = zone;
        p.location.x = 1400;
        zone.addPlayer(p);
        for (int i = 0; i < 11; i++) {
            p.inventory.itemsBody.add(new Item());
        }
        p.clan = clan;
        clan.addClanMember(p, id == 1 ? Clan.LEADER : Clan.MEMBER);
        return p;
    }

    public static void main(String[] args) {
        Manager.NCLASS.add(new NClass());
        Clan clan = new Clan();
        Zone gate = zone(52);
        Zone camp = zone(53);
        Player leader = member(clan, gate, 1);
        Player helper = member(clan, gate, 2);
        for (int id = 3; id <= 5; id++) {
            member(clan, gate, id).location.x = 900;
        }
        RedRibbonHQ raid = new RedRibbonHQ(0);
        raid.addZone(camp);
        Zone next = zone(54);
        raid.addZone(next);
        clan.doanhTrai = raid;
        long joined = leader.clanMember.joinTime;
        check(RedRibbonHQ.entryError(leader, joined + 17999) != null, "One second early");
        check(RedRibbonHQ.entryError(leader, joined + 18000) == null, "Exactly five hours");
        leader.clanMember.joinTime -= 18000;
        leader.nPoint.dame = 100000;
        leader.nPoint.dameg = 299;
        check(!RedRibbonHQ.canEnter(leader), "Equipment cannot replace base attack");
        check(ChangeMapService.gI().checkMapCanJoin(leader, camp) == null, "Direct map entry");
        leader.nPoint.dameg = 300;
        check(ChangeMapService.gI().checkMapCanJoin(leader, camp) == null, "No direct access outside opening team");

        check(RedRibbonHQ.nearbyTeammates(leader).isEmpty(), "New member cannot be pulled in");
        clan.doanhTrai = null;
        check(RedRibbonHQ.canStart(leader), "Nearby underqualified teammate counts for presence only");
        helper.location.x = 1600;
        check(!RedRibbonHQ.hasNearbyClanmate(leader), "No menu without nearby teammate");
        check(!RedRibbonHQ.canStart(leader) && leader.lastTimeJoinDT == 0, "Teammate left before confirmation");
        helper.location.x = 1400;
        clan.doanhTrai = raid;
        raid.setClan(clan);
        raid.setLastTimeOpen(System.currentTimeMillis());
        raid.isOpened = true;
        ChangeMapService.gI().goToMap(leader, camp);
        check(leader.lastTimeJoinDT > 0 && !RedRibbonHQ.canEnter(leader), "First entry spends one run");
        long firstEntry = leader.lastTimeJoinDT;
        check(ChangeMapService.gI().checkMapCanJoin(leader, next) == next, "Room transfer allowed");
        ChangeMapService.gI().goToMap(leader, next);
        check(leader.lastTimeJoinDT == firstEntry, "No second charge");
        ChangeMapService.gI().goToMap(leader, gate);
        check(raid.canReturn(leader) && !raid.canReturn(helper), "Only original participants can return");
        RedRibbonHQService.gI().joinDoanhTrai(leader);
        check(leader.zone == camp, "Return through guard");
        check(leader.lastTimeJoinDT == firstEntry, "Returning does not refresh ticket");
        ChangeMapService.gI().goToMap(leader, gate);
        leader.location.x = 1400;
        leader.location.y = helper.location.y;
        RedRibbonHQService.gI().joinDoanhTrai(helper);
        check(helper.zone == gate, "Ineligible late member blocked");
        helper.clanMember.joinTime -= 18000;
        RedRibbonHQService.gI().joinDoanhTrai(helper);
        check(helper.zone == camp && helper.lastTimeJoinDT == firstEntry, "Late entry uses existing run");
        ChangeMapService.gI().goToMap(helper, gate);
        helper.location.x = 1400;
        helper.location.y = leader.location.y;
        helper.lastTimeJoinDT = 0;
        helper.clanMember.joinTime += 18000;
        raid.setLastTimeOpen(System.currentTimeMillis() - RedRibbonHQ.TIME_DOANH_TRAI);
        check(!raid.canReturn(leader), "Return closes after 30 minutes");
        RedRibbonHQService.gI().joinDoanhTrai(helper);
        check(helper.zone == gate && helper.lastTimeJoinDT == 0, "Already open camp");
        clan.doanhTrai = null;
        helper.clanMember.joinTime -= 18000;
        helper.nPoint.dameg = 299;
        check(RedRibbonHQ.nearbyTeammates(leader).isEmpty(), "Low attack teammate");
        helper.nPoint.dameg = 300;
        check(RedRibbonHQ.nearbyTeammates(leader).equals(List.of(helper)), "Eligible teammate");
        clan.haveGoneDoanhTrai = true;
        clan.campEntry = new Clan.CampEntry("Nam", firstEntry);
        check(!RedRibbonHQ.canStart(helper), "Shared ticket after camp closes");
        check(clan.membersJson().contains("campTime") && clan.membersJson().contains("Nam"), "Saved with clan");
        long reset = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(2).atTime(6, 0)
                .atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toEpochSecond();
        clan.campEntry = new Clan.CampEntry("Nam", (reset - 7 * 3600 + 123) * 1000);
        check("Hôm nay Nam đã đi vào lúc 23:02:03 rồi".equals(RedRibbonHQ.clanError(clan, reset - 1)), "Clan notice");
        check(RedRibbonHQ.clanError(clan, reset) == null, "Clan reset");
        clan.doanhTrai = raid;
        check(RedRibbonHQ.clanError(clan, reset) != null, "No overlap across reset");
        clan.doanhTrai = null;
        clan.campEntry = null;
        helper.lastTimeJoinDT = (reset - 7 * 3600) * 1000;
        check(RedRibbonHQ.entryError(helper, reset - 1) != null, "No reset at midnight or 05:59:59");
        check(RedRibbonHQ.entryError(helper, reset) == null, "Reset at 06:00 Vietnam");
        helper.lastTimeJoinDT = reset * 1000;
        check(RedRibbonHQ.entryError(helper, reset + 86399) != null, "06:00 entry belongs to new day");
        check(RedRibbonHQ.nearbyTeammates(leader).isEmpty(), "Used ticket cannot be pulled in");
        helper.lastTimeJoinDT = 0;
        helper.location.x = 1646;
        check(RedRibbonHQ.nearbyTeammates(leader).isEmpty(), "Distance still required");

        for (Clan destination : List.of(clan, new Clan())) {
            helper.clan.removeClanMember(helper.clanMember);
            helper.clan = destination;
            destination.addClanMember(helper, Clan.MEMBER);
            while (destination.getMembers().size() < 5) {
                member(destination, gate, 10 + destination.getMembers().size());
            }
            check(!RedRibbonHQ.canEnter(helper), "Rejoin resets wait");
            helper.clanMember.joinTime -= 18000;
            check(RedRibbonHQ.canEnter(helper), "Eligible again after five hours");
        }
        helper.clan.campEntry = new Clan.CampEntry("Nam", firstEntry);
        for (byte role : new byte[]{Clan.MEMBER, Clan.LEADER}) {
            helper.clan.retainCampEntry(helper);
            helper.clan.removeClanMember(helper.clanMember);
            helper.clan = new Clan();
            helper.clan.addClanMember(helper, role);
            helper.clanMember.joinTime -= 18000;
            for (int id = 30; id < 34; id++) {
                member(helper.clan, gate, id);
            }
            check(helper.lastTimeJoinDT == firstEntry, "Leaving retains shared run");
            check(!RedRibbonHQ.canStart(helper), "Cannot start in another or newly created clan");
            check(RedRibbonHQ.entryError(helper, reset) == null, "Can enter after daily reset");
        }
        System.out.println("PASS RedRibbonEntryTest");
        System.exit(0); // Map transfer starts server worker threads.
    }
}
