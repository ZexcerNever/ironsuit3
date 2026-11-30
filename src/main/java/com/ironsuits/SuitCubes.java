package com.ironsuits;

import java.util.Arrays;

/** АВТОГЕНЕРАЦИЯ: геометрия брони и UV (одна раскладка на все костюмы). */
final class SuitCubes {
    static final int TEX = 128;

    static final class C {
        final String part; final int slot; final float x, y, z; final int w, h, d; final float def;
        final int u, v; final boolean mirror; final float ox, oy, oz, rx, ry, rz; final String suits;
        C(String part, int slot, float x, float y, float z, int w, int h, int d, float def, int u, int v,
          boolean mirror, float ox, float oy, float oz, float rx, float ry, float rz, String suits) {
            this.part = part; this.slot = slot; this.x = x; this.y = y; this.z = z; this.w = w; this.h = h; this.d = d;
            this.def = def; this.u = u; this.v = v; this.mirror = mirror; this.ox = ox; this.oy = oy; this.oz = oz;
            this.rx = rx; this.ry = ry; this.rz = rz; this.suits = suits;
        }
        boolean usedBy(String id) { return suits.equals("*") || Arrays.asList(suits.split(",")).contains(id); }
    }

    static final C[] ALL = {
        new C("head",0,-4.0f,-8.0f,-4.0f,8,8,8,0.6f,0,0,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("head",0,-4.0f,-7.0f,-5.0f,8,1,1,0.25f,16,41,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("head",0,-3.0f,-6.0f,-5.0f,6,5,1,0.35f,75,27,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("head",0,-2.0f,-1.0f,-5.0f,4,1,1,0.3f,35,41,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("head",0,-1.0f,-9.0f,-4.0f,2,1,8,0.2f,0,17,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("head",0,-3.0f,-7.0f,4.0f,6,6,1,0.3f,92,17,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("head",0,-5.0f,-5.0f,-2.0f,1,3,4,0.3f,107,17,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("head",0,4.0f,-5.0f,-2.0f,1,3,4,0.3f,107,17,true,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("head",0,-1.0f,-6.0f,-1.0f,2,6,2,0.0f,38,17,false,-3.0f,-8.0f,-1.0f,0.0f,0.0f,-0.5f,"inferno"),
        new C("head",0,-1.0f,-6.0f,-1.0f,2,6,2,0.0f,38,17,true,3.0f,-8.0f,-1.0f,0.0f,0.0f,0.5f,"inferno"),
        new C("body",1,-4.0f,0.0f,-2.0f,8,12,4,0.35f,33,0,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("body",1,-4.0f,1.0f,-3.0f,8,4,1,0.25f,103,27,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("body",1,-3.0f,1.0f,-4.0f,6,6,1,0.0f,0,27,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("body",1,-3.0f,7.0f,-3.0f,6,3,1,0.0f,32,35,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("body",1,-3.0f,-1.0f,-2.0f,6,1,4,0.5f,0,35,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("body",1,-3.0f,1.0f,2.0f,6,6,2,0.1f,47,17,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("body",1,-2.0f,7.0f,2.0f,2,2,1,0.1f,81,35,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("body",1,0.0f,7.0f,2.0f,2,2,1,0.1f,81,35,true,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("body",1,-9.0f,0.0f,0.0f,8,1,3,0.0f,47,35,false,-3.0f,1.0f,3.0f,0.0f,0.0f,0.5f,"mark85"),
        new C("body",1,1.0f,0.0f,0.0f,8,1,3,0.0f,47,35,true,3.0f,1.0f,3.0f,0.0f,0.0f,-0.5f,"mark85"),
        new C("body",1,-7.0f,0.0f,0.0f,6,1,2,0.0f,88,35,false,-3.0f,3.0f,3.0f,0.0f,0.0f,0.15f,"mark85"),
        new C("body",1,1.0f,0.0f,0.0f,6,1,2,0.0f,88,35,true,3.0f,3.0f,3.0f,0.0f,0.0f,-0.15f,"mark85"),
        new C("body",1,-7.0f,0.0f,0.0f,6,1,2,0.0f,105,35,false,-3.0f,1.0f,3.0f,0.0f,0.0f,0.75f,"stealth"),
        new C("body",1,1.0f,0.0f,0.0f,6,1,2,0.0f,105,35,true,3.0f,1.0f,3.0f,0.0f,0.0f,-0.75f,"stealth"),
        new C("right_arm",1,-3.0f,-2.0f,-2.0f,4,12,4,0.35f,58,0,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("left_arm",1,-1.0f,-2.0f,-2.0f,4,12,4,0.35f,58,0,true,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("right_arm",1,-4.0f,-3.0f,-3.0f,5,4,6,0.1f,92,0,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("left_arm",1,-1.0f,-3.0f,-3.0f,5,4,6,0.1f,92,0,true,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("right_arm",1,-3.0f,5.0f,-2.0f,4,5,4,0.6f,21,17,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("left_arm",1,-1.0f,5.0f,-2.0f,4,5,4,0.6f,21,17,true,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("right_arm",1,-2.0f,10.0f,-1.0f,2,1,2,0.1f,0,41,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("left_arm",1,0.0f,10.0f,-1.0f,2,1,2,0.1f,0,41,true,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("right_arm",1,-4.0f,-6.0f,-1.0f,3,3,3,0.0f,90,27,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"warmachine"),
        new C("right_arm",1,-3.0f,-5.0f,-5.0f,1,1,4,0.0f,21,35,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"warmachine"),
        new C("right_arm",1,-1.0f,-6.0f,-1.0f,2,6,2,0.0f,64,17,false,-2.0f,-3.0f,0.0f,0.0f,0.0f,-0.45f,"arctic"),
        new C("left_arm",1,-1.0f,-6.0f,-1.0f,2,6,2,0.0f,64,17,true,2.0f,-3.0f,0.0f,0.0f,0.0f,0.45f,"arctic"),
        new C("right_arm",1,-1.0f,-5.0f,-1.0f,2,5,2,0.0f,15,27,false,-3.0f,-3.0f,1.0f,0.0f,0.0f,-0.9f,"arctic"),
        new C("left_arm",1,-1.0f,-5.0f,-1.0f,2,5,2,0.0f,15,27,true,3.0f,-3.0f,1.0f,0.0f,0.0f,0.9f,"arctic"),
        new C("right_arm",1,-1.0f,-5.0f,-1.0f,2,5,2,0.0f,24,27,false,-3.0f,-3.0f,0.0f,0.0f,0.0f,-0.8f,"inferno"),
        new C("left_arm",1,-1.0f,-5.0f,-1.0f,2,5,2,0.0f,24,27,true,3.0f,-3.0f,0.0f,0.0f,0.0f,0.8f,"inferno"),
        new C("body",2,-4.0f,9.0f,-2.0f,8,3,4,0.5f,33,27,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("body",2,-1.0f,9.0f,-3.0f,2,2,1,0.2f,9,41,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("right_leg",2,-2.0f,0.0f,-2.0f,4,7,4,0.45f,75,0,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("left_leg",2,-2.0f,0.0f,-2.0f,4,7,4,0.45f,75,0,true,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("right_leg",2,-2.0f,5.0f,-3.0f,4,3,1,0.25f,70,35,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("left_leg",2,-2.0f,5.0f,-3.0f,4,3,1,0.25f,70,35,true,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("right_leg",3,-2.0f,7.0f,-2.0f,4,3,4,0.5f,58,27,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("left_leg",3,-2.0f,7.0f,-2.0f,4,3,4,0.5f,58,27,true,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("right_leg",3,-2.0f,9.0f,-3.0f,4,3,5,0.35f,73,17,false,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
        new C("left_leg",3,-2.0f,9.0f,-3.0f,4,3,5,0.35f,73,17,true,0.0f,0.0f,0.0f,0.0f,0.0f,0.0f,"*"),
    };
}
