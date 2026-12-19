package nro.models.boss.Boss_Manager;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import nro.models.boss.Boss;
import nro.models.boss.Broly.SuperBroly;
import nro.models.map.Map;
import nro.models.map.Zone;
import nro.models.server.Manager;
import nro.models.server.ServerManager;
import nro.models.utils.Functions;
import nro.models.utils.Logger;
import nro.models.utils.TimeUtil;
import nro.models.utils.Util;

public final class BrolyManager extends BossManager {

    private static final BrolyManager INSTANCE = new BrolyManager();
    private LocalDateTime lastWave = LocalDateTime.MIN;

    private BrolyManager() {
    }

    public static BrolyManager gI() {
        return INSTANCE;
    }

    @Override
    public synchronized void addBoss(Boss boss) {
        super.addBoss(boss);
    }

    @Override
    public synchronized void removeBoss(Boss boss) {
        super.removeBoss(boss);
    }

    @Override
    public synchronized List<Boss> getBosses() {
        // Broly có thể biến hình hoặc rời map ngay trong lúc cập nhật danh sách.
        return List.copyOf(bosses);
    }

    private static boolean isSpawnTime(int hour) {
        return hour >= 12 || hour < 5;
    }

    synchronized void spawnScheduled(LocalDateTime now) {
        if (!isSpawnTime(now.getHour()) || now.getMinute() % 30 != 0) {
            return;
        }
        LocalDateTime wave = now.truncatedTo(ChronoUnit.MINUTES);
        if (!wave.isAfter(lastWave)) {
            return;
        }
        long spawnTime = now.atZone(TimeUtil.VIETNAM_ZONE).toInstant().toEpochMilli();
        Set<Integer> occupiedMaps = new HashSet<>();
        for (Boss boss : bosses) {
            Zone zone = boss.zone;
            if (boss instanceof SuperBroly && zone != null) {
                occupiedMaps.add(zone.map.mapId);
            }
        }
        List<Map> candidates = new ArrayList<>();
        for (Map map : Manager.MAPS) {
            if (SuperBroly.allowsMap(map) && !occupiedMaps.contains(map.mapId) && !map.zones.isEmpty()) {
                candidates.add(map);
            }
        }
        Collections.shuffle(candidates);
        for (Map map : candidates) {
            List<Zone> free = map.zones.stream()
                    .filter(SuperBroly::allowsScheduledZone)
                    .toList();
            if (free.isEmpty()) {
                continue;
            }
            Zone zone = free.get(Util.nextInt(free.size()));
            int x = map.mapWidth / 2;
            int y = map.yPhysicInTop(x, 100);
            if (y <= 0) {
                continue;
            }
            if (SuperBroly.spawn(zone, x, y, SuperBroly.SpawnType.SCHEDULED, spawnTime)) {
                lastWave = wave;
                return;
            }
        }
    }

    void update(long now) {
        // Cho từng boss hết hạn rời khu trước khi chọn chỗ cho con mới.
        for (Boss boss : getBosses()) {
            try {
                if (boss instanceof SuperBroly superBroly) {
                    superBroly.update(now);
                } else {
                    boss.update();
                }
            } catch (Exception e) {
                Logger.logException(BrolyManager.class, e);
            }
        }
        spawnScheduled(LocalDateTime.ofInstant(Instant.ofEpochMilli(now), TimeUtil.VIETNAM_ZONE));
    }

    @Override
    public void run() {
        while (ServerManager.isRunning && !Thread.currentThread().isInterrupted()) {
            long start = System.currentTimeMillis();
            try {
                update(start);
            } catch (Exception e) {
                Logger.logException(BrolyManager.class, e);
            }
            Functions.sleep(Math.max(10, 1500 - (System.currentTimeMillis() - start)));
        }
    }
}
