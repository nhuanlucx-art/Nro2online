package nro.models.boss.event_noel;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.FutureTask;
import nro.models.Bot.Bot;
import nro.models.Bot.BotPemQuai;
import nro.models.boss.BossID;
import nro.models.boss.Boss_Manager.ChristmasEventManager;
import nro.models.consts.ConstMap;
import nro.models.consts.ConstNpc;
import nro.models.npc_list.Santa;
import nro.models.player.Pet;
import nro.models.player.NewPet;
import nro.models.consts.ConstPlayer;
import nro.models.event_list.Christmas;
import nro.models.item.Item;
import nro.models.map.ItemMap;
import nro.models.map.Map;
import nro.models.map.Zone;
import nro.models.mob.Mob;
import nro.models.map.service.ItemMapService;
import nro.models.map.service.NpcManager;
import nro.models.npc.NpcFactory;
import nro.models.network.Message;
import nro.models.network.MySession;
import nro.models.player.Inventory;
import nro.models.player.Player;
import nro.models.player_system.Template.ItemOptionTemplate;
import nro.models.player_system.Template.ItemTemplate;
import nro.models.server.Controller;
import nro.models.server.Manager;
import nro.models.services.InventoryService;
import nro.models.services.ItemService;
import nro.models.services.SkillService;
import nro.models.services_func.Trade;
import nro.models.services_func.UseItem;
import nro.models.shop_ky_gui.ConsignShopService;
import nro.models.shop.Shop;
import nro.models.shop.TabShop;
import nro.models.shop.ItemShop;
import nro.models.shop.ShopService;
import nro.models.utils.Util;

/** Chạy độc lập, không mở máy chủ hay kết nối cơ sở dữ liệu. */
public final class OngGiaNoelTest {
    private static final class Observer extends Player {
        final List<Message> packets = new ArrayList<>();

        Observer(int id, Zone zone, int x) {
            this.id = id;
            this.zone = zone;
            isPlayer = true;
            nPoint.hp = 100;
            location.x = x;
            location.y = 240;
            session = new MySession(new Socket() {
                @Override public InetAddress getInetAddress() { return InetAddress.getLoopbackAddress(); }
                @Override public InetSocketAddress getRemoteSocketAddress() {
                    return new InetSocketAddress(getInetAddress(), 0);
                }
            });
            session.player = this;
            session.actived = true;
            nPoint.power = 340_001L;
            zone.addPlayer(this);
        }

        @Override
        public synchronized void sendMessage(Message msg) {
            packets.add(new Message(msg.command, msg.getData()));
        }

        List<Message> messages(int command) {
            return packets.stream().filter(m -> m.command == command).toList();
        }

        int count(int id) {
            Item item = InventoryService.gI().findItemBag(this, id);
            return item == null ? 0 : item.quantity;
        }
    }

    private static void check(boolean condition, String label) {
        if (!condition) {
            throw new AssertionError(label);
        }
    }

    private static void checkMobDrops(Map map) {
        for (int id = 0; id <= 181; id++) {
            map.mapId = id;
            boolean allowed = id >= 1 && id <= 6 || id >= 8 && id <= 13 || id >= 15 && id <= 20
                    || id >= 27 && id <= 38 || id >= 53 && id <= 62 || id >= 92 && id <= 94
                    || id >= 96 && id <= 100 || id == 102 || id == 103 || id >= 105 && id <= 110;
            check(Christmas.allowsMobDrops(map) == allowed, "Christmas drop map " + id);
        }
        map.mapId = 1;
        Mob dummy = new Mob();
        dummy.tempId = 0;
        map.zones.get(1).mobs.add(dummy);
        check(!Christmas.allowsMobDrops(map), "dummy blocks entire map");
        map.zones.get(1).mobs.remove(dummy);
    }

    private static void checkChristmasQuota(Map map) throws Exception {
        map.mapId = 1;
        Zone zone = map.zones.get(0);
        Observer p = new Observer(898, zone, 240);
        Shop shop = new Shop();
        TabShop tab = new TabShop();
        shop.tabShops.add(tab);
        p.idMark.setShopOpen(shop);
        p.inventory.gold = 500;
        while (p.inventory.itemsBody.size() <= 5) {
            p.inventory.itemsBody.add(new Item());
        }
        p.nPoint.power = 340_000L;
        p.inventory.itemsBag.add(ItemService.gI().createNewItem((short) 387));
        check(Christmas.drop(zone, p, 240, 240) == null && p.christmasMobKills == 0, "hat in bag does not count");
        for (short hat = 385; hat <= 395; hat++) {
            p.christmasMobKills = 99;
            p.inventory.itemsBody.set(5, ItemService.gI().createNewItem(hat));
            ItemMap drop = Christmas.drop(zone, p, 240, 240);
            check((drop != null) == (hat >= 386 && hat <= 394), "hat " + hat);
            if (drop != null) {
                zone.items.remove(drop);
            }
        }
        p.christmasMobKills = 0;
        p.inventory.itemsBody.set(5, ItemService.gI().createNewItem((short) 387));
        Pet pet = new Pet(p);
        p.session.actived = false;
        p.christmasMobKills = 99;
        int packetsBefore = p.packets.size();
        for (Player killer : List.of(p, pet)) {
            check(Christmas.drop(zone, killer, 240, 240) == null && p.christmasMobKills == 99
                    && p.packets.size() == packetsBefore, "inactive account gets no drop, progress or notification");
        }
        p.session.actived = true;
        ItemMap resumed = Christmas.drop(zone, pet, 240, 240);
        check(resumed != null && p.christmasMobKills == 0, "activation resumes existing progress");
        zone.items.remove(resumed);
        for (int i = 1; i <= 1000; i++) {
            ItemMap drop = Christmas.drop(zone, i % 2 == 0 ? pet : p, 240, 240);
            check((drop != null) == (i % 100 == 0) && p.christmasMobKills == i % 100, "kill " + i);
            if (drop != null) {
                check(drop.playerId == p.id && Christmas.itemIndex(drop.itemTemplate.id) >= 0, "owner and reward");
                zone.items.remove(drop);
            }
        }
        for (int id : new int[]{649, 533, 930, 931}) {
            Arrays.fill(p.christmasItemCounts, 99);
            p.christmasItemCounts[Christmas.itemIndex(id)] = 0;
            p.christmasMobKills = 0;
            ItemShop offer = new ItemShop();
            offer.temp = Manager.ITEM_TEMPLATES.get(id);
            offer.tabShop = tab;
            offer.cost = 1;
            tab.itemShops.add(offer);
            p.inventory.itemsBag.add(new Item());
            p.nPoint.power = 0;
            p.inventory.itemsBody.set(5, new Item());
            ShopService.gI().buyItem(p, id);
            check(p.count(id) == 1 && p.remainingChristmasItems(id) == 98, "low power purchase " + id);
            p.nPoint.power = 339_999L;
            p.inventory.itemsBody.set(5, ItemService.gI().createNewItem((short) 393));
            check(Christmas.drop(zone, p, 240, 240) == null && p.christmasMobKills == 0, "below 340k earns no progress");
            p.nPoint.power = 340_000L;
            for (int i = 0; i < 97; i++) {
                p.christmasMobKills = 99;
                ItemMap drop = Christmas.drop(zone, p, 240, 240);
                check(drop.itemTemplate.id == id && drop.quantity == 1, "event drop");
                zone.items.remove(drop);
            }
            check(!Christmas.canBuy(p, id, 2), "reject oversized purchase");
            long gold = p.inventory.gold;
            p.christmasMobKills = 99;
            race(() -> ShopService.gI().buyItem(p, id), () -> Christmas.drop(zone, p, 240, 240));
            check(p.remainingChristmasItems(id) == 0 && zone.items.size() + gold - p.inventory.gold == 1,
                    "shared last unit");
            zone.items.clear();
            gold = p.inventory.gold;
            ShopService.gI().buyItem(p, id);
            check(p.inventory.gold == gold && Christmas.drop(zone, p, 240, 240) == null, "cap blocks both");
        }
        p.christmasItemDate = "2000-01-01";
        check(p.remainingChristmasItems(649) == 99 && p.remainingChristmasItems(930) == 99, "new day");
        zone.removePlayer(p);
    }

    private static void checkRedHatStats(Item hat) {
        check(hat.itemOptions.size() == 5 && hat.isHaveOption(106) && hat.getOptionParam(106) == 0,
                "fixed cold resistance");
        for (int option : new int[]{77, 80, 50, 103}) {
            int value = hat.getOptionParam(option);
            check(value >= 15 && value <= 30, "red hat option " + option);
        }
    }

    private static void checkSantaExchange(Map map) throws Exception {
        var random = Util.class.getDeclaredField("rand");
        random.setAccessible(true);
        ((java.util.Random) random.get(null)).setSeed(387);
        int[] seen = new int[4];
        int[] statIds = {77, 80, 50, 103};
        boolean different = false;
        for (int i = 0; i < 512; i++) {
            Item hat = Christmas.createRedHat((short) (387 + 3 * (i % 3)));
            checkRedHatStats(hat);
            for (int j = 0; j < statIds.length; j++) {
                int value = hat.getOptionParam(statIds[j]);
                seen[j] |= 1 << (value - 15);
                different |= value != hat.getOptionParam(77);
            }
        }
        check(different && Arrays.stream(seen).allMatch(mask -> mask == 0xffff), "independent rolls covering 15 to 30");
        Zone zone = map.zones.get(0);
        Observer p = new Observer(899, zone, 240);
        ItemService items = ItemService.gI();
        List<Item> bag = p.inventory.itemsBag;
        for (byte planet = 0; planet < 3; planet++) {
            map.mapId = new int[]{5, 13, 20}[planet];
            Santa santa = new Santa(map.mapId, 0, 240, 240, ConstNpc.SANTA, 0);
            p.gender = planet;
            p.pet = new Pet(p);
            p.pet.name = "Test pet";
            p.pet.gender = (byte) ((planet + 1) % 3);
            for (int choice = 0; choice <= 1; choice++) {
                bag.clear();
                p.packets.clear();
                if (choice == 1) {
                    bag.add(items.createNewItem((short) 459));
                }
                Item bound = items.createNewItem((short) 533, 40);
                bound.itemOptions.add(new Item.ItemOption(30, 0));
                bag.add(bound);
                bag.add(items.createNewItem((short) 533, 60));
                santa.openBaseMenu(p);
                Message menu = p.messages(32).get(0);
                menu.readShort();
                menu.readUTF();
                check(menu.readByte() == 3 + choice, "menu size");
                menu.readUTF();
                if (choice == 1) {
                    menu.readUTF();
                }
                check(menu.readUTF().equals("Nhập mã\nquà tặng")
                        && menu.readUTF().equals("Đổi 99 kẹo\nlấy nón\nNoel Đỏ"), "menu order");
                santa.confirmMenu(p, 2 + choice);
                Message options = p.messages(32).get(1);
                options.readShort();
                options.readUTF();
                check(options.readByte() == 2 && options.readUTF().equals("Đổi cho\nsư phụ")
                        && options.readUTF().equals("Đổi cho\nđệ tử"), "exchange choices");
                santa.confirmMenu(p, choice);
                int id = 387 + 3 * (choice == 0 ? p.gender : p.pet.gender);
                Item hat = InventoryService.gI().findItemBag(p, id);
                check(hat != null && hat.quantity == 1 && p.count(533) == 1 && p.count(459) == choice, "recipient planet");
                checkRedHatStats(hat);
                var date = java.time.Instant.ofEpochMilli(hat.expire).atZone(java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
                check(date.getYear() == 2027 && date.getMonthValue() == 1 && date.getDayOfMonth() == 16
                        && date.toLocalTime().equals(java.time.LocalTime.MIDNIGHT), "expiry");
                Item saved = items.copyItem(hat);
                check(saved.expire == hat.expire && !items.isOutOfDateTime(saved), "hat deadline retained");
                saved.expire = hat.expire - 86_400_000L;
                check(!Christmas.expiredHat(saved, hat.expire - 1) && Christmas.expiredHat(saved, hat.expire),
                        "old deadline extended through January 15");
                p.inventory.itemsBox.add(saved);
                p.inventory.itemsDaBan.add(items.copyItem(saved));
                Christmas.updateHats(p, hat.expire - 1);
                check(p.count(id) == 1, "before cutoff");
                Christmas.updateHats(p, hat.expire);
                check(p.count(id) == 0 && p.inventory.itemsDaBan.isEmpty()
                        && p.inventory.itemsBox.stream().noneMatch(Item::isNotNullItem), "hat removed");
            }
            while (p.inventory.itemsBody.size() < 14) {
                p.inventory.itemsBody.add(new Item());
            }
            while (p.pet.inventory.itemsBody.size() < 14) {
                p.pet.inventory.itemsBody.add(new Item());
            }
            p.inventory.itemsBody.set(5, Christmas.createRedHat((short) (387 + 3 * planet)));
            p.pet.inventory.itemsBody.set(5, Christmas.createRedHat((short) (387 + 3 * p.pet.gender)));
            Christmas.updateHats(p, Christmas.HAT_DEADLINE);
            check(!p.inventory.itemsBody.get(5).isNotNullItem() && !p.pet.inventory.itemsBody.get(5).isNotNullItem(),
                    "both worn hats removed online");
            p.pet = null;
            bag.clear();
            bag.add(items.createNewItem((short) 533, 99));
            santa.openBaseMenu(p);
            santa.confirmMenu(p, 2);
            santa.confirmMenu(p, 1);
            check(p.count(533) == 99, "missing pet");
            for (int quantity : new int[]{98, 100, 99}) {
                bag.get(0).quantity = quantity;
                santa.openBaseMenu(p);
                santa.confirmMenu(p, 2);
                santa.confirmMenu(p, 0);
                check(quantity == 99 ? p.count(387 + 3 * planet) == 1 : p.count(533) == quantity,
                        "one-slot bag with " + quantity + " candies");
            }
            Manager.NPCS.remove(santa);
        }
        zone.removePlayer(p);
        map.mapId = 1;
    }

    private static void checkMaps(Map map) {
        for (int id = 0; id <= 181; id++) {
            map.mapId = id;
            boolean excluded = id >= 21 && id <= 23 || id == 47 || id >= 51 && id <= 62
                    || id >= 85 && id <= 91 || id == 103 || id >= 113 && id <= 120
                    || id >= 126 && id <= 129 || id >= 135 && id <= 138;
            check(OngGiaNoel.allowsMap(map) != excluded, "map " + id);
        }
        map.mapId = 1;
        for (byte type : new byte[]{2, 3, 4, 5, 9}) {
            map.type = type;
            check(!OngGiaNoel.allowsMap(map), "map type " + type);
        }
        map.type = ConstMap.MAP_NORMAL;
    }

    private static void checkAppearance(Message msg) throws IOException {
        check(msg.readInt() == BossID.ONG_GIA_NOEL && msg.readInt() == -1, "boss ID, no clan");
        msg.readByte();
        msg.readBoolean();
        check(msg.readByte() == ConstPlayer.NON_PK, "neutral PK");
        msg.readByte();
        msg.readByte();
        check(msg.readShort() == 657 && "Ông già Nôen".equals(msg.readUTF()), "head, name");
        check(msg.readInt() == 500_000 && msg.readInt() == 500_000, "HP, max HP");
        check(msg.readShort() == 658 && msg.readShort() == 659, "body, legs");
    }

    private static void race(Runnable first, Runnable second) throws Exception {
        CyclicBarrier ready = new CyclicBarrier(2);
        FutureTask<Void> task = new FutureTask<>(() -> {
            ready.await();
            first.run();
            return null;
        });
        new Thread(task).start();
        ready.await();
        second.run();
        task.get();
    }

    private static void manualPickup(Player player, int id) {
        ItemMapService.gI().pickItem(player, id, false);
        NpcManager.getNpc(ConstNpc.CON_MEO).confirmMenu(player, 0);
    }

    private static void checkPicking(Zone zone, Observer p, Observer other) throws Exception {
        ItemMap box = zone.items.get(0);
        manualPickup(p, box.itemMapId);
        check(!box.isPickedUp && p.count(648) == 0, "missing sock");
        p.inventory.itemsBag.add(ItemService.gI().createNewItem((short) 649, 1));
        manualPickup(p, box.itemMapId);
        check(!box.isPickedUp && p.count(649) == 1, "full bag");
        p.inventory.itemsBag.add(new Item());
        p.charms.tdThuHut = System.currentTimeMillis() + 600_000;
        ItemMapService.gI().pickItem(p, box.itemMapId, true);
        p.charms.tdThuHut = 0;
        p.itemTime.isUseTDLT = true;
        ItemMapService.gI().pickItem(p, box.itemMapId, true);
        p.charms.tdThuHut = System.currentTimeMillis() + 600_000;
        ItemMapService.gI().pickItem(p, box.itemMapId, true);
        check(!box.isPickedUp && zone.items.size() == 3 && p.count(648) == 0 && p.count(649) == 1
                && p.idMark.getLastTimePickItem() == 0, "auto pickup leaves gift, sock and cooldown untouched");
        int next = zone.items.get(1).itemMapId;
        race(() -> manualPickup(p, box.itemMapId), () -> manualPickup(p, next));
        check(zone.items.size() == 2 && p.count(648) == 1 && p.count(649) == 0, "one sock for two boxes");
        Item gift = InventoryService.gI().findItemBag(p, 648);
        check(gift.getOptionParam(93) == 3 && gift.isHaveOption(30), "three days, bound on pickup");
        p.inventory.itemsBag.add(ItemService.gI().createNewItem((short) 649, 2));
        other.inventory.itemsBag.add(ItemService.gI().createNewItem((short) 649, 2));
        other.inventory.itemsBag.add(new Item());
        ItemMap shared = zone.items.get(0);
        race(() -> manualPickup(p, shared.itemMapId), () -> manualPickup(other, shared.itemMapId));
        check(shared.isPickedUp && zone.items.size() == 1 && p.count(648) + other.count(648) == 2
                && p.count(649) + other.count(649) == 3, "no double pickup");
        int last = zone.items.get(0).itemMapId;
        Controller.gI().onMessage(p.session, new Message((byte) -20, new byte[]{(byte) (last >> 8), (byte) last}));
        check(zone.items.size() == 1 && p.count(649) + other.count(649) == 3, "packet alone cannot claim gift");
        NpcManager.getNpc(ConstNpc.CON_MEO).confirmMenu(p, 0);
        check(zone.items.isEmpty() && p.count(648) + other.count(648) == 3
                && p.count(649) + other.count(649) == 2, "manual pickup with charm and TDLT active");
    }

    private static void checkAutomaticPickup(Map map) {
        Zone zone = new Zone(map, 9, 10);
        ItemMap box = new ItemMap(zone, 648, 1, 300, 240, -1);
        Bot bot = new Bot((short) 0, (short) 1, (short) 2, 0, "Test", null, (short) -1);
        bot.zone = zone;
        bot.location.x = box.x;
        bot.location.y = box.y;
        bot.charms.tdThuHut = System.currentTimeMillis() + 60_000;
        BotPemQuai routine = new BotPemQuai(bot);
        routine.lastTimeChanM = System.currentTimeMillis();
        routine.update();
        check(zone.items.contains(box) && !box.isPickedUp, "bot cannot remove a gift");

        Observer p = new Observer(7, zone, 300);
        p.inventory.itemsBag.add(new Item());
        p.inventory.itemsBag.add(new Item());
        p.charms.tdThuHut = System.currentTimeMillis() + 60_000;
        p.itemTime.isUseTDLT = true;
        ItemMap sock = new ItemMap(zone, 649, 1, 300, 240, -1);
        ItemMapService.gI().pickItem(p, sock.itemMapId, true);
        ItemMapService.gI().pickItem(p, box.itemMapId, true);
        check(zone.items.equals(List.of(box)) && p.count(649) == 1 && p.count(648) == 0,
                "ordinary items can still be auto-collected");
        check(p.messages(32).isEmpty(), "server auto pickup stays silent");
        p.idMark.setLastTimePickItem(0);
        ItemMap second = new ItemMap(zone, 648, 1, 336, 240, -1);
        for (int i = 0; i < 10; i++) {
            ItemMapService.gI().pickItem(p, i % 2 == 0 ? box.itemMapId : second.itemMapId, false);
        }
        check(p.messages(32).size() == 1 && p.idMark.getPendingChristmasGift() == box && p.count(649) == 1
                && p.idMark.getLastTimePickItem() == 0, "repeated requests cannot switch gifts or consume cooldown");
        ItemMap ordinary = new ItemMap(zone, 649, 1, 300, 240, -1);
        ItemMapService.gI().pickItem(p, ordinary.itemMapId, false);
        check(p.count(649) == 2, "pending gift does not block ordinary pickup");
        NpcManager.getNpc(ConstNpc.CON_MEO).confirmMenu(p, 1);
        check(p.count(648) == 0 && p.count(649) == 2, "cancel preserves sock");
        ItemMapService.gI().pickItem(p, second.itemMapId, false);
        ItemMapService.gI().removeItemMapAndSendClient(second);
        NpcManager.getNpc(ConstNpc.CON_MEO).confirmMenu(p, 0);
        check(p.count(648) == 0 && p.count(649) == 2, "removed gift cannot be confirmed");
        ItemMapService.gI().pickItem(p, box.itemMapId, false);
        p.idMark.setChristmasGiftPromptAt(System.currentTimeMillis() - 15_000L);
        NpcManager.getNpc(ConstNpc.CON_MEO).confirmMenu(p, 0);
        check(p.count(648) == 0 && p.count(649) == 2, "expired confirmation preserves sock");
        manualPickup(p, box.itemMapId);
        check(p.count(648) == 1 && p.count(649) == 1, "manual confirmation succeeds");
    }

    private static OngGiaNoel onlySanta(Zone zone) {
        var visitors = zone.getHumanoids().stream().filter(OngGiaNoel.class::isInstance).toList();
        check(visitors.size() == 1, "one Santa in map " + zone.map.mapId + ", zone " + zone.zoneId);
        return (OngGiaNoel) visitors.get(0);
    }

    private static void checkHundredPlayers(Map terrain, int maps, int zonesPerMap, int staggerSeconds) {
        ChristmasEventManager event = ChristmasEventManager.gI();
        event.start();
        List<Zone> zones = new ArrayList<>();
        List<Map> scenarios = new ArrayList<>();
        int total = maps * zonesPerMap;
        for (int i = 1; i <= maps; i++) {
            Map map = new Map(i, "Crowd", (byte) 0, (byte) 1, (byte) 0, (byte) 0, (byte) 0,
                    terrain.tileMap, terrain.tileTop, zonesPerMap, 100 / total, List.of());
            scenarios.add(map);
            zones.addAll(map.zones);
        }
        Manager.MAPS.addAll(scenarios);
        long start = System.currentTimeMillis();
        // Khi mỗi khu chỉ có một người, phải chờ đủ một giờ từ lần gọi đầu.
        int repeatAfter = total == 100 ? 3600 : 2400;
        for (int sec = 0; sec <= 300 + repeatAfter + (total - 1) * staggerSeconds; sec++) {
            if (sec == 0 || staggerSeconds > 0 && sec < 100) {
                int end = staggerSeconds == 0 ? 100 : sec + 1;
                for (int i = sec; i < end; i++) {
                    Observer p = new Observer(1000 + i, zones.get(i % total), 240);
                    p.timeChangeZone = start + sec * 1000L;
                }
            }
            event.update(start + sec * 1000L);
            int expected = 0;
            for (int i = 0; i < total; i++) {
                int elapsed = sec - 300 - i * staggerSeconds;
                if (elapsed >= 0 && elapsed < 600 || elapsed >= repeatAfter) {
                    expected++;
                }
            }
            check(event.getBosses().size() == expected, "zones=" + total + " second=" + sec + " expected=" + expected);
            if (sec == 800) {
                for (Zone zone : zones) {
                    onlySanta(zone);
                    check(zone.items.size() == 1 || zone.items.size() == 2, "first three gifts expired");
                    for (ItemMap gift : zone.items) {
                        check(start + sec * 1000L - gift.createTime < 300_000, "no overdue gifts");
                    }
                }
            }
            if (sec == 1000) {
                for (Zone zone : zones) {
                    check(zone.items.isEmpty(), "unclaimed gifts cleaned");
                }
                sec = 2398;
            }
        }
        Manager.MAPS.removeAll(scenarios);
        event.update(start + 4_600_000L);
        check(event.getBosses().isEmpty(), "visits finish");
        System.out.printf("PASS 100 players, %d maps, %d zones, %ds stagger, %d gifts%n",
                maps, total, staggerSeconds, 5 * total);
    }

    private static void checkSantaRequirements(Map terrain) {
        ChristmasEventManager event = ChristmasEventManager.gI();
        Map map = new Map(1, "Requirements", (byte) 0, (byte) 1, (byte) 0, (byte) 0, (byte) 0,
                terrain.tileMap, terrain.tileTop, 1, 10, List.of());
        Manager.MAPS.add(map);
        Zone zone = map.zones.get(0);
        Observer inactive = new Observer(891, zone, 240);
        inactive.session.actived = false;
        inactive.nPoint.power = 20_000_000L;
        Observer active = new Observer(892, zone, 300);
        long now = active.timeChangeZone + 300_000L;
        active.nPoint.power = 339_999L;
        event.update(now);
        check(event.getBosses().isEmpty(), "inactive account and underpowered player cannot summon");
        active.nPoint.power = 340_000L;
        event.update(now + 1_000);
        check(event.getBosses().isEmpty() && active.nextSantaTriggerAt == 0, "exactly 340k does not qualify");
        active.nPoint.power = 340_001L;
        event.update(now + 2_000);
        onlySanta(zone);
        check(active.nextSantaTriggerAt == now + 3_602_000 && inactive.nextSantaTriggerAt == 0,
                "only activated player above 340k can trigger");
        Manager.MAPS.remove(map);
        event.update(now + 602_000);
    }

    private static void checkPetsCannotSummon(Map terrain) {
        ChristmasEventManager event = ChristmasEventManager.gI();
        Map map = new Map(1, "Pets", (byte) 0, (byte) 1, (byte) 0, (byte) 0, (byte) 0,
                terrain.tileMap, terrain.tileTop, 1, 10, List.of());
        Manager.MAPS.add(map);
        Zone zone = map.zones.get(0);
        Observer master = new Observer(870, zone, 240);
        Pet disciple = new Pet(master);
        NewPet follower = new NewPet(master, (short) 1, (short) 2, (short) 3);
        zone.removePlayer(master);
        long now = System.currentTimeMillis();
        for (Player pet : List.of(disciple, follower)) {
            pet.zone = zone;
            zone.addPlayer(pet);
            pet.timeChangeZone = now - 3_600_000;
        }
        event.update(now);
        check(event.getBosses().isEmpty(), "pets alone cannot summon Santa");
        // Mô phỏng đệ bị đưa nhầm vào danh sách người chơi và dùng chung kết nối của chủ.
        for (Player pet : List.of(disciple, follower)) {
            pet.session = master.session;
            pet.isPlayer = true;
            pet.isPet = pet.isNewPet = pet.isNewPet1 = false;
            zone.getPlayers().add(pet);
        }
        zone.addPlayer(master);
        master.timeChangeZone = now;
        event.update(now + 299_999);
        check(event.getBosses().isEmpty(), "pet time cannot count toward master's stay");
        zone.getPlayers().remove(disciple);
        zone.getPlayers().remove(follower);
        event.update(now + 300_000);
        onlySanta(zone);
        check(master.nextSantaTriggerAt == now + 3_900_000 && disciple.nextSantaTriggerAt == 0
                && follower.nextSantaTriggerAt == 0, "only master triggers the visit");
        Manager.MAPS.remove(map);
        event.update(now + 900_000);
    }

    private static void checkPlayerCooldown(Map terrain) throws Exception {
        ChristmasEventManager event = ChristmasEventManager.gI();
        Map first = new Map(1, "First", (byte) 0, (byte) 1, (byte) 0, (byte) 0, (byte) 0,
                terrain.tileMap, terrain.tileTop, 2, 10, List.of());
        Map other = new Map(2, "Other", (byte) 0, (byte) 1, (byte) 0, (byte) 0, (byte) 0,
                terrain.tileMap, terrain.tileTop, 1, 10, List.of());
        Manager.MAPS.add(first);
        Manager.MAPS.add(other);
        Zone a = first.zones.get(0), b = first.zones.get(1), c = other.zones.get(0);
        Observer p = new Observer(880, a, 240);
        long now = p.timeChangeZone + 300_000L;
        check(OngGiaNoel.canSpawn(a, now) && p.nextSantaTriggerAt == 0, "probe does not consume cooldown");
        event.update(now);
        OngGiaNoel original = onlySanta(a);
        check(p.nextSantaTriggerAt == now + 3_600_000L, "one hour since appearance");
        Observer newcomer = new Observer(882, a, 280);
        newcomer.timeChangeZone = now;
        a.removePlayer(p);
        p.zone = b;
        b.addPlayer(p);
        p.timeChangeZone = now;
        event.update(now + 300_000);
        check(!OngGiaNoel.canSpawn(a, now + 300_000), "occupied zone rejects another eligible player");
        OngGiaNoel duplicate = new OngGiaNoel();
        duplicate.zoneFinal = a;
        duplicate.update(now + 300_000);
        check(duplicate.zone == null && onlySanta(a) == original && newcomer.nextSantaTriggerAt == 0,
                "direct join cannot duplicate Santa or consume another player's cooldown");
        event.update(now + 300_001);
        check(!OngGiaNoel.canSpawn(b, now + 300_000) && event.getBosses().size() == 1, "no zone hopping");
        b.removePlayer(p);
        p.zone = c;
        c.addPlayer(p);
        p.timeChangeZone = now + 300_000;
        event.update(now + 600_000);
        check(event.getBosses().isEmpty(), "no map hopping");
        check(!OngGiaNoel.canSpawn(a, now + 2_399_999) && OngGiaNoel.canSpawn(a, now + 2_400_000),
                "newcomer must wait for the original visit and the zone cooldown");
        a.removePlayer(newcomer);
        Observer second = new Observer(881, c, 240);
        second.timeChangeZone = now + 600_000;
        event.update(now + 899_999);
        check(event.getBosses().isEmpty(), "second player needs own five minutes");
        event.update(now + 900_000);
        onlySanta(c);
        check(second.nextSantaTriggerAt == now + 4_500_000 && p.nextSantaTriggerAt == now + 3_600_000,
                "only the new trigger receives the new cooldown");
        event.update(now + 1_500_000);
        event.update(now + 3_599_999);
        check(event.getBosses().isEmpty(), "one millisecond before player cooldown");
        event.update(now + 3_600_000);
        onlySanta(c);
        check(p.nextSantaTriggerAt == now + 7_200_000, "can trigger on another map after one hour");
        Manager.MAPS.remove(first);
        Manager.MAPS.remove(other);
        event.update(now + 4_200_000);
    }

    private static void checkIndependentZones(Map map, Observer p, Observer late) throws Exception {
        ChristmasEventManager event = ChristmasEventManager.gI();
        Zone first = map.zones.get(0);
        Zone second = map.zones.get(1);
        second.removePlayer(p);
        p.zone = first;
        first.addPlayer(p);
        event.update();
        check(event.getBosses().isEmpty(), "changing zone restarts the timer");

        Map another = new Map(2, "Another", (byte) 0, (byte) 1, (byte) 0, (byte) 0, (byte) 0,
                map.tileMap, map.tileTop, 1, 10, List.of());
        Manager.MAPS.add(another);
        Zone third = another.zones.get(0);
        Observer inThird = new Observer(5, third, 400);
        Observer alsoInSecond = new Observer(6, second, 400);
        int previousDrops = p.messages(68).size();
        long now = Math.max(System.currentTimeMillis() + 1_800_000, p.nextSantaTriggerAt);
        late.timeChangeZone = alsoInSecond.timeChangeZone = inThird.timeChangeZone = now - 300_000;
        p.timeChangeZone = now - 298_000;
        event.update(now);
        OngGiaNoel b = onlySanta(second);
        OngGiaNoel c = onlySanta(third);
        check(event.getBosses().size() == 2 && p.messages(-5).size() == 2, "only eligible zones spawn");
        race(() -> event.update(now + 2_000), () -> event.update(now + 2_000));
        OngGiaNoel a = onlySanta(first);
        check(a != b && a != c && b != c && event.getBosses().size() == 3, "three independent visits");
        for (int i = 3; i <= 5; i++) {
            event.update(now + i * 1000L);
        }
        check(inThird.messages(44).size() == 1 && p.messages(44).size() == 120, "separate chat clocks");
        for (int i = 6; i <= 12; i++) {
            event.update(now + i * 1000L);
        }
        check(onlySanta(first) == a && onlySanta(second) == b && onlySanta(third) == c, "no duplicates");
        check(p.messages(68).size() == previousDrops + 3 && alsoInSecond.messages(68).size() == 3
                && inThird.messages(68).size() == 3, "first batch per zone");
        long firstDeadline = first.items.get(0).createTime + 300_000L;
        event.update(now + 192_000);
        event.update(firstDeadline - 1);
        check(first.items.size() == 4, "first three and second batch before deadline");
        event.update(firstDeadline);
        check(first.items.size() == 1, "only first three expire at five minutes");
        for (int i = 313; i < 600; i++) {
            event.update(now + i * 1000L);
        }
        check(p.messages(68).size() == previousDrops + 5 && alsoInSecond.messages(68).size() == 5
                && inThird.messages(68).size() == 5, "five gifts per zone");
        for (Zone area : List.of(first, second, third)) {
            check(area.items.size() == 1, "only third batch survives until departure");
        }
        ItemMap unrelated = new ItemMap(second, 648, 1, 300, 240, -1);
        event.update(now + 600_000);
        check(b.zone == null && c.zone == null && a.zone == first && event.getBosses().size() == 1,
                "later visit remains after earlier visits expire");
        check(first.items.size() == 1 && second.items.equals(List.of(unrelated)) && third.items.isEmpty(),
                "only remove this visitor's unclaimed gifts");
        check(inThird.messages(-21).size() == 5 && alsoInSecond.messages(-21).size() == 5,
                "broadcast every unclaimed gift removal");
        unrelated.createTime -= 51_000;
        unrelated.update();
        check(second.items.isEmpty(), "ordinary 648 drops still expire normally");
        third.removePlayer(inThird);
        Observer picker = new Observer(8, first, 240);
        picker.inventory.itemsBag.add(ItemService.gI().createNewItem((short) 649, 1));
        picker.inventory.itemsBag.add(new Item());
        int id = first.items.get(0).itemMapId;
        race(() -> manualPickup(picker, id), () -> event.update(now + 602_000));
        check(a.zone == null && event.getBosses().isEmpty() && first.items.isEmpty(),
                "cleanup after individual visits");
        check(picker.count(648) + picker.count(649) == 1 && picker.messages(-21).size() + picker.count(648) == 1,
                "pickup and departure cannot both claim the same box");
        event.update(now + 603_000);
        check(event.getBosses().isEmpty(), "no immediate respawn with players still present");
        event.update(now + 2_399_999);
        check(event.getBosses().isEmpty(), "still waiting 1 ms before the first cooldown ends");
        event.update(now + 2_400_000);
        check(onlySanta(second) != b && event.getBosses().size() == 1,
                "only the eligible occupied zone returns after 30 minutes");
        event.update(now + 2_401_999);
        check(event.getBosses().size() == 1, "second zone's cooldown is independent");
        event.update(now + 2_402_000);
        check(onlySanta(first) != a && event.getBosses().size() == 2, "second cooldown expires");
        event.update(now + 3_002_000);
        check(event.getBosses().isEmpty(), "second visits also end");
        map.mapId = 126;
        event.update(now + 4_802_000);
        check(event.getBosses().isEmpty(), "no visit during egg hunt");
    }

    private static void checkGiftExpiry(Observer p) {
        ItemService items = ItemService.gI();
        InventoryService inventory = InventoryService.gI();
        long day = 86_400_000L;
        p.inventory.itemsBag.clear();
        Item oldBox = items.createNewItem((short) 648, 2);
        oldBox.createTime -= 7 * day;
        check(!items.isOutOfDateTime(oldBox) && oldBox.getOptionParam(93) == 3 && oldBox.isHaveOption(30),
                "pre-existing untimed boxes get three days");
        p.inventory.itemsBag.add(oldBox);
        long start = oldBox.createTime;
        inventory.updateChristmasGifts(p, start + day - 1);
        check(oldBox.getOptionParam(93) == 3, "no early expiration");
        inventory.updateChristmasGifts(p, start + day);
        check(oldBox.getOptionParam(93) == 2 && oldBox.createTime == start, "two days remaining");
        inventory.updateChristmasGifts(p, start + 3 * day - 1);
        check(oldBox.getOptionParam(93) == 1 && p.count(648) == 2, "last millisecond");
        inventory.updateChristmasGifts(p, start + 3 * day);
        check(p.count(648) == 0, "expire entire stack online");
        Item expired = items.copyItem(oldBox);
        expired.createTime = System.currentTimeMillis() - 3 * day;
        check(items.isOutOfDateTime(expired), "expire on login");
        p.inventory.itemsBag.set(0, expired);
        UseItem.gI().NoelItemBox(p, expired);
        check(!p.inventory.itemsBag.get(0).isNotNullItem() && p.inventory.gold == 0 && p.inventory.gem == 0,
                "cannot open after deadline between updates");
        Item first = items.createNewItem((short) 648);
        check(inventory.addItemBag(p, first), "add first box");
        p.inventory.itemsBag.get(0).createTime -= 3_600_000;
        p.inventory.itemsBag.add(new Item());
        check(inventory.addItemBag(p, items.createNewItem((short) 648)) && p.inventory.itemsBag.get(1).isNotNullItem(),
                "do not merge with an older stack");
    }

    private static void checkGiftRewards(Observer p) throws Exception {
        // Exercise the bag-use dispatch without starting the trade service's background thread.
        var useItem = UseItem.class.getDeclaredMethod("useItem", Player.class, Item.class, int.class);
        useItem.setAccessible(true);
        var random = Util.class.getDeclaredField("rand");
        random.setAccessible(true);
        ((java.util.Random) random.get(null)).setSeed(648);
        Manager.ITEM_TEMPLATES.get(648).strRequire = Integer.MAX_VALUE;
        p.nPoint.power = 0;
        boolean[] seen = new boolean[932];
        boolean gold = false, gems = false;
        int coupons = 0;
        for (int i = 0; i < 1024; i++) {
            if (i % 20 == 0) {
                p.christmasBoxDate = "2000-01-01";
            }
            p.inventory.itemsBag.clear();
            p.packets.clear();
            p.inventory.gold = 0;
            p.inventory.gem = 0;
            Item box = ItemService.gI().createNewItem((short) 648);
            p.inventory.itemsBag.add(box);
            p.inventory.itemsBag.add(new Item());
            p.inventory.itemsBag.add(new Item());
            useItem.invoke(UseItem.gI(), p, box, 0);
            check(p.count(648) == 0 && p.messages(-36).size() == 1, "open with exactly two spare slots");
            Item reward = p.inventory.itemsBag.get(0);
            if (!reward.isNotNullItem()) {
                if (p.inventory.gold > 0) {
                    check(p.inventory.gold >= 50_000 && p.inventory.gold <= 1_000_000 && p.inventory.gem == 0, "gold");
                    gold = true;
                } else {
                    check(p.inventory.gem >= 1 && p.inventory.gem <= 20, "gems");
                    gems = true;
                }
                check(p.messages(6).size() == 1, "balance updated");
                continue;
            }
            check(p.inventory.gold == 0 && p.inventory.gem == 0 && reward.isHaveOption(30)
                    && !reward.isHaveOption(93), "one bound item without box expiration");
            check(!ConsignShopService.gI().itemCanConsign(reward), "bound reward hidden from consignment");
            int id = reward.template.id;
            check(reward.quantity >= 1 && reward.quantity <= (id == 533 ? 2 : id >= 220 && id <= 224 ? 3 : 1),
                    "quantity " + id);
            if (id >= 220 && id <= 224) {
                check(reward.isHaveOption(71 - (id - 220)), "stone option");
            } else if (id >= 441 && id <= 447) {
                int[] options = {95, 96, 97, 99, 98, 100, 101};
                check(reward.itemOptions.get(0).optionTemplate.id == options[id - 441]
                        && reward.itemOptions.get(0).param == (id == 444 || id == 445 ? 3 : 5), "star option");
            } else if (id == 459) {
                check(++coupons <= 2, "no third coupon even on later days");
                check(reward.getOptionParam(112) == 80, "coupon");
            } else {
                check(id >= 929 && id <= 931 || id >= 17 && id <= 20 || id == 533, "unexpected item " + id);
            }
            seen[id] = true;
        }
        check(coupons == 2 && p.christmasCouponsReceived == 2, "two lifetime coupons");
        check(gold && gems, "both currency rewards");
        for (int id : new int[]{929, 930, 931, 533, 17, 18, 19, 20, 220, 221, 222, 223, 224, 459,
                441, 442, 443, 444, 445, 446, 447}) {
            check(seen[id], "missing reward " + id);
        }
        Item single = ItemService.gI().createNewItem((short) 648);
        p.inventory.itemsBag.set(0, single);
        p.packets.clear();
        race(() -> UseItem.gI().NoelItemBox(p, single), () -> UseItem.gI().NoelItemBox(p, single));
        check(p.count(648) == 0 && p.messages(-36).size() == 1, "concurrent open grants once");
        Item stack = ItemService.gI().createNewItem((short) 648, 3);
        p.inventory.itemsBag.set(0, stack);
        p.inventory.itemsBag.add(new Item());
        UseItem.gI().NoelItemBox(p, stack);
        check(p.count(648) == 2, "consume just one box");
    }

    private static void checkBoundItems(Observer p, Observer other) throws Exception {
        p.session.actived = true;
        p.inventory.itemsBag.clear();
        p.inventory.itemsBag.add(new Item());
        check(InventoryService.gI().addItemBag(p, ItemService.gI().createNewItem((short) 648)), "add bound gift");
        Item stone = ItemService.gI().createNewItem((short) 220);
        check(ConsignShopService.gI().itemCanConsign(stone), "ordinary stones can still be listed");
        stone.itemOptions.add(new Item.ItemOption(30, 0));
        p.inventory.itemsBag.add(stone);
        p.inventory.itemsBag.add(ItemService.gI().createNewItem((short) 457, 2));
        Trade trade = new Trade(p, other);
        for (byte slot = 0; slot < 2; slot++) {
            p.packets.clear();
            trade.addItemTrade(p, slot, 1);
            check(p.messages(-86).get(0).readByte() == 2, "cannot trade locked item");
            ConsignShopService.gI().KiGui(p, slot, 0, (byte) 0, 1);
            check(p.count(457) == 2, "no listing fee on bound item");
        }
        trade.dispose();
    }

    private static void checkFullInventory(Observer p) {
        for (int i = 0; i < 64; i++) {
            p.christmasBoxesOpenedToday = 0;
            p.packets.clear();
            p.inventory.itemsBag.clear();
            p.inventory.gold = Inventory.LIMIT_GOLD;
            p.inventory.gem = Integer.MAX_VALUE;
            int quantity = 1 + i % 2;
            Item stack = ItemService.gI().createNewItem((short) 648, quantity);
            p.inventory.itemsBag.add(stack);
            UseItem.gI().NoelItemBox(p, stack);
            check(p.christmasBoxesOpenedToday == 0 && p.count(648) == quantity && p.inventory.gold == Inventory.LIMIT_GOLD && p.inventory.gem == Integer.MAX_VALUE,
                    "no loss or overflow when bag and balances are full");
            p.inventory.gold = 0;
            p.inventory.gem = 0;
            p.inventory.itemsBag.add(new Item());
            UseItem.gI().NoelItemBox(p, stack);
            check(p.count(648) == quantity && p.christmasBoxesOpenedToday == 0 && p.inventory.gold == 0
                    && p.inventory.gem == 0 && p.messages(-25).size() == 2, "one spare slot is insufficient");
            p.inventory.itemsBag.add(new Item());
            UseItem.gI().NoelItemBox(p, stack);
            check(p.count(648) == quantity - 1 && p.christmasBoxesOpenedToday == 1
                    && p.messages(-36).size() == 1, "one successful grant after retry");
        }
    }

    private static void checkDailyLimit(Observer p) throws Exception {
        p.inventory.itemsBag.clear();
        p.inventory.gold = p.inventory.gem = 0;
        p.christmasBoxDate = "";
        Item box = ItemService.gI().createNewItem((short) 648, 21);
        p.inventory.itemsBag.add(box);
        for (int i = 0; i < 22; i++) {
            p.inventory.itemsBag.add(new Item());
        }
        for (int i = 0; i < 19; i++) {
            UseItem.gI().NoelItemBox(p, box);
        }
        p.packets.clear();
        race(() -> UseItem.gI().NoelItemBox(p, box), () -> UseItem.gI().NoelItemBox(p, box));
        check(p.count(648) == 1 && p.christmasBoxesOpenedToday == 20 && p.messages(-36).size() == 1,
                "only the twentieth box succeeds");
        check(p.messages(-25).get(1).readUTF().equals("Tối đa 20 hộp 1 ngày , Hãy qua lại vào ngày mai"), "limit message");
        p.christmasBoxDate = "2000-01-01";
        UseItem.gI().NoelItemBox(p, box);
        check(p.count(648) == 0 && p.christmasBoxesOpenedToday == 1, "daily reset");
    }

    public static void main(String[] args) throws Exception {
        for (short i = 0; i <= 931; i++) {
            int type = i == 76 ? 9 : i == 77 ? 10 : i >= 220 && i <= 224 ? 14 : i >= 441 && i <= 447 ? 30
                    : (i >= 17 && i <= 20 || i >= 929 && i <= 931) ? 12 : 27;
            Manager.ITEM_TEMPLATES.add(new ItemTemplate(i, (byte) type, (byte) 3, "Item " + i, "",
                    (short) 0, (short) -1, true, 0));
        }
        for (int i = 0; i <= 112; i++) {
            Manager.ITEM_OPTION_TEMPLATES.add(new ItemOptionTemplate(i, "Option", 0));
        }
        int[][] tiles = new int[14][40];
        Arrays.fill(tiles[10], 1);
        Map map = new Map(1, "Test", (byte) 0, (byte) 1, (byte) 0, (byte) 0, (byte) 0,
                tiles, new int[]{1}, 2, 10, List.of());
        checkMaps(map);
        checkMobDrops(map);
        checkChristmasQuota(map);
        checkSantaExchange(map);
        checkHundredPlayers(map, 1, 1, 1);
        checkHundredPlayers(map, 1, 10, 1);
        checkHundredPlayers(map, 1, 100, 1);
        checkHundredPlayers(map, 10, 10, 0);
        checkHundredPlayers(map, 10, 10, 1);
        checkPlayerCooldown(map);
        checkPetsCannotSummon(map);
        checkSantaRequirements(map);
        Manager.MAPS.add(map);
        NpcFactory.createNpcConMeo();
        checkAutomaticPickup(map);
        new Christmas().init();
        new Christmas().init();
        ChristmasEventManager event = ChristmasEventManager.gI();
        Zone zone = map.zones.get(1);
        Observer p = new Observer(1, zone, 240);
        Observer bot = new Observer(2, map.zones.get(0), 280);
        bot.isBot = true;
        bot.timeChangeZone -= 600_000;
        long start = p.timeChangeZone + 300_000;
        event.update(start - 1);
        check(event.getBosses().isEmpty(), "under five minutes, ignore bot");
        event.update(start);
        OngGiaNoel boss = onlySanta(zone);
        check(boss.zone == zone && zone.getPlayerInMap(boss.id) == null, "correct zone, cannot target");
        checkAppearance(p.messages(-5).get(0));
        p.typePk = ConstPlayer.PK_ALL;
        check(!SkillService.gI().canAttackPlayer(p, boss) && !SkillService.gI().canAttackPlayer(boss, p)
                && !SkillService.gI().useSkill(p, boss, null, -1, null), "attack and buff blocked");
        check(boss.injured(p, 999_999, true, false) == 0 && boss.nPoint.hp == 500_000, "invulnerable");
        int oldX = boss.location.x;
        Observer other = new Observer(3, zone, oldX + 96);
        for (int i = 1; i <= 4; i++) {
            event.update(start + 1_000L * i);
        }
        check(boss.location.x > oldX && other.nPoint.hp == 100, "follow nearest player peacefully");
        check(p.messages(44).isEmpty(), "no early chat");
        check(zone.items.size() == 3 && p.messages(68).size() == 3, "first drop");
        for (int i = 0; i < 3; i++) {
            ItemMap it = zone.items.get(i);
            check(it.itemTemplate.id == 648 && it.quantity == 1 && it.playerId == -1
                    && it.y == 240 && it.x == other.location.x + (1 - i) * 36, "three separate gifts");
        }
        checkPicking(zone, p, other);
        for (int i = 5; i < 600; i++) {
            if (i == 361) {
                other.location.x = 820;
            }
            event.update(start + 1_000L * i);
            check(p.messages(44).size() == i / 5, "chat time " + i);
            int expected = i < 181 ? 3 : i < 361 ? 4 : 5;
            check(p.messages(68).size() == expected, "gift total at second " + i);
            if (i == 181 || i == 361) {
                check(zone.items.size() == expected - 3, "one gift in follow-up round");
                ItemMap single = zone.items.get(0);
                check(single.quantity == 1 && single.x == (i == 181 ? other.location.x : boss.location.x),
                        "single gift near player or Santa when player runs away");
                ItemMapService.gI().pickItem(p, single.itemMapId, true);
                check(!single.isPickedUp && zone.items.contains(single), "no auto pickup in later rounds");
                single.update();
                check(zone.items.contains(single), "new drop remains");
            }
            if (i == 480 || i == 481) {
                check(zone.items.size() == (i == 480 ? 2 : 1), "second batch expires five minutes after drop");
            }
        }
        int n = 0;
        for (Message msg : p.messages(44)) {
            check(msg.readInt() == boss.id && msg.readUTF().equals(n++ % 2 == 0 ? "Hô Hô Hô" : "Merry christmas"), "chat");
        }
        check(zone.items.size() == 1 && p.messages(-21).size() == 1 && p.messages(68).size() == 5, "no fourth drop");
        for (Message drop : p.messages(68)) {
            drop.readShort();
            check(drop.readShort() == 648, "drop template");
            drop.readShort();
            drop.readShort();
            check(drop.readInt() == -1, "public drop");
        }
        event.update(start + 600_000);
        check(boss.zone == null && !zone.getHumanoids().contains(boss) && p.messages(-6).size() == 1,
                "leave after ten minutes");
        check(zone.items.isEmpty() && p.messages(-21).size() == 2 && p.count(648) + other.count(648) == 3,
                "two unclaimed gifts disappear and three claimed gifts remain in bags");
        long returnAt = start + 600_000 + 1_800_000;
        event.update(start + 601_000);
        event.update(returnAt - 1);
        check(event.getBosses().isEmpty() && !OngGiaNoel.canSpawn(zone, returnAt - 1),
                "a player staying in the zone cannot bypass the 30 minute wait");
        zone.removePlayer(other);
        zone.removePlayer(p);
        check(p.timeChangeZone == 0, "reset on exit");
        event.update(returnAt);
        check(event.getBosses().isEmpty(), "empty zone after cooldown");
        zone.addPlayer(p);
        p.timeChangeZone = returnAt;
        event.update(returnAt + 299_999);
        check(event.getBosses().isEmpty(), "must wait after re-entry");
        map.type = ConstMap.MAP_OFFLINE;
        Arrays.fill(tiles[10], 0, 10, 0);
        event.update(returnAt + 300_000);
        check(event.getBosses().isEmpty(), "re-entry cannot reset personal cooldown");
        long trainingStart = start + 3_600_000L;
        event.update(trainingStart);
        boss = onlySanta(zone);
        check(boss.zone == zone && p.messages(-5).size() == 2, "visible on training maps");
        Observer late = new Observer(4, zone, 100);
        zone.load_Another_To_Me(late);
        checkAppearance(late.messages(-5).get(0));
        for (int i = 1; i <= 5; i++) {
            event.update(trainingStart + 1_000L * i);
        }
        check(zone.items.size() == 3 && p.messages(44).size() == 120, "new visit resets gifts and chat");
        for (ItemMap box : zone.items) {
            check(box.x >= 240 && box.y == 240, "gifts stay on ledge");
        }
        late.inventory.itemsBag.add(ItemService.gI().createNewItem((short) 649, 1));
        late.inventory.itemsBag.add(new Item());
        manualPickup(late, zone.items.get(0).itemMapId);
        check(p.messages(-21).size() == 3 && late.count(648) == 1, "sync gift on offline maps");
        late.inventory.itemsBag.add(ItemService.gI().createNewItem((short) 649, 1));
        ItemMap overdue = zone.items.get(0);
        overdue.createTime = System.currentTimeMillis() - 300_000L;
        manualPickup(late, overdue.itemMapId);
        check(zone.items.size() == 1 && !zone.items.contains(overdue)
                && late.count(649) == 1 && late.count(648) == 1, "expired pickup preserves sock");
        boss.leaveMap();
        check(boss.zone == null && p.messages(-6).size() == 2, "leave training map");
        check(zone.items.isEmpty() && p.messages(-21).size() == 5 && late.count(648) == 1,
                "early departure clears only unclaimed gifts on training maps");
        map.type = ConstMap.MAP_NORMAL;
        checkIndependentZones(map, p, late);
        Observer opener = new Observer(123, zone, 300);
        checkGiftExpiry(opener);
        checkGiftRewards(opener);
        checkFullInventory(opener);
        checkDailyLimit(opener);
        checkBoundItems(opener, p);
        System.out.println("PASS OngGiaNoelTest");
    }
}
