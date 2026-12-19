package nro.models.npc_list;

import nro.models.consts.ConstNpc;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import nro.models.npc.Npc;
import nro.models.data.LocalManager;
import nro.models.matches.TOP;
import nro.models.player.Player;
import nro.models.server.Client;
import nro.models.task.SubTaskMain;
import nro.models.task.TaskMain;
import nro.models.server.Manager;
import nro.models.services.Service;
import nro.models.utils.Logger;
import nro.models.utils.Util;
import nro.models.shop.ShopService;
import org.json.simple.JSONArray;
import org.json.simple.JSONValue;

/**
 *
 * @author By Mr Blue
 *
 */
public class ChiChi extends Npc {

    private static final String[] LEGACY_EVENT_TOP_MENU = {
        "Top\nHộp quà\nthiếu nhi\n2025",
        "Top\nNước mía",
        "Top\nKem trái cây"
    };

    public ChiChi(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            createOtherMenu(player, ConstNpc.BASE_MENU,
                    "Bạn muốn xem bảng xếp hạng nào?",
                    "Top Sức Mạnh",
                    "Top Nhiệm Vụ",
                    "Top Ủng Hộ",
                    //"Cửa hàng",
                    "Đóng");
        }
    }

    private void openLegacyEventTopMenu(Player player) {
        createOtherMenu(player, ConstNpc.BASE_MENU,
                "Bạn muốn hỏi chi?",
                LEGACY_EVENT_TOP_MENU[0],
                LEGACY_EVENT_TOP_MENU[1],
                LEGACY_EVENT_TOP_MENU[2],
                "Cửa hàng",
                "Đóng");
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player)) {
            if (this.mapId != 5 || !player.idMark.isBaseMenu()) {
                return;
            }
            switch (select) {
                case 0 ->
                    showTop(player, getTopPower());
                case 1 ->
                    showTop(player, getTopTasks());
                case 2 ->
                    showTop(player, getTopRecharge());
                case 9 ->
                    ShopService.gI().opendShop(player, "SHOP_CHI_CHI", false);
            }
        }
    }

    private void showTop(Player player, List<TOP> tops) {
        if (tops == null) {
            Service.gI().sendThongBao(player, "Không thể tải bảng xếp hạng lúc này.");
            return;
        }
        if (tops.isEmpty()) {
            Service.gI().sendThongBao(player, "Chưa có dữ liệu bảng xếp hạng.");
            return;
        }
        Service.gI().showListTop(player, tops);
    }

    private List<TOP> getTopPower() {
        List<TOP> tops = new ArrayList<>();
        String query = "SELECT id, data_point, pet FROM player";
        try (Connection con = LocalManager.getConnection();
                PreparedStatement ps = con.prepareStatement(query);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                JSONArray pointData = parseArray(rs.getString("data_point"));
                if (pointData == null || pointData.size() < 2) {
                    continue;
                }
                long masterPower = numberAt(pointData, 1);
                if (masterPower < 0) {
                    continue;
                }
                long petPower = getPetPower(rs.getString("pet"));
                long totalPower = masterPower + petPower;
                TOP top = TOP.builder()
                        .id_player(rs.getInt("id"))
                        .info1("Sư phụ: " + Util.formatNumber(masterPower) + " SM\n"
                                + "Đệ tử: " + Util.formatNumber(petPower) + " SM")
                        .info2("Tổng sức mạnh: " + Util.formatNumber(totalPower) + " SM")
                        .paramCompare(totalPower)
                        .build();
                tops.add(top);
            }
        } catch (Exception e) {
            Logger.logException(ChiChi.class, e, "Không thể tải top sức mạnh");
            return null;
        }
        for (Player onlinePlayer : new ArrayList<>(Client.gI().getPlayers())) {
            if (onlinePlayer == null || !onlinePlayer.isPl() || onlinePlayer.nPoint == null) {
                continue;
            }
            long masterPower = onlinePlayer.nPoint.power;
            long petPower = onlinePlayer.pet != null && onlinePlayer.pet.nPoint != null
                    ? onlinePlayer.pet.nPoint.power : 0;
            long totalPower = masterPower + petPower;
            TOP liveTop = TOP.builder()
                    .id_player((int) onlinePlayer.id)
                    .info1("Sư phụ: " + Util.formatNumber(masterPower) + " SM\n"
                            + "Đệ tử: " + Util.formatNumber(petPower) + " SM")
                    .info2("Tổng sức mạnh: " + Util.formatNumber(totalPower) + " SM")
                    .paramCompare(totalPower)
                    .build();
            tops.removeIf(top -> top.getId_player() == onlinePlayer.id);
            tops.add(liveTop);
        }
        tops.sort(Comparator.comparingLong(TOP::getParamCompare).reversed());
        return limitTop(tops);
    }

    private List<TOP> getTopTasks() {
        List<TOP> tops = new ArrayList<>();
        String query = "SELECT id, data_task FROM player";
        try (Connection con = LocalManager.getConnection();
                PreparedStatement ps = con.prepareStatement(query);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                JSONArray taskData = parseArray(rs.getString("data_task"));
                if (taskData == null || taskData.size() < 3) {
                    continue;
                }
                int taskId = (int) numberAt(taskData, 0);
                int taskIndex = (int) numberAt(taskData, 1);
                int taskCount = (int) numberAt(taskData, 2);
                TaskMain task = findTask(taskId);
                if (task == null || taskIndex < 0 || taskIndex >= task.subTasks.size()) {
                    continue;
                }
                SubTaskMain subTask = task.subTasks.get(taskIndex);
                long progress = (long) taskId * 1_000_000_000_000L
                        + (long) taskIndex * 1_000_000_000L + taskCount;
                TOP top = TOP.builder()
                        .id_player(rs.getInt("id"))
                        .info1("Nhiệm vụ: " + task.name)
                        .info2(subTask.name + " (" + taskCount + "/" + subTask.maxCount + ")")
                        .paramCompare(progress)
                        .build();
                tops.add(top);
            }
        } catch (Exception e) {
            Logger.logException(ChiChi.class, e, "Không thể tải top nhiệm vụ");
            return null;
        }
        tops.sort(Comparator.comparingLong(TOP::getParamCompare).reversed());
        return limitTop(tops);
    }

    private List<TOP> getTopRecharge() {
        List<TOP> tops = new ArrayList<>();
        String query = "SELECT MIN(p.id) AS id, a.tongnap FROM account a "
                + "JOIN player p ON p.account_id = a.id "
                + "GROUP BY a.id, a.tongnap ORDER BY a.tongnap DESC LIMIT 100";
        try (Connection con = LocalManager.getConnection();
                PreparedStatement ps = con.prepareStatement(query);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int totalRecharge = rs.getInt("tongnap");
                tops.add(TOP.builder()
                        .id_player(rs.getInt("id"))
                        .info1("Tổng nạp: " + Util.formatNumber(totalRecharge) + " VNĐ")
                        .info2("Tổng nạp: " + Util.formatNumber(totalRecharge) + " VNĐ")
                        .paramCompare(totalRecharge)
                        .build());
            }
        } catch (Exception e) {
            Logger.logException(ChiChi.class, e, "Không thể tải top nạp");
            return null;
        }
        return tops;
    }

    private List<TOP> limitTop(List<TOP> tops) {
        if (tops.size() > 100) {
            return new ArrayList<>(tops.subList(0, 100));
        }
        return tops;
    }

    private TaskMain findTask(int taskId) {
        for (TaskMain task : Manager.TASKS) {
            if (task.id == taskId) {
                return task;
            }
        }
        return null;
    }

    private JSONArray parseArray(String json) {
        Object parsed = JSONValue.parse(json);
        return parsed instanceof JSONArray ? (JSONArray) parsed : null;
    }

    private long numberAt(JSONArray values, int index) {
        if (index >= values.size() || !(values.get(index) instanceof Number)) {
            return -1;
        }
        return ((Number) values.get(index)).longValue();
    }

    private long getPetPower(String petJson) {
        JSONArray petData = parseArray(petJson);
        if (petData == null || petData.size() < 2 || !(petData.get(1) instanceof String)) {
            return 0;
        }
        JSONArray petPoint = parseArray((String) petData.get(1));
        if (petPoint == null || petPoint.size() < 2) {
            return 0;
        }
        long power = numberAt(petPoint, 1);
        return Math.max(power, 0);
    }

    private void confirmLegacyEventTopMenu(Player player, int select) {
        // Frozen event leaderboard flow; keep this for possible future reuse.
        if (player.idMark.isBaseMenu()) {
            switch (select) {
                case 0:
                    createOtherMenu(player, ConstNpc.PHAO_BONG_VIP,
                            "Sự kiện đua top Hộp quà thiếu nhi nhận quà khủng\n Kết thúc và trao giải sau (....)\nHạn chót nhận giải: (15 ngày nữa)\nĐến gặp ChiChi để nhận giải nhé\nChi tiết xem tại diễn đàn, Fanpage",
                            "Top 100\nHộp quà\nthiếu nhi\n2025", "Xem điểm", "Đóng");
                    break;
                case 1:
                    createOtherMenu(player, ConstNpc.PHAO_BONG,
                            "Sự kiện đua top Nước mía nhận quà khủng\n Kết thúc và trao giải sau (....)\nHạn chót nhận giải: (15 ngày nữa)\nĐến gặp ChiChi để nhận giải nhé\nChi tiết xem tại diễn đàn, Fanpage",
                            "Top 100\nNước mía", "Xem điểm", "Đóng");
                    break;
                case 2:
                    createOtherMenu(player, ConstNpc.GOKU_DAY,
                            "Sự kiện đua top Kem trái cây nhận quà khủng\n Kết thúc và trao giải sau (....)\nHạn chót nhận giải: (15 ngày nữa)\nĐến gặp ChiChi để nhận giải nhé\nChi tiết xem tại diễn đàn, Fanpage",
                            "Top 100\nKem trái cây", "Xem điểm", "Đóng");
                    break;
                case 3:
                    ShopService.gI().opendShop(player, "SHOP_CHI_CHI", false);
                    break;
            }
        } else if (player.idMark.getIndexMenu() == ConstNpc.PHAO_BONG_VIP) {
            if (select == 0) {
                Service.gI().showListTop(player, Manager.Topsukien);
            } else if (select == 1) {
                Service.gI().sendThongBao(player, "Bạn có " + player.point_sukien + " điểm Hộp quà thiếu nhi.");
            }
        } else if (player.idMark.getIndexMenu() == ConstNpc.PHAO_BONG) {
            if (select == 0) {
                Service.gI().showListTop(player, Manager.Topsukien1);
            } else if (select == 1) {
                Service.gI().sendThongBao(player, "Bạn có " + player.point_sukien1 + " điểm Nước mía.");
            }
        } else if (player.idMark.getIndexMenu() == ConstNpc.GOKU_DAY) {
            if (select == 0) {
                Service.gI().showListTop(player, Manager.Topsukien2);
            } else if (select == 1) {
                Service.gI().sendThongBao(player, "Bạn có " + player.point_sukien2 + " điểm Kem trái cây.");
            }
        }
    }
}
