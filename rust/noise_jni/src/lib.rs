use jni::JNIEnv;
use jni::objects::JClass;
use jni::sys::*;

use noise_lib::noise::perlin::perlin_noise;
use noise_lib::noise::simplex::simplex_noise;
use noise_lib::noise::white::white_noise;
use noise_lib::noise::cellular::worley::worley_noise;
use noise_lib::noise::cellular::voronoi::voronoi_edge;
use noise_lib::noise::spectral::gabor::gabor_noise;
use noise_lib::noise::spectral::wavelet::wavelet_noise;
use noise_lib::noise::spectral::blue::blue_noise;
use noise_lib::noise::spectral::lattice::lattice_convolution;
use noise_lib::noise::spectral::phasor::phasor_noise;
use noise_lib::noise::spectral::pink::pink_noise;
use noise_lib::noise::fbm::{fbm_noise, domain_warp_noise, curl_noise};

#[no_mangle]
pub extern "system" fn Java_com_morescript_api_noise_ffi_NativeNoise_perlinNoise(
    _env: JNIEnv, _class: JClass, x: jdouble, y: jdouble, z: jdouble, seed: jlong,
) -> jdouble {
    perlin_noise(x, y, z, seed)
}

#[no_mangle]
pub extern "system" fn Java_com_morescript_api_noise_ffi_NativeNoise_simplexNoise(
    _env: JNIEnv, _class: JClass, x: jdouble, y: jdouble, z: jdouble, seed: jlong,
) -> jdouble {
    simplex_noise(x, y, z, seed).mul_add(0.5, 0.5) as jdouble
}

#[no_mangle]
pub extern "system" fn Java_com_morescript_api_noise_ffi_NativeNoise_whiteNoise(
    _env: JNIEnv, _class: JClass, x: jdouble, y: jdouble, z: jdouble, seed: jlong,
) -> jdouble {
    white_noise(x, y, z, seed)
}

#[no_mangle]
pub extern "system" fn Java_com_morescript_api_noise_ffi_NativeNoise_worleyNoise(
    _env: JNIEnv, _class: JClass,
    x: jdouble, y: jdouble, z: jdouble, seed: jlong,
    freq: jdouble, w1: jdouble, w2: jdouble, w3: jdouble, jitter: jdouble,
) -> jdouble {
    worley_noise(x, y, z, seed, freq, w1, w2, w3, jitter)
}

#[no_mangle]
pub extern "system" fn Java_com_morescript_api_noise_ffi_NativeNoise_voronoiEdgeNoise(
    _env: JNIEnv, _class: JClass,
    x: jdouble, y: jdouble, z: jdouble, seed: jlong, jitter: jdouble,
) -> jdouble {
    voronoi_edge(x, y, z, seed, jitter)
}

#[no_mangle]
pub extern "system" fn Java_com_morescript_api_noise_ffi_NativeNoise_gaborNoise(
    _env: JNIEnv, _class: JClass,
    x: jdouble, y: jdouble, z: jdouble, seed: jlong,
    freq: jdouble, aniso: jdouble, dir: jdouble, kernel_width: jdouble,
) -> jdouble {
    gabor_noise(x, y, z, seed, freq, aniso, dir, kernel_width)
}

#[no_mangle]
pub extern "system" fn Java_com_morescript_api_noise_ffi_NativeNoise_waveletNoise(
    _env: JNIEnv, _class: JClass,
    x: jdouble, y: jdouble, z: jdouble, seed: jlong,
    octaves: jint, persistence: jdouble, lacunarity: jdouble,
) -> jdouble {
    wavelet_noise(x, y, z, seed, octaves, persistence, lacunarity)
}

#[no_mangle]
pub extern "system" fn Java_com_morescript_api_noise_ffi_NativeNoise_blueNoise(
    _env: JNIEnv, _class: JClass,
    x: jdouble, y: jdouble, z: jdouble, seed: jlong, radius: jdouble,
) -> jdouble {
    blue_noise(x, y, z, seed, radius)
}

#[no_mangle]
pub extern "system" fn Java_com_morescript_api_noise_ffi_NativeNoise_latticeConvolutionNoise(
    _env: JNIEnv, _class: JClass,
    x: jdouble, y: jdouble, z: jdouble, seed: jlong,
    cell_size: jdouble, k_radius: jdouble, k_count: jint,
) -> jdouble {
    lattice_convolution(x, y, z, seed, cell_size, k_radius, k_count)
}

#[no_mangle]
pub extern "system" fn Java_com_morescript_api_noise_ffi_NativeNoise_phasorNoise(
    _env: JNIEnv, _class: JClass,
    x: jdouble, y: jdouble, z: jdouble, seed: jlong,
    count: jint, freq: jdouble, aniso: jdouble, spiral: jdouble,
) -> jdouble {
    phasor_noise(x, y, z, seed, count, freq, aniso, spiral)
}

#[no_mangle]
pub extern "system" fn Java_com_morescript_api_noise_ffi_NativeNoise_pinkNoise(
    _env: JNIEnv, _class: JClass,
    x: jdouble, y: jdouble, z: jdouble, seed: jlong, beta: jdouble,
) -> jdouble {
    pink_noise(x, y, z, seed, beta)
}

#[no_mangle]
pub extern "system" fn Java_com_morescript_api_noise_ffi_NativeNoise_fbmNoise(
    _env: JNIEnv, _class: JClass,
    x: jdouble, y: jdouble, z: jdouble, seed: jlong,
    noise_type: jint, octaves: jint,
    persistence: jdouble, lacunarity: jdouble, style: jint,
) -> jdouble {
    fbm_noise(x, y, z, seed, noise_type, octaves, persistence, lacunarity, style)
}

#[no_mangle]
pub extern "system" fn Java_com_morescript_api_noise_ffi_NativeNoise_domainWarpNoise(
    _env: JNIEnv, _class: JClass,
    x: jdouble, y: jdouble, z: jdouble, seed: jlong,
    noise_type: jint, freq: jdouble, strength: jdouble,
) -> jdouble {
    domain_warp_noise(x, y, z, seed, noise_type, freq, strength)
}

#[no_mangle]
pub extern "system" fn Java_com_morescript_api_noise_ffi_NativeNoise_curlNoise(
    _env: JNIEnv, _class: JClass,
    x: jdouble, y: jdouble, z: jdouble, seed: jlong,
    noise_type: jint, freq: jdouble,
    out: *mut jdouble,
) {
    let (vx, vy, vz) = curl_noise(x, y, z, seed, noise_type, freq);
    unsafe {
        *out = vx;
        *out.offset(1) = vy;
        *out.offset(2) = vz;
    }
}
