package nro.models.boss.Cold;


import nro.models.boss.Boss;
import nro.models.boss.BossID;
import nro.models.boss.BossesData;
import nro.models.consts.ConstTaskBadges;
import nro.models.item.Item;
import nro.models.map.ItemMap;
import nro.models.player.Player;
import nro.models.services.ItemService;
import nro.models.services.Service;
import nro.models.task.BadgesTaskService;
import nro.models.utils.Util;

public class Cooler extends Boss {

    private long st;
    private boolean divineGearRolled;
    private boolean dragonBallDropped;

    public Cooler() throws Exception {
        super(BossID.COOLER, BossesData.COOLER, BossesData.COOLER_2);
    }

    @Override
    public void reward(Player plKill) {
        BadgesTaskService.updateCountBagesTask(plKill, ConstTaskBadges.TRUM_SAN_BOSS, 1);
        int x = this.location.x;
        int y = this.zone.map.yPhysicInTop(x, this.location.y - 24);
        int drop = 190; // 100% rơi item ID 190
        int quantity = Util.nextInt(20000, 30000);
        ItemMap itemMap = new ItemMap(this.zone, drop, quantity, x, y, plKill.id);
        Item item = ItemService.gI().createNewItem((short) drop);
        Service.gI().dropItemMap(zone, itemMap);
        // Giữ nhánh 20% để không tăng tỉ lệ ngọc rồng. Chỉ 2% rơi đồ Thần Linh.
        int rewardRoll = Util.nextInt(100);
        if (!this.divineGearRolled && rewardRoll < 20) {
            this.divineGearRolled = true;
            if (rewardRoll < 2) {
                ItemMap thanLinh = ItemService.gI().randDoTLBoss(this.zone, 1, x, y, plKill.id);
                if (thanLinh != null) {
                    thanLinh.options.add(new Item.ItemOption(107, Util.nextInt(0, 5)));
                    Service.gI().dropItemMap(zone, thanLinh);
                }
            }
        } else if (!this.dragonBallDropped && Util.isTrue(80, 100)) {
            int[] dropItems = {16, 17, 927};
            int dropOptional = dropItems[Util.nextInt(0, dropItems.length - 1)];
            ItemMap optionalItemMap = new ItemMap(this.zone, dropOptional,
                    dropOptional == 927 ? 1 : Util.nextInt(1, 3), x, y, plKill.id);
            Service.gI().dropItemMap(zone, optionalItemMap);
            this.dragonBallDropped = true;
        }
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (!this.isDie()) {
            if (Util.isTrue(10, 1000)) {
                this.chat("Xí hụt");
                return 0;
            }
            damage = this.nPoint.subDameInjureWithDeff(damage);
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
    public void joinMap() {
        if (this.currentLevel == 0) {
            this.divineGearRolled = false;
            this.dragonBallDropped = false;
        }
        super.joinMap();
        st = System.currentTimeMillis();
//        System.out.println("Cooler join map" + this.zone.map.mapId + " Zone: " + this.zone.zoneId);
    }

    @Override
    public void autoLeaveMap() {
        if (Util.canDoWithTime(st, 900000)) {
            this.leaveMapNew();
        }
        if (this.zone != null && this.zone.getNumOfPlayers() > 0) {
            st = System.currentTimeMillis();
        }
    }

}
