package edu.vku.lancord.client.udp;

import edu.vku.lancord.common.protocol.MediaCipher;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.MulticastSocket;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;

public class UDPStreamSender {
    private static final int MAX_PAYLOAD = 1388; // 1400 - 12 (header)
    private static final int SEND_BUFFER_BYTES = 1024 * 1024;
    private static final long PACE_NANOS = 250_000L;

    private final MulticastSocket socket;
    private final InetAddress group;
    private final int port;
    private final InetAddress localInterface;
    private final SecretKey mediaKey;
    private volatile byte senderId;
    private volatile List<InetAddress> unicastPeers = List.of();
    private volatile boolean useUnicastFallback = false;
    private final AtomicInteger seqIdCounter = new AtomicInteger(0);

    public UDPStreamSender(String multicastIp, int port, byte senderId, InetAddress localInterface) throws IOException {
        this(multicastIp, port, senderId, localInterface, null);
    }

    public UDPStreamSender(String multicastIp, int port, byte senderId,
                           InetAddress localInterface, String mediaKeyBase64) throws IOException {
        this.group    = InetAddress.getByName(multicastIp);
        this.port     = port;
        this.senderId = senderId;
        this.localInterface = localInterface;
        this.mediaKey = MediaCipher.decodeKey(mediaKeyBase64);
        this.socket   = new MulticastSocket();
        try {
            this.socket.setSendBufferSize(SEND_BUFFER_BYTES);
        } catch (SocketException e) {
            System.err.println("[UDPStreamSender] Không đặt được SO_SNDBUF: " + e.getMessage());
        }
        if (localInterface != null) {
            NetworkInterface ni = NetworkInterface.getByInetAddress(localInterface);
            if (ni != null) {
                this.socket.setNetworkInterface(ni);
            } else {
                this.socket.setInterface(localInterface);
            }
        }
        this.socket.setTimeToLive(32); // limit to LAN; increase for WAN
    }

    public void setUnicastPeers(List<String> peerIps) {
        if (peerIps == null || peerIps.isEmpty()) {
            this.unicastPeers = List.of();
            return;
        }
        List<InetAddress> resolved = new ArrayList<>();
        for (String raw : peerIps) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            try {
                InetAddress addr = InetAddress.getByName(raw.trim());
                if (addr.isLoopbackAddress()) {
                    continue;
                }
                if (localInterface != null && localInterface.equals(addr)) {
                    continue;
                }
                if (!resolved.contains(addr)) {
                    resolved.add(addr);
                }
            } catch (IOException e) {
                System.err.println("[UDPStreamSender] Địa chỉ peer không hợp lệ '" + raw + "': " + e.getMessage());
            }
        }
        this.unicastPeers = List.copyOf(resolved);
    }

    public void setUseUnicastFallback(boolean enabled) {
        this.useUnicastFallback = enabled;
    }

    public boolean isUseUnicastFallback() {
        return useUnicastFallback;
    }

    public boolean hasUnicastPeers() {
        return !unicastPeers.isEmpty();
    }

    public String getIp() {
        return this.group.getHostAddress();
    }

    public byte getSenderId() {
        return this.senderId;
    }

    public void setSenderId(byte senderId) {
        this.senderId = senderId;
    }

    public void sendAudio(byte[] pcmData) throws IOException {
        sendFragmented(UDPHeader.MEDIA_AUDIO, pcmData, false);
    }

    public void sendWebcam(byte[] jpegData, boolean isKeyframe) throws IOException {
        sendFragmented(UDPHeader.MEDIA_WEBCAM, jpegData, isKeyframe);
    }

    public void sendScreen(byte[] jpegData, boolean isKeyframe) throws IOException {
        sendFragmented(UDPHeader.MEDIA_SCREEN, jpegData, isKeyframe);
    }

    private void sendFragmented(byte mediaType, byte[] data, boolean isKeyframe) throws IOException {
        if (senderId == 0 || data == null || data.length == 0) {
            // Cannot send if we haven't been assigned a senderId by the server
            return;
        }
        byte[] payloadBytes = data;
        if (mediaKey != null) {
            try {
                payloadBytes = MediaCipher.encrypt(data, mediaKey);
            } catch (GeneralSecurityException e) {
                throw new IOException("UDP media encryption failed: " + e.getMessage(), e);
            }
        }
        int totalFrags = (int) Math.ceil((double) payloadBytes.length / MAX_PAYLOAD);
        short seqId    = (short) (seqIdCounter.getAndIncrement() & 0xFFFF);
        List<InetAddress> targets = useUnicastFallback ? unicastPeers : List.of();
        boolean unicast = !targets.isEmpty();

        for (int i = 0; i < totalFrags; i++) {
            int offset = i * MAX_PAYLOAD;
            int len    = Math.min(MAX_PAYLOAD, payloadBytes.length - offset);

            byte flags = UDPHeader.FLAG_IS_FRAGMENT;
            if (i == totalFrags - 1) flags |= UDPHeader.FLAG_IS_LAST_FRAGMENT;
            if (isKeyframe)          flags |= UDPHeader.FLAG_IS_KEYFRAME;

            byte[] header  = UDPHeader.encode(mediaType, flags, seqId,
                                              (short) i, (short) totalFrags,
                                              (short) len, senderId);
            byte[] packet  = new byte[UDPHeader.HEADER_SIZE + len];
            System.arraycopy(header, 0, packet, 0, UDPHeader.HEADER_SIZE);
            System.arraycopy(payloadBytes, offset, packet, UDPHeader.HEADER_SIZE, len);

            if (unicast) {
                for (InetAddress peer : targets) {
                    socket.send(new DatagramPacket(packet, packet.length, peer, port));
                }
            } else {
                socket.send(new DatagramPacket(packet, packet.length, group, port));
            }
            if (totalFrags > 8 && (i & 7) == 7) {
                LockSupport.parkNanos(PACE_NANOS);
            }
        }
    }

    public void close() {
        socket.close();
    }
}
