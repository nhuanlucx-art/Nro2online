package nro.models.boss.Broly;

import java.util.ArrayList;
import java.util.List;
import nro.models.boss.Boss;
import nro.models.boss.Boss_Manager.BrolyManager;
import nro.models.boss.BossData;
import nro.models.consts.AppearType;
import nro.models.consts.BossStatus;
import nro.models.consts.ConstMap;
import nro.models.consts.ConstPlayer;
import nro.models.map.Map;
import nro.models.map.Zone;
import nro.models.player.Player;
import nro.models.services.PetService;
import nro.models.services.SkillService;
import nro.models.map.service.ChangeMapService;
import nro.models.skill.Skill;
import nro.models.utils.Logger;
import nro.models.utils.Util;

public final class SuperBroly extends BrolyBoss {

    public enum SpawnType {
        SCHEDULED, TRANSFORMATION, ADMIN
    }

    static final int MAX_HP = 16_070_777;
    private static final long STAY_MS = 60 * 60_000L;
    private final int number;
    private final SpawnType spawnType;
    private long arrivedAt;
    private long lastPlayerAt;

    public static boolean allowsMap(Map map) {
        if (map == null || map.type != ConstMap.MAP_NORMAL
                || map.planetId < ConstPlayer.TRAI_DAT || map.planetId > ConstPlayer.XAYDA) {
            return false;
        }
        // Theo thứ tự mở nhiệm vụ, ba map đầu Namếc là 8, 9, 11.
        return switch (map.mapId) {
            case ConstMap.RUNG_XUONG, ConstMap.DAO_KAME, ConstMap.DONG_KARIN,
                    ConstMap.RUNG_BAMBOO, ConstMap.RUNG_DUONG_XI, ConstMap.NAM_KAME, ConstMap.DAO_BULONG,
                    ConstMap.THUNG_LUNG_NAMEC, ConstMap.VUC_MAIMA, ConstMap.DAO_GURU,
                    ConstMap.NUI_HOA_VANG, ConstMap.NUI_HOA_TIM, ConstMap.NAM_GURU, ConstMap.DONG_NAM_GURU,
                    ConstMap.RUNG_THONG_XAYDA, ConstMap.THANH_PHO_VEGETA,
                    ConstMap.RUNG_CO, ConstMap.RUNG_DA, ConstMap.THUNG_LUNG_DEN, ConstMap.BO_VUC_DEN -> true;
            default -> false;
        };
    }

    public static boolean allowsScheduledZone(Zone zone) {
        return zone.zoneId >= 0 && zone.zoneId <= 9;
    }

    public static boolean spawn(Zone zone, int x, int y, SpawnType type) {
        return spawn(zone, x, y, type, System.currentTimeMillis());
    }

    private static boolean canJoin(Zone zone, SpawnType type, List<Boss> bosses) {
        if (zone == null || !allowsMap(zone.map) || (type == SpawnType.SCHEDULED && !allowsScheduledZone(zone))) {
            return false;
        }
        for (Boss boss : bosses) {
            Zone occupied = boss.zone;
            // Chỉ Broly biến hình tại chỗ mới được cùng map, khác khu.
            if (boss instanceof SuperBroly && occupied != null && occupied.map.mapId == zone.map.mapId
                    && (type != SpawnType.TRANSFORMATION || occupied.zoneId == zone.zoneId)) {
                return false;
            }
        }
        return true;
    }

    public static boolean spawn(Zone zone, int x, int y, SpawnType type, long now) {
        // Boss đăng ký ngay trong hàm khởi tạo. Giữ khóa tới khi vào khu xong.
        BrolyManager manager = BrolyManager.gI();
        synchronized (manager) {
            List<Boss> bosses = manager.getBosses();
            if (!canJoin(zone, type, bosses)) {
                return false;
            }
            List<Integer> numbers = new ArrayList<>(100);
            for (int i = 1; i <= 100; i++) {
                numbers.add(i);
            }
            for (Boss boss : bosses) {
                if (boss instanceof SuperBroly other) {
                    numbers.remove(Integer.valueOf(other.number));
                }
            }
            if (numbers.isEmpty()) {
                return false;
            }
            SuperBroly boss = null;
            try {
                int number = numbers.get(Util.nextInt(numbers.size()));
                boss = new SuperBroly(zone, x, y, number, type);
                boss.respawn();
                boss.joinMap(now);
                return true;
            } catch (Exception e) {
                if (boss != null) {
                    boss.leaveMap();
                }
                Logger.logException(SuperBroly.class, e);
                return false;
            }
        }
    }

    private SuperBroly(Zone zone, int x, int y, int number, SpawnType type) throws Exception {
        super(createUniqueBossId(), type == SpawnType.ADMIN ? 1000 : 100, new BossData(
                "Super Broly " + number, //name
                ConstPlayer.XAYDA, //gender
                new short[]{294, 295, 296, -1, -1, -1}, //outfit {head, body, leg, bag, aura, eff}
                100, //dame
                new int[]{type == SpawnType.ADMIN ? MAX_HP : Util.nextInt(1_500_000, MAX_HP)}, //hp
                new int[]{zone.map.mapId}, //map join
                new int[][]{
                    {Skill.TAI_TAO_NANG_LUONG, 1, 1000}, {Skill.TAI_TAO_NANG_LUONG, 2, 1000}, {Skill.TAI_TAO_NANG_LUONG, 3, 1000}, {Skill.TAI_TAO_NANG_LUONG, 4, 1000}, {Skill.TAI_TAO_NANG_LUONG, 5, 1000}, {Skill.TAI_TAO_NANG_LUONG, 6, 1000}, {Skill.TAI_TAO_NANG_LUONG, 7, 1000},
                    {Skill.DRAGON, 1, 1000}, {Skill.DRAGON, 2, 1000}, {Skill.DRAGON, 3, 1000}, {Skill.DRAGON, 4, 1000}, {Skill.DRAGON, 5, 1000}, {Skill.DRAGON, 6, 1000}, {Skill.DRAGON, 7, 1000},
                    {Skill.DEMON, 1, 1000}, {Skill.DEMON, 2, 1000}, {Skill.DEMON, 3, 1000}, {Skill.DEMON, 4, 1000}, {Skill.DEMON, 5, 1000}, {Skill.DEMON, 6, 1000}, {Skill.DEMON, 7, 1000},
                    {Skill.GALICK, 1, 1000}, {Skill.GALICK, 2, 1000}, {Skill.GALICK, 3, 1000}, {Skill.GALICK, 4, 1000}, {Skill.GALICK, 5, 1000}, {Skill.GALICK, 6, 1000}, {Skill.GALICK, 7, 1000},
                    {Skill.KAMEJOKO, 1, 1000}, {Skill.KAMEJOKO, 2, 1000}, {Skill.KAMEJOKO, 3, 1000}, {Skill.KAMEJOKO, 4, 1000}, {Skill.KAMEJOKO, 5, 1000}, {Skill.KAMEJOKO, 6, 1000}, {Skill.KAMEJOKO, 7, 1000},
                    {Skill.MASENKO, 1, 1000}, {Skill.MASENKO, 2, 1000}, {Skill.MASENKO, 3, 1000}, {Skill.MASENKO, 4, 1000}, {Skill.MASENKO, 5, 1000}, {Skill.MASENKO, 6, 1000}, {Skill.MASENKO, 7, 1000},
                    {Skill.ANTOMIC, 1, 1000}, {Skill.ANTOMIC, 2, 1000}, {Skill.ANTOMIC, 3, 1000}, {Skill.ANTOMIC, 4, 1000}, {Skill.ANTOMIC, 5, 1000}, {Skill.ANTOMIC, 6, 1000}, {Skill.ANTOMIC, 7, 1000},}, //skill
                new String[]{}, //text chat 1
                new String[]{"|-1|Haha! ta sẽ giết hết các ngươi",
                    "|-1|Sức mạnh của ta là tuyệt đối",
                    "|-1|Vào hết đây!!!",}, //text chat 2
                new String[]{"|-1|Các ngươi giỏi lắm. Ta sẽ quay lại."}, //text chat 3
                AppearType.CALL_BY_ANOTHER
        ));
        this.zone = zone;
        this.location.x = x;
        this.location.y = y;
        this.number = number;
        this.spawnType = type;
    }

    private static int createUniqueBossId() {
        while (true) {
            int candidate = Util.randomBossId();
            if (candidate >= 0) {
                continue;
            }
            boolean alreadyUsed = false;
            for (Boss boss : BrolyManager.gI().getBosses()) {
                if (boss.id == candidate) {
                    alreadyUsed = true;
                    break;
                }
            }
            if (!alreadyUsed) {
                return candidate;
            }
        }
    }

    @Override
    public void reward(Player plKill) {
        if (plKill.pet == null) {
            PetService.gI().createNormalPet(plKill);
        }
    }

    @Override
    public void joinMap() {
        joinMap(System.currentTimeMillis());
    }

    private void joinMap(long now) {
        this.nPoint.dame = this.nPoint.hpMax / 100;
        this.nPoint.crit = Util.nextInt(50);
        ChangeMapService.gI().changeMap(this, this.zone, this.location.x, this.location.y);
        this.changeStatus(BossStatus.CHAT_S);
        this.notifyJoinMap();
        if (this.spawnType != SpawnType.ADMIN) {
            PetService.gI().createNormalPet(this);
        }
        arrivedAt = lastPlayerAt = now;
    }

    @Override
    public void update() {
        update(System.currentTimeMillis());
    }

    public void update(long now) {
        // Tính từ lúc vào khu, kể cả khi có người chơi hoặc đang bị khống chế.
        if (spawnType != SpawnType.ADMIN && now - arrivedAt >= STAY_MS) {
            synchronized (this) {
                if (zone != null && !isDie()
                        && (bossStatus == BossStatus.ACTIVE || bossStatus == BossStatus.CHAT_S || bossStatus == BossStatus.AFK)) {
                    leaveMap();
                    return;
                }
            }
        }
        super.update();
    }

    @Override
    public void autoLeaveMap() {
        if (spawnType != SpawnType.ADMIN) {
            return;
        }
        if (Util.canDoWithTime(lastPlayerAt, 300_000)) {
            this.leaveMap();
        }
        if (this.zone != null && this.zone.getNumOfPlayers() > 0) {
            lastPlayerAt = System.currentTimeMillis();
        }
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (!this.isDie()) {
            if (!piercing && Util.isTrue(this.nPoint.tlNeDon, 1000)) {
                this.chat("Xí hụt");
                return 0;
            }
            if (Util.isTrue(1, 30)) {
                this.playerSkill.skillSelect = this.playerSkill.skills.get(Util.nextInt(0, 6));
                this.tangChiSo();
                SkillService.gI().useSkill(this, null, null, -1, null);
            }
            damage = this.nPoint.subDameInjureWithDeff(damage);
            if (!piercing
                    && plAtt.playerSkill.skillSelect.template.id != Skill.TU_SAT
                    && plAtt.playerSkill.skillSelect.template.id != Skill.QUA_CAU_KENH_KHI
                    && plAtt.playerSkill.skillSelect.template.id != Skill.MAKANKOSAPPO
                    && damage > this.nPoint.hpMax / 100) {
                damage = this.nPoint.hpMax / 100;
            }
            this.nPoint.subHP(damage);
            if (isDie()) {
                this.setDie(plAtt);
                die(plAtt);
            }
            return (int) damage;
        } else {
            return 0;
        }
    }

    @Override
    protected void tangChiSo() {
        int hpMax = this.nPoint.hpMax;
        int rand = Util.nextInt(80, 100);
        hpMax = Math.min(MAX_HP, hpMax + hpMax / rand);
        this.nPoint.hpMax = hpMax;
        this.nPoint.dame = hpMax / 10;
    }

    @Override
    public void leaveMap() {
        ChangeMapService.gI().exitMap(this);
        if (this.pet != null) {
            ChangeMapService.gI().exitMap(this.pet);
        }
        this.lastZone = null;
        this.lastTimeRest = System.currentTimeMillis();
        this.changeStatus(BossStatus.REST);
        BrolyManager.gI().removeBoss(this);
        this.dispose();
    }
}
