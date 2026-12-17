package edu.vku.lancord.client.network;

import edu.vku.lancord.common.protocol.JsonUtil;
import edu.vku.lancord.common.protocol.Message;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.function.Consumer;

public class TCPConnection {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private Consumer<Message> onMessageReceived;
    private Consumer<String> onDisconnected;

    public void connect(String host, int port) throws IOException {
        socket = new Socket(host, port);
        // UTF-8 tường minh: Java 17 dùng charset mặc định của OS nếu không khai báo.
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), JsonUtil.CHARSET));
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), JsonUtil.CHARSET), true);

        Thread listenThread = new Thread(this::listen, "TCP-Listen");
        listenThread.setDaemon(true);
        listenThread.start();
    }

    /**
     * Như {@link #connect(String, int)} nhưng có timeout — UI không được treo khi server
     * không phản hồi (IP sai, firewall, server chưa bật).
     */
    public void connect(String host, int port, int timeoutMs) throws IOException {
        socket = new Socket();
        socket.connect(new java.net.InetSocketAddress(host, port), timeoutMs);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), JsonUtil.CHARSET));
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), JsonUtil.CHARSET), true);

        Thread listenThread = new Thread(this::listen, "TCP-Listen");
        listenThread.setDaemon(true);
        listenThread.start();
    }

    public void setOnMessageReceived(Consumer<Message> callback) {
        this.onMessageReceived = callback;
    }

    /** Gọi khi mất kết nối tới server, để UI báo cho người dùng thay vì im lặng. */
    public void setOnDisconnected(Consumer<String> callback) {
        this.onDisconnected = callback;
    }

    /**
     * Gửi 1 message. synchronized vì FX thread và thread upload có thể cùng ghi —
     * không đồng bộ thì 2 dòng JSON sẽ đan vào nhau và hỏng protocol.
     */
    public synchronized void sendMessage(Message message) {
        try {
            if (out == null) {
                throw new IOException("chưa kết nối tới server");
            }
            out.println(JsonUtil.serialize(message));
            if (out.checkError()) {
                throw new IOException("socket đã đóng khi ghi");
            }
        } catch (Exception e) {
            System.err.println("[TCP] Gửi thất bại: " + e.getMessage());
        }
    }

    private void listen() {
        String reason = "Mất kết nối tới server";
        try {
            String line;
            while ((line = in.readLine()) != null) {
                Message msg = JsonUtil.deserialize(line);
                if (msg.getType() == null) {
                    // Frame lạ (enum không tồn tại ở bản build này) — bỏ qua, không giết phiên.
                    continue;
                }
                if (onMessageReceived != null) {
                    onMessageReceived.accept(msg);
                }
            }
        } catch (IOException e) {
            reason = "Mất kết nối tới server: " + e.getMessage();
            System.err.println("[TCP] " + reason);
        } catch (Exception e) {
            reason = "Dữ liệu từ server không đọc được: " + e.getMessage();
            System.err.println("[TCP] " + reason);
        } finally {
            close();
            if (onDisconnected != null) {
                onDisconnected.accept(reason);
            }
        }
    }

    public synchronized void close() {
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            System.err.println("[TCP] Lỗi khi đóng socket: " + e.getMessage());
        }
    }

    public boolean isConnected() {
        return socket != null && !socket.isClosed();
    }

    public java.net.InetAddress getLocalAddress() {
        if (socket == null) return null;
        java.net.InetAddress addr = socket.getLocalAddress();
        if (addr != null && addr.isLoopbackAddress()) {
            try {
                java.net.InetAddress fallback = null;
                java.util.Enumeration<java.net.NetworkInterface> interfaces = java.net.NetworkInterface.getNetworkInterfaces();
                while (interfaces.hasMoreElements()) {
                    java.net.NetworkInterface ni = interfaces.nextElement();
                    if (ni.isLoopback() || !ni.isUp() || ni.isVirtual()) continue;
                    String name = (ni.getName() + " " + ni.getDisplayName()).toLowerCase(java.util.Locale.ROOT);
                    if (name.contains("virtualbox") || name.contains("host-only") || name.contains("vbox")
                            || name.contains("vmware") || name.contains("vmnet") || name.contains("wsl")
                            || name.contains("docker") || name.contains("hyper-v")
                            || name.contains("vethernet") || name.contains("veth") || name.contains("tailscale")
                            || name.contains("radmin") || name.contains("hamachi")
                            || name.contains("zerotier") || name.contains("npcap")
                            || name.contains("bluetooth") || name.contains("wi-fi direct")
                            || name.contains("loopback") || name.contains("tap") || name.contains("tun")) {
                        continue;
                    }
                    java.util.Enumeration<java.net.InetAddress> addresses = ni.getInetAddresses();
                    while (addresses.hasMoreElements()) {
                        java.net.InetAddress ia = addresses.nextElement();
                        if (ia instanceof java.net.Inet4Address && !ia.isLinkLocalAddress()) {
                            if (ia.isSiteLocalAddress()) {
                                return ia;
                            }
                            if (fallback == null) {
                                fallback = ia;
                            }
                        }
                    }
                }
                if (fallback != null) {
                    return fallback;
                }
            } catch (java.net.SocketException e) {
                System.err.println("[TCP] Không đọc được danh sách NIC: " + e.getMessage());
            }
        }
        return addr;
    }
}
