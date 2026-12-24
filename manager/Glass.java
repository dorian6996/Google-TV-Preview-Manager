package local.gtvpm.manager;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Rounded glass plate: vertical tint plus a rim that catches light from above. */
final class Glass extends Drawable {
 final Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.DITHER_FLAG),rim=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.DITHER_FLAG);
 final int top,bottom,light;final float radius;
 Glass(int top,int bottom,int light,float radius,float line){
  this.top=top;this.bottom=bottom;this.light=light;this.radius=radius;
  rim.setStyle(Paint.Style.STROKE);rim.setStrokeWidth(line);
 }
 protected void onBoundsChange(Rect b){
  fill.setShader(new LinearGradient(0,b.top,0,b.bottom,top,bottom,Shader.TileMode.CLAMP));
  rim.setShader(new LinearGradient(b.left,b.top,b.left+b.width()*.25f,b.bottom,light,light&0xffffff|(light>>>24)/6<<24,Shader.TileMode.CLAMP));
 }
 public void draw(Canvas c){
  RectF r=new RectF(getBounds());c.drawRoundRect(r,radius,radius,fill);
  float h=rim.getStrokeWidth()/2;r.inset(h,h);c.drawRoundRect(r,radius-h,radius-h,rim);
 }
 public void getOutline(Outline o){o.setRoundRect(getBounds(),radius);}
 public void setAlpha(int a){}
 public void setColorFilter(ColorFilter f){}
 public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
