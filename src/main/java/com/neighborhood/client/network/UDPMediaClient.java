package com.neighborhood.client.network;

import com.github.sarxos.webcam.Webcam;
import javax.imageio.ImageIO;
import javax.sound.sampled.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.function.BiConsumer;

public class UDPMediaClient {
    private static final byte TYPE_AUDIO = 0x01;
    private static final byte TYPE_VIDEO = 0x02;

    private final String username;
    private final InetAddress serverAddress;
    private final int serverUdpPort;

    private DatagramSocket udpSocket;
    private Webcam webcam;
    private TargetDataLine micLine;
    private SourceDataLine speakerLine;

    private volatile boolean running = false;
    private volatile boolean micEnabled = true;
    private volatile boolean camEnabled = true;

    private final BiConsumer<String, BufferedImage> onVideoFrameReceived;

    public UDPMediaClient(String username, String serverIp, int serverUdpPort,
                          BiConsumer<String, BufferedImage> onVideoFrameReceived) throws Exception {
        this.username = username;
        this.serverAddress = InetAddress.getByName(serverIp);
        this.serverUdpPort = serverUdpPort;
        this.onVideoFrameReceived = onVideoFrameReceived;
        this.udpSocket = new DatagramSocket();
    }

    public void setMicEnabled(boolean enabled) { this.micEnabled = enabled; }
    public void setCamEnabled(boolean enabled) { this.camEnabled = enabled; }

    public void start() {
        running = true;
        startReceiverThread();
        startAudioSenderThread();
        startVideoSenderThread();
    }

    private byte[] buildHeader(byte type) {
        byte[] header = new byte[17];
        header[0] = type;
        byte[] nameBytes = username.getBytes(StandardCharsets.UTF_8);
        System.arraycopy(nameBytes, 0, header, 1, Math.min(nameBytes.length, 16));
        return header;
    }

    private void sendMediaPacket(byte type, byte[] payload) {
        try {
            byte[] header = buildHeader(type);
            byte[] packetData = new byte[header.length + payload.length];
            System.arraycopy(header, 0, packetData, 0, header.length);
            System.arraycopy(payload, 0, packetData, header.length, payload.length);

            if (packetData.length <= 65000) {
                DatagramPacket packet = new DatagramPacket(packetData, packetData.length, serverAddress, serverUdpPort);
                udpSocket.send(packet);
            }
        } catch (Exception ignored) {}
    }

    private void startAudioSenderThread() {
        Thread t = new Thread(() -> {
            try {
                AudioFormat format = new AudioFormat(16000.0f, 16, 1, true, false);
                micLine = AudioSystem.getTargetDataLine(format);
                micLine.open(format);
                micLine.start();

                byte[] buf = new byte[1024];
                while (running) {
                    int n = micLine.read(buf, 0, buf.length);
                    if (n > 0 && micEnabled) {
                        sendMediaPacket(TYPE_AUDIO, Arrays.copyOf(buf, n));
                    }
                }
            } catch (Exception e) {
                System.err.println("Không tìm thấy Micro: " + e.getMessage());
            }
        });
        t.setDaemon(true);
        t.start();
    }

    private void startVideoSenderThread() {
        Thread t = new Thread(() -> {
            try {
                webcam = Webcam.getDefault();
                if (webcam != null) {
                    webcam.setViewSize(new Dimension(320, 240));
                    webcam.open();
                }
                while (running) {
                    if (webcam != null && webcam.isOpen() && camEnabled) {
                        BufferedImage img = webcam.getImage();
                        if (img != null) {
                            // Hiển thị khung hình của chính mình lên UI
                            if (onVideoFrameReceived != null) {
                                onVideoFrameReceived.accept(username + " (Bạn)", img);
                            }
                            ByteArrayOutputStream baos = new ByteArrayOutputStream();
                            ImageIO.write(img, "jpg", baos);
                            sendMediaPacket(TYPE_VIDEO, baos.toByteArray());
                        }
                    }
                    Thread.sleep(65); // ~15 FPS đảm bảo mượt và nhẹ băng thông UDP
                }
            } catch (Exception e) {
                System.err.println("Không tìm thấy Webcam: " + e.getMessage());
            }
        });
        t.setDaemon(true);
        t.start();
    }

    private void startReceiverThread() {
        Thread t = new Thread(() -> {
            try {
                AudioFormat format = new AudioFormat(16000.0f, 16, 1, true, false);
                speakerLine = AudioSystem.getSourceDataLine(format);
                speakerLine.open(format);
                speakerLine.start();

                byte[] buffer = new byte[65507];
                while (running) {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    udpSocket.receive(packet);
                    int len = packet.getLength();
                    if (len < 17) continue;

                    byte type = packet.getData()[0];
                    String sender = new String(packet.getData(), 1, 16, StandardCharsets.UTF_8).trim();
                    byte[] payload = Arrays.copyOfRange(packet.getData(), 17, len);

                    if (type == TYPE_AUDIO && speakerLine != null) {
                        speakerLine.write(payload, 0, payload.length);
                    } else if (type == TYPE_VIDEO && onVideoFrameReceived != null) {
                        BufferedImage frame = ImageIO.read(new ByteArrayInputStream(payload));
                        if (frame != null) {
                            onVideoFrameReceived.accept(sender, frame);
                        }
                    }
                }
            } catch (Exception ignored) {}
        });
        t.setDaemon(true);
        t.start();
    }

    public void stop() {
        running = false;
        try {
            if (webcam != null && webcam.isOpen()) webcam.close();
            if (micLine != null) { micLine.stop(); micLine.close(); }
            if (speakerLine != null) { speakerLine.stop(); speakerLine.close(); }
            if (udpSocket != null && !udpSocket.isClosed()) udpSocket.close();
        } catch (Exception ignored) {}
    }
}