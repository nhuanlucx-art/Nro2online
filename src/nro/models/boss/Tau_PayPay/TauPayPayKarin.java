package nro.models.boss.Tau_PayPay;

import nro.models.boss.Boss;
import nro.models.boss.BossData;
import nro.models.boss.BossID;
import nro.models.consts.BossStatus;
import nro.models.consts.BossType;
import nro.models.consts.ConstItem;
import nro.models.consts.ConstMap;
import nro.models.consts.ConstPlayer;
import nro.models.consts.ConstTask;
import nro.models.item.Item;
import nro.models.map.Zone;
import nro.models.player.Player;
import nro.models.services.ItemService;
import nro.models.services.SkillService;
import nro.models.services.TaskService;
import nro.models.skill.Skill;
import nro.models.utils.Util;

public final class TauPayPayKarin extends Boss {

    private long respawnAt;
    private long nextKameAt;
    private int kameLevel;

    public TauPayPayKarin(Zone home) throws Exception {
        this(home, ItemService.gI().createNewItem((short) ConstItem.CAI_TRANG_TAU_PAY_PAY));
    }

    private TauPayPayKarin(Zone home, Item costume) throws Exception {
        // OtherBossManager updates every 150 ms, fast enough for Dragon level 1.
        super(BossType.PHOBAN, BossID.TAU_PAY_PAY_RUNG_KARIN - home.zoneId, true, false, new BossData(
                "Tàu Pảy Pảy", ConstPlayer.TRAI_DAT,
                new short[]{(short) costume.template.head, (short) costume.template.body,
                    (short) costume.template.leg, -1, -1, -1},
                1, new int[]{1000}, new int[]{ConstMap.RUNG_KARIN},
                new int[][]{
                    {Skill.DRAGON, 1},
                    {Skill.KAMEJOKO, 1}, {Skill.KAMEJOKO, 2}, {Skill.KAMEJOKO, 3},
                    {Skill.KAMEJOKO, 4}, {Skill.KAMEJOKO, 5}, {Skill.KAMEJOKO, 6}, {Skill.KAMEJOKO, 7}
                }, new String[0], new String[0], new String[0], 10));
        while (inventory.itemsBody.size() < 11) {
            inventory.itemsBody.add(ItemService.gI().createItemNull());
        }
        inventory.itemsBody.set(5, costume);
        zoneFinal = home;
    }

    public boolean canBeHitBy(Player attacker) {
        return attacker != null && attacker.isPl() && zone != null && attacker.zone == zone
                && TaskService.gI().getIdTask(attacker) == ConstTask.TASK_8_4;
    }

    @Override
    public synchronized int injured(Player attacker, long damage, boolean piercing, boolean isMobAttack) {
        if (!canBeHitBy(attacker)) {
            return 0;
        }
        return super.injured(attacker, damage, piercing, isMobAttack);
    }

    @Override
    public void die(Player killer) {
        respawnAt = System.currentTimeMillis() + secondsRest * 1000L;
        changeStatus(BossStatus.DIE);
        if (killer != null && !killer.isBot) {
            reward(killer);
        }
    }

    @Override
    public void rest() {
        // Count from death, including the time spent leaving the map.
        if (System.currentTimeMillis() < respawnAt) {
            return;
        }
        playerTarger = null;
        nextKameAt = 0;
        kameLevel = 1;
        respawn();
        joinMap();
    }

    @Override
    public void attack() {
        Player target = getPlayerAttack();
        if (target == null || target.isDie() || target.zone != zone || isDie()) {
            return;
        }
        long now = System.currentTimeMillis();
        int distance = Util.getDistance(this, target);
        Skill dragon = playerSkill.skills.get(0);
        if (distance <= Skill.RANGE_ATTACK_CHIEU_CHUONG && now >= nextKameAt) {
            Skill kame = playerSkill.skills.get(kameLevel);
            playerSkill.skillSelect = kame;
            if (SkillService.gI().useSkill(this, target, null, -1, null)) {
                // The seven levels share the cooldown of the last cast.
                nextKameAt = System.currentTimeMillis() + kame.coolDown;
                kameLevel = kameLevel == 7 ? 1 : kameLevel + 1;
            }
        } else if (distance > Skill.RANGE_ATTACK_CHIEU_DAM) {
            moveToPlayer(target);
        } else if (now - dragon.lastTimeUseThisSkill >= dragon.coolDown) {
            playerSkill.skillSelect = dragon;
            SkillService.gI().useSkill(this, target, null, -1, null);
        }
    }
}
