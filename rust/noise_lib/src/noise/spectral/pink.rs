use crate::hash::*;

pub fn pink_noise(x: f64, y: f64, z: f64, seed: i64, beta: f64) -> f64 {
    let octaves = 8;
    let mut sum = 0.0;
    let mut max_val = 0.0;
    for o in 0..octaves {
        let freq = (1 << o) as f64;
        let amp = 1.0 / freq.powf(beta);
        let os = seed.wrapping_add((o as i64).wrapping_mul(1234567));
        let n = hash(x * freq, y * freq, z * freq, os);
        sum += n * amp;
        max_val += amp;
    }
    clamp(sum / max_val, 0.0, 1.0)
}
