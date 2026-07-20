use crate::hash::*;

fn b_spline(t: f64) -> f64 {
    let t = t.abs();
    if t < 1.0 { t * t * (t * 0.5 - 1.0) + 2.0 / 3.0 }
    else if t < 2.0 { let t2 = 2.0 - t; t2 * t2 * t2 / 6.0 }
    else { 0.0 }
}

pub fn wavelet_noise(x: f64, y: f64, z: f64, seed: i64, octaves: i32, persistence: f64, lacunarity: f64) -> f64 {
    let mut sum = 0.0;
    let mut amp = 1.0;
    let mut freq = 1.0;
    let mut max_val = 0.0;
    let px = x;
    let py = y;
    let pz = z;
    for o in 0..octaves {
        let oct_seed = seed.wrapping_add((o as i64).wrapping_mul(HASH_MAGIC1));
        let xi = floor_to_int(px * freq);
        let yi = floor_to_int(py * freq);
        let zi = floor_to_int(pz * freq);
        let xf = px * freq - xi as f64;
        let yf = py * freq - yi as f64;
        let zf = pz * freq - zi as f64;
        let mut val = 0.0;
        for dz in -1..=2 {
            for dy in -1..=2 {
                for dx in -1..=2 {
                    let (h, _, _) = cell_hash(xi + dx, yi + dy, zi + dz, oct_seed);
                    val += h * b_spline(xf - dx as f64) * b_spline(yf - dy as f64) * b_spline(zf - dz as f64);
                }
            }
        }
        sum += val * amp;
        max_val += amp;
        amp *= persistence;
        freq *= lacunarity;
    }
    clamp(sum / max_val, -1.0, 1.0)
}
