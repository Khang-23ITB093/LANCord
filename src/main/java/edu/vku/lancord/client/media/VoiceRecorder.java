package edu.vku.lancord.client.media;

import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.function.Consumer;

/**
 * Voice note recorder using Java Sound TargetDataLine.
 * Records 16 kHz, 16-bit mono PCM WAV up to 60 seconds.
 */
public class VoiceRecorder {

    public static final AudioFormat FORMAT = new AudioFormat(
            AudioFormat.Encoding.PCM_SIGNED,
            16000.0f,
            16,
            1,
            2,
            16000.0f,
            false
    );

    public static final int MAX_DURATION_SECONDS = 60;

    private volatile boolean recording;
    private TargetDataLine line;
    private Thread recordThread;
    private File targetFile;
    private Consumer<File> onComplete;
    private Consumer<String> onError;

    public synchronized void start(File outputFile, Consumer<Double> levelListener,
                                   Consumer<File> onComplete, Consumer<String> onError) {
        if (recording) {
            if (onError != null) onError.accept("Already recording");
            return;
        }

        this.targetFile = outputFile;
        this.onComplete = onComplete;
        this.onError = onError;
        this.recording = true;

        recordThread = new Thread(() -> recordLoop(levelListener), "VoiceRecorder-Thread");
        recordThread.setDaemon(true);
        recordThread.start();
    }

    private void recordLoop(Consumer<Double> levelListener) {
        ByteArrayOutputStream pcmStream = new ByteArrayOutputStream();
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, FORMAT);

        try {
            if (!AudioSystem.isLineSupported(info)) {
                recording = false;
                if (onError != null) onError.accept("Microphone line not supported");
                return;
            }

            line = (TargetDataLine) AudioSystem.getLine(info);
            line.open(FORMAT, 16000 * 2); // 1-second buffer
            line.start();

            byte[] buffer = new byte[640]; // 20ms chunks (320 samples)
            long startTime = System.currentTimeMillis();
            long maxDurationMillis = MAX_DURATION_SECONDS * 1000L;

            while (recording && (System.currentTimeMillis() - startTime) < maxDurationMillis) {
                int bytesRead = line.read(buffer, 0, buffer.length);
                if (bytesRead > 0) {
                    pcmStream.write(buffer, 0, bytesRead);

                    if (levelListener != null) {
                        double rms = calculateRms(buffer, bytesRead);
                        levelListener.accept(rms);
                    }
                }
            }

            // Finished or stopped
            line.stop();
            line.close();

            if (recording && targetFile != null) {
                byte[] pcmData = pcmStream.toByteArray();
                writeWav(targetFile, pcmData, FORMAT);
                if (onComplete != null) {
                    onComplete.accept(targetFile);
                }
            }
        } catch (Exception e) {
            if (onError != null) {
                onError.accept("Recording error: " + e.getMessage());
            }
        } finally {
            recording = false;
            if (line != null && line.isOpen()) {
                line.close();
            }
        }
    }

    public synchronized void stop() {
        if (!recording) return;
        recording = false;
        if (line != null) {
            line.stop();
        }
    }

    public synchronized void cancel() {
        if (!recording) return;
        recording = false;
        if (line != null) {
            line.stop();
        }
        if (targetFile != null && targetFile.exists()) {
            targetFile.delete();
        }
    }

    public boolean isRecording() {
        return recording;
    }

    public static double calculateRms(byte[] buffer, int bytesRead) {
        long sum = 0;
        int samples = bytesRead / 2;
        for (int i = 0; i < bytesRead - 1; i += 2) {
            short sample = (short) ((buffer[i] & 0xFF) | (buffer[i + 1] << 8));
            sum += (long) sample * sample;
        }
        if (samples == 0) return 0.0;
        double rms = Math.sqrt((double) sum / samples) / 32768.0;
        return Math.min(1.0, rms * 3.0);
    }

    public static void writeWav(File outputFile, byte[] pcmData, AudioFormat format) throws IOException {
        long frameCount = pcmData.length / format.getFrameSize();
        try (ByteArrayInputStream bais = new ByteArrayInputStream(pcmData);
             AudioInputStream ais = new AudioInputStream(bais, format, frameCount)) {
            AudioSystem.write(ais, AudioFileFormat.Type.WAVE, outputFile);
        }
    }
}
