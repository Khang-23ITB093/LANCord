package edu.vku.lancord.client.udp;

import edu.vku.lancord.common.protocol.MediaCipher;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.MulticastSocket;
import java.security.GeneralSecurityException;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class UDPStreamReceiver {
    private static final int BUFFER_SIZE     = 1412; // 1400 + 12 header
    private static final int STALE_TIMEOUT_MS = 2000;

    private final MulticastSocket socket;
    private final InetAddress group;
    private final int port;
    private final ConcurrentHashMap<String, FragmentBuffer> fragmentMap = new ConcurrentHashMap<>();
    private final ScheduledExecutorService staleCleanup;
    private volatile boolean running = false;
    private Thread receiveThread;
    private java.net.NetworkInterface netIf;
    private final SecretKey mediaKey;
    private final AtomicInteger decryptFailures = new AtomicInteger(0);

    private MediaDispatcher dispatcher;

    public UDPStreamReceiver(String multicastIp, int port, MediaDispatcher dispatcher, InetAddress localInterface) throws IOException {
        this(multicastIp, port, dispatcher, localInterface, null);
    }

    public UDPStreamReceiver(String multicastIp, int port, MediaDispatcher dispatcher,
                             InetAddress localInterface, String mediaKeyBase64) throws IOException {
        this.group      = InetAddress.getByName(multicastIp);
        this.port       = port;
        this.dispatcher = dispatcher;
        this.mediaKey   = MediaCipher.decodeKey(mediaKeyBase64);
        this.socket     = new MulticastSocket(port);
        this.socket.setReuseAddress(true);
        if (localInterface != null) {
            this.socket.setInterface(localInterface);
            this.netIf = java.net.NetworkInterface.getByInetAddress(localInterface);
        }
        
        if (this.netIf != null) {
            this.socket.joinGroup(new java.net.InetSocketAddress(group, port), this.netIf);
        } else {
            this.socket.joinGroup(group);
        }
        
        this.staleCleanup = Executors.newSingleThreadScheduledExecutor();
    }

    public void start() {
        running = true;
        receiveThread = new Thread(this::receiveLoop, "UDP-Receive-Thread");
        receiveThread.setDaemon(true);
        receiveThread.start();
        staleCleanup.scheduleAtFixedRate(this::cleanStaleBuffers, 500, 500, TimeUnit.MILLISECONDS);
    }

    private void receiveLoop() {
        byte[] buf = new byte[BUFFER_SIZE];
        DatagramPacket pkt = new DatagramPacket(buf, buf.length);
        while (running) {
            try {
                socket.receive(pkt);
                processPacket(pkt);
            } catch (IOException e) {
                if (running) {
                    System.err.println("UDP receive packet error: " + e.getMessage());
                }
            }
        }
    }

    private void processPacket(DatagramPacket pkt) {
        byte[] data = pkt.getData();
        if (pkt.getLength() < UDPHeader.HEADER_SIZE) return; // malformed

        UDPHeader.ParsedHeader h = UDPHeader.decode(data);
        int payloadStart = UDPHeader.HEADER_SIZE;
        int payloadLen   = Short.toUnsignedInt(h.payloadLen);
        if (payloadLen > pkt.getLength() - payloadStart) {
            return;
        }

        byte[] payload = new byte[payloadLen];
        System.arraycopy(data, payloadStart, payload, 0, payloadLen);

        String key = h.senderId + ":" + Short.toUnsignedInt(h.seqId);

        if (h.totalFrags == 1) {
            // No fragmentation - dispatch immediately
            dispatchDecrypted(h.senderId, h.mediaType, payload);
            return;
        }

        int totalFrags = Short.toUnsignedInt(h.totalFrags);
        int idx = Short.toUnsignedInt(h.fragIndex);
        if (totalFrags == 0 || idx >= totalFrags) {
            return;
        }

        FragmentBuffer buf = fragmentMap.computeIfAbsent(key, k -> new FragmentBuffer(h));
        synchronized (buf) {
            if (idx >= buf.fragments.length) {
                return;
            }
            if (buf.fragments[idx] == null) {
                buf.fragments[idx] = payload;
                buf.receivedCount++;
            }
            if (buf.receivedCount == Short.toUnsignedInt(buf.totalFrags)) {
                // All fragments received - reassemble
                int totalSize = 0;
                for (byte[] frag : buf.fragments) totalSize += frag.length;
                byte[] full = new byte[totalSize];
                int offset = 0;
                for (byte[] frag : buf.fragments) {
                    System.arraycopy(frag, 0, full, offset, frag.length);
                    offset += frag.length;
                }
                fragmentMap.remove(key);
                dispatchDecrypted(h.senderId, h.mediaType, full);
            }
        }
    }

    private void dispatchDecrypted(byte senderId, byte mediaType, byte[] raw) {
        byte[] plaintext = raw;
        if (mediaKey != null) {
            try {
                plaintext = MediaCipher.decrypt(raw, mediaKey);
            } catch (GeneralSecurityException e) {
                int fails = decryptFailures.incrementAndGet();
                if (fails <= 3 || fails % 100 == 0) {
                    System.err.println("[UDP] Dropped invalid/unauthenticated media frame ("
                            + fails + "): " + e.getMessage());
                }
                return;
            }
        }
        dispatcher.onMedia(senderId, mediaType, plaintext);
    }

    private void cleanStaleBuffers() {
        long now = System.currentTimeMillis();
        fragmentMap.entrySet().removeIf(e -> now - e.getValue().createdAt > STALE_TIMEOUT_MS);
    }

    public void stop() {
        running = false;
        try {
            if (this.netIf != null) {
                socket.leaveGroup(new java.net.InetSocketAddress(group, port), this.netIf);
            } else {
                socket.leaveGroup(group);
            }
        } catch (IOException e) {
            System.err.println("Notice: could not leave multicast group cleanly on stop: " + e.getMessage());
        }
        socket.close();
        staleCleanup.shutdown();
    }
}
