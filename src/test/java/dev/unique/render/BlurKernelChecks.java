package dev.unique.render;
public final class BlurKernelChecks {
    public static void main(String[] args) {
        for(float radius:new float[]{.5f,1,3,6,12,30,63,96}) {
            var kernel=BlurKernel.of(radius);
            double sum=kernel.center();
            float previous=0;
            for(int i=0;i<kernel.pairs();i++) {
                float offset=kernel.taps()[i*2],weight=kernel.taps()[i*2+1];
                if(!Float.isFinite(offset)||!Float.isFinite(weight)||offset<=previous||weight<0)throw new AssertionError("Invalid Gaussian pair");
                if(offset<1+2*i || offset>2+2*i)throw new AssertionError("Non-adjacent blur taps");
                previous=offset;sum+=2*weight;
            }
            if(Math.abs(sum-1)>1e-6)throw new AssertionError("Blur changes image brightness: "+sum);
        }
        System.out.println("Blur kernel: 8 normalized, dense kernels passed");
    }
}
