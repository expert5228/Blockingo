package org.expert5.blockingo;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;

public class sound {
    private static final int SAMPLE_RATE = 22050;

    public static void playPickup() {
        playSweep(320, 480, 35, 0.25);
    }

    public static void playPlace() {
        playSweep(240, 120, 55, 0.35);
    }

    public static void playClear(int combo) {
        final double mult = combo > 1 ? 1.25 : 1.0;
        new Thread(new Runnable() {
            @Override
            public void run() {
                playToneSync(523.25 * mult, 65, 0.3);
                playToneSync(659.25 * mult, 65, 0.3);
                playToneSync(783.99 * mult, 110, 0.35);
            }
        }).start();
    }

    public static void playGameOver() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                playToneSync(329.63, 120, 0.3);
                playToneSync(311.13, 120, 0.3);
                playToneSync(293.66, 120, 0.3);
                playToneSync(277.18, 240, 0.3);
            }
        }).start();
    }

    private static void playSweep(final double startFreq, final double endFreq, final int ms, final double vol) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                int numSamples = (ms * SAMPLE_RATE) / 1000;
                short[] buffer = new short[numSamples];
                double phase = 0;

                for (int i = 0; i < numSamples; i++) {
                    double progress = (double) i / numSamples;
                    double freq = startFreq + (endFreq - startFreq) * progress;
                    double env = (1.0 - progress) * vol;
                    phase += (2.0 * Math.PI * freq) / SAMPLE_RATE;
                    double wave = Math.sin(phase) * 0.7 + Math.asin(Math.sin(phase)) * (2.0 / Math.PI) * 0.3;
                    buffer[i] = (short) (wave * Short.MAX_VALUE * env);
                }
                writeBuffer(buffer);
            }
        }).start();
    }

    private static void playToneSync(double freq, int ms, double vol) {
        int numSamples = (ms * SAMPLE_RATE) / 1000;
        short[] buffer = new short[numSamples];
        for (int i = 0; i < numSamples; i++) {
            double progress = (double) i / numSamples;
            double env = Math.sin(Math.PI * Math.min(1.0, progress * 10.0)) * (1.0 - progress) * vol;
            double angle = (2.0 * Math.PI * i * freq) / SAMPLE_RATE;
            buffer[i] = (short) (Math.sin(angle) * Short.MAX_VALUE * env);
        }
        writeBuffer(buffer);
    }

    private static void writeBuffer(short[] buffer) {
        try {
            AudioTrack track = new AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_CONFIGURATION_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    buffer.length * 2,
                    AudioTrack.MODE_STATIC
            );
            track.write(buffer, 0, buffer.length);
            track.play();
            Thread.sleep((buffer.length * 1000L) / SAMPLE_RATE + 15);
            track.release();
        } catch (Exception ignored) {
        }
    }
}

