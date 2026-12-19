package nro.models.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import nro.models.data.LocalManager;
import nro.models.event_list.Christmas;
import org.json.simple.JSONArray;
import org.json.simple.JSONValue;

/** Dọn cả dữ liệu ngoại tuyến, không cần khởi tạo nhân vật hay đăng nhập. */
public final class ChristmasHatCleanup {
    private static final String[] COLUMNS = {"items_body", "items_bag", "items_box", "items_daban", "pet"};
    private static final int PAGE = 100;

    private ChristmasHatCleanup() {}

    public static void schedule(ScheduledExecutorService scheduler) {
        long delay = Math.max(0, Christmas.HAT_DEADLINE - System.currentTimeMillis());
        scheduler.schedule(() -> cleanPage(scheduler, -1), delay, TimeUnit.MILLISECONDS);
    }

    private static void cleanPage(ScheduledExecutorService scheduler, long after) {
        if (System.currentTimeMillis() < Christmas.HAT_DEADLINE) {
            schedule(scheduler);
            return;
        }
        String query = "SELECT id, items_body, items_bag, items_box, items_daban, pet FROM player "
                + "WHERE id > ? AND CONCAT_WS('|', items_body, items_bag, items_box, items_daban, pet) "
                + "REGEXP ? ORDER BY id LIMIT " + PAGE;
        long last = after;
        int rows = 0;
        try (Connection con = LocalManager.getConnection();
                PreparedStatement read = con.prepareStatement(query)) {
            read.setLong(1, after);
            read.setString(2, Christmas.OLD_HAT_DEADLINE + "|" + Christmas.HAT_DEADLINE);
            try (ResultSet rs = read.executeQuery()) {
                while (rs.next()) {
                    last = rs.getLong("id");
                    rows++;
                    for (String column : COLUMNS) {
                        String original = rs.getString(column);
                        String cleaned = cleanColumn(column, original);
                        if (cleaned == null) {
                            continue;
                        }
                        // Không ghi đè nếu nhân vật vừa lưu đồ trong lúc quét.
                        String sql = "UPDATE player SET " + column + " = ? WHERE id = ? AND BINARY " + column + " = ?";
                        try (PreparedStatement write = con.prepareStatement(sql)) {
                            write.setString(1, cleaned);
                            write.setLong(2, last);
                            write.setString(3, original);
                            write.executeUpdate();
                        }
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            scheduler.schedule(() -> cleanPage(scheduler, after), 1, TimeUnit.MINUTES);
            return;
        }
        if (rows == PAGE) {
            long next = last;
            scheduler.schedule(() -> cleanPage(scheduler, next), 100, TimeUnit.MILLISECONDS);
        }
    }

    static String cleanColumn(String column, String raw) {
        if (raw == null || !Christmas.containsHatDeadline(raw)
                || !(JSONValue.parse(raw) instanceof JSONArray data)) {
            return null;
        }
        boolean pet = column.equals("pet");
        JSONArray slots = data;
        if (pet) {
            if (data.size() <= 2 || !(JSONValue.parse(String.valueOf(data.get(2))) instanceof JSONArray body)) {
                return null;
            }
            slots = body;
        }
        boolean changed = false;
        for (int i = slots.size() - 1; i >= 0; i--) {
            Object original = slots.get(i);
            if (!(JSONValue.parse(String.valueOf(original)) instanceof JSONArray item) || item.size() < 5
                    || !(item.get(0) instanceof Number id) || !(item.get(4) instanceof Number expiry)
                    || !Christmas.isEventHat(id.intValue(), expiry.longValue())) {
                continue;
            }
            if (column.equals("items_daban")) {
                slots.remove(i);
            } else {
                // Giữ nguyên vị trí ô trang bị, kể cả ô cải trang của đệ tử.
                item.clear();
                item.add(-1);
                item.add(0);
                item.add("[]");
                item.add(0);
                item.add(0);
                slots.set(i, original instanceof String ? item.toJSONString() : item);
            }
            changed = true;
        }
        if (!changed) {
            return null;
        }
        if (pet) {
            data.set(2, data.get(2) instanceof String ? slots.toJSONString() : slots);
        }
        return data.toJSONString();
    }
}
