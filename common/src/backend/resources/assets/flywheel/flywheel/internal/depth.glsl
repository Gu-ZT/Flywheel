// MC 26.4 uses reverse-Z depth (near=1.0, far=0.0) across both [1,0] and [-1,1]->[0,1] projections.
float linearize_depth(float d, float zNear, float zFar) {
    return (zNear * zFar) / (d * (zFar - zNear) + zNear);
}

float delinearize_depth(float linearDepth, float zNear, float zFar) {
    return ((zNear * zFar) / linearDepth - zNear) / (zFar - zNear);
}
