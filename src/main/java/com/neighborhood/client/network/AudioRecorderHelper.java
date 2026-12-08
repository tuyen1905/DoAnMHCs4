package com.neighborhood.client.network;

import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Base64;

public class AudioRecorderHelper {
    private TargetDataLine microphone;
    private ByteArrayOutputStream audioBuffer;
    private volatile boolean recording = false;

    private static AudioFormat getAudioFormat() {
        return new AudioFormat(16000.0f, 16, 1, true, false);
    }

    public void startRecording() throws LineUnavailableException {
        AudioFormat format = getAudioFormat();
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
        microphone = (TargetDataLine) AudioSystem.getLine(info);
        microphone.open(format);
        microphone.start();

        audioBuffer = new ByteArrayOutputStream();
        recording = true;

        Thread captureThread = new Thread(() -> {
            byte[] buffer = new byte[1024];
            while (recording) {
                int bytesRead = microphone.read(buffer, 0, buffer.length);
                if (bytesRead > 0) {
                    audioBuffer.write(buffer, 0, bytesRead);
                }
            }
        });
        captureThread.setDaemon(true);
        captureThread.start();
    }

    public String stopAndEncodeBase64() {
        recording = false;
        if (microphone != null) {
            microphone.stop();
            microphone.close();
        }
        if (audioBuffer == null || audioBuffer.size() == 0) {
            return "";
        }
        byte[] pcmBytes = audioBuffer.toByteArray();
        return Base64.getEncoder().encodeToString(pcmBytes);
    }

    public static void playBase64Audio(String base64) {
        if (base64 == null || base64.isEmpty()) return;
        try {
            byte[] pcmBytes = Base64.getDecoder().decode(base64);
            AudioFormat format = getAudioFormat();
            try (ByteArrayInputStream bais = new ByteArrayInputStream(pcmBytes);
                 AudioInputStream ais = new AudioInputStream(bais, format, pcmBytes.length / format.getFrameSize())) {

                DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
                try (SourceDataLine speaker = (SourceDataLine) AudioSystem.getLine(info)) {
                    speaker.open(format);
                    speaker.start();

                    byte[] buffer = new byte[1024];
                    int bytesRead;
                    while ((bytesRead = ais.read(buffer, 0, buffer.length)) != -1) {
                        speaker.write(buffer, 0, bytesRead);
                    }
                    speaker.drain();
                    speaker.stop();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}