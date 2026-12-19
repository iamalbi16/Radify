import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import javax.imageio.ImageIO;
import java.io.*;
import static java.awt.image.BufferedImage.TYPE_INT_ARGB;
public class IconAssets {
    static File dir=new File("assets");
    static BufferedImage master;
    static Color back=new Color(10,11,14);
    static void store(BufferedImage b,String file)throws Exception{ ImageIO.write(b,"png",new File(dir,file+".png")); }
    static Graphics2D canvas(BufferedImage b){
        Graphics2D g=b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING,RenderingHints.VALUE_RENDER_QUALITY);
        return g;
    }
    static BufferedImage scale(BufferedImage b,int n){
        while(b.getWidth()!=n){
            int m=Math.max(n,b.getWidth()/2);
            BufferedImage target=new BufferedImage(m,m,TYPE_INT_ARGB);
            Graphics2D g=canvas(target);g.drawImage(b,0,0,m,m,null);g.dispose();b=target;
        }
        return b;
    }
    static BufferedImage export(int n,boolean mono,boolean adaptive,boolean round){
        int w=n*3;
        BufferedImage b=new BufferedImage(w,w,TYPE_INT_ARGB);
        Graphics2D g=canvas(b);
        if(!adaptive){
            g.setColor(back);
            if(round)g.fillOval(0,0,w,w);else g.fill(new RoundRectangle2D.Double(0,0,w,w,w*.41,w*.41));
            g.setComposite(AlphaComposite.SrcAtop);
        }
        int d=(int)Math.round(w*(adaptive?.625:.942));
        int x=(int)Math.round((w-d)*.5+.013*d), y=(int)Math.round((w-d)*.5+.012*d);
        g.drawImage(master,x,y,d,d,null);g.dispose();
        if(adaptive)for(int j=0;j<w;j++)for(int i=0;i<w;i++){
            int p=b.getRGB(i,j),v=Math.max(p>>16&255,Math.max(p>>8&255,p&255));
            int a=(int)(255*Math.min(1, Math.max(0,(v-(mono?24:16))/(mono?28.:16.))));
            b.setRGB(i,j,a<<24|(mono?0xffffff:p&0xffffff));
        }
        return scale(b,n);
    }
    public static void main(String[] args)throws Exception{
        dir.mkdirs();master=ImageIO.read(new File("Radify-3D.png"));
        for (int n:new int[]{48,72,96,144,192}) {
            store(export(n,false,false,false),"icon"+n);
            store(export(n,false,false,true),"round"+n);
        }
        store(scale(master,512),"store");
        BufferedImage a=export(432,false,true,false),m=export(432,true,true,false);
        store(a,"launcher_foreground");store(m,"launcher_monochrome");
        BufferedImage preview=new BufferedImage(720,260,TYPE_INT_ARGB);Graphics2D g=canvas(preview);
        g.setColor(new Color(205,210,219));g.fillRect(0,0,720,260);
        g.translate(26,34);g.drawImage(export(192,false,false,false),0,0,null);
        g.translate(238,0);
        for(BufferedImage b:new BufferedImage[]{a,m}){
            g.setClip(new Ellipse2D.Double(0,0,192,192)); g.setColor(b==m?new Color(75,59,52):back);g.fillRect(0,0,192,192);
            g.drawImage(b,-48,-48,288,288,null);g.translate(238,0);g.setClip(null);
        }
        g.dispose();store(preview,"preview");
    }
}
