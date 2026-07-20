use crate::hash::*;

pub fn voronoi_edge(x: f64, y: f64, z: f64, seed: i64, jitter: f64) -> f64 {
    let xi = floor_to_int(x);
    let yi = floor_to_int(y);
    let zi = floor_to_int(z);
    let xf = x - xi as f64;
    let yf = y - yi as f64;
    let zf = z - zi as f64;
    let mut d0 = f64::MAX;
    let mut d1 = f64::MAX;
    for dz in -1..=1 {
        for dy in -1..=1 {
            for dx in -1..=1 {
                let cx = xi + dx;
                let cy = yi + dy;
                let cz = zi + dz;
                let (hx, hy, hz) = cell_hash(cx, cy, cz, seed);
                let sx = dx as f64 + (hx * 2.0 - 1.0) * jitter - xf;
                let sy = dy as f64 + (hy * 2.0 - 1.0) * jitter - yf;
                let sz = dz as f64 + (hz * 2.0 - 1.0) * jitter - zf;
                let d = (sx * sx + sy * sy + sz * sz).sqrt();
                if d < d0 { d1 = d0; d0 = d; }
                else if d < d1 { d1 = d; }
            }
        }
    }
    (d1 - d0).max(0.0).min(1.0)
}
