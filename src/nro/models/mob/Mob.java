package nro.models.mob;

import nro.models.services.InventoryService;
import nro.models.services.Service;
import nro.models.services.TaskService;
import nro.models.map.service.ItemMapService;
import nro.models.consts.ConstMap;
import nro.models.consts.ConstMob;
import nro.models.event.EventManager;
import nro.models.event_list.Christmas;
import nro.models.consts.ConstTask;
import nro.models.consts.ConstItem;
import nro.models.consts.ConstPlayer;
import nro.models.item.Item;
import nro.models.map.ItemMap;
import java.util.List;
import nro.models.map.Zone;
import nro.models.player.Location;
import nro.models.player.Pet;
import nro.models.player.Player;
import nro.models.network.Message;
import java.io.IOException;
import nro.models.server.Maintenance;
import nro.models.server.Manager;
import nro.models.utils.Util;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import nro.models.consts.ConstTaskBadges;
import nro.models.services.AchievementService;
import nro.models.services_dungeon.TrainingService;
import nro.models.services.ChatGlobalService;
import nro.models.services.ItemService;
import nro.models.map.service.MapService;
import nro.models.skill.Skill;
import nro.models.task.BadgesTaskService;
import nro.models.utils.TimeUtil;

public class Mob {

    public int id;
    public Zone zone;
    public int tempId;
    public String name;
    public byte level;
    private int mapId;

    public List<Player> temporaryEnemies = new ArrayList<>();
    public final Map<Long, Long> damageMap = new HashMap<>();

    public MobPoint point;
    public MobEffectSkill effectSkill;
    public Location location;
    public Player lastAttacker;

    public byte pDame;
    public int pTiemNang;
    private long maxTiemNang = Long.MAX_VALUE;

    public long lastTimeDie;
    public int lvMob = 0;
    public int status = 5;
    public int type = 1;

    public long lastTimeAttackPlayer;
    public long timeAttack = 2000;
    public long lastTimePhucHoi = System.currentTimeMillis();
    public long lastTimeSendEffect = System.currentTimeMillis();

    public Mob(Mob mob) {
        this.point = new MobPoint(this);
        this.effectSkill = new MobEffectSkill(this);
        this.location = new Location();
        this.id = mob.id;
        this.tempId = mob.tempId;
        this.level = mob.level;
        this.point.setHpFull(mob.point.getHpFull());
        this.point.sethp(this.point.getHpFull());
        this.location.x = mob.location.x;
        this.location.y = mob.location.y;
        this.pDame = mob.pDame;
        this.pTiemNang = mob.pTiemNang;
        this.type = mob.type;
        this.setTiemNang();
        if (this.tempId == 118) {
            this.type = 1; // loại mob thường
            this.status = 5; // trạng thái đứng rảnh
            this.timeAttack = 1500; // thời gian delay giữa các đòn đánh
        }
    }

    public Mob() {
        this.point = new MobPoint(this);
        this.effectSkill = new MobEffectSkill(this);
        this.location = new Location();
        if (this.tempId == 118) {
            this.type = 1;
            this.status = 5;
            this.timeAttack = 1500;
        }
    }

    public void setTiemNang() {
        // Tỷ lệ cố định theo mob_template.percent_tiem_nang, kể cả khi hồi sinh.
        this.maxTiemNang = (long) this.point.getHpFull() * this.pTiemNang / 100;
    }

    public boolean isDie() {
        return this.point.gethp() <= 0;
    }

    public void setDie() {
        this.lastTimePhucHoi = System.currentTimeMillis();
        this.lastTimeDie = System.currentTimeMillis();
    }

    private boolean isKaioKaiokenSetActive(Player player) {
        return player != null
                && player.setClothes != null
                && player.setClothes.thanVuTruKaio >= 5
                && player.playerSkill != null
                && player.playerSkill.skillSelect != null
                && player.playerSkill.skillSelect.template != null
                && player.playerSkill.skillSelect.template.id == Skill.KAIOKEN;
    }

    public void addTemporaryEnemies(Player pl) {
        if (pl != null && !temporaryEnemies.contains(pl)) {
            temporaryEnemies.add(pl);
        }
    }

    public void injured(Player plAtt, long damage, boolean dieWhenHpFull) {
        if (damage < 0) {
            return;
        }
        if (!this.isDie()) {
            if (damage >= this.point.hp) {
                damage = this.point.hp;
            }
            if (!dieWhenHpFull) {
                if (this.zone.map.mapId != 164) {
                    if (this.point.hp == this.point.maxHp && damage >= this.point.hp) {
                        damage = this.point.hp - 1;
                    }
                    if (this.tempId == ConstMob.MOC_NHAN || this.tempId == ConstMob.BU_NHIN_MA_QUAI) {
                        long maxDamage = this.point.maxHp / 10;
                        if (isKaioKaiokenSetActive(plAtt)) {
                            maxDamage += maxDamage * 30 / 100;
                        }
                        if (damage > maxDamage) {
                            damage = maxDamage;
                        }
                    }
                }
            }
            if (damage > 0 && MapService.gI().isMapKhiGasHuyDiet(this.zone.map.mapId)) {
                boolean mob76Die = true;
                for (Mob mob : this.zone.mobs) {
                    if (!mob.isDie() && mob.tempId == ConstMob.CO_MAY_HUY_DIET) {
                        mob76Die = false;
                        break;
                    }
                }
                if (!mob76Die && plAtt != null && plAtt.playerSkill != null && plAtt.playerSkill.skillSelect != null) {
                    switch (plAtt.playerSkill.skillSelect.template.id) {
                        case Skill.LIEN_HOAN, Skill.ANTOMIC, Skill.MASENKO, Skill.KAMEJOKO ->
                            damage = 1;
                    }
                }
            }
            if (damage > 0 && !dieWhenHpFull && !isBigBoss() && !MapService.gI().isMapPhoBan(this.zone.map.mapId) && this.lvMob > 0 && plAtt != null && plAtt.charms.tdOaiHung < System.currentTimeMillis()) {
                int fixedDamage = (int) ((this.point.maxHp <= 20_000_000 ? this.point.maxHp * 1 : 2) * (10.0 / 100));
                if (isKaioKaiokenSetActive(plAtt)) {
                    fixedDamage = fixedDamage * 130 / 100;
                }
                damage = fixedDamage;
                this.mobAttackPlayer(plAtt);
            }
            if (plAtt != null && plAtt.isBoss && this.tempId > 0 && Util.isTrue(1, 2) && Util.canDoWithTime(lastTimeAttackPlayer, 2500)) {
                this.mobAttackPlayer(plAtt);
                lastTimeAttackPlayer = System.currentTimeMillis();
            }

            // Sát thương cố định của siêu quái có thể lớn hơn lượng HP còn lại.
            damage = Math.min(damage, this.point.hp);

            this.point.hp -= damage;
            addTemporaryEnemies(plAtt);
            if (this.isDie()) {
                this.status = 0;
                this.setDie();
                this.temporaryEnemies.clear();
                if (plAtt != null) {
                    this.sendMobDieAffterAttacked(plAtt, (int) damage);
                    TaskService.gI().checkDoneTaskKillMob(plAtt, this);
                    TaskService.gI().checkDoneSideTaskKillMob(plAtt, this);
                    TaskService.gI().checkDoneClanTaskKillMob(plAtt, this);
                    AchievementService.gI().checkDoneTaskKillMob(plAtt, this);
                }
                if (this.id == 13) {
                    this.zone.isbulon1Alive = false;
                }
                if (this.id == 14) {
                    this.zone.isbulon2Alive = false;
                }
            } else {
                this.sendMobStillAliveAffterAttacked((int) damage, plAtt != null ? (plAtt.nPoint != null && plAtt.nPoint.isCrit) : false);
            }
            if (plAtt != null) {
                if (plAtt.isPl() && plAtt.satellite != null && plAtt.satellite.isDefend) {
                    plAtt.satellite.isDefend = false;
                }
                long tnsm = rewardHit(plAtt, damage);
                if (tnsm > 0) {
                    TrainingService.gI().tangTnsmLuyenTap(plAtt, tnsm);
                }
                plAtt.total_damage_maydam += damage;
                Service.gI().updatePlayerTotalDamage(plAtt);
            }
        }
        if (MapService.gI().isMapCadic(this.zone.map.mapId) && plAtt != null) {
            boolean hasKilisBuff = plAtt.itemTime != null && plAtt.itemTime.isUseKilis;
            int successRate = hasKilisBuff ? 10 : 1;

            if (Util.isTrue(successRate, 333)) {
                if (plAtt != null) {
                    Item item = InventoryService.gI().findItemBag(plAtt, 1795);
                    if (item != null) {
                        boolean updated = false;
                        Item.ItemOption kilisOption = item.getOptionById(250);
                        if (kilisOption != null) {
                            kilisOption.param += 1;
                            updated = true;
                        } else {
                            item.itemOptions.add(new Item.ItemOption(250, 1));
                            updated = true;
                        }

                        if (updated) {
                            InventoryService.gI().sendItemBags(plAtt);
                            Service.gI().sendThongBao(plAtt, "Bạn vừa nhận được 1 chỉ số Kilis!");
                        }
                    }
                }
            }
        }
    }

    private long rewardBeforeLevel(Player pl, long damage, int expRate) {
        int hp = point.getHpFull();
        if (pl == null || pl.nPoint == null || pl.zone == null || pl.nPoint.canOpenPower()
                || damage <= 0 || hp <= 0 || pTiemNang <= 0
                || (pl instanceof Pet pet && pet.master == null)) {
            return 0;
        }
        long base = Math.min(maxTiemNang, Math.min(damage, hp) * pTiemNang / 100);
        if (tempId == ConstMob.MOC_NHAN || tempId == ConstMob.BU_NHIN_MA_QUAI) {
            base = 1;
        }
        return pl.nPoint.calSucManhTiemNang(Math.max(1, base), expRate);
    }

    private boolean usesOriginalDungeonReward() {
        if (zone == null || zone.map == null) {
            return false;
        }
        int id = zone.map.mapId;
        return MapService.gI().isMapDoanhTrai(id) || MapService.gI().isMapBanDoKhoBau(id);
    }

    // Doanh Trại và Kho Báu so cấp danh hiệu với cấp gốc của quái.
    private long originalDungeonReward(Player pl, long damage) {
        if (pl == null || pl.nPoint == null || pl.zone == null || damage <= 0
                || (pl instanceof Pet pet && pet.master == null)) {
            return 0;
        }
        int gap = Service.gI().getCurrLevel(pl) - level;
        long base = 1;
        if (gap <= 5 && tempId != ConstMob.MOC_NHAN) {
            long raw = (long) (damage + point.getHpFull() * 0.0005);
            base = Math.max(1L, (long) (raw / (Math.abs(gap) / 2 + 1.25)));
        }
        return pl.nPoint.calSucManhTiemNang(base);
    }

    public long getTiemNangForPlayer(Player pl, long damage) {
        if (usesOriginalDungeonReward()) {
            return originalDungeonReward(pl, damage);
        }
        int rate = Math.max(1, Manager.RATE_EXP_SERVER);
        long reward = rewardBeforeLevel(pl, damage, rate);
        return reward > 0 ? MobExperience.adjust(reward, MobExperience.playerLevel(pl), MobExperience.mobLevel(this), rate) : 0;
    }

    long rewardHit(Player attacker, long damage) {
        Player recipient = attacker instanceof Pet pet && pet.status == Pet.FUSION ? pet.master : attacker;
        if (usesOriginalDungeonReward()) {
            long amount = originalDungeonReward(recipient, damage);
            if (amount > 0) {
                // Nhánh mặc định chia 50% cho sư phụ, không xét cấp sư phụ lần nữa.
                Service.gI().addSMTN(recipient, (byte) 2, amount, true);
            }
            return amount;
        }
        // Cùng một đòn dùng chung hệ số cho cả hai, kể cả khi vừa đổi EXP trên panel.
        int rate = Math.max(1, Manager.RATE_EXP_SERVER);
        long reward = rewardBeforeLevel(recipient, damage, rate);
        if (reward <= 0) {
            return 0;
        }
        int mobLevel = MobExperience.mobLevel(this);
        long tnsm = MobExperience.adjust(reward, MobExperience.playerLevel(recipient), mobLevel, rate);
        long masterShare = 0;
        if (recipient instanceof Pet pet && pet.master != null && pet.master.nPoint != null) {
            int masterLevel = MobExperience.playerLevel(pet.master);
            masterShare = MobExperience.isWeakMob(masterLevel, mobLevel)
                    ? rate : Math.min(tnsm / 2, MobExperience.adjust(reward / 2, masterLevel, mobLevel, rate));
        }
        Service.gI().addSMTN(recipient, (byte) 2, tnsm, true, masterShare, rate);
        return tnsm;
    }

    public void update() {
        if (zone.isGoldenFriezaAlive && TimeUtil.is21H()) {
            if (!isDie()) {
                startDie();
                return;
            }
        }
        if (!this.isDie() && this.tempId == ConstMob.CO_MAY_HUY_DIET && Util.canDoWithTime(lastTimeSendEffect, 1000)) {
            sendEffect(55);
            lastTimeSendEffect = System.currentTimeMillis();
        }

        if (this.isDie() && !Maintenance.isRunning && !isBigBoss()) {
            switch (zone.map.type) {
                case ConstMap.MAP_DOANH_TRAI:
                    if (this.tempId == ConstMob.BULON && this.zone.isTUTAlive && Util.canDoWithTime(lastTimeDie, 10000)) {
                        this.hoiSinh();
                        this.hoiSinhMobPhoBan();
                        if (this.id == 13) {
                            this.zone.isbulon1Alive = true;
                        }
                        if (this.id == 14) {
                            this.zone.isbulon2Alive = true;
                        }
                    }
                    break;
                case ConstMap.MAP_BAN_DO_KHO_BAU:
                    break;
                case ConstMap.MAP_CON_DUONG_RAN_DOC:
                    break;
                case ConstMap.MAP_KHI_GAS_HUY_DIET:
                    break;
                case ConstMap.MAP_TAY_KARIN:
                    break;
                default:
                    if (this.zone.isGoldenFriezaAlive && TimeUtil.is21H()) {
                        return;
                    }
                    if (Util.canDoWithTime(lastTimeDie, 3000)) {
                        this.hoiSinh();
                        this.sendMobHoiSinh();
                    }
                    if (Util.canDoWithTime(lastTimePhucHoi, 30000) && !isDie()) {
                        lastTimePhucHoi = System.currentTimeMillis();
                        int hpMax = this.point.maxHp;
                        if (this.point.hp < hpMax) {
                            hoi_hp(hpMax / 10);
                        } else {
                            this.sendMobHoiSinh();
                        }
                    }
            }
        }

        effectSkill.update();
        attack();
    }

    public boolean isBigBoss() {
        return (this.tempId == ConstMob.HIRUDEGARN || this.tempId == ConstMob.VUA_BACH_TUOC
                || this.tempId == ConstMob.ROBOT_BAO_VE || this.tempId == ConstMob.GAU_TUONG_CUOP
                || this.tempId == ConstMob.VOI_CHIN_NGA || this.tempId == ConstMob.GA_CHIN_CUA
                || this.tempId == ConstMob.NGUA_CHIN_LMAO || this.tempId == ConstMob.MAY_DO_SUC_MANH || this.tempId == ConstMob.PIANO);
    }

    public void attack() {
        Player player = getPlayerCanAttack();
        if (player == null) {
            return;
        }
        boolean canAttack = !isDie()
                && !effectSkill.isHaveEffectSkill()
                && tempId != ConstMob.MOC_NHAN
                && tempId != ConstMob.MAY_DO_SUC_MANH
                && tempId != ConstMob.BU_NHIN_MA_QUAI
                && tempId != ConstMob.CO_MAY_HUY_DIET
                && (!this.isBigBoss())
                && (this.lvMob < 1 || MapService.gI().isMapPhoBan(this.zone.map.mapId))
                && Util.canDoWithTime(lastTimeAttackPlayer, timeAttack);

        if (canAttack) {
            this.mobAttackPlayer(player);
            this.lastTimeAttackPlayer = System.currentTimeMillis();
        }
    }

    public Player getPlayerCanAttack() {
        Player plAttack = getFirstPlayerCanAttack();
        if (plAttack != null) {
            return plAttack;
        }
        int distance = 100;
        try {
            List<Player> players = this.zone.getNotBosses();
            for (Player pl : players) {
                if (!pl.isDie() && !pl.isBoss && !pl.isNewPet && (pl.satellite == null || !pl.satellite.isDefend) && (pl.effectSkin == null || !pl.effectSkin.isVoHinh) && (this.tempId > 18 || (this.tempId > 9 && this.type == 4)) || isBigBoss()) {
                    int dis = Util.getDistance(pl, this);
                    if (dis <= distance || isBigBoss()) {
                        plAttack = pl;
                        distance = dis;
                    }
                }
            }
            this.timeAttack = 2000;
        } catch (Exception e) {
            e.printStackTrace();

        }
        return plAttack;
    }

    private Player getFirstPlayerCanAttack() {
        Player plAtt = null;
        try {
            List<Player> playersMap = zone.getHumanoids();
            int dis = 300;
            if (playersMap != null) {
                for (Player plAttt : playersMap) {
                    if (plAttt == null) {
                        continue;
                    }
                    if (plAttt.isDie() || plAttt.isBoss || (plAttt.satellite != null && plAttt.satellite.isDefend)
                            || (plAttt.effectSkin != null && plAttt.effectSkin.isVoHinh) || !this.temporaryEnemies.contains(plAttt)) {
                        continue;
                    }
                    int d = Util.getDistance(plAttt, this);
                    if (d <= dis) {
                        dis = d;
                        plAtt = plAttt;
                    }
                }
            }
            this.timeAttack = 1000;
        } catch (Exception e) {
        }
        return plAtt;
    }

    private void mobAttackPlayer(Player player) {
        if (player == null || player.nPoint == null) {
            return;
        }

        int dameMob = this.point.getDameAttack();

        if (player.charms != null && player.charms.tdDaTrau > System.currentTimeMillis()) {
            dameMob /= 2;
        }

        if (player.isPet) {
            Pet pet = (Pet) player;
            if (pet.master != null && pet.master.charms != null && pet.master.charms.tdDeTu > System.currentTimeMillis()) {
                dameMob /= 2;
            }
        }

        if (this.lvMob > 0 && !MapService.gI().isMapPhoBan(this.zone.map.mapId)) {
            dameMob = (int) (player.nPoint.hpMax * 0.1);
        }

        if (player.satellite != null && player.satellite.isDefend) {
            dameMob -= dameMob / 5;
        }

        if (player.itemTime != null && player.itemTime.isUseCMS) {
            dameMob = (int) Math.round(dameMob * 0.1);
        }

        if (this.lvMob > 0 && player.charms != null && player.charms.tdOaiHung > System.currentTimeMillis()) {
            // giữ nguyên dameMob
        }

        int dame = player.injured(null, dameMob, false, true);
        this.sendMobAttackMe(player, dame);
        this.sendMobAttackPlayer(player);
        this.phanSatThuong(player, dame);
    }

    private void sendMobAttackMe(Player player, int dame) {
        if (!player.isPet && !player.isBot && !player.isNewPet) {
            Message msg;
            try {
                msg = new Message(-11);
                msg.writer().writeByte(this.id);
                msg.writer().writeInt(dame); //dame
                player.sendMessage(msg);
                msg.cleanup();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void sendMobAttackPlayer(Player player) {
        Message msg;
        try {
            msg = new Message(-10);
            msg.writer().writeByte(this.id);
            msg.writer().writeInt((int) player.id);
            msg.writer().writeInt(player.nPoint.hp);
            Service.gI().sendMessAnotherNotMeInMap(player, msg);
            msg.cleanup();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void hoiSinh() {
        this.status = 5;
        this.point.hp = this.point.maxHp;
        this.setTiemNang();
    }

    public int lvMob() {
        for (Mob mobMap : this.zone.mobs) {
            if (mobMap.lvMob > 0) {
                return 0;
            }
        }
        this.lvMob = this.tempId > 12 && this.tempId < 34 && !isBigBoss() ? Util.isTrue(0, 10000) ? 1 : 0 : 0;
        this.point.hp = this.lvMob > 0 ? this.point.maxHp <= 20000000 ? this.point.maxHp * 10 : 2000000000 : this.point.maxHp;
        return this.lvMob;
    }

    public void sendMobHoiSinh() {
        Message msg = null;
        try {
            msg = new Message(-13);
            msg.writer().writeByte(this.id);
            msg.writer().writeByte(this.tempId);
            msg.writer().writeByte(lvMob());
            msg.writer().writeInt(this.point.hp);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            this.sendMobMaxHp(this.point.hp);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void hoi_hp(int hp) {
        Message msg = null;
        try {
            this.point.sethp(this.point.gethp() + hp);
            int HP = hp > 0 ? 1 : Math.abs(hp);
            msg = new Message(-9);
            msg.writer().writeByte(this.id);
            msg.writer().writeInt(this.point.gethp());
            msg.writer().writeInt(HP);
            msg.writer().writeBoolean(false);
            msg.writer().writeByte(-1);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
                msg = null;
            }
        }
    }

    public void sendEffect(int Effect) {
        Message msg = null;
        try {
            msg = new Message(-9);
            msg.writer().writeByte(this.id);
            msg.writer().writeInt(this.point.gethp());
            msg.writer().writeInt(this.point.gethp());
            msg.writer().writeBoolean(false);
            msg.writer().writeByte(Effect);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
                msg = null;
            }
        }
    }

    private void sendMobDieAffterAttacked(Player plKill, int dameHit) {
        Message msg;
        try {
            msg = new Message(-12);
            msg.writer().writeByte(this.id);
            msg.writer().writeInt(dameHit);
            msg.writer().writeBoolean(plKill.nPoint.isCrit); // crit
            List<ItemMap> items = mobReward(plKill, this.dropItemTask(plKill), msg);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
            hutItem(plKill, items);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void hutItem(Player player, List<ItemMap> items) {
        BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.ONG_THAN_VE_CHAI, 1);

        if (!player.isPet && !player.isBot && !player.isNewPet) {
            if (player.charms.tdThuHut > System.currentTimeMillis()) {
                for (ItemMap item : items) {
                    ItemMapService.gI().pickItem(player, item.itemMapId, true);
                }
            }
        } else if (player.isPet) {
            Pet pet = (Pet) player;
            boolean canPickItem = pet.master.charms.tdThuHut > System.currentTimeMillis()
                    || pet.master.itemTime.isUseTDLT;
            if (canPickItem) {
                for (ItemMap item : items) {
                    ItemMapService.gI().pickItem(pet.master, item.itemMapId, true);
                }
            }
        } else if (player.isBot) {
            if (player.charms.tdThuHut > System.currentTimeMillis()) {
                for (ItemMap item : items) {
                    ItemMapService.gI().pickItem(player, item.itemMapId, true);
                }
            }
        }
    }

    private List<ItemMap> mobReward(Player player, ItemMap itemTask, Message msg) {
        List<ItemMap> itemReward = new ArrayList<>();
        try {
            itemReward = this.getItemMobReward(player, this.location.x + Util.nextInt(-10, 10),
                    this.zone.map.yPhysicInTop(this.location.x, this.location.y));
            if (itemTask != null) {
                itemReward.add(itemTask);
            }
            msg.writer().writeByte(itemReward.size());
            for (ItemMap itemMap : itemReward) {
                msg.writer().writeShort(itemMap.itemMapId);
                msg.writer().writeShort(itemMap.itemTemplate.id);
                msg.writer().writeShort(itemMap.x);
                msg.writer().writeShort(itemMap.y);
                msg.writer().writeInt((int) itemMap.playerId);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return itemReward;
    }

    public List<ItemMap> getItemMobReward(Player player, int x, int yEnd) {
        List<ItemMap> list = new ArrayList<>();
        if (player.isBoss) {
            return list;
        }

        if (this.tempId == 0) {
            return list;
        }
        int mapid = player.zone.map.mapId;
        boolean canDropActivationItem = !player.isPet && !player.isNewPet && !player.isNewPet1;
        if (EventManager.CHRISTMAS) {
            ItemMap gift = Christmas.drop(zone, player, x, yEnd);
            if (gift != null) {
                list.add(gift);
            }
        }
        //========================Capsul Kì Bí========================
        if (player.itemTime.isUseMayDo
                && (Util.isTrue(5, 100))
                && this.tempId > 57 && this.tempId < 66) {
            list.add(new ItemMap(zone, 380, 1, x, yEnd, player.id));
        }

        //========================Map Bang Hội========================
        if (MapService.gI().isMapUpPorata(mapid)) {
            int dropRate1 = 10;
            int dropRate2 = 5;
            int dropRate3 = 1;

            if (player.itemTime.isUseCoBonLa) {
                dropRate1 += 5;
                dropRate2 += 3;
                dropRate3 += 1;
            }

            if (Util.isTrue(dropRate1, 100)) {
                ItemMap it = new ItemMap(zone, 933, 1, x, yEnd, player.id);
                it.options.add(new Item.ItemOption(31, 1));
                list.add(it);
            } else if (Util.isTrue(dropRate2, 100) && player.itemEvent.canDropManhVo(150)) {
                ItemMap it = new ItemMap(zone, 934, 1, x, yEnd, player.id);
                it.options.add(new Item.ItemOption(31, 1));
                list.add(it);
            } else if (Util.isTrue(dropRate3, 500)) {
                ItemMap it = new ItemMap(zone, 935, 1, x, yEnd, player.id);
                it.options.add(new Item.ItemOption(31, 1));
                list.add(it);
            }
        }

        //======================== Vàng Ngọc ========================
        if (MapService.gI().isMap3Planets(mapid)) {
            if (isGoldDrop(player, 1, 20)) {
                int vang = applyGoldDropBonus(player, Util.nextInt(500, 1000));
                if (vang < 1000) {
                    list.add(new ItemMap(zone, 76, vang, x, yEnd, player.id));
                } else if (vang < 2000) {
                    list.add(new ItemMap(zone, 188, vang, x, yEnd, player.id));
                } else {
                    list.add(new ItemMap(zone, 189, vang, x, yEnd, player.id));
                }
            }
        }
        if (MapService.gI().isMapNappa(mapid)) {
            if (isGoldDrop(player, 1, 100)) {
                int vang = applyGoldDropBonus(player, Util.nextInt(1000, 3000));
                if (vang < 3000) {
                    list.add(new ItemMap(zone, 188, vang, x, yEnd, player.id));
                } else if (vang < 5000) {
                    list.add(new ItemMap(zone, 189, vang, x, yEnd, player.id));
                } else {
                    list.add(new ItemMap(zone, 190, vang, x, yEnd, player.id));
                }
            }
        }
        if (MapService.gI().AllMap(mapid)) {
            if (player != null) {
                player.monsterKillCountAutoTrain++;
            }

            if (player.event.luotNhanNgocMienPhi == 1) {
                ItemMap item1 = new ItemMap(zone, 77, 1, x, yEnd, player.id);
                ItemMap item2 = new ItemMap(zone, 77, 1, x + 10, yEnd, player.id);
                list.add(item1);
                list.add(item2);
                player.event.luotNhanNgocMienPhi = 0;
            }
        }
        if (MapService.gI().AllMap(mapid)) {
            if (Util.isTrue(0, 1000)) {
                ItemMap it = new ItemMap(zone, 1798, 1, x, yEnd, player.id);
                list.add(it);
            }
            if (Util.isTrue(0, 1000)) {
                ItemMap it = new ItemMap(zone, 1799, 1, x, yEnd, player.id);
                list.add(it);
            }
            if (Util.isTrue(0, 1000)) {
                ItemMap it = new ItemMap(zone, 1800, 1, x, yEnd, player.id);
                list.add(it);
            }
            if (Util.isTrue(0, 1000)) {
                ItemMap it = new ItemMap(zone, 1612, 1, x, yEnd, player.id);
                list.add(it);
            }
            if (Util.isTrue(0, 1000)) {
                ItemMap it = new ItemMap(zone, 1801, 1, x, yEnd, player.id);
                list.add(it);
            //}
            //if (Util.isTrue(1, 1300)) {
             //   ItemMap it = new ItemMap(zone, 1802, 1, x, yEnd, player.id);
               // list.add(it);
            }
        }

        if (MapService.gI().isMapCold(mapid)) {
            if (isGoldDrop(player, 30, 100)) {
                int vang = applyGoldDropBonus(player, Util.nextInt(2000, 4000));
                if (vang < 10000) {
                    list.add(new ItemMap(zone, 189, vang, x, yEnd, player.id)); // Rơi vàng cấp 189
                } else if (vang < 14000) {
                    list.add(new ItemMap(zone, 190, vang, x, yEnd, player.id)); // Rơi vàng cấp 190
                } else {
                    list.add(new ItemMap(zone, 190, vang, x, yEnd, player.id)); // Rơi vàng cấp 190
                }
            }
        }
        if (MapService.gI().isMapTuongLai(mapid)) {
            if (isGoldDrop(player, 15, 100)) {
                int vang = applyGoldDropBonus(player, Util.nextInt(1000,3000));
                if (vang < 6000) {
                    list.add(new ItemMap(zone, 188, vang, x, yEnd, player.id));
                } else if (vang < 10000) {
                    list.add(new ItemMap(zone, 189, vang, x, yEnd, player.id));
                } else {
                    list.add(new ItemMap(zone, 190, vang, x, yEnd, player.id));
                }
            }
        }
        if (MapService.gI().isMapPhoBan(mapid)) {
            if (isGoldDrop(player, 1, 100)) {
                int vang = Util.nextInt(1000, 3000);
                if (player.itemTime.isUseCoBonLa) {
                    vang = (int) (vang * 1.15);
                }
                vang = applyGoldDropBonus(player, vang);
                if (vang < 6000) {
                    list.add(new ItemMap(zone, 188, vang, x, yEnd, player.id));
                } else if (vang < 10000) {
                    list.add(new ItemMap(zone, 189, vang, x, yEnd, player.id));
                } else {
                    list.add(new ItemMap(zone, 190, vang, x, yEnd, player.id));
                }
            }
        }
        if (MapService.gI().isMapNgucTu(mapid)
                && player.getPrisonMobGoldRemainingToday() > 0
                && isGoldDrop(player, 10, 100)) {
            int vang = applyGoldDropBonus(player, Util.nextInt(5000, 15000));
            long vangDuocPhep = player.recordPrisonMobGold(vang);
            if (vangDuocPhep > 0) {
                list.add(new ItemMap(zone, 190, (int) vangDuocPhep, x, yEnd, player.id));
            }
        }
        if (Util.isTrue(1, 100000000)) {
            int ngoc = Util.nextInt(1, 1);
            list.add(new ItemMap(zone, 77, ngoc, x, yEnd, player.id));
        }
        if (MapService.gI().isMapUpSKH(mapid)) {
            int baseTileDrop = 1;
            int tileDrop = baseTileDrop;
            if (player.itemTime.isUseCoBonLa) {
                tileDrop = (int) (baseTileDrop * 1.15);
            }

            if (Util.isTrue(tileDrop, 9999)) {
                int soLuong = 1;
                list.add(new ItemMap(zone, 74, soLuong, x, yEnd, player.id));
            }
        }
        if (MapService.gI().isMapRiengTu(mapid)) {
            int baseTileDrop = 1;
            int tileDrop = baseTileDrop;
            if (player.itemTime.isUseCoBonLa) {
                tileDrop = (int) (baseTileDrop * 1.15);
            }

            if (Util.isTrue(tileDrop, 19999)) {
                int soLuong = 1;
                list.add(new ItemMap(zone, 74, soLuong, x, yEnd, player.id));
            }
        }
        if (canDropActivationItem && MapService.gI().isMapRiengTu(mapid)) {
            //========================Đồ Kích Hoạt Map Riêng Tư========================
            int baseTileDrop = 2000;
            double tileDrop = baseTileDrop;

            double percentFromOption236 = getDropLuckBonusPercent(player);
            tileDrop *= (1 + percentFromOption236 / 100.0);

            if (player.itemTime.isUseCoBonLa) {
                tileDrop *= 1.5;
            }

            // Check rơi đồ kích hoạt
            if (Util.isTrue((int) tileDrop, 9999)) {
                short itTemp = (short) ItemService.gI().randTempItemKichHoat(player.gender);
                ItemMap it = new ItemMap(zone, itTemp, 1, x, yEnd, player.id);
                List<Item.ItemOption> ops = ItemService.gI().getListOptionItemShop(itTemp);
                if (!ops.isEmpty()) {
                    it.options = ops;
                }

                int[] opsrand = ItemService.gI().randOptionItemKichHoat(player.gender);
                for (int opId : opsrand) {
                    if (opId > 0) {
                        it.options.add(new Item.ItemOption(opId, 0));
                    }
                }
                it.options.add(new Item.ItemOption(30, 0));
                list.add(it);

                //  ChatGlobalService.gI().ThongBaoRoiDo(player, player.name + " vừa nhặt được " + it.itemTemplate.name + " sét kích hoạt tại " + this.zone.map.mapName + " khu " + this.zone.zoneId);
            }
        }
        if (canDropActivationItem && MapService.gI().isMapUpSKH(mapid)) {
            int baseTileDrop = 0;
            double tileDrop = baseTileDrop;

            double percentFromOption236 = getDropLuckBonusPercent(player);
            tileDrop *= (1 + percentFromOption236 / 100.0);

            if (player.itemTime.isUseCoBonLa) {
                tileDrop *= 1.5;
            }

            // Check rơi đồ kích hoạt
            if (Util.isTrue((int) tileDrop, 9999)) {
                short itTemp = (short) ItemService.gI().randTempItemKichHoat(player.gender);
                ItemMap it = new ItemMap(zone, itTemp, 1, x, yEnd, player.id);
                List<Item.ItemOption> ops = ItemService.gI().getListOptionItemShop(itTemp);
                if (!ops.isEmpty()) {
                    it.options = ops;
                }

                int[] opsrand = ItemService.gI().randOptionItemKichHoat(player.gender);
                for (int opId : opsrand) {
                    if (opId > 0) {
                        it.options.add(new Item.ItemOption(opId, 0));
                    }
                }
                it.options.add(new Item.ItemOption(30, 0));
                list.add(it);

                //  ChatGlobalService.gI().ThongBaoRoiDo(player, player.name + " vừa nhặt được " + it.itemTemplate.name + " sét kích hoạt tại " + this.zone.map.mapName + " khu " + this.zone.zoneId);
            }
        }

        //========================Đồ Sao Khác Vải Thô========================
        if (((Util.isTrue(1, 8000))) && MapService.gI().isMapUpSKH(mapid)) {
            int baseDropRate = 1;
            if (player.itemTime.isUseCoBonLa) {
                baseDropRate = 1;
                int coBonLaBonus = 15;
                baseDropRate = (int) (baseDropRate * (1 + coBonLaBonus / 100.0));
            }

            if (Util.isTrue(baseDropRate, 19999)) {
                short itTemp = (short) ItemService.gI().randTempItemDoSao(player.gender);
                ItemMap it = new ItemMap(zone, itTemp, 1, x, yEnd, player.id);
                List<Item.ItemOption> ops = ItemService.gI().getListOptionItemShop(itTemp);
                if (!ops.isEmpty()) {
                    it.options = ops;
                }

                int randOption = Util.nextInt(100);
                boolean hasOption = false;
                if (randOption < 50) {
                    int randAddOption = Util.nextInt(100);
                    if (randAddOption < 50) {
                        it.options.add(new Item.ItemOption(107, 1));
                        hasOption = true;
                    } else if (randAddOption < 95) {
                        it.options.add(new Item.ItemOption(107, 2));
                        hasOption = true;
                    } else {
                        it.options.add(new Item.ItemOption(107, 3));
                        hasOption = true;
                    }
                }

                if (hasOption) {
                    list.add(it);
                    //  ChatGlobalService.gI().ThongBaoRoiDo(player, "[Hệ Thống] " + player.name + " vừa nhặt được " + it.itemTemplate.name + " Sét Kích Hoạt");
                }
            }
        }

        // END
        //========================Đồ Sao 3 Map Đầu========================
        if (((Util.isTrue(90, 100))) && MapService.gI().isMapUpSKH(mapid)) {
            int baseRate = 15 ;
            if (player.itemTime.isUseCoBonLa) {
                baseRate = (int) (baseRate * (1 + 0.15));
            }

            long power = Math.max(0, Math.min(player.nPoint.power, 1500000));

            int finalRate = (int) Math.round(
            baseRate * (1500000L - power) / 1500000.0
);

            if (finalRate > 0 && Util.nextInt(100) < finalRate) {
                short itTemp = (short) ItemService.gI().randDoSao(player.gender);
                ItemMap it = new ItemMap(zone, itTemp, 1, x, yEnd, player.id);
                List<Item.ItemOption> ops = ItemService.gI().getListOptionItemShop(itTemp);
                if (!ops.isEmpty()) {
                    it.options = ops;
                }

                int randOption = Util.nextInt(1, 100);
                boolean hasOption = false;
                if (randOption < 50) {
                    int randAddOption = Util.nextInt(100);
                    if (randAddOption < 60) {
                        it.options.add(new Item.ItemOption(107, 1));
                        hasOption = true;
                    } else if (randAddOption < 90) {
                        it.options.add(new Item.ItemOption(107, 2));
                        hasOption = true;
                    } else {
                        it.options.add(new Item.ItemOption(107, 3));
                        hasOption = true;
                    }
                }
                if (hasOption) {
                    list.add(it);
                    //   ChatGlobalService.gI().ThongBaoRoiDo(player, "[ Hệ Thống ] " + player.name + " vừa nhặt được " + it.itemTemplate.name + " tại " + this.zone.map.mapName + " khu " + this.zone.zoneId);
                }
            }
        }

        //========================Đồ Thần + Thức Ăn========================
        if (MapService.gI().isMapCold(mapid)) {
            if (player.isPet) {
                player = ((Pet) player).master;
            }
            if (Util.isTrue(1, 75_000)) {
                ItemMap it = ItemService.gI().randDoTL(this.zone, 1, x, yEnd, player.id);
                list.add(it);
                ChatGlobalService.gI().ThongBaoRoiDo(player, "[ Hệ Thống ] " + player.name + " vừa nhặt được " + it.itemTemplate.name + " tại " + this.zone.map.mapName + " khu " + this.zone.zoneId);
            }
        }
        int rate1 = 100;
        if (player.itemTime.isUseCoBonLa) {
            rate1 = (int) (rate1 * 1.15);
        }
        if (Util.isTrue(3, 333)) {
            if (player.setClothes.checkSetGod()) {
                ItemMap it = new ItemMap(zone, Util.nextInt(663, 667), 1, x, yEnd, player.id);
                list.add(it);
            }
        }

        if (MapService.gI().isMapCold(mapid)) {
            if (Util.isTrue(5, 100)) {
                int rand = Util.nextInt(0, 4);
                ItemMap it = new ItemMap(zone, 220 + rand, 1, x, yEnd, player.id);
                it.options.add(new Item.ItemOption(71 - rand, 0));
                list.add(it);
            }
        }

        if (MapService.gI().isMapDoanhTrai(mapid) && (Util.isTrue(2, 100))) {
            ItemMap it = new ItemMap(zone, 225, 1, x, yEnd, player.id);
            it.options.add(new Item.ItemOption(74, 0));
            list.add(it);
        }

        if (MapService.gI().isMap3Planets(mapid) && (Util.isTrue(2, 100))) {
            ItemMap it = new ItemMap(zone, 225, 1, x, yEnd, player.id);
            it.options.add(new Item.ItemOption(74, 0));
            list.add(it);
        }

        if (mapid >= 0) {
            boolean isSpecialDragonBallMap = MapService.gI().isMap3Planets(mapid)
                    || MapService.gI().isMapNappa(mapid)
                    || MapService.gI().isMapTuongLai(mapid)
                    || MapService.gI().isMapCold(mapid);
            int dropRate = isSpecialDragonBallMap ? 100 : 20;
            if (player.itemTime.isUseCoBonLa) {
                dropRate = dropRate * 115 / 100;
            }

            if (Util.isTrue(dropRate, 10000)) {
                int itemId = 19 + Util.nextInt(0, 1);
                list.add(new ItemMap(zone, itemId, 1, x, yEnd, player.id));
            }
        }
      //  if (player.setClothes.checkSetDes() && MapService.gI().isMapNgucTu(mapid)) {
          //  if ((player.isActive() && Util.isTrue(2, 555)) || Util.isTrue(10, 100)) {
          //      list.add(new ItemMap(zone, Util.nextInt(1066, 1070), 1, x, yEnd, player.id));
          //  }
      //  }
        //if ((Util.isTrue(10, 100) || (player.isActive() && player.setClothes.checkSetDes() && Util.isTrue(20, 100))) && MapService.gI().isMapNgucTu(mapid)) {
       //     list.add(new ItemMap(zone, 1229, 1, x, yEnd, player.id));
       // }

       // if ((Util.isTrue(10, 100) && MapService.gI().isMapNguHanhSon(mapid))) {
        //    list.add(new ItemMap(zone, Util.nextInt(541, 542), 1, x, yEnd, player.id));
     //   }

        if (this.zone.map.mapId >= 0 && wearsCrystalDropCostume(player) && Util.isTrue(5, 100)) {
            list.add(new ItemMap(Util.spl(zone, Util.nextInt(441, 447), 1, x, this.location.y, player.id)));
        }

        return list;

    }

    private boolean wearsCrystalDropCostume(Player player) {
        Player wearer = player;
        if (player.isPet && ((Pet) player).master != null) {
            wearer = ((Pet) player).master;
        }
        if (wearer.inventory == null || wearer.inventory.itemsBody.size() <= 5) {
            return false;
        }
        Item costume = wearer.inventory.itemsBody.get(5);
        return costume != null && costume.isNotNullItem()
                && (costume.template.id == ConstItem.CAI_TRANG_O_DO
                || costume.template.id == ConstItem.CAI_TRANG_XINBATO
                || costume.template.id == ConstItem.CAI_TRANG_SOI_HEC_QUYN);
    }

    private ItemMap dropItemTask(Player player) {
        ItemMap itemMap = null;
        switch (tempId) {
            case ConstMob.KHUNG_LONG:
            case ConstMob.LON_LOI:
            case ConstMob.QUY_DAT:
                if (TaskService.gI().getIdTask(player) == ConstTask.TASK_2_0) {
                    itemMap = new ItemMap(zone, 73, 1, location.x, location.y, player.id);
                }
                break;
            case ConstMob.THAN_LAN_ME:
            case ConstMob.QUY_BAY_ME:
            case ConstMob.PHI_LONG_ME:
                boolean isCorrectMob = player.gender == ConstPlayer.TRAI_DAT && tempId == ConstMob.PHI_LONG_ME
                        || player.gender == ConstPlayer.NAMEC && tempId == ConstMob.QUY_BAY_ME
                        || player.gender == ConstPlayer.XAYDA && tempId == ConstMob.THAN_LAN_ME;
                if (player.isPl()
                        && TaskService.gI().getIdTask(player) == ConstTask.TASK_8_1
                        && isCorrectMob
                        && player.playerTask.taskMain.countMotherKillsFor7Stars < 5) {
                    player.playerTask.taskMain.countMotherKillsFor7Stars++;
                    if (player.playerTask.taskMain.countMotherKillsFor7Stars == 5) {
                        if (InventoryService.gI().isExistItemBag(player, ConstItem.NGOC_RONG_7_SAO)) {
                            TaskService.gI().checkDoneTaskFind7Stars(player);
                        } else {
                            itemMap = new ItemMap(zone, ConstItem.NGOC_RONG_7_SAO, 1, location.x, location.y, player.id);
                            itemMap.isTaskFind7Stars = true;
                        }
                    }
                }
                break;
        }
        if (itemMap != null) {
            return itemMap;
        }
        return null;
    }

    private void sendMobStillAliveAffterAttacked(int dameHit, boolean crit) {
        Message msg;
        try {
            msg = new Message(-9);
            msg.writer().writeByte(this.id);
            msg.writer().writeInt(this.point.gethp());
            msg.writer().writeInt(dameHit);
            msg.writer().writeBoolean(crit); // chí mạng
            msg.writer().writeInt(-1);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private double getDropLuckBonusPercent(Player player) {
        int totalOption236Param = 0;
        for (Item item : player.inventory.itemsBody) {
            if (item != null && item.itemOptions != null) {
                for (Item.ItemOption option : item.itemOptions) {
                    if (option.optionTemplate.id == 236) {
                        totalOption236Param += option.param;
                    }
                }
            }
        }

        boolean hasGohanSet = !player.isPet && player.setClothes.gohan >= 5;
        if (hasGohanSet) {
            totalOption236Param += 150;
        }
        int maxLuck = hasGohanSet ? 150 : 100;
        totalOption236Param = Math.min(totalOption236Param, maxLuck);

        return Math.pow(totalOption236Param / 100.0, 1.5) * 20.0;
    }

    private boolean isGoldDrop(Player player, int baseRate, int totalRate) {
        long scale = 10_000L;
        long denominator = (long) totalRate * scale;
        double luckMultiplier = 1.0 + getDropLuckBonusPercent(player) / 100.0;
        long numerator = Math.round(baseRate * luckMultiplier * scale);
        return Util.isTrue(Math.min(numerator, denominator), denominator);
    }

    private int applyGoldDropBonus(Player player, int gold) {
        int goldBonusPercent = player.nPoint.tlGold;
        if (player.playerIntrinsic != null
                && player.playerIntrinsic.intrinsic != null
                && player.playerIntrinsic.intrinsic.id == 23) {
            goldBonusPercent += player.playerIntrinsic.intrinsic.param1;
        }
        long goldWithBonus = (long) gold * (100L + goldBonusPercent) / 100L;
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, goldWithBonus));
    }

    public void hoiSinhMobPhoBan() {
        this.point.hp = this.point.maxHp;
        this.setTiemNang();
        Message msg;
        try {
            msg = new Message(-13);
            msg.writer().writeByte(this.id);
            msg.writer().writeByte(this.tempId);
            msg.writer().writeByte(this.lvMob); //level mob
            msg.writer().writeInt(this.point.hp);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void hoiSinhMobTayKarin() {
        this.point.hp = this.point.maxHp;
        this.maxTiemNang = 1;
        Message msg;
        try {
            msg = new Message(-13);
            msg.writer().writeByte(this.id);
            msg.writer().writeByte(this.tempId);
            msg.writer().writeByte(this.lvMob); //level mob
            msg.writer().writeInt(this.point.hp);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    public void sendSieuQuai(int type) {
        Message msg;
        try {
            msg = new Message(-75);
            msg.writer().writeByte(this.id);
            msg.writer().writeByte(type);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    public void sendDisable(boolean bool) {
        Message msg;
        try {
            msg = new Message(81);
            msg.writer().writeByte(this.id);
            msg.writer().writeBoolean(bool);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    public void sendDoneMove(boolean bool) {
        Message msg;
        try {
            msg = new Message(82);
            msg.writer().writeByte(this.id);
            msg.writer().writeBoolean(bool);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    public void sendFire(boolean bool) {
        Message msg;
        try {
            msg = new Message(85);
            msg.writer().writeByte(this.id);
            msg.writer().writeBoolean(bool);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    public void sendIce(boolean bool) {
        Message msg;
        try {
            msg = new Message(86);
            msg.writer().writeByte(this.id);
            msg.writer().writeBoolean(bool);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    public void sendWind(boolean bool) {
        Message msg;
        try {
            msg = new Message(87);
            msg.writer().writeByte(this.id);
            msg.writer().writeBoolean(bool);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    public void sendMobMaxHp(int maxHp) {
        Message msg;
        try {
            msg = new Message(87);
            msg.writer().writeByte(this.id);
            msg.writer().writeInt(maxHp);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    private void phanSatThuong(Player plTarget, long dame) {
        if (plTarget.nPoint == null) {
            return;
        }
        if (plTarget == null || plTarget.inventory == null) {
            return;
        }
        int percentPST = plTarget.nPoint.tlPST;
        if (percentPST != 0) {
            int damePST = (int) (long) (dame * percentPST / 100L);
            Message msg;
            try {
                msg = new Message(-9);
                msg.writer().writeByte(this.id);
                if (damePST >= this.point.hp) {
                    damePST = this.point.hp - 1;
                }
                int hpMob = this.point.hp;
                injured(null, damePST, true);
                damePST = hpMob - this.point.hp;
                msg.writer().writeInt(this.point.hp);
                msg.writer().writeInt(damePST);
                msg.writer().writeBoolean(false);
                msg.writer().writeByte(36);
                Service.gI().sendMessAllPlayerInMap(this.zone, msg);
                msg.cleanup();
            } catch (IOException e) {
            }
        }
    }

    public void startDie() {
        Message msg;
        try {
            setDie();
            this.point.hp = -1;
            this.status = 0;
            msg = new Message(-12);
            msg.writer().writeByte(this.id);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

}
