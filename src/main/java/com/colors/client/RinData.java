package com.colors.client;

import java.util.HashMap;
import java.util.Map;

/** Estado das marcas do Rin no cliente (sem classes exclusivas de cliente). */
public class RinData {
    public static final Map<Integer, long[]> MARKS = new HashMap<>(); // id da criatura -> {fim, tipo}
    public static boolean ground = false;
    public static int gx, gy, gz, gr;
    public static long gEnd = 0;
    public static boolean marker = false;
    public static int mx, mz;
    public static String label = "";
    public static long markerEnd = 0;

    public static void applyMarks(int type, int[] ids, int x, int y, int z, int radius, int duration) {
        long end = ClientClassData.clientTick + duration;
        if (type == 3) {
            ground = true;
            gx = x;
            gy = y;
            gz = z;
            gr = radius;
            gEnd = end;
        } else {
            for (int id : ids) {
                MARKS.put(id, new long[]{end, type});
            }
        }
    }

    public static void setMarker(int x, int z, String text) {
        marker = true;
        mx = x;
        mz = z;
        label = text;
        markerEnd = ClientClassData.clientTick + 6000; // 5 minutos
    }

    public static void reset() {
        MARKS.clear();
        ground = false;
        marker = false;
    }
}
