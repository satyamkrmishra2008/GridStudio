import java.io.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.nio.ByteBuffer;
class Measure {
 public static void main(String[] args) throws Exception {
  BufferedImage a=ImageIO.read(new File(args[0])), b=ImageIO.read(new File(args[1]));
  if(a.getWidth()!=b.getWidth()||a.getHeight()!=b.getHeight()) throw new AssertionError();
  System.out.printf("Colour at sun #%06X%n",b.getRGB(1510,780)&0xffffff);
  for(int axis=0;axis<2;axis++){
   int n=axis==0?14:20, len=axis==0?a.getWidth():a.getHeight();
   int ref=axis==0?1620:1230;
   double maxError=0;
   int lines=0;
   for(int i=110;i<len-15;i++){
    int x=axis==0?i:ref,y=axis==1?i:ref;
    if (a.getRGB(x,y)==b.getRGB(x,y)) continue;
    int start=i;
    while(i<len && a.getRGB(axis==0?i:ref,axis==1?i:ref)!=b.getRGB(axis==0?i:ref,axis==1?i:ref)) i++;
    lines++;
    maxError=Math.max(maxError,Math.abs((start+i)*0.5-lines*(double)len/n));
   }
   System.out.println("Interior lines="+lines+" max error in pixels="+maxError);
   if(lines!=n-1||maxError>1)throw new AssertionError();
  }
  for(String p:args){
   ByteBuffer bytes=ByteBuffer.wrap(Files.readAllBytes(Path.of(p)));
   System.out.printf("%s  %.3f x %.3f mm%n",p,a.getWidth()*1000./bytes.getInt(41),a.getHeight()*1000./bytes.getInt(45));
  }
 }
}
