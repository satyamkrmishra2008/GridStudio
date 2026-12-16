package com.satyammishra.gridstudio.io;

import com.satyammishra.gridstudio.model.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.zip.CRC32;

public class ReleaseChecks {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }
    public static void main(String[] args) throws Exception {
        GridSettings grid = new GridSettings();
        check(grid.columns() == 14 && grid.rows() == 20);
        check(Math.abs(grid.cellHeightMm() - 14.85f) < 0.001);
        check(GridSettings.clampCell(Float.NaN) == 15f);
        grid.paper.customWidthMm = 50.25f;
        grid.paper.customHeightMm = 999.99f;
        int cases = 0;
        for(int size=0; size<=PaperSpec.CUSTOM; size++) {
            grid.paper.size = size;
            for (int step=0; step<=80; step++) {
                grid.cellMm = 10 + step / 2f;
                grid.paper.landscape = false;
                int cols = grid.columns(), rows = grid.rows();
                for(boolean landscape : new boolean[]{false,true}) {
                    grid.paper.landscape = landscape;
                    GridSettings g = grid.copy();
                    check(g.columns() == (landscape ? rows : cols));
                    check(g.rows() == (landscape ? cols : rows));
                    check(Math.abs(g.columns()*g.cellWidthMm()-g.paper.widthMm())<0.001);
                    check(Math.abs(g.rows()*g.cellHeightMm()-g.paper.heightMm())<0.001);
                    cases++;
                }
            }
        }
        BufferedImage sample = new BufferedImage(2480,3508,BufferedImage.TYPE_INT_RGB);
        sample.setRGB(11,29,0xffabcdef);
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        ImageIO.write(sample,"png",raw);
        byte[] data = raw.toByteArray();
        for(int split : new int[]{0,1,32,33,34,data.length}) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            PrintPng stream = new PrintPng(bytes,2480,3508,210,297);
            for(int i=0; i<split; i++) stream.write(data[i]);
            stream.write(data,split,data.length-split);
            byte[] result = bytes.toByteArray();
            ByteBuffer buf = ByteBuffer.wrap(result);
            check(buf.getInt(33)==9 && buf.getInt(37)==0x70485973 && buf.get(49)==1);
            check(Math.abs(2480000.0/buf.getInt(41)-210)<0.02);
            check(Math.abs(3508000.0/buf.getInt(45)-297)<0.02);
            CRC32 crc = new CRC32();
            crc.update(result,37,13);
            check((int)crc.getValue()==buf.getInt(50));
            check(ImageIO.read(new ByteArrayInputStream(result)).getRGB(11,29)==0xffabcdef);
        }
        System.out.println(cases+" grid configurations and 6 PNG stream boundaries passed.");
    }
}
