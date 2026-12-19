package nro.models.npc_list;import nro.models.npc.Npc;
import nro.models.player.Player;
import nro.models.map.service.ChangeMapService;
import nro.models.utils.Util;

import nro.models.services.Service;
import nro.models.utils.TimeUtil;

public class Tapion extends Npc {

    public Tapion(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            if (mapId == 19) {
                this.createOtherMenu(player, 0, "Ác quỷ truyền thuyết Hirudegarn\nđã thoát khỏi phong ấn ngàn năm\nHãy giúp tôi chế ngự nó", "OK", "Từ chối");
            } else if (mapId == 126) {
                this.createOtherMenu(player, 0, "Tôi sẽ đưa bạn về", "OK", "Từ chối");
            }
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player)) {
            switch (select) {
                case 0 -> {
                    if (mapId == 19) {
                        if (player.nPoint.power < 2_000_000_000L) {
                            Service.gI().sendThongBao(player,
                                    "Yêu cầu sức mạnh tối thiểu 2 tỷ và kích hoạt thành viên mới được vào Thành phố Santa");
                        } else if (player.getSession() == null || !player.getSession().actived) {
                            Service.gI().sendThongBao(player,
                                    "Yêu cầu kích hoạt thành viên mới được vào Thành phố Santa");
                        } else if (TimeUtil.isHirudegarnMapOpen()) {
                            ChangeMapService.gI().changeMapNonSpaceship(player, 126, 200 + Util.nextInt(-100, 100), 360);
                        } else {
                            Service.gI().sendThongBao(player,
                                    "Thành phố Santa mở cửa hằng ngày từ 10h-11h và 15h-16h");
                        }
                    } else if (mapId == 126) {
                        ChangeMapService.gI().changeMapNonSpaceship(player, 19, 1000 + Util.nextInt(-100, 100), 360);
                    }
                }
            }
        }
    }
}