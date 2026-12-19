package nro.models.npc_list;

import nro.models.item.Item;
import nro.models.item.Item.ItemOption;
import nro.models.npc.Npc;
import nro.models.player.Player;
import nro.models.database.PlayerDAO;
import nro.models.services.InventoryService;
import nro.models.services.ItemService;
import nro.models.services.PetService;
import nro.models.services.Service;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.Duration;

public class ToriBot extends Npc {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

    private static LocalDateTime getVipSeasonStartDate(LocalDateTime dateTime) {
        return YearMonth.from(dateTime).atDay(1).atStartOfDay();
    }

    private static LocalDateTime getVipSeasonEndDate(LocalDateTime dateTime) {
        return YearMonth.from(dateTime).plusMonths(1).atDay(1).atStartOfDay().minusSeconds(1);
    }

    public ToriBot(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        LocalDateTime currentDateTime = LocalDateTime.now();
        LocalDateTime vipSeasonStartDate = getVipSeasonStartDate(currentDateTime);
        LocalDateTime vipSeasonEndDate = getVipSeasonEndDate(currentDateTime);
        if (currentDateTime.isAfter(vipSeasonEndDate)) {
            this.createOtherMenu(player, 0, "Ngươi tìm ta có việc gì?", "Đóng");
        } else {
            int currentPurchases = player.vipPurchaseCount;
            String vipInfoMessage = "Lưu ý: nâng cấp VIP chỉ được tối đa 4 lần mỗi tháng (Bạn đã mua: " + currentPurchases + "/4 lần)";
            String startDateStr = vipSeasonStartDate.format(DATE_TIME_FORMATTER);
            String endDateStr = vipSeasonEndDate.format(DATE_TIME_FORMATTER);
            Duration remainingDuration = Duration.between(currentDateTime, vipSeasonEndDate);
            long days = remainingDuration.toDays();
            long hours = remainingDuration.toHours() % 24;
            long minutes = remainingDuration.toMinutes() % 60;
            long seconds = remainingDuration.getSeconds() % 60;

            String remainingTimeString;
            if (remainingDuration.isNegative() || remainingDuration.isZero()) {
                remainingTimeString = "Sự kiện VIP tháng này sắp kết thúc!";
            } else if (days == 0 && hours == 0 && minutes == 0) {
                remainingTimeString = "Còn " + seconds + " giây!";
            } else if (days == 0 && hours == 0) {
                remainingTimeString = "Còn " + minutes + " phút " + seconds + " giây!";
            } else if (days == 0) {
                remainingTimeString = "Còn " + hours + " giờ " + minutes + " phút " + seconds + " giây!";
            } else {
                remainingTimeString = "Còn " + days + " ngày " + hours + " giờ " + minutes + " phút " + seconds + " giây!";
            }

            this.createOtherMenu(player, 0,
                    "Sự kiện nạp VIP tháng này\n(Từ " + startDateStr + " đến hết " + endDateStr + ")\n"
                    + "Thời gian còn lại: " + remainingTimeString + "\n"
                    + "Tạo nhân vật mới sẽ được X2 Kinh nghiệm trong tháng này\n Nếu nâng cấp VIP sẽ được nhận\n nhiều ưu đãi hơn nữa.\n" + vipInfoMessage,
                    "Vip 1", "Vip 2", "Vip 3", "Vip 4");
        }
    }

    @Override
    public void confirmMenu(Player pl, int select) {
        if (!canOpenNpc(pl)) {
            return;
        }
        LocalDateTime currentDateTime = LocalDateTime.now();
        if (currentDateTime.isAfter(getVipSeasonEndDate(currentDateTime))) {
            Service.gI().sendThongBao(pl, "Sự kiện VIP tháng này đã kết thúc. Bạn không thể mua VIP vào lúc này.");
           // openBaseMenu(pl);
            return;
        }
        switch (pl.idMark.getIndexMenu()) {
            case 0 -> {
                switch (select) {
                    case 0 ->
                        createOtherMenu(pl, 1, "Nâng cấp VIP 1 bạn sẽ nhận được\n Mở Khóa Thành Viên !\n110 thỏi vàng, 1 phiếu giảm giá 80%\n1 Cải Trang Pan Vip 3 ngày\n1 Ván Bay Té Nước Vĩnh Viễn\n1 viên đá bảo vệ\nPet Heo hsd 3 ngày",
                                "9.999\nđiểm mùa [" + pl.getSession().vnd + "]",
                                "Đóng");
                    case 1 ->
                        createOtherMenu(pl, 2, "Nâng cấp VIP 2 bạn sẽ nhận được\nMở Khóa Thành Viên !\n550 thỏi vàng, 5 phiếu giảm giá 80%\nThú cưỡi ve sầu xên hsd 14 ngày\n5 viên đá bảo vệ\nPet Heo hsd 14 ngày\nBó Hoa Hồng Vĩnh Viễn\nCải trang thỏ buma hsd 14 ngày",
                                "49.999\nđiềm mùa [" + pl.getSession().vnd + "]",
                                "Đóng");
                    case 2 ->
                        createOtherMenu(pl, 3, "Nâng cấp VIP 3 bạn sẽ nhận được\nMở Khóa Thành Viên !\n1100 thỏi vàng, 10 phiếu giảm giá 80%\nThú cưỡi ve sầu xên vĩnh viễn\n10 viên đá bảo vệ\nPet Heo vĩnh viễn\nBó Hoa Vàng vĩnh viễn\n2 viên capsule kích hoạt\n10 thẻ đội trưởng vàng\nCải trang thỏ buma vĩnh viễn",
                                "99.999\nđiềm mùa [" + pl.getSession().vnd + "]",
                                "Đóng");
                    case 3 ->
                        createOtherMenu(pl, 4, "Nâng cấp VIP 4 bạn sẽ nhận được\nMở Khóa Thành Viên !\n2300 thỏi vàng, 20 phiếu giảm giá 80%\n1 Kiếm Z Vĩnh Viễn\nCải Trang Broly SSJ4 Vĩnh Viễn\n20 viên đá bảo vệ\nTàu ngầm cam 19 vĩnh viễn\nPet Cerberus vĩnh viễn\n5 viên capsule kích hoạt\n20 thẻ rồng thần",
                                "299.999\nđiềm mùa [" + pl.getSession().vnd + "]",
                                "Đóng");
                }
            }

            case 1 ->
                BuyVip(pl, 1, 9999);
            case 2 ->
                BuyVip(pl, 2, 49999);
            case 3 ->
                BuyVip(pl, 3, 99999);
            case 4 ->
                BuyVip(pl, 4, 299999);
        }
    }

    private void BuyVip(Player pl, int vipLevel, int cost) {
        LocalDateTime currentDateTime = LocalDateTime.now();
        if (currentDateTime.isAfter(getVipSeasonEndDate(currentDateTime))) {
            Service.gI().sendThongBao(pl, "Sự kiện VIP tháng này đã kết thúc. Bạn không thể mua VIP vào lúc này.");
            openBaseMenu(pl); // Mở lại menu mặc định
            return;
        }

        if (pl.vipPurchaseCount >= 4) {
            Service.gI().sendThongBao(pl, "Bạn đã mua tối đa 4 lượt VIP tháng này rồi!");
            return;
        }
        if (pl.vip >= vipLevel) {
            Service.gI().sendThongBao(pl, "Bạn đã có VIP cấp " + pl.vip + ". Bạn vẫn có thể mua gói này để nhận lại phần thưởng.");
        }

        if (pl.getSession().vnd < cost) {
            Service.gI().sendThongBao(pl, "Không đủ tiền (" + (cost / 1000) + "k) để mua VIP!");
            return;
        }

        int requiredBagSlots = getRequiredVipBagSlots(vipLevel);
        if (InventoryService.gI().getCountEmptyBag(pl) < requiredBagSlots) {
            Service.gI().sendThongBao(pl, "Hành trang cần ít nhất " + requiredBagSlots
                    + " ô trống để nhận phần thưởng VIP " + vipLevel + ".");
            return;
        }

        boolean wasActive = pl.getSession().actived;
        pl.getSession().actived = true;
        if (!PlayerDAO.MuaThanhVien(pl, cost)) {
            pl.getSession().actived = wasActive;
            Service.gI().sendThongBao(pl, "Không thể hoàn tất mua VIP " + vipLevel + ", vui lòng thử lại.");
            return;
        }
        if (vipLevel > pl.vip) {
            pl.vip = (byte) vipLevel;
        }
        pl.vipPurchaseCount++;
        switch (vipLevel) {
            case 1 ->
                VIP1(pl);
            case 2 ->
                VIP2(pl);
            case 3 ->
                VIP3(pl);
            case 4 ->
                VIP4(pl);
        }

        Service.gI().sendThongBao(pl, "Mua VIP " + vipLevel + " thành công! Bạn đã mua " + pl.vipPurchaseCount + "/4 lượt VIP tháng này.");
        openBaseMenu(pl);
    }

    private int getRequiredVipBagSlots(int vipLevel) {
        return switch (vipLevel) {
            case 1 -> 8;
            case 2 -> 6;
            case 3 -> 8;
            case 4 -> 9;
            default -> throw new IllegalArgumentException("Invalid VIP level: " + vipLevel);
        };
    }

    private void VIP1(Player pl) {
        Item gold = ItemService.gI().createNewItem((short) 457, 110);
        
        Item coupon = ItemService.gI().createNewItem((short) 459, 1);

        Item mount = ItemService.gI().createNewItem((short) 1563);
        mount.itemOptions.add(new ItemOption(50, 7));
        mount.itemOptions.add(new ItemOption(77, 7));
        mount.itemOptions.add(new ItemOption(103, 7));
        mount.itemOptions.add(new ItemOption(30, 3)); // HSD 30 ngày

        Item pet = ItemService.gI().createNewItem((short) 1858);  
        pet.itemOptions.add(new ItemOption(95, 15));
        pet.itemOptions.add(new ItemOption(96, 15));
        pet.itemOptions.add(new ItemOption(236, 150));
        pet.itemOptions.add(new ItemOption(88, 20));
        pet.itemOptions.add(new ItemOption(93, 3)); // HSD 7 ngày

        Item hammer = ItemService.gI().createNewItem((short) 1256);
        hammer.itemOptions.add(new ItemOption(50, 10));
        hammer.itemOptions.add(new ItemOption(77, 10));
        hammer.itemOptions.add(new ItemOption(103, 10));
        hammer.itemOptions.add(new ItemOption(93, 3)); // HSD 30 ngày

        Item protectStone = ItemService.gI().createNewItem((short) 987, 1);

       // if (pl.pet == null) {
        //    PetService.gI().createNormalPet(pl);
       // }

        // Thêm toàn bộ vật phẩm vào túi đồ của người chơi
        InventoryService.gI().addItemBag(pl, gold);
        InventoryService.gI().addItemBag(pl, coupon);
        InventoryService.gI().addItemBag(pl, mount);
        InventoryService.gI().addItemBag(pl, pet);
        InventoryService.gI().addItemBag(pl, hammer);
        InventoryService.gI().addItemBag(pl, protectStone);

        InventoryService.gI().sendItemBags(pl);
    }

    private void VIP2(Player pl) {
        Item gold = ItemService.gI().createNewItem((short) 457, 550);

        Item coupon = ItemService.gI().createNewItem((short) 459, 5);

        Item mount = ItemService.gI().createNewItem((short) 1253);
        mount.itemOptions.add(new ItemOption(50, 12));
        mount.itemOptions.add(new ItemOption(77, 12));
        mount.itemOptions.add(new ItemOption(103, 12));
        mount.itemOptions.add(new ItemOption(93, 14)); // HSD 30 ngày

        Item pet = ItemService.gI().createNewItem((short) 1256);
        pet.itemOptions.add(new ItemOption(50, 12));
        pet.itemOptions.add(new ItemOption(77, 12));
        pet.itemOptions.add(new ItemOption(103, 12));
        pet.itemOptions.add(new ItemOption(93, 14)); // HSD 30 ngày

        Item hammer = ItemService.gI().createNewItem((short) 954);
        hammer.itemOptions.add(new ItemOption(50, 10));
        hammer.itemOptions.add(new ItemOption(77, 10));
        hammer.itemOptions.add(new ItemOption(103, 10));
        hammer.itemOptions.add(new ItemOption(30, 14)); // HSD 30 ngày

        Item protectStone = ItemService.gI().createNewItem((short) 987, 5);

     //   if (pl.pet == null) {
       //     PetService.gI().createNormalPet(pl);
      //  }
        Item CaiTrang = ItemService.gI().createNewItem((short) 584);
        CaiTrang.itemOptions.add(new ItemOption(50, 24));
        CaiTrang.itemOptions.add(new ItemOption(77, 24));
        CaiTrang.itemOptions.add(new ItemOption(117, 15));
        CaiTrang.itemOptions.add(new ItemOption(93, 14)); // HSD 30 ngày

        InventoryService.gI().addItemBag(pl, gold);
        InventoryService.gI().addItemBag(pl, coupon);
        InventoryService.gI().addItemBag(pl, mount);
        InventoryService.gI().addItemBag(pl, pet);
        InventoryService.gI().addItemBag(pl, hammer);
        InventoryService.gI().addItemBag(pl, protectStone);
        InventoryService.gI().addItemBag(pl, CaiTrang);

        InventoryService.gI().sendItemBags(pl);
    }

    private void VIP3(Player pl) {
        Item gold = ItemService.gI().createNewItem((short) 457, 1100);

        Item coupon = ItemService.gI().createNewItem((short) 459, 10);

        Item mount = ItemService.gI().createNewItem((short) 1252);
        mount.itemOptions.add(new ItemOption(50, 12));
        mount.itemOptions.add(new ItemOption(77, 12));
        mount.itemOptions.add(new ItemOption(103, 12));

        Item pet = ItemService.gI().createNewItem((short) 1256);
        pet.itemOptions.add(new ItemOption(50, 12));
        pet.itemOptions.add(new ItemOption(77, 12));
        pet.itemOptions.add(new ItemOption(103, 12));

        Item hammer = ItemService.gI().createNewItem((short) 955);
        hammer.itemOptions.add(new ItemOption(50, 12));
        hammer.itemOptions.add(new ItemOption(77, 12));
        hammer.itemOptions.add(new ItemOption(103, 12));

        Item protectStone = ItemService.gI().createNewItem((short) 987, 10);

      //  if (pl.pet == null) {
      //      PetService.gI().createNormalPet(pl);
       // }
        Item CaiTrang = ItemService.gI().createNewItem((short) 584);
        CaiTrang.itemOptions.add(new ItemOption(50, 24));
        CaiTrang.itemOptions.add(new ItemOption(77, 24));
        CaiTrang.itemOptions.add(new ItemOption(117, 15));

        Item capsule = ItemService.gI().createNewItem((short) 1655, 2);
        capsule.itemOptions.add(new ItemOption(30, 0));
        
        Item captainCard = ItemService.gI().createNewItem((short) 956, 10);

        InventoryService.gI().addItemBag(pl, gold);
        InventoryService.gI().addItemBag(pl, coupon);
        InventoryService.gI().addItemBag(pl, mount);
        InventoryService.gI().addItemBag(pl, pet);
        InventoryService.gI().addItemBag(pl, hammer);
        InventoryService.gI().addItemBag(pl, protectStone);
        InventoryService.gI().addItemBag(pl, CaiTrang);
        InventoryService.gI().addItemBag(pl, capsule);
        InventoryService.gI().addItemBag(pl, captainCard);

        InventoryService.gI().sendItemBags(pl);
    }

    private void VIP4(Player pl) {
        Item gold = ItemService.gI().createNewItem((short) 457, 2300);

        Item coupon = ItemService.gI().createNewItem((short) 459, 20);

        Item mabuSidekick = ItemService.gI().createNewItem((short) 568, 1); // Tặng 1 đệ tử mabu

        Item protectStone = ItemService.gI().createNewItem((short) 987, 20);

        Item submarine = ItemService.gI().createNewItem((short) 1554); // tàu ngầm cam 19 vĩnh viễn
        submarine.itemOptions.add(new ItemOption(50, 15));
        submarine.itemOptions.add(new ItemOption(77, 15));
        submarine.itemOptions.add(new ItemOption(103, 15));
        submarine.itemOptions.add(new ItemOption(14, 10));

        Item petDragon = ItemService.gI().createNewItem((short) 1654); // pet rồng nhí vĩnh viễn
        petDragon.itemOptions.add(new ItemOption(50, 13));
        petDragon.itemOptions.add(new ItemOption(77, 13));
        petDragon.itemOptions.add(new ItemOption(103, 13)); // Chí mạng
        petDragon.itemOptions.add(new ItemOption(5, 18)); // Sức mạnh
        petDragon.itemOptions.add(new ItemOption(106, 1)); // Kháng tất cả

        Item hammer = ItemService.gI().createNewItem((short) 865); // búa vĩnh viễn
        hammer.itemOptions.add(new ItemOption(50, 15));
        hammer.itemOptions.add(new ItemOption(77, 15));
        hammer.itemOptions.add(new ItemOption(103, 15));
        hammer.itemOptions.add(new ItemOption(236, 15)); // Kháng tất cả

        Item CaiTrang = ItemService.gI().createNewItem((short) 1783);
        CaiTrang.itemOptions.add(new ItemOption(50, 25));
        CaiTrang.itemOptions.add(new ItemOption(77, 25));
        CaiTrang.itemOptions.add(new ItemOption(103, 25)); // HP
        CaiTrang.itemOptions.add(new ItemOption(106, 25)); // Kháng tất cả
        CaiTrang.itemOptions.add(new ItemOption(30, 25));

        Item capsule = ItemService.gI().createNewItem((short) 1655, 5); // 5 viên capsule kích hoạt
        capsule.itemOptions.add(new ItemOption(30, 0));

        Item dragonCard = ItemService.gI().createNewItem((short) 1204, 20); // 20 thẻ rồng thần

        InventoryService.gI().addItemBag(pl, gold);
        InventoryService.gI().addItemBag(pl, coupon);
        InventoryService.gI().addItemBag(pl, mabuSidekick);
        InventoryService.gI().addItemBag(pl, protectStone);
        InventoryService.gI().addItemBag(pl, submarine);
        InventoryService.gI().addItemBag(pl, petDragon);
        InventoryService.gI().addItemBag(pl, hammer);
        InventoryService.gI().addItemBag(pl, CaiTrang);
        InventoryService.gI().addItemBag(pl, capsule);
        InventoryService.gI().addItemBag(pl, dragonCard);

        InventoryService.gI().sendItemBags(pl);
    }
}
