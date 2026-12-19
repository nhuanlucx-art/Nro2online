package nro.models.boss.Broly;

import nro.models.boss.Boss;
import nro.models.boss.BossData;
import nro.models.consts.BossType;
import nro.models.consts.ConstPlayer;
import nro.models.player.Location;
import nro.models.player.Pet;
import nro.models.player.Player;
import nro.models.services.SkillService;
import nro.models.utils.SkillUtil;
import nro.models.utils.Util;

abstract class BrolyBoss extends Boss {
    private static final int ATTACK_RADIUS = 200;
    private final int attackInterval;

    BrolyBoss(int id, int attackInterval, BossData data) throws Exception {
        super(BossType.BROLY, id, data);
        this.attackInterval = attackInterval;
    }

    private boolean canTarget(Player target) {
        if (target == null || zone == null || target.zone != zone || target.beforeDispose
                || target.nPoint == null || target.isDie() || target.maBuHold != null || target.isMabuHold
                || (target.effectSkin != null && target.effectSkin.isVoHinh)
                || (target instanceof Pet pet && pet.master == this)) {
            return false;
        }
        Location from = location;
        Location to = target.location;
        if (from == null || to == null) {
            return false;
        }
        // So sánh trực tiếp để không làm tròn khoảng cách lớn hơn 200 xuống 200.
        long dx = (long) from.x - to.x;
        long dy = (long) from.y - to.y;
        return dx * dx + dy * dy <= ATTACK_RADIUS * ATTACK_RADIUS;
    }

    @Override
    public Player getPlayerAttack() {
        if (canTarget(playerTarger) && !Util.canDoWithTime(lastTimeTargetPlayer, timeTargetPlayer)) {
            return playerTarger;
        }
        playerTarger = null;
        if (zone == null) {
            return null;
        }
        // Chọn ngẫu nhiên trong các mục tiêu gần, bỏ khóa ngay khi mục tiêu ra ngoài.
        int count = 0;
        for (Player candidate : zone.getNotBosses().toArray(Player[]::new)) {
            if (canTarget(candidate) && Util.nextInt(++count) == 0) {
                playerTarger = candidate;
            }
        }
        if (playerTarger != null) {
            lastTimeTargetPlayer = System.currentTimeMillis();
            timeTargetPlayer = Util.nextInt(5000, 7000);
        }
        return playerTarger;
    }

    protected abstract void tangChiSo();

    @Override
    public void attack() {
        if (typePk != ConstPlayer.PK_ALL || !Util.canDoWithTime(lastTimeAttack, attackInterval)) {
            return;
        }
        lastTimeAttack = System.currentTimeMillis();
        Player target = getPlayerAttack();
        if (target == null) {
            return;
        }
        playerSkill.skillSelect = playerSkill.skills.get(Util.nextInt(7, playerSkill.skills.size() - 1));
        if (Util.getDistance(this, target) > getRangeCanAttackWithSkillSelect()) {
            if (Util.isTrue(1, 2) && canTarget(target)) {
                moveToPlayer(target);
            }
            return;
        }
        if (Util.isTrue(5, 20)) {
            if (SkillUtil.isUseSkillChuong(this)) {
                moveTo(target.location.x + Util.getOne(-1, 1) * Util.nextInt(20, 200),
                        Util.nextInt(10) % 2 == 0 ? target.location.y : target.location.y - Util.nextInt(0, 70));
            } else {
                moveTo(target.location.x + Util.getOne(-1, 1) * Util.nextInt(10, 40),
                        Util.nextInt(10) % 2 == 0 ? target.location.y : target.location.y - Util.nextInt(0, 50));
            }
        }
        // Sau khi di chuyển, mục tiêu có thể đã ở ngoài tầm kể cả với chiêu chưởng.
        if (!canTarget(target)) {
            playerTarger = null;
            return;
        }
        if (Util.isTrue(1, 100)) {
            playerSkill.skillSelect = playerSkill.skills.get(Util.nextInt(0, 6));
            tangChiSo();
        }
        SkillService.gI().useSkill(this, target, null, -1, null);
        checkPlayerDie(target);
    }
}
