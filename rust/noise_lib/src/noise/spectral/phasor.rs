use crate::hash::*;
use std::f64::consts::PI;

pub fn phasor_noise(x: f64, y: f64, z: f64, seed: i64, count: i32, freq: f64, aniso: f64, spiral: f64) -> f64 {
    let mut re = 0.0;
    let mut im = 0.0;
    for i in 0..count {
        let fi = freq * (i as f64 + 1.0);
        let (hx, _hy, _hz) = cell_hash(floor_to_int(x * fi), floor_to_int(y * fi), floor_to_int(z * fi), seed + i as i64);
        let phase = (x * fi + y * aniso * fi + z * fi + hx * PI * 2.0 + spiral * i as f64) * 2.0 * PI;
        let amp = 1.0 / (i as f64 + 1.0).sqrt();
        re += phase.cos() * amp;
        im += phase.sin() * amp;
    }
    let mag = (re * re + im * im).sqrt();
    clamp(mag / (count as f64).sqrt(), 0.0, 1.0)
}
