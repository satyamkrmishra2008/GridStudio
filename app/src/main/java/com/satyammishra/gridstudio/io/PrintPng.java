package com.satyammishra.gridstudio.io;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.util.zip.CRC32;

/** Add physical dimensions to the Android encoder output without buffering a full image. */
final class PrintPng extends OutputStream {
    private final OutputStream out;
    private final int x, y;
    private int remaining = 33; // PNG signature and complete IHDR chunk

    PrintPng(OutputStream out, int width, int height, float mmWidth, float mmHeight) {
        this.out = out;
        x = Math.round(width * 1000f / mmWidth);
        y = Math.round(height * 1000f / mmHeight);
    }

    @Override public void write(int b) throws IOException {
        out.write(b);
        if (remaining > 0 && --remaining == 0) writeDensity();
    }

    @Override public void write(byte[] bytes, int start, int count) throws IOException {
        int n = Math.min(remaining, count);
        if (n > 0) {
            out.write(bytes, start, n);
            remaining -= n;
            if (remaining == 0) writeDensity();
        }
        if (count > n) out.write(bytes, start + n, count - n);
    }

    private void writeDensity() throws IOException {
        ByteBuffer chunk = ByteBuffer.allocate(21);
        chunk.putInt(9).putInt(0x70485973).putInt(x).putInt(y).put((byte) 1);
        CRC32 crc = new CRC32();
        crc.update(chunk.array(), 4, 13);
        chunk.putInt((int) crc.getValue());
        out.write(chunk.array());
    }
}
