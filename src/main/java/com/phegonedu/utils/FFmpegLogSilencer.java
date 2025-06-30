package com.phegonedu.utils;

import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacv.FFmpegLogCallback;

public class FFmpegLogSilencer {

    private static boolean initialized = false;

    public static synchronized void silence() {
        if (!initialized) {
            FFmpegLogCallback.set(); // Redirects FFmpeg logs
            avutil.av_log_set_level(avutil.AV_LOG_QUIET); // Suppress logs
            initialized = true;
        }
    }
}
