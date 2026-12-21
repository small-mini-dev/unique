package dev.unique.gui.overlay;
import dev.unique.render.NvgCanvas;
import java.awt.Shape;
import java.awt.geom.*;
import net.minecraft.client.gui.DrawContext;

/** Vector paths copied from the approved HTML, shared by title and preview scenes. */
public final class ArtworkScene {
 private ArtworkScene() {}
 private record Layer(Shape shape, int color) {}
 private static final Shape FULL = new Rectangle2D.Float(0,0,1280,720);
 private static final Shape ROUND = new RoundRectangle2D.Float(0,0,1280,720,72,72);
 private static final Layer[] SUNSET = {new Layer(polygon(0,470,80,470,80,430,140,430,140,400,230,400,230,450,300,450,300,430,410,430,410,470,500,470,500,410,580,410,580,440,700,440,700,400,770,400,770,450,860,450,860,430,960,430,960,470,1040,470,1040,440,1130,440,1130,490,1180,490,1180,720,0,720), 0xFF2A1D33),
		new Layer(polygon(0,540,120,540,120,510,260,510,260,530,380,530,380,490,540,490,540,520,650,520,650,500,800,500,800,540,930,540,930,510,1070,510,1070,530,1180,530,1180,520,1260,520,1260,720,0,720), 0xFF1D1426),
		new Layer(polygon(0,610,200,610,200,590,380,590,380,620,620,620,620,600,820,600,820,620,1040,620,1040,590,1280,590,1280,720,0,720), 0xFF120C18),
		new Layer(new Rectangle2D.Float(774,300,32,32), 0xFF140E1A),
		new Layer(new Rectangle2D.Float(770,332,40,64), 0xFF140E1A),
		new Layer(new Rectangle2D.Float(776,396,14,96), 0xFF140E1A),
		new Layer(new Rectangle2D.Float(792,396,14,96), 0xFF140E1A)};
 private static final Layer[] MOON = {new Layer(new Rectangle2D.Float(944,126,104,104), 0xFFD0DFCF),
		new Layer(compound(polygon(944,126,1048,126,1048,142,944,142),polygon(1032,142,1048,142,1048,230,1032,230)), 0x94F2F1E0),
		new Layer(compound(polygon(432,212,610,212,610,222,432,222),polygon(782,264,948,264,948,272,782,272),polygon(964,264,1080,264,1080,272,964,272),polygon(1050,180,1210,180,1210,188,1050,188)), 0x29D0DFCF),
		new Layer(polygon(0,504,196,504,196,480,326,480,326,504,438,504,438,474,534,474,534,434,626,434,626,392,700,392,700,354,758,354,758,310,844,310,844,348,919,348,919,384,1011,384,1011,424,1119,424,1119,392,1207,392,1207,360,1280,360,1280,720,0,720), 0xFF27444C),
		new Layer(polygon(534,434,626,434,626,392,700,392,700,354,758,354,758,310,844,310,844,348,774,348,774,390,690,390,690,432,606,432,606,462,534,462), 0x857F9D94),
		new Layer(polygon(0,466,170,466,170,500,320,500,320,528,488,528,488,508,614,508,614,484,718,484,718,508,802,508,802,538,908,538,908,508,1018,508,1018,468,1114,468,1114,436,1280,436,1280,720,0,720), 0xFF172C35),
		new Layer(polygon(0,592,184,592,184,570,404,570,404,590,544,590,544,568,668,568,668,540,810,540,810,566,928,566,928,546,1044,546,1044,518,1280,518,1280,720,0,720), 0xFF0C1A21),
		new Layer(polygon(635,548,661,548,661,517,649,517,649,508,654,508,654,498,659,498,659,488,664,488,664,477,669,477,669,488,674,488,674,498,679,498,679,508,684,508,684,517,672,517,672,548,700,548,700,499,683,499,683,489,691,489,691,477,697,477,697,465,703,465,703,453,709,453,709,465,715,465,715,477,721,477,721,489,729,489,729,499,712,499,712,548,742,548,742,565,635,565), 0xFF0C1A21),
		new Layer(polygon(1118,523,1150,523,1150,466,1132,466,1132,452,1140,452,1140,438,1147,438,1147,424,1154,424,1154,410,1161,410,1161,424,1168,424,1168,438,1175,438,1175,452,1183,452,1183,466,1165,466,1165,523,1189,523,1189,489,1177,489,1177,479,1183,479,1183,467,1189,467,1189,455,1195,455,1195,443,1201,443,1201,455,1207,455,1207,467,1213,467,1213,479,1219,479,1219,489,1207,489,1207,523,1280,523,1280,563,1118,563), 0xFF0C1A21)};
 private static final Layer[] ROUND_SUNSET = clip(SUNSET);
 private static final Layer[] ROUND_MOON = clip(MOON);
 private static Layer[] clip(Layer[] layers) {
  return java.util.Arrays.stream(layers).map(layer -> {
   var area=new Area(layer.shape());area.intersect(new Area(ROUND));return new Layer(area,layer.color());
  }).toArray(Layer[]::new);
 }
 private static Shape compound(Shape... shapes) {
  var path=new Path2D.Float();for(var shape:shapes)path.append(shape,false);return path;
 }
 private static Shape polygon(float... points) {
  var path=new Path2D.Float();path.moveTo(points[0],points[1]);
  for(int i=2;i<points.length;i+=2)path.lineTo(points[i],points[i+1]);path.closePath();return path;
 }
 private static Shape band(Shape mask, int y, int h) {
  var area=new Area(new Rectangle2D.Float(0,y,1280,h));area.intersect(new Area(mask));return area;
 }
 private static final Shape[] ROUND_BANDS = {band(ROUND,0,432),band(ROUND,432,180),band(ROUND,612,108)};
 private static final Shape[] MOON_BANDS = {band(ROUND,0,447),band(ROUND,447,273)};
 public static void render(DrawContext ctx,int x,int y,int w,int h,boolean moonlit,boolean rounded,boolean dim) {
  var matrices=ctx.getMatrices();matrices.pushMatrix();
  try {
   matrices.translate(x,y).scale(w/1280f,h/720f);
   Shape mask=rounded?ROUND:FULL;
   if(moonlit) {
    NvgCanvas.shapeGradient(ctx,rounded?MOON_BANDS[0]:new Rectangle2D.Float(0,0,1280,447),0,447,0xFF101525,0xFF2C505C);
    NvgCanvas.shapeGradient(ctx,rounded?MOON_BANDS[1]:new Rectangle2D.Float(0,447,1280,273),447,720,0xFF2C505C,0xFF6C8C84);
   } else {
    int[] y0={0,432,612},y1={432,612,720},colors={0xFF151027,0xFF3A2340,0xFF8A3F2E,0xFFD0703A};
    for(int i=0;i<3;i++)NvgCanvas.shapeGradient(ctx,rounded?ROUND_BANDS[i]:new Rectangle2D.Float(0,y0[i],1280,y1[i]-y0[i]),y0[i],y1[i],colors[i],colors[i+1]);
   }
   for(var layer:moonlit?(rounded?ROUND_MOON:MOON):(rounded?ROUND_SUNSET:SUNSET))NvgCanvas.shape(ctx,layer.shape(),layer.color());
   if(dim)NvgCanvas.shape(ctx,mask,moonlit?0x30100C17:0x90100C17);
  }finally{matrices.popMatrix();}
 }
}
