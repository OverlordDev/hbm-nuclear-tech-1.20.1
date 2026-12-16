package com.hbm.port.client.items1;

import java.util.Arrays;
import java.util.Set;
import javax.annotation.Nullable;

/**
 * Pure-data render specification for one ported Sedna gun: the original
 * {@code ItemRenderWeaponBase} setup transforms transcribed verbatim (first-person aim lerp
 * endpoints with the original {@code 0.8F} offset already multiplied in, third-person and
 * inventory epilogues over the base {@code ItemRenderWeaponBase} setups), the port copies of
 * the original OBJ model and texture, and the part list the original {@code renderOther}
 * draws in the unmodded base configuration. This class carries no client references so the
 * dedicated server can load it for the registration-mapping tests.
 */
public final class GunSpec {
    public enum Kind { STANDARD, FATMAN, PA_MELEE, FIREEXT }

    public final String id;
    public final String model;
    public final String texture;
    @Nullable public final String textureLeft;
    /** Fire extinguisher foam/sand alternate textures selected by the loaded tank round. */
    @Nullable public final String altTexture1;
    @Nullable public final String altTexture2;
    public final Kind kind;
    public final float fpZ;
    public final float aimSx, aimSy, aimSz, aimAx, aimAy, aimAz;
    public final float fpScale;
    public final float fpRotY;
    public final float aimRotX;
    public final float aimRotZ;
    public final float tpScale;
    public final float tpx, tpy, tpz;
    public final boolean tpRotY180;
    public final boolean tpTranslateFirst;
    public final float invScale;
    public final float invx, invy, invz;
    public final float invRotY;
    public final boolean invCustom;
    public final float invTy;
    public final boolean akimbo;
    public final boolean tpAkimboNormalBase;
    @Nullable public final float[] tpAkimboTrans;
    @Nullable public final String[] parts;
    @Nullable public final String mirrorPart;
    @Nullable public final String mirrorBase;
    public final float otherRotY;
    @Nullable public final String loadedPart;

    private GunSpec(Builder b) {
        this.id = b.id;
        this.model = b.model;
        this.texture = b.texture;
        this.textureLeft = b.textureLeft;
        this.altTexture1 = b.altTexture1;
        this.altTexture2 = b.altTexture2;
        this.kind = b.kind;
        this.fpZ = b.fpZ;
        this.aimSx = b.aim[0]; this.aimSy = b.aim[1]; this.aimSz = b.aim[2];
        this.aimAx = b.aim[3]; this.aimAy = b.aim[4]; this.aimAz = b.aim[5];
        this.fpScale = b.fpScale;
        this.fpRotY = b.fpRotY;
        this.aimRotX = b.aimRotX;
        this.aimRotZ = b.aimRotZ;
        this.tpScale = b.tpScale;
        this.tpx = b.tp[0]; this.tpy = b.tp[1]; this.tpz = b.tp[2];
        this.tpRotY180 = b.tpRotY180;
        this.tpTranslateFirst = b.tpTranslateFirst;
        this.invScale = b.invScale;
        this.invx = b.inv[0]; this.invy = b.inv[1]; this.invz = b.inv[2];
        this.invRotY = b.invRotY;
        this.invCustom = b.invCustom;
        this.invTy = b.invTy;
        this.akimbo = b.akimbo;
        this.tpAkimboNormalBase = b.tpAkimboNormalBase;
        this.tpAkimboTrans = b.tpAkimboTrans;
        this.parts = b.parts;
        this.mirrorPart = b.mirrorPart;
        this.mirrorBase = b.mirrorBase;
        this.otherRotY = b.otherRotY;
        this.loadedPart = b.loadedPart;
    }

    public boolean hasPart(String name) {
        return this.parts == null || Arrays.asList(this.parts).contains(name);
    }

    public Set<String> partSet() {
        return this.parts == null ? Set.of() : Set.copyOf(Arrays.asList(this.parts));
    }

    public static Builder builder(String id, String model, String texture) {
        return new Builder(id, model, texture);
    }

    public static final class Builder {
        private final String id;
        private final String model;
        private final String texture;
        private String textureLeft;
        private String altTexture1;
        private String altTexture2;
        private Kind kind = Kind.STANDARD;
        private float fpZ = 0.875F;
        private float[] aim = new float[6];
        private float fpScale = 0.125F;
        private float fpRotY;
        private float aimRotX;
        private float aimRotZ;
        private float tpScale = 1F;
        private float[] tp = new float[3];
        private boolean tpRotY180;
        private boolean tpTranslateFirst;
        private float invScale = 1F;
        private float[] inv = new float[3];
        private float invRotY = 45F;
        private boolean invCustom;
        private float invTy = 8F;
        private boolean akimbo;
        private boolean tpAkimboNormalBase;
        private float[] tpAkimboTrans;
        private String[] parts;
        private String mirrorPart;
        private String mirrorBase;
        private float otherRotY;
        private String loadedPart;

        private Builder(String id, String model, String texture) {
            this.id = id;
            this.model = model;
            this.texture = texture;
        }

        public Builder texLeft(String tex) { this.textureLeft = tex; return this; }
        public Builder altTextures(String alt1, String alt2) {
            this.altTexture1 = alt1;
            this.altTexture2 = alt2;
            return this;
        }
        public Builder kind(Kind kind) { this.kind = kind; return this; }
        public Builder fpZ(float z) { this.fpZ = z; return this; }
        public Builder aim(float sx, float sy, float sz, float ax, float ay, float az) {
            this.aim = new float[] {sx, sy, sz, ax, ay, az};
            return this;
        }
        public Builder fpScale(float scale) { this.fpScale = scale; return this; }
        public Builder fpRotY(float rotY) { this.fpRotY = rotY; return this; }
        public Builder aimRotX(float rotX) { this.aimRotX = rotX; return this; }
        public Builder aimRotZ(float rotZ) { this.aimRotZ = rotZ; return this; }
        public Builder tp(float scale, float x, float y, float z) {
            this.tpScale = scale;
            this.tp = new float[] {x, y, z};
            return this;
        }
        public Builder tpRotY180() { this.tpRotY180 = true; return this; }
        public Builder tpTranslateFirst() { this.tpTranslateFirst = true; return this; }
        public Builder inv(float scale, float x, float y, float z) {
            this.invScale = scale;
            this.inv = new float[] {x, y, z};
            return this;
        }
        public Builder invRotY(float rotY) { this.invRotY = rotY; return this; }
        public Builder invCustom(float scale, float ty) {
            this.invCustom = true;
            this.invScale = scale;
            this.invTy = ty;
            return this;
        }
        public Builder akimbo() { this.akimbo = true; return this; }
        public Builder tpAkimboNormalBase() { this.tpAkimboNormalBase = true; return this; }
        public Builder tpAkimboTrans(float x, float y, float z) {
            this.tpAkimboTrans = new float[] {x, y, z};
            return this;
        }
        public Builder parts(String... parts) { this.parts = parts; return this; }
        public Builder mirror(String mirrorPart, String basePart) {
            this.mirrorPart = mirrorPart;
            this.mirrorBase = basePart;
            return this;
        }
        public Builder otherRotY(float rotY) { this.otherRotY = rotY; return this; }
        public Builder loadedPart(String part) { this.loadedPart = part; return this; }
        public GunSpec build() { return new GunSpec(this); }
    }
}
