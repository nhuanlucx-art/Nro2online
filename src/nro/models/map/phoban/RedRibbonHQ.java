package nro.models.map.phoban;
import nro.models.utils.Functions;
import nro.models.boss.Boss;
import nro.models.boss.doanh_trai.NinjaAoTim;
import nro.models.boss.doanh_trai.RobotVeSi;
import nro.models.boss.doanh_trai.TrungUyThep;
import nro.models.boss.doanh_trai.TrungUyTrang;
import nro.models.boss.doanh_trai.TrungUyXanhLo;
import nro.models.clan.Clan;
import nro.models.map.Zone;
import nro.models.mob.Mob;
import nro.models.player.Player;
import nro.models.map.service.ChangeMapService;
import java.util.ArrayList;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.Executors;
import lombok.Data;
import nro.models.map.ItemMap;
import nro.models.server.Maintenance;
import nro.models.map.service.ItemMapService;
import nro.models.services.ItemTimeService;
import nro.models.map.service.MapService;
import nro.models.services.Service;
import nro.models.utils.Util;
import nro.models.utils.TimeUtil;

@Data
public class RedRibbonHQ implements Runnable {

    //bang hội đủ số người mới đc mở
    public static final int N_PLAYER_CLAN = 5;
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    public static final int MIN_BASE_ATTACK = 300;
    public static final int MIN_CLAN_HOURS = 5;
    public static final int AVAILABLE = 50;
    public static final int TIME_DOANH_TRAI = 1800000;
    public static final int TIME_PICK_DOANH_TRAI = 300000;

    public int id;
    public final List<Zone> zones;
    private Clan clan;

    private long lastTimeOpen;
    public volatile boolean isOpened;
    private final java.util.Set<Long> participants = java.util.concurrent.ConcurrentHashMap.newKeySet();
    public volatile boolean isTimePicking;
    public long lastTimePick;
    public boolean winDT;
    public List<Boss> bosses = new ArrayList<>();

    public RedRibbonHQ(int id) {
        this.id = id;
        this.zones = new ArrayList<>();
    }

    public void addZone(Zone zone) {
        this.zones.add(zone);
    }

    public Zone getMapById(int mapId) {
        for (Zone zone : this.zones) {
            if (zone.map.mapId == mapId) {
                return zone;
            }
        }
        return null;
    }

    @Override
    public void run() {
        while (!Maintenance.isRunning && isOpened) {
            try {
                long startTime = System.currentTimeMillis();
                update();
                Functions.sleep(Math.max(150 - (System.currentTimeMillis() - startTime), 10));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    static String entryError(Player player, long nowSeconds) {
        var member = player.clanMember;
        if (player.clan == null || member == null || member.clan != player.clan || member.joinTime <= 0) {
            return "Bạn cần là thành viên bang hội để vào Doanh Trại.";
        }
        if (!player.isPl() || !player.isActive()) {
            return "Vui lòng mở thành viên trước";
        }
        if (player.clan.getMembers().size() < N_PLAYER_CLAN) {
            return "Bang hội phải có ít nhất " + N_PLAYER_CLAN + " thành viên mới có thể tham gia";
        }
        if (player.nPoint == null || player.nPoint.dameg < MIN_BASE_ATTACK) {
            return "Bạn cần ít nhất " + MIN_BASE_ATTACK + " sức đánh gốc để vào Doanh Trại.";
        }
        long left = member.joinTime + MIN_CLAN_HOURS * 3600L - nowSeconds;
        if (left > 0) {
            return "Bạn cần ở bang đủ " + MIN_CLAN_HOURS + " giờ để vào Doanh Trại. Còn "
                    + TimeUtil.getTime(left * 1000L) + ".";
        }
        if (player.lastTimeJoinDT > 0) {
            if (player.lastTimeJoinDT >= resetMillis(nowSeconds)) {
                return "Bạn đã đi Doanh Trại hôm nay. Lượt mới được cấp lúc 6 giờ sáng mỗi ngày.";
            }
        }
        return null;
    }

    private static long resetMillis(long nowSeconds) {
        var now = Instant.ofEpochSecond(nowSeconds).atZone(VIETNAM);
        return now.minusHours(6).toLocalDate().atTime(6, 0).atZone(VIETNAM).toInstant().toEpochMilli();
    }

    static String clanError(Clan clan, long nowSeconds) {
        Clan.CampEntry entry = clan.campEntry;
        if (entry != null && entry.time() >= resetMillis(nowSeconds)) {
            String time = Instant.ofEpochMilli(entry.time()).atZone(VIETNAM)
                    .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"));
            return "Hôm nay " + entry.name() + " đã đi vào lúc " + time + " rồi";
        }
        return clan.doanhTrai == null ? null : "Bang hội đang đi Doanh Trại, hãy chờ lượt hiện tại kết thúc.";
    }

    public static boolean canStart(Player player) {
        if (player.clan != null) {
            String error = clanError(player.clan, System.currentTimeMillis() / 1000);
            if (error != null) {
                Service.gI().sendThongBao(player, error);
                return false;
            }
        }
        if (!canEnter(player)) {
            return false;
        }
        if (!hasNearbyClanmate(player)) {
            Service.gI().sendThongBao(player, "Cần ít nhất 1 đồng đội cùng bang đứng cạnh bạn tại Lính Canh.");
            return false;
        }
        return true;
    }

    private volatile Player entering;

    private boolean expired(long now) {
        return now - lastTimeOpen >= TIME_DOANH_TRAI
                || (isTimePicking && now - lastTimePick >= TIME_PICK_DOANH_TRAI);
    }

    public boolean isActiveFor(Player player) {
        return isOpened && clan != null && player.clan == clan && player.clan.doanhTrai == this
                && !expired(System.currentTimeMillis());
    }

    public boolean canReturn(Player player) {
        return isActiveFor(player) && participants.contains(player.id);
    }

    public void recordEntry(Player player) {
        if (participants.add(player.id)) {
            player.lastTimeJoinDT = lastTimeOpen;
        }
    }

    public void joinActiveCamp(Player player) {
        if (isActiveFor(player) && (participants.contains(player.id) || canEnter(player))) {
            admit(player);
        }
    }

    public boolean admits(Player player) {
        return entering == player;
    }

    private void admit(Player player) {
        entering = player;
        try {
            ChangeMapService.gI().changeMapInYard(player, 53, -1, 60);
        } finally {
            entering = null;
        }
    }

    public static boolean canEnter(Player player) {
        String error = entryError(player, System.currentTimeMillis() / 1000);
        if (error != null) {
            Service.gI().sendThongBao(player, error);
            return false;
        }
        return true;
    }

    private static boolean nearbyClanmate(Player player, Player pl) {
        return pl != null && pl != player && pl.id != player.id && pl.isPl() && !pl.isOffline
                && pl.clan == player.clan && pl.zone == player.zone && !pl.isDie()
                && pl.location.x >= 1285 && pl.location.x <= 1645 && Util.getDistance(player, pl) <= 180;
    }

    public static boolean hasNearbyClanmate(Player player) {
        for (Player pl : player.zone.getPlayers().toArray(Player[]::new)) {
            if (nearbyClanmate(player, pl)) {
                return true;
            }
        }
        return false;
    }

    public static List<Player> nearbyTeammates(Player player) {
        long now = System.currentTimeMillis() / 1000;
        List<Player> team = new ArrayList<>();
        for (Player pl : player.zone.getPlayers().toArray(Player[]::new)) {
            if (nearbyClanmate(player, pl) && entryError(pl, now) == null) {
                team.add(pl);
            }
        }
        return team;
    }

    public void openDoanhTrai(Player player) {
        if (!canStart(player)) {
            return;
        }
        Zone gate = player.zone;
        List<Player> team = nearbyTeammates(player);
        this.clan = player.clan;
        this.clan.doanhTrai = this;
        try {
            this.lastTimeOpen = System.currentTimeMillis();
            this.isOpened = true;
            this.init();
            admit(player);
        } catch (Exception e) {
            e.printStackTrace();
            this.dispose();
            return;
        }
        if (player.zone == null || player.zone != getMapById(53)) {
            this.dispose();
            return;
        }
        clan.campEntry = new Clan.CampEntry(player.name, lastTimeOpen);
        clan.lastTimeOpenDoanhTrai = lastTimeOpen;
        clan.haveGoneDoanhTrai = false;
        Executors.newSingleThreadExecutor().submit(this, "Doanh Trại: " + clan.name);
        for (Player pl : team) {
            if (pl.zone == gate && pl.clan == clan && !pl.isDie() && canEnter(pl)) {
                admit(pl);
            }
        }
        sendTextDoanhTrai();
        clan.update();
    }

    private void init() {
        long totalDamage = 0;
        long totalHp = 0;

        for (Player player : this.clan.membersInGame) {
            if (player != null && player.nPoint != null) {
                totalDamage += player.nPoint.dame;
                totalHp += player.nPoint.hpMax;
            }
        }

        // Hồi sinh quái
        for (Zone zone : this.zones) {
            for (Mob mob : zone.mobs) {
                long mobTempId = mob.tempId;
                mob.point.dame = (int) ((mobTempId != 0) ? Math.min(totalHp / mobTempId, 2_147_483_647L) : 0);
                mob.point.maxHp = (int) ((mobTempId != 0) ? Math.min(totalDamage * mobTempId, 2_147_483_647) : 0);
                mob.lvMob = 0;
                mob.hoiSinh();
                mob.hoiSinhMobPhoBan();
            }

            long dame = totalHp / 20;
            long hp = totalDamage * 50;

            if (zone.map.mapId == 59) {
                try {
                    long bossDamage = Math.min(dame, 200_000_000L);
                    long bossMaxHealth = Math.min(hp, 2_147_483_647L);
                    bosses.add(new TrungUyTrang(
                            zone,
                            (int) bossDamage,
                            (int) bossMaxHealth
                    ));
                } catch (Exception e) {
                }
            }
            if (zone.map.mapId == 62) {
                try {
                    long bossDamage = Math.min((long) (dame * 1.1), 200_000_000L);
                    long bossMaxHealth = Math.min((long) (hp * 1.1), 2_147_483_647);
                    bosses.add(new TrungUyXanhLo(
                            zone,
                            (int) bossDamage,
                            (int) bossMaxHealth
                    ));
                } catch (Exception e) {
                }
            }
            if (zone.map.mapId == 55) {
                try {
                    long bossDamage = Math.min((long) (dame * 1.15), 200_000_000L);
                    long bossMaxHealth = Math.min((long) (hp * 1.15), 2_147_483_647L);
                    bosses.add(new TrungUyThep(
                            zone,
                            (int) bossDamage,
                            (int) bossMaxHealth
                    ));
                } catch (Exception e) {
                }
            }
            if (zone.map.mapId == 54) {
                try {
                    long bossDamage = Math.min((long) (dame * 1.2), 200_000_000L);
                    long bossMaxHealth = Math.min((long) (hp * 1.2), 2_147_483_647);
                    bosses.add(new NinjaAoTim(
                            zone,
                            clan,
                            (int) bossDamage,
                            (int) bossMaxHealth
                    ));
                } catch (Exception e) {
                }
            }

            if (zone.map.mapId == 57) {
                try {
                    long bossDamage = Math.min((long) (dame * 1.3), 200_000_000L);
                    long bossMaxHealth = Math.min((long) (hp * 1.3), 2_147_483_647);
                    for (int i = 0; i < 4; i++) {
                        bosses.add(new RobotVeSi(
                                zone,
                                i,
                                (int) bossDamage,
                                (int) bossMaxHealth
                        ));
                    }
                } catch (Exception e) {
                }
            }
        }

    }

    public void update() {
        if (isOpened) {
            if (expired(System.currentTimeMillis())) {
                isOpened = false;
                finish();
                dispose();
                return;
            }

            boolean allCharactersDead = true;
            for (Zone zone : zones) {
                for (Mob mob : zone.mobs) {
                    if (!mob.isDie()) {
                        allCharactersDead = false;
                        break;
                    }
                }

                if (allCharactersDead) {
                    for (Player boss : zone.getBosses()) {
                        if (!boss.isDie()) {
                            allCharactersDead = false;
                            break;
                        }
                    }
                }
            }
            if (allCharactersDead && !winDT) {
                winDT = true;
                for (Zone zone : zones) {
                    List<Player> players = zone.getPlayers();
                    for (Player pl : players) {
                        Service.gI().sendThongBao(pl, "Mau đi tìm Độc Nhãn");
                    }
                }
            }

        }
    }

    public ItemMap NR(Zone zone) {
        int x = Util.nextInt(100, zone.map.mapWidth - 100);
        int y = zone.map.yPhysicInTop(x, 100);
        int nr = Util.isTrue(1, 500) ? Util.nextInt(14, 18) : Util.nextInt(18, 20);
        ItemMap it = new ItemMap(zone, nr, 1, x, y, -1);
        return it;
    }

    public synchronized boolean startPicking() {
        if (!isOpened || isTimePicking || expired(System.currentTimeMillis())) {
            return false;
        }
        lastTimePick = System.currentTimeMillis();
        isTimePicking = true;
        randomNR();
        sendTextTimePickDoanhTrai();
        return true;
    }

    private void randomNR() {
        // Keep every other reward across all rooms, rounding odd totals at random.
        boolean keep = Util.isTrue(1, 2);
        for (Zone zone : zones) {
            int count = 3;
            for (int divisor = 2; divisor <= 5; divisor++) {
                if (Util.isTrue(1, divisor)) {
                    count++;
                }
            }
            for (int i = 0; i < count; i++) {
                if (keep) {
                    Service.gI().dropItemMap(zone, NR(zone));
                }
                keep = !keep;
            }
        }
    }

    public void finish() {
        for (Zone zone : zones) {
            for (int i = zone.getPlayers().size() - 1; i >= 0; i--) {
                if (i < zone.getPlayers().size()) {
                    Player pl = zone.getPlayers().get(i);
                    kickOutOfDT(pl);
                }
            }
        }
    }

    private void kickOutOfDT(Player player) {
        if (MapService.gI().isMapDoanhTrai(player.zone.map.mapId)) {
            Service.gI().sendThongBao(player, "Đã hết thời gian, bạn sẽ được đưa về nhà");
            ChangeMapService.gI().changeMapBySpaceShip(player, 21 + player.gender, -1, -1);
        }
    }

    private void sendTextDoanhTrai() {
        for (Player pl : this.clan.membersInGame) {
            ItemTimeService.gI().sendTextDoanhTrai(pl);
        }
    }

    public void sendTextTimePickDoanhTrai() {
        for (Player pl : this.clan.membersInGame) {
            ItemTimeService.gI().sendTextTimePickDoanhTrai(pl);
        }
    }

    private void removeTextDoanhTrai() {
        for (Player pl : this.clan.membersInGame) {
            ItemTimeService.gI().removeTextDoanhTrai(pl);
        }
    }

    public void updateHPDame() {
        long totalDame = 0;
        long totalHp = 0;
        for (Player pl : this.clan.membersInGame) {
            if (pl != null && pl.nPoint != null) {
                totalDame += pl.nPoint.dame;
                totalHp += pl.nPoint.hpMax;
            }
        }

        //update hp dame quái
        for (Zone zone : this.zones) {
            for (Mob mob : zone.mobs) {
                if (mob.isDie() || mob.tempId <= 0) {
                    continue;
                }
                mob.point.dame = (int) (totalHp / mob.tempId < 2_147_483_647 ? totalHp / mob.tempId : 2_147_483_647);
                mob.point.maxHp = (int) (totalDame/3 * mob.tempId < 2_147_483_647 ? totalDame * mob.tempId : 2_147_483_647);
                mob.point.hp = mob.point.maxHp;
                mob.setTiemNang();
            }
        }

        long dame = totalHp / 20;
        long hp = totalDame * 50;
        for (Boss boss : bosses) {
            if (boss.isDie()) {
                continue;
            }
            if (boss.zone.map.mapId == 59) {
                try {
                    long bossDamage = (dame);
                    long bossMaxHealth = (hp);
                    bossDamage = Math.min(bossDamage, 200000000L);
                    bossMaxHealth = Math.min(bossMaxHealth, 2000000000L);
                    boss.nPoint.hpMax = (int) bossMaxHealth;
                    boss.nPoint.dame = (int) bossDamage;
                    boss.nPoint.hp = boss.nPoint.hpMax;
                } catch (Exception exception) {
                }
            }
            if (boss.zone.map.mapId == 62) {
                try {
                    long bossDamage = (long) (dame * 1.1);
                    long bossMaxHealth = (long) (hp * 1.1);
                    bossDamage = Math.min(bossDamage, 200000000L);
                    bossMaxHealth = Math.min(bossMaxHealth, 2000000000L);
                    boss.nPoint.hpMax = (int) bossMaxHealth;
                    boss.nPoint.dame = (int) bossDamage;
                    boss.nPoint.hp = boss.nPoint.hpMax;
                } catch (Exception exception) {
                }
            }
            if (boss.zone.map.mapId == 55) {
                try {
                    long bossDamage = (long) (dame * 1.15);
                    long bossMaxHealth = (long) (hp * 1.15);
                    bossDamage = Math.min(bossDamage, 200000000L);
                    bossMaxHealth = Math.min(bossMaxHealth, 2000000000L);
                    boss.nPoint.hpMax = (int) bossMaxHealth;
                    boss.nPoint.dame = (int) bossDamage;
                    boss.nPoint.hp = boss.nPoint.hpMax;
                } catch (Exception exception) {
                }
            }
            if (boss.zone.map.mapId == 54) {
                try {
                    long bossDamage = (long) (dame * 1.2);
                    long bossMaxHealth = (long) (hp * 1.2);
                    bossDamage = Math.min(bossDamage, 200000000L);
                    bossMaxHealth = Math.min(bossMaxHealth, 2000000000L);
                    if (boss.id >= -14 && boss.id <= -9) {
                        bossDamage /= 10;
                        bossMaxHealth /= 10;
                    }
                    boss.nPoint.hpMax = (int) bossMaxHealth;
                    boss.nPoint.dame = (int) bossDamage;
                    boss.nPoint.hp = boss.nPoint.hpMax;
                } catch (Exception exception) {
                }
            }

            if (boss.zone.map.mapId == 57) {
                try {
                    long bossDamage = (long) (dame * 1.3);
                    long bossMaxHealth = (long) (hp * 1.3);
                    bossDamage = Math.min(bossDamage, 200000000L);
                    bossMaxHealth = Math.min(bossMaxHealth, 2000000000L);
                    boss.nPoint.hpMax = (int) bossMaxHealth;
                    boss.nPoint.dame = (int) bossDamage;
                    boss.nPoint.hp = boss.nPoint.hpMax;
                } catch (Exception exception) {
                }
            }
        }

    }

    private void dispose() {
        this.removeTextDoanhTrai();
        // remove bosses
        for (Boss boss : bosses) {
            if (!boss.isDie()) {
                boss.leaveMap();
            }
        }
        // remove itemmap
        for (Zone zone : zones) {
            for (int i = zone.items.size() - 1; i >= 0; i--) {
                if (i < zone.items.size()) {
                    ItemMapService.gI().removeItemMap(zone.items.get(i));
                }
            }
        }
        this.bosses.clear();
        this.winDT = false;
        this.isOpened = false;
        participants.clear();
        this.clan.haveGoneDoanhTrai = true;
        this.clan.doanhTrai = null;
        this.clan = null;
        this.isTimePicking = false;
    }
}
