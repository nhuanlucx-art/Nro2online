package nro.models.npc_list;

import java.util.ArrayList;
import java.util.List;
import nro.models.consts.ConstItem;
import nro.models.consts.ConstNpc;
import nro.models.event_list.Christmas;
import nro.models.item.Item;
import nro.models.npc.Npc;
import nro.models.player.Player;
import nro.models.services.InventoryService;
import nro.models.services.Service;
import nro.models.services_func.Input;
import nro.models.shop.ShopService;

public class Santa extends Npc {
    private static final int HAT_COST = 99;

    public Santa(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (!canOpenNpc(player)) {
            return;
        }
        Item coupon = InventoryService.gI().findItemBag(player, ConstItem.PHIEU_GIAM_GIA);
        boolean discounted = coupon != null && coupon.quantity > 0;
        List<String> menu = new ArrayList<>();
        menu.add("Cửa hàng");
        menu.add("Quy Đổi");
        if (discounted) {
            menu.add("Giảm giá\n80%");
        }
        menu.add("Nhập mã\nquà tặng");
        if (Christmas.canExchangeHat()) {
            menu.add("Đổi 99 kẹo\nlấy nón\nNoel Đỏ");
        }
        createOtherMenu(player, discounted ? ConstNpc.SANTA_PGG : ConstNpc.BASE_MENU,
                "Xin chào, ta có một số vật phẩm đặc biệt cậu có muốn xem không?", menu.toArray(new String[0]));
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (!canOpenNpc(player) || (mapId != 5 && mapId != 13 && mapId != 20)) {
            return;
        }
        int menu = player.idMark.getIndexMenu();
        if (menu == ConstNpc.SANTA_NOEL_HAT) {
            if (select == 0 || select == 1) {
                exchangeHat(player, select);
            }
            return;
        }
        if (menu == ConstNpc.SANTA_EXCHANGE) {
            if (select == 0) {
                Input.gI().createFormTradeGold(player);
            } else if (select == 1) {
                Input.gI().createFormTradeGem(player);
            }
            return;
        }
        boolean discounted = menu == ConstNpc.SANTA_PGG;
        if (!discounted && !player.idMark.isBaseMenu()) {
            return;
        }
        if (select == 0) {
            ShopService.gI().opendShop(player, "SANTA", false);
        } else if (select == 1) {
            createOtherMenu(player, ConstNpc.SANTA_EXCHANGE,
                    "Chọn loại quy đổi. Số dư hiện tại: " + player.getSession().vnd + "đ",
                    "Đổi Vàng", "Đổi Ngọc");
        } else if (discounted && select == 2) {
            ShopService.gI().opendShop(player, "SANTA_GIAM_GIA_1", false);
        } else if (select == (discounted ? 3 : 2)) {
            Input.gI().createFormGiftCode(player);
        } else if (Christmas.canExchangeHat() && select == (discounted ? 4 : 3)) {
            createOtherMenu(player, ConstNpc.SANTA_NOEL_HAT,
                    "Đổi 99 Kẹo giáng sinh lấy 1 Nón Noel Đỏ",
                    "Đổi cho\nsư phụ", "Đổi cho\nđệ tử");
        }
    }

    private void exchangeHat(Player player, int select) {
        synchronized (player.inventory) {
            if (player.idMark.getIndexMenu() != ConstNpc.SANTA_NOEL_HAT) {
                return;
            }
            player.idMark.setIndexMenu(ConstNpc.BASE_MENU);
            if (!Christmas.canExchangeHat()) {
                Service.gI().sendThongBao(player, "Đã hết thời gian đổi Nón Noel Đỏ");
                return;
            }
            Player recipient = select == 0 ? player : player.pet;
            if (recipient == null) {
                Service.gI().sendThongBao(player, "Bạn chưa có đệ tử");
                return;
            }
            int id = switch (recipient.gender) {
                case 0 -> ConstItem.NON_NOEL_DO;
                case 1 -> ConstItem.NON_NOEL_DO_390;
                case 2 -> ConstItem.NON_NOEL_DO_393;
                default -> -1;
            };
            if (id < 0) {
                Service.gI().sendThongBao(player, "Không xác định được hành tinh của người mặc");
                return;
            }

            // Kẹo khóa và kẹo thường có thể nằm ở nhiều ô. Kiểm tra chỗ trước khi trừ.
            List<Item> bag = player.inventory.itemsBag;
            int slot = -1;
            int needed = HAT_COST;
            for (int i = 0; i < bag.size(); i++) {
                Item item = bag.get(i);
                if (!item.isNotNullItem()) {
                    slot = i;
                } else if (item.template.id == ConstItem.KEO_GIANG_SINH && needed > 0) {
                    if (item.quantity <= needed) {
                        slot = i;
                    }
                    needed -= Math.min(needed, item.quantity);
                }
            }
            if (needed > 0) {
                Service.gI().sendThongBao(player, "Bạn còn thiếu " + needed + " Kẹo giáng sinh");
                return;
            }
            if (slot < 0) {
                Service.gI().sendThongBao(player, "Cần 1 ô hành trang trống để nhận nón");
                return;
            }

            Item hat = Christmas.createRedHat((short) id);
            InventoryService inventory = InventoryService.gI();
            needed = HAT_COST;
            for (Item item : bag) {
                if (item.isNotNullItem() && item.template.id == ConstItem.KEO_GIANG_SINH) {
                    int used = Math.min(needed, item.quantity);
                    inventory.subQuantityItemsBag(player, item, used);
                    needed -= used;
                    if (needed == 0) {
                        break;
                    }
                }
            }
            bag.set(slot, hat);
            inventory.sendItemBags(player);
            Service.gI().sendThongBao(player, "Bạn nhận được Nón Noel Đỏ cho " + (select == 0 ? "sư phụ" : "đệ tử"));
        }
    }
}
