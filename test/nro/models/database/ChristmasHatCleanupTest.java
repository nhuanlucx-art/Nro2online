package nro.models.database;

import nro.models.event_list.Christmas;
import org.json.simple.JSONArray;
import org.json.simple.JSONValue;

public class ChristmasHatCleanupTest {
    private static String slot(int id, long expiry) {
        return "[" + id + ",1,\"[]\",12345," + expiry + "]";
    }

    public static void main(String[] args) {
        for (int id : new int[]{387, 390, 393}) {
            for (long expiry : new long[]{Christmas.HAT_DEADLINE, Christmas.HAT_DEADLINE - 86_400_000L}) {
                for (String column : new String[]{"items_body", "items_bag", "items_box", "items_daban", "pet"}) {
                    JSONArray slots = new JSONArray();
                    for (int i = 0; i < 5; i++) {
                        slots.add(slot(10 + i, 0));
                    }
                    slots.add(slot(id, expiry));
                    slots.add(slot(id, 0));
                    slots.add(slot(388, expiry));
                    JSONArray pet = new JSONArray();
                    pet.add("info");
                    pet.add("stats");
                    pet.add(slots.toJSONString());
                    pet.add("skills");
                    boolean isPet = column.equals("pet");
                    String result = ChristmasHatCleanup.cleanColumn(column, (isPet ? pet : slots).toJSONString());
                    if (column.equals("items_daban")) {
                        slots.remove(5);
                    } else {
                        slots.set(5, "[-1,0,\"[]\",0,0]");
                    }
                    pet.set(2, slots.toJSONString());
                    if (!(isPet ? pet : slots).equals(JSONValue.parse(result))
                            || ChristmasHatCleanup.cleanColumn(column, result) != null) {
                        throw new AssertionError(column + " " + id);
                    }
                }
            }
        }
        System.out.println("PASS ChristmasHatCleanupTest");
    }
}
