use crate::hash::floor_to_int;
use std::sync::OnceLock;

const PRIME_X: i64 = 0x5205402B9270C86F_u64 as i64;
const PRIME_Y: i64 = 0x598CD327003817B5_u64 as i64;
const PRIME_Z: i64 = 0x5BCC226E9FA0BACB_u64 as i64;
const HASH_MULTIPLIER: i64 = 0x53A3F72DEEC546F5_u64 as i64;
const SEED_FLIP_3D: i64 = -(0x52D547B2E96ED629_i64);

const ROOT3OVER3: f64 = 0.577350269189626;
const ROTATE3_ORTHOGONALIZER: f64 = -0.21132486540518713;
const RSQUARED_3D: f32 = 3.0 / 4.0;

const N_GRADS_3D: usize = 256;

fn gradients_3d() -> &'static [f32; 1024] {
    static GRAD: OnceLock<[f32; 1024]> = OnceLock::new();
    GRAD.get_or_init(|| {
        let n: f64 = 0.2781926117527186;
        let raw: [f64; 192] = [
            2.22474487139,       2.22474487139,      -1.0,                 0.0,
            2.22474487139,       2.22474487139,       1.0,                 0.0,
            3.0862664687972017,  1.1721513422464978,  0.0,                 0.0,
            1.1721513422464978,  3.0862664687972017,  0.0,                 0.0,
           -2.22474487139,       2.22474487139,      -1.0,                 0.0,
           -2.22474487139,       2.22474487139,       1.0,                 0.0,
           -1.1721513422464978,  3.0862664687972017,  0.0,                 0.0,
           -3.0862664687972017,  1.1721513422464978,  0.0,                 0.0,
           -1.0,                -2.22474487139,      -2.22474487139,       0.0,
            1.0,                -2.22474487139,      -2.22474487139,       0.0,
            0.0,                -3.0862664687972017, -1.1721513422464978,  0.0,
            0.0,                -1.1721513422464978, -3.0862664687972017,  0.0,
           -1.0,                -2.22474487139,       2.22474487139,       0.0,
            1.0,                -2.22474487139,       2.22474487139,       0.0,
            0.0,                -1.1721513422464978,  3.0862664687972017,  0.0,
            0.0,                -3.0862664687972017,  1.1721513422464978,  0.0,
           -2.22474487139,      -2.22474487139,      -1.0,                 0.0,
           -2.22474487139,      -2.22474487139,       1.0,                 0.0,
           -3.0862664687972017, -1.1721513422464978,  0.0,                 0.0,
           -1.1721513422464978, -3.0862664687972017,  0.0,                 0.0,
           -2.22474487139,      -1.0,                -2.22474487139,       0.0,
           -2.22474487139,       1.0,                -2.22474487139,       0.0,
           -1.1721513422464978,  0.0,                -3.0862664687972017,  0.0,
           -3.0862664687972017,  0.0,                -1.1721513422464978,  0.0,
           -2.22474487139,      -1.0,                 2.22474487139,       0.0,
           -2.22474487139,       1.0,                 2.22474487139,       0.0,
           -3.0862664687972017,  0.0,                 1.1721513422464978,  0.0,
           -1.1721513422464978,  0.0,                 3.0862664687972017,  0.0,
           -1.0,                 2.22474487139,      -2.22474487139,       0.0,
            1.0,                 2.22474487139,      -2.22474487139,       0.0,
            0.0,                 1.1721513422464978, -3.0862664687972017,  0.0,
            0.0,                 3.0862664687972017, -1.1721513422464978,  0.0,
           -1.0,                 2.22474487139,       2.22474487139,       0.0,
            1.0,                 2.22474487139,       2.22474487139,       0.0,
            0.0,                 3.0862664687972017,  1.1721513422464978,  0.0,
            0.0,                 1.1721513422464978,  3.0862664687972017,  0.0,
            2.22474487139,      -2.22474487139,      -1.0,                 0.0,
            2.22474487139,      -2.22474487139,       1.0,                 0.0,
            1.1721513422464978, -3.0862664687972017,  0.0,                 0.0,
            3.0862664687972017, -1.1721513422464978,  0.0,                 0.0,
            2.22474487139,      -1.0,                -2.22474487139,       0.0,
            2.22474487139,       1.0,                -2.22474487139,       0.0,
            3.0862664687972017,  0.0,                -1.1721513422464978,  0.0,
            1.1721513422464978,  0.0,                -3.0862664687972017,  0.0,
            2.22474487139,      -1.0,                 2.22474487139,       0.0,
            2.22474487139,       1.0,                 2.22474487139,       0.0,
            1.1721513422464978,  0.0,                 3.0862664687972017,  0.0,
            3.0862664687972017,  0.0,                 1.1721513422464978,  0.0,
        ];
        let mut arr = [0.0f32; 1024];
        for i in 0..1024 {
            let j = i % 192;
            arr[i] = (raw[j] / n) as f32;
        }
        arr
    })
}

#[inline]
fn grad(seed: i64, xrvp: i64, yrvp: i64, zrvp: i64, dx: f32, dy: f32, dz: f32) -> f32 {
    let hash = (seed ^ xrvp) ^ (yrvp ^ zrvp);
    let hash = hash.wrapping_mul(HASH_MULTIPLIER);
    let hash = hash ^ ((hash as u64) >> (64 - 8 + 2)) as i64;
    let gi = (hash as usize) & ((N_GRADS_3D - 1) << 2);
    let g = gradients_3d();
    g[gi] * dx + g[gi | 1] * dy + g[gi | 2] * dz
}

fn noise3_unrotated_base(seed: i64, xr: f64, yr: f64, zr: f64) -> f32 {
    let xrb = floor_to_int(xr);
    let yrb = floor_to_int(yr);
    let zrb = floor_to_int(zr);
    let xi = (xr - xrb as f64) as f32;
    let yi = (yr - yrb as f64) as f32;
    let zi = (zr - zrb as f64) as f32;

    let xrbp = xrb as i64 * PRIME_X;
    let yrbp = yrb as i64 * PRIME_Y;
    let zrbp = zrb as i64 * PRIME_Z;
    let seed2 = seed ^ SEED_FLIP_3D;

    let xn = (-0.5f32 - xi) as i32;
    let yn = (-0.5f32 - yi) as i32;
    let zn = (-0.5f32 - zi) as i32;

    let x0 = xi + xn as f32;
    let y0 = yi + yn as f32;
    let z0 = zi + zn as f32;
    let a0 = RSQUARED_3D - x0 * x0 - y0 * y0 - z0 * z0;
    let mut value = (a0 * a0) * (a0 * a0) * grad(seed,
        xrbp + (xn as i64 & PRIME_X), yrbp + (yn as i64 & PRIME_Y), zrbp + (zn as i64 & PRIME_Z), x0, y0, z0);

    let x1 = xi - 0.5;
    let y1 = yi - 0.5;
    let z1 = zi - 0.5;
    let a1 = RSQUARED_3D - x1 * x1 - y1 * y1 - z1 * z1;
    value += (a1 * a1) * (a1 * a1) * grad(seed2,
        xrbp + PRIME_X, yrbp + PRIME_Y, zrbp + PRIME_Z, x1, y1, z1);

    let xaf0 = ((xn | 1) << 1) as f32 * x1;
    let yaf0 = ((yn | 1) << 1) as f32 * y1;
    let zaf0 = ((zn | 1) << 1) as f32 * z1;
    let xaf1 = (-2 - (xn << 2)) as f32 * x1 - 1.0;
    let yaf1 = (-2 - (yn << 2)) as f32 * y1 - 1.0;
    let zaf1 = (-2 - (zn << 2)) as f32 * z1 - 1.0;

    let mut skip5 = false;
    let a2 = xaf0 + a0;
    if a2 > 0.0 {
        let x2 = x0 - (xn | 1) as f32;
        let y2 = y0;
        let z2 = z0;
        value += (a2 * a2) * (a2 * a2) * grad(seed,
            xrbp + (!xn as i64 & PRIME_X), yrbp + (yn as i64 & PRIME_Y), zrbp + (zn as i64 & PRIME_Z), x2, y2, z2);
    } else {
        let a3 = yaf0 + zaf0 + a0;
        if a3 > 0.0 {
            let x3 = x0;
            let y3 = y0 - (yn | 1) as f32;
            let z3 = z0 - (zn | 1) as f32;
            value += (a3 * a3) * (a3 * a3) * grad(seed,
                xrbp + (xn as i64 & PRIME_X), yrbp + (!yn as i64 & PRIME_Y), zrbp + (!zn as i64 & PRIME_Z), x3, y3, z3);
        }

        let a4 = xaf1 + a1;
        if a4 > 0.0 {
            let x4 = (xn | 1) as f32 + x1;
            let y4 = y1;
            let z4 = z1;
            value += (a4 * a4) * (a4 * a4) * grad(seed2,
                xrbp + (xn as i64 & (PRIME_X.wrapping_mul(2))), yrbp + PRIME_Y, zrbp + PRIME_Z, x4, y4, z4);
            skip5 = true;
        }
    }

    let mut skip9 = false;
    let a6 = yaf0 + a0;
    if a6 > 0.0 {
        let x6 = x0;
        let y6 = y0 - (yn | 1) as f32;
        let z6 = z0;
        value += (a6 * a6) * (a6 * a6) * grad(seed,
            xrbp + (xn as i64 & PRIME_X), yrbp + (!yn as i64 & PRIME_Y), zrbp + (zn as i64 & PRIME_Z), x6, y6, z6);
    } else {
        let a7 = xaf0 + zaf0 + a0;
        if a7 > 0.0 {
            let x7 = x0 - (xn | 1) as f32;
            let y7 = y0;
            let z7 = z0 - (zn | 1) as f32;
            value += (a7 * a7) * (a7 * a7) * grad(seed,
                xrbp + (!xn as i64 & PRIME_X), yrbp + (yn as i64 & PRIME_Y), zrbp + (!zn as i64 & PRIME_Z), x7, y7, z7);
        }

        let a8 = yaf1 + a1;
        if a8 > 0.0 {
            let x8 = x1;
            let y8 = (yn | 1) as f32 + y1;
            let z8 = z1;
            value += (a8 * a8) * (a8 * a8) * grad(seed2,
                xrbp + PRIME_X, yrbp + (yn as i64 & (PRIME_Y.wrapping_mul(2))), zrbp + PRIME_Z, x8, y8, z8);
            skip9 = true;
        }
    }

    let mut skip_d = false;
    let aa = zaf0 + a0;
    if aa > 0.0 {
        let xa = x0;
        let ya = y0;
        let za = z0 - (zn | 1) as f32;
        value += (aa * aa) * (aa * aa) * grad(seed,
            xrbp + (xn as i64 & PRIME_X), yrbp + (yn as i64 & PRIME_Y), zrbp + (!zn as i64 & PRIME_Z), xa, ya, za);
    } else {
        let ab = xaf0 + yaf0 + a0;
        if ab > 0.0 {
            let xb = x0 - (xn | 1) as f32;
            let yb = y0 - (yn | 1) as f32;
            let zb = z0;
            value += (ab * ab) * (ab * ab) * grad(seed,
                xrbp + (!xn as i64 & PRIME_X), yrbp + (!yn as i64 & PRIME_Y), zrbp + (zn as i64 & PRIME_Z), xb, yb, zb);
        }

        let ac = zaf1 + a1;
        if ac > 0.0 {
            let xc = x1;
            let yc = y1;
            let zc = (zn | 1) as f32 + z1;
            value += (ac * ac) * (ac * ac) * grad(seed2,
                xrbp + PRIME_X, yrbp + PRIME_Y, zrbp + (zn as i64 & (PRIME_Z.wrapping_mul(2))), xc, yc, zc);
            skip_d = true;
        }
    }

    if !skip5 {
        let a5 = yaf1 + zaf1 + a1;
        if a5 > 0.0 {
            let x5 = x1;
            let y5 = (yn | 1) as f32 + y1;
            let z5 = (zn | 1) as f32 + z1;
            value += (a5 * a5) * (a5 * a5) * grad(seed2,
                xrbp + PRIME_X, yrbp + (yn as i64 & (PRIME_Y.wrapping_mul(2))), zrbp + (zn as i64 & (PRIME_Z.wrapping_mul(2))), x5, y5, z5);
        }
    }

    if !skip9 {
        let a9 = xaf1 + zaf1 + a1;
        if a9 > 0.0 {
            let x9 = (xn | 1) as f32 + x1;
            let y9 = y1;
            let z9 = (zn | 1) as f32 + z1;
            value += (a9 * a9) * (a9 * a9) * grad(seed2,
                xrbp + (xn as i64 & (PRIME_X.wrapping_mul(2))), yrbp + PRIME_Y, zrbp + (zn as i64 & (PRIME_Z.wrapping_mul(2))), x9, y9, z9);
        }
    }

    if !skip_d {
        let ad = xaf1 + yaf1 + a1;
        if ad > 0.0 {
            let xd = (xn | 1) as f32 + x1;
            let yd = (yn | 1) as f32 + y1;
            let zd = z1;
            value += (ad * ad) * (ad * ad) * grad(seed2,
                xrbp + (xn as i64 & (PRIME_X.wrapping_mul(2))), yrbp + (yn as i64 & (PRIME_Y.wrapping_mul(2))), zrbp + PRIME_Z, xd, yd, zd);
        }
    }

    value
}

pub fn simplex_noise(x: f64, y: f64, z: f64, seed: i64) -> f32 {
    let xy = x + y;
    let s2 = xy * ROTATE3_ORTHOGONALIZER;
    let zz = z * ROOT3OVER3;
    let xr = x + s2 + zz;
    let yr = y + s2 + zz;
    let zr = xy * (-ROOT3OVER3) + zz;

    noise3_unrotated_base(seed, xr, yr, zr)
}
