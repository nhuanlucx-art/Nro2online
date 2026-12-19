package nro.models.event_list;

import nro.models.boss.Boss_Manager.ChristmasEventManager;
import nro.models.event.Event;
import nro.models.consts.ConstItem;
import nro.models.consts.ConstMob;
import nro.models.map.Map;
import nro.models.map.Zone;
import nro.models.map.service.MapService;
import nro.models.mob.Mob;
import nro.models.item.Item;
import nro.models.map.ItemMap;
import nro.models.player.Player;
import nro.models.player.Pet;
import nro.models.services.InventoryService;
import nro.models.services.ItemService;
import nro.models.utils.Util;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import nro.models.services.Service;

public class Christmas extends Event {
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    public static final long HAT_DEADLINE = LocalDate.of(2027, 1, 16).atStartOfDay(VIETNAM).toInstant().toEpochMilli();
    public static final long OLD_HAT_DEADLINE = LocalDate.of(2027, 1, 15).atStartOfDay(VIETNAM).toInstant().toEpochMilli();

    public static boolean canExchangeHat() {
        return nro.models.event.EventManager.CHRISTMAS && System.currentTimeMillis() < HAT_DEADLINE;
    }

    public static boolean isEventHat(int id, long expiry) {
        return (expiry == HAT_DEADLINE || expiry == OLD_HAT_DEADLINE) && isRedHat(id);
    }

    public static boolean containsHatDeadline(String data) {
        return data.contains(Long.toString(HAT_DEADLINE)) || data.contains(Long.toString(OLD_HAT_DEADLINE));
    }

    public static boolean isRedHat(int id) {
        return id == ConstItem.NON_NOEL_DO || id == ConstItem.NON_NOEL_DO_390 || id == ConstItem.NON_NOEL_DO_393;
    }

    public static Item createRedHat(short id) {
        Item hat = ItemService.gI().createNewItem(id);
        hat.itemOptions.add(new Item.ItemOption(77, Util.nextInt(15, 30)));
        hat.itemOptions.add(new Item.ItemOption(106, 0));
        hat.itemOptions.add(new Item.ItemOption(80, Util.nextInt(15, 30)));
        hat.itemOptions.add(new Item.ItemOption(50, Util.nextInt(15, 30)));
        hat.itemOptions.add(new Item.ItemOption(103, Util.nextInt(15, 30)));
        hat.expire = HAT_DEADLINE;
        return hat;
    }

    public static boolean expiredHat(Item item, long now) {
        return now >= HAT_DEADLINE && item != null && item.isNotNullItem() && isEventHat(item.template.id, item.expire);
    }

    private static boolean removeExpiredHats(List<Item> items, long now) {
        boolean changed = false;
        for (int i = 0; i < items.size(); i++) {
            if (expiredHat(items.get(i), now)) {
                InventoryService.gI().removeItem(items, i);
                changed = true;
            }
        }
        return changed;
    }

    public static void updateHats(Player player, long now) {
        if (now < HAT_DEADLINE) {
            return;
        }
        synchronized (player.inventory) {
            InventoryService inventory = InventoryService.gI();
            if (removeExpiredHats(player.inventory.itemsBag, now)) {
                inventory.sendItemBags(player);
            }
            if (removeExpiredHats(player.inventory.itemsBox, now)) {
                inventory.sendItemBox(player);
            }
            player.inventory.itemsDaBan.removeIf(item -> expiredHat(item, now));
            boolean worn = removeExpiredHats(player.inventory.itemsBody, now);
            Pet pet = player.pet;
            boolean petWorn = pet != null && removeExpiredHats(pet.inventory.itemsBody, now);
            if (petWorn) {
                pet.nPoint.calPoint();
                Service.gI().Send_Caitrang(pet);
                Service.gI().showInfoPet(player);
            }
            if (worn || petWorn) {
                player.nPoint.calPoint();
                inventory.sendItemBody(player);
                Service.gI().Send_Caitrang(player);
                Service.gI().point(player);
            }
        }
    }

    public static final int KILLS_PER_DROP = 100;
    public static final int DAILY_LIMIT = 99;

    // Thứ tự lưu trong data_event.
    private static final int[] DROP_IDS = {ConstItem.TAT_VO_GIANG_SINH, ConstItem.KEO_GIANG_SINH,
            ConstItem.NGOC_RONG_BANG_6_SAO, ConstItem.NGOC_RONG_BANG_7_SAO};
    private static final int[] WEIGHTS = {10, 20, 1, 2};

    public static int itemIndex(int id) {
        for (int i = 0; i < DROP_IDS.length; i++) {
            if (DROP_IDS[i] == id) {
                return i;
            }
        }
        return -1;
    }

    public static ItemMap drop(Zone zone, Player killer, int x, int y) {
        Player owner = killer instanceof Pet pet ? pet.master : killer;
        if (owner == null || !owner.isPl() || !owner.isActive() || owner.nPoint.power < 340_000L) {
            return null;
        }
        synchronized (owner.inventory) {
            if (owner.inventory.itemsBody.size() <= 5) {
                return null;
            }
            Item hat = owner.inventory.itemsBody.get(5);
            if (hat == null || !hat.isNotNullItem() || expiredHat(hat, System.currentTimeMillis()) || hat.template.id < ConstItem.NON_NOEL_XAM
                    || hat.template.id > ConstItem.NON_NOEL_XANH_394 || !allowsMobDrops(zone.map)) {
                return null;
            }
            owner.refreshChristmasItemDay();
            int total = 0;
            for (int i = 0; i < DROP_IDS.length; i++) {
                if (owner.christmasItemCounts[i] < DAILY_LIMIT) {
                    total += WEIGHTS[i];
                }
            }
            if (total == 0 || ++owner.christmasMobKills < KILLS_PER_DROP) {
                return null;
            }
            // Giữ tỉ lệ tương đối cũ, chỉ chọn trong các loại chưa đủ 99.
            int roll = Util.nextInt(total);
            for (int i = 0; i < DROP_IDS.length; i++) {
                if (owner.christmasItemCounts[i] >= DAILY_LIMIT) {
                    continue;
                }
                roll -= WEIGHTS[i];
                if (roll < 0) {
                    ItemMap item = new ItemMap(zone, DROP_IDS[i], 1, x, y, owner.id);
                    owner.christmasItemCounts[i]++;
                    owner.christmasMobKills = 0;
                    return item;
                }
            }
            return null;
        }
    }

    // Kiểm tra và trao vật phẩm trong cùng khóa hành trang với lượt rơi.
    public static boolean canBuy(Player player, int id, int quantity) {
        if (itemIndex(id) < 0) {
            return true;
        }
        int remaining = player.remainingChristmasItems(id);
        if (quantity > 0 && quantity <= remaining) {
            return true;
        }
        Service.gI().sendThongBao(player, "Mỗi ngày chỉ được mua và săn tổng cộng 99 vật phẩm loại này. Hôm nay còn " + remaining + " lượt.");
        return false;
    }

    public static boolean givePurchase(Player player, Item item) {
        int quantity = item.quantity;
        int index = itemIndex(item.template.id);
        if (!InventoryService.gI().addItemBag(player, item)) {
            return false;
        }
        if (index >= 0) {
            player.christmasItemCounts[index] += quantity;
        }
        return true;
    }

    public static boolean allowsMobDrops(Map map) {
        int id = map.mapId;
        MapService maps = MapService.gI();
        if (id < 0 || !(maps.isMap3Planets(id) || maps.isMapDoanhTrai(id)
                || maps.isMapTuongLai(id) || maps.isMapCold(id))) {
            return false;
        }
        for (Zone zone : map.zones) {
            for (Mob mob : zone.mobs) {
                if (mob.tempId == ConstMob.MOC_NHAN) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public void boss() {
        ChristmasEventManager.gI().start();
    }
}
