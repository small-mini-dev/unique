package dev.unique.render;

/** Adjacent Gaussian taps paired for hardware bilinear filtering. */
record BlurKernel(float center, int pairs, float[] taps) {
    static BlurKernel of(float radiusPixels) {
        int support=Math.clamp((int)Math.ceil(radiusPixels),1,63);
        double sigma=Math.max(.5,radiusPixels/3);
        double[] weights=new double[support+1];
        double total=0;
        for(int i=0;i<=support;i++) {
            weights[i]=Math.exp(-.5*i*i/(sigma*sigma));
            total+=weights[i]*(i==0?1:2);
        }
        float[] taps=new float[64];
        int count=0;
        for(int i=1;i<=support;i+=2) {
            double next=i+1<=support?weights[i+1]:0;
            double pair=weights[i]+next;
            taps[count*2]=(float)(i+next/pair);
            taps[count*2+1]=(float)(pair/total);
            count++;
        }
        return new BlurKernel((float)(weights[0]/total),count,taps);
    }
}
