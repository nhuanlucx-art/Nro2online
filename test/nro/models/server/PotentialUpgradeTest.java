package nro.models.server;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import nro.models.consts.Cmd_message;
import nro.models.consts.ConstItem;
import nro.models.consts.ConstNpc;
import nro.models.consts.ConstMap;
import nro.models.consts.ConstTask;
import nro.models.item.Item;
import nro.models.map.Map;
import nro.models.network.Message;
import nro.models.network.MySession;
import nro.models.npc_list.OngGohan;
import nro.models.player.Player;
import nro.models.player_system.Template.ItemOptionTemplate;
import nro.models.player_system.Template.ItemTemplate;
import nro.models.services.InventoryService;
import nro.models.services.Service;
import nro.models.services.TaskService;
import nro.models.skill.NClass;
import nro.models.task.SubTaskMain;
import nro.models.task.TaskMain;

/** Kiểm tra lệnh cộng tiềm năng trên một phiên cục bộ, không cần DB hay server game. */
public final class PotentialUpgradeTest {
    private static void check(boolean ok, String detail) {
        if (!ok) {
            throw new AssertionError(detail);
        }
    }

    private static class Receiver extends Player {
        final List<Message> replies = new ArrayList<>();

        Receiver(MySession session, int planet) {
            setSession(session);
            session.player = this;
            isPlayer = true;
            gender = (byte) planet;
            nPoint.hpg = nPoint.hp = planet == 0 ? 200 : 100;
            nPoint.mpg = nPoint.mp = planet == 1 ? 200 : 100;
            nPoint.dameg = planet == 2 ? 15 : 10;
            nPoint.tiemNang = 2000;
            playerTask.taskMain = TaskService.gI().getTaskMainById(this, 3);
        }

        @Override
        public void sendMessage(Message msg) {
            replies.add(msg);
        }

        void upgrade(int type, int count) {
            replies.clear();
            byte[] request = {Cmd_message.POTENTIAL_UP, (byte) type, (byte) (count >> 8), (byte) count};
            Controller.gI().onMessage(getSession(), new Message(Cmd_message.SUB_COMMAND, request));
        }

        ByteBuffer reply(int index, int command) {
            check(replies.size() > index && replies.get(index).command == command, "Missing reply " + command);
            return ByteBuffer.wrap(replies.get(index).getData());
        }
    }

    private static void checkPoints(Receiver p) {
        ByteBuffer data = p.reply(0, Cmd_message.ME_LOAD_POINT);
        check(data.getInt() == p.nPoint.hpg && data.getInt() == p.nPoint.mpg
                && data.getInt() == p.nPoint.dameg, "Base stats");
        check(data.getInt() == p.nPoint.hpMax && data.getInt() == p.nPoint.mpMax
                && data.getInt() == p.nPoint.hp && data.getInt() == p.nPoint.mp, "HP and KI");
        check(data.get() == p.nPoint.speed && data.get() == 20 && data.get() == 20 && data.get() == 1, "Steps");
        check(data.getInt() == p.nPoint.dame && data.getInt() == p.nPoint.def
                && data.get() == p.nPoint.crit, "Combat stats");
        check(data.getLong() == p.nPoint.tiemNang && data.getShort() == 100, "Potential");
        // Nro2 2.4.8 chỉ đóng InfoDlg sau khi đọc đủ giáp và chí mạng gốc.
        check(data.getInt() == p.nPoint.defg && data.get() == p.nPoint.critg, "Base defense and critical");
        check(data.getInt() == p.nPoint.tlGiap && data.getInt() == p.nPoint.tlPST
                && data.getInt() == p.nPoint.getRealTlNeDon() && data.getInt() == p.nPoint.tlHutHp
                && data.getInt() == p.nPoint.tlHutMp && data.getInt() == 0 && data.getInt() == 0, "Percentages");
        check((data.get() != 0) == p.nPoint.khangTDHS && (data.get() != 0) == p.nPoint.isKhongLanh
                && (data.get() != 0) == p.nPoint.wearingVoHinh && (data.get() != 0) == p.nPoint.teleport
                && !data.hasRemaining(), "Equipment flags");
    }

    private static void meteorQuest(MySession session, int planet) {
        Receiver p = new Receiver(session, planet);
        int cliff = 42 + planet;
        check(p.playerTask.taskMain.subTasks.get(1).mapId == cliff, "Cliff for planet " + planet);
        p.zone = new Map(cliff, "Vách núi", p.gender, (byte) 1, (byte) 0, (byte) 0,
                ConstMap.MAP_NORMAL, new int[14][40], new int[]{1}, 1, 10, List.of()).zones.get(0);
        check(p.zone.getItemMapsForPlayer(p).isEmpty(), "Hidden before spending");
        p.upgrade(planet, 1);
        checkPoints(p);
        check(p.nPoint.hpg == (planet == 0 ? 220 : 100) && p.nPoint.mpg == (planet == 1 ? 220 : 100)
                && p.nPoint.dameg == (planet == 2 ? 16 : 10), "Upgraded stat");
        check(p.nPoint.tiemNang == (planet == 2 ? 500 : 800), "Charged once");
        p.reply(1, Cmd_message.TASK_NEXT);
        check(TaskService.gI().getIdTask(p) == ConstTask.TASK_3_1, "Find the meteor");
        ByteBuffer drop = p.reply(2, 68);
        check(drop.getShort() == p.zone.getItemMapByTempId(78).itemMapId && drop.getShort() == 78
                && drop.getInt(8) == -1, "Reveal the existing quest item");
        p.nPoint.tiemNang = 100_000;
        p.upgrade(2, 10);
        checkPoints(p);
        check(p.replies.size() == 1 && TaskService.gI().getIdTask(p) == ConstTask.TASK_3_1, "No double advance");
        TaskService.gI().checkDoneTaskPickItem(p, p.zone.getItemMapByTempId(78));
        check(TaskService.gI().getIdTask(p) == ConstTask.TASK_3_2, "Report back");
    }

    private static void babyBackpack(MySession session) {
        Receiver p = new Receiver(session, 0);
        p.zone = new Map(21, "Nhà Gôhan", p.gender, (byte) 1, (byte) 0, (byte) 0,
                ConstMap.MAP_NORMAL, new int[14][40], new int[]{1}, 1, 10, List.of()).zones.get(0);
        p.zone.addPlayer(p);
        for (int i = 0; i < 11; i++) {
            p.inventory.itemsBody.add(new Item());
        }
        Item baby = new Item((short) ConstItem.DUA_BE);
        baby.template.type = 11;
        baby.template.part = 736;
        baby.quantity = 1;
        p.inventory.itemsBag.add(baby);
        InventoryService.gI().itemBagToBody(p, 0);
        check(p.inventory.itemsBody.get(8) == baby, "Baby equipped");
        p.replies.clear();
        Service.gI().sendFlagBag(p);
        check(p.reply(0, -64).get(4) == 28, "Baby backpack outside quest, no effect 224");
        p.playerTask.taskMain.index = 2;
        check(p.getFlagBag() == 28, "Baby during quest");
        TaskMain next = new TaskMain(Manager.TASKS.get(0));
        next.id = 4;
        Manager.TASKS.add(next);
        OngGohan npc = new OngGohan(21, 1, 0, 0, ConstNpc.ONG_GOHAN, 0);
        check(TaskService.gI().checkDoneTaskTalkNpc(p, npc), "Report to Gohan");
        check(!p.inventory.itemsBody.get(8).isNotNullItem() && p.getFlagBag() == -1, "Return equipped baby");

        Item backpack = new Item((short) 1);
        backpack.template.part = 32;
        p.inventory.itemsBody.set(8, backpack);
        Item inBag = new Item((short) ConstItem.DUA_BE);
        inBag.quantity = 1;
        p.inventory.itemsBag.set(0, inBag);
        p.playerTask.taskMain = TaskService.gI().getTaskMainById(p, 3);
        p.playerTask.taskMain.index = 2;
        check(p.getFlagBag() == 28, "Carry baby from bag during quest");
        check(TaskService.gI().checkDoneTaskTalkNpc(p, npc), "Return baby from bag");
        check(!p.inventory.itemsBag.get(0).isNotNullItem() && p.getFlagBag() == 32, "Restore other backpack");
    }

    private static void rejection(MySession session) {
        Receiver p = new Receiver(session, 0);
        p.upgrade(0, 10);
        p.reply(0, Cmd_message.DIALOG_MESSAGE);
        p.nPoint.mpg = p.nPoint.getHpMpLimit();
        p.upgrade(1, 1);
        p.reply(0, Cmd_message.DIALOG_MESSAGE);
        p.upgrade(2, 0);
        check(p.reply(0, -99).get() == -1, "Dismiss wait for invalid count");
        p.upgrade(5, 1);
        check(p.reply(0, -99).get() == -1, "Dismiss wait for invalid stat");
        p.replies.clear();
        Controller.gI().onMessage(session, new Message(Cmd_message.SUB_COMMAND, new byte[]{16, 0}));
        check(p.reply(0, -99).get() == -1, "Dismiss wait for truncated request");
        check(p.nPoint.tiemNang == 2000 && p.nPoint.hpg == 200 && p.nPoint.mpg == p.nPoint.getHpMpLimit()
                && TaskService.gI().getIdTask(p) == ConstTask.TASK_3_0, "Rejected upgrade changed state");
    }

    private static void otherStats(MySession session) {
        Receiver p = new Receiver(session, 0);
        p.nPoint.tiemNang = 5_000_000_000L;
        p.nPoint.defg = 325;
        Item equipment = new Item((short) 1);
        for (int id : new int[]{94, 95, 96, 97, 108, 116, 105}) {
            equipment.itemOptions.add(new Item.ItemOption(new ItemOptionTemplate(id, "", 0), id - 90));
        }
        p.inventory.itemsBody.add(equipment);
        p.upgrade(3, 1);
        check(p.nPoint.defg == 326 && p.nPoint.tiemNang == 4_967_000_000L, "Defense");
        checkPoints(p);
        p.upgrade(4, 1);
        check(p.nPoint.critg == 1 && p.nPoint.tiemNang == 4_917_000_000L, "Critical");
        checkPoints(p);
        session.version = 222;
        p.upgrade(2, 100);
        ByteBuffer legacy = p.reply(0, Cmd_message.ME_LOAD_POINT);
        check(legacy.remaining() == 54 && legacy.getShort(51) == 326 && legacy.get(53) == 1, "Legacy layout");
    }

    public static void main(String[] args) throws Exception {
        Manager.NCLASS.addAll(List.of(new NClass(), new NClass(), new NClass()));
        for (short i = 0; i <= 78; i++) {
            ItemTemplate item = new ItemTemplate();
            item.id = i;
            Manager.ITEM_TEMPLATES.add(item);
        }
        TaskMain task = new TaskMain();
        task.id = 3;
        task.name = "Sao băng";
        task.detail = "";
        for (short map : new short[]{-1, ConstTask.MAP_VACH_NUI, ConstTask.MAP_NHA}) {
            SubTaskMain step = new SubTaskMain();
            step.mapId = map;
            step.name = step.notify = "";
            step.maxCount = 1;
            task.subTasks.add(step);
        }
        Manager.TASKS.add(task);
        try (ServerSocket local = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
                Socket client = new Socket(local.getInetAddress(), local.getLocalPort());
                Socket socket = local.accept()) {
            MySession session = new MySession(socket);
            session.version = 248;
            for (int planet = 0; planet < 3; planet++) {
                meteorQuest(session, planet);
            }
            babyBackpack(session);
            rejection(session);
            otherStats(session);
        }
        System.out.println("PASS PotentialUpgradeTest");
    }
}
