package com.spider.mtgcard.util;
/** Replace red-key pixels while preserving alpha, shading, and non-red details. */
public final class CounterColorMath {
    private CounterColorMath() {}
    public static int recolor(int argb,int rgb){
        int alpha=argb>>>24,r=(argb>>>16)&255,g=(argb>>>8)&255,b=argb&255;
        if(alpha==0 || r<140 || g>80 || b>80 || r<=g*1.8f || r<=b*1.8f)return argb;
        int nr=((rgb>>>16)&255)*r/255,ng=((rgb>>>8)&255)*r/255,nb=(rgb&255)*r/255;
        return (alpha<<24)|(nr<<16)|(ng<<8)|nb;
    }
}
