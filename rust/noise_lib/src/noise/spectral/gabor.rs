use crate::hash::*;
use std::f64::consts::PI;

pub fn gabor_noise(x: f64, y: f64, z: f64, seed: i64, freq: f64, aniso: f64, dir: f64, kernel_width: f64) -> f64 {
    let xi = floor_to_int(x * freq);
    let yi = floor_to_int(y * freq);
    let zi = floor_to_int(z * freq);
    let xf = x * freq - xi as f64;
    let yf = y * freq - yi as f64;
    let zf = z * freq - zi as f64;
    let mut sum = 0.0;
    let mut weight_sum = 0.0;
    let k2 = -1.0 / (2.0 * kernel_width * kernel_width);
    for dz in -1..=1 {
        for dy in -1..=1 {
            for dx in -1..=1 {
                let (hx, hy, hz) = cell_hash(xi + dx, yi + dy, zi + dz, seed);
                let sx = xf - (dx as f64 + hx);
                let sy = yf - (dy as f64 + hy);
                let sz = zf - (dz as f64 + hz);
                let dist2 = sx * sx * aniso + sy * sy + sz * sz;
                let weight = (dist2 * k2).exp();
                let phase = (sx * dir.cos() + sz * dir.sin()) * 2.0 * PI;
                sum += weight * phase.cos();
                weight_sum += weight;
            }
        }
    }
    if weight_sum == 0.0 { 0.5 } else { clamp(sum / weight_sum * 0.5 + 0.5, 0.0, 1.0) }
}
