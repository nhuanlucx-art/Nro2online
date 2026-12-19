package nro.models.player;

import nro.models.consts.ConstItem;
import nro.models.item.Item;
import nro.models.services.InventoryService;
import nro.models.services.ItemService;
import nro.models.services.Service;
import nro.models.utils.TimeUtil;
import nro.models.utils.Util;

/**
 *
 * @author By Mr Blue
 * 
 */

public class RewardBlackBall {

    private static final long TIME_REWARD = 79_200_000L;
    public static final long ITEM_DURATION = 79_200_000L;

    public static final int R1S_1 = 20;
    public static final int R1S_2 = 21;
    public static final int R2S_1 = 35;
    public static final int R2S_2 = 20;
    public static final int R3S_1 = 35;
    public static final int R3S_2 = 10;
    public static final int R4S_1 = 10;
    public static final int R4S_2 = 35;
    public static final int R5S_1 = 35;  // Sửa từ 18 -> 35% để khớp với mô tả
    public static final int R5S_2 = 20;
    public static final int R5S_3 = 20;
    public static final int R6S_1 = 40;
    public static final int R6S_2 = 20;
    public static final int R7S_1 = 14;
    public static final int R7S_2 = 15;

    public static final int TIME_WAIT = 3600000;
    private Player player;

    public long[] timeOutOfDateReward;
    public int[] quantilyBlackBall;
    public long[] lastTimeGetReward;

    public RewardBlackBall(Player player) {
        this.player = player;
        this.timeOutOfDateReward = new long[7];
        this.lastTimeGetReward = new long[7];
        this.quantilyBlackBall = new int[7];
    }

    public void reward(byte star) {
        int index = star - 1;
        long now = System.currentTimeMillis();
        int pending = this.timeOutOfDateReward[index] > now
                ? Math.max(1, this.quantilyBlackBall[index]) : 0;
        this.quantilyBlackBall[index] = pending + 1;
        this.timeOutOfDateReward[index] = now + TIME_REWARD;
    }

    public void expirePendingRewards(long now) {
        for (int i = 0; i < timeOutOfDateReward.length; i++) {
            if (timeOutOfDateReward[i] > 0 && timeOutOfDateReward[i] <= now) {
                timeOutOfDateReward[i] = 0;
                quantilyBlackBall[i] = 0;
            }
        }
    }

    public void getRewardSelect(byte select) {
        expirePendingRewards(System.currentTimeMillis());
        int index = 0;
        for (int i = 0; i < timeOutOfDateReward.length; i++) {
            if (timeOutOfDateReward[i] > System.currentTimeMillis()) {
                index++;
                if (index == select + 1) {
                    getReward(i + 1);
                    break;
                }
            }
        }
    }

    private void getReward(int star) {
        if (TimeUtil.isBlackBallWarOpen()) {
            Service.gI().sendThongBao(player, "Chỉ có thể nhận thưởng sau khi sự kiện kết thúc lúc 21:00.");
            return;
        }
        int index = star - 1;
        if (timeOutOfDateReward[index] <= System.currentTimeMillis()
                || !Util.canDoWithTime(lastTimeGetReward[index], TIME_WAIT)) {
            Service.gI().sendThongBao(player, "Chờ Đi....");
            return;
        }

        long rewardDeadline = timeOutOfDateReward[index];
        if (rewardDeadline <= System.currentTimeMillis()) {
            Service.gI().sendThongBao(player, "Phần thưởng Ngọc rồng sao đen đã hết hạn.");
            return;
        }

        int tempId = ConstItem.NGOC_RONG_1_SAO_DEN + (star - 1);
        Item item = ItemService.gI().createNewItem((short) tempId, 1);
        item.expire = rewardDeadline;
        item.itemOptions.add(new Item.ItemOption(30, 0));
        if (!InventoryService.gI().addItemList(player.inventory.itemsBag, item)) {
            Service.gI().sendThongBao(player, "Hành trang đã đầy, hãy dọn đồ trước khi nhận thưởng");
            return;
        }

        lastTimeGetReward[index] = System.currentTimeMillis();
        int pending = Math.max(1, quantilyBlackBall[index]) - 1;
        quantilyBlackBall[index] = pending;
        if (pending == 0) {
            timeOutOfDateReward[index] = 0;
        }
        
        // Cập nhật đầy đủ để áp dụng chỉ số ngay lập tức
        InventoryService.gI().sendItemBags(player);
        
        // Tính lại toàn bộ chỉ số
        player.nPoint.calPoint();
        
        // Gửi thông tin chỉ số mới về client
        Service.gI().point(player);
        Service.gI().Send_Info_NV(player);
        
        // Gửi lại HP/MP/Money để hiển thị HP, MP mới (do có thể tăng max)
        nro.models.services.PlayerService.gI().sendInfoHpMpMoney(player);
        
        Service.gI().sendThongBao(player, "Bạn đã nhận thành công Ngọc rồng " + star + " sao đen và chỉ số đã được áp dụng!");
    }

    public boolean hasActiveItem(int star) {
        if (player == null || player.inventory == null || star < 1 || star > 7) {
            return false;
        }
        int itemId = ConstItem.NGOC_RONG_1_SAO_DEN + star - 1;
        long now = System.currentTimeMillis();
        for (Item item : player.inventory.itemsBag) {
            if (item != null && item.isNotNullItem() && item.template.id == itemId && item.expire > now) {
                return true;
            }
        }
        return false;
    }

    public void dispose() {
        this.player = null;
    }
}
