package nro.models.npc_list;
import nro.models.consts.ConstNpc;
import nro.models.map.phoban.RedRibbonHQ;
import nro.models.services_dungeon.RedRibbonHQService;
import nro.models.npc.Npc;
import nro.models.player.Player;
import nro.models.map.service.NpcService;

public class LinhCanh extends Npc {

    public LinhCanh(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            if (player.clan == null) {
                NpcService.gI().createTutorial(player, tempId, this.avartar,
                        "Chỉ tiếp các bang hội, miễn tiếp khách vãng lai");
                return;
            }
            RedRibbonHQ active = player.clan.doanhTrai;
            if (active != null && active.isActiveFor(player)) {
                createOtherMenu(player, ConstNpc.MENU_JOIN_DOANH_TRAI,
                        "Doanh Trại của bang vẫn đang mở. Bạn muốn tham gia không?",
                        "Vào\n(miễn phí)", "Không", "Hướng\ndẫn\nthêm");
                return;
            }
            if (!RedRibbonHQ.hasNearbyClanmate(player)) {
                NpcService.gI().createTutorial(player, tempId, this.avartar,
                        "Cần ít nhất 1 đồng đội cùng bang đứng cạnh bạn tại Lính Canh.");
                return;
            }
            createOtherMenu(player, ConstNpc.MENU_JOIN_DOANH_TRAI,
                    "Chỉ đồng đội cùng bang đứng gần và đủ điều kiện mới được vào cùng.\nThành viên đủ điều kiện có thể vào sau khi trại còn mở. Cả bang dùng chung 1 lượt, đặt lại lúc 6 giờ sáng.",
                    "Vào\n(miễn phí)", "Không", "Hướng\ndẫn\nthêm");
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player)) {
            switch (player.idMark.getIndexMenu()) {
                case ConstNpc.MENU_JOIN_DOANH_TRAI -> {
                    if (select == 0) {
                        RedRibbonHQService.gI().joinDoanhTrai(player);
                    } else if (select == 2) {
                        NpcService.gI().createTutorial(player, tempId, this.avartar, ConstNpc.HUONG_DAN_DOANH_TRAI);
                    }
                }
                case ConstNpc.IGNORE_MENU -> {
                    if (select == 1) {
                        NpcService.gI().createTutorial(player, tempId, this.avartar, ConstNpc.HUONG_DAN_DOANH_TRAI);
                    }
                }
            }
        }
    }
}
