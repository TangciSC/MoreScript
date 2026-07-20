use crate::hash::*;
use crate::noise::perlin::perlin_noise;
use crate::noise::simplex::simplex_noise;
use crate::noise::white::white_noise;
use crate::noise::cellular::worley::worley_noise;

// Noise type enum matching Java NativeNoise constants
// 0=Perlin, 1=Simplex, 2=White, 3=Worley
const NOISE_PERLIN: i32 = 0;
const NOISE_SIMPLEX: i32 = 1;
const NOISE_WHITE: i32 = 2;
const NOISE_WORLEY: i32 = 3;

fn call_noise(noise_type: i32, x: f64, y: f64, z: f64, seed: i64) -> f64 {
    match noise_type {
        NOISE_PERLIN => perlin_noise(x, y, z, seed).mul_add(0.5, 0.5),
        NOISE_SIMPLEX => simplex_noise(x, y, z, seed).mul_add(0.5, 0.5) as f64,
        NOISE_WHITE => white_noise(x, y, z, seed),
        NOISE_WORLEY => worley_noise(x, y, z, seed, 1.0, 1.0, 0.5, 0.25, 1.0),
        _ => simplex_noise(x, y, z, seed) as f64,
    }
}

pub fn fbm_noise(
    x: f64, y: f64, z: f64, seed: i64,
    noise_type: i32, octaves: i32,
    persistence: f64, lacunarity: f64,
    style: i32,
) -> f64 {
    let mut sum = 0.0;
    let mut amp = 1.0;
    let mut freq = 1.0;
    let mut max_val = 0.0;
    for i in 0..octaves {
        let os = seed.wrapping_add((i as i64).wrapping_mul(HASH_MAGIC1));
        let n = call_noise(noise_type, x * freq, y * freq, z * freq, os);
        let v = match style {
            1 => n.mul_add(2.0, -1.0).abs(),
            2 => 1.0 - n.mul_add(2.0, -1.0).abs(),
            _ => n,
        };
        sum += v * amp;
        max_val += amp;
        amp *= persistence;
        freq *= lacunarity;
    }
    clamp(if max_val == 0.0 { 0.5 } else { sum / max_val }, 0.0, 1.0)
}

pub fn domain_warp_noise(
    x: f64, y: f64, z: f64, seed: i64,
    noise_type: i32, freq: f64, strength: f64,
) -> f64 {
    let os = seed.wrapping_mul(HASH_MAGIC1);
    let wx = call_noise(noise_type, y * freq, z * freq, x * freq, os + 1) * strength;
    let wy = call_noise(noise_type, z * freq, x * freq, y * freq, os + 2) * strength;
    let wz = call_noise(noise_type, x * freq, y * freq, z * freq, os + 3) * strength;
    call_noise(noise_type, x * freq + wx, y * freq + wy, z * freq + wz, os)
}

pub fn curl_noise(
    x: f64, y: f64, z: f64, seed: i64,
    noise_type: i32, freq: f64,
) -> (f64, f64, f64) {
    let eps = 0.01;
    let os = seed.wrapping_mul(HASH_MAGIC1);
    let x0 = call_noise(noise_type, (x + eps) * freq, y * freq, z * freq, os);
    let x1 = call_noise(noise_type, (x - eps) * freq, y * freq, z * freq, os);
    let y0 = call_noise(noise_type, x * freq, (y + eps) * freq, z * freq, os);
    let y1 = call_noise(noise_type, x * freq, (y - eps) * freq, z * freq, os);
    let z0 = call_noise(noise_type, x * freq, y * freq, (z + eps) * freq, os);
    let z1 = call_noise(noise_type, x * freq, y * freq, (z - eps) * freq, os);
    let vx = (y1 - y0) - (z1 - z0);
    let vy = (z1 - z0) - (x1 - x0);
    let vz = (x1 - x0) - (y1 - y0);
    let l = (vx * vx + vy * vy + vz * vz).sqrt().max(0.001);
    (vx / l, vy / l, vz / l)
}
