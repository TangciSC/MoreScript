use crate::hash::*;

pub fn blue_noise(x: f64, y: f64, z: f64, seed: i64, radius: f64) -> f64 {
    let xi = floor_to_int(x);
    let yi = floor_to_int(y);
    let zi = floor_to_int(z);
    let xf = x - xi as f64;
    let yf = y - yi as f64;
    let zf = z - zi as f64;
    let mut best = f64::MAX;
    for dz in -2..=2 {
        for dy in -2..=2 {
            for dx in -2..=2 {
                let (hx, hy, hz) = cell_hash(xi + dx, yi + dy, zi + dz, seed);
                let sx = dx as f64 + hx - xf;
                let sy = dy as f64 + hy - yf;
                let sz = dz as f64 + hz - zf;
                let d = (sx * sx + sy * sy + sz * sz).sqrt();
                if d < best { best = d; }
            }
        }
    }
    let r = radius * 0.5;
    clamp(1.0 - best / r, 0.0, 1.0)
}
