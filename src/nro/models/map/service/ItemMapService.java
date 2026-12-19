package nro.models.map.service;

import nro.models.map.ItemMap;
import nro.models.consts.ConstNpc;
import nro.models.map.Zone;
import nro.models.player.Player;
import nro.models.network.Message;
import nro.models.services.Service;
import nro.models.utils.Logger;
import nro.models.utils.Util;

public class ItemMapService {

    private static ItemMapService instance;

    public static ItemMapService gI() {
        if (instance == null) {
            instance = new ItemMapService();
        }
        return instance;
    }

    public void pickItem(Player player, int itemMapId, boolean autoPickup) {
        if (player == null || player.zone == null || player.idMark == null) {
            return;
        }
        if (autoPickup || player.isBot) {
            if (!player.zone.pickItemAutomatically(player, itemMapId)) {
                return;
            }
        } else {
            Zone area = player.zone;
            ItemMap target = area.getItemMapByItemMapId(itemMapId);
            if (target == null) {
                return;
            }
            // Gói -20 chỉ có ID vật phẩm, kể cả khi mod tự gửi.
            if (target.requiresManualPickup()) {
                requestGiftPickup(player, target);
                return;
            }
            if (!Util.canDoWithTime(player.idMark.getLastTimePickItem(), 1000)) {
                return;
            }
            area.pickItem(player, itemMapId);
        }
        player.idMark.setLastTimePickItem(System.currentTimeMillis());
    }

    private static final long PROMPT_MS = 15_000L;

    private void requestGiftPickup(Player player, ItemMap box) {
        var mark = player.idMark;
        synchronized (mark) {
            long now = System.currentTimeMillis();
            if (!player.isPl() || box.zone != player.zone || box.isPickedUp
                    || (mark.getPendingChristmasGift() != null && now - mark.getChristmasGiftPromptAt() < PROMPT_MS)) {
                return;
            }
            mark.setPendingChristmasGift(box);
            mark.setChristmasGiftPromptAt(now);
            NpcService.gI().createMenuConMeo(player, ConstNpc.CONFIRM_CHRISTMAS_PICKUP, -1,
                    "Dùng 1 tất Giáng sinh để nhặt hộp quà này?", "Nhặt quà", "Bỏ qua");
        }
    }

    public void confirmGiftPickup(Player player, int select) {
        var mark = player.idMark;
        ItemMap box;
        synchronized (mark) {
            if (mark.getIndexMenu() != ConstNpc.CONFIRM_CHRISTMAS_PICKUP) {
                return;
            }
            box = mark.getPendingChristmasGift();
            mark.setPendingChristmasGift(null);
            mark.setIndexMenu(ConstNpc.IGNORE_MENU);
            if (select != 0 || box == null || System.currentTimeMillis() - mark.getChristmasGiftPromptAt() >= PROMPT_MS) {
                return;
            }
        }
        Zone area = player.zone;
        if (player.isPl() && !player.isDie() && area != null && box.zone == area && box.requiresManualPickup()) {
            area.pickConfirmedGift(player, box);
        }
    }

    public void removeItemMapAndSendClient(ItemMap itemMap) {
        sendItemMapDisappear(itemMap);
        removeItemMap(itemMap);
    }

    public void sendItemMapDisappear(ItemMap itemMap) {
        Message msg;
        try {
            msg = new Message(-21);
            msg.writer().writeShort(itemMap.itemMapId);
            Service.gI().sendMessAllPlayerInMap(itemMap.zone, msg);
            msg.cleanup();
        } catch (Exception e) {
            Logger.logException(ItemMapService.class, e);
        }
    }

    public void removeItemMap(ItemMap itemMap) {
        itemMap.zone.removeItemMap(itemMap);
        itemMap.dispose();
    }

    public boolean findItemMapByPlayer(Player player, int tempId) {
        for (ItemMap it : player.zone.items) {
            if (it.playerId == player.id && it.itemTemplate.id == tempId) {
                return true;
            }
        }
        return false;
    }

    public boolean isBlackBall(int tempId) {
        return tempId >= 372 && tempId <= 378;
    }

    public boolean isNamecBall(int tempId) {
        return tempId >= 353 && tempId <= 360;
    }

    public boolean isNamecBallStone(int tempId) {
        return tempId == 362;
    }
}
