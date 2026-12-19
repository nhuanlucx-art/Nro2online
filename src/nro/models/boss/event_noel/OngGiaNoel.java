package nro.models.boss.event_noel;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import nro.models.boss.Boss;
import nro.models.boss.BossID;
import nro.models.boss.BossesData;
import nro.models.consts.BossStatus;
import static nro.models.consts.BossType.CHRISTMAS_EVENT;
import nro.models.consts.ConstItem;
import nro.models.consts.ConstMap;
import nro.models.consts.ConstPlayer;
import nro.models.item.Item.ItemOption;
import nro.models.map.ItemMap;
import nro.models.map.Map;
import nro.models.map.Zone;
import nro.models.map.service.ChangeMapService;
import nro.models.map.service.ItemMapService;
import nro.models.map.service.MapService;
import nro.models.player.Location;
import nro.models.player.NewPet;
import nro.models.player.Pet;
import nro.models.player.Player;
import nro.models.services.PlayerService;
import nro.models.services.Service;
import nro.models.utils.Util;

public final class OngGiaNoel extends Boss {

    private static final long MIN_STAY_MS = 5 * 60_000L;
    private static final long VISIT_MS = 10 * 60_000L;
    private static final long RETURN_DELAY_MS = 30 * 60_000L;
    private static final long PLAYER_COOLDOWN_MS = 60 * 60_000L;
    private static final long CHAT_MS = 5_000L;
    private static final long GIFT_INTERVAL_MS = 3 * 60_000L;
    private static final int[] GIFTS_PER_ROUND = {3, 1, 1};
    private static final long GIFT_LIFETIME_MS = 5 * 60_000L;
    private static final int GIFT_SPACING = 36;
    private static final int MOVE_STEP = 48;

    private long arrivedAt;
    private long lastChatSlot;
    private int giftRound;
    private long nextGiftAt;
    private final List<GiftBox> gifts = new ArrayList<>(5);

    private final class GiftBox extends ItemMap {
        GiftBox(Zone area, int x, int y, long droppedAt) {
            super(area, ConstItem.HOP_QUA_GIANG_SINH, 1, x, y, -1);
            createTime = droppedAt;
            options.add(new ItemOption(93, 3));
            options.add(new ItemOption(30, 0));
        }

        @Override
        public void update() {
            expireIfNeeded(System.currentTimeMillis());
        }

        // Mỗi hộp có thời điểm rơi riêng. Dùng cùng khóa với Zone.pickItem.
        synchronized void expireIfNeeded(long now) {
            if (!isPickedUp && zone != null
                    && (zone != OngGiaNoel.this.zone || now - createTime >= GIFT_LIFETIME_MS)) {
                ItemMapService.gI().removeItemMapAndSendClient(this);
            }
        }
    }

    public OngGiaNoel() throws Exception {
        super(CHRISTMAS_EVENT, BossID.ONG_GIA_NOEL, BossesData.ONG_GIA_NOEL);
    }

    public static boolean allowsMap(Map map) {
        MapService maps = MapService.gI();
        int id = map.mapId;
        if (maps.isHome(id) || maps.isMapBlackBallWar(id) || maps.isMapBanDoKhoBau(id)
                || maps.isMapDoanhTrai(id) || maps.isMapMaBu(id) || maps.isMapMabu2H(id)) {
            return false;
        }
        switch (map.type) {
            case ConstMap.MAP_BLACK_BALL_WAR, ConstMap.MAP_BAN_DO_KHO_BAU, ConstMap.MAP_DOANH_TRAI,
                    ConstMap.MAP_MA_BU, ConstMap.MAP_MABU_14H -> {
                return false;
            }
        }
        return switch (id) {
            case ConstMap.RUNG_KARIN, ConstMap.VO_DAI_XEN_BO_HUNG, ConstMap.THANH_PHO_SANTA,
                    ConstMap.DAU_TRUONG, ConstMap.DAI_HOI_VO_THUAT, ConstMap.DAI_HOI_VO_THUAT_113,
                    ConstMap.DAI_HOI_VO_THUAT_129 -> false;
            default -> true;
        };
    }

    private static Location onlineLocation(Player player, Zone zone) {
        if (player == null || player instanceof Pet || player instanceof NewPet
                || !player.isPl() || player.beforeDispose || player.zone != zone) {
            return null;
        }
        var session = player.getSession();
        return session != null && session.player == player && session.isConnected() ? player.location : null;
    }

    private static Player eligiblePlayer(Zone zone, long now) {
        if (now < zone.nextSantaVisitAt || zone.getNumOfPlayers() == 0) {
            return null;
        }
        for (Player player : zone.getPlayers().toArray(Player[]::new)) {
            long since = player == null ? 0 : player.timeChangeZone;
            if (since <= 0 || now - since < MIN_STAY_MS || now < player.nextSantaTriggerAt) {
                continue;
            }
            Location position = onlineLocation(player, zone);
            if (position != null && player.timeChangeZone == since && player.isActive()
                    && player.nPoint != null && player.nPoint.power > 340_000L) {
                // Ông già Noel không nằm trong danh sách boss chiến đấu của khu.
                for (Player visitor : zone.getHumanoids().toArray(Player[]::new)) {
                    if (visitor instanceof OngGiaNoel) {
                        return null;
                    }
                }
                return player;
            }
        }
        return null;
    }

    public static boolean canSpawn(Zone zone, long now) {
        return eligiblePlayer(zone, now) != null;
    }

    @Override
    public Zone getMapJoin() {
        return zoneFinal;
    }

    @Override
    public void joinMap() {
        joinMap(System.currentTimeMillis());
    }

    private void joinMap(long now) {
        if (zone != null) {
            return;
        }
        Zone destination = getMapJoin();
        if (destination == null || !allowsMap(destination.map)) {
            return;
        }
        // Kiểm tra và vào khu trong cùng một khóa, kể cả khi có hai yêu cầu đồng thời.
        synchronized (destination) {
            if (zone == null) {
                tryJoinZone(destination, now);
            }
        }
    }

    private void tryJoinZone(Zone destination, long now) {
        Player trigger = eligiblePlayer(destination, now);
        Location anchor = onlineLocation(trigger, destination);
        if (anchor == null) {
            return;
        }
        respawn();
        int x = anchor.x;
        int distance = ThreadLocalRandom.current().nextInt(120, 193);
        int offset = x < destination.map.mapWidth / 2 ? distance : -distance;
        location.x = Math.max(24, Math.min(destination.map.mapWidth - 24, x + offset));
        location.y = groundY(destination.map, location.x, anchor.y);
        arrivedAt = now;
        lastChatSlot = 0;
        giftRound = 0;
        nextGiftAt = now;
        changeStatus(BossStatus.ACTIVE);
        ChangeMapService.gI().goToMap(this, destination);
        // Chỉ nhân vật thực sự gọi ông mới phải chờ, kể cả khi đổi khu hoặc đổi map.
        trigger.nextSantaTriggerAt = now + PLAYER_COOLDOWN_MS;
        destination.load_Me_To_Another(this);
    }

    @Override
    public void update() {
        update(System.currentTimeMillis());
    }

    public void update(long now) {
        if (zone == null) {
            joinMap(now);
            return;
        }
        long elapsed = now - arrivedAt;
        if (elapsed >= VISIT_MS) {
            leaveMap(now);
            return;
        }
        for (GiftBox gift : gifts) {
            gift.expireIfNeeded(now);
        }
        long slot = elapsed / CHAT_MS;
        if (slot > lastChatSlot) {
            lastChatSlot = slot;
            chat(slot % 2 == 1 ? "Hô Hô Hô" : "Merry christmas");
        }
        active(now);
    }

    @Override
    public void active() {
        active(System.currentTimeMillis());
    }

    private void active(long now) {
        Location nearest = null;
        int distance = Integer.MAX_VALUE;
        for (Player player : zone.getPlayers().toArray(Player[]::new)) {
            Location position = onlineLocation(player, zone);
            if (position != null) {
                int d = Util.getDistance(location.x, location.y, position.x, position.y);
                if (d < distance) {
                    nearest = position;
                    distance = d;
                }
            }
        }
        if (nearest != null && distance > MOVE_STEP) {
            int dx = nearest.x - location.x;
            int dy = nearest.y - location.y;
            PlayerService.gI().playerMove(this, location.x + dx * MOVE_STEP / distance,
                    location.y + dy * MOVE_STEP / distance);
        }
        if (giftRound >= GIFTS_PER_ROUND.length || now < nextGiftAt) {
            return;
        }
        boolean nearby = nearest != null && Util.getDistance(location.x, location.y, nearest.x, nearest.y) <= MOVE_STEP;
        if (giftRound == 0 && !nearby) {
            return;
        }
        // Hai đợt sau vẫn đúng giờ kể cả khi người chơi đã chạy xa.
        dropGifts(nearby ? nearest : location, GIFTS_PER_ROUND[giftRound], now);
        giftRound++;
        nextGiftAt = now + GIFT_INTERVAL_MS;
    }

    private static int groundY(Map map, int x, int y) {
        int ground = map.yPhysicInTop(x, Math.max(0, y - 24));
        return ground > 0 ? ground : y;
    }

    private void dropGifts(Location position, int count, long now) {
        Map map = zone.map;
        int radius = (count - 1) * GIFT_SPACING / 2;
        int margin = 24 + radius;
        int center = Math.max(margin, Math.min(position.x, map.mapWidth - margin));
        int y = groundY(map, center, position.y);
        if (count == 3) {
            // Dịch cụm quà vào trong nếu người chơi đứng sát mép nền.
            for (int offset : new int[]{0, -24, 24, -48, 48}) {
                int x = center + offset;
                if (x >= margin && x <= map.mapWidth - margin
                        && map.yPhysicInTop(x - radius, y - 24) == y
                        && map.yPhysicInTop(x, y - 24) == y
                        && map.yPhysicInTop(x + radius, y - 24) == y) {
                    center = x;
                    break;
                }
            }
        }
        for (int i = 0; i < count; i++) {
            int x = center - radius + i * GIFT_SPACING;
            GiftBox gift = new GiftBox(zone, x, y, now);
            gifts.add(gift);
            Service.gI().dropItemMap(zone, gift);
        }
    }

    @Override
    public void leaveMap() {
        leaveMap(System.currentTimeMillis());
    }

    private void leaveMap(long now) {
        // Giữ thời điểm được trở lại trên khu, vì mỗi lượt tạo một boss mới.
        if (zone != null) {
            zone.nextSantaVisitAt = now + RETURN_DELAY_MS;
        }
        super.leaveMap();
        gifts.forEach(GiftBox::update);
        gifts.clear();
    }

    @Override
    public void changeToTypePK() {
        typePk = ConstPlayer.NON_PK;
    }

    @Override
    public void attack() {
    }

    @Override
    public int injured(Player attacker, long damage, boolean piercing, boolean isMobAttack) {
        return 0;
    }

    @Override
    public void reward(Player killer) {
    }
}
