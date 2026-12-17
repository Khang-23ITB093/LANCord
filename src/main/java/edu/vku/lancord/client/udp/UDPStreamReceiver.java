package edu.vku.lancord.client.udp;

import edu.vku.lancord.common.protocol.MediaCipher;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.MulticastSocket;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.security.GeneralSecurityException;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class UDPStreamReceiver {
    private static final int BUFFER_SIZE       = 2048;
    private static final int RECEIVE_BUFFER_BYTES = 2 * 1024 * 1024;
    private static final int STALE_TIMEOUT_MS  = 2000;

    private final MulticastSocket socket;
    private final InetAddress group;
    private final int port;
    private final ConcurrentHashMap<String, FragmentBuffer> fragmentMap = new ConcurrentHashMap<>();
    private final ScheduledExecutorService staleCleanup;
    private volatile boolean running = false;
    private volatile byte localSenderId = 0;
    private volatile long lastRemotePacketAtMs = 0L;
    private Thread receiveThread;
    private NetworkInterface netIf;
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
        try {
            this.socket.setReceiveBufferSize(RECEIVE_BUFFER_BYTES);
        } catch (SocketException e) {
            System.err.println("[UDPStreamReceiver] Không đặt được SO_RCVBUF: " + e.getMessage());
        }
        if (localInterface != null) {
            this.netIf = NetworkInterface.getByInetAddress(localInterface);
            if (this.netIf != null) {
                this.socket.setNetworkInterface(this.netIf);
                this.socket.joinGroup(new InetSocketAddress(group, port), this.netIf);
            } else {
                this.socket.setInterface(localInterface);
                this.socket.joinGroup(group);
            }
        } else {
            this.socket.joinGroup(group);
        }

        this.staleCleanup = Executors.newSingleThreadScheduledExecutor();
    }

    public void setLocalSenderId(byte senderId) {
        this.localSenderId = senderId;
    }

    public long getLastRemotePacketAtMs() {
        return lastRemotePacketAtMs;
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
                pkt.setLength(buf.length);
                socket.receive(pkt);
                processPacket(pkt);
            } catch (IOException e) {
                if (running) {
                    System.err.println("UDP receive packet error: " + e.getMessage());
                }
            } catch (RuntimeException e) {
                if (running) {
                    System.err.println("UDP packet decode error: " + e.getMessage());
                }
            }
        }
    }

    private void processPacket(DatagramPacket pkt) {
        int pktLen = pkt.getLength();
        if (pktLen < UDPHeader.HEADER_SIZE) return; // malformed
        byte[] data = pkt.getData();

        UDPHeader.ParsedHeader h = UDPHeader.decode(data);
        int payloadStart = UDPHeader.HEADER_SIZE;
        int payloadLen   = Short.toUnsignedInt(h.payloadLen);
        int totalFrags   = Short.toUnsignedInt(h.totalFrags);
        int idx          = Short.toUnsignedInt(h.fragIndex);
        if (payloadLen <= 0 || payloadStart + payloadLen > pktLen
                || totalFrags <= 0 || idx < 0 || idx >= totalFrags) {
            return;
        }
        if (localSenderId == 0 || h.senderId != localSenderId) {
            lastRemotePacketAtMs = System.currentTimeMillis();
        }

        byte[] payload = new byte[payloadLen];
        System.arraycopy(data, payloadStart, payload, 0, payloadLen);

        String key = h.senderId + ":" + Short.toUnsignedInt(h.seqId);

        if (totalFrags == 1) {
            // No fragmentation - dispatch immediately
            dispatchDecrypted(h.senderId, h.mediaType, payload);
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

    private void dispatchDecrypted(byte senderId, byte mediaType, byte[] rawPayload) {
        byte[] plain = rawPayload;
        if (mediaKey != null) {
            try {
                plain = MediaCipher.decrypt(rawPayload, mediaKey);
            } catch (GeneralSecurityException e) {
                int n = decryptFailures.incrementAndGet();
                if (n == 1 || n % 50 == 0) {
                    System.err.println("[UDPStreamReceiver] Gói giải mã AES-GCM thất bại #" + n + ": " + e.getMessage());
                }
                return;
            }
        }
        dispatcher.onMedia(senderId, mediaType, plain);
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
