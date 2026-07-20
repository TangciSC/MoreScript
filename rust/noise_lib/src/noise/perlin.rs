use crate::hash::*;

const DEFAULT_FREQ: f64 = 0.1;

#[inline]
fn grad_dot((gx, gy, gz): (f64, f64, f64), dx: f64, dy: f64, dz: f64) -> f64 {
    gx * dx + gy * dy + gz * dz
}

pub fn perlin_noise(px: f64, py: f64, pz: f64, seed: i64) -> f64 {
    let px = px * DEFAULT_FREQ;
    let py = py * DEFAULT_FREQ;
    let pz = pz * DEFAULT_FREQ;

    let x0 = floor_to_int(px);
    let y0 = floor_to_int(py);
    let z0 = floor_to_int(pz);
    let x1 = x0 + 1;
    let y1 = y0 + 1;
    let z1 = z0 + 1;

    let fx = px - x0 as f64;
    let fy = py - y0 as f64;
    let fz = pz - z0 as f64;

    let sx = smootherstep(fx);
    let sy = smootherstep(fy);
    let sz = smootherstep(fz);

    let ix0 = x0 as f64;
    let iy0 = y0 as f64;
    let iz0 = z0 as f64;
    let ix1 = x1 as f64;
    let iy1 = y1 as f64;
    let iz1 = z1 as f64;

    let n000 = grad_dot(hash33(ix0, iy0, iz0, seed), fx, fy, fz);
    let n100 = grad_dot(hash33(ix1, iy0, iz0, seed), fx - 1.0, fy, fz);
    let n010 = grad_dot(hash33(ix0, iy1, iz0, seed), fx, fy - 1.0, fz);
    let n110 = grad_dot(hash33(ix1, iy1, iz0, seed), fx - 1.0, fy - 1.0, fz);
    let n001 = grad_dot(hash33(ix0, iy0, iz1, seed), fx, fy, fz - 1.0);
    let n101 = grad_dot(hash33(ix1, iy0, iz1, seed), fx - 1.0, fy, fz - 1.0);
    let n011 = grad_dot(hash33(ix0, iy1, iz1, seed), fx, fy - 1.0, fz - 1.0);
    let n111 = grad_dot(hash33(ix1, iy1, iz1, seed), fx - 1.0, fy - 1.0, fz - 1.0);

    let vx00 = mix(n000, n100, sx);
    let vx10 = mix(n010, n110, sx);
    let vy0 = mix(vx00, vx10, sy);

    let vx01 = mix(n001, n101, sx);
    let vx11 = mix(n011, n111, sx);
    let vy1 = mix(vx01, vx11, sy);

    mix(vy0, vy1, sz)
}
