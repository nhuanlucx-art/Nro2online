package nro.models.boss.Boss_Manager;

import nro.models.boss.Android.Android13;
import nro.models.boss.Android.Android14;
import nro.models.boss.Android.Android15;
import nro.models.boss.Android.Android19;
import nro.models.boss.Android.DrKore;
import nro.models.boss.Android.KingKong;
import nro.models.boss.Android.Pic;
import nro.models.boss.Android.Poc;
import nro.models.boss.Black_Goku.BlackGoku;
import nro.models.boss.Boss;
import nro.models.boss.BossID;
import nro.models.boss.Boss_mini.AnTrom;
import nro.models.boss.Boss_mini.Odo;
import nro.models.boss.Boss_mini.RongNhi;
import nro.models.boss.Boss_mini.SoiHecQuyn;
import nro.models.boss.Boss_mini.Virut;
import nro.models.boss.Broly.Broly;
import nro.models.boss.Broly.SuperBroly;
import nro.models.boss.Cell.SieuBoHung;
import nro.models.boss.Cell.XENCON1;
import nro.models.boss.Cell.XENCON2;
import nro.models.boss.Cell.XENCON3;
import nro.models.boss.Cell.XENCON4;
import nro.models.boss.Cell.XENCON5;
import nro.models.boss.Cell.XENCON6;
import nro.models.boss.Cell.XENCON7;
import nro.models.boss.Cell.XenBoHung;
import nro.models.boss.Cold.Cooler;
import nro.models.boss.trai_dat.BIDO;
import nro.models.boss.trai_dat.BOJACK;
import nro.models.boss.trai_dat.BUJIN;
import nro.models.boss.trai_dat.KOGU;
import nro.models.boss.trai_dat.SUPER_BOJACK;
import nro.models.boss.trai_dat.ZANGYA;
import nro.models.boss.Frieza.Fide;
import nro.models.boss.Golden_fireza.DeathBeam1;
import nro.models.boss.Golden_fireza.DeathBeam2;
import nro.models.boss.Golden_fireza.DeathBeam3;
import nro.models.boss.Golden_fireza.DeathBeam4;
import nro.models.boss.Golden_fireza.DeathBeam5;
import nro.models.boss.Golden_fireza.GoldenFrieza;
import nro.models.boss.MajinBuu_12h.BuiBui;
import nro.models.boss.MajinBuu_12h.BuiBui2;
import nro.models.boss.MajinBuu_12h.Cadic;
import nro.models.boss.MajinBuu_12h.Drabura;
import nro.models.boss.MajinBuu_12h.Drabura2;
import nro.models.boss.MajinBuu_12h.Drabura3;
import nro.models.boss.MajinBuu_12h.Goku;
import nro.models.boss.MajinBuu_12h.Mabu;
import nro.models.boss.MajinBuu_12h.Yacon;
import nro.models.boss.MajinBuu_14h.Mabu2H;
import nro.models.boss.MajinBuu_14h.SuperBu;
import nro.models.boss.tieu_doi_sat_thu_namek.SO1_NM;
import nro.models.boss.tieu_doi_sat_thu_namek.SO2_NM;
import nro.models.boss.tieu_doi_sat_thu_namek.SO3_NM;
import nro.models.boss.tieu_doi_sat_thu_namek.SO4_NM;
import nro.models.boss.tieu_doi_sat_thu_namek.TDT_NM;
import nro.models.boss.Nappa.Kuku;
import nro.models.boss.Nappa.MapDauDinh;
import nro.models.boss.Nappa.Rambo;
import nro.models.boss.tieu_doi_sat_thu.SO1;
import nro.models.boss.tieu_doi_sat_thu.SO2;
import nro.models.boss.tieu_doi_sat_thu.SO3;
import nro.models.boss.tieu_doi_sat_thu.SO4;
import nro.models.boss.tieu_doi_sat_thu.TDT;
import nro.models.boss.Tau_PayPay.TaoPaiPai;
import nro.models.boss.yardrat.CHIENBINH0;
import nro.models.boss.yardrat.CHIENBINH1;
import nro.models.boss.yardrat.CHIENBINH2;
import nro.models.boss.yardrat.CHIENBINH3;
import nro.models.boss.yardrat.CHIENBINH4;
import nro.models.boss.yardrat.CHIENBINH5;
import nro.models.boss.yardrat.DOITRUONG5;
import nro.models.boss.yardrat.TANBINH0;
import nro.models.boss.yardrat.TANBINH1;
import nro.models.boss.yardrat.TANBINH2;
import nro.models.boss.yardrat.TANBINH3;
import nro.models.boss.yardrat.TANBINH4;
import nro.models.boss.yardrat.TANBINH5;
import nro.models.boss.yardrat.TAPSU0;
import nro.models.boss.yardrat.TAPSU1;
import nro.models.boss.yardrat.TAPSU2;
import nro.models.boss.yardrat.TAPSU3;
import nro.models.boss.yardrat.TAPSU4;
import nro.models.boss.event.Halloween.BiMa;
import nro.models.boss.event.Halloween.Doi;
import nro.models.boss.event_hung_vuong.SonTinh;
import nro.models.boss.event_hung_vuong.ThuyTinh;
import nro.models.boss.event_trung_thu.KhiDot;
import nro.models.boss.event_trung_thu.NguyetThan;
import nro.models.boss.event_trung_thu.NhatThan;
import nro.models.boss.event_tet.LanCon;
import nro.models.boss.event_noel.OngGiaNoel;
import nro.models.player.Player;
import nro.models.network.Message;
import nro.models.map.service.MapService;
import java.util.ArrayList;
import java.util.List;
import nro.models.boss.cumber.Cumber;
import nro.models.map.Zone;
import nro.models.mob_bigboss.GauTuongCuop;
import nro.models.server.Maintenance;
import nro.models.server.ServerManager;
import nro.models.utils.Functions;
import nro.models.utils.Logger;
import nro.models.services.ItemService;

public class BossManager implements Runnable {

    private static BossManager instance;
    public static byte ratioReward = 10;

    public static BossManager gI() {
        if (instance == null) {
            instance = new BossManager();
        }
        return instance;
    }

    public BossManager() {
        this.bosses = new ArrayList<>();
    }

    protected final List<Boss> bosses;

    public List<Boss> getBosses() {
        return this.bosses;
    }

    public void addBoss(Boss boss) {
        this.bosses.add(boss);
    }

    public void removeBoss(Boss boss) {
        this.bosses.remove(boss);
    }

    public void loadBoss() {
        this.createBoss(BossID.TIEU_DOI_TRUONG);
        this.createBoss(BossID.TIEU_DOI_TRUONG_NM);
        this.createBoss(BossID.BOJACK);
        this.createBoss(BossID.SUPER_BOJACK);
        this.createBoss(BossID.KING_KONG);
        this.createBoss(BossID.XEN_BO_HUNG, 1);
        this.createBoss(BossID.SIEU_BO_HUNG, 1);
        this.createBoss(BossID.KUKU, 5);
        this.createBoss(BossID.MAP_DAU_DINH, 5);
        this.createBoss(BossID.RAMBO, 5);
        this.createBoss(BossID.FIDE);
        this.createBoss(BossID.ANDROID_14);
        this.createBoss(BossID.DR_KORE);
        this.createBoss(BossID.CUMBER);
        this.createBoss(BossID.COOLER, 1);
        this.createBoss(BossID.BLACK_GOKU, 2);
        this.createBoss(BossID.GOLDEN_FRIEZA, 1);
        this.createBoss(BossID.SOI_HEC_QUYN1, 2);
        this.createBoss(BossID.AN_TROM, 5);
        this.createBoss(BossID.O_DO1, 5);

    }

    public void createBoss(int bossID, int total) {
        for (int i = 0; i < total; i++) {
            createBoss(bossID);
        }
    }

    public Boss createBoss(int bossID) {
        try {
            return switch (bossID) {               
                case BossID.BROLY ->
                    new Broly();
                case BossID.TAP_SU_0 ->
                    new TAPSU0();
                case BossID.TAP_SU_1 ->
                    new TAPSU1();
                case BossID.TAP_SU_2 ->
                    new TAPSU2();
                case BossID.TAP_SU_3 ->
                    new TAPSU3();
                case BossID.TAP_SU_4 ->
                    new TAPSU4();
                case BossID.TAN_BINH_5 ->
                    new TANBINH5();
                case BossID.TAN_BINH_0 ->
                    new TANBINH0();
                case BossID.TAN_BINH_1 ->
                    new TANBINH1();
                case BossID.TAN_BINH_2 ->
                    new TANBINH2();
                case BossID.TAN_BINH_3 ->
                    new TANBINH3();
                case BossID.TAN_BINH_4 ->
                    new TANBINH4();
                case BossID.CHIEN_BINH_5 ->
                    new CHIENBINH5();
                case BossID.CHIEN_BINH_0 ->
                    new CHIENBINH0();
                case BossID.CHIEN_BINH_1 ->
                    new CHIENBINH1();
                case BossID.CHIEN_BINH_2 ->
                    new CHIENBINH2();
                case BossID.CHIEN_BINH_3 ->
                    new CHIENBINH3();
                case BossID.CHIEN_BINH_4 ->
                    new CHIENBINH4();
                case BossID.DOI_TRUONG_5 ->
                    new DOITRUONG5();
                case BossID.SO_4 ->
                    new SO4();
                case BossID.SO_3 ->
                    new SO3();
                case BossID.SO_2 ->
                    new SO2();
                case BossID.SO_1 ->
                    new SO1();
                case BossID.TIEU_DOI_TRUONG ->
                    new TDT();
                case BossID.SO_4_NM ->
                    new SO4_NM();
                case BossID.SO_3_NM ->
                    new SO3_NM();
                case BossID.SO_2_NM ->
                    new SO2_NM();
                case BossID.SO_1_NM ->
                    new SO1_NM();
                case BossID.TIEU_DOI_TRUONG_NM ->
                    new TDT_NM();
                case BossID.BUJIN ->
                    new BUJIN();
                case BossID.KOGU ->
                    new KOGU();
                case BossID.ZANGYA ->
                    new ZANGYA();
                case BossID.BIDO ->
                    new BIDO();
                case BossID.BOJACK ->
                    new BOJACK();
                case BossID.SUPER_BOJACK ->
                    new SUPER_BOJACK();
                case BossID.KUKU ->
                    new Kuku();
                case BossID.MAP_DAU_DINH ->
                    new MapDauDinh();
                case BossID.RAMBO ->
                    new Rambo();
                case BossID.TAU_PAY_PAY_DONG_NAM_KARIN ->
                    new TaoPaiPai();
                case BossID.DRABURA ->
                    new Drabura();
                case BossID.BUI_BUI ->
                    new BuiBui();
                case BossID.BUI_BUI_2 ->
                    new BuiBui2();
                case BossID.YA_CON ->
                    new Yacon();
                case BossID.DRABURA_2 ->
                    new Drabura2();
                case BossID.GOKU ->
                    new Goku();
                case BossID.CADIC ->
                    new Cadic();
                case BossID.MABU_12H ->
                    new Mabu();
                case BossID.DRABURA_3 ->
                    new Drabura3();
                case BossID.MABU ->
                    new Mabu2H();
                case BossID.SUPERBU ->
                    new SuperBu();
                case BossID.FIDE ->
                    new Fide();
                case BossID.DR_KORE ->
                    new DrKore();
                case BossID.ANDROID_19 ->
                    new Android19();
                case BossID.ANDROID_13 ->
                    new Android13();
                case BossID.ANDROID_14 ->
                    new Android14();
                case BossID.ANDROID_15 ->
                    new Android15();
                case BossID.PIC ->
                    new Pic();
                case BossID.POC ->
                    new Poc();
                case BossID.KING_KONG ->
                    new KingKong();
                case BossID.XEN_BO_HUNG ->
                    new XenBoHung();
                case BossID.SIEU_BO_HUNG ->
                    new SieuBoHung();
                case BossID.XEN_CON_1 ->
                    new XENCON1();
                case BossID.XEN_CON_2 ->
                    new XENCON2();
                case BossID.XEN_CON_3 ->
                    new XENCON3();
                case BossID.XEN_CON_4 ->
                    new XENCON4();
                case BossID.XEN_CON_5 ->
                    new XENCON5();
                case BossID.XEN_CON_6 ->
                    new XENCON6();
                case BossID.XEN_CON_7 ->
                    new XENCON7();
                case BossID.COOLER ->
                    new Cooler();
                case BossID.KHIDOT ->
                    new KhiDot();
                case BossID.NGUYETTHAN ->
                    new NguyetThan();
                case BossID.NHATTHAN ->
                    new NhatThan();
                case BossID.GOLDEN_FRIEZA ->
                    new GoldenFrieza();
                case BossID.DEATH_BEAM_1 ->
                    new DeathBeam1();
                case BossID.DEATH_BEAM_2 ->
                    new DeathBeam2();
                case BossID.DEATH_BEAM_3 ->
                    new DeathBeam3();
                case BossID.DEATH_BEAM_4 ->
                    new DeathBeam4();
                case BossID.DEATH_BEAM_5 ->
                    new DeathBeam5();
                case BossID.BIMA ->
                    new BiMa();
                case BossID.DOI ->
                    new Doi();
                case BossID.ONG_GIA_NOEL ->
                    new OngGiaNoel();
                case BossID.SON_TINH ->
                    new SonTinh();
                case BossID.THUY_TINH ->
                    new ThuyTinh();
                case BossID.LAN_CON ->
                    new LanCon();
                case BossID.SOI_HEC_QUYN1 ->
                    new SoiHecQuyn();
                case BossID.O_DO1 ->
                    new Odo();
                case BossID.Virut ->
                    new Virut();
                case BossID.BLACK_GOKU ->
                    new BlackGoku();
                case BossID.CUMBER ->
                    new Cumber();
                case BossID.AN_TROM ->
                    new AnTrom();
                case BossID.RONG_NHI ->
                    new RongNhi();
                default ->
                    null;
            };
        } catch (Exception e) {
            Logger.error(e + "\n");
            return null;
        }
    }

    public Boss getBoss(int id) {
        try {
            Boss boss = this.bosses.get(id);
            if (boss != null) {
                return boss;
            }
        } catch (Exception e) {
        }
        return null;
    }

    public void showListBoss(Player player) {
        if (!player.isAdmin()) {
            return;
        }
        player.idMark.setMenuType(3);
        Message msg;
        try {
            List<Boss> listedBosses = new ArrayList<>();
            List<Integer> bossIndexes = new ArrayList<>();
            for (int i = 0; i < bosses.size(); i++) {
                Boss boss = bosses.get(i);
                if (isBossVisibleInAdminCheck(boss)) {
                    listedBosses.add(boss);
                    bossIndexes.add(i);
                }
            }
            List<Boss> brolyBosses = BrolyManager.gI().getBosses();
            for (int i = 0; i < brolyBosses.size(); i++) {
                Boss boss = brolyBosses.get(i);
                if (isBossVisibleInAdminCheck(boss)) {
                    listedBosses.add(boss);
                    bossIndexes.add(bosses.size() + i);
                }
            }

            msg = new Message(-96);
            msg.writer().writeByte(0);
            msg.writer().writeUTF("Boss");
            msg.writer().writeByte(listedBosses.size());
            for (int i = 0; i < listedBosses.size(); i++) {
                Boss boss = listedBosses.get(i);
                int bossIndex = bossIndexes.get(i);
                msg.writer().writeInt(bossIndex);
                msg.writer().writeInt(bossIndex);
                msg.writer().writeShort(boss.data[0].getOutfit()[0]);
                if (player.getSession().version >= 214) {
                    msg.writer().writeShort(-1);
                }
                msg.writer().writeShort(boss.data[0].getOutfit()[1]);
                msg.writer().writeShort(boss.data[0].getOutfit()[2]);
                msg.writer().writeUTF(boss.data[0].getName());
                if (boss.zone != null) {
                    msg.writer().writeUTF(boss.bossStatus.toString());
                    msg.writer().writeUTF(boss.zone.map.mapName + "(" + boss.zone.map.mapId + ") khu " + boss.zone.zoneId
                            + "\nĐồ rơi: " + getBossDropInfo(boss));
                } else {
                    msg.writer().writeUTF(boss.bossStatus.toString());
                    msg.writer().writeUTF("=))\nĐồ rơi: " + getBossDropInfo(boss));
                }
            }

            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    private String getBossDropInfo(Boss boss) {
        short[] itemIds;
        int bossId = (int) boss.id;
        if (boss instanceof SuperBroly) {
            return "Đệ tử";
        }
        if (bossId == BossID.SUPERBU || bossId == BossID.MABU) {
            return "Không rơi đồ";
        }
        switch (bossId) {
            case BossID.TIEU_DOI_TRUONG ->
                itemIds = new short[]{190, 18, 19, 20};
            case BossID.SO_4, BossID.SO_3, BossID.SO_2, BossID.SO_1 ->
                itemIds = new short[]{77, 19, 20};
            case BossID.TIEU_DOI_TRUONG_NM ->
                itemIds = new short[]{77, 433, 19, 20};
            case BossID.SO_4_NM ->
                itemIds = new short[]{77, 429, 19, 20};
            case BossID.SO_3_NM ->
                itemIds = new short[]{77, 430, 19, 20};
            case BossID.SO_2_NM ->
                itemIds = new short[]{77, 431, 19, 20};
            case BossID.SO_1_NM ->
                itemIds = new short[]{77, 432, 19, 20};
            case BossID.BOJACK ->
                itemIds = new short[]{77, 427, 19, 20};
            case BossID.BUJIN ->
                itemIds = new short[]{77, 423};
            case BossID.KOGU ->
                itemIds = new short[]{77, 424};
            case BossID.ZANGYA ->
                itemIds = new short[]{77, 425};
            case BossID.BIDO ->
                itemIds = new short[]{77, 426};
            case BossID.SUPER_BOJACK ->
                itemIds = new short[]{77, 427, 19, 20};
            case BossID.FIDE ->
                itemIds = new short[]{190, 18, 19, 20};
            case BossID.COOLER ->
                itemIds = new short[]{190, 18, 19, 20};
            case BossID.ANDROID_13, BossID.ANDROID_14, BossID.ANDROID_15,
                    BossID.ANDROID_19, BossID.DR_KORE, BossID.PIC, BossID.POC,
                    BossID.KING_KONG ->
                itemIds = new short[]{190, 18, 19, 20};
            case BossID.TRUNG_UY_TRANG, BossID.TRUNG_UY_THEP, BossID.TRUNG_UY_XANH_LO,
                    BossID.NINJA_AO_TIM, BossID.NINJA_AO_TIM1, BossID.NINJA_AO_TIM2,
                    BossID.NINJA_AO_TIM3, BossID.NINJA_AO_TIM4, BossID.NINJA_AO_TIM5,
                    BossID.NINJA_AO_TIM6, BossID.ROBOT_VE_SI ->
                itemIds = new short[]{17};
            case BossID.GAU_TUONG_CUOP ->
                itemIds = new short[]{705};
            case BossID.KUKU, BossID.MAP_DAU_DINH, BossID.RAMBO ->
                itemIds = new short[]{190, 18, 19, 20};
            case BossID.CUMBER, BossID.BLACK_GOKU ->
                itemIds = new short[]{190};
            case BossID.XEN_BO_HUNG, BossID.SIEU_BO_HUNG,
                    BossID.XEN_CON_1, BossID.XEN_CON_2, BossID.XEN_CON_3,
                    BossID.XEN_CON_4, BossID.XEN_CON_5, BossID.XEN_CON_6, BossID.XEN_CON_7 ->
                itemIds = new short[]{190, 18, 19, 20};
            case BossID.GOLDEN_FRIEZA, BossID.DEATH_BEAM_1, BossID.DEATH_BEAM_2,
                    BossID.DEATH_BEAM_3, BossID.DEATH_BEAM_4, BossID.DEATH_BEAM_5 ->
                itemIds = new short[]{629, 190, 18, 19, 20};
            case BossID.DRABURA, BossID.DRABURA_2, BossID.DRABURA_3,
                    BossID.BUI_BUI, BossID.BUI_BUI_2, BossID.YA_CON,
                    BossID.MABU_12H, BossID.GOKU, BossID.CADIC ->
                itemIds = new short[]{190, 18, 19, 20};
            case BossID.RONG_NHI ->
                itemIds = new short[]{1821, 18, 19, 20};
            case BossID.O_DO1 ->
                itemIds = new short[]{1591};
            case BossID.AN_TROM, BossID.Virut, BossID.SOI_HEC_QUYN1 ->
                itemIds = new short[]{190};
            case BossID.SUPER_BROLY ->
                itemIds = new short[]{};
            case BossID.KHIDOT ->
                itemIds = new short[]{1045};
            case BossID.NGUYETTHAN ->
                itemIds = new short[]{2123};
            case BossID.NHATTHAN ->
                itemIds = new short[]{2124};
            case BossID.DOI ->
                itemIds = new short[]{585};
            case BossID.BIMA ->
                itemIds = new short[]{585};
            case BossID.ONG_GIA_NOEL ->
                itemIds = new short[]{648};
            case BossID.SON_TINH ->
                itemIds = new short[]{421};
            case BossID.THUY_TINH ->
                itemIds = new short[]{422};
            case BossID.TAP_SU_0, BossID.TAP_SU_1, BossID.TAP_SU_2, BossID.TAP_SU_3,
                    BossID.TAP_SU_4, BossID.TAN_BINH_5, BossID.TAN_BINH_0,
                    BossID.TAN_BINH_1, BossID.TAN_BINH_2, BossID.TAN_BINH_3,
                    BossID.TAN_BINH_4, BossID.CHIEN_BINH_5, BossID.CHIEN_BINH_0,
                    BossID.CHIEN_BINH_1, BossID.CHIEN_BINH_2, BossID.CHIEN_BINH_3,
                    BossID.CHIEN_BINH_4, BossID.DOI_TRUONG_5 ->
                itemIds = new short[]{590};
            case BossID.POCOLO ->
                itemIds = new short[]{638};
            case BossID.SUPERBU, BossID.MABU ->
                itemIds = new short[]{};
            default ->
                itemIds = new short[]{};
        }

        if (itemIds.length == 0) {
            return "Chưa cấu hình";
        }
        StringBuilder result = new StringBuilder();
        for (short itemId : itemIds) {
            if (result.length() > 0) {
                result.append(", ");
            }
            try {
                String name = ItemService.gI().getTemplate(itemId).name;
                if (name != null && !name.isEmpty()) {
                    result.append(name);
                } else {
                    result.append("Vật phẩm #").append(itemId);
                }
            } catch (Exception e) {
                result.append("Vật phẩm #").append(itemId);
            }
        }
        return result.toString();
    }

    private boolean isBossVisibleInAdminCheck(Boss boss) {
        int bossId = (int) boss.id;
        if (bossId == BossID.SOI_HEC_QUYN1 || bossId == BossID.AN_TROM || bossId == BossID.O_DO1) {
            return false;
        }

        int mapId = boss.data[0].getMapJoin()[0];
        return !MapService.gI().isMapBossFinal(mapId)
                && !MapService.gI().isMapHuyDiet(mapId)
                && !MapService.gI().isMapCadic(mapId)
                && !MapService.gI().isMapYardart(mapId)
                && !MapService.gI().isMapMaBu(mapId)
                && !MapService.gI().isMapBlackBallWar(mapId);
    }

    public Boss getBossFromAdminCheck(int bossIndex) {
        if (bossIndex < bosses.size()) {
            return getBoss(bossIndex);
        }
        int brolyIndex = bossIndex - bosses.size();
        List<Boss> brolyBosses = BrolyManager.gI().getBosses();
        return brolyIndex >= 0 && brolyIndex < brolyBosses.size()
                ? brolyBosses.get(brolyIndex)
                : null;
    }

    public Boss getBossById(int bossId) {
        return this.bosses.stream().filter(boss -> boss.id == bossId && !boss.isDie()).findFirst().orElse(null);
    }

    public boolean checkBosses(Zone zone, int BossID) {
        return this.bosses.stream().filter(boss -> boss.id == BossID && boss.zone != null && boss.zone.equals(zone) && !boss.isDie()).findFirst().orElse(null) != null;
    }

    public Player findBossClone(Player player) {
        return player.zone.getBosses().stream().filter(boss -> boss.id < -100_000_000 && !boss.isDie()).findFirst().orElse(null);
    }

    public Boss getBossById(int bossId, int mapId, int zoneId) {
        return this.bosses.stream().filter(boss -> boss.id == bossId && boss.zone != null && boss.zone.map.mapId == mapId && boss.zone.zoneId == zoneId && !boss.isDie()).findFirst().orElse(null);
    }

    @Override
    public void run() {
        while (ServerManager.isRunning) {
            try {
                long st = System.currentTimeMillis();
                for (Boss boss : this.bosses) {
                    boss.update();
                }
                Thread.sleep(1500 - (System.currentTimeMillis() - st));
            } catch (Exception ignored) {
            }
        }
    }
}
