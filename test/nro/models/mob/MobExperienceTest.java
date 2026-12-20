package nro.models.mob;

import java.nio.ByteBuffer;
import java.util.List;
import nro.models.consts.ConstMap;
import nro.models.consts.ConstMob;
import nro.models.map.Map;
import nro.models.map.Zone;
import nro.models.network.Message;
import nro.models.player.NPoint;
import nro.models.player.Pet;
import nro.models.player.Player;
import nro.models.player_system.Template.SkillTemplate;
import nro.models.server.Manager;
import nro.models.services.Service;
import nro.models.skill.NClass;
import nro.models.skill.Skill;

/** Chạy độc lập, không khởi động server hay ghi dữ liệu nhân vật. */
public final class MobExperienceTest {
    private static final long BILLION = 1_000_000_000L;

    private static void check(long expected, long actual, String name) {
        if (expected != actual) {
            throw new AssertionError(name + ": expected " + expected + ", got " + actual);
        }
    }

    private static Zone zone(int id) {
        return new Map(id, "Test", (byte) 0, (byte) 1, (byte) 0, (byte) 0, ConstMap.MAP_NORMAL,
                new int[14][40], new int[]{1}, 1, 10, List.of()).zones.get(0);
    }

    private static Player player(Zone zone, long power) {
        Player p = new Player();
        p.isPlayer = true;
        p.zone = zone;
        p.nPoint.limitPower = NPoint.MAX_LIMIT;
        p.nPoint.power = power;
        return p;
    }

    private static Mob mob(Zone zone, int id, int level, int hp, int percent) {
        Mob mob = new Mob();
        mob.tempId = id;
        mob.zone = zone;
        mob.level = (byte) level;
        mob.pTiemNang = percent;
        mob.point.setHpFull(hp);
        mob.hoiSinh();
        return mob;
    }

    private static void levels(Zone zone) {
        Player p = player(zone, 0);
        long[] thresholds = {3_000, 15_000, 40_000, 90_000, 170_000, 340_000, 700_000,
            1_500_000, 15_000_000, 150_000_000, 1_500_000_000, 5 * BILLION, 10 * BILLION,
            15 * BILLION, 18 * BILLION, 20 * BILLION, 25 * BILLION, 30 * BILLION,
            35 * BILLION, 40 * BILLION, 50 * BILLION, 55 * BILLION};
        for (int i = 0; i < thresholds.length; i++) {
            p.nPoint.power = thresholds[i] - 1;
            check(i, MobExperience.playerLevel(p), "before " + thresholds[i]);
            p.nPoint.power++;
            check(i + 1, MobExperience.playerLevel(p), "at " + thresholds[i]);
        }
        check(15, Service.gI().getCurrLevel(p), "unchanged caption level");
        int[] expected = {10000, 6000, 3000, 1000, 300, 100, 1, 1};
        for (int gap = 0; gap < expected.length; gap++) {
            check(expected[gap], MobExperience.adjust(10000, 12 + gap, 12, 1), "gap " + gap);
        }
        check(10000, MobExperience.adjust(10000, 10, 11, 1), "one level stronger");
        check(2500, MobExperience.adjust(10000, 10, 22, 1), "much stronger");
    }

    private static void byTemplate(Zone zone) {
        Player p = player(zone, 15_000);
        Mob dino = mob(zone, ConstMob.KHUNG_LONG, 2, 200, 50);
        check(500, dino.getTiemNangForPlayer(p, 100), "dinosaur");
        check(1000, dino.getTiemNangForPlayer(p, Long.MAX_VALUE), "overkill");
        check(0, dino.rewardHit(p, 0), "miss");
        check(0, dino.rewardHit(p, -1), "negative");
        check(0, p.nPoint.tiemNang, "miss TN");
        p.nPoint.power = 340_000;
        Mob boar = mob(zone, ConstMob.HEO_RUNG, 6, 1500, 25);
        check(250, boar.getTiemNangForPlayer(p, 100), "boar");
        p.nPoint.power = 15_000_000;
        Mob nappa = mob(zone, ConstMob.NAPPA, 9, 40000, 10);
        check(100, nappa.getTiemNangForPlayer(p, 100), "Nappa");
        nappa.hoiSinh();
        check(100, nappa.getTiemNangForPlayer(p, 100), "same rate on respawn");
        p.charms.tdTriTue = Long.MAX_VALUE;
        check(200, nappa.getTiemNangForPlayer(p, 100), "charm");
        check(10, dino.rewardHit(p, 100), "weak even with charm and x10");
        check(15_000_010, p.nPoint.power, "weak SM");
        check(10, p.nPoint.tiemNang, "weak TN");
        check(0, mob(zone, ConstMob.MAY_DO_SUC_MANH, 1, 2_000_000_000, 0)
                .rewardHit(p, 10000), "disabled template");
    }

    private static void progression(Zone zone) {
        Mob xen = mob(zone, ConstMob.XEN_CON_CAP_1, 11, 200_000, 10);
        Player p = player(zone, 2 * BILLION);
        check(10_000, xen.rewardHit(p, 10000), "Xen same level");
        p.nPoint.power = 5 * BILLION;
        check(6000, xen.rewardHit(p, 10000), "Xen +1");
        p.nPoint.power = 10 * BILLION;
        check(3000, xen.rewardHit(p, 10000), "Xen +2");
        p.nPoint.power = 20 * BILLION;
        p.nPoint.tiemNang = 0;
        xen.rewardHit(p, 10000);
        check(80, p.nPoint.tiemNang, "Xen +5 and existing 80% milestone");
        check(20 * BILLION + 80, p.nPoint.power, "TN equals SM");
        Mob xenSix = mob(zone, ConstMob.XEN_CON_CAP_6, 16, 450_000, 10);
        xenSix.rewardHit(p, 10000);
        check(8080, p.nPoint.tiemNang, "Xen 6 at 20 billion gives 8000");
        p.nPoint.power = 25 * BILLION;
        check(10, xen.rewardHit(p, 10000), "Xen +6");
        p.nPoint.power = 40 * BILLION;
        Mob cold = mob(zone, ConstMob.ABO, 20, 1_400_000, 10);
        cold.rewardHit(p, 10000);
        check(40 * BILLION + 4000, p.nPoint.power, "Cold and existing 40% milestone");
        p.nPoint.power = NPoint.MAX_POWER - 2;
        p.nPoint.tiemNang = 0;
        cold.rewardHit(p, 10000);
        check(NPoint.MAX_POWER, p.nPoint.power, "power cap");
        check(2, p.nPoint.tiemNang, "TN capped");
        check(0, cold.rewardHit(p, 10000), "at cap");
    }

    private static void sharing(Zone zone) {
        Mob xen = mob(zone, ConstMob.XEN_CON_CAP_1, 11, 200_000, 10);
        Player p = player(zone, 25 * BILLION);
        Pet pet = p.pet = new Pet(p);
        pet.zone = zone;
        pet.nPoint.power = 2 * BILLION;
        xen.rewardHit(pet, 10000);
        check(20000, pet.nPoint.tiemNang, "pet x2");
        check(10, p.nPoint.tiemNang, "master cannot bypass gap");
        p.nPoint.power = 2 * BILLION;
        xen.rewardHit(pet, 10000);
        check(10010, p.nPoint.tiemNang, "normal master share");
        pet.status = Pet.FUSION;
        xen.rewardHit(pet, 10000);
        check(40000, pet.nPoint.tiemNang, "fusion leaves pet unchanged");
        check(20010, p.nPoint.tiemNang, "fusion pays player");
        Service.gI().addSMTN(p, (byte) 2, 10000, false);
        check(30010, p.nPoint.tiemNang, "non-mob reward");
    }

    private static void weakMobSharing(Zone zone) {
        Player master = player(zone, 20 * BILLION);
        Pet pet = master.pet = new Pet(master);
        pet.zone = zone;
        pet.nPoint.power = 1_000_000;
        Mob snail = mob(zone, ConstMob.OC_MUON_HON, 7, 3000, 25);
        snail.rewardHit(pet, 1000);
        check(500, pet.nPoint.tiemNang, "level 7 pet at x1");
        check(1, master.nPoint.tiemNang, "level 16 master");
        Mob island = mob(zone, ConstMob.OC_MUON_HON, 1, 2000, 25);
        island.rewardHit(pet, 1000);
        check(501, pet.nPoint.tiemNang, "weak mob pet gain");
        check(2, master.nPoint.tiemNang, "one point even when half rounds down");
        check(20 * BILLION + 2, master.nPoint.power, "master power");
        island.rewardHit(pet, 0);
        check(2, master.nPoint.tiemNang, "no share on miss");
        master.nPoint.power = 700_000;
        island.rewardHit(pet, 1000);
        check(3, master.nPoint.tiemNang, "exactly six levels above mob");
        master.nPoint.power = 340_000;
        island.rewardHit(pet, 1000);
        check(3, master.nPoint.tiemNang, "normal rounding at gap five");
        master.nPoint.power = NPoint.MAX_POWER;
        island.rewardHit(pet, 1000);
        check(3, master.nPoint.tiemNang, "capped master");
    }

    private static void minimumExp(Zone zone) {
        Player p = player(zone, 20 * BILLION);
        Pet pet = p.pet = new Pet(p);
        pet.zone = zone;
        pet.nPoint.power = 1_000_000;
        Mob island = mob(zone, ConstMob.OC_MUON_HON, 1, 2000, 25);
        Mob south = mob(zone, ConstMob.OC_MUON_HON, 7, 3000, 25);
        for (int rate : new int[]{1, 2, 3, 10, 127, 1}) {
            Manager.RATE_EXP_SERVER = (byte) rate;
            long masterBefore = p.nPoint.power;
            long petBefore = pet.nPoint.power;
            p.nPoint.tiemNang = pet.nPoint.tiemNang = 0;
            check(rate, island.getTiemNangForPlayer(p, 1000), "preview");
            island.rewardHit(p, 1000);
            check(rate, p.nPoint.tiemNang, "master direct");
            island.rewardHit(pet, 1000);
            check(rate, pet.nPoint.tiemNang, "pet minimum");
            check(2L * rate, p.nPoint.tiemNang, "master minimum share");
            south.rewardHit(pet, 1000);
            island.rewardHit(pet, 0);
            check(501L * rate, pet.nPoint.power - petBefore, "normal pet and minimum");
            check(3L * rate, p.nPoint.power - masterBefore, "share at 20 billion");
            check(3L * rate, p.nPoint.tiemNang, "TN at 20 billion");
        }
        Manager.RATE_EXP_SERVER = 10;
        p.nPoint.power = NPoint.MAX_POWER - 2;
        island.rewardHit(pet, 1000);
        check(NPoint.MAX_POWER, p.nPoint.power, "minimum respects cap");
        Manager.RATE_EXP_SERVER = 1;
    }

    private static void originalDungeonRewards() {
        for (int id : new int[]{53, 62, 135, 138, 141}) {
            Zone z = zone(id);
            if (id >= 135) z.dungeonLevel = 1;
            Mob target = mob(z, ConstMob.LINH_DOC_NHAN, 8, 40000, 25);
            Player p = player(z, 55 * BILLION);
            Pet pet = p.pet = new Pet(p);
            pet.zone = z;
            pet.nPoint.limitPower = NPoint.MAX_LIMIT;
            pet.nPoint.power = 55 * BILLION;
            for (int rate : new int[]{1, 2, 10}) {
                Manager.RATE_EXP_SERVER = (byte) rate;
                int preview = id == 141 ? rate : 2 * rate;
                int gain = id == 141 ? rate : Math.max(1, preview / 10);
                long before = p.nPoint.power;
                long tnBefore = p.nPoint.tiemNang;
                long petBefore = pet.nPoint.power;
                check(0, target.rewardHit(p, 0), "miss " + id);
                check(preview, target.getTiemNangForPlayer(p, 1000), "preview " + id);
                target.rewardHit(p, 1000);
                check(gain, p.nPoint.power - before, "direct " + id);
                target.rewardHit(pet, 1000);
                check(id == 141 ? rate : Math.max(1, 2 * preview / 10), pet.nPoint.power - petBefore, "pet " + id);
                check(2 * gain, p.nPoint.power - before, "share " + id);
                check(2 * gain, p.nPoint.tiemNang - tnBefore, "TN " + id);
                Player sameLevel = player(z, id == 141 ? 2 * BILLION : 2_000_000);
                target.rewardHit(sameLevel, 1000);
                check((id == 141 ? 250 : 1632) * rate, sameLevel.nPoint.tiemNang, "base " + id);
                if (id != 141) {
                    Player master = player(z, 20 * BILLION);
                    Pet low = master.pet = new Pet(master);
                    low.zone = z;
                    low.nPoint.power = 2_000_000;
                    target.rewardHit(low, 1000);
                    long base = 1632L * rate;
                    check(2 * base, low.nPoint.tiemNang, "original pet " + id);
                    check(base * 80 / 100, master.nPoint.tiemNang, "original share " + id);
                }
            }
        }
        Manager.RATE_EXP_SERVER = 1;
    }

    private static void summon(Zone zone) {
        Player p = player(zone, 2 * BILLION);
        Skill skill = new Skill();
        skill.template = new SkillTemplate();
        skill.template.id = Skill.DE_TRUNG;
        skill.point = 1;
        p.playerSkill.skills.add(skill);
        p.playerSkill.skillSelect = skill;
        p.nPoint.dame = 1000;
        MobMe summon = new MobMe(p);
        Mob xen = mob(zone, ConstMob.XEN_CON_CAP_1, 11, 200_000, 10);
        summon.attack(null, xen, true);
        check(0, p.nPoint.tiemNang, "summon miss");
        check(200000, xen.point.hp, "summon miss HP");
        summon.attack(null, xen, false);
        check(300, p.nPoint.tiemNang, "summon hit");
        check(199700, xen.point.hp, "summon hit HP");
    }

    private static void largeHit(Zone zone) {
        class Receiver extends Player {
            long received;

            @Override
            public void sendMessage(Message message) {
                if (message.command == -3) {
                    ByteBuffer data = ByteBuffer.wrap(message.getData());
                    check(2, data.get(), "TNSM packet");
                    int amount = data.getInt();
                    if (amount <= 0) {
                        throw new AssertionError("non-positive TNSM packet");
                    }
                    received += amount;
                }
            }
        }
        Receiver p = new Receiver();
        p.isPlayer = true;
        p.zone = zone;
        p.nPoint.power = 2 * BILLION;
        p.nPoint.limitPower = NPoint.MAX_LIMIT;
        Mob pirate = mob(zone, ConstMob.LINH_DOC_NHAN, 8, Integer.MAX_VALUE, 25);
        zone.dungeonLevel = 1;
        pirate.rewardHit(p, 1_000_000_000L);
        check(8_898_433_240L, p.nPoint.tiemNang, "large reward");
        check(p.nPoint.tiemNang, p.received, "client and server agree");
    }

    private static void dungeonLevelGaps() {
        Manager.RATE_EXP_SERVER = 1;
        long[] powers = {2_000_000, 2 * BILLION, 10 * BILLION, 20 * BILLION, 30 * BILLION, 40 * BILLION, 55 * BILLION};
        long[] gains = {160800, 89332, 61846, 49476, 37107, 1, 1};
        for (int id : new int[]{53, 135}) {
            Zone z = zone(id);
            Mob target = mob(z, ConstMob.LINH_DOC_NHAN, 8, 1_000_000, 25);
            for (int i = 0; i < powers.length; i++) {
                Player p = player(z, powers[i]);
                target.rewardHit(p, 100_000);
                check(gains[i], p.nPoint.tiemNang, "TN " + id + " power " + powers[i]);
                check(gains[i], p.nPoint.power - powers[i], "SM " + id + " power " + powers[i]);
            }
        }
    }

    public static void main(String[] args) {
        Manager.RATE_EXP_SERVER = 10;
        Manager.NCLASS.addAll(List.of(new NClass(), new NClass(), new NClass()));
        Zone zone = zone(1);
        levels(zone);
        byTemplate(zone);
        progression(zone);
        sharing(zone);
        summon(zone);
        Mob prison = mob(zone(155), ConstMob.KHI_LONG_XANH, 1, 2_000_000, 10);
        check(20, MobExperience.mobLevel(prison), "prison");
        Zone dungeon = zone(141);
        Mob pirate = mob(dungeon, ConstMob.LINH_DOC_NHAN, 8, Integer.MAX_VALUE, 25);
        dungeon.dungeonLevel = 1;
        check(11, MobExperience.mobLevel(pirate), "dungeon 1");
        dungeon.dungeonLevel = 110;
        check(22, MobExperience.mobLevel(pirate), "dungeon 110");
        check(5_368_709_110L, pirate.getTiemNangForPlayer(player(dungeon, 55 * BILLION),
                Integer.MAX_VALUE), "long reward on snake way");
        largeHit(zone(135));
        Manager.RATE_EXP_SERVER = 1;
        weakMobSharing(zone(5));
        minimumExp(zone(5));
        originalDungeonRewards();
        dungeonLevelGaps();
        System.out.println("PASS MobExperienceTest");
    }
}
