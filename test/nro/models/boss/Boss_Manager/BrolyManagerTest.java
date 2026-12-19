package nro.models.boss.Boss_Manager;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.FutureTask;
import nro.models.boss.Boss;
import nro.models.boss.Broly.Broly;
import nro.models.boss.Broly.SuperBroly;
import nro.models.consts.BossStatus;
import nro.models.consts.ConstMap;
import nro.models.intrinsic.Intrinsic;
import nro.models.map.Map;
import nro.models.map.Zone;
import nro.models.player.Player;
import nro.models.player_system.Template.ItemTemplate;
import nro.models.player_system.Template.SkillTemplate;
import nro.models.server.Command;
import nro.models.server.Maintenance;
import nro.models.server.Manager;
import nro.models.server.ServerNotify;
import nro.models.skill.NClass;
import nro.models.skill.Skill;
import nro.models.utils.TimeUtil;
import nro.models.utils.Util;

public final class BrolyManagerTest {
    private static final BrolyManager BROLY = BrolyManager.gI();
    private static final Set<Integer> ALLOWED = Set.of(4, 5, 6, 10, 12, 13, 18, 19,
            27, 28, 29, 30, 31, 32, 33, 34, 35, 36, 37, 38);

    private static void check(boolean condition, String label) {
        if (!condition) {
            throw new AssertionError(label);
        }
    }

    private static Map map(int id, int planet, int zones) {
        int[][] tiles = new int[14][40];
        Arrays.fill(tiles[10], 1);
        return new Map(id, "Map " + id, (byte) planet, (byte) 1, (byte) 0, (byte) 0,
                ConstMap.MAP_NORMAL, tiles, new int[]{1}, zones, 10, List.of());
    }

    private static void initSkills() {
        Manager.INTRINSICS.add(new Intrinsic());
        Manager.NCLASS.addAll(List.of(new NClass(), new NClass(), new NClass()));
        for (byte id : new byte[]{Skill.TAI_TAO_NANG_LUONG, Skill.DRAGON, Skill.DEMON, Skill.GALICK,
                Skill.KAMEJOKO, Skill.MASENKO, Skill.ANTOMIC}) {
            SkillTemplate template = new SkillTemplate();
            template.id = id;
            template.type = id == Skill.TAI_TAO_NANG_LUONG ? 3 : 1;
            for (int level = 1; level <= 7; level++) {
                Skill skill = new Skill();
                skill.template = template;
                skill.point = level;
                template.skillss.add(skill);
            }
            Manager.NCLASS.get(0).skillTemplatess.add(template);
        }
    }

    private static void checkMaps() {
        Map test = map(4, 0, 1);
        for (int id = -1; id <= 255; id++) {
            test.mapId = id;
            check(SuperBroly.allowsMap(test) == ALLOWED.contains(id), "map " + id);
        }
        test.mapId = 4;
        test.type = ConstMap.MAP_OFFLINE;
        check(!SuperBroly.allowsMap(test), "offline");
        check(!SuperBroly.allowsMap(map(4, 3, 1)), "other planet");
        check(!SuperBroly.allowsMap(null), "missing map");
    }

    private static long timestamp(LocalDateTime time) {
        return time.atZone(TimeUtil.VIETNAM_ZONE).toInstant().toEpochMilli();
    }

    private static void checkActive(Boss boss) throws InterruptedException {
        checkActive(boss, System.currentTimeMillis());
    }

    private static void checkActive(Boss boss, long now) throws InterruptedException {
        // Đệ tử của Super Broly được tạo trên luồng riêng.
        for (int i = 0; i < 200 && (boss.pet == null || boss.pet.zone == null); i++) {
            Thread.sleep(5);
        }
        check(boss.pet != null && boss.pet.zone == boss.zone, "pet joined");
        ((SuperBroly) boss).update(now);
        check(boss.bossStatus == BossStatus.ACTIVE && !boss.isDie(), "active after update");
    }

    private static void checkSchedule(List<?> notices) throws Exception {
        Manager.MAPS.addAll(List.of(map(5, 0, 1), map(10, 1, 2), map(35, 2, 4),
                map(38, 2, 0), map(20, 2, 1), map(47, 0, 1), map(92, 0, 1), map(105, 0, 1)));
        LocalDateTime start = LocalDateTime.of(2026, 12, 19, 5, 0);
        int waves = 0;
        for (int minute = 0; minute <= 1440; minute++) {
            LocalDateTime time = start.plusMinutes(minute);
            int previous = notices.size();
            BROLY.spawnScheduled(time);
            BROLY.spawnScheduled(time.plusSeconds(45));
            List<Boss> bosses = BROLY.getBosses();
            if (minute < 420 || minute >= 1440 || minute % 30 != 0) {
                check(bosses.isEmpty() && notices.size() == previous, "unexpected wave " + time);
                continue;
            }
            waves++;
            check(bosses.size() == 1 && notices.size() == previous + 1, "one boss and notice " + time);
            Boss boss = bosses.get(0);
            Zone zone = boss.zone;
            check(boss instanceof SuperBroly && boss.bossStatus == BossStatus.CHAT_S, "joined");
            check(ALLOWED.contains(zone.map.mapId), "allowed map");
            check(zone.getBosses().contains(boss) && boss.location.x == zone.map.mapWidth / 2
                    && boss.location.y == 240, "spawn on the ground at map center");
            check(boss.name.matches("Super Broly ([1-9][0-9]?|100)"), "number");
            check(boss.id < 0 && boss.nPoint.hp == boss.nPoint.hpMax
                    && boss.nPoint.hp >= 1_500_000 && boss.nPoint.hp <= 16_070_777, "spawn HP");
            check(notices.get(previous).equals("BOSS " + boss.name + " vừa xuất hiện tại "
                    + zone.map.mapName), "standard notice");
            check(!SuperBroly.spawn(zone, 200, 240, SuperBroly.SpawnType.SCHEDULED),
                    "no second scheduled boss in occupied zone");
            checkActive(boss, timestamp(time));
            boss.leaveMap();
            check(!zone.getBosses().contains(boss), "removed");
            BROLY.spawnScheduled(time.plusSeconds(59));
            check(BROLY.getBosses().isEmpty() && notices.size() == previous + 1, "no repeated wave");
        }
        check(waves == 34, "34 half-hour waves");
    }

    private static void checkConcurrentWave(List<?> notices) throws Exception {
        Manager.MAPS.clear();
        Map occupied = map(4, 0, 10);
        Map free = map(12, 1, 1);
        Manager.MAPS.addAll(List.of(occupied, free));
        check(SuperBroly.spawn(occupied.zones.get(0), 123, 240, SuperBroly.SpawnType.ADMIN), "occupy zone");
        int previous = notices.size();
        LocalDateTime noon = LocalDateTime.of(2026, 12, 20, 12, 0);
        CyclicBarrier gate = new CyclicBarrier(2);
        FutureTask<Void> other = new FutureTask<>(() -> {
            gate.await();
            BROLY.spawnScheduled(noon);
            return null;
        });
        new Thread(other).start();
        gate.await();
        BROLY.spawnScheduled(noon);
        other.get();
        List<Boss> bosses = BROLY.getBosses();
        check(bosses.size() == 2 && notices.size() == previous + 1, "one remaining map");
        check(bosses.get(1).zone == free.zones.get(0), "zone zero allowed");
        checkActive(bosses.get(1), timestamp(noon));
        bosses.forEach(Boss::leaveMap);
        BROLY.spawnScheduled(noon.plusSeconds(30));
        check(BROLY.getBosses().isEmpty(), "no refill after removal");
    }

    private static void checkOccupiedMaps(List<?> notices) throws Exception {
        Manager.MAPS.clear();
        Map map = map(35, 2, 12);
        Manager.MAPS.add(map);
        LocalDateTime start = LocalDateTime.of(2026, 12, 20, 12, 30);
        int previous = notices.size();
        check(!SuperBroly.spawn(map.zones.get(10), 150, 240, SuperBroly.SpawnType.SCHEDULED), "zone 10 excluded");
        check(SuperBroly.spawn(map.zones.get(9), 150, 240, SuperBroly.SpawnType.ADMIN), "admin in zone 9");
        Boss admin = BROLY.getBosses().get(0);
        BROLY.spawnScheduled(start);
        check(BROLY.getBosses().equals(List.of(admin)) && notices.size() == previous + 1,
                "skip entire map even when nine other zones are free");
        check(SuperBroly.spawn(map.zones.get(11), 150, 240, SuperBroly.SpawnType.TRANSFORMATION,
                timestamp(start)), "normal transformation in another zone");
        Boss triggered = BROLY.getBosses().get(1);
        checkActive(triggered, timestamp(start));
        admin.leaveMap();
        BROLY.spawnScheduled(start.plusMinutes(30));
        check(BROLY.getBosses().equals(List.of(triggered)) && notices.size() == previous + 2,
                "transformation outside zones 0-9 still blocks automatic spawn");
        triggered.leaveMap();

        BROLY.spawnScheduled(start.plusMinutes(60));
        Boss scheduled = BROLY.getBosses().get(0);
        checkActive(scheduled, timestamp(start.plusMinutes(60)));
        int id = scheduled.zone.zoneId;
        check(id >= 0 && id <= 9 && notices.size() == previous + 3, "map available after last departure");
        check(!SuperBroly.spawn(map.zones.get((id + 1) % 10), 150, 240, SuperBroly.SpawnType.SCHEDULED),
                "direct scheduled spawn cannot bypass map exclusion");
        BROLY.spawnScheduled(start.plusMinutes(90));
        check(BROLY.getBosses().equals(List.of(scheduled)) && notices.size() == previous + 3,
                "no duplicate scheduled boss or notice when all maps occupied");
        scheduled.leaveMap();
    }

    private static void checkIndependentLifetimes(List<?> notices) throws Exception {
        long start = timestamp(LocalDateTime.of(2026, 12, 21, 12, 0));
        long interval = 1_800_000L;
        Manager.MAPS.clear();
        Map earth = map(5, 0, 2);
        Manager.MAPS.addAll(List.of(earth, map(35, 2, 10), map(105, 0, 10)));
        int previous = notices.size();
        BROLY.update(start);
        SuperBroly first = (SuperBroly) BROLY.getBosses().get(0);
        checkActive(first, start);
        Zone firstZone = first.zone;
        Player firstPet = first.pet;
        BROLY.update(start + 301_000);
        check(first.zone == firstZone, "stay in empty zone after five minutes");
        Target watcher = new Target(firstZone, 10_000, 240);

        BROLY.update(start + interval);
        check(BROLY.getBosses().size() == 2 && notices.size() == previous + 2, "new boss at 12:30");
        SuperBroly second = (SuperBroly) BROLY.getBosses().get(1);
        checkActive(second, start + interval);
        Zone secondZone = second.zone;
        Player secondPet = second.pet;
        check(secondZone.map.mapId != firstZone.map.mapId && !first.name.equals(second.name),
                "distinct maps and names");
        BROLY.update(start + 2 * interval - 1);
        check(first.zone == firstZone && second.zone == secondZone, "stay for the full hour");

        first.effectSkill.isStun = true;
        BROLY.update(start + 2 * interval);
        check(first.zone == null && !firstZone.getBosses().contains(first)
                && !firstZone.getNotBosses().contains(firstPet), "only first boss and pet leave at 13:00");
        List<Boss> live = BROLY.getBosses();
        check(live.size() == 2 && live.get(0) == second && second.zone == secondZone
                && second.pet == secondPet && secondPet.zone == secondZone, "second boss unaffected");
        SuperBroly third = (SuperBroly) live.get(1);
        checkActive(third, start + 2 * interval);
        check(third != first && third.zone.map == firstZone.map && notices.size() == previous + 3
                && notices.get(previous + 2).equals("BOSS " + third.name + " vừa xuất hiện tại "
                + firstZone.map.mapName), "new boss takes vacated map with one notice");
        firstZone.removePlayer(watcher);

        third.nPoint.hp = 0;
        third.die(null);
        third.update(start + 2 * interval);
        check(third.bossStatus == BossStatus.CHAT_E, "normal death");
        third.leaveMap();
        BROLY.update(start + 2 * interval + 45_000);
        check(BROLY.getBosses().equals(List.of(second)) && notices.size() == previous + 3, "no refill");
        BROLY.update(start + 3 * interval);
        check(second.zone == null && BROLY.getBosses().size() == 1
                && notices.size() == previous + 4, "second expires at 13:30 and next wave continues");
        Boss fourth = BROLY.getBosses().get(0);
        checkActive(fourth, start + 3 * interval);
        fourth.leaveMap();

        Zone original = earth.zones.get(0);
        check(SuperBroly.spawn(original, 300, 240, SuperBroly.SpawnType.TRANSFORMATION, start), "triggered spawn");
        SuperBroly triggered = (SuperBroly) BROLY.getBosses().get(0);
        checkActive(triggered, start);
        Player pet = triggered.pet;
        previous = notices.size();
        triggered.update(start + 3_600_000 - 1);
        check(triggered.zone == original, "triggered boss stays one hour");
        triggered.update(start + 3_600_000);
        check(triggered.zone == null && !original.getNotBosses().contains(pet)
                && BROLY.getBosses().isEmpty() && notices.size() == previous, "triggered boss leaves permanently");
    }

    private static void checkMorningCutoff(List<?> notices) throws Exception {
        Manager.MAPS.clear();
        Map namec = map(13, 1, 10);
        namec.mapWidth = 864;
        namec.tileMap[10][18] = 0;
        namec.tileMap[11][18] = 1;
        Manager.MAPS.add(namec);
        int previous = notices.size();
        long start = timestamp(LocalDateTime.of(2026, 12, 22, 4, 0));
        BROLY.update(start);
        Boss first = BROLY.getBosses().get(0);
        checkActive(first, start);
        check(first.location.x == 432 && first.location.y == 264, "use destination width and ground");
        Manager.MAPS.add(map(5, 0, 10));
        BROLY.update(start + 1_800_000);
        Boss second = BROLY.getBosses().get(1);
        check(second.zone.map.mapId == 5, "04:30 wave skips occupied Namec map");
        checkActive(second, start + 1_800_000);
        BROLY.update(start + 3_600_000);
        check(first.zone == null && BROLY.getBosses().equals(List.of(second))
                && notices.size() == previous + 2, "04:30 boss remains at 05:00, no new spawn");
        BROLY.update(start + 5_400_000);
        check(BROLY.getBosses().isEmpty() && notices.size() == previous + 2, "last boss leaves at 05:30");
    }

    private static void checkTransformation(List<?> notices) throws Exception {
        // Player.setDie khởi tạo 7 viên ngọc Namếc trên các map có ID đến 43.
        for (short id = 0; id <= 359; id++) {
            ItemTemplate item = new ItemTemplate();
            item.id = id;
            Manager.ITEM_TEMPLATES.add(item);
        }
        Manager.MAPS.clear();
        for (int id = 0; id <= 43; id++) {
            Manager.MAPS.add(map(id, id == 19 ? 2 : 1, 3));
        }
        int previous = notices.size();
        Zone zone = Manager.MAPS.get(19).zones.get(2);
        Player killer = new Player();
        Broly broly = new Broly();
        for (int id : broly.data[0].getMapJoin()) {
            check(ALLOWED.contains(id), "regular Broly can transform on map " + id);
        }
        broly.respawn();
        broly.zone = zone;
        zone.addPlayer(broly);
        broly.location.x = 321;
        broly.location.y = 240;
        broly.nPoint.hpMax = 1_000_000;
        broly.die(killer);
        check(broly.bossStatus == BossStatus.DIE && BROLY.getBosses().size() == 1, "exact threshold");
        broly.respawn();
        broly.nPoint.hpMax = 1_000_001;
        broly.injured(killer, 2_000_000, true, false);
        check(broly.zone == null && broly.bossStatus == BossStatus.REST, "normal Broly resting");
        Boss boss = BROLY.getBosses().get(1);
        check(boss instanceof SuperBroly && boss.zone == zone && boss.location.x == 321
                && boss.location.y == 240 && notices.size() == previous + 1, "transform in place");
        check(!SuperBroly.spawn(zone, 200, 240, SuperBroly.SpawnType.TRANSFORMATION),
                "no duplicate transformation in same zone");
        checkActive(boss);
        boss.leaveMap();
        broly.zone = Manager.MAPS.get(20).zones.get(0);
        broly.die(killer);
        check(BROLY.getBosses().size() == 1 && notices.size() == previous + 1, "no cliff transformation");
        BROLY.removeBoss(broly);
    }

    private static void checkAdmin(List<?> notices) {
        int previous = notices.size();
        Player admin = new Player() {
            @Override public boolean isAdmin() { return true; }
        };
        admin.zone = map(105, 0, 1).zones.get(0);
        Command.gI().check(admin, "sp");
        check(BROLY.getBosses().isEmpty() && notices.size() == previous, "no admin summon on Cold");
        admin.zone = map(13, 1, 1).zones.get(0);
        Command.gI().check(admin, "sp");
        Command.gI().check(admin, "sp");
        check(BROLY.getBosses().size() == 1 && notices.size() == previous + 1, "one admin summon");
        Boss boss = BROLY.getBosses().get(0);
        check(boss.zone == admin.zone && boss.nPoint.hp == 16_070_777, "admin max HP");
        boss.leaveMap();
    }

    private static final class Target extends Player {
        int hits;

        Target(Zone area, int x, int y) {
            isPlayer = true;
            nPoint.hp = nPoint.hpMax = 1000;
            zone = area;
            location.x = x;
            location.y = y;
            zone.addPlayer(this);
        }

        @Override
        public int injured(Player attacker, long damage, boolean piercing, boolean mobAttack) {
            check(damage > 0, "in-range attack deals damage");
            hits++;
            return 1;
        }
    }

    private static void seedAttack(long seed) throws Exception {
        var random = Util.class.getDeclaredField("rand");
        random.setAccessible(true);
        ((Random) random.get(null)).setSeed(seed);
    }

    private static void checkAttackRange(Boss boss) throws Exception {
        String name = boss.name;
        Zone zone = boss.zone;
        boss.location.x = 300;
        boss.location.y = 240;
        check(boss.getPlayerAttack() == null, name + " ignores own pet");
        Target first = new Target(zone, 501, 240);
        Target second = new Target(zone, 500, 241);
        boss.active();
        check(boss.getPlayerAttack() == null && boss.playerSkill.skillSelect == null
                && boss.location.x == 300 && boss.location.y == 240, name + " no chase beyond 200");
        first.location.x = 420;
        first.location.y = 80;
        check(boss.getPlayerAttack() == first, name + " diagonal exactly 200");
        first.location.y = 79;
        second.location.x = 301;
        check(boss.getPlayerAttack() == second, name + " switch when target leaves radius");
        second.effectSkin.isVoHinh = true;
        check(boss.getPlayerAttack() == null, name + " invisible");
        second.effectSkin.isVoHinh = false;
        second.nPoint.hp = 0;
        check(boss.getPlayerAttack() == null, name + " dead");
        second.nPoint.hp = 1000;
        second.zone = zone.map.zones.get(1);
        check(boss.getPlayerAttack() == null, name + " other zone");
        second.zone = zone;
        second.location.x = 500;
        second.location.y = 240;
        check(boss.getPlayerAttack() == second, name + " horizontal exactly 200");
        // Chọn chưởng, không dịch chuyển để kiểm tra đòn đánh ngay sát biên.
        Thread.sleep(120);
        seedAttack(3);
        boss.active();
        check(second.hits == 1 && first.hits == 0, name + " attacks within 200");
        second.location.x = 501;
        boss.playerSkill.skillSelect = null;
        Thread.sleep(120);
        boss.active();
        check(second.hits == 1 && first.hits == 0 && boss.playerSkill.skillSelect == null
                && boss.location.x == 300 && boss.location.y == 240, name + " stops after target leaves");
        zone.removePlayer(first);
        zone.removePlayer(second);
    }

    private static void checkBothBosses() throws Exception {
        Zone zone = map(5, 0, 2).zones.get(0);
        Broly normal = new Broly();
        normal.respawn();
        normal.zone = zone;
        zone.addPlayer(normal);
        checkAttackRange(normal);
        normal.leaveMap();
        BROLY.removeBoss(normal);
        check(SuperBroly.spawn(zone, 300, 240, SuperBroly.SpawnType.SCHEDULED), "spawn for combat");
        Boss boss = BROLY.getBosses().get(0);
        checkActive(boss);
        checkAttackRange(boss);
        boss.leaveMap();

        Target moving = new Target(zone, 350, 240);
        Broly chasing = new Broly() {
            @Override
            public void moveTo(int x, int y) {
                super.moveTo(x, y);
                moving.location.x = location.x + 201;
                moving.location.y = location.y;
            }
        };
        chasing.respawn();
        chasing.zone = zone;
        chasing.location.x = 300;
        chasing.location.y = 240;
        zone.addPlayer(chasing);
        check(chasing.getPlayerAttack() == moving, "acquire before movement");
        seedAttack(2);
        chasing.active();
        check(moving.location.x == chasing.location.x + 201 && moving.hits == 0
                && chasing.getPlayerAttack() == null, "check range again before casting");
        chasing.leaveMap();
        BROLY.removeBoss(chasing);
        zone.removePlayer(moving);
    }

    public static void main(String[] args) throws Exception {
        // Giữ thông báo trong hàng đợi để kiểm tra mà không khởi động server.
        Maintenance.isRunning = true;
        ServerNotify server = ServerNotify.gI();
        server.join();
        var field = ServerNotify.class.getDeclaredField("notifies");
        field.setAccessible(true);
        List<?> notices = (List<?>) field.get(server);
        initSkills();
        checkMaps();
        checkSchedule(notices);
        checkConcurrentWave(notices);
        checkOccupiedMaps(notices);
        checkIndependentLifetimes(notices);
        checkMorningCutoff(notices);
        checkTransformation(notices);
        checkAdmin(notices);
        checkBothBosses();
        System.out.println("PASS BrolyManagerTest");
    }
}
