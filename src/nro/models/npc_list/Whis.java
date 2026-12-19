package nro.models.npc_list;

import nro.models.boss.BossID;
import nro.models.combine.CombineService;
import nro.models.consts.ConstNpc;
import nro.models.map.service.ChangeMapService;
import nro.models.npc.Npc;
import nro.models.player.Player;
import nro.models.server.Manager;
import nro.models.services.Service;
import nro.models.services_dungeon.TrainingService;
import nro.models.shop.ShopService;

public class Whis extends Npc {

    private static final int COST_HD = 50_000_000;

    public Whis(int mapId, int status, int cx, int cy, int tempId, int avatar) {
        super(mapId, status, cx, cy, tempId, avatar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (!canOpenNpc(player)) {
            return;
        }

        switch (this.mapId) {
            case 154 ->
                createOtherMenu(player, ConstNpc.BASE_MENU,
                        "Thử đánh với ta xem nào.\nNgươi còn 1 lượt nữa cơ mà.",
                        //"Nói chuyện",
                         "Top 100", "[LV:" + (player.traning.getTop() + 1) + "]");
            case 164 ->
                createOtherMenu(player, ConstNpc.BASE_MENU,
                        "Ta có thể giúp gì cho ngươi?", "Quay về", "Từ chối");
            case 48 ->
                createOtherMenu(player, ConstNpc.BASE_MENU, "Coming Soon");
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (!canOpenNpc(player)) {
            return;
        }

        if (player.idMark.isBaseMenu()) {
            handleBaseMenu(player, select);
        } else {
            switch (player.idMark.getIndexMenu()) {
                case 5 ->
                    handleCheTaoTrangBiThienSu(player, select);
                case CombineService.CHE_TAO_TRANG_BI_THIEN_SU -> {
                    if (select == 0) {
                        CombineService.gI().startCombine(player);
                    }
                }
            }
        }
    }

    private void handleBaseMenu(Player player, int select) {
        switch (select) {
            case 0 -> {
             //   if (this.mapId == 154) {
              //      createOtherMenu(player, 5,
               //             "Ta sẽ giúp ngươi chế tạo trang bị thiên sứ",
              //              "Shop thiên sứ", "Chế tạo", "Từ chối");
              //  } else if (this.mapId == 164) {
                    ChangeMapService.gI().changeMapInYard(player, 154, -1, 758);
              //  }
           // }
           // case 2 -> {
                if (this.mapId == 154) {
                    Service.gI().showListTop(player, Manager.Topwhis);
                }
            }
            case 3 -> {
                if (this.mapId == 154) {
                    TrainingService.gI().callBoss(player, BossID.WHIS, false);
                }
            }
        }
    }

    private void handleCheTaoTrangBiThienSu(Player player, int select) {
        switch (select) {
            case 0 ->
                ShopService.gI().opendShop(player, "THIEN_SU", false);
            case 1 -> {
                if (!player.setClothes.checkSetDes()) {
                    createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Ngươi hãy trang bị đủ 5 món trang bị Hủy Diệt rồi ta nói chuyện tiếp.", "OK");
                } else {
                    CombineService.gI().openTabCombine(player, CombineService.CHE_TAO_TRANG_BI_THIEN_SU);
                }
            }
        }
    }

}
