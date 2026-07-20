use crate::hash::*;

pub fn worley_noise(x: f64, y: f64, z: f64, seed: i64, freq: f64, w1: f64, w2: f64, w3: f64, jitter: f64) -> f64 {
    let px = x * freq;
    let py = y * freq;
    let pz = z * freq;
    let xi = floor_to_int(px);
    let yi = floor_to_int(py);
    let zi = floor_to_int(pz);
    let mut f1 = f64::MAX;
    let mut f2 = f64::MAX;
    let mut f3 = f64::MAX;
    for dz in -1..=1 {
        for dy in -1..=1 {
            for dx in -1..=1 {
                let cx = xi + dx;
                let cy = yi + dy;
                let cz = zi + dz;
                let (hx, hy, hz) = cell_hash(cx, cy, cz, seed);
                let sx = dx as f64 + hx * jitter - (px - xi as f64);
                let sy = dy as f64 + hy * jitter - (py - yi as f64);
                let sz = dz as f64 + hz * jitter - (pz - zi as f64);
                let d = (sx * sx + sy * sy + sz * sz).sqrt();
                if d < f1 { f3 = f2; f2 = f1; f1 = d; }
                else if d < f2 { f3 = f2; f2 = d; }
                else if d < f3 { f3 = d; }
            }
        }
    }
    let sum = w1 + w2 + w3;
    if sum == 0.0 { f1 } else { (f1 * w1 + f2 * w2 + f3 * w3) / sum }
}
