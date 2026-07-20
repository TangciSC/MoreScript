pub const HASH_MAGIC1: i64 = 0x9E3779B97F4A7C15u64 as i64;
pub const HASH_MAGIC2: i64 = 0xC6A4A7935BD1E995u64 as i64;
pub const HASH_MAGIC3: i64 = 6364136223846793005;
pub const HASH_MAGIC4: i64 = 1442695040888963407;
pub const HASH_MAGIC5: i64 = 0x6C62272E07BB0143;
pub const HASH_MASK: i64 = 0x7FFFFFFFFFFFFFFF;
pub const HASH_NORM: f64 = 1.0 / (0x7FFFFFFFFFFFFFFF_i64 as f64);
pub const CELL_NORM: f64 = 1.0 / 65536.0;

#[inline]
fn mix64(x: i64) -> i64 {
    let mut x = x;
    x = (x ^ (x as u64 >> 30) as i64).wrapping_mul(0xBF58476D1CE4E5B9u64 as i64);
    x = (x ^ (x as u64 >> 27) as i64).wrapping_mul(0x94D049BB133111EBu64 as i64);
    x = x ^ (x as u64 >> 31) as i64;
    x
}

#[inline]
pub fn hash(x: f64, y: f64, z: f64, seed: i64) -> f64 {
    let v = x * 127.1 + y * 311.7 + z * 74.7;
    let mut xi = v.to_bits() as i64;
    xi ^= seed.wrapping_mul(HASH_MAGIC1);
    xi = mix64(xi);
    if xi == 0 {
        xi = HASH_MAGIC3;
    }
    (xi & HASH_MASK) as f64 * HASH_NORM
}

#[inline]
pub fn hash33(x: f64, y: f64, z: f64, seed: i64) -> (f64, f64, f64) {
    let gx = hash(x + 0.1, y, z, seed) * 2.0 - 1.0;
    let gy = hash(x, y + 0.1, z, seed) * 2.0 - 1.0;
    let gz = hash(x, y, z + 0.1, seed) * 2.0 - 1.0;
    let l = (gx * gx + gy * gy + gz * gz).sqrt();
    if l < 0.001 {
        (gx, gy, gz)
    } else {
        (gx / l, gy / l, gz / l)
    }
}

#[inline]
pub fn cell_hash(cx: i32, cy: i32, cz: i32, seed: i64) -> (f64, f64, f64) {
    let mut h = (cx as i64).wrapping_mul(HASH_MAGIC1)
        ^ (cy as i64).wrapping_mul(HASH_MAGIC2)
        ^ (cz as i64).wrapping_mul(HASH_MAGIC3)
        ^ seed;
    h ^= (h as u64 >> 33) as i64;
    h = h.wrapping_mul(HASH_MAGIC4);
    h ^= (h as u64 >> 29) as i64;
    h = h.wrapping_mul(HASH_MAGIC5);
    h ^= (h as u64 >> 27) as i64;
    if h == 0 {
        h = HASH_MAGIC3;
    }
    let a = (h & 0xFFFF) as f64 * CELL_NORM;
    let b = ((h >> 16) & 0xFFFF) as f64 * CELL_NORM;
    let c = ((h >> 32) & 0xFFFF) as f64 * CELL_NORM;
    (a, b, c)
}

#[inline]
pub fn floor_to_int(v: f64) -> i32 {
    let i = v as i32;
    if v < i as f64 { i - 1 } else { i }
}

#[inline]
pub fn smootherstep(t: f64) -> f64 {
    t * t * t * (t * (t * 6.0 - 15.0) + 10.0)
}

#[inline]
pub fn mix(a: f64, b: f64, t: f64) -> f64 {
    a + (b - a) * t
}

#[inline]
pub fn clamp(v: f64, lo: f64, hi: f64) -> f64 {
    if v < lo { lo } else if v > hi { hi } else { v }
}
