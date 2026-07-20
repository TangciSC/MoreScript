use crate::hash::*;

pub fn lattice_convolution(x: f64, y: f64, z: f64, seed: i64, cell_size: f64, k_radius: f64, k_count: i32) -> f64 {
    let px = x / cell_size;
    let py = y / cell_size;
    let pz = z / cell_size;
    let xi = floor_to_int(px);
    let yi = floor_to_int(py);
    let zi = floor_to_int(pz);
    let xf = px - xi as f64;
    let yf = py - yi as f64;
    let zf = pz - zi as f64;
    let k2 = -1.0 / (2.0 * k_radius * k_radius);
    let mut sum = 0.0;
    let mut wsum = 0.0;
    let r = k_radius.ceil() as i32;
    for dz in -r..=r {
        for dy in -r..=r {
            for dx in -r..=r {
                for k in 0..k_count {
                    let (hx, hy, hz) = cell_hash(xi + dx, yi + dy, zi + dz,
                        seed.wrapping_add(k as i64));
                    let sx = xf - (dx as f64 + hx * 2.0 - 1.0);
                    let sy = yf - (dy as f64 + hy * 2.0 - 1.0);
                    let sz = zf - (dz as f64 + hz * 2.0 - 1.0);
                    let d2 = sx * sx + sy * sy + sz * sz;
                    let w = (d2 * k2).exp();
                    let (n, _, _) = cell_hash(xi + dx, yi + dy, zi + dz,
                        seed.wrapping_add(k as i64 + 12345));
                    sum += n * w;
                    wsum += w;
                }
            }
        }
    }
    if wsum == 0.0 { 0.5 } else { clamp(sum / wsum * 0.5 + 0.5, 0.0, 1.0) }
}
