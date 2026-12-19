package nro.models.services;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import nro.models.clan.Clan;
import nro.models.clan.ClanMember;
import nro.models.network.Message;
import nro.models.player.Player;
import nro.models.server.Manager;
import nro.models.skill.NClass;

/** Kiểm tra các lệnh bang hội và thông báo Chipi mà không kết nối DB. */
public final class ClanCooldownTest {
    private static final ClanService service = ClanService.gI();

    private static void check(boolean ok, String label) {
        if (!ok) {
            throw new AssertionError(label);
        }
    }

    private static class Receiver extends Player {
        String notice = "";

        @Override
        public void sendMessage(Message message) {
            if (message.command == -25) {
                try {
                    notice = new DataInputStream(new ByteArrayInputStream(message.getData())).readUTF();
                } catch (IOException e) {
                    throw new AssertionError(e);
                }
            }
        }

        void checkWait() {
            check(notice.contains("30 phút") && clan == null, "Expected Chipi cooldown, got " + notice);
            notice = "";
        }
    }

    private static Receiver member(Clan clan, int id, byte role) {
        Receiver p = new Receiver();
        p.id = id;
        p.clan = clan;
        ClanMember cm = new ClanMember();
        cm.id = id;
        cm.role = role;
        clan.addClanMember(cm);
        p.clanMember = cm;
        clan.addMemberOnline(p);
        return p;
    }

    public static void main(String[] args) {
        Manager.NCLASS.add(new NClass());
        long until = 1_800_000;
        check(ClanService.CLAN_WAIT_MS == until, "30 minutes");
        check(ClanService.remainingWait(until, 0).equals("30 phút"), "Start");
        check(ClanService.remainingWait(until, 1000).equals("29 phút 59 giây"), "Countdown");
        check(ClanService.remainingWait(until, until - 1).equals("1 giây"), "Last millisecond");
        check(ClanService.remainingWait(until, until).isEmpty(), "Exactly 30 minutes");
        Clan clan = new Clan() {
            @Override public boolean dissolve(long joinAfter) { return true; }
        };
        clan.id = 7;
        Manager.CLANS.add(clan);
        Receiver owner = member(clan, 1, Clan.LEADER);
        Receiver p = member(clan, 2, Clan.MEMBER);
        service.leaveClan(owner);
        service.dissolveClan(p);
        check(owner.clanJoinAfter == 0 && p.clanJoinAfter == 0 && p.clan == clan, "Rejected actions");
        long before = System.currentTimeMillis();
        service.dissolveClan(owner);
        owner.checkWait();
        p.checkWait();
        long deadline = p.clanJoinAfter;
        check(deadline == owner.clanJoinAfter && deadline >= before + until
                && deadline <= System.currentTimeMillis() + until, "Shared deadline");
        check(!Manager.CLANS.contains(clan) && p.clanMember == null, "Clan removed");
        service.getClan(p, new Message((byte) -46, new byte[]{1}));
        p.checkWait();
        service.getClan(p, new Message((byte) -46, new byte[]{2, 0, 0, 1, 'A'}));
        p.checkWait();
        for (byte id : new byte[]{7, 8}) {
            service.clanMessage(p, new Message((byte) -51, new byte[]{2, 0, 0, 0, id}));
            p.checkWait();
            service.clanInvite(p, new Message((byte) -57, new byte[]{1, 0, 0, 0, id}));
            p.checkWait();
        }
        check(p.clanJoinAfter == deadline, "Attempts must not extend cooldown");
        Clan available = new Clan();
        available.id = 7;
        Manager.CLANS.add(available);
        p.clanJoinAfter = System.currentTimeMillis();
        service.clanMessage(p, new Message((byte) -51, new byte[]{2, 0, 0, 0, 7}));
        check(available.getCurrClanMessages().size() == 1, "Can apply to previous clan after expiry");
        System.out.println("PASS ClanCooldownTest");
    }
}
