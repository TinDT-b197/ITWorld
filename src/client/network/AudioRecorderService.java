package client.network;

import javax.sound.sampled.*;
import javax.swing.*;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.function.Consumer;

public class AudioRecorderService {
    private static volatile boolean recording = false;
    private static TargetDataLine micLine;
    private static ByteArrayOutputStream pcmBuffer;
    private static long recordStartTime;

    private static Clip activeClip;
    private static Timer progressTimer;
    private static Runnable activeOnStopCallback;

    private static AudioFormat getFormat() {
        return new AudioFormat(16000.0f, 16, 1, true, false);
    }

    public static synchronized boolean startRecording() {
        cancelRecording();
        try {
            AudioFormat format = getFormat();
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
            if (!AudioSystem.isLineSupported(info)) {
                return false;
            }
            micLine = (TargetDataLine) AudioSystem.getLine(info);
            micLine.open(format);
            micLine.start();

            pcmBuffer = new ByteArrayOutputStream();
            recording = true;
            recordStartTime = System.currentTimeMillis();

            Thread captureThread = new Thread(() -> {
                byte[] chunk = new byte[1024];
                while (recording && micLine != null && micLine.isOpen()) {
                    int read = micLine.read(chunk, 0, chunk.length);
                    if (read > 0) {
                        pcmBuffer.write(chunk, 0, read);
                    }
                }
            }, "Voice-Recorder-Thread");
            captureThread.setDaemon(true);
            captureThread.start();
            return true;
        } catch (Exception e) {
            recording = false;
            return false;
        }
    }

    public static synchronized int getElapsedSeconds() {
        if (!recording) return 0;
        return Math.max(1, (int) ((System.currentTimeMillis() - recordStartTime) / 1000));
    }

    /** Hủy ghi âm và xóa toàn bộ dữ liệu tạm khi bấm nhầm */
    public static synchronized void cancelRecording() {
        recording = false;
        if (micLine != null) {
            try {
                micLine.stop();
                micLine.close();
            } catch (Exception ignored) {}
            micLine = null;
        }
        pcmBuffer = null;
    }

    public static synchronized byte[] stopRecordingAndGetWav() {
        recording = false;
        if (micLine != null) {
            try {
                micLine.stop();
                micLine.close();
            } catch (Exception ignored) {}
            micLine = null;
        }
        if (pcmBuffer == null || pcmBuffer.size() == 0) {
            return null;
        }
        try {
            byte[] pcmBytes = pcmBuffer.toByteArray();
            AudioFormat format = getFormat();
            long frameLength = pcmBytes.length / format.getFrameSize();
            AudioInputStream ais = new AudioInputStream(new ByteArrayInputStream(pcmBytes), format, frameLength);
            ByteArrayOutputStream wavOut = new ByteArrayOutputStream();
            AudioSystem.write(ais, AudioFileFormat.Type.WAVE, wavOut);
            return wavOut.toByteArray();
        } catch (IOException e) {
            return null;
        } finally {
            pcmBuffer = null;
        }
    }

    /**
     * Phát âm thanh kèm cập nhật tiến trình (0.0 -> 1.0) liên tục mỗi 40ms
     */
    public static synchronized void playWav(byte[] wavBytes, Consumer<Double> onProgress, Runnable onFinished) {
        stopPlayback();
        if (wavBytes == null || wavBytes.length == 0) return;

        try {
            AudioInputStream ais = AudioSystem.getAudioInputStream(new ByteArrayInputStream(wavBytes));
            activeClip = AudioSystem.getClip();
            activeClip.open(ais);
            activeOnStopCallback = onFinished;

            long totalMicros = Math.max(1L, activeClip.getMicrosecondLength());

            progressTimer = new Timer(40, e -> {
                if (activeClip != null && activeClip.isOpen()) {
                    double ratio = Math.min(1.0, (double) activeClip.getMicrosecondPosition() / totalMicros);
                    if (onProgress != null) onProgress.accept(ratio);
                }
            });
            progressTimer.start();

            final Clip startedClip = activeClip;
            startedClip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    SwingUtilities.invokeLater(() -> {
                        if (activeClip == startedClip) {
                            stopPlayback();
                        }
                    });
                }
            });

            activeClip.start();
        } catch (Exception e) {
            stopPlayback();
        }
    }

    public static synchronized void seekTo(double ratio) {
        if (activeClip != null && activeClip.isOpen()) {
            double clamped = Math.max(0.0, Math.min(0.99, ratio));
            long targetMicros = (long) (activeClip.getMicrosecondLength() * clamped);
            activeClip.setMicrosecondPosition(targetMicros);
        }
    }

    public static synchronized void stopPlayback() {
        if (progressTimer != null) {
            progressTimer.stop();
            progressTimer = null;
        }
        if (activeClip != null) {
            try {
                activeClip.stop();
                activeClip.close();
            } catch (Exception ignored) {}
            activeClip = null;
        }
        if (activeOnStopCallback != null) {
            Runnable cb = activeOnStopCallback;
            activeOnStopCallback = null;
            cb.run();
        }
    }
}