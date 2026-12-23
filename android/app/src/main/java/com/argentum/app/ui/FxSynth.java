package com.argentum.app.ui;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

import java.util.Random;

/** Sonido y vibración de la cinemática generados por código (cero archivos de audio). */
public final class FxSynth {
    public static final int RATE = 22050;

    private FxSynth() {}

    /** Barrido de carga → golpe grave en el destello → arpegio brillante. */
    public static short[] synth(int style, int durationMs, float flashAt) {
        int n = RATE * durationMs / 1000;
        short[] out = new short[n];
        Random r = new Random(style + 1);
        double phase = 0, boomPhase = 0;
        int flash = Math.round(n * flashAt);
        double base = style == CinematicView.HYPER ? 110 : style == CinematicView.MATRIX ? 180 : style == CinematicView.INFERNO ? 55 : 80;
        double[] notes = style == CinematicView.INFERNO ? new double[]{220, 261.6, 329.6}
                : style == CinematicView.MATRIX ? new double[]{523.3, 784, 1046.5} : new double[]{659.3, 987.8, 1318.5};
        for (int i = 0; i < n; i++) {
            double s = 0;
            if (i < flash) {
                double k = (double) i / flash;
                double f = base + base * 9 * k * k;
                phase += f / RATE;
                double saw = 2 * (phase - Math.floor(phase + 0.5));
                s = saw * 0.22 * k + Math.sin(2 * Math.PI * phase * 0.5) * 0.18 * k + (r.nextDouble() - 0.5) * 0.18 * k * k * k;
            } else {
                double t = (double) (i - flash) / RATE;
                boomPhase += (48 + 90 * Math.exp(-t * 18)) / RATE;
                s = Math.sin(2 * Math.PI * boomPhase) * 0.8 * Math.exp(-t * 3.2);
                s += (r.nextDouble() - 0.5) * 0.7 * Math.exp(-t * 22);
                for (int k = 0; k < notes.length; k++) {
                    double tk = t - 0.06 - k * 0.07;
                    if (tk > 0) s += Math.sin(2 * Math.PI * notes[k] * tk) * 0.12 * Math.exp(-tk * 4.5);
                }
            }
            double fade = Math.min(1, (n - i) / (RATE * 0.08));
            out[i] = (short) Math.round(Math.max(-1, Math.min(1, s * fade)) * 30000);
        }
        return out;
    }

    public static AudioTrack play(int style, int durationMs) {
        try {
            short[] pcm = synth(style, durationMs, CinematicView.FLASH_AT);
            AudioTrack t = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(new AudioFormat.Builder().setSampleRate(RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.length * 2)
                    .build();
            t.write(pcm, 0, pcm.length);
            t.play();
            return t;
        } catch (Throwable e) {
            return null;
        }
    }

    public static void haptics(Context c, int durationMs) {
        try {
            Vibrator v = Build.VERSION.SDK_INT >= 31
                    ? ((VibratorManager) c.getSystemService(Context.VIBRATOR_MANAGER_SERVICE)).getDefaultVibrator()
                    : (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
            if (v == null || !v.hasVibrator()) return;
            long flash = Math.round(durationMs * CinematicView.FLASH_AT);
            int ticks = 7;
            long[] timings = new long[ticks * 2 + 3];
            int[] amps = new int[ticks * 2 + 3];
            long used = 0;
            for (int i = 0; i < ticks; i++) {
                long gap = Math.max(10, flash / ticks - 18 - i * 2);
                timings[i * 2] = gap;
                timings[i * 2 + 1] = 18;
                amps[i * 2 + 1] = 40 + i * 22;
                used += gap + 18;
            }
            timings[ticks * 2] = Math.max(1, flash - used);
            timings[ticks * 2 + 1] = 110;
            amps[ticks * 2 + 1] = 255;
            timings[ticks * 2 + 2] = 80;
            v.vibrate(VibrationEffect.createWaveform(timings, amps, -1));
        } catch (Throwable ignored) {
        }
    }
}
