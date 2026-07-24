use jni::JNIEnv;
use jni::objects::{JClass, JIntArray, JDoubleArray, ReleaseMode};
use jni::sys::*;

use voxel_lib::{voxelize, voxelize_extrusion, voxelize_surface};

#[no_mangle]
pub extern "system" fn Java_com_morescript_api_mesh_ffi_NativeMesh_voxelize(
    mut env: JNIEnv,
    _class: JClass,
    vertices: jdoubleArray,
    faces: jintArray,
    min_x: jint,
    min_y: jint,
    min_z: jint,
    max_x: jint,
    max_y: jint,
    max_z: jint,
    convex: jboolean,
    use_slabs: jboolean,
    use_stairs: jboolean,
    use_trapdoors: jboolean,
    use_pistons: jboolean,
    use_walls: jboolean,
    use_panes: jboolean,
    use_daylight_detectors: jboolean,
    voxel_eps: jfloat,
) -> jintArray {
    let verts_array = unsafe { JDoubleArray::from_raw(vertices) };
    let faces_array = unsafe { JIntArray::from_raw(faces) };

    let verts_data = {
        let verts = unsafe { env.get_array_elements_critical(&verts_array, ReleaseMode::NoCopyBack) }
            .expect("Failed to get vertices array");
        verts.as_ref().to_vec()
    };

    let faces_data = {
        let faces = unsafe { env.get_array_elements_critical(&faces_array, ReleaseMode::NoCopyBack) }
            .expect("Failed to get faces array");
        faces.as_ref().to_vec()
    };

    let result = voxelize(
        &verts_data, &faces_data,
        min_x, min_y, min_z, max_x, max_y, max_z,
        convex != 0, use_slabs != 0, use_stairs != 0, use_trapdoors != 0, use_pistons != 0, use_walls != 0, use_panes != 0,
        use_daylight_detectors != 0,
        voxel_eps,
    );

    let out = env.new_int_array(result.len() as i32).expect("Failed to create output array");
    env.set_int_array_region(&out, 0, &result).expect("Failed to set output array");
    out.into_raw()
}

#[no_mangle]
pub extern "system" fn Java_com_morescript_api_mesh_ffi_NativeMesh_voxelizeExtrusion(
    mut env: JNIEnv,
    _class: JClass,
    poly_xz: jdoubleArray,
    bottom_y: jdouble,
    top_y: jdouble,
    min_x: jint,
    min_y: jint,
    min_z: jint,
    max_x: jint,
    max_y: jint,
    max_z: jint,
    use_slabs: jboolean,
    use_stairs: jboolean,
    use_trapdoors: jboolean,
    use_pistons: jboolean,
    use_walls: jboolean,
    use_panes: jboolean,
    use_daylight_detectors: jboolean,
    voxel_eps: jfloat,
) -> jintArray {
    let poly_array = unsafe { JDoubleArray::from_raw(poly_xz) };
    let poly_data = {
        let poly = unsafe { env.get_array_elements_critical(&poly_array, ReleaseMode::NoCopyBack) }
            .expect("Failed to get polygon array");
        poly.as_ref().to_vec()
    };

    let result = voxelize_extrusion(
        &poly_data,
        bottom_y, top_y,
        min_x, min_y, min_z, max_x, max_y, max_z,
        use_slabs != 0, use_stairs != 0, use_trapdoors != 0,
        use_pistons != 0, use_walls != 0, use_panes != 0,
        use_daylight_detectors != 0,
        voxel_eps,
    );

    let out = env.new_int_array(result.len() as i32).expect("Failed to create output array");
    env.set_int_array_region(&out, 0, &result).expect("Failed to set output array");
    out.into_raw()
}

#[no_mangle]
pub extern "system" fn Java_com_morescript_api_mesh_ffi_NativeMesh_voxelizeSurface(
    mut env: JNIEnv,
    _class: JClass,
    top_verts: jdoubleArray,
    top_faces: jintArray,
    thickness: jdouble,
    min_x: jint,
    min_y: jint,
    min_z: jint,
    max_x: jint,
    max_y: jint,
    max_z: jint,
    use_slabs: jboolean,
    use_stairs: jboolean,
    use_trapdoors: jboolean,
    use_pistons: jboolean,
    use_walls: jboolean,
    use_panes: jboolean,
    use_daylight_detectors: jboolean,
    voxel_eps: jfloat,
) -> jintArray {
    let tv_array = unsafe { JDoubleArray::from_raw(top_verts) };
    let tf_array = unsafe { JIntArray::from_raw(top_faces) };

    let tv_data = {
        let tv = unsafe {
            env.get_array_elements_critical(&tv_array, ReleaseMode::NoCopyBack)
        }
        .expect("Failed to get top verts array");
        tv.as_ref().to_vec()
    };
    let tf_data = {
        let tf = unsafe {
            env.get_array_elements_critical(&tf_array, ReleaseMode::NoCopyBack)
        }
        .expect("Failed to get top faces array");
        tf.as_ref().to_vec()
    };

    let result = voxelize_surface(
        &tv_data,
        &tf_data,
        thickness,
        min_x,
        min_y,
        min_z,
        max_x,
        max_y,
        max_z,
        use_slabs != 0,
        use_stairs != 0,
        use_trapdoors != 0,
        use_pistons != 0,
        use_walls != 0,
        use_panes != 0,
        use_daylight_detectors != 0,
        voxel_eps,
    );

    let out = env
        .new_int_array(result.len() as i32)
        .expect("Failed to create output array");
    env.set_int_array_region(&out, 0, &result)
        .expect("Failed to set output array");
    out.into_raw()
}
