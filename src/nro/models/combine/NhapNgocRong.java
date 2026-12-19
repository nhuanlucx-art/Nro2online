package nro.models.combine;
import nro.models.consts.ConstNpc;
import nro.models.item.Item;
import nro.models.player.Player;
import nro.models.services.InventoryService;
import nro.models.services.ItemService;

/**
 *
 * @author By Mr Blue
 */

public class NhapNgocRong {

    private static boolean isNgocRong(Item item) {
        return item != null && item.isNotNullItem() && item.template.id > 14 && item.template.id <= 20;
    }

    private static Item getValidNgocRongSelection(Player player) {
        Item selected = null;
        int totalSelection = 0;
        for (Item item : player.combineNew.itemsCombine) {
            if (!isNgocRong(item)) {
                continue;
            }
            if (selected == null) {
                selected = item;
            } else if (selected.template.id != item.template.id) {
                return null;
            }
            totalSelection += item.quantity;
        }
        if (selected != null && totalSelection >= 7) {
            return selected;
        }
        return null;
    }

    public static void showInfoCombine(Player player) {
        Item item = getValidNgocRongSelection(player);
        if (item != null) {
            String npcSay = "|2|Con có muốn biến 7 " + item.template.name + " thành\n"
                    + "1 viên " + ItemService.gI().getTemplate((short) (item.template.id - 1)).name + "\n"
                    + "|7|Cần 7 " + item.template.name;
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay, "Làm phép", "Từ chối");
            return;
        }
        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                "Cần 7 viên ngọc rồng 2 sao trở lên\nHãy chọn đúng loại và đủ số lượng", "Đóng");
    }

    public static void nhapNgocRong(Player player) {
        Item item = getValidNgocRongSelection(player);
        if (item == null) {
            return;
        }

        CombineService.gI().sendEffectCombineDB(player, item.template.iconID);
        Item nr = ItemService.gI().createNewItem((short) (item.template.id - 1));

        if (InventoryService.gI().addItemBag(player, nr)) {
            int remaining = 7;
            for (Item selected : player.combineNew.itemsCombine) {
                if (!isNgocRong(selected) || selected.template.id != item.template.id) {
                    continue;
                }
                int use = Math.min(selected.quantity, remaining);
                if (use > 0) {
                    InventoryService.gI().subQuantityItemsBag(player, selected, use);
                    remaining -= use;
                }
                if (remaining == 0) {
                    break;
                }
            }
        }

        InventoryService.gI().sendItemBags(player);
        CombineService.gI().reOpenItemCombine(player);
    }

}
