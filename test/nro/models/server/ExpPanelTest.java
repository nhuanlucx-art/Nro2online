package nro.models.server;

import java.awt.Component;
import java.awt.Container;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import nro.models.mob.Mob;
import nro.models.player.Pet;
import nro.models.player.Player;
import nro.models.skill.NClass;

public final class ExpPanelTest {
    private final Map<String, JButton> buttons = new HashMap<>();
    private JTextField field;

    private void collect(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JButton button) {
                buttons.put(button.getText(), button);
            } else if (c instanceof JTextField input) {
                field = input;
            } else if (c instanceof Container child) {
                collect(child);
            }
        }
    }

    private static void check(long expected, long actual) {
        if (expected != actual) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }

    public static void main(String[] args) throws Exception {
        Manager.RATE_EXP_SERVER = 1;
        Manager.NCLASS.addAll(List.of(new NClass(), new NClass(), new NClass()));
        var zone = new nro.models.map.Map(29, "Test", (byte) 0, (byte) 1, (byte) 0,
                (byte) 0, (byte) 0, new int[14][40], new int[]{1}, 1, 10, List.of()).zones.get(0);
        Player p = new Player();
        p.isPlayer = true;
        p.zone = zone;
        p.nPoint.power = 1_000_000;
        Pet pet = p.pet = new Pet(p);
        pet.zone = zone;
        pet.nPoint.power = 1_000_000;
        Mob mob = new Mob();
        mob.zone = zone;
        mob.tempId = 13;
        mob.level = 7;
        mob.pTiemNang = 25;
        mob.point.setHpFull(3000);
        mob.hoiSinh();
        ExpPanelTest ui = new ExpPanelTest();
        SwingUtilities.invokeAndWait(() -> ui.collect(new ExpPanel()));
        for (int rate : new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 1}) {
            SwingUtilities.invokeAndWait(() -> ui.buttons.get("x" + rate).doClick(0));
            long before = p.nPoint.tiemNang;
            mob.injured(p, 100, false);
            check(25L * rate, p.nPoint.tiemNang - before);
            before = pet.nPoint.tiemNang;
            mob.injured(pet, 100, false);
            check(50L * rate, pet.nPoint.tiemNang - before);
        }
        SwingUtilities.invokeAndWait(() -> {
            ui.field.setText("127");
            ui.buttons.get("Áp dụng").doClick(0);
            check(127, Manager.RATE_EXP_SERVER);
            for (String bad : List.of("", "-1", "0", "1.5", "128", "abc")) {
                ui.field.setText(bad);
                ui.field.postActionEvent();
                check(127, Manager.RATE_EXP_SERVER);
            }
            ui.buttons.get("x1").doClick(0);
            check(1, Manager.RATE_EXP_SERVER);
        });
        System.out.println("PASS ExpPanelTest");
    }
}
