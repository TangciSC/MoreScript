#![allow(dead_code)]
use rayon::prelude::*;
use std::cell::RefCell;
use std::time::Instant;

thread_local! {
    static PREFSUM_BUF: RefCell<Vec<i32>> = RefCell::new(Vec::new());
}

// Variant type ID protocol. MUST match VoxelBlockStates.java (same constant names).
// [0]=full, [1,2]=slabs, [3..26]=stairs, [27..32]=trapdoors,
// [33..38]=pistons, [39..53]=walls, [54..68]=panes, [69]=daylight_detector.
pub const TYPE_FULL: i32 = 0;
pub const SLAB_START: i32 = 1;
pub const STAIR_START: i32 = 3;
pub const TRAPDOOR_START: i32 = 27;
pub const PISTON_START: i32 = 33;
pub const WALL_START: i32 = 39;
pub const PANE_START: i32 = 54;
pub const TYPE_DAYLIGHT_DETECTOR: i32 = 69;
pub const TYPE_COUNT: usize = 70;

pub struct Vertex {
    pub x: f64,
    pub y: f64,
    pub z: f64,
}

pub struct FaceIdx {
    pub v0: usize,
    pub v1: usize,
    pub v2: usize,
}

struct FaceNorm {
    v0_idx: usize,
    nx: f64,
    ny: f64,
    nz: f64,
    len: f64,
    penalty: f32,
}

const COS_45: f64 = 0.7071067811865476;

struct ConvexData {
    nx: Vec<f64>,
    ny: Vec<f64>,
    nz: Vec<f64>,
    d0: Vec<f64>,
    inv_len: Vec<f64>,
    penalty: Vec<f32>,
}

struct Aabb {
    min_x: f64, min_y: f64, min_z: f64,
    max_x: f64, max_y: f64, max_z: f64,
}

struct BvhNode {
    bounds: Aabb,
    left: Option<Box<BvhNode>>,
    right: Option<Box<BvhNode>>,
    faces: Option<Vec<usize>>,
}

pub struct Bvh {
    root: BvhNode,
}

fn build_face_norms(vertices: &[Vertex], face_indices: &[FaceIdx]) -> Vec<FaceNorm> {
    face_indices
        .iter()
        .map(|f| {
            let v0 = &vertices[f.v0];
            let v1 = &vertices[f.v1];
            let v2 = &vertices[f.v2];
            let e1x = v1.x - v0.x; let e1y = v1.y - v0.y; let e1z = v1.z - v0.z;
            let e2x = v2.x - v0.x; let e2y = v2.y - v0.y; let e2z = v2.z - v0.z;
            let nx = e1y * e2z - e1z * e2y;
            let ny = e1z * e2x - e1x * e2z;
            let nz = e1x * e2y - e1y * e2x;
            let len = (nx * nx + ny * ny + nz * nz).sqrt();
            let ny_ratio = if len > 0.0 { (ny / len).abs() } else { 0.0 };
            let penalty = if ny_ratio >= COS_45 {
                1.0
            } else {
                (1.0 + (COS_45 - ny_ratio) / COS_45) as f32
            };
            FaceNorm { v0_idx: f.v0, nx, ny, nz, len, penalty }
        })
        .collect()
}

fn build_convex_data(vertices: &[Vertex], face_indices: &[FaceIdx]) -> ConvexData {
    let n = face_indices.len();
    let mut nx = Vec::with_capacity(n);
    let mut ny = Vec::with_capacity(n);
    let mut nz = Vec::with_capacity(n);
    let mut d0 = Vec::with_capacity(n);
    let mut inv_len = Vec::with_capacity(n);
    let mut penalty = Vec::with_capacity(n);

    for f in face_indices {
        let v0 = &vertices[f.v0];
        let v1 = &vertices[f.v1];
        let v2 = &vertices[f.v2];
        let e1x = v1.x - v0.x; let e1y = v1.y - v0.y; let e1z = v1.z - v0.z;
        let e2x = v2.x - v0.x; let e2y = v2.y - v0.y; let e2z = v2.z - v0.z;
        let nx_v = e1y * e2z - e1z * e2y;
        let ny_v = e1z * e2x - e1x * e2z;
        let nz_v = e1x * e2y - e1y * e2x;
        let len_sq = nx_v * nx_v + ny_v * ny_v + nz_v * nz_v;
        let len = len_sq.sqrt();
        let inv_l = if len > 0.0 { 1.0 / len } else { 1.0 };
        let d0_v = -(nx_v * v0.x + ny_v * v0.y + nz_v * v0.z);
        let ny_ratio = if len > 0.0 { (ny_v * inv_l).abs() } else { 0.0 };
        let pen = if ny_ratio >= COS_45 {
            1.0
        } else {
            (1.0 + (COS_45 - ny_ratio) / COS_45) as f32
        };

        nx.push(nx_v);
        ny.push(ny_v);
        nz.push(nz_v);
        d0.push(d0_v);
        inv_len.push(inv_l);
        penalty.push(pen);
    }

    ConvexData { nx, ny, nz, d0, inv_len, penalty }
}

fn find_slab_penalty_fast(cd: &ConvexData, cx: f64, cy: f64, cz: f64) -> f32 {
    let mut min_dist = f64::MAX;
    let mut best_penalty: f32 = 1.0;
    for i in 0..cd.nx.len() {
        let dist = (cd.nx[i] * cx + cd.ny[i] * cy + cd.nz[i] * cz + cd.d0[i]).abs() * cd.inv_len[i];
        if dist < min_dist {
            min_dist = dist;
            best_penalty = cd.penalty[i];
        }
    }
    best_penalty
}

fn find_slab_penalty(vertices: &[Vertex], norms: &[FaceNorm], cx: f64, cy: f64, cz: f64) -> f32 {
    let mut min_dist = f64::MAX;
    let mut best_penalty: f32 = 1.0;
    for n in norms {
        let v0 = &vertices[n.v0_idx];
        let dx = cx - v0.x; let dy = cy - v0.y; let dz = cz - v0.z;
        let dist = if n.len > 0.0 {
            (dx * n.nx + dy * n.ny + dz * n.nz).abs() / n.len
        } else {
            0.0
        };
        if dist < min_dist { min_dist = dist; best_penalty = n.penalty; }
    }
    best_penalty
}

fn test_inside_convex_fast(cd: &ConvexData, px: f64, py: f64, pz: f64) -> bool {
    let eps = 1e-8;
    for i in 0..cd.nx.len() {
        if cd.nx[i] * px + cd.ny[i] * py + cd.nz[i] * pz + cd.d0[i] > eps {
            return false;
        }
    }
    true
}

fn ray_triangle_intersect(
    orig: (f64, f64, f64), dir: (f64, f64, f64),
    v0: &Vertex, v1: &Vertex, v2: &Vertex,
) -> bool {
    let eps = 1e-10;
    let e1x = v1.x - v0.x; let e1y = v1.y - v0.y; let e1z = v1.z - v0.z;
    let e2x = v2.x - v0.x; let e2y = v2.y - v0.y; let e2z = v2.z - v0.z;
    let px = dir.1 * e2z - dir.2 * e2y;
    let py = dir.2 * e2x - dir.0 * e2z;
    let pz = dir.0 * e2y - dir.1 * e2x;
    let det = e1x * px + e1y * py + e1z * pz;
    if det > -eps && det < eps { return false; }
    let inv = 1.0 / det;
    let tx = orig.0 - v0.x; let ty = orig.1 - v0.y; let tz = orig.2 - v0.z;
    let u = (tx * px + ty * py + tz * pz) * inv;
    if u < 0.0 || u > 1.0 { return false; }
    let qx = ty * e1z - tz * e1y;
    let qy = tz * e1x - tx * e1z;
    let qz = tx * e1y - ty * e1x;
    let v = (dir.0 * qx + dir.1 * qy + dir.2 * qz) * inv;
    if v < 0.0 || u + v > 1.0 { return false; }
    let t = (e2x * qx + e2y * qy + e2z * qz) * inv;
    t > eps
}

fn test_inside_general_raw(vertices: &[Vertex], face_indices: &[FaceIdx], px: f64, py: f64, pz: f64) -> bool {
    let dirs = [(1.0, 0.0, 0.0), (0.0, 1.0, 0.0), (0.0, 0.0, 1.0)];
    let mut inside_votes = 0u8;
    let mut outside_votes = 0u8;
    for dir in dirs {
        let hits: u32 = face_indices.iter()
            .filter(|f| {
                let v0 = &vertices[f.v0]; let v1 = &vertices[f.v1]; let v2 = &vertices[f.v2];
                ray_triangle_intersect((px, py, pz), dir, v0, v1, v2)
            })
            .count() as u32;
        if hits % 2 == 1 { inside_votes += 1; }
        else { outside_votes += 1; }
        if inside_votes >= 2 { return true; }
        if outside_votes >= 2 { return false; }
    }
    inside_votes >= 2
}

fn test_inside(vertices: &[Vertex], face_indices: &[FaceIdx], px: f64, py: f64, pz: f64, cd: Option<&ConvexData>, bvh: Option<&Bvh>) -> bool {
    if let Some(cd) = cd {
        test_inside_convex_fast(cd, px, py, pz)
    } else if let Some(b) = bvh {
        test_inside_bvh(b, vertices, face_indices, px, py, pz)
    } else {
        test_inside_general_raw(vertices, face_indices, px, py, pz)
    }
}

impl Bvh {
    pub fn build(vertices: &[Vertex], face_indices: &[FaceIdx]) -> Self {
        let all: Vec<usize> = (0..face_indices.len()).collect();
        let root = Self::build_node(vertices, face_indices, &all);
        Bvh { root }
    }

    fn build_node(vertices: &[Vertex], face_indices: &[FaceIdx], faces: &[usize]) -> BvhNode {
        let mut min_x = f64::MAX; let mut min_y = f64::MAX; let mut min_z = f64::MAX;
        let mut max_x = f64::MIN; let mut max_y = f64::MIN; let mut max_z = f64::MIN;
        for &fi in faces {
            let f = &face_indices[fi];
            for vi in &[f.v0, f.v1, f.v2] {
                let v = &vertices[*vi];
                min_x = min_x.min(v.x); min_y = min_y.min(v.y); min_z = min_z.min(v.z);
                max_x = max_x.max(v.x); max_y = max_y.max(v.y); max_z = max_z.max(v.z);
            }
        }
        let bounds = Aabb { min_x, min_y, min_z, max_x, max_y, max_z };

        if faces.len() <= 4 {
            return BvhNode { bounds, left: None, right: None, faces: Some(faces.to_vec()) };
        }

        let dx = max_x - min_x; let dy = max_y - min_y; let dz = max_z - min_z;
        let (axis, mid) = if dx >= dy && dx >= dz {
            (0u8, (min_x + max_x) / 2.0)
        } else if dy >= dz {
            (1u8, (min_y + max_y) / 2.0)
        } else {
            (2u8, (min_z + max_z) / 2.0)
        };

        let mut left_faces = Vec::with_capacity(faces.len());
        let mut right_faces = Vec::with_capacity(faces.len());
        for &fi in faces {
            let f = &face_indices[fi];
            let cx = (vertices[f.v0].x + vertices[f.v1].x + vertices[f.v2].x) / 3.0;
            let cy = (vertices[f.v0].y + vertices[f.v1].y + vertices[f.v2].y) / 3.0;
            let cz = (vertices[f.v0].z + vertices[f.v1].z + vertices[f.v2].z) / 3.0;
            let val = match axis { 0 => cx, 1 => cy, _ => cz };
            if val < mid { left_faces.push(fi); } else { right_faces.push(fi); }
        }

        if left_faces.is_empty() || right_faces.is_empty() {
            return BvhNode { bounds, left: None, right: None, faces: Some(faces.to_vec()) };
        }

        BvhNode {
            bounds,
            left: Some(Box::new(Self::build_node(vertices, face_indices, &left_faces))),
            right: Some(Box::new(Self::build_node(vertices, face_indices, &right_faces))),
            faces: None,
        }
    }
}

fn ray_aabb(
    origin: (f64, f64, f64), inv_dir: (f64, f64, f64), aabb: &Aabb,
) -> bool {
    let t1 = (aabb.min_x - origin.0) * inv_dir.0;
    let t2 = (aabb.max_x - origin.0) * inv_dir.0;
    let mut t_min = t1.min(t2);
    let mut t_max = t1.max(t2);

    let t1 = (aabb.min_y - origin.1) * inv_dir.1;
    let t2 = (aabb.max_y - origin.1) * inv_dir.1;
    t_min = t_min.max(t1.min(t2));
    t_max = t_max.min(t1.max(t2));

    let t1 = (aabb.min_z - origin.2) * inv_dir.2;
    let t2 = (aabb.max_z - origin.2) * inv_dir.2;
    t_min = t_min.max(t1.min(t2));
    t_max = t_max.min(t1.max(t2));

    t_max >= t_min.max(0.0)
}

fn ray_bvh(
    bvh: &Bvh, vertices: &[Vertex], face_indices: &[FaceIdx],
    origin: (f64, f64, f64), dir: (f64, f64, f64),
) -> u32 {
    let inv_dir = (1.0 / dir.0, 1.0 / dir.1, 1.0 / dir.2);
    let mut hits: u32 = 0;
    let mut stack: Vec<&BvhNode> = Vec::with_capacity(32);
    stack.push(&bvh.root);

    while let Some(node) = stack.pop() {
        if !ray_aabb(origin, inv_dir, &node.bounds) { continue; }

        if let Some(faces) = &node.faces {
            for &fi in faces {
                let f = &face_indices[fi];
                if ray_triangle_intersect(origin, dir, &vertices[f.v0], &vertices[f.v1], &vertices[f.v2]) {
                    hits += 1;
                }
            }
        } else {
            stack.push(node.right.as_ref().unwrap());
            stack.push(node.left.as_ref().unwrap());
        }
    }
    hits
}

fn test_inside_bvh(
    bvh: &Bvh, vertices: &[Vertex], face_indices: &[FaceIdx],
    px: f64, py: f64, pz: f64,
) -> bool {
    let dirs = [(1.0, 0.0, 0.0), (0.0, 1.0, 0.0), (0.0, 0.0, 1.0)];
    let mut inside_votes = 0u8;
    let mut outside_votes = 0u8;
    for dir in dirs {
        let hits = ray_bvh(bvh, vertices, face_indices, (px, py, pz), dir);
        if hits % 2 == 1 { inside_votes += 1; }
        else { outside_votes += 1; }
        if inside_votes >= 2 { return true; }
        if outside_votes >= 2 { return false; }
    }
    inside_votes >= 2
}

fn test_inside_bvh4(
    bvh: &Bvh, vertices: &[Vertex], face_indices: &[FaceIdx],
    positions: &[(f64, f64, f64); 4],
) -> [bool; 4] {
    let dirs = [(1.0, 0.0, 0.0), (0.0, 1.0, 0.0), (0.0, 0.0, 1.0)];
    let mut votes = [0u8; 4];
    let mut active = [true; 4];
    let mut pending = 4u8;

    for (di, dir) in dirs.iter().enumerate() {
        let remaining_dirs = (2 - di) as u8;
        for p in 0..4 {
            if !active[p] { continue; }
            let hits = ray_bvh(bvh, vertices, face_indices, positions[p], *dir);
            if hits % 2 == 1 { votes[p] += 1; }
            if votes[p] >= 2 {
                active[p] = false;
                pending -= 1;
            } else if votes[p] + remaining_dirs < 2 {
                active[p] = false;
                pending -= 1;
            }
        }
        if pending == 0 { break; }
    }
    let mut results = [false; 4];
    for p in 0..4 {
        results[p] = votes[p] >= 2;
    }
    results
}

fn shell_count(vertices: &[Vertex], face_indices: &[FaceIdx], bx: i32, by: i32, bz: i32, cd: Option<&ConvexData>, bvh: Option<&Bvh>) -> i32 {
    if let Some(cd) = cd {
        let corners = [
            (0, 0, 0), (1, 0, 0), (0, 1, 0), (0, 0, 1),
            (1, 1, 0), (1, 0, 1), (0, 1, 1), (1, 1, 1),
        ];
        let mut all_in = true;
        for &(di, dj, dk) in &corners {
            let cx = bx as f64 + di as f64;
            let cy = by as f64 + dj as f64;
            let cz = bz as f64 + dk as f64;
            if !test_inside_convex_fast(cd, cx, cy, cz) {
                all_in = false;
                break;
            }
        }
        if all_in { return 56; }
    }

    let mut first: Option<bool> = None;
    let mut inside: i32 = 0;
    for i in 0i32..4 {
        let vx = bx as f64 + (i as f64 + 0.5) / 4.0;
        for j in 0i32..4 {
            let vy = by as f64 + (j as f64 + 0.5) / 4.0;
            for k in 0i32..4 {
                if i >= 1 && i < 3 && j >= 1 && j < 3 && k >= 1 && k < 3 { continue; }
                let vz = bz as f64 + (k as f64 + 0.5) / 4.0;
                let ins = test_inside(vertices, face_indices, vx, vy, vz, cd, bvh);
                if ins { inside += 1; }
                match first {
                    None => first = Some(ins),
                    Some(v) if v != ins => return 1,
                    _ => {}
                }
            }
        }
    }
    inside
}

const WALL_TOTAL: usize = 15;
const PANE_TOTAL: usize = 15;

const SLOT_PATS: [[bool; 4]; 15] = [
    [false, false, false, false],
    [false, true,  false, false],
    [true,  false, false, false],
    [false, false, false, true],
    [false, false, true,  false],
    [true,  true,  false, false],
    [false, false, true,  true],
    [false, true,  false, true],
    [false, true,  true,  false],
    [true,  false, false, true],
    [true,  false, true,  false],
    [true,  true,  false, true],
    [true,  true,  true,  false],
    [false, true,  true,  true],
    [true,  false, true,  true],
];

fn slotted_total(pat: usize, center_lo: i32, center_hi: i32, r: i32) -> i32 {
    let pat = &SLOT_PATS[pat];
    let i_lo = if pat[0] { 0 } else { center_lo * r / 16 };
    let i_hi = if pat[1] { r } else { (center_hi + 1) * r / 16 };
    let k_lo = if pat[3] { 0 } else { center_lo * r / 16 };
    let k_hi = if pat[2] { r } else { (center_hi + 1) * r / 16 };
    (i_hi - i_lo) * r * (k_hi - k_lo)
}

fn precompute_totals() -> [[i32; TYPE_COUNT]; 3] {
    let mut totals = [[0i32; TYPE_COUNT]; 3];
    for (ri, &r) in [16i32, 32, 64].iter().enumerate() {
        totals[ri][TYPE_FULL as usize] = r * r * r;
        totals[ri][1] = r * (r / 2) * r;
        totals[ri][2] = r * (r / 2) * r;
        for t in 3..=10 {
            totals[ri][t] = r * r * r * 3 / 4;
        }
        for t in 11..=18 {
            totals[ri][t] = r * r * r * 7 / 8;
        }
        for t in 19..=26 {
            totals[ri][t] = r * r * r * 5 / 8;
        }
        for t in 27..=32 {
            totals[ri][t] = r * r * r * 3 / 16;
        }
        for t in 33..=38 {
            totals[ri][t] = r * r * r * 3 / 4;
        }
        for wt in 0..WALL_TOTAL {
            totals[ri][WALL_START as usize + wt] = slotted_total(wt, 5, 10, r);
        }
        for pt in 0..PANE_TOTAL {
            totals[ri][PANE_START as usize + pt] = slotted_total(pt, 7, 8, r);
        }
        totals[ri][TYPE_DAYLIGHT_DETECTOR as usize] = r * (6 * r / 16) * r;
    }
    totals
}

struct PrefSum3D {
    s: Vec<i32>,
    res: i32,
    stride_x: usize,
    stride_y: usize,
    stride_z: usize,
}

impl PrefSum3D {
    fn from_inside(
        vertices: &[Vertex], face_indices: &[FaceIdx],
        bx: i32, by: i32, bz: i32, res: i32,
        cd: Option<&ConvexData>, bvh: Option<&Bvh>,
    ) -> Self {
        let n = res as usize;
        let stride_z = 1usize;
        let stride_y = n + 1;
        let stride_x = (n + 1) * (n + 1);
        let total = (n + 1) * (n + 1) * (n + 1);

        let mut s = PREFSUM_BUF.with(|buf| {
            let mut v = buf.borrow_mut();
            v.clear();
            v.resize(total, 0);
            std::mem::take(&mut *v)
        });

        if cd.is_some() || bvh.is_none() {
            for i in 0..res {
                let vx = bx as f64 + (i as f64 + 0.5) / res as f64;
                let ix = (i as usize + 1) * stride_x;
                for j in 0..res {
                    let vy = by as f64 + (j as f64 + 0.5) / res as f64;
                    let ixy = ix + (j as usize + 1) * stride_y;
                    for k in 0..res {
                        let vz = bz as f64 + (k as f64 + 0.5) / res as f64;
                        let val = if test_inside(vertices, face_indices, vx, vy, vz, cd, bvh) { 1 } else { 0 };
                        let idx = ixy + (k as usize + 1);
                        let da = s[idx - stride_x]; let db = s[idx - stride_y]; let dc = s[idx - 1];
                        let dab = s[idx - stride_x - stride_y];
                        let dac = s[idx - stride_x - 1];
                        let dbc = s[idx - stride_y - 1];
                        let dabc = s[idx - stride_x - stride_y - 1];
                        s[idx] = val + da + db + dc - dab - dac - dbc + dabc;
                    }
                }
            }
        } else {
            let b = bvh.unwrap();
            let mut raw = vec![false; n * n * n];
            for i in 0..res as usize {
                let vx = bx as f64 + (i as f64 + 0.5) / res as f64;
                for j in 0..res as usize {
                    let vy = by as f64 + (j as f64 + 0.5) / res as f64;
                    let offset = (i * n + j) * n;
                    let mut k = 0usize;
                    while k + 3 < n {
                        let positions = [
                            (vx, vy, bz as f64 + (k as f64 + 0.5) / res as f64),
                            (vx, vy, bz as f64 + ((k + 1) as f64 + 0.5) / res as f64),
                            (vx, vy, bz as f64 + ((k + 2) as f64 + 0.5) / res as f64),
                            (vx, vy, bz as f64 + ((k + 3) as f64 + 0.5) / res as f64),
                        ];
                        let results = test_inside_bvh4(b, vertices, face_indices, &positions);
                        for q in 0..4 {
                            raw[offset + k + q] = results[q];
                        }
                        k += 4;
                    }
                    for k2 in k..n {
                        let vz = bz as f64 + (k2 as f64 + 0.5) / res as f64;
                        raw[offset + k2] = test_inside_bvh(b, vertices, face_indices, vx, vy, vz);
                    }
                }
            }
            for i in 0..res {
                let ix = (i as usize + 1) * stride_x;
                for j in 0..res {
                    let ixy = ix + (j as usize + 1) * stride_y;
                    for k in 0..res {
                        let val = if raw[(i as usize * n + j as usize) * n + k as usize] { 1 } else { 0 };
                        let idx = ixy + (k as usize + 1);
                        let da = s[idx - stride_x]; let db = s[idx - stride_y]; let dc = s[idx - 1];
                        let dab = s[idx - stride_x - stride_y];
                        let dac = s[idx - stride_x - 1];
                        let dbc = s[idx - stride_y - 1];
                        let dabc = s[idx - stride_x - stride_y - 1];
                        s[idx] = val + da + db + dc - dab - dac - dbc + dabc;
                    }
                }
            }
        }
        PrefSum3D { s, res, stride_x, stride_y, stride_z }
    }

    #[inline(always)]
    fn query(&self, x0: i32, x1: i32, y0: i32, y1: i32, z0: i32, z1: i32) -> i32 {
        let x1c = x1.min(self.res) as usize;
        let y1c = y1.min(self.res) as usize;
        let z1c = z1.min(self.res) as usize;
        let x0c = x0.max(0) as usize;
        let y0c = y0.max(0) as usize;
        let z0c = z0.max(0) as usize;
        let i111 = x1c * self.stride_x + y1c * self.stride_y + z1c * self.stride_z;
        let i110 = x1c * self.stride_x + y1c * self.stride_y + z0c * self.stride_z;
        let i101 = x1c * self.stride_x + y0c * self.stride_y + z1c * self.stride_z;
        let i011 = x0c * self.stride_x + y1c * self.stride_y + z1c * self.stride_z;
        let i100 = x1c * self.stride_x + y0c * self.stride_y + z0c * self.stride_z;
        let i010 = x0c * self.stride_x + y1c * self.stride_y + z0c * self.stride_z;
        let i001 = x0c * self.stride_x + y0c * self.stride_y + z1c * self.stride_z;
        let i000 = x0c * self.stride_x + y0c * self.stride_y + z0c * self.stride_z;
        self.s[i111] - self.s[i110] - self.s[i101] - self.s[i011]
            + self.s[i100] + self.s[i010] + self.s[i001] - self.s[i000]
    }

    fn from_inside_deep(
        vertices: &[Vertex], face_indices: &[FaceIdx],
        bx: i32, by: i32, bz: i32,
        target_res: i32, base_res: i32, deep: &[u8],
        cd: Option<&ConvexData>, bvh: Option<&Bvh>,
    ) -> Self {
        let n = target_res as usize;
        let stride_z = 1usize;
        let stride_y = n + 1;
        let stride_x = (n + 1) * (n + 1);
        let total = (n + 1) * (n + 1) * (n + 1);
        let mut s = PREFSUM_BUF.with(|buf| {
            let mut v = buf.borrow_mut();
            v.clear();
            v.resize(total, 0);
            std::mem::take(&mut *v)
        });
        let scale = target_res / base_res;

        if cd.is_some() || bvh.is_none() {
            for i in 0..target_res {
                let vx = bx as f64 + (i as f64 + 0.5) / target_res as f64;
                let ix = (i as usize + 1) * stride_x;
                let pi = (i / scale) as usize;
                for j in 0..target_res {
                    let vy = by as f64 + (j as f64 + 0.5) / target_res as f64;
                    let ixy = ix + (j as usize + 1) * stride_y;
                    let pj = (j / scale) as usize;
                    for k in 0..target_res {
                        let pk = (k / scale) as usize;
                        let d = deep[pi * 256 + pj * 16 + pk];
                        let val = if d == 1 { 1 }
                            else if d == 2 { 0 }
                            else {
                                let vz = bz as f64 + (k as f64 + 0.5) / target_res as f64;
                                if test_inside(vertices, face_indices, vx, vy, vz, cd, bvh) { 1 } else { 0 }
                            };
                        let idx = ixy + (k as usize + 1);
                        let da = s[idx - stride_x]; let db = s[idx - stride_y]; let dc = s[idx - 1];
                        let dab = s[idx - stride_x - stride_y];
                        let dac = s[idx - stride_x - 1];
                        let dbc = s[idx - stride_y - 1];
                        let dabc = s[idx - stride_x - stride_y - 1];
                        s[idx] = val + da + db + dc - dab - dac - dbc + dabc;
                    }
                }
            }
        } else {
            let b = bvh.unwrap();
            for i in 0..target_res {
                let vx = bx as f64 + (i as f64 + 0.5) / target_res as f64;
                let ix = (i as usize + 1) * stride_x;
                let pi = (i / scale) as usize;
                for j in 0..target_res {
                    let vy = by as f64 + (j as f64 + 0.5) / target_res as f64;
                    let ixy = ix + (j as usize + 1) * stride_y;
                    let pj = (j / scale) as usize;
                    let mut k = 0i32;
                    while k + 3 < target_res {
                        let d0_v = deep[pi * 256 + pj * 16 + (k / scale) as usize];
                        let d1 = deep[pi * 256 + pj * 16 + ((k + 1) / scale) as usize];
                        let d2 = deep[pi * 256 + pj * 16 + ((k + 2) / scale) as usize];
                        let d3 = deep[pi * 256 + pj * 16 + ((k + 3) / scale) as usize];
                        let need = [d0_v == 0, d1 == 0, d2 == 0, d3 == 0];
                        let any_need = need[0] || need[1] || need[2] || need[3];

                        let results = if any_need {
                            test_inside_bvh4(b, vertices, face_indices, &[
                                (vx, vy, bz as f64 + (k as f64 + 0.5) / target_res as f64),
                                (vx, vy, bz as f64 + ((k + 1) as f64 + 0.5) / target_res as f64),
                                (vx, vy, bz as f64 + ((k + 2) as f64 + 0.5) / target_res as f64),
                                (vx, vy, bz as f64 + ((k + 3) as f64 + 0.5) / target_res as f64),
                            ])
                        } else { [false; 4] };

                        for q in 0i32..4 {
                            let dq = deep[pi * 256 + pj * 16 + ((k + q) / scale) as usize];
                            let val = if dq == 1 { 1 } else if dq == 2 { 0 } else { if results[q as usize] { 1 } else { 0 } };
                            let idx = ixy + ((k + q) as usize + 1);
                            let da = s[idx - stride_x]; let db = s[idx - stride_y]; let dc = s[idx - 1];
                            let dab = s[idx - stride_x - stride_y];
                            let dac = s[idx - stride_x - 1];
                            let dbc = s[idx - stride_y - 1];
                            let dabc = s[idx - stride_x - stride_y - 1];
                            s[idx] = val + da + db + dc - dab - dac - dbc + dabc;
                        }
                        k += 4;
                    }
                    for k2 in k..target_res {
                        let pk = (k2 / scale) as usize;
                        let d = deep[pi * 256 + pj * 16 + pk];
                        let val = if d == 1 { 1 }
                            else if d == 2 { 0 }
                            else {
                                let vz = bz as f64 + (k2 as f64 + 0.5) / target_res as f64;
                                if test_inside(vertices, face_indices, vx, vy, vz, cd, bvh) { 1 } else { 0 }
                            };
                        let idx = ixy + (k2 as usize + 1);
                        let da = s[idx - stride_x]; let db = s[idx - stride_y]; let dc = s[idx - 1];
                        let dab = s[idx - stride_x - stride_y];
                        let dac = s[idx - stride_x - 1];
                        let dbc = s[idx - stride_y - 1];
                        let dabc = s[idx - stride_x - stride_y - 1];
                        s[idx] = val + da + db + dc - dab - dac - dbc + dabc;
                    }
                }
            }
        }
        PrefSum3D { s, res: target_res, stride_x, stride_y, stride_z }
    }
}

fn pick_variant(
    vertices: &[Vertex], face_indices: &[FaceIdx], norms: &[FaceNorm],
    x: i32, y: i32, z: i32,
    cd: Option<&ConvexData>, bvh: Option<&Bvh>,
    use_slabs: bool, use_stairs: bool, use_trapdoors: bool, use_pistons: bool, use_walls: bool, use_panes: bool,
    use_daylight_detectors: bool,
    precomputed_totals: &[[i32; TYPE_COUNT]; 3],
    voxel_eps: f32,
) -> Option<(i32, i32)> {
    let cx = x as f64 + 0.5; let cy = y as f64 + 0.5; let cz = z as f64 + 0.5;
    let slab_penalty = if let Some(cd) = cd {
        find_slab_penalty_fast(cd, cx, cy, cz)
    } else {
        find_slab_penalty(vertices, norms, cx, cy, cz)
    };
    let wall_allowed = slab_penalty > 1.01;

    let mut active: Vec<i32> = (0i32..TYPE_COUNT as i32).filter(|&ty| {
        ty == TYPE_FULL
            || (ty >= SLAB_START && ty < STAIR_START && use_slabs)
            || (ty >= STAIR_START && ty < TRAPDOOR_START && use_stairs)
            || (ty >= TRAPDOOR_START && ty < PISTON_START && use_trapdoors)
            || (ty >= PISTON_START && ty < WALL_START && use_pistons)
            || (ty >= WALL_START && ty < PANE_START && use_walls && wall_allowed)
            || (ty >= PANE_START && use_panes)
            || (ty == TYPE_DAYLIGHT_DETECTOR && use_daylight_detectors)
    }).collect();

    let mut deep_map: Option<Vec<u8>> = None;

    for (ri, &r) in [16i32, 32, 64].iter().enumerate() {
        let totals_at_res = &precomputed_totals[ri];

        let ps = if r == 16 || deep_map.is_none() {
            let ps = PrefSum3D::from_inside(vertices, face_indices, x, y, z, r, cd, bvh);
            if r == 16 {
                let mut raw = [false; 4096];
                for i in 0usize..16 {
                    for j in 0usize..16 {
                        for k in 0usize..16 {
                            raw[(i * 16 + j) * 16 + k] = ps.query(i as i32, i as i32 + 1, j as i32, j as i32 + 1, k as i32, k as i32 + 1) == 1;
                        }
                    }
                }
                let mut deep = vec![0u8; 4096];
                for i in 0usize..16 {
                    for j in 0usize..16 {
                        for k in 0usize..16 {
                            let idx = (i * 16 + j) * 16 + k;
                            let is_inside = raw[idx];
                            if i > 0 && i < 15 && j > 0 && j < 15 && k > 0 && k < 15 {
                                let mut all_same = true;
                                'nb: for di in -1isize..=1 {
                                    for dj in -1isize..=1 {
                                        for dk in -1isize..=1 {
                                            if di == 0 && dj == 0 && dk == 0 { continue; }
                                            let ni = ((i as isize) + di) as usize;
                                            let nj = ((j as isize) + dj) as usize;
                                            let nk = ((k as isize) + dk) as usize;
                                            if raw[(ni * 16 + nj) * 16 + nk] != is_inside {
                                                all_same = false;
                                                break 'nb;
                                            }
                                        }
                                    }
                                }
                                if all_same {
                                    deep[idx] = if is_inside { 1 } else { 2 };
                                }
                            }
                        }
                    }
                }
                deep_map = Some(deep);
            }
            ps
        } else {
            PrefSum3D::from_inside_deep(vertices, face_indices, x, y, z, r, 16, deep_map.as_ref().unwrap(), cd, bvh)
        };

        let h = r / 2;
        let full = ps.query(0, r, 0, r, 0, r);
        let fill_pct = (full as i64 * 100 / totals_at_res[TYPE_FULL as usize] as i64) as i32;

        let mut scores: Vec<(i32, f32, i32)> = Vec::with_capacity(active.len());
        for &ty in &active {
            let inside = match ty {
                0 => full,
                1 => ps.query(0, r, 0, h, 0, r),
                2 => ps.query(0, r, h, r, 0, r),
                3 => ps.query(0, r, 0, h, 0, h) + ps.query(0, r, 0, r, h, r),
                4 => ps.query(0, r, 0, h, h, r) + ps.query(0, r, 0, r, 0, h),
                5 => ps.query(0, r, h, r, 0, h) + ps.query(0, r, 0, r, h, r),
                6 => ps.query(0, r, h, r, h, r) + ps.query(0, r, 0, r, 0, h),
                7 => ps.query(h, r, 0, h, 0, r) + ps.query(0, h, 0, r, 0, r),
                8 => ps.query(0, h, 0, h, 0, r) + ps.query(h, r, 0, r, 0, r),
                9 => ps.query(h, r, h, r, 0, r) + ps.query(0, h, 0, r, 0, r),
                10 => ps.query(0, h, h, r, 0, r) + ps.query(h, r, 0, r, 0, r),
                11 => full - ps.query(0, h, h, r, 0, h),
                12 => full - ps.query(h, r, h, r, h, r),
                13 => full - ps.query(0, h, h, r, h, r),
                14 => full - ps.query(h, r, h, r, 0, h),
                15 => full - ps.query(0, h, 0, h, 0, h),
                16 => full - ps.query(h, r, 0, h, h, r),
                17 => full - ps.query(0, h, 0, h, h, r),
                18 => full - ps.query(h, r, 0, h, 0, h),
                19 => ps.query(h, r, 0, h, h, r) + ps.query(0, r, h, r, 0, r),
                20 => ps.query(0, h, 0, h, 0, h) + ps.query(0, r, h, r, 0, r),
                21 => ps.query(0, h, 0, h, h, r) + ps.query(0, r, h, r, 0, r),
                22 => ps.query(h, r, 0, h, 0, h) + ps.query(0, r, h, r, 0, r),
                23 => ps.query(0, r, 0, h, 0, r) + ps.query(h, r, h, r, h, r),
                24 => ps.query(0, r, 0, h, 0, r) + ps.query(0, h, h, r, 0, h),
                25 => ps.query(0, r, 0, h, 0, r) + ps.query(0, h, h, r, h, r),
                26 => ps.query(0, r, 0, h, 0, r) + ps.query(h, r, h, r, 0, h),
                27 => ps.query(0, r, 0, r * 3 / 16, 0, r),
                28 => ps.query(0, r, r - r * 3 / 16, r, 0, r),
                29 => ps.query(r - r * 3 / 16, r, 0, r, 0, r),
                30 => ps.query(0, r * 3 / 16, 0, r, 0, r),
                31 => ps.query(0, r, 0, r, 0, r * 3 / 16),
                32 => ps.query(0, r, 0, r, r - r * 3 / 16, r),
                33 => ps.query(0, r, 0, h + h / 2, 0, r),
                34 => ps.query(0, r, h - h / 2, r, 0, r),
                35 => ps.query(0, h + h / 2, 0, r, 0, r),
                36 => ps.query(h - h / 2, r, 0, r, 0, r),
                37 => ps.query(0, r, 0, r, 0, h + h / 2),
                38 => ps.query(0, r, 0, r, h - h / 2, r),
                69 => ps.query(0, r, 0, r * 6 / 16, 0, r),
                ty if ty >= WALL_START && ty < PANE_START => {
                    let pat = (ty - WALL_START) as usize;
                    let pat_data = &SLOT_PATS[pat];
                    let i_lo = if pat_data[0] { 0 } else { 5 * r / 16 };
                    let i_hi = if pat_data[1] { r } else { 11 * r / 16 };
                    let k_lo = if pat_data[3] { 0 } else { 5 * r / 16 };
                    let k_hi = if pat_data[2] { r } else { 11 * r / 16 };
                    ps.query(i_lo, i_hi, 0, r, k_lo, k_hi)
                },
                ty if ty >= PANE_START => {
                    let pat = (ty - PANE_START) as usize;
                    let pat_data = &SLOT_PATS[pat];
                    let i_lo = if pat_data[0] { 0 } else { 7 * r / 16 };
                    let i_hi = if pat_data[1] { r } else { 9 * r / 16 };
                    let k_lo = if pat_data[3] { 0 } else { 7 * r / 16 };
                    let k_hi = if pat_data[2] { r } else { 9 * r / 16 };
                    ps.query(i_lo, i_hi, 0, r, k_lo, k_hi)
                },
                _ => unreachable!(),
            };
            if ty == TYPE_FULL && inside == totals_at_res[TYPE_FULL as usize] { return Some((TYPE_FULL, 100)); }
            let total = totals_at_res[ty as usize];
            let score = (3 * inside - 2 * total) as f32;
            let score = if ty == TYPE_FULL { score } else { score / slab_penalty };
            scores.push((ty, score, inside));
        }

        let eps = voxel_eps * totals_at_res[TYPE_FULL as usize] as f32;
        let best = scores.iter().max_by(|a, b| a.1.partial_cmp(&b.1).unwrap()).unwrap();
        if best.1 <= 0.0 { return None; }

        let candidates: Vec<&(i32, f32, i32)> = scores.iter().filter(|s| s.1 >= best.1 - eps).collect();
        if candidates.len() == 1 { return Some((candidates[0].0, fill_pct)); }

        if r == 64 {
            return candidates.iter().max_by_key(|s| s.2).map(|s| (s.0, fill_pct));
        }
        active = candidates.iter().map(|s| s.0).collect();
    }
    None
}

pub fn voxelize(
    verts: &[f64], face_indices_raw: &[i32],
    min_x: i32, min_y: i32, min_z: i32,
    max_x: i32, max_y: i32, max_z: i32,
    convex: bool, use_slabs: bool, use_stairs: bool, use_trapdoors: bool, use_pistons: bool, use_walls: bool, use_panes: bool,
    use_daylight_detectors: bool,
    voxel_eps: f32,
) -> Vec<i32> {
    let vc = verts.len() / 3;
    let mut vertices = Vec::with_capacity(vc);
    for v in 0..vc {
        vertices.push(Vertex { x: verts[v * 3], y: verts[v * 3 + 1], z: verts[v * 3 + 2] });
    }
    let fc = face_indices_raw.len() / 3;
    let mut face_indices = Vec::with_capacity(fc);
    for f in 0..fc {
        face_indices.push(FaceIdx {
            v0: face_indices_raw[f * 3] as usize,
            v1: face_indices_raw[f * 3 + 1] as usize,
            v2: face_indices_raw[f * 3 + 2] as usize,
        });
    }

    let convex_data = if convex { Some(build_convex_data(&vertices, &face_indices)) } else { None };
    let norms = if convex { Vec::new() } else { build_face_norms(&vertices, &face_indices) };

    let coords: Vec<(i32, i32, i32)> = (min_x..=max_x)
        .flat_map(|x| (min_y..=max_y).flat_map(move |y| (min_z..=max_z).map(move |z| (x, y, z))))
        .collect();

    let candidate_count = coords.len() as i32;
    let thread_count = rayon::current_num_threads() as i32;
    let core_count = std::thread::available_parallelism().map(|n| n.get() as i32).unwrap_or(-1);

    let precomputed_totals = precompute_totals();

    let bvh_opt = if convex { None } else { Some(Bvh::build(&vertices, &face_indices)) };
    let bvh_ref: Option<&Bvh> = bvh_opt.as_ref();
    let cd_ref: Option<&ConvexData> = convex_data.as_ref();

    use std::sync::atomic::{AtomicI32, Ordering};
    let interior_count_a = AtomicI32::new(0);
    let edge_count_a = AtomicI32::new(0);
    let air_count_a = AtomicI32::new(0);

    const CLASS_AIR: u8 = 0;
    const CLASS_INTERIOR: u8 = 1;
    const CLASS_EDGE: u8 = 2;

    let t0 = Instant::now();
    let classes: Vec<u8> = coords.par_iter()
        .map(|&(x, y, z)| {
            let inside = shell_count(&vertices, &face_indices, x, y, z, cd_ref, bvh_ref);
            if inside == 56 {
                interior_count_a.fetch_add(1, Ordering::Relaxed);
                CLASS_INTERIOR
            } else if inside == 0 {
                air_count_a.fetch_add(1, Ordering::Relaxed);
                CLASS_AIR
            } else {
                edge_count_a.fetch_add(1, Ordering::Relaxed);
                CLASS_EDGE
            }
        })
        .collect();
    let preclass_ms = t0.elapsed().as_millis() as i32;

    let t1 = Instant::now();
    let ny = (max_y - min_y + 1) as usize;
    let nz = (max_z - min_z + 1) as usize;
    let has_edge_neighbor = |x: i32, y: i32, z: i32| -> bool {
        for dx in -1i32..=1 {
            for dy in -1i32..=1 {
                for dz in -1i32..=1 {
                    if dx == 0 && dy == 0 && dz == 0 { continue; }
                    let px = x + dx; let py = y + dy; let pz = z + dz;
                    if px < min_x || px > max_x || py < min_y || py > max_y || pz < min_z || pz > max_z { continue; }
                    let idx = ((px - min_x) as usize) * ny * nz
                        + ((py - min_y) as usize) * nz
                        + ((pz - min_z) as usize);
                    if classes[idx] == CLASS_EDGE { return true; }
                }
            }
        }
        false
    };

    let mut blocks: Vec<i32> = coords.par_iter()
        .zip(classes.par_iter())
        .filter_map(|(&(x, y, z), &class)| {
            match class {
                CLASS_INTERIOR => {
                    let fill = if has_edge_neighbor(x, y, z) { -2 } else { -1 };
                    Some(vec![x, y, z, TYPE_FULL, fill])
                },
                CLASS_EDGE => pick_variant(&vertices, &face_indices, &norms, x, y, z, cd_ref, bvh_ref, use_slabs, use_stairs, use_trapdoors, use_pistons, use_walls, use_panes, use_daylight_detectors, &precomputed_totals, voxel_eps)
                    .map(|(ty, fill)| vec![x, y, z, ty, fill]),
                _ => None,
            }
        })
        .flatten()
        .collect();
    let match_ms = t1.elapsed().as_millis() as i32;

    let interior_count = interior_count_a.load(Ordering::Relaxed);
    let edge_count = edge_count_a.load(Ordering::Relaxed);
    let air_count = air_count_a.load(Ordering::Relaxed);
    let hit_count = (blocks.len() / 5) as i32;

    let mut result = Vec::with_capacity(9 + blocks.len());
    result.push(thread_count);
    result.push(core_count);
    result.push(preclass_ms);
    result.push(match_ms);
    result.push(candidate_count);
    result.push(interior_count);
    result.push(edge_count);
    result.push(air_count);
    result.push(hit_count);
    result.append(&mut blocks);
    result
}

/* ========== Extrusion voxelization ========== */

fn is_point_in_polygon_2d(px: f64, pz: f64, poly: &[(f64, f64)]) -> bool {
    let n = poly.len();
    if n < 3 {
        return false;
    }
    let mut inside = false;
    for i in 0..n {
        let j = (i + 1) % n;
        let (xi, zi) = poly[i];
        let (xj, zj) = poly[j];
        if ((zi > pz) != (zj > pz)) && (px < (xj - xi) * (pz - zi) / (zj - zi) + xi) {
            inside = !inside;
        }
    }
    inside
}

struct PrefSum2D {
    s: Vec<i32>,
    res: i32,
    stride_x: usize,
    stride_z: usize,
}

impl PrefSum2D {
    fn from_polygon(poly: &[(f64, f64)], bx: i32, bz: i32, res: i32) -> Self {
        let n = res as usize;
        let stride_z = 1usize;
        let stride_x = n + 1;
        let total = (n + 1) * (n + 1);

        let mut s = PREFSUM_BUF.with(|buf| {
            let mut v = buf.borrow_mut();
            v.clear();
            v.resize(total, 0);
            std::mem::take(&mut *v)
        });

        for i in 0..res {
            let vx = bx as f64 + (i as f64 + 0.5) / res as f64;
            let ix = (i as usize + 1) * stride_x;
            for k in 0..res {
                let vz = bz as f64 + (k as f64 + 0.5) / res as f64;
                let val = if is_point_in_polygon_2d(vx, vz, poly) { 1 } else { 0 };
                let idx = ix + (k as usize + 1);
                let da = s[idx - stride_x];
                let db = s[idx - stride_z];
                let dab = s[idx - stride_x - stride_z];
                s[idx] = val + da + db - dab;
            }
        }

        PrefSum2D { s, res, stride_x, stride_z }
    }

    #[inline(always)]
    fn query(&self, x0: i32, x1: i32, z0: i32, z1: i32) -> i32 {
        let x1c = x1.min(self.res) as usize;
        let z1c = z1.min(self.res) as usize;
        let x0c = x0.max(0) as usize;
        let z0c = z0.max(0) as usize;
        let i11 = x1c * self.stride_x + z1c * self.stride_z;
        let i10 = x1c * self.stride_x + z0c * self.stride_z;
        let i01 = x0c * self.stride_x + z1c * self.stride_z;
        let i00 = x0c * self.stride_x + z0c * self.stride_z;
        self.s[i11] - self.s[i10] - self.s[i01] + self.s[i00]
    }
}

fn test_inside_extrusion(
    px: f64, py: f64, pz: f64,
    poly: &[(f64, f64)], bottom_y: f64, top_y: f64,
) -> bool {
    py >= bottom_y && py <= top_y && is_point_in_polygon_2d(px, pz, poly)
}

fn shell_count_extrusion(
    poly: &[(f64, f64)], bottom_y: f64, top_y: f64,
    bx: i32, by: i32, bz: i32,
) -> i32 {
    let mut first: Option<bool> = None;
    let mut inside: i32 = 0;
    for i in 0i32..4 {
        let vx = bx as f64 + (i as f64 + 0.5) / 4.0;
        for j in 0i32..4 {
            let vy = by as f64 + (j as f64 + 0.5) / 4.0;
            for k in 0i32..4 {
                if i >= 1 && i < 3 && j >= 1 && j < 3 && k >= 1 && k < 3 {
                    continue;
                }
                let vz = bz as f64 + (k as f64 + 0.5) / 4.0;
                let ins = test_inside_extrusion(vx, vy, vz, poly, bottom_y, top_y);
                if ins { inside += 1; }
                match first {
                    None => first = Some(ins),
                    Some(v) if v != ins => return 1,
                    _ => {}
                }
            }
        }
    }
    inside
}

fn find_slab_penalty_extrusion(
    poly: &[(f64, f64)], bottom_y: f64, top_y: f64,
    cx: f64, cy: f64, cz: f64,
) -> f32 {
    let dist_top = (top_y - cy).abs();
    let dist_bottom = (cy - bottom_y).abs();
    let mut min_dist = if dist_top < dist_bottom { dist_top } else { dist_bottom };
    let mut best_penalty: f32 = 1.0;

    let n = poly.len();
    for i in 0..n {
        let j = (i + 1) % n;
        let (x0, z0) = poly[i];
        let (x1, z1) = poly[j];
        let ex = x1 - x0;
        let ez = z1 - z0;
        let edge_len_sq = ex * ex + ez * ez;
        if edge_len_sq == 0.0 {
            continue;
        }
        let edge_len = edge_len_sq.sqrt();
        let dist = ((cx - x0) * ez - (cz - z0) * ex).abs() / edge_len;
        if dist < min_dist {
            min_dist = dist;
            best_penalty = 2.0;
        }
    }
    best_penalty
}

fn pick_variant_extrusion(
    poly: &[(f64, f64)],
    bottom_y: f64, top_y: f64,
    x: i32, y: i32, z: i32,
    use_slabs: bool, use_stairs: bool, use_trapdoors: bool, use_pistons: bool, use_walls: bool, use_panes: bool,
    use_daylight_detectors: bool,
    precomputed_totals: &[[i32; TYPE_COUNT]; 3],
    voxel_eps: f32,
) -> Option<(i32, i32)> {
    let cx = x as f64 + 0.5;
    let cy = y as f64 + 0.5;
    let cz = z as f64 + 0.5;
    let slab_penalty = find_slab_penalty_extrusion(poly, bottom_y, top_y, cx, cy, cz);
    let wall_allowed = slab_penalty > 1.01;

    let mut active: Vec<i32> = (0i32..TYPE_COUNT as i32)
        .filter(|&ty| {
            ty == TYPE_FULL
                || (ty >= SLAB_START && ty < STAIR_START && use_slabs)
                || (ty >= STAIR_START && ty < TRAPDOOR_START && use_stairs)
                || (ty >= TRAPDOOR_START && ty < PISTON_START && use_trapdoors)
                || (ty >= PISTON_START && ty < WALL_START && use_pistons)
                || (ty >= WALL_START && ty < PANE_START && use_walls && wall_allowed)
                || (ty >= PANE_START && use_panes)
                || (ty == TYPE_DAYLIGHT_DETECTOR && use_daylight_detectors)
        })
        .collect();

    for (ri, &r) in [16i32, 32, 64].iter().enumerate() {
        let totals_at_res = &precomputed_totals[ri];

        let y_smpl_min = {
            let v = ((bottom_y - y as f64) * r as f64 - 0.5).ceil() as i32;
            v.max(0)
        };
        let y_smpl_max = {
            let v = ((top_y - y as f64) * r as f64 - 0.5).floor() as i32;
            v.min(r - 1)
        };
        if y_smpl_min > y_smpl_max {
            return None;
        }
        let y_smpl_limit = y_smpl_max + 1;

        let ps2d = PrefSum2D::from_polygon(poly, x, z, r);
        let query_3d = |qx0: i32, qx1: i32, qy0: i32, qy1: i32, qz0: i32, qz1: i32| -> i32 {
            let xz = ps2d.query(qx0, qx1, qz0, qz1);
            if xz == 0 {
                return 0;
            }
            if qy1 <= y_smpl_min || qy0 >= y_smpl_limit {
                return 0;
            }
            let y_ov = qy1.min(y_smpl_limit) - qy0.max(y_smpl_min);
            xz * y_ov
        };

        let h = r / 2;
        let full = query_3d(0, r, 0, r, 0, r);
        let fill_pct = (full as i64 * 100 / totals_at_res[TYPE_FULL as usize] as i64) as i32;

        let mut scores: Vec<(i32, f32, i32)> = Vec::with_capacity(active.len());
        for &ty in &active {
            let inside = match ty {
                0 => full,
                1 => query_3d(0, r, 0, h, 0, r),
                2 => query_3d(0, r, h, r, 0, r),
                3 => query_3d(0, r, 0, h, 0, h) + query_3d(0, r, 0, r, h, r),
                4 => query_3d(0, r, 0, h, h, r) + query_3d(0, r, 0, r, 0, h),
                5 => query_3d(0, r, h, r, 0, h) + query_3d(0, r, 0, r, h, r),
                6 => query_3d(0, r, h, r, h, r) + query_3d(0, r, 0, r, 0, h),
                7 => query_3d(h, r, 0, h, 0, r) + query_3d(0, h, 0, r, 0, r),
                8 => query_3d(0, h, 0, h, 0, r) + query_3d(h, r, 0, r, 0, r),
                9 => query_3d(h, r, h, r, 0, r) + query_3d(0, h, 0, r, 0, r),
                10 => query_3d(0, h, h, r, 0, r) + query_3d(h, r, 0, r, 0, r),
                11 => full - query_3d(0, h, h, r, 0, h),
                12 => full - query_3d(h, r, h, r, h, r),
                13 => full - query_3d(0, h, h, r, h, r),
                14 => full - query_3d(h, r, h, r, 0, h),
                15 => full - query_3d(0, h, 0, h, 0, h),
                16 => full - query_3d(h, r, 0, h, h, r),
                17 => full - query_3d(0, h, 0, h, h, r),
                18 => full - query_3d(h, r, 0, h, 0, h),
                19 => query_3d(h, r, 0, h, h, r) + query_3d(0, r, h, r, 0, r),
                20 => query_3d(0, h, 0, h, 0, h) + query_3d(0, r, h, r, 0, r),
                21 => query_3d(0, h, 0, h, h, r) + query_3d(0, r, h, r, 0, r),
                22 => query_3d(h, r, 0, h, 0, h) + query_3d(0, r, h, r, 0, r),
                23 => query_3d(0, r, 0, h, 0, r) + query_3d(h, r, h, r, h, r),
                24 => query_3d(0, r, 0, h, 0, r) + query_3d(0, h, h, r, 0, h),
                25 => query_3d(0, r, 0, h, 0, r) + query_3d(0, h, h, r, h, r),
                26 => query_3d(0, r, 0, h, 0, r) + query_3d(h, r, h, r, 0, h),
                27 => query_3d(0, r, 0, r * 3 / 16, 0, r),
                28 => query_3d(0, r, r - r * 3 / 16, r, 0, r),
                29 => query_3d(r - r * 3 / 16, r, 0, r, 0, r),
                30 => query_3d(0, r * 3 / 16, 0, r, 0, r),
                31 => query_3d(0, r, 0, r, 0, r * 3 / 16),
                32 => query_3d(0, r, 0, r, r - r * 3 / 16, r),
                33 => query_3d(0, r, 0, h + h / 2, 0, r),
                34 => query_3d(0, r, h - h / 2, r, 0, r),
                35 => query_3d(0, h + h / 2, 0, r, 0, r),
                36 => query_3d(h - h / 2, r, 0, r, 0, r),
                37 => query_3d(0, r, 0, r, 0, h + h / 2),
                38 => query_3d(0, r, 0, r, h - h / 2, r),
                69 => query_3d(0, r, 0, r * 6 / 16, 0, r),
                ty if ty >= WALL_START && ty < PANE_START => {
                    let pat = (ty - WALL_START) as usize;
                    let pat_data = &SLOT_PATS[pat];
                    let i_lo = if pat_data[0] { 0 } else { 5 * r / 16 };
                    let i_hi = if pat_data[1] { r } else { 11 * r / 16 };
                    let k_lo = if pat_data[3] { 0 } else { 5 * r / 16 };
                    let k_hi = if pat_data[2] { r } else { 11 * r / 16 };
                    query_3d(i_lo, i_hi, 0, r, k_lo, k_hi)
                }
                ty if ty >= PANE_START => {
                    let pat = (ty - PANE_START) as usize;
                    let pat_data = &SLOT_PATS[pat];
                    let i_lo = if pat_data[0] { 0 } else { 7 * r / 16 };
                    let i_hi = if pat_data[1] { r } else { 9 * r / 16 };
                    let k_lo = if pat_data[3] { 0 } else { 7 * r / 16 };
                    let k_hi = if pat_data[2] { r } else { 9 * r / 16 };
                    query_3d(i_lo, i_hi, 0, r, k_lo, k_hi)
                }
                _ => unreachable!(),
            };
            if ty == TYPE_FULL && inside == totals_at_res[TYPE_FULL as usize] {
                return Some((TYPE_FULL, 100));
            }
            let total = totals_at_res[ty as usize];
            let score = (3 * inside - 2 * total) as f32;
            let score = if ty == TYPE_FULL { score } else { score / slab_penalty };
            scores.push((ty, score, inside));
        }

        let eps = voxel_eps * totals_at_res[TYPE_FULL as usize] as f32;
        let best = scores
            .iter()
            .max_by(|a, b| a.1.partial_cmp(&b.1).unwrap())
            .unwrap();
        if best.1 <= 0.0 {
            return None;
        }

        let candidates: Vec<&(i32, f32, i32)> =
            scores.iter().filter(|s| s.1 >= best.1 - eps).collect();
        if candidates.len() == 1 {
            return Some((candidates[0].0, fill_pct));
        }

        if r == 64 {
            return candidates.iter().max_by_key(|s| s.2).map(|s| (s.0, fill_pct));
        }
        active = candidates.iter().map(|s| s.0).collect();
    }
    None
}

pub fn voxelize_extrusion(
    poly_xz: &[f64],
    bottom_y: f64,
    top_y: f64,
    min_x: i32,
    min_y: i32,
    min_z: i32,
    max_x: i32,
    max_y: i32,
    max_z: i32,
    use_slabs: bool,
    use_stairs: bool,
    use_trapdoors: bool,
    use_pistons: bool,
    use_walls: bool,
    use_panes: bool,
    use_daylight_detectors: bool,
    voxel_eps: f32,
) -> Vec<i32> {
    let pc = poly_xz.len() / 2;
    let mut poly = Vec::with_capacity(pc);
    for p in 0..pc {
        poly.push((poly_xz[p * 2], poly_xz[p * 2 + 1]));
    }

    let coords: Vec<(i32, i32, i32)> = (min_x..=max_x)
        .flat_map(|x| {
            (min_y..=max_y).flat_map(move |y| (min_z..=max_z).map(move |z| (x, y, z)))
        })
        .collect();

    let candidate_count = coords.len() as i32;
    let thread_count = rayon::current_num_threads() as i32;
    let core_count = std::thread::available_parallelism()
        .map(|n| n.get() as i32)
        .unwrap_or(-1);

    let precomputed_totals = precompute_totals();

    use std::sync::atomic::{AtomicI32, Ordering};
    let interior_count_a = AtomicI32::new(0);
    let edge_count_a = AtomicI32::new(0);
    let air_count_a = AtomicI32::new(0);

    const CLASS_AIR: u8 = 0;
    const CLASS_INTERIOR: u8 = 1;
    const CLASS_EDGE: u8 = 2;

    let t0 = Instant::now();
    let classes: Vec<u8> = coords
        .par_iter()
        .map(|&(x, y, z)| {
            let inside = shell_count_extrusion(&poly, bottom_y, top_y, x, y, z);
            if inside == 56 {
                interior_count_a.fetch_add(1, Ordering::Relaxed);
                CLASS_INTERIOR
            } else if inside == 0 {
                air_count_a.fetch_add(1, Ordering::Relaxed);
                CLASS_AIR
            } else {
                edge_count_a.fetch_add(1, Ordering::Relaxed);
                CLASS_EDGE
            }
        })
        .collect();
    let preclass_ms = t0.elapsed().as_millis() as i32;

    let t1 = Instant::now();
    let ny = (max_y - min_y + 1) as usize;
    let nz = (max_z - min_z + 1) as usize;
    let has_edge_neighbor = |x: i32, y: i32, z: i32| -> bool {
        for dx in -1i32..=1 {
            for dy in -1i32..=1 {
                for dz in -1i32..=1 {
                    if dx == 0 && dy == 0 && dz == 0 {
                        continue;
                    }
                    let px = x + dx;
                    let py = y + dy;
                    let pz = z + dz;
                    if px < min_x
                        || px > max_x
                        || py < min_y
                        || py > max_y
                        || pz < min_z
                        || pz > max_z
                    {
                        continue;
                    }
                    let idx = ((px - min_x) as usize) * ny * nz
                        + ((py - min_y) as usize) * nz
                        + ((pz - min_z) as usize);
                    if classes[idx] == CLASS_EDGE {
                        return true;
                    }
                }
            }
        }
        false
    };

    let mut blocks: Vec<i32> = coords
        .par_iter()
        .zip(classes.par_iter())
        .filter_map(|(&(x, y, z), &class)| match class {
            CLASS_INTERIOR => {
                let fill = if has_edge_neighbor(x, y, z) { -2 } else { -1 };
                Some(vec![x, y, z, TYPE_FULL, fill])
            }
            CLASS_EDGE => pick_variant_extrusion(
                &poly, bottom_y, top_y, x, y, z,
                use_slabs, use_stairs, use_trapdoors, use_pistons, use_walls, use_panes,
                use_daylight_detectors,
                &precomputed_totals, voxel_eps,
            )
            .map(|(ty, fill)| vec![x, y, z, ty, fill]),
            _ => None,
        })
        .flatten()
        .collect();
    let match_ms = t1.elapsed().as_millis() as i32;
    let interior_count = interior_count_a.load(Ordering::Relaxed);
    let edge_count = edge_count_a.load(Ordering::Relaxed);
    let air_count = air_count_a.load(Ordering::Relaxed);
    let hit_count = (blocks.len() / 5) as i32;
    let mut result = Vec::with_capacity(9 + blocks.len());
    result.push(thread_count);
    result.push(core_count);
    result.push(preclass_ms);
    result.push(match_ms);
    result.push(candidate_count);
    result.push(interior_count);
    result.push(edge_count);
    result.push(air_count);
    result.push(hit_count);
    result.append(&mut blocks);
    result
}

/* ========== Surface voxelization (3D non-uniform extrusion) ========== */

struct SurfaceTri {
    v0x: f64,
    v0z: f64,
    v0y: f64,
    v1y: f64,
    v2y: f64,
    e21z: f64,
    e21nx: f64,
    e02z: f64,
    e02x: f64,
    det: f64,
    v2x: f64,
    v2z: f64,
}

fn build_surface_tris(verts: &[Vertex], faces: &[FaceIdx]) -> Vec<SurfaceTri> {
    faces
        .iter()
        .map(|f| {
            let v0 = &verts[f.v0];
            let v1 = &verts[f.v1];
            let v2 = &verts[f.v2];
            let e21z = v1.z - v2.z;
            let e21nx = v2.x - v1.x;
            let e02z = v2.z - v0.z;
            let e02x = v0.x - v2.x;
            let det = e21z * e02x + e21nx * e02z;
            SurfaceTri {
                v0x: v0.x,
                v0z: v0.z,
                v0y: v0.y,
                v1y: v1.y,
                v2y: v2.y,
                e21z,
                e21nx,
                e02z,
                e02x,
                det,
                v2x: v2.x,
                v2z: v2.z,
            }
        })
        .collect()
}

#[inline(always)]
fn surface_tri_interp_y(px: f64, pz: f64, tri: &SurfaceTri) -> Option<f64> {
    let det = tri.det;
    if det.abs() < 1e-12 {
        return None;
    }
    let dx = px - tri.v2x;
    let dz = pz - tri.v2z;
    let l1 = (tri.e21z * dx + tri.e21nx * dz) / det;
    if l1 < -1e-10 || l1 > 1.0 + 1e-10 {
        return None;
    }
    let l2 = (tri.e02z * dx + tri.e02x * dz) / det;
    if l2 < -1e-10 || l2 > 1.0 + 1e-10 {
        return None;
    }
    let l3 = 1.0 - l1 - l2;
    if l3 < -1e-10 {
        return None;
    }
    Some(l1 * tri.v0y + l2 * tri.v1y + l3 * tri.v2y)
}

fn find_covering_tri(px: f64, pz: f64, tris: &[SurfaceTri]) -> Option<f64> {
    for tri in tris {
        if let Some(top_y) = surface_tri_interp_y(px, pz, tri) {
            return Some(top_y);
        }
    }
    None
}

fn test_inside_surface(
    px: f64,
    py: f64,
    pz: f64,
    poly: &[(f64, f64)],
    tris: &[SurfaceTri],
    thickness: f64,
) -> bool {
    if !is_point_in_polygon_2d(px, pz, poly) {
        return false;
    }
    if let Some(top_y) = find_covering_tri(px, pz, tris) {
        py >= top_y - thickness && py <= top_y
    } else {
        false
    }
}

fn shell_count_surface(
    poly: &[(f64, f64)],
    tris: &[SurfaceTri],
    thickness: f64,
    bx: i32,
    by: i32,
    bz: i32,
) -> i32 {
    let mut first: Option<bool> = None;
    let mut inside: i32 = 0;
    for i in 0i32..4 {
        let vx = bx as f64 + (i as f64 + 0.5) / 4.0;
        for j in 0i32..4 {
            let vy = by as f64 + (j as f64 + 0.5) / 4.0;
            for k in 0i32..4 {
                if i >= 1 && i < 3 && j >= 1 && j < 3 && k >= 1 && k < 3 {
                    continue;
                }
                let vz = bz as f64 + (k as f64 + 0.5) / 4.0;
                let ins =
                    test_inside_surface(vx, vy, vz, poly, tris, thickness);
                if ins {
                    inside += 1;
                }
                match first {
                    None => first = Some(ins),
                    Some(v) if v != ins => return 1,
                    _ => {}
                }
            }
        }
    }
    inside
}

fn find_slab_penalty_surface(
    poly: &[(f64, f64)],
    tris: &[SurfaceTri],
    thickness: f64,
    cx: f64,
    cy: f64,
    cz: f64,
) -> f32 {
    if let Some(top_y) = find_covering_tri(cx, cz, tris) {
        let bottom_y = top_y - thickness;
        let dist_top = (top_y - cy).abs();
        let dist_bottom = (cy - bottom_y).abs();
        let mut min_dist = if dist_top < dist_bottom {
            dist_top
        } else {
            dist_bottom
        };
        let mut best_penalty: f32 = 1.0;
        let n = poly.len();
        for i in 0..n {
            let j = (i + 1) % n;
            let (x0, z0) = poly[i];
            let (x1, z1) = poly[j];
            let ex = x1 - x0;
            let ez = z1 - z0;
            let edge_len_sq = ex * ex + ez * ez;
            if edge_len_sq == 0.0 {
                continue;
            }
            let edge_len = edge_len_sq.sqrt();
            let dist = ((cx - x0) * ez - (cz - z0) * ex).abs() / edge_len;
            if dist < min_dist {
                min_dist = dist;
                best_penalty = 2.0;
            }
        }
        best_penalty
    } else {
        2.0
    }
}

fn pick_variant_surface(
    poly: &[(f64, f64)],
    tris: &[SurfaceTri],
    thickness: f64,
    x: i32,
    y: i32,
    z: i32,
    use_slabs: bool,
    use_stairs: bool,
    use_trapdoors: bool,
    use_pistons: bool,
    use_walls: bool,
    use_panes: bool,
    use_daylight_detectors: bool,
    precomputed_totals: &[[i32; TYPE_COUNT]; 3],
    voxel_eps: f32,
) -> Option<(i32, i32)> {
    let cx = x as f64 + 0.5;
    let cy = y as f64 + 0.5;
    let cz = z as f64 + 0.5;
    let slab_penalty =
        find_slab_penalty_surface(poly, tris, thickness, cx, cy, cz);
    let wall_allowed = slab_penalty > 1.01;

    let mut active: Vec<i32> = (0i32..TYPE_COUNT as i32)
        .filter(|&ty| {
            ty == TYPE_FULL
                || (ty >= SLAB_START && ty < STAIR_START && use_slabs)
                || (ty >= STAIR_START && ty < TRAPDOOR_START && use_stairs)
                || (ty >= TRAPDOOR_START && ty < PISTON_START && use_trapdoors)
                || (ty >= PISTON_START && ty < WALL_START && use_pistons)
                || (ty >= WALL_START && ty < PANE_START && use_walls && wall_allowed)
                || (ty >= PANE_START && use_panes)
                || (ty == TYPE_DAYLIGHT_DETECTOR && use_daylight_detectors)
        })
        .collect();

    for (ri, &r) in [16i32, 32, 64].iter().enumerate() {
        let totals_at_res = &precomputed_totals[ri];
        let nr = r as usize;

        let mut col_ymin = vec![-1i32; nr * nr];
        let mut col_ymax = vec![-2i32; nr * nr];

        for i in 0..r {
            let px = x as f64 + (i as f64 + 0.5) / r as f64;
            for k in 0..r {
                let pz = z as f64 + (k as f64 + 0.5) / r as f64;
                let idx = (i as usize) * nr + (k as usize);
                if let Some(top_y) = find_covering_tri(px, pz, tris) {
                    let bottom_y = top_y - thickness;
                    let jmn = {
                        let v = ((bottom_y - y as f64) * r as f64 - 0.5)
                            .ceil() as i32;
                        v.max(0)
                    };
                    let jmx = {
                        let v = ((top_y - y as f64) * r as f64 - 0.5)
                            .floor() as i32;
                        v.min(r - 1)
                    };
                    if jmn <= jmx {
                        col_ymin[idx] = jmn;
                        col_ymax[idx] = jmx;
                    }
                }
            }
        }

        let query_3d = |qx0: i32,
                         qx1: i32,
                         qy0: i32,
                         qy1: i32,
                         qz0: i32,
                         qz1: i32|
         -> i32 {
            let x0 = qx0.max(0) as usize;
            let x1 = qx1.min(r) as usize;
            let z0 = qz0.max(0) as usize;
            let z1 = qz1.min(r) as usize;
            let mut total: i32 = 0;
            for ci in x0..x1 {
                let row = ci * nr;
                for ck in z0..z1 {
                    let idx = row + ck;
                    let jmn = col_ymin[idx];
                    if jmn < 0 {
                        continue;
                    }
                    let jmx = col_ymax[idx];
                    if qy1 <= jmn || qy0 > jmx {
                        continue;
                    }
                    let y_ov = qy1.min(jmx + 1) - qy0.max(jmn);
                    total += y_ov;
                }
            }
            total
        };

        let h = r / 2;
        let full = query_3d(0, r, 0, r, 0, r);
        let fill_pct = (full as i64 * 100
            / totals_at_res[TYPE_FULL as usize] as i64)
            as i32;

        let mut scores: Vec<(i32, f32, i32)> =
            Vec::with_capacity(active.len());
        for &ty in &active {
            let inside = match ty {
                0 => full,
                1 => query_3d(0, r, 0, h, 0, r),
                2 => query_3d(0, r, h, r, 0, r),
                3 => {
                    query_3d(0, r, 0, h, 0, h)
                        + query_3d(0, r, 0, r, h, r)
                }
                4 => {
                    query_3d(0, r, 0, h, h, r)
                        + query_3d(0, r, 0, r, 0, h)
                }
                5 => {
                    query_3d(0, r, h, r, 0, h)
                        + query_3d(0, r, 0, r, h, r)
                }
                6 => {
                    query_3d(0, r, h, r, h, r)
                        + query_3d(0, r, 0, r, 0, h)
                }
                7 => {
                    query_3d(h, r, 0, h, 0, r)
                        + query_3d(0, h, 0, r, 0, r)
                }
                8 => {
                    query_3d(0, h, 0, h, 0, r)
                        + query_3d(h, r, 0, r, 0, r)
                }
                9 => {
                    query_3d(h, r, h, r, 0, r)
                        + query_3d(0, h, 0, r, 0, r)
                }
                10 => {
                    query_3d(0, h, h, r, 0, r)
                        + query_3d(h, r, 0, r, 0, r)
                }
                11 => full - query_3d(0, h, h, r, 0, h),
                12 => full - query_3d(h, r, h, r, h, r),
                13 => full - query_3d(0, h, h, r, h, r),
                14 => full - query_3d(h, r, h, r, 0, h),
                15 => full - query_3d(0, h, 0, h, 0, h),
                16 => full - query_3d(h, r, 0, h, h, r),
                17 => full - query_3d(0, h, 0, h, h, r),
                18 => full - query_3d(h, r, 0, h, 0, h),
                19 => {
                    query_3d(h, r, 0, h, h, r)
                        + query_3d(0, r, h, r, 0, r)
                }
                20 => {
                    query_3d(0, h, 0, h, 0, h)
                        + query_3d(0, r, h, r, 0, r)
                }
                21 => {
                    query_3d(0, h, 0, h, h, r)
                        + query_3d(0, r, h, r, 0, r)
                }
                22 => {
                    query_3d(h, r, 0, h, 0, h)
                        + query_3d(0, r, h, r, 0, r)
                }
                23 => {
                    query_3d(0, r, 0, h, 0, r)
                        + query_3d(h, r, h, r, h, r)
                }
                24 => {
                    query_3d(0, r, 0, h, 0, r)
                        + query_3d(0, h, h, r, 0, h)
                }
                25 => {
                    query_3d(0, r, 0, h, 0, r)
                        + query_3d(0, h, h, r, h, r)
                }
                26 => {
                    query_3d(0, r, 0, h, 0, r)
                        + query_3d(h, r, h, r, 0, h)
                }
                27 => query_3d(0, r, 0, r * 3 / 16, 0, r),
                28 => query_3d(0, r, r - r * 3 / 16, r, 0, r),
                29 => query_3d(r - r * 3 / 16, r, 0, r, 0, r),
                30 => query_3d(0, r * 3 / 16, 0, r, 0, r),
                31 => query_3d(0, r, 0, r, 0, r * 3 / 16),
                32 => query_3d(0, r, 0, r, r - r * 3 / 16, r),
                33 => query_3d(0, r, 0, h + h / 2, 0, r),
                34 => query_3d(0, r, h - h / 2, r, 0, r),
                35 => query_3d(0, h + h / 2, 0, r, 0, r),
                36 => query_3d(h - h / 2, r, 0, r, 0, r),
                37 => query_3d(0, r, 0, r, 0, h + h / 2),
                38 => query_3d(0, r, 0, r, h - h / 2, r),
                69 => query_3d(0, r, 0, r * 6 / 16, 0, r),
                ty if ty >= WALL_START && ty < PANE_START => {
                    let pat = (ty - WALL_START) as usize;
                    let pat_data = &SLOT_PATS[pat];
                    let i_lo = if pat_data[0] { 0 } else { 5 * r / 16 };
                    let i_hi = if pat_data[1] { r } else { 11 * r / 16 };
                    let k_lo = if pat_data[3] { 0 } else { 5 * r / 16 };
                    let k_hi = if pat_data[2] { r } else { 11 * r / 16 };
                    query_3d(i_lo, i_hi, 0, r, k_lo, k_hi)
                }
                ty if ty >= PANE_START => {
                    let pat = (ty - PANE_START) as usize;
                    let pat_data = &SLOT_PATS[pat];
                    let i_lo = if pat_data[0] { 0 } else { 7 * r / 16 };
                    let i_hi = if pat_data[1] { r } else { 9 * r / 16 };
                    let k_lo = if pat_data[3] { 0 } else { 7 * r / 16 };
                    let k_hi = if pat_data[2] { r } else { 9 * r / 16 };
                    query_3d(i_lo, i_hi, 0, r, k_lo, k_hi)
                }
                _ => unreachable!(),
            };
            if ty == TYPE_FULL && inside == totals_at_res[TYPE_FULL as usize] {
                return Some((TYPE_FULL, 100));
            }
            let total = totals_at_res[ty as usize];
            let score = (3 * inside - 2 * total) as f32;
            let score = if ty == TYPE_FULL {
                score
            } else {
                score / slab_penalty
            };
            scores.push((ty, score, inside));
        }

        let eps = voxel_eps * totals_at_res[TYPE_FULL as usize] as f32;
        let best = scores
            .iter()
            .max_by(|a, b| a.1.partial_cmp(&b.1).unwrap())
            .unwrap();
        if best.1 <= 0.0 {
            return None;
        }

        let candidates: Vec<&(i32, f32, i32)> =
            scores.iter().filter(|s| s.1 >= best.1 - eps).collect();
        if candidates.len() == 1 {
            return Some((candidates[0].0, fill_pct));
        }

        if r == 64 {
            return candidates
                .iter()
                .max_by_key(|s| s.2)
                .map(|s| (s.0, fill_pct));
        }
        active = candidates.iter().map(|s| s.0).collect();
    }
    None
}

pub fn voxelize_surface(
    top_verts: &[f64],
    top_faces_raw: &[i32],
    thickness: f64,
    min_x: i32,
    min_y: i32,
    min_z: i32,
    max_x: i32,
    max_y: i32,
    max_z: i32,
    use_slabs: bool,
    use_stairs: bool,
    use_trapdoors: bool,
    use_pistons: bool,
    use_walls: bool,
    use_panes: bool,
    use_daylight_detectors: bool,
    voxel_eps: f32,
) -> Vec<i32> {
    let vc = top_verts.len() / 3;
    let mut vertices = Vec::with_capacity(vc);
    for v in 0..vc {
        vertices.push(Vertex {
            x: top_verts[v * 3],
            y: top_verts[v * 3 + 1],
            z: top_verts[v * 3 + 2],
        });
    }
    let fc = top_faces_raw.len() / 3;
    let mut face_indices = Vec::with_capacity(fc);
    for f in 0..fc {
        face_indices.push(FaceIdx {
            v0: top_faces_raw[f * 3] as usize,
            v1: top_faces_raw[f * 3 + 1] as usize,
            v2: top_faces_raw[f * 3 + 2] as usize,
        });
    }

    let poly: Vec<(f64, f64)> = (0..vc)
        .map(|i| (vertices[i].x, vertices[i].z))
        .collect();
    let tris = build_surface_tris(&vertices, &face_indices);

    let coords: Vec<(i32, i32, i32)> = (min_x..=max_x)
        .flat_map(|x| {
            (min_y..=max_y)
                .flat_map(move |y| (min_z..=max_z).map(move |z| (x, y, z)))
        })
        .collect();

    let candidate_count = coords.len() as i32;
    let thread_count = rayon::current_num_threads() as i32;
    let core_count = std::thread::available_parallelism()
        .map(|n| n.get() as i32)
        .unwrap_or(-1);

    let precomputed_totals = precompute_totals();

    use std::sync::atomic::{AtomicI32, Ordering};
    let interior_count_a = AtomicI32::new(0);
    let edge_count_a = AtomicI32::new(0);
    let air_count_a = AtomicI32::new(0);

    const CLASS_AIR: u8 = 0;
    const CLASS_INTERIOR: u8 = 1;
    const CLASS_EDGE: u8 = 2;

    let t0 = Instant::now();
    let classes: Vec<u8> = coords
        .par_iter()
        .map(|&(x, y, z)| {
            let inside =
                shell_count_surface(&poly, &tris, thickness, x, y, z);
            if inside == 56 {
                interior_count_a.fetch_add(1, Ordering::Relaxed);
                CLASS_INTERIOR
            } else if inside == 0 {
                air_count_a.fetch_add(1, Ordering::Relaxed);
                CLASS_AIR
            } else {
                edge_count_a.fetch_add(1, Ordering::Relaxed);
                CLASS_EDGE
            }
        })
        .collect();
    let preclass_ms = t0.elapsed().as_millis() as i32;

    let t1 = Instant::now();
    let ny = (max_y - min_y + 1) as usize;
    let nz = (max_z - min_z + 1) as usize;
    let has_edge_neighbor = |x: i32, y: i32, z: i32| -> bool {
        for dx in -1i32..=1 {
            for dy in -1i32..=1 {
                for dz in -1i32..=1 {
                    if dx == 0 && dy == 0 && dz == 0 {
                        continue;
                    }
                    let px = x + dx;
                    let py = y + dy;
                    let pz = z + dz;
                    if px < min_x
                        || px > max_x
                        || py < min_y
                        || py > max_y
                        || pz < min_z
                        || pz > max_z
                    {
                        continue;
                    }
                    let idx = ((px - min_x) as usize) * ny * nz
                        + ((py - min_y) as usize) * nz
                        + ((pz - min_z) as usize);
                    if classes[idx] == CLASS_EDGE {
                        return true;
                    }
                }
            }
        }
        false
    };

    let mut blocks: Vec<i32> = coords
        .par_iter()
        .zip(classes.par_iter())
        .filter_map(|(&(x, y, z), &class)| match class {
            CLASS_INTERIOR => {
                let fill = if has_edge_neighbor(x, y, z) { -2 } else { -1 };
                Some(vec![x, y, z, TYPE_FULL, fill])
            }
            CLASS_EDGE => pick_variant_surface(
                &poly, &tris, thickness, x, y, z, use_slabs, use_stairs,
                use_trapdoors, use_pistons, use_walls, use_panes,
                use_daylight_detectors,
                &precomputed_totals, voxel_eps,
            )
            .map(|(ty, fill)| vec![x, y, z, ty, fill]),
            _ => None,
        })
        .flatten()
        .collect();
    let match_ms = t1.elapsed().as_millis() as i32;

    let interior_count = interior_count_a.load(Ordering::Relaxed);
    let edge_count = edge_count_a.load(Ordering::Relaxed);
    let air_count = air_count_a.load(Ordering::Relaxed);
    let hit_count = (blocks.len() / 5) as i32;

    let mut result = Vec::with_capacity(9 + blocks.len());
    result.push(thread_count);
    result.push(core_count);
    result.push(preclass_ms);
    result.push(match_ms);
    result.push(candidate_count);
    result.push(interior_count);
    result.push(edge_count);
    result.push(air_count);
    result.push(hit_count);
    result.append(&mut blocks);
    result
}
