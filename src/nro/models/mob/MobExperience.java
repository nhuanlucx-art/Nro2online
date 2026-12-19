package nro.models.mob;

import nro.models.consts.ConstMap;
import nro.models.player.Player;
import nro.models.services.Service;

/** Cấp dùng để so với quái, không thay đổi danh hiệu hay giới hạn sức mạnh. */
final class MobExperience {

    // Đến cấp 13 dùng các mốc sẵn có (10 tỷ). Quái Xên có cấp 11–18, Cold 19–22.
    private static final long[] POWER_FROM_LEVEL_14 = {
        15_000_000_000L, 18_000_000_000L, 20_000_000_000L,
        25_000_000_000L, 30_000_000_000L, 35_000_000_000L,
        40_000_000_000L, 50_000_000_000L, 55_000_000_000L
    };

    // Từ 6 cấp chỉ còn mức tối thiểu của bản đồ.
    private static final int[] WEAKER_MOB_PERCENT = {100, 60, 30, 10, 3, 1};
    private static final int[] STRONGER_MOB_PERCENT = {100, 100, 80, 60, 40, 25};

    private MobExperience() {
    }

    static int playerLevel(Player player) {
        long power = player.nPoint.power;
        for (int i = POWER_FROM_LEVEL_14.length - 1; i >= 0; i--) {
            if (power >= POWER_FROM_LEVEL_14[i]) {
                return 14 + i;
            }
        }
        return Service.gI().getCurrLevel(player);
    }

    static int mobLevel(Mob mob) {
        if (mob.zone == null) {
            return mob.level;
        }
        // Phó bản khởi điểm 2 tỷ SM (cấp 11), mỗi 10 mức khó tăng một cấp.
        if (mob.zone.dungeonLevel > 0) {
            return Math.max(mob.level, 11 + mob.zone.dungeonLevel / 10);
        }
        // Map 155 yêu cầu trên 40 tỷ nhưng dữ liệu quái ở đây ghi cấp 1.
        if (mob.zone.map.mapId == ConstMap.HANH_TINH_NGUC_TU) {
            return Math.max(20, mob.level);
        }
        return mob.level;
    }

    static boolean isWeakMob(int playerLevel, int mobLevel) {
        return playerLevel - mobLevel >= WEAKER_MOB_PERCENT.length;
    }

    static long adjust(long amount, int playerLevel, int mobLevel, int minimum) {
        if (amount <= 0) {
            return 0;
        }
        if (isWeakMob(playerLevel, mobLevel)) {
            return minimum;
        }
        int gap = playerLevel - mobLevel;
        int percent = gap >= 0 ? WEAKER_MOB_PERCENT[gap]
                : STRONGER_MOB_PERCENT[Math.min(-gap, STRONGER_MOB_PERCENT.length - 1)];
        return Math.max(minimum, amount / 100 * percent + amount % 100 * percent / 100);
    }
}
