package nro.models.boss.Boss_Manager;

import java.util.HashSet;
import java.util.Set;
import nro.models.boss.BossID;
import nro.models.boss.event_noel.OngGiaNoel;
import nro.models.map.Map;
import nro.models.map.Zone;
import nro.models.server.Manager;
import nro.models.utils.Logger;

public final class ChristmasEventManager extends BossManager {

    private static final ChristmasEventManager INSTANCE = new ChristmasEventManager();
    private boolean enabled;

    private ChristmasEventManager() {
    }

    public static ChristmasEventManager gI() {
        return INSTANCE;
    }

    public synchronized void start() {
        enabled = true;
    }

    public void update() {
        update(System.currentTimeMillis());
    }

    public synchronized void update(long now) {
        if (!enabled) {
            return;
        }
        // Dùng chính Zone vì nhiều bản đồ có cùng số khu.
        Set<Zone> occupied = new HashSet<>();
        for (int i = bosses.size() - 1; i >= 0; i--) {
            OngGiaNoel santa = (OngGiaNoel) bosses.get(i);
            if (santa.zone != null) {
                occupied.add(santa.zone);
                try {
                    santa.update(now);
                } catch (Exception e) {
                    Logger.logException(ChristmasEventManager.class, e);
                }
            }
            if (santa.zone == null) {
                bosses.remove(i);
            }
        }
        for (Map map : Manager.MAPS) {
            if (!OngGiaNoel.allowsMap(map)) {
                continue;
            }
            for (Zone zone : map.zones) {
                if (occupied.contains(zone) || !OngGiaNoel.canSpawn(zone, now)) {
                    continue;
                }
                // Hàm khởi tạo Boss tự đăng ký vào danh sách của sự kiện.
                OngGiaNoel santa = (OngGiaNoel) BossManager.gI().createBoss(BossID.ONG_GIA_NOEL);
                if (santa != null) {
                    santa.zoneFinal = zone;
                    santa.update(now);
                    occupied.add(zone);
                }
            }
        }
    }
}
