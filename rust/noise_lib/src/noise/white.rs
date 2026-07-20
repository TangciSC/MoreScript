use crate::hash::hash;

pub fn white_noise(x: f64, y: f64, z: f64, seed: i64) -> f64 {
    hash(x, y, z, seed)
}
