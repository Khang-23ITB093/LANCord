package edu.vku.lancord.server.core;

import edu.vku.lancord.common.model.RoomParticipant;
import edu.vku.lancord.common.model.RoomState;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Pure server-side logic & security invariant checks (no client imports).
 */
public class ServerLogicSelfCheck {

    private static final AtomicInteger failures = new AtomicInteger(0);

    public static void main(String[] args) {
        testFilenameSanitization();
        testServerManagerInvariants();
        testResolvePeerLanIp();
        System.out.println("== ServerLogicSelfCheck failures: " + failures.get() + " ==");
        System.exit(failures.get() == 0 ? 0 : 1);
    }

    private static void check(String name, boolean cond) {
        if (!cond) {
            System.err.println("FAIL [" + name + "]");
            failures.incrementAndGet();
        } else {
            System.out.println("PASS [" + name + "]");
        }
    }

    private static void testFilenameSanitization() {
        check("sanitize unix traversal", "passwd".equals(ClientHandler.sanitizeFilename("../../etc/passwd")));
        check("sanitize windows traversal", "secret.txt".equals(ClientHandler.sanitizeFilename("..\\..\\secret.txt")));
        check("sanitize dotdot rejected", "".equals(ClientHandler.sanitizeFilename("..")));
        check("sanitize trailing dotdot rejected", "".equals(ClientHandler.sanitizeFilename("dir/..")));
        check("sanitize blank rejected", "".equals(ClientHandler.sanitizeFilename("   ")));
        check("sanitize valid filename", "report-2026_final.pdf".equals(ClientHandler.sanitizeFilename("report-2026_final.pdf")));
    }

    private static void testServerManagerInvariants() {
        ServerManager.resetForRestart();

        RoomParticipant p1 = new RoomParticipant(101, "u1", "U1", 0, false, false, false);
        RoomParticipant p2 = new RoomParticipant(102, "u2", "U2", 0, false, false, false);
        RoomParticipant p3 = new RoomParticipant(103, "u3", "U3", 0, false, false, false);

        RoomState s1 = ServerManager.joinRoom(55, 10, p1);
        RoomState s2 = ServerManager.joinRoom(55, 10, p2);
        int id2 = p2.getSenderId();
        ServerManager.leaveRoom(55, 101);
        RoomState s3 = ServerManager.joinRoom(55, 10, p3);
        check("senderId no collision after leave+join", p3.getSenderId() != id2 && p3.getSenderId() > 0);
        check("joinRoom returns defensive snapshot", s1.getParticipants().size() == 1 && s2.getParticipants().size() == 2 && s3.getParticipants().size() == 2);

        RoomState hijack = ServerManager.updateParticipantMedia(55, 999, true, true, true);
        check("non-participant rejected in updateParticipantMedia", hijack == null);
        RoomState validMedia = ServerManager.updateParticipantMedia(55, 102, true, false, true);
        check("participant can update media & sharing", validMedia != null && validMedia.getSharingUserId() == 102);

        check("cannot accept unrequested DM call", !ServerManager.consumePendingDmCall(1, 2, true));
        ServerManager.registerPendingDmCall(1, 2);
        check("pending DM call accepted once", ServerManager.consumePendingDmCall(1, 2, true));
        check("pending DM call cannot be replayed", !ServerManager.consumePendingDmCall(1, 2, true));
        check("active DM call tracked", ServerManager.isActiveDmCall(1, 2));
        check("DM namespace symmetric", "DM:1_2".equals(ServerManager.dmNamespaceKey(2, 1)));
        ServerManager.endActiveDmCall(1, 2);
        check("ended DM call cleared", !ServerManager.isActiveDmCall(1, 2));

        // Caller cancel outgoing DM call (actor == caller)
        ServerManager.registerPendingDmCall(1, 2);
        check("caller can cancel pending DM call", ServerManager.consumePendingDmCallForReject(1, 2));
        check("cancelled DM call cannot be accepted afterwards", !ServerManager.consumePendingDmCall(1, 2, true));

        ServerManager.resetForRestart();
    }

    private static void testResolvePeerLanIp() {
        try (ServerSocket ss = new ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"));
             Socket c1 = new Socket("127.0.0.1", ss.getLocalPort());
             Socket s1 = ss.accept();
             Socket c2 = new Socket("127.0.0.1", ss.getLocalPort());
             Socket s2 = ss.accept()) {
            ClientHandler lanPeer = new ClientHandler(s1) {
                @Override public String getRemoteAddress() { return "10.205.185.99"; }
                @Override public String getLocalAddress() { return "10.205.185.42"; }
            };
            ClientHandler localPeer = new ClientHandler(s2) {
                @Override public String getRemoteAddress() { return "127.0.0.1"; }
                @Override public String getLocalAddress() { return "127.0.0.1"; }
            };
            ClientHandler lanRecipient = new ClientHandler(s1) {
                @Override public String getRemoteAddress() { return "10.205.185.99"; }
                @Override public String getLocalAddress() { return "10.205.185.42"; }
            };

            check("resolvePeerLanIp keeps remote LAN IP",
                    "10.205.185.99".equals(ClientHandler.resolvePeerLanIp(lanPeer, localPeer)));
            check("resolvePeerLanIp substitutes server LAN IP for loopback peer",
                    "10.205.185.42".equals(ClientHandler.resolvePeerLanIp(localPeer, lanRecipient)));
            check("resolvePeerLanIp returns null when both peers loopback",
                    ClientHandler.resolvePeerLanIp(localPeer, localPeer) == null);
        } catch (Exception e) {
            System.err.println("FAIL [resolvePeerLanIp exception]: " + e.getMessage());
            failures.incrementAndGet();
        }
    }
}
